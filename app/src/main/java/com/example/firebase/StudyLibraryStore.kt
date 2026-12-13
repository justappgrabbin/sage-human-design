package com.example.firebase

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class ClaimOutcomeStatus(val wire: String, val label: String) {
    PENDING("pending", "Pending Test"),
    CONFIRMED("confirmed", "Confirmed"),
    PARTIAL("partial", "Partial Match"),
    FALSIFIED("falsified", "Falsified");

    companion object {
        fun fromWire(value: String): ClaimOutcomeStatus =
            entries.firstOrNull { it.wire == value } ?: PENDING
    }
}

enum class LabFrameCategory(val wire: String, val label: String) {
    TROPICAL("tropical", "Tropical"),
    DRACONIC_MEAN("draconicMean", "Drac. Mean (Indiv.)"),
    DRACONIC_TRUE("draconicTrue", "Drac. True (Ego)"),
    SIDEREAL_FAGAN("siderealFagan", "Fagan Sidereal (Mind)"),
    PROGRESSION("progression", "Progressions"),
    TRANSIT("transit", "Transits"),
    LIFE_COACH("lifeCoach", "Life Coach"),
    BOOLEAN_SQUARE("booleanSquare", "Boolean / Magic Sq.");

    companion object {
        fun fromWire(value: String): LabFrameCategory =
            entries.firstOrNull { it.wire == value } ?: TROPICAL
    }
}

data class StudyReferenceDoc(
    val id: String,
    val title: String,
    val mimeType: String, // "application/pdf" or "text/plain"
    val storedFileName: String?,
    val textContent: String,
    val byteSize: Long,
    val enabled: Boolean,
    val addedAtMs: Long,
)

data class ClaimTrial(
    val id: String,
    val chartId: String,
    val frameCategory: LabFrameCategory,
    val claimStatement: String,
    val observableCriterion: String,
    val confidencePct: Int,
    val status: ClaimOutcomeStatus,
    val evidenceNotes: String,
    val createdAtMs: Long,
    val resolvedAtMs: Long?,
)

data class FrameAccuracyRow(
    val category: LabFrameCategory,
    val total: Int,
    val resolved: Int,
    val confirmed: Int,
    val partial: Int,
    val falsified: Int,
) {
    val weightedAccuracyPct: Int?
        get() = if (resolved == 0) null
        else (((confirmed + partial * 0.5) / resolved.toDouble()) * 100.0).toInt()
}

data class ScienceCalibrationSummary(
    val totalClaims: Int,
    val resolvedClaims: Int,
    val overallAccuracyPct: Int?,
    val avgConfidenceResolvedPct: Int?,
    val perFrame: List<FrameAccuracyRow>,
)

class StudyLibraryStore(context: Context) {
    private val appContext = context.applicationContext
    private val baseDir = File(appContext.filesDir, "study_library").apply { mkdirs() }
    private val indexFile = File(baseDir, "study_library_index.json")
    private val lock = Any()

    private data class Snapshot(
        val docs: List<StudyReferenceDoc> = emptyList(),
        val claims: List<ClaimTrial> = emptyList(),
    )

    private val state = MutableStateFlow(load())

    val docsFlow: Flow<List<StudyReferenceDoc>> = state.map { it.docs.sortedByDescending { d -> d.addedAtMs } }

    fun observeClaims(chartId: String): Flow<List<ClaimTrial>> = state.map { snap ->
        snap.claims.filter { it.chartId == chartId }.sortedByDescending { it.createdAtMs }
    }

    fun getEnabledDocsSnapshot(): List<StudyReferenceDoc> = state.value.docs.filter { it.enabled }

    fun readDocBytes(doc: StudyReferenceDoc): ByteArray? {
        val name = doc.storedFileName ?: return null
        val file = File(baseDir, name)
        return if (file.exists()) file.readBytes() else null
    }

    fun addNoteDoc(title: String, body: String): StudyReferenceDoc {
        val id = UUID.randomUUID().toString().replace("-", "").take(16)
        val cleanTitle = title.trim().ifEmpty { "Study Note" }.take(120)
        val cleanBody = body.trim().take(48_000)
        val doc = StudyReferenceDoc(
            id = id,
            title = cleanTitle,
            mimeType = "text/plain",
            storedFileName = null,
            textContent = cleanBody,
            byteSize = cleanBody.toByteArray().size.toLong(),
            enabled = true,
            addedAtMs = System.currentTimeMillis(),
        )
        mutate { it.copy(docs = it.docs + doc) }
        return doc
    }

    fun importDocumentUri(uri: Uri): Result<StudyReferenceDoc> = runCatching {
        val cr = appContext.contentResolver
        var displayName = "Imported Reference"
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
            }
        }
        val detectedMime = cr.getType(uri) ?: if (displayName.endsWith(".pdf", true)) "application/pdf" else "text/plain"
        val isPdf = detectedMime.contains("pdf", ignoreCase = true) || displayName.endsWith(".pdf", true)
        val rawBytes = cr.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected file.")
        require(rawBytes.size <= 18 * 1024 * 1024) {
            "File exceeds 18 MB inline Gemini limit. Split large PDFs into chapters before importing."
        }

        val id = UUID.randomUUID().toString().replace("-", "").take(16)
        val doc = if (isPdf) {
            val fileName = "$id.pdf"
            File(baseDir, fileName).writeBytes(rawBytes)
            StudyReferenceDoc(
                id = id,
                title = displayName.take(120),
                mimeType = "application/pdf",
                storedFileName = fileName,
                textContent = "",
                byteSize = rawBytes.size.toLong(),
                enabled = true,
                addedAtMs = System.currentTimeMillis(),
            )
        } else {
            val text = rawBytes.decodeToString().take(48_000)
            StudyReferenceDoc(
                id = id,
                title = displayName.take(120),
                mimeType = "text/plain",
                storedFileName = null,
                textContent = text,
                byteSize = text.toByteArray().size.toLong(),
                enabled = true,
                addedAtMs = System.currentTimeMillis(),
            )
        }
        mutate { it.copy(docs = it.docs + doc) }
        doc
    }

    fun toggleDocEnabled(docId: String, enabled: Boolean) {
        mutate { snap ->
            snap.copy(docs = snap.docs.map { if (it.id == docId) it.copy(enabled = enabled) else it })
        }
    }

    fun deleteDoc(docId: String) {
        mutate { snap ->
            val target = snap.docs.firstOrNull { it.id == docId }
            target?.storedFileName?.let { File(baseDir, it).delete() }
            snap.copy(docs = snap.docs.filterNot { it.id == docId })
        }
    }

    fun addClaimTrial(
        chartId: String,
        frameCategory: LabFrameCategory,
        claimStatement: String,
        observableCriterion: String,
        confidencePct: Int,
        status: ClaimOutcomeStatus = ClaimOutcomeStatus.PENDING,
        evidenceNotes: String = "",
    ): ClaimTrial {
        val now = System.currentTimeMillis()
        val claim = ClaimTrial(
            id = UUID.randomUUID().toString().replace("-", "").take(16),
            chartId = chartId,
            frameCategory = frameCategory,
            claimStatement = claimStatement.trim().take(500),
            observableCriterion = observableCriterion.trim().take(400),
            confidencePct = confidencePct.coerceIn(5, 100),
            status = status,
            evidenceNotes = evidenceNotes.trim().take(800),
            createdAtMs = now,
            resolvedAtMs = if (status == ClaimOutcomeStatus.PENDING) null else now,
        )
        mutate { it.copy(claims = it.claims + claim) }
        return claim
    }

    fun resolveClaimTrial(
        claimId: String,
        status: ClaimOutcomeStatus,
        evidenceNotes: String,
    ) {
        val now = System.currentTimeMillis()
        mutate { snap ->
            snap.copy(
                claims = snap.claims.map { c ->
                    if (c.id != claimId) c
                    else c.copy(
                        status = status,
                        evidenceNotes = evidenceNotes.trim().take(800),
                        resolvedAtMs = if (status == ClaimOutcomeStatus.PENDING) null else now,
                    )
                }
            )
        }
    }

    fun deleteClaimTrial(claimId: String) {
        mutate { snap -> snap.copy(claims = snap.claims.filterNot { it.id == claimId }) }
    }

    companion object {
        fun computeCalibration(claims: List<ClaimTrial>): ScienceCalibrationSummary {
            val resolved = claims.filter { it.status != ClaimOutcomeStatus.PENDING }
            val confirmed = resolved.count { it.status == ClaimOutcomeStatus.CONFIRMED }
            val partial = resolved.count { it.status == ClaimOutcomeStatus.PARTIAL }
            val overall = if (resolved.isEmpty()) null
            else (((confirmed + partial * 0.5) / resolved.size.toDouble()) * 100.0).toInt()
            val avgConf = if (resolved.isEmpty()) null
            else resolved.map { it.confidencePct }.average().toInt()

            val perFrame = LabFrameCategory.entries.map { cat ->
                val catClaims = claims.filter { it.frameCategory == cat }
                val catResolved = catClaims.filter { it.status != ClaimOutcomeStatus.PENDING }
                FrameAccuracyRow(
                    category = cat,
                    total = catClaims.size,
                    resolved = catResolved.size,
                    confirmed = catResolved.count { it.status == ClaimOutcomeStatus.CONFIRMED },
                    partial = catResolved.count { it.status == ClaimOutcomeStatus.PARTIAL },
                    falsified = catResolved.count { it.status == ClaimOutcomeStatus.FALSIFIED },
                )
            }.filter { it.total > 0 }

            return ScienceCalibrationSummary(
                totalClaims = claims.size,
                resolvedClaims = resolved.size,
                overallAccuracyPct = overall,
                avgConfidenceResolvedPct = avgConf,
                perFrame = perFrame,
            )
        }

        fun buildCalibrationSummaryForAi(claims: List<ClaimTrial>): String {
            if (claims.isEmpty()) return "No empirical Science Lab claims logged yet."
            val summary = computeCalibration(claims)
            return buildString {
                appendLine("EMPIRICAL SCIENCE LAB CALIBRATION (${summary.resolvedClaims}/${summary.totalClaims} claims resolved, Weighted Hit Rate=${summary.overallAccuracyPct?.let { "$it%" } ?: "N/A"}, Avg Predicted Confidence=${summary.avgConfidenceResolvedPct?.let { "$it%" } ?: "N/A"}):")
                summary.perFrame.forEach { row ->
                    appendLine("• ${row.category.label}: ${row.confirmed} confirmed, ${row.partial} partial, ${row.falsified} falsified (${row.weightedAccuracyPct?.let { "$it% accuracy" } ?: "pending"})")
                }
                val recentResolved = claims.filter { it.status != ClaimOutcomeStatus.PENDING }.take(6)
                if (recentResolved.isNotEmpty()) {
                    appendLine("Recent Empirical Outcomes:")
                    recentResolved.forEach { c ->
                        appendLine("- [${c.frameCategory.label} -> ${c.status.label} @ ${c.confidencePct}%] Claim: ${c.claimStatement} | Evidence: ${c.evidenceNotes.ifBlank { "No notes" }}")
                    }
                }
            }
        }
    }

    private fun mutate(transform: (Snapshot) -> Snapshot) {
        synchronized(lock) {
            val next = transform(state.value)
            state.value = next
            save(next)
        }
    }

    private fun load(): Snapshot = runCatching {
        if (!indexFile.exists()) return Snapshot()
        val root = JSONObject(indexFile.readText())
        val docsArr = root.optJSONArray("docs") ?: JSONArray()
        val docs = (0 until docsArr.length()).map { i ->
            val o = docsArr.getJSONObject(i)
            StudyReferenceDoc(
                id = o.getString("id"),
                title = o.getString("title"),
                mimeType = o.optString("mimeType", "text/plain"),
                storedFileName = o.optString("storedFileName").takeIf { it.isNotBlank() },
                textContent = o.optString("textContent", ""),
                byteSize = o.optLong("byteSize", 0L),
                enabled = o.optBoolean("enabled", true),
                addedAtMs = o.optLong("addedAtMs", 0L),
            )
        }
        val claimsArr = root.optJSONArray("claims") ?: JSONArray()
        val claims = (0 until claimsArr.length()).map { i ->
            val o = claimsArr.getJSONObject(i)
            ClaimTrial(
                id = o.getString("id"),
                chartId = o.getString("chartId"),
                frameCategory = LabFrameCategory.fromWire(o.optString("frameCategory", "tropical")),
                claimStatement = o.getString("claimStatement"),
                observableCriterion = o.optString("observableCriterion", ""),
                confidencePct = o.optInt("confidencePct", 70),
                status = ClaimOutcomeStatus.fromWire(o.optString("status", "pending")),
                evidenceNotes = o.optString("evidenceNotes", ""),
                createdAtMs = o.optLong("createdAtMs", 0L),
                resolvedAtMs = if (o.has("resolvedAtMs") && !o.isNull("resolvedAtMs")) o.getLong("resolvedAtMs") else null,
            )
        }
        Snapshot(docs, claims)
    }.getOrDefault(Snapshot())

    private fun save(snap: Snapshot) {
        val root = JSONObject()
        root.put("docs", JSONArray().apply {
            snap.docs.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("mimeType", d.mimeType)
                    put("storedFileName", d.storedFileName ?: "")
                    put("textContent", d.textContent)
                    put("byteSize", d.byteSize)
                    put("enabled", d.enabled)
                    put("addedAtMs", d.addedAtMs)
                })
            }
        })
        root.put("claims", JSONArray().apply {
            snap.claims.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("chartId", c.chartId)
                    put("frameCategory", c.frameCategory.wire)
                    put("claimStatement", c.claimStatement)
                    put("observableCriterion", c.observableCriterion)
                    put("confidencePct", c.confidencePct)
                    put("status", c.status.wire)
                    put("evidenceNotes", c.evidenceNotes)
                    put("createdAtMs", c.createdAtMs)
                    if (c.resolvedAtMs != null) put("resolvedAtMs", c.resolvedAtMs)
                })
            }
        })
        indexFile.writeText(root.toString())
    }
}
