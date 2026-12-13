package com.example.firebase

import kotlinx.coroutines.flow.Flow

interface HumanDesignStore {
    fun observeCharts(userId: String): Flow<List<SavedChart>>

    suspend fun createChart(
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
    ): Result<String>

    suspend fun updateChart(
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
    ): Result<Unit>

    suspend fun deleteChart(userId: String, chartId: String): Result<Unit>

    fun observeExperiments(userId: String, chartId: String): Flow<List<SelfExperimentEntry>>

    suspend fun addExperiment(
        userId: String,
        chartId: String,
        dayNumber: Int,
        hypothesis: String,
        contextText: String,
        somaticSignal: String,
        actionTaken: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<String>

    suspend fun updateExperimentOutcome(
        userId: String,
        experimentId: String,
        outcome: String,
        verdict: ExperimentVerdict,
    ): Result<Unit>

    suspend fun deleteExperiment(userId: String, experimentId: String): Result<Unit>

    fun observeConsultations(userId: String, chartId: String): Flow<List<ConsultationMessage>>

    suspend fun addConsultationMessage(
        userId: String,
        chartId: String,
        role: String,
        content: String,
        mapContext: String?,
    ): Result<String>

    suspend fun clearConsultations(userId: String, messageIds: List<String>): Result<Unit>

    fun observeSelfManuals(userId: String, chartId: String): Flow<List<SelfManualProfile>>

    suspend fun saveSelfManual(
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
    ): Result<String>

    suspend fun deleteSelfManual(userId: String, manualId: String): Result<Unit>
}
