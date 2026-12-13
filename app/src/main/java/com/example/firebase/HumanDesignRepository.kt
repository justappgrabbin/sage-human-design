package com.example.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
private val VALID_TIME_REGEX = Regex("^\\d{2}:\\d{2}$")
private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

class HumanDesignRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : HumanDesignStore {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud records.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user operation." }
        }
        return uid
    }

    override fun observeCharts(userId: String): Flow<List<SavedChart>> = flow {
        val uid = requireSignedInUserId(userId)
        val path = "users/$uid/charts"
        emitAll(
            db.collection("users").document(uid).collection("charts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedChart::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SavedChart> { it.primaryChart }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createChart(
        userId: String,
        name: String,
        birthDate: String,
        birthTime: String,
        timezoneId: String,
        utcOffsetMinutes: Int,
        uncertaintyMinutes: Int,
        nodeMode: NodeCalculationMode,
        placeLabel: String?,
        primaryChart: Boolean,
    ): Result<String> {
        var docPath = "users/$userId/charts"
        return try {
            val uid = requireSignedInUserId(userId)
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Chart name must not be blank." }
            require(VALID_DATE_REGEX.matches(birthDate)) { "Birth date must be YYYY-MM-DD." }
            require(VALID_TIME_REGEX.matches(birthTime)) { "Birth time must be HH:mm." }
            val trimmedTz = timezoneId.trim().take(80)
            require(trimmedTz.isNotEmpty()) { "Timezone identifier must not be blank." }
            require(utcOffsetMinutes in -720..840) { "UTC offset out of range (-720..840 minutes)." }
            require(uncertaintyMinutes in 0..720) { "Uncertainty window must be 0..720 minutes." }

            val docRef = db.collection("users").document(uid).collection("charts").document()
            docPath = docRef.path

            val sanitizedPlace = placeLabel?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to trimmedName,
                "birthDate" to birthDate,
                "birthTime" to birthTime,
                "timezoneId" to trimmedTz,
                "utcOffsetMinutes" to utcOffsetMinutes,
                "uncertaintyMinutes" to uncertaintyMinutes,
                "nodeMode" to nodeMode.wireValue,
                "primaryChart" to primaryChart,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (sanitizedPlace != null) {
                payload["placeLabel"] = sanitizedPlace
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateChart(
        userId: String,
        chartId: String,
        name: String,
        birthDate: String,
        birthTime: String,
        timezoneId: String,
        utcOffsetMinutes: Int,
        uncertaintyMinutes: Int,
        nodeMode: NodeCalculationMode,
        placeLabel: String?,
        primaryChart: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/charts/$chartId"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(chartId)) { "Invalid chart identifier." }
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Chart name must not be blank." }
            require(VALID_DATE_REGEX.matches(birthDate)) { "Birth date must be YYYY-MM-DD." }
            require(VALID_TIME_REGEX.matches(birthTime)) { "Birth time must be HH:mm." }
            val trimmedTz = timezoneId.trim().take(80)
            require(trimmedTz.isNotEmpty()) { "Timezone identifier must not be blank." }
            require(utcOffsetMinutes in -720..840) { "UTC offset out of range." }
            require(uncertaintyMinutes in 0..720) { "Uncertainty window must be 0..720 minutes." }

            val docRef = db.collection("users").document(uid).collection("charts").document(chartId)
            docPath = docRef.path

            val sanitizedPlace = placeLabel?.trim()?.take(120) ?: ""
            val updates = mapOf<String, Any>(
                "name" to trimmedName,
                "birthDate" to birthDate,
                "birthTime" to birthTime,
                "timezoneId" to trimmedTz,
                "utcOffsetMinutes" to utcOffsetMinutes,
                "uncertaintyMinutes" to uncertaintyMinutes,
                "nodeMode" to nodeMode.wireValue,
                "placeLabel" to sanitizedPlace,
                "primaryChart" to primaryChart,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteChart(userId: String, chartId: String): Result<Unit> {
        val docPath = "users/$userId/charts/$chartId"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(chartId)) { "Invalid chart identifier." }
            db.collection("users").document(uid).collection("charts").document(chartId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override fun observeExperiments(userId: String, chartId: String): Flow<List<SelfExperimentEntry>> = flow {
        val uid = requireSignedInUserId(userId)
        val path = "users/$uid/experiments"
        emitAll(
            db.collection("users").document(uid).collection("experiments")
                .whereEqualTo("chartId", chartId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SelfExperimentEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<SelfExperimentEntry> { it.dayNumber }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun addExperiment(
        userId: String,
        chartId: String,
        dayNumber: Int,
        hypothesis: String,
        contextText: String,
        somaticSignal: String,
        actionTaken: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<String> {
        var docPath = "users/$userId/experiments"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(chartId)) { "Invalid chart ID." }
            require(dayNumber in 1..30) { "Day number must be 1..30." }
            val cleanHypothesis = hypothesis.trim().take(400)
            val cleanContext = contextText.trim().take(500)
            val cleanSignal = somaticSignal.trim().take(400)
            val cleanAction = actionTaken.trim().take(500)
            val cleanOutcome = outcome.trim().take(500)
            require(cleanHypothesis.isNotEmpty() && cleanContext.isNotEmpty() && cleanSignal.isNotEmpty() && cleanAction.isNotEmpty()) {
                "Hypothesis, context, body signal, and action taken are required."
            }

            val docRef = db.collection("users").document(uid).collection("experiments").document()
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "chartId" to chartId,
                "dayNumber" to dayNumber,
                "hypothesis" to cleanHypothesis,
                "context" to cleanContext,
                "somaticSignal" to cleanSignal,
                "actionTaken" to cleanAction,
                "outcome" to cleanOutcome,
                "verdict" to verdict.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateExperimentOutcome(
        userId: String,
        experimentId: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<Unit> {
        val docPath = "users/$userId/experiments/$experimentId"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(experimentId)) { "Invalid experiment ID." }
            val cleanOutcome = outcome.trim().take(500)
            db.collection("users").document(uid).collection("experiments").document(experimentId)
                .update(
                    mapOf(
                        "outcome" to cleanOutcome,
                        "verdict" to verdict.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteExperiment(userId: String, experimentId: String): Result<Unit> {
        val docPath = "users/$userId/experiments/$experimentId"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(experimentId)) { "Invalid experiment ID." }
            db.collection("users").document(uid).collection("experiments").document(experimentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override fun observeConsultations(userId: String, chartId: String): Flow<List<ConsultationMessage>> = flow {
        val uid = requireSignedInUserId(userId)
        val path = "users/$uid/consultations"
        emitAll(
            db.collection("users").document(uid).collection("consultations")
                .whereEqualTo("chartId", chartId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConsultationMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun addConsultationMessage(
        userId: String,
        chartId: String,
        role: String,
        content: String,
        mapContext: String?,
    ): Result<String> {
        var docPath = "users/$userId/consultations"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(chartId)) { "Invalid chart ID." }
            require(role == "user" || role == "assistant") { "Role must be user or assistant." }
            val cleanContent = content.trim().take(16000)
            require(cleanContent.isNotEmpty()) { "Message content cannot be blank." }

            val docRef = db.collection("users").document(uid).collection("consultations").document()
            docPath = docRef.path
            val cleanContext = mapContext?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "chartId" to chartId,
                "role" to role,
                "content" to cleanContent,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (cleanContext != null) {
                payload["mapContext"] = cleanContext
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun clearConsultations(userId: String, messageIds: List<String>): Result<Unit> {
        val path = "users/$userId/consultations"
        return try {
            val uid = requireSignedInUserId(userId)
            val col = db.collection("users").document(uid).collection("consultations")
            for (id in messageIds) {
                if (VALID_DOC_ID_REGEX.matches(id)) {
                    col.document(id).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeSelfManuals(userId: String, chartId: String): Flow<List<SelfManualProfile>> = flow {
        val uid = requireSignedInUserId(userId)
        val path = "users/$uid/self_manuals"
        emitAll(
            db.collection("users").document(uid).collection("self_manuals")
                .whereEqualTo("chartId", chartId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SelfManualProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.version }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun saveSelfManual(
        userId: String,
        chartId: String,
        version: Int,
        title: String,
        valueHierarchy: String,
        decisionPrinciples: String,
        coreTension: String,
        operatingQuestions: String,
        fullMarkdown: String,
        consentedForChoiceSupport: Boolean,
    ): Result<String> {
        var docPath = "users/$userId/self_manuals"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(chartId)) { "Invalid chart ID." }
            require(version in 1..100) { "Version must be 1..100." }
            val docRef = db.collection("users").document(uid).collection("self_manuals").document()
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "chartId" to chartId,
                "version" to version,
                "title" to title.trim().take(160).ifEmpty { "Personal Self-Manual V$version" },
                "valueHierarchy" to valueHierarchy.trim().take(3000).ifEmpty { "Pending calibration" },
                "decisionPrinciples" to decisionPrinciples.trim().take(3000).ifEmpty { "Follow Inner Authority" },
                "coreTension" to coreTension.trim().take(2000).ifEmpty { "Autonomy vs Security" },
                "operatingQuestions" to operatingQuestions.trim().take(2000).ifEmpty { "What am I protecting right now?" },
                "fullMarkdown" to fullMarkdown.trim().take(24000).ifEmpty { title },
                "consentedForChoiceSupport" to consentedForChoiceSupport,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSelfManual(userId: String, manualId: String): Result<Unit> {
        val docPath = "users/$userId/self_manuals/$manualId"
        return try {
            val uid = requireSignedInUserId(userId)
            require(VALID_DOC_ID_REGEX.matches(manualId)) { "Invalid manual ID." }
            db.collection("users").document(uid).collection("self_manuals").document(manualId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
