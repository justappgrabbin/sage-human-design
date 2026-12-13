package com.example.firebase

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class LocalHumanDesignRepository(
    context: Context,
) : HumanDesignStore {
    private val storeFile = File(context.applicationContext.filesDir, "local_human_design_store.json")
    private val lock = Any()

    private data class Snapshot(
        val charts: List<SavedChart> = emptyList(),
        val experiments: List<SelfExperimentEntry> = emptyList(),
        val consultations: List<ConsultationMessage> = emptyList(),
        val manuals: List<SelfManualProfile> = emptyList(),
    )

    private val state = MutableStateFlow(loadFromDisk())

    override fun observeCharts(userId: String): Flow<List<SavedChart>> =
        state.map { snap ->
            snap.charts.sortedWith(
                compareByDescending<SavedChart> { it.primaryChart }
                    .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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
    ): Result<String> = runCatching {
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
        val now = Timestamp.now()
        val entry = SavedChart(
            id = id,
            userId = userId,
            name = name.trim().take(80),
            birthDate = birthDate,
            birthTime = birthTime,
            timezoneId = timezoneId.trim().take(80),
            utcOffsetMinutes = utcOffsetMinutes.toLong(),
            uncertaintyMinutes = uncertaintyMinutes.toLong(),
            nodeMode = nodeMode.wireValue,
            placeLabel = placeLabel?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
            primaryChart = primaryChart,
            createdAt = now,
            updatedAt = now,
        )
        mutate { snap ->
            snap.copy(charts = snap.charts + entry)
        }
        id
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
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        mutate { snap ->
            snap.copy(
                charts = snap.charts.map { ch ->
                    if (ch.id != chartId) ch
                    else ch.copy(
                        name = name.trim().take(80),
                        birthDate = birthDate,
                        birthTime = birthTime,
                        timezoneId = timezoneId.trim().take(80),
                        utcOffsetMinutes = utcOffsetMinutes.toLong(),
                        uncertaintyMinutes = uncertaintyMinutes.toLong(),
                        nodeMode = nodeMode.wireValue,
                        placeLabel = placeLabel?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                        primaryChart = primaryChart,
                        updatedAt = now,
                    )
                }
            )
        }
    }

    override suspend fun deleteChart(userId: String, chartId: String): Result<Unit> = runCatching {
        mutate { snap ->
            snap.copy(
                charts = snap.charts.filterNot { it.id == chartId },
                experiments = snap.experiments.filterNot { it.chartId == chartId },
                consultations = snap.consultations.filterNot { it.chartId == chartId },
                manuals = snap.manuals.filterNot { it.chartId == chartId },
            )
        }
    }

    override fun observeExperiments(userId: String, chartId: String): Flow<List<SelfExperimentEntry>> =
        state.map { snap ->
            snap.experiments
                .filter { it.chartId == chartId }
                .sortedWith(
                    compareBy<SelfExperimentEntry> { it.dayNumber }
                        .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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
    ): Result<String> = runCatching {
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
        val now = Timestamp.now()
        val entry = SelfExperimentEntry(
            id = id,
            userId = userId,
            chartId = chartId,
            dayNumber = dayNumber.toLong(),
            hypothesis = hypothesis.trim().take(400),
            context = contextText.trim().take(500),
            somaticSignal = somaticSignal.trim().take(400),
            actionTaken = actionTaken.trim().take(500),
            outcome = outcome.trim().take(500),
            verdict = verdict.wireValue,
            createdAt = now,
            updatedAt = now,
        )
        mutate { snap -> snap.copy(experiments = snap.experiments + entry) }
        id
    }

    override suspend fun updateExperimentOutcome(
        userId: String,
        experimentId: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        mutate { snap ->
            snap.copy(
                experiments = snap.experiments.map { exp ->
                    if (exp.id != experimentId) exp
                    else exp.copy(outcome = outcome.trim().take(500), verdict = verdict.wireValue, updatedAt = now)
                }
            )
        }
    }

    override suspend fun deleteExperiment(userId: String, experimentId: String): Result<Unit> = runCatching {
        mutate { snap -> snap.copy(experiments = snap.experiments.filterNot { it.id == experimentId }) }
    }

    override fun observeConsultations(userId: String, chartId: String): Flow<List<ConsultationMessage>> =
        state.map { snap ->
            snap.consultations
                .filter { it.chartId == chartId }
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    override suspend fun addConsultationMessage(
        userId: String,
        chartId: String,
        role: String,
        content: String,
        mapContext: String?,
    ): Result<String> = runCatching {
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
        val now = Timestamp.now()
        val msg = ConsultationMessage(
            id = id,
            userId = userId,
            chartId = chartId,
            role = role,
            content = content.trim().take(16000),
            mapContext = mapContext?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
            createdAt = now,
        )
        mutate { snap -> snap.copy(consultations = snap.consultations + msg) }
        id
    }

    override suspend fun clearConsultations(userId: String, messageIds: List<String>): Result<Unit> = runCatching {
        val idSet = messageIds.toSet()
        mutate { snap -> snap.copy(consultations = snap.consultations.filterNot { idSet.contains(it.id) }) }
    }

    override fun observeSelfManuals(userId: String, chartId: String): Flow<List<SelfManualProfile>> =
        state.map { snap ->
            snap.manuals
                .filter { it.chartId == chartId }
                .sortedByDescending { it.version }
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
    ): Result<String> = runCatching {
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
        val now = Timestamp.now()
        val manual = SelfManualProfile(
            id = id,
            userId = userId,
            chartId = chartId,
            version = version.toLong(),
            title = title.trim().take(160).ifEmpty { "Personal Self-Manual V$version" },
            valueHierarchy = valueHierarchy.trim().take(3000).ifEmpty { "Pending calibration" },
            decisionPrinciples = decisionPrinciples.trim().take(3000).ifEmpty { "Follow Inner Authority" },
            coreTension = coreTension.trim().take(2000).ifEmpty { "Autonomy vs Security" },
            operatingQuestions = operatingQuestions.trim().take(2000).ifEmpty { "What am I protecting right now?" },
            fullMarkdown = fullMarkdown.trim().take(24000).ifEmpty { title },
            consentedForChoiceSupport = consentedForChoiceSupport,
            createdAt = now,
            updatedAt = now,
        )
        mutate { snap -> snap.copy(manuals = snap.manuals + manual) }
        id
    }

    override suspend fun deleteSelfManual(userId: String, manualId: String): Result<Unit> = runCatching {
        mutate { snap -> snap.copy(manuals = snap.manuals.filterNot { it.id == manualId }) }
    }

    private fun mutate(transform: (Snapshot) -> Snapshot) {
        synchronized(lock) {
            val updated = transform(state.value)
            state.value = updated
            saveToDisk(updated)
        }
    }

    private fun loadFromDisk(): Snapshot = runCatching {
        if (!storeFile.exists()) return Snapshot()
        val root = JSONObject(storeFile.readText())
        val chartsArr = root.optJSONArray("charts") ?: JSONArray()
        val charts = (0 until chartsArr.length()).map { idx ->
            val o = chartsArr.getJSONObject(idx)
            SavedChart(
                id = o.getString("id"),
                userId = o.optString("userId", "local-guest"),
                name = o.getString("name"),
                birthDate = o.getString("birthDate"),
                birthTime = o.getString("birthTime"),
                timezoneId = o.getString("timezoneId"),
                utcOffsetMinutes = o.getLong("utcOffsetMinutes"),
                uncertaintyMinutes = o.getLong("uncertaintyMinutes"),
                nodeMode = o.optString("nodeMode", "true"),
                placeLabel = o.optString("placeLabel").takeIf { it.isNotBlank() },
                primaryChart = o.optBoolean("primaryChart", false),
                createdAt = Timestamp(o.optLong("createdSec", 0L), 0),
                updatedAt = Timestamp(o.optLong("updatedSec", 0L), 0),
            )
        }
        val expArr = root.optJSONArray("experiments") ?: JSONArray()
        val exps = (0 until expArr.length()).map { idx ->
            val o = expArr.getJSONObject(idx)
            SelfExperimentEntry(
                id = o.getString("id"),
                userId = o.optString("userId", "local-guest"),
                chartId = o.getString("chartId"),
                dayNumber = o.optLong("dayNumber", 1L),
                hypothesis = o.optString("hypothesis"),
                context = o.optString("context"),
                somaticSignal = o.optString("somaticSignal"),
                actionTaken = o.optString("actionTaken"),
                outcome = o.optString("outcome"),
                verdict = o.optString("verdict", "observing"),
                createdAt = Timestamp(o.optLong("createdSec", 0L), 0),
                updatedAt = Timestamp(o.optLong("updatedSec", 0L), 0),
            )
        }
        val consArr = root.optJSONArray("consultations") ?: JSONArray()
        val cons = (0 until consArr.length()).map { idx ->
            val o = consArr.getJSONObject(idx)
            ConsultationMessage(
                id = o.getString("id"),
                userId = o.optString("userId", "local-guest"),
                chartId = o.getString("chartId"),
                role = o.getString("role"),
                content = o.getString("content"),
                mapContext = o.optString("mapContext").takeIf { it.isNotBlank() },
                createdAt = Timestamp(o.optLong("createdSec", 0L), 0),
            )
        }
        val manArr = root.optJSONArray("manuals") ?: JSONArray()
        val manuals = (0 until manArr.length()).map { idx ->
            val o = manArr.getJSONObject(idx)
            SelfManualProfile(
                id = o.getString("id"),
                userId = o.optString("userId", "local-guest"),
                chartId = o.getString("chartId"),
                version = o.optLong("version", 1L),
                title = o.optString("title"),
                valueHierarchy = o.optString("valueHierarchy"),
                decisionPrinciples = o.optString("decisionPrinciples"),
                coreTension = o.optString("coreTension"),
                operatingQuestions = o.optString("operatingQuestions"),
                fullMarkdown = o.optString("fullMarkdown"),
                consentedForChoiceSupport = o.optBoolean("consentedForChoiceSupport", false),
                createdAt = Timestamp(o.optLong("createdSec", 0L), 0),
                updatedAt = Timestamp(o.optLong("updatedSec", 0L), 0),
            )
        }
        Snapshot(charts, exps, cons, manuals)
    }.getOrDefault(Snapshot())

    private fun saveToDisk(snapshot: Snapshot) {
        val root = JSONObject()
        root.put("charts", JSONArray().apply {
            snapshot.charts.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("userId", c.userId)
                    put("name", c.name)
                    put("birthDate", c.birthDate)
                    put("birthTime", c.birthTime)
                    put("timezoneId", c.timezoneId)
                    put("utcOffsetMinutes", c.utcOffsetMinutes)
                    put("uncertaintyMinutes", c.uncertaintyMinutes)
                    put("nodeMode", c.nodeMode)
                    put("placeLabel", c.placeLabel ?: "")
                    put("primaryChart", c.primaryChart)
                    put("createdSec", c.createdAt?.seconds ?: 0L)
                    put("updatedSec", c.updatedAt?.seconds ?: 0L)
                })
            }
        })
        root.put("experiments", JSONArray().apply {
            snapshot.experiments.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("userId", e.userId)
                    put("chartId", e.chartId)
                    put("dayNumber", e.dayNumber)
                    put("hypothesis", e.hypothesis)
                    put("context", e.context)
                    put("somaticSignal", e.somaticSignal)
                    put("actionTaken", e.actionTaken)
                    put("outcome", e.outcome)
                    put("verdict", e.verdict)
                    put("createdSec", e.createdAt?.seconds ?: 0L)
                    put("updatedSec", e.updatedAt?.seconds ?: 0L)
                })
            }
        })
        root.put("consultations", JSONArray().apply {
            snapshot.consultations.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("userId", m.userId)
                    put("chartId", m.chartId)
                    put("role", m.role)
                    put("content", m.content)
                    put("mapContext", m.mapContext ?: "")
                    put("createdSec", m.createdAt?.seconds ?: 0L)
                })
            }
        })
        root.put("manuals", JSONArray().apply {
            snapshot.manuals.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("userId", m.userId)
                    put("chartId", m.chartId)
                    put("version", m.version)
                    put("title", m.title)
                    put("valueHierarchy", m.valueHierarchy)
                    put("decisionPrinciples", m.decisionPrinciples)
                    put("coreTension", m.coreTension)
                    put("operatingQuestions", m.operatingQuestions)
                    put("fullMarkdown", m.fullMarkdown)
                    put("consentedForChoiceSupport", m.consentedForChoiceSupport)
                    put("createdSec", m.createdAt?.seconds ?: 0L)
                    put("updatedSec", m.updatedAt?.seconds ?: 0L)
                })
            }
        })
        storeFile.writeText(root.toString())
    }
}
