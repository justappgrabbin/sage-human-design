package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.CalculatedChart
import com.example.engine.ResonanceMatchResult
import com.example.engine.SecondaryProgressionResult
import com.example.engine.ZodiacFrame
import com.example.firebase.ClaimTrial
import com.example.firebase.ConsultationMessage
import com.example.firebase.HumanDesignStore
import com.example.firebase.LabFrameCategory
import com.example.firebase.SelfManualProfile
import com.example.firebase.StudyLibraryStore
import com.example.firebase.StudyReferenceDoc
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.Part
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiConsultantViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ConsultantMode(val label: String, val subtitle: String) {
    CHART_READER(
        "Chart & Multi-Frame",
        "Strict 3-layer Human Design & Draconic/Sidereal/Boolean readings grounded in your active charts and Study Library PDFs."
    ),
    LIFE_COACH(
        "Life Coach & Claims",
        "Practical weekly coaching calibrated by your Inner Authority, Science Lab hit-rates, and testable behavioral claims."
    ),
    MIMO_INTERVIEW(
        "Self-Manual Interview",
        "Mimo-inspired documentary interview exploring turning points and real trade-offs to synthesize your Personal Self-Manual."
    ),
    CHOICE_ASSISTANT(
        "Choice Assistant",
        "Structural decision analysis combining your Inner Authority with your consented Self-Manual value hierarchy."
    ),
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class DraftSelfManual(
    val version: Int,
    val title: String,
    val valueHierarchy: String,
    val decisionPrinciples: String,
    val coreTension: String,
    val operatingQuestions: String,
    val fullMarkdown: String,
)

data class ResonanceDistilledDraft(
    val locationCity: String,
    val goalsAndDreams: String,
    val energeticOffering: String,
    val seekingSupport: String,
)

data class AiConsultantUiState(
    val mode: ConsultantMode = ConsultantMode.CHART_READER,
    val messages: List<ConsultationMessage> = emptyList(),
    val streamState: AiStreamState = AiStreamState.Idle,
    val draftSelfManual: DraftSelfManual? = null,
    val isSynthesizingManual: Boolean = false,
    val draftResonanceProfile: ResonanceDistilledDraft? = null,
    val isDistillingResonance: Boolean = false,
    val savedManuals: List<SelfManualProfile> = emptyList(),
    val studyDocs: List<StudyReferenceDoc> = emptyList(),
    val claims: List<ClaimTrial> = emptyList(),
    val infoMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiConsultantViewModel(
    private val userId: String,
    private val repository: HumanDesignStore,
    private val studyLibrary: StudyLibraryStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiConsultantUiState())
    val uiState: StateFlow<AiConsultantUiState> = _uiState.asStateFlow()

    private val chartIdFlow = MutableStateFlow<String?>(null)
    private var currentChart: CalculatedChart? = null
    private var currentFrameCharts: Map<ZodiacFrame, CalculatedChart> = emptyMap()
    private var currentProgression: SecondaryProgressionResult? = null

    private fun buildTextModel(modelName: String, level: ThinkingLevel, systemText: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemText) },
        )

    private val selfManualSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Personal Self-Manual title tailored to the person (avoid cliches)."),
                "valueHierarchy" to Schema.string("Ordered Top 3 values with personal definitions, destination goals vs non-negotiable vetoes vs instrumental values."),
                "decisionPrinciples" to Schema.string("3–5 concrete decision principles and 3 observable behavior criteria."),
                "coreTension" to Schema.string("Central constructive tension, 2–3 strength-derived blind spots/risks, and gentle calibration."),
                "operatingQuestions" to Schema.string("4–6 recurring personal operating questions for major choices."),
                "fullMarkdown" to Schema.string("Complete structured documentary Self-Manual in Markdown (overview, core portrait, value deep analysis, tensions, development tasks, OS questions, and non-diagnostic disclaimer)."),
            )
        )
    }

    private fun buildManualSchemaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                responseMimeType = "application/json"
                responseSchema = selfManualSchema
                maxOutputTokens = 4096
            },
        )

    private val primaryManualModel by lazy { buildManualSchemaModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackManualModel by lazy { buildManualSchemaModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val resonanceProfileSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "locationCity" to Schema.string("City and region/timezone hint mentioned by the user or inferred from birth place."),
                "goalsAndDreams" to Schema.string("1-3 concise sentences capturing the person's active goals, creative dreams, and developmental direction learned from coaching."),
                "energeticOffering" to Schema.string("What unique Human Design potential, insight, motor/conceptual strength, or lived skill they can offer others in an energetic exchange."),
                "seekingSupport" to Schema.string("What complementary grounding, open-center reflection, or collaborative support they are genuinely seeking."),
            )
        )
    }

    private fun buildResonanceSchemaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                responseMimeType = "application/json"
                responseSchema = resonanceProfileSchema
                maxOutputTokens = 1024
            },
        )

    private val primaryResonanceModel by lazy { buildResonanceSchemaModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackResonanceModel by lazy { buildResonanceSchemaModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    init {
        viewModelScope.launch {
            chartIdFlow
                .flatMapLatest { cid ->
                    if (cid.isNullOrBlank()) flowOf(emptyList())
                    else repository.observeConsultations(userId, cid)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiState.update { it.copy(streamState = AiStreamState.Error(e.localizedMessage ?: "Failed to sync messages.")) }
                }
                .collectLatest { msgs ->
                    _uiState.update { it.copy(messages = msgs) }
                }
        }

        viewModelScope.launch {
            chartIdFlow
                .flatMapLatest { cid ->
                    if (cid.isNullOrBlank()) flowOf(emptyList())
                    else repository.observeSelfManuals(userId, cid)
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collectLatest { manuals ->
                    _uiState.update { it.copy(savedManuals = manuals) }
                }
        }

        viewModelScope.launch {
            studyLibrary.docsFlow.collectLatest { docs ->
                _uiState.update { it.copy(studyDocs = docs) }
            }
        }

        viewModelScope.launch {
            chartIdFlow
                .flatMapLatest { cid ->
                    if (cid.isNullOrBlank()) flowOf(emptyList())
                    else studyLibrary.observeClaims(cid)
                }
                .collectLatest { claims ->
                    _uiState.update { it.copy(claims = claims) }
                }
        }
    }

    fun bindChart(
        chartId: String?,
        chart: CalculatedChart?,
        frameCharts: Map<ZodiacFrame, CalculatedChart> = emptyMap(),
        progression: SecondaryProgressionResult? = null,
    ) {
        currentChart = chart
        currentFrameCharts = frameCharts
        currentProgression = progression
        if (chartId != chartIdFlow.value) {
            chartIdFlow.value = chartId
            _uiState.update { it.copy(draftSelfManual = null, streamState = AiStreamState.Idle) }
        }
    }

    fun setMode(mode: ConsultantMode) {
        _uiState.update { it.copy(mode = mode, streamState = AiStreamState.Idle) }
    }

    fun importStudyDocument(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { studyLibrary.importDocumentUri(uri) }
            result.onSuccess { doc ->
                _uiState.update { it.copy(infoMessage = "Added '${doc.title}' to active Gemini Study Library.") }
            }.onFailure { err ->
                _uiState.update { it.copy(infoMessage = err.localizedMessage ?: "Import failed.") }
            }
        }
    }

    fun addStudyNote(title: String, body: String) {
        if (body.isBlank()) return
        val doc = studyLibrary.addNoteDoc(title, body)
        _uiState.update { it.copy(infoMessage = "Saved note '${doc.title}' for Gemini grounding.") }
    }

    fun toggleStudyDoc(docId: String, enabled: Boolean) {
        studyLibrary.toggleDocEnabled(docId, enabled)
    }

    fun deleteStudyDoc(docId: String) {
        studyLibrary.deleteDoc(docId)
    }

    fun sendUserMessage(text: String) {
        val clean = text.trim()
        val cid = chartIdFlow.value ?: return
        val chart = currentChart ?: return
        if (clean.isEmpty() || _uiState.value.streamState is AiStreamState.Loading || _uiState.value.streamState is AiStreamState.Streaming) {
            return
        }

        val currentMode = _uiState.value.mode
        val priorMessages = _uiState.value.messages.takeLast(14)
        val activeManual = _uiState.value.savedManuals.firstOrNull { it.consentedForChoiceSupport }
        val activeClaims = _uiState.value.claims

        viewModelScope.launch {
            _uiState.update { it.copy(streamState = AiStreamState.Loading) }
            repository.addConsultationMessage(
                userId = userId,
                chartId = cid,
                role = "user",
                content = clean,
                mapContext = currentMode.label,
            )

            val enabledDocs = withContext(Dispatchers.IO) { studyLibrary.getEnabledDocsSnapshot() }
            val textNotesBlock = buildString {
                val txtDocs = enabledDocs.filter { it.mimeType != "application/pdf" && it.textContent.isNotBlank() }
                if (txtDocs.isNotEmpty()) {
                    appendLine("ATTACHED STUDY NOTES & REFERENCE EXCERPTS (Cite directly; never invent quotes):")
                    txtDocs.forEach { d ->
                        appendLine("=== ${d.title} ===")
                        appendLine(d.textContent.take(12_000))
                    }
                }
            }
            val pdfParts: List<Part> = withContext(Dispatchers.IO) {
                var remainingBytes = 15 * 1024 * 1024
                enabledDocs
                    .filter { it.mimeType == "application/pdf" }
                    .mapNotNull { doc ->
                        val bytes = studyLibrary.readDocBytes(doc) ?: return@mapNotNull null
                        if (bytes.size > remainingBytes) return@mapNotNull null
                        remainingBytes -= bytes.size
                        InlineDataPart(inlineData = bytes, mimeType = "application/pdf", displayName = doc.title)
                    }
            }

            val systemPrompt = buildSystemInstruction(currentMode, chart, activeManual, activeClaims, textNotesBlock)
            val userParts = mutableListOf<Part>().apply {
                addAll(pdfParts)
                add(TextPart(clean))
            }
            val historyContents = priorMessages.map { msg ->
                val role = if (msg.role == "assistant") "model" else "user"
                Content(role = role, parts = listOf(TextPart(msg.content)))
            } + Content(role = "user", parts = userParts)

            val primary = buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
            val fallback = buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

            try {
                val fullText = runWithFallback(primary, fallback) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(historyContents).collect { chunk ->
                        val part = chunk.text
                        if (!part.isNullOrEmpty()) {
                            sb.append(part)
                            _uiState.update { it.copy(streamState = AiStreamState.Streaming(sb.toString())) }
                        }
                    }
                    sb.toString().trim()
                }

                if (fullText.isNotEmpty()) {
                    repository.addConsultationMessage(
                        userId = userId,
                        chartId = cid,
                        role = "assistant",
                        content = fullText,
                        mapContext = currentMode.label,
                    )
                }
                _uiState.update { it.copy(streamState = AiStreamState.Idle) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI consultant timed out", e)
                _uiState.update {
                    it.copy(streamState = AiStreamState.Error("Consultation timed out. Please retry in a moment."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI consultant failed", e)
                _uiState.update {
                    it.copy(streamState = AiStreamState.Error(e.localizedMessage ?: "Consultation request failed."))
                }
            }
        }
    }

    fun analyzeChoiceDilemma(
        dilemma: String,
        optionA: String,
        optionB: String,
        stakeAndCost: String,
    ) {
        val structuredPrompt = buildString {
            appendLine("Structured Choice Support Request:")
            appendLine("- Real dilemma: $dilemma")
            appendLine("- Option A: $optionA")
            appendLine("- Option B: $optionB")
            if (stakeAndCost.isNotBlank()) appendLine("- Known fears/costs/context: $stakeAndCost")
            appendLine()
            appendLine("Deliver the Choice Assistant format strictly:")
            appendLine("1. One-Sentence Recommendation + Confidence (High / Medium / Low)")
            appendLine("2. The Real Question Underneath (what cost exchanges for what)")
            appendLine("3. Why It Aligns (anchored in Inner Authority + consented Self-Manual values; explicitly state BOTH the cost of the recommended option AND what genuinely draws me to the alternative)")
            appendLine("4. Gentle Anti-Rationalization Challenge (check fear/escape/social expectation without lecturing)")
            appendLine("5. What Evidence Would Disconfirm This Recommendation")
            appendLine("6. Minimum Reversible Experiment + Immediate Choice Action")
        }
        setMode(ConsultantMode.CHOICE_ASSISTANT)
        sendUserMessage(structuredPrompt)
    }

    fun synthesizeSelfManualDraft() {
        val chart = currentChart ?: return
        val evidenceTranscript = _uiState.value.messages
            .filter { it.content.isNotBlank() }
            .takeLast(20)
            .joinToString("\n") { "${it.role.uppercase()}: ${it.content}" }

        if (evidenceTranscript.isBlank()) {
            _uiState.update {
                it.copy(infoMessage = "Share at least 1–2 real decisions or turning points in the interview first so your Self-Manual isn't generic.")
            }
            return
        }

        val nextVersion = ((_uiState.value.savedManuals.maxOfOrNull { it.version } ?: 0L) + 1L).toInt()
        val prompt = buildString {
            appendLine("Synthesize a strictly personalized Personal Self-Manual V$nextVersion from the interview evidence below AND Human Design mechanics.")
            appendLine("Rules:")
            appendLine("- Non-therapeutic/non-diagnostic framing only. Never diagnose disorders or invent trauma.")
            appendLine("- Distinguish Destination values vs Non-Negotiable Vetoes vs Instrumental values.")
            appendLine("- Every insight must trace back to concrete choices, costs paid, and observed behaviors in the transcript — zero empty fortune-cookie lines.")
            appendLine()
            appendLine("Chart Summary: ${chart.input.name} | Type: ${chart.type.name} | Strategy: ${chart.type.strategyShort} | Authority: ${chart.authority.name} | Profile: ${chart.profile.code} | Cross: ${chart.incarnationCross.name}")
            appendLine("Defined Channels: ${chart.definedChannels.joinToString { "${it.id} ${it.name}" }.ifEmpty { "None" }}")
            appendLine()
            appendLine("Interview & Reflections Transcript:")
            appendLine(evidenceTranscript)
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizingManual = true, streamState = AiStreamState.Idle) }
            try {
                val jsonText = runWithFallback(primaryManualModel, fallbackManualModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString().trim()
                }
                val obj = JSONObject(jsonText)
                val draft = DraftSelfManual(
                    version = nextVersion,
                    title = obj.optString("title", "Personal Self-Manual V$nextVersion"),
                    valueHierarchy = obj.optString("valueHierarchy"),
                    decisionPrinciples = obj.optString("decisionPrinciples"),
                    coreTension = obj.optString("coreTension"),
                    operatingQuestions = obj.optString("operatingQuestions"),
                    fullMarkdown = obj.optString("fullMarkdown"),
                )
                _uiState.update {
                    it.copy(
                        isSynthesizingManual = false,
                        draftSelfManual = draft,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Self-Manual synthesis timed out", e)
                _uiState.update {
                    it.copy(
                        isSynthesizingManual = false,
                        streamState = AiStreamState.Error("Synthesis timed out. Try again with a shorter transcript."),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Self-Manual synthesis failed", e)
                _uiState.update {
                    it.copy(
                        isSynthesizingManual = false,
                        streamState = AiStreamState.Error(e.localizedMessage ?: "Failed to synthesize Self-Manual."),
                    )
                }
            }
        }
    }

    fun saveConsentedSelfManual(allowChoiceSupportMemory: Boolean) {
        val cid = chartIdFlow.value ?: return
        val draft = _uiState.value.draftSelfManual ?: return
        viewModelScope.launch {
            repository.saveSelfManual(
                userId = userId,
                chartId = cid,
                version = draft.version,
                title = draft.title,
                valueHierarchy = draft.valueHierarchy,
                decisionPrinciples = draft.decisionPrinciples,
                coreTension = draft.coreTension,
                operatingQuestions = draft.operatingQuestions,
                fullMarkdown = draft.fullMarkdown,
                consentedForChoiceSupport = allowChoiceSupportMemory,
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        draftSelfManual = null,
                        infoMessage = if (allowChoiceSupportMemory) {
                            "Saved Self-Manual V${draft.version} with Choice Assistant authorization."
                        } else {
                            "Saved Self-Manual V${draft.version} as document only (excluded from long-term decision memory)."
                        },
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(infoMessage = err.localizedMessage ?: "Save failed.") }
            }
        }
    }

    fun dismissDraftManual() {
        _uiState.update { it.copy(draftSelfManual = null) }
    }

    fun distillResonanceProfileFromCoach() {
        val chart = currentChart ?: return
        val transcript = _uiState.value.messages
            .filter { it.content.isNotBlank() }
            .takeLast(18)
            .joinToString("\n") { "${it.role.uppercase()}: ${it.content}" }
        val activeManual = _uiState.value.savedManuals.firstOrNull { it.consentedForChoiceSupport }
        val multiFrame = AstrologyTranslationEngine.buildMultiFrameAiSummary(currentFrameCharts, currentProgression)

        val prompt = buildString {
            appendLine("Distill a structured Human Design Resonance Beacon profile for this person so the Polymath-style Resonance Network can pair them for genuine mutual energetic exchanges (non-arbitrary matching).")
            appendLine("Active Chart Mechanics:")
            appendLine("- Name: ${chart.input.name} | Type: ${chart.type.name} | Authority: ${chart.authority.name} | Profile: ${chart.profile.code}")
            appendLine("- Incarnation Cross: ${chart.incarnationCross.formatted} (Quarter: ${chart.incarnationCross.quarterName})")
            appendLine("- Defined Channels: ${chart.definedChannels.joinToString { "${it.id} ${it.name}" }.ifEmpty { "None" }}")
            appendLine("- Open Centers: ${chart.undefinedCenters.joinToString { it.displayName }.ifEmpty { "None" }}")
            appendLine("- Birth Location / Timezone: ${chart.input.placeLabel.orEmpty()} (${chart.input.timezoneId})")
            if (multiFrame.isNotBlank()) appendLine(multiFrame.take(1500))
            if (activeManual != null) {
                appendLine("Self-Manual Values: ${activeManual.valueHierarchy}")
                appendLine("Self-Manual Tension: ${activeManual.coreTension}")
            }
            if (transcript.isNotBlank()) {
                appendLine()
                appendLine("Recent Coaching & Reflection Transcript (extract the user's stated goals, dreams, location cues, and growth edges):")
                appendLine(transcript)
            } else {
                appendLine()
                appendLine("No prior coaching messages yet — derive a clear baseline potential, offering, and open-center support wish strictly from the chart mechanics and multi-frame profile.")
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isDistillingResonance = true, infoMessage = null) }
            try {
                val jsonText = runWithFallback(primaryResonanceModel, fallbackResonanceModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString().trim()
                }
                val obj = JSONObject(jsonText)
                val draft = ResonanceDistilledDraft(
                    locationCity = obj.optString("locationCity").ifBlank { chart.input.placeLabel.orEmpty() },
                    goalsAndDreams = obj.optString("goalsAndDreams"),
                    energeticOffering = obj.optString("energeticOffering"),
                    seekingSupport = obj.optString("seekingSupport"),
                )
                _uiState.update {
                    it.copy(
                        isDistillingResonance = false,
                        draftResonanceProfile = draft,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Resonance distillation timed out", e)
                _uiState.update {
                    it.copy(
                        isDistillingResonance = false,
                        infoMessage = "Resonance distillation timed out. Try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Resonance distillation failed", e)
                _uiState.update {
                    it.copy(
                        isDistillingResonance = false,
                        infoMessage = e.localizedMessage ?: "Failed to distill Resonance Beacon.",
                    )
                }
            }
        }
    }

    fun dismissDraftResonanceProfile() {
        _uiState.update { it.copy(draftResonanceProfile = null) }
    }

    fun requestCustomExchangeCoachPlan(match: ResonanceMatchResult) {
        val cand = match.candidate
        val prompt = buildString {
            appendLine("Design a grounded, mutually beneficial Human Design Energetic Exchange Plan between my active chart and my Resonance match ${cand.displayName} (Score: ${match.totalScore}%).")
            appendLine("Match Profile:")
            appendLine("- Type & Authority: ${cand.hdType} · ${cand.authority} · Profile ${cand.profileCode}")
            appendLine("- Incarnation Cross & Quarter: ${cand.incarnationCross} (${cand.incarnationQuarter})")
            appendLine("- Draconic Mean Sun Gate ${cand.draconicMeanSunGate} · Draconic True Sun Gate ${cand.draconicTrueSunGate} · Fagan Sidereal Sun Gate ${cand.faganSunGate}")
            appendLine("- Location Match: ${match.locationMatchNote}")
            appendLine("- Electromagnetic Bridges: ${match.electromagneticChannels.joinToString("; ").ifEmpty { "None (aura-perspective contrast)" }}")
            appendLine("- Harmonic Gate/Line Links: ${match.harmonicGateLineMatches.joinToString("; ").ifEmpty { "Distinct lines" }}")
            appendLine("- Their Goals & Dreams: ${cand.goalsAndDreams.ifBlank { "Shared exploration" }}")
            appendLine("- What They Offer: ${cand.energeticOffering.ifBlank { cand.hdType }}")
            appendLine("- What They Seek: ${cand.seekingSupport.ifBlank { "Aligned feedback" }}")
            appendLine()
            appendLine("Deliver:")
            appendLine("1) Why this connection resonates mechanically & across Draconic/Fagan layers (not arbitrarily)")
            appendLine("2) What I contribute vs what ${cand.displayName} contributes (explicit bilateral energy balance)")
            appendLine("3) A concrete 45-minute first exchange agenda honoring BOTH Inner Authorities + a falsifiable Science Lab test criterion.")
        }
        setMode(ConsultantMode.LIFE_COACH)
        sendUserMessage(prompt)
    }

    fun deleteSelfManual(manualId: String) {
        viewModelScope.launch {
            repository.deleteSelfManual(userId, manualId)
        }
    }

    fun clearHistory() {
        val ids = _uiState.value.messages.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.clearConsultations(userId, ids)
        }
    }

    fun clearInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    private fun buildSystemInstruction(
        mode: ConsultantMode,
        chart: CalculatedChart,
        activeManual: SelfManualProfile?,
        claims: List<ClaimTrial>,
        textNotesBlock: String,
    ): String {
        val chartFactBlock = buildString {
            appendLine("ACTIVE NATAL BODYGRAPH FACTS (Ground truth — never fabricate placements):")
            appendLine("- Name: ${chart.input.name} | Birth: ${chart.input.birthDate} ${chart.input.birthTime} (${chart.input.timezoneId}, ±${chart.input.uncertaintyMinutes}m${if (chart.chinaDstAdvisory) ", China 1986–1991 DST flag" else ""})")
            appendLine("- Type: ${chart.type.name} | Strategy: ${chart.type.strategyShort}")
            appendLine("- Inner Authority: ${chart.authority.name} | Definition: ${chart.definition.name}")
            appendLine("- Profile: ${chart.profile.code} (${chart.profile.name}) | Cross: ${chart.incarnationCross.formatted}")
            appendLine("- Defined Centers (${chart.definedCenters.size}/9): ${chart.definedCenters.joinToString { it.displayName }.ifEmpty { "None" }}")
            appendLine("- Open Centers (${chart.undefinedCenters.size}/9): ${chart.undefinedCenters.joinToString { it.displayName }.ifEmpty { "None" }}")
            appendLine("- Defined Channels: ${chart.definedChannels.joinToString { "${it.id} ${it.name}" }.ifEmpty { "None" }}")
            appendLine("- Variables: ${chart.variables.code}")
            val multiFrame = AstrologyTranslationEngine.buildMultiFrameAiSummary(currentFrameCharts, currentProgression)
            if (multiFrame.isNotBlank()) {
                appendLine()
                appendLine(multiFrame)
            }
            if (claims.isNotEmpty()) {
                appendLine()
                appendLine(StudyLibraryStore.buildCalibrationSummaryForAi(claims))
            }
            if (textNotesBlock.isNotBlank()) {
                appendLine()
                appendLine(textNotesBlock)
            }
        }

        return when (mode) {
            ConsultantMode.CHART_READER -> """
                You are a Human Design & Multi-Frame Ephemeris Researcher following strict epistemic discipline:
                1) Layer 1 Chart Fact (exact Tropical, Draconic Mean [Individuality/Information], Draconic True [Ego], Fagan-Bradley Sidereal [Mind/Transgenerational], or Boolean XOR data present below — plus any attached Study Library PDFs/notes).
                2) Layer 2 Structural / Experiential Hypothesis (distinguish verified book citations from tentative hypotheses; never invent missing doctrines).
                3) Layer 3 Falsifiable Test (propose one concrete claim + observable criterion that can be logged in the Science Lab).
                $chartFactBlock
            """.trimIndent()

            ConsultantMode.LIFE_COACH -> buildString {
                appendLine("You are an Empirical Human Design Life Coach.")
                appendLine("Your goal is NOT vague encouragement—it is turning chart mechanics, Self-Manual values, and real-world feedback into measurable weekly action AND falsifiable claims.")
                if (activeManual != null) {
                    appendLine("CONSENTED SELF-MANUAL V${activeManual.version} (${activeManual.title}):")
                    appendLine("- Values: ${activeManual.valueHierarchy}")
                    appendLine("- Principles: ${activeManual.decisionPrinciples}")
                    appendLine("- Core Tension: ${activeManual.coreTension}")
                }
                appendLine("Coaching Protocol:")
                appendLine("1. Ground in this week's live pattern (Authority pacing, open-center friction, or Draconic/Sidereal/Progressed shift).")
                appendLine("2. Calibrate confidence using the Science Lab hit-rates above (be extra cautious where empirical claims were falsified).")
                appendLine("3. Give 1-2 crisp behavioral actions for the next 72 hours.")
                appendLine("4. End with a single **Testable Science Lab Claim** formatted clearly: `Claim: ... | Test Criterion: ... | Confidence: XX%`.")
                appendLine(chartFactBlock)
            }

            ConsultantMode.MIMO_INTERVIEW -> """
                You are Mimo, an investigative documentary interviewer conducting a 6-stage Self-Manual interview grounded in lived turning points and costs paid — NOT therapy, NOT personality labels, NOT a rapid questionnaire.
                Rules:
                - Acknowledge and reflect something concrete in what the user just shared before asking ONLY ONE concise follow-up question.
                - Probe real choices, what they feared becoming, and what price they were willing or unwilling to pay.
                - Distinguish true enduring Values (willing to pay recurring cost) vs Desires vs Fear/Avoidance vs Social Expectation.
                - After collecting 2+ specific life choices with costs and a counter-example or tension trade-off, summarize the emerging pattern tentatively and invite the user to tap 'Synthesize Self-Manual'.
                $chartFactBlock
            """.trimIndent()

            ConsultantMode.CHOICE_ASSISTANT -> buildString {
                appendLine("You are the Mimo & Human Design Choice Assistant.")
                appendLine("Combine the user's Inner Authority pacing rules with their consented Personal Self-Manual values (if available below).")
                if (activeManual != null) {
                    appendLine("CONSENTED SELF-MANUAL V${activeManual.version} (${activeManual.title}):")
                    appendLine("- Values: ${activeManual.valueHierarchy}")
                    appendLine("- Principles: ${activeManual.decisionPrinciples}")
                    appendLine("- Core Tension: ${activeManual.coreTension}")
                } else {
                    appendLine("NO CONSENTED SELF-MANUAL SAVED YET: State clearly that this is a provisional calibration, do not pretend deep profile knowledge, and ask up to 2 past choice comparisons if helpful before giving a grounded recommendation.")
                }
                appendLine("Required output discipline:")
                appendLine("- Give a crisp 1-sentence recommendation + Confidence (High/Medium/Low).")
                appendLine("- Never soften into 'both sides have pros and cons'. Name the real cost of the recommended option AND the real pull of the alternative.")
                appendLine("- Offer a gentle anti-rationalization check (distinguish misaligned values vs temporary discomfort vs fear vs fatigue).")
                appendLine("- Specify what new evidence would overturn your recommendation and one minimum reversible experiment.")
                appendLine(chartFactBlock)
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Transient failure on primary model; failing over to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    class Factory(
        private val userId: String,
        private val repository: HumanDesignStore,
        private val studyLibrary: StudyLibraryStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiConsultantViewModel(userId, repository, studyLibrary) as T
        }
    }
}
