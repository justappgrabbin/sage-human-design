package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class NodeCalculationMode(val wireValue: String, val displayLabel: String) {
    TRUE("true", "True Node"),
    MEAN("mean", "Mean Node");

    companion object {
        fun fromWire(raw: String?): NodeCalculationMode =
            entries.firstOrNull { it.wireValue == raw } ?: TRUE
    }
}

enum class ExperimentVerdict(val wireValue: String, val displayLabel: String) {
    OBSERVING("observing", "Observing"),
    SUPPORTED("supported", "Supported"),
    REFUTED("refuted", "Refuted"),
    INCONCLUSIVE("inconclusive", "Inconclusive");

    companion object {
        fun fromWire(raw: String?): ExperimentVerdict =
            entries.firstOrNull { it.wireValue == raw } ?: OBSERVING
    }
}

@Keep
@IgnoreExtraProperties
data class SavedChart(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val birthDate: String = "1990-06-15",
    val birthTime: String = "14:30",
    val timezoneId: String = "America/New_York",
    val utcOffsetMinutes: Long = -240L,
    val uncertaintyMinutes: Long = 0L,
    val nodeMode: String = "true",
    val placeLabel: String? = null,
    val primaryChart: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SelfExperimentEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chartId: String = "",
    val dayNumber: Long = 1L,
    val hypothesis: String = "",
    val context: String = "",
    val somaticSignal: String = "",
    val actionTaken: String = "",
    val outcome: String = "",
    val verdict: String = "observing",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ConsultationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chartId: String = "",
    val role: String = "user",
    val content: String = "",
    val mapContext: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SelfManualProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chartId: String = "",
    val version: Long = 1L,
    val title: String = "",
    val valueHierarchy: String = "",
    val decisionPrinciples: String = "",
    val coreTension: String = "",
    val operatingQuestions: String = "",
    val fullMarkdown: String = "",
    val consentedForChoiceSupport: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class ResonanceLinkStatus(val wireValue: String, val label: String) {
    PROPOSED("proposed", "Proposed"),
    ACCEPTED("accepted", "Active Exchange"),
    DECLINED("declined", "Declined"),
    COMPLETED("completed", "Completed");

    companion object {
        fun fromWire(raw: String?): ResonanceLinkStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PROPOSED
    }
}

@Keep
@IgnoreExtraProperties
data class ResonanceBeacon(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val hdType: String = "",
    val authority: String = "",
    val profileCode: String = "",
    val incarnationCross: String = "",
    val incarnationQuarter: String = "",
    val definedCenters: List<String> = emptyList(),
    val activatedGates: List<Int> = emptyList(),
    val sunEarthGateLines: List<String> = emptyList(),
    val draconicMeanSunGate: Int = 1,
    val draconicTrueSunGate: Int = 1,
    val faganSunGate: Int = 1,
    val locationCity: String = "",
    val timezoneId: String = "UTC",
    val utcOffsetMinutes: Int = 0,
    val goalsAndDreams: String = "",
    val energeticOffering: String = "",
    val seekingSupport: String = "",
    val openForExchange: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ResonanceLink(
    @DocumentId val id: String = "",
    val fromUserId: String = "",
    val toUserId: String = "",
    val fromName: String = "",
    val toName: String = "",
    val memberUids: List<String> = emptyList(),
    val resonanceScore: Int = 0,
    val electromagneticChannels: List<String> = emptyList(),
    val exchangeProposal: String = "",
    val locationNote: String = "",
    val status: String = "proposed",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
