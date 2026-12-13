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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LocalChartCircleMeta(
    val chartId: String,
    val locationCity: String = "",
    val goalsAndDreams: String = "",
    val energeticOffering: String = "",
    val seekingSupport: String = "",
    val openForExchange: Boolean = true,
)

class ResonanceRepository(
    context: Context,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val appContext = context.applicationContext
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )
    private val localFile = File(appContext.filesDir, "resonance_network_local.json")
    private val localLock = Any()
    private val localMetaState = MutableStateFlow(loadLocalMeta())

    val localCircleMetaFlow: Flow<Map<String, LocalChartCircleMeta>> = localMetaState

    fun saveLocalCircleMeta(meta: LocalChartCircleMeta) {
        synchronized(localLock) {
            val next = localMetaState.value.toMutableMap()
            next[meta.chartId] = meta
            localMetaState.value = next
            persistLocalMeta(next)
        }
    }

    fun getLocalCircleMetaSnapshot(): Map<String, LocalChartCircleMeta> = localMetaState.value

    fun observeOwnCloudBeacon(userId: String): Flow<ResonanceBeacon?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(null)
            return@flow
        }
        val path = "resonance_beacons/$uid"
        emitAll(
            db.collection("resonance_beacons").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ResonanceBeacon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (fe != null && auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    fun observeOpenCloudBeacons(userId: String): Flow<List<ResonanceBeacon>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "resonance_beacons"
        emitAll(
            db.collection("resonance_beacons")
                .whereEqualTo("openForExchange", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ResonanceBeacon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId.isNotBlank() && it.userId != uid }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (fe != null && auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeMyResonanceLinks(userId: String): Flow<List<ResonanceLink>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "resonance_links"
        emitAll(
            db.collection("resonance_links")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ResonanceLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (fe != null && auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    suspend fun upsertOwnCloudBeacon(beacon: ResonanceBeacon): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to publish to the Cloud Resonance Network."))
        val docRef = db.collection("resonance_beacons").document(uid)
        val path = docRef.path
        return try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to beacon.displayName.trim().ifEmpty { "Resonance Member" }.take(80),
                "hdType" to beacon.hdType.trim().ifEmpty { "Generator" }.take(40),
                "authority" to beacon.authority.trim().ifEmpty { "Sacral" }.take(60),
                "profileCode" to beacon.profileCode.trim().ifEmpty { "1/3" }.take(10),
                "incarnationCross" to beacon.incarnationCross.trim().ifEmpty { "Incarnation Cross" }.take(120),
                "incarnationQuarter" to beacon.incarnationQuarter.trim().ifEmpty { "Initiation" }.take(40),
                "definedCenters" to beacon.definedCenters.take(9),
                "activatedGates" to beacon.activatedGates.distinct().take(30),
                "sunEarthGateLines" to beacon.sunEarthGateLines.take(4).let { list ->
                    if (list.size == 4) list else listOf("1.1", "2.1", "41.1", "31.1")
                },
                "draconicMeanSunGate" to beacon.draconicMeanSunGate.coerceIn(1, 64),
                "draconicTrueSunGate" to beacon.draconicTrueSunGate.coerceIn(1, 64),
                "faganSunGate" to beacon.faganSunGate.coerceIn(1, 64),
                "locationCity" to beacon.locationCity.trim().take(120),
                "timezoneId" to beacon.timezoneId.trim().ifEmpty { "UTC" }.take(80),
                "utcOffsetMinutes" to beacon.utcOffsetMinutes.coerceIn(-720, 840),
                "goalsAndDreams" to beacon.goalsAndDreams.trim().take(1200),
                "energeticOffering" to beacon.energeticOffering.trim().take(800),
                "seekingSupport" to beacon.seekingSupport.trim().take(800),
                "openForExchange" to beacon.openForExchange,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existing.exists()) {
                val createdAt = existing.getTimestamp("createdAt")
                if (createdAt != null) {
                    payload["createdAt"] = createdAt
                    docRef.set(payload).await()
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                }
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun proposeResonanceLink(
        toBeacon: ResonanceBeacon,
        fromName: String,
        resonanceScore: Int,
        electromagneticChannels: List<String>,
        exchangeProposal: String,
        locationNote: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to propose a cloud resonance link."))
        require(toBeacon.userId.isNotBlank() && toBeacon.userId != uid) {
            "Invalid target member."
        }
        val docRef = db.collection("resonance_links").document()
        val path = docRef.path
        return try {
            val payload = mapOf(
                "fromUserId" to uid,
                "toUserId" to toBeacon.userId,
                "fromName" to fromName.trim().ifEmpty { "Member" }.take(80),
                "toName" to toBeacon.displayName.trim().ifEmpty { "Peer" }.take(80),
                "memberUids" to listOf(uid, toBeacon.userId),
                "resonanceScore" to resonanceScore.coerceIn(0, 100),
                "electromagneticChannels" to electromagneticChannels.take(20),
                "exchangeProposal" to exchangeProposal.trim().ifEmpty { "Mutual Human Design resonance exchange" }.take(1000),
                "locationNote" to locationNote.trim().take(120),
                "status" to ResonanceLinkStatus.PROPOSED.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLinkStatus(linkId: String, nextStatus: ResonanceLinkStatus): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        require(linkId.isNotBlank())
        val docRef = db.collection("resonance_links").document(linkId)
        val path = docRef.path
        return try {
            docRef.update(
                mapOf(
                    "status" to nextStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun loadLocalMeta(): Map<String, LocalChartCircleMeta> = runCatching {
        if (!localFile.exists()) return emptyMap()
        val arr = JSONArray(localFile.readText())
        buildMap {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cid = o.optString("chartId").takeIf { it.isNotBlank() } ?: continue
                put(
                    cid,
                    LocalChartCircleMeta(
                        chartId = cid,
                        locationCity = o.optString("locationCity", ""),
                        goalsAndDreams = o.optString("goalsAndDreams", ""),
                        energeticOffering = o.optString("energeticOffering", ""),
                        seekingSupport = o.optString("seekingSupport", ""),
                        openForExchange = o.optBoolean("openForExchange", true),
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    private fun persistLocalMeta(map: Map<String, LocalChartCircleMeta>) {
        val arr = JSONArray()
        map.values.forEach { m ->
            arr.put(JSONObject().apply {
                put("chartId", m.chartId)
                put("locationCity", m.locationCity)
                put("goalsAndDreams", m.goalsAndDreams)
                put("energeticOffering", m.energeticOffering)
                put("seekingSupport", m.seekingSupport)
                put("openForExchange", m.openForExchange)
            })
        }
        localFile.writeText(arr.toString())
    }
}
