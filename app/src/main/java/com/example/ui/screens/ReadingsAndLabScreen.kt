package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CalculatedChart
import com.example.engine.HdAssetLoader
import com.example.engine.ReadingContentEngine
import com.example.engine.ResonanceMatchResult
import com.example.engine.SensitivityReport
import com.example.firebase.ClaimOutcomeStatus
import com.example.firebase.ClaimTrial
import com.example.firebase.ExperimentVerdict
import com.example.firebase.LabFrameCategory
import com.example.firebase.ResonanceBeacon
import com.example.firebase.ResonanceLink
import com.example.firebase.ResonanceLinkStatus
import com.example.firebase.SelfExperimentEntry
import com.example.firebase.StudyLibraryStore
import com.example.ui.viewmodel.AtlasUiState
import com.example.ui.viewmodel.DeepMapKind
import com.example.ui.viewmodel.QuestionLensKind
import com.example.ui.viewmodel.TopicFocusKind

private enum class ReadingsSubTab(val label: String) {
    DEEP_MAPS("Deep Maps"),
    LENSES("Lenses & Audit"),
    BODY_CAREER("Body & Career"),
    LAB("Science Lab"),
    RESONANCE("Resonance Network"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingsAndLabScreen(
    state: AtlasUiState,
    onSelectMapKind: (DeepMapKind) -> Unit,
    onSelectQuestionLens: (QuestionLensKind) -> Unit,
    onSelectTopicFocus: (TopicFocusKind) -> Unit,
    onAddExperiment: (day: Int, hypothesis: String, context: String, signal: String, action: String, outcome: String, verdict: ExperimentVerdict) -> Unit,
    onUpdateExperiment: (id: String, outcome: String, verdict: ExperimentVerdict) -> Unit,
    onDeleteExperiment: (id: String) -> Unit,
    onAddClaimTrial: (LabFrameCategory, String, String, Int) -> Unit,
    onResolveClaimTrial: (String, ClaimOutcomeStatus, String) -> Unit,
    onDeleteClaimTrial: (String) -> Unit,
    onSaveResonanceBeacon: (
        displayName: String,
        locationCity: String,
        goalsAndDreams: String,
        energeticOffering: String,
        seekingSupport: String,
        openForExchange: Boolean,
        publishToCloud: Boolean,
    ) -> Unit,
    onProposeResonanceExchange: (ResonanceMatchResult, String) -> Unit,
    onRespondToResonanceLink: (String, ResonanceLinkStatus) -> Unit,
    onAskCoachForExchange: (ResonanceMatchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val constants = remember(context) { HdAssetLoader.constants(context) }
    val chart = state.calculatedChart
    if (chart == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select or create a birth chart first.", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    var subTab by remember { mutableStateOf(ReadingsSubTab.DEEP_MAPS) }
    var showAddExperimentDialog by remember { mutableStateOf(false) }
    var editingExperiment by remember { mutableStateOf<SelfExperimentEntry?>(null) }
    var showAddClaimDialog by remember { mutableStateOf(false) }
    var resolvingClaim by remember { mutableStateOf<ClaimTrial?>(null) }
    var showEditBeaconDialog by remember { mutableStateOf(false) }
    var proposingMatch by remember { mutableStateOf<ResonanceMatchResult?>(null) }
    var resonanceFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Saved Circle, 2 = Cloud Peers

    val bodyCareerReport = remember(chart, constants) {
        ReadingContentEngine.buildBodyAndCareerReport(chart, constants)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sub-navigation scrollable chips + Share Reading Booklet action
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Readings, Lab & Resonance",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        OutlinedButton(
                            onClick = {
                                val md = ReadingContentEngine.exportReadingBookletMarkdown(
                                    chart = chart,
                                    sensitivity = state.sensitivityReport,
                                    constants = constants,
                                )
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Human Design Reading — ${chart.input.name}")
                                    putExtra(Intent.EXTRA_TEXT, md)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Reading Booklet"))
                            },
                            modifier = Modifier.height(48.dp).testTag("export_booklet_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Booklet")
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReadingsSubTab.entries) { tab ->
                            FilterChip(
                                selected = subTab == tab,
                                onClick = { subTab = tab },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("readings_subtab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            when (subTab) {
                ReadingsSubTab.DEEP_MAPS -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DeepMapKind.entries) { kind ->
                                FilterChip(
                                    selected = state.selectedMapKind == kind,
                                    onClick = { onSelectMapKind(kind) },
                                    label = { Text(kind.title) },
                                    modifier = Modifier.testTag("deep_map_chip_${kind.wireKey}"),
                                )
                            }
                        }
                    }

                    val mapPkg = ReadingContentEngine.buildDeepMap(state.selectedMapKind, chart, constants)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(mapPkg.kind.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(mapPkg.overview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }

                    items(mapPkg.sections, key = { it.key }) { sec ->
                        var expanded by remember(sec.key) { mutableStateOf(true) }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sec.title, style = MaterialTheme.typography.titleMedium)
                                        Text(sec.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = if (expanded) "Collapse" else "Expand",
                                    )
                                }
                                Text(sec.userLanguage, style = MaterialTheme.typography.bodyMedium)

                                AnimatedVisibility(visible = expanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DetailCallout("Chart & Professional Basis", "${sec.chartBasis}\n${sec.professionalBasis}")
                                        DetailCallout("Real-Life Scenes & Embodied Expression", "${sec.lifeScenes.joinToString("\n• ", prefix = "• ")}\nEmbodied: ${sec.embodiedExpression}")
                                        DetailCallout("Blind Spots & Stuck Loops", "${sec.blindSpots.joinToString(" ")} Patterns: ${sec.stuckPatterns.joinToString("; ")}.")
                                        DetailCallout("Testable Practices", sec.practices.joinToString("\n• ", prefix = "• "))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Reflection Prompts for This Map", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                mapPkg.followupQuestions.forEach { q ->
                                    Text("• $q", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                ReadingsSubTab.LENSES -> {
                    item {
                        ThreeLayerReadingAndSensitivity(
                            chart = chart,
                            sensitivity = state.sensitivityReport,
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("4 Structured Question Lenses", style = MaterialTheme.typography.titleLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QuestionLensKind.entries) { lens ->
                                    FilterChip(
                                        selected = state.selectedQuestionLens == lens,
                                        onClick = { onSelectQuestionLens(lens) },
                                        label = { Text(lens.title) },
                                        modifier = Modifier.testTag("question_lens_${lens.name.lowercase()}"),
                                    )
                                }
                            }
                            val lensReading = ReadingContentEngine.buildQuestionLens(state.selectedQuestionLens, chart)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(lensReading.lens.title, style = MaterialTheme.typography.titleMedium)
                                    Text(lensReading.premise, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    lensReading.findings.forEach { (heading, text) ->
                                        DetailCallout(heading, text)
                                    }
                                    DetailCallout("Real-World Test", lensReading.experimentPrompt)
                                    DetailCallout("What This Chart Does NOT Support", lensReading.notSupportedGuardrails.joinToString("\n• ", prefix = "• "))
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("12-Topic Focus Matrix", style = MaterialTheme.typography.titleLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                TopicFocusKind.entries.forEach { topic ->
                                    FilterChip(
                                        selected = state.selectedTopicFocus == topic,
                                        onClick = { onSelectTopicFocus(topic) },
                                        label = { Text(topic.title) },
                                        modifier = Modifier.testTag("topic_chip_${topic.name.lowercase()}"),
                                    )
                                }
                            }
                            val (topicTitle, bullets) = ReadingContentEngine.buildTopicLensSummary(state.selectedTopicFocus, chart, constants)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(topicTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    bullets.forEach { b ->
                                        Text("• $b", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                ReadingsSubTab.BODY_CAREER -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Career Architecture & Work Rhythm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(bodyCareerReport.workRhythmTitle, style = MaterialTheme.typography.titleLarge)
                                Text(bodyCareerReport.workRhythmBody, style = MaterialTheme.typography.bodyMedium)
                                DetailCallout("Environment Variable Alignment", bodyCareerReport.idealEnvironment)
                                DetailCallout("Career Pitfalls to Avoid", bodyCareerReport.careerPitfalls.joinToString("\n• ", prefix = "• "))
                                DetailCallout("Body Energy & Decompression Rituals", bodyCareerReport.bodyDecompression.joinToString("\n• ", prefix = "• "))
                            }
                        }
                    }

                    item {
                        Text("9-Center Energy & Conditioning Map", style = MaterialTheme.typography.titleLarge)
                    }

                    items(bodyCareerReport.centerMapNotes) { (cid, defined, note) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${cid.displayName} Center", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (defined) "Defined (Fixed)" else "Open (Conditioning Antenna)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (defined) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                ReadingsSubTab.LAB -> {
                    val cal = state.calibrationSummary
                    // 1) Science Lab Empirical Calibration & Claim Testing Header
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Science, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Empirical Science Lab & Accuracy Tracker", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text(
                                    text = "Log specific falsifiable claims from any frame (Tropical, Draconic Mean/True, Fagan Sidereal, Progressions, or Life Coach), gather real-world outcomes, and measure true accuracy over time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Calibration: ${cal.resolvedClaims}/${cal.totalClaims} Claims Resolved • Weighted Accuracy: ${cal.overallAccuracyPct?.let { "$it%" } ?: "N/A"} • Avg Predicted Confidence: ${cal.avgConfidenceResolvedPct?.let { "$it%" } ?: "N/A"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (cal.perFrame.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        cal.perFrame.forEach { row ->
                                            Text(
                                                text = "${row.category.label}: ${row.weightedAccuracyPct?.let { "$it%" } ?: "${row.total} pending"} (${row.confirmed}/${row.resolved})",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { showAddClaimDialog = true },
                                        modifier = Modifier.height(48.dp).testTag("add_claim_trial_button"),
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Log Hypothesis Claim")
                                    }
                                    if (state.claimTrials.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                val report = StudyLibraryStore.buildCalibrationSummaryForAi(state.claimTrials) +
                                                    "\n\nALL CLAIMS:\n" +
                                                    state.claimTrials.joinToString("\n") { c ->
                                                        "- [${c.frameCategory.label} | ${c.status.label} | ${c.confidencePct}%] ${c.claimStatement} (Criterion: ${c.observableCriterion}; Evidence: ${c.evidenceNotes})"
                                                    }
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "Science Lab Dataset — ${chart.input.name}")
                                                    putExtra(Intent.EXTRA_TEXT, report)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Export Science Lab Findings"))
                                            },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Export Data")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.claimTrials.isNotEmpty()) {
                        items(state.claimTrials, key = { "claim_${it.id}" }) { claim ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                                    .clickable { resolvingClaim = claim }
                                    .testTag("claim_trial_${claim.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${claim.frameCategory.label} · ${claim.status.label} (${claim.confidencePct}% conf.)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when (claim.status) {
                                                ClaimOutcomeStatus.CONFIRMED -> MaterialTheme.colorScheme.tertiary
                                                ClaimOutcomeStatus.FALSIFIED -> MaterialTheme.colorScheme.secondary
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                        )
                                        IconButton(onClick = { onDeleteClaimTrial(claim.id) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete claim")
                                        }
                                    }
                                    Text(claim.claimStatement, style = MaterialTheme.typography.titleSmall)
                                    if (claim.observableCriterion.isNotBlank()) {
                                        Text("Test Criterion: ${claim.observableCriterion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (claim.evidenceNotes.isNotBlank()) {
                                        Text("Observed Evidence: ${claim.evidenceNotes}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    } else {
                                        Text("Tap to record real-world outcome (Confirm / Partial / Falsify)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }

                    // 2) 14-Day Somatic Experiment Log
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("14-Day Somatic Authority Experiment", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Track real daily invitations, bodily Authority cues, and post-event outcomes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = { showAddExperimentDialog = true },
                                    modifier = Modifier.height(48.dp).testTag("add_experiment_button"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Log Experiment Day")
                                }
                            }
                        }
                    }

                    if (state.experiments.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Text(
                                    text = "No daily somatic entries yet for ${chart.input.name}. Log Day 1 with a real decision you're facing.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(state.experiments, key = { it.id }) { entry ->
                            val verdict = ExperimentVerdict.fromWire(entry.verdict)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                                    .clickable { editingExperiment = entry }
                                    .testTag("experiment_card_${entry.id}"),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Day ${entry.dayNumber} · ${verdict.displayLabel}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        IconButton(
                                            onClick = { onDeleteExperiment(entry.id) },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete log")
                                        }
                                    }
                                    Text(entry.hypothesis, style = MaterialTheme.typography.titleSmall)
                                    Text("Context: ${entry.context}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Body Signal: ${entry.somaticSignal}", style = MaterialTheme.typography.bodySmall)
                                    Text("Action Taken: ${entry.actionTaken}", style = MaterialTheme.typography.bodySmall)
                                    if (entry.outcome.isNotBlank()) {
                                        Text("Outcome: ${entry.outcome}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Medium)
                                    } else {
                                        Text("Tap to record post-event outcome & verdict", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }

                ReadingsSubTab.RESONANCE -> {
                    val selfBeacon = state.selfResonanceBeacon
                    val filteredMatches = when (resonanceFilter) {
                        1 -> state.resonanceMatches.filter { it.isLocalCircle }
                        2 -> state.resonanceMatches.filter { !it.isLocalCircle }
                        else -> state.resonanceMatches
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(
                                        text = "Human Design Resonance Network",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Text(
                                    text = "Polymath-style pairing by mechanics, electromagnetic bridges, Incarnation Cross, Draconic/Fagan frames, Coach-learned goals & dreams, and location—never arbitrary swiping.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                if (selfBeacon != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Your Beacon · ${selfBeacon.displayName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = if (selfBeacon.openForExchange) "Open for Exchange" else "Paused",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selfBeacon.openForExchange) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "${selfBeacon.hdType} · ${selfBeacon.authority} · ${selfBeacon.profileCode} · ${selfBeacon.incarnationCross} (${selfBeacon.incarnationQuarter})",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Text(
                                            text = "Multi-Frame Suns: Draconic Mean G${selfBeacon.draconicMeanSunGate} · Draconic True G${selfBeacon.draconicTrueSunGate} · Fagan Mind G${selfBeacon.faganSunGate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Text(
                                                text = "${selfBeacon.locationCity.ifBlank { "Location not set" }} (${selfBeacon.timezoneId})",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                        Text(
                                            text = "Goals & Dreams: ${selfBeacon.goalsAndDreams.ifBlank { "Use Life Coach -> Distill Goals or tap Edit Beacon below." }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "Offering: ${selfBeacon.energeticOffering.ifBlank { "Not specified yet" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        if (selfBeacon.seekingSupport.isNotBlank()) {
                                            Text(
                                                text = "Seeking: ${selfBeacon.seekingSupport}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { showEditBeaconDialog = true },
                                        modifier = Modifier.height(48.dp).testTag("edit_resonance_beacon_button"),
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Edit Beacon & Location")
                                    }
                                    if (!state.isSignedInUser) {
                                        Text(
                                            text = "Local Mode: Saved Circle charts score immediately below. Sign in via the top-right account menu to publish live & link with peers.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.align(Alignment.CenterVertically),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.myResonanceLinks.isNotEmpty()) {
                        item {
                            Text("Active Cloud Exchange Links (${state.myResonanceLinks.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(state.myResonanceLinks, key = { "link_${it.id}" }) { link ->
                            val status = ResonanceLinkStatus.fromWire(link.status)
                            val myUid = state.selfResonanceBeacon?.userId.orEmpty()
                            val isRecipient = link.toUserId == myUid
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("${link.fromName} <-> ${link.toName}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${status.label} · ${link.resonanceScore}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = when (status) {
                                                ResonanceLinkStatus.ACCEPTED -> MaterialTheme.colorScheme.tertiary
                                                ResonanceLinkStatus.DECLINED -> MaterialTheme.colorScheme.onSurfaceVariant
                                                ResonanceLinkStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                                                ResonanceLinkStatus.PROPOSED -> MaterialTheme.colorScheme.secondary
                                            },
                                        )
                                    }
                                    if (link.locationNote.isNotBlank()) {
                                        Text(link.locationNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(link.exchangeProposal, style = MaterialTheme.typography.bodySmall)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (status == ResonanceLinkStatus.PROPOSED && isRecipient) {
                                            Button(
                                                onClick = { onRespondToResonanceLink(link.id, ResonanceLinkStatus.ACCEPTED) },
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text("Accept Exchange")
                                            }
                                            OutlinedButton(
                                                onClick = { onRespondToResonanceLink(link.id, ResonanceLinkStatus.DECLINED) },
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("Decline")
                                            }
                                        }
                                        if (status == ResonanceLinkStatus.ACCEPTED) {
                                            OutlinedButton(
                                                onClick = { onRespondToResonanceLink(link.id, ResonanceLinkStatus.COMPLETED) },
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("Mark Completed")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Resonance Directory (${filteredMatches.size} ranked)",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    0 to "All (${state.resonanceMatches.size})",
                                    1 to "Saved Circle (${state.resonanceMatches.count { it.isLocalCircle }})",
                                    2 to "Cloud Peers (${state.resonanceMatches.count { !it.isLocalCircle }})",
                                ).forEach { (idx, label) ->
                                    FilterChip(
                                        selected = resonanceFilter == idx,
                                        onClick = { resonanceFilter = idx },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("resonance_filter_$idx"),
                                    )
                                }
                            }
                        }
                    }

                    if (filteredMatches.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Text(
                                    text = if (resonanceFilter == 2 && !state.isSignedInUser) {
                                        "Sign in with Google from the top-right account menu and publish your Beacon to discover live Cloud Network peers."
                                    } else {
                                        "Add another person's birth chart in BodyGraph to compute immediate Saved Circle resonance here, or publish to the Cloud Network."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(filteredMatches, key = { "res_${it.isLocalCircle}_${it.candidate.userId}" }) { match ->
                            val cand = match.candidate
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                                    .testTag("resonance_match_${cand.userId}"),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cand.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = if (match.isLocalCircle) "Saved Circle Chart" else "Live Cloud Peer",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (match.isLocalCircle) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                        Text(
                                            text = "${match.totalScore}% Match",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }

                                    Text(
                                        text = "${cand.hdType} · ${cand.authority} · ${cand.profileCode} · ${cand.incarnationCross}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(
                                            "Mechanics ${match.mechanicsScore}%",
                                            "Cross & Frames ${match.directionCrossScore}%",
                                            "Goals/Potential ${match.goalPotentialScore}%",
                                            "Location ${match.locationScore}%",
                                        ).forEach { pill ->
                                            Text(
                                                text = pill,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    if (match.electromagneticChannels.isNotEmpty()) {
                                        DetailCallout(
                                            "Electromagnetic Channels (${match.electromagneticChannels.size})",
                                            match.electromagneticChannels.joinToString("\n• ", prefix = "• "),
                                        )
                                    }
                                    if (match.harmonicGateLineMatches.isNotEmpty()) {
                                        DetailCallout(
                                            "Sun/Earth Gate & Line Harmonics",
                                            match.harmonicGateLineMatches.joinToString("\n• ", prefix = "• "),
                                        )
                                    }
                                    DetailCallout(
                                        "Cross, Direction & Multi-Frame Resonance",
                                        "${match.crossAndMultiFrameNote}\n${match.locationMatchNote}",
                                    )
                                    if (cand.goalsAndDreams.isNotBlank() || cand.energeticOffering.isNotBlank()) {
                                        DetailCallout(
                                            "Goals, Potential & Seeking",
                                            buildString {
                                                if (cand.goalsAndDreams.isNotBlank()) appendLine("Goals: ${cand.goalsAndDreams}")
                                                if (cand.energeticOffering.isNotBlank()) appendLine("Offers: ${cand.energeticOffering}")
                                                if (cand.seekingSupport.isNotBlank()) append("Seeks: ${cand.seekingSupport}")
                                            }.trim(),
                                        )
                                    }
                                    DetailCallout("Suggested Energetic Exchange", match.suggestedExchange)

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onAskCoachForExchange(match) },
                                            modifier = Modifier.height(48.dp).testTag("coach_exchange_plan_${cand.userId}"),
                                        ) {
                                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Ask Coach for Plan")
                                        }
                                        if (!match.isLocalCircle) {
                                            Button(
                                                onClick = { proposingMatch = match },
                                                modifier = Modifier.height(48.dp).testTag("propose_exchange_${cand.userId}"),
                                            ) {
                                                Text("Propose Exchange Link")
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    val shareBody = buildString {
                                                        appendLine("Human Design Resonance Pairing (${match.totalScore}%)")
                                                        appendLine("${state.selfResonanceBeacon?.displayName ?: chart.input.name} <-> ${cand.displayName}")
                                                        appendLine("Cross & Frames: ${match.crossAndMultiFrameNote}")
                                                        appendLine("Location: ${match.locationMatchNote}")
                                                        if (match.electromagneticChannels.isNotEmpty()) {
                                                            appendLine("Electromagnetic: ${match.electromagneticChannels.joinToString("; ")}")
                                                        }
                                                        appendLine("Suggested Exchange: ${match.suggestedExchange}")
                                                    }
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, "Resonance Exchange Plan — ${cand.displayName}")
                                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                                    }
                                                    context.startActivity(Intent.createChooser(sendIntent, "Share Energetic Exchange"))
                                                },
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text("Share Exchange")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showEditBeaconDialog && state.selfResonanceBeacon != null) {
        EditResonanceBeaconDialog(
            initial = state.selfResonanceBeacon,
            isSignedInUser = state.isSignedInUser,
            onDismiss = { showEditBeaconDialog = false },
            onSave = { name, location, goals, offering, seeking, open, publishCloud ->
                showEditBeaconDialog = false
                onSaveResonanceBeacon(name, location, goals, offering, seeking, open, publishCloud)
            },
        )
    }

    proposingMatch?.let { match ->
        ProposeResonanceDialog(
            match = match,
            onDismiss = { proposingMatch = null },
            onConfirm = { proposal ->
                proposingMatch = null
                onProposeResonanceExchange(match, proposal)
            },
        )
    }

    if (showAddClaimDialog) {
        ClaimTrialDialog(
            onDismiss = { showAddClaimDialog = false },
            onConfirm = { cat, stmt, crit, conf ->
                showAddClaimDialog = false
                onAddClaimTrial(cat, stmt, crit, conf)
            },
        )
    }

    resolvingClaim?.let { claim ->
        ResolveClaimDialog(
            claim = claim,
            onDismiss = { resolvingClaim = null },
            onConfirm = { status, notes ->
                resolvingClaim = null
                onResolveClaimTrial(claim.id, status, notes)
            },
        )
    }

    if (showAddExperimentDialog) {
        val nextDay = ((state.experiments.maxOfOrNull { it.dayNumber } ?: 0L) + 1L).toInt().coerceIn(1, 30)
        ExperimentDialog(
            title = "Log Self-Experiment Entry",
            initialDay = nextDay,
            initialHypothesis = "If I honor ${chart.type.strategyShort} + ${chart.authority.name}, energy stays cleaner afterward.",
            initialContext = "",
            initialSignal = "",
            initialAction = "",
            initialOutcome = "",
            initialVerdict = ExperimentVerdict.OBSERVING,
            isOutcomeOnly = false,
            onDismiss = { showAddExperimentDialog = false },
            onConfirm = { day, hyp, ctx, sig, act, out, verdict ->
                showAddExperimentDialog = false
                onAddExperiment(day, hyp, ctx, sig, act, out, verdict)
            },
        )
    }

    editingExperiment?.let { entry ->
        ExperimentDialog(
            title = "Update Day ${entry.dayNumber} Outcome",
            initialDay = entry.dayNumber.toInt(),
            initialHypothesis = entry.hypothesis,
            initialContext = entry.context,
            initialSignal = entry.somaticSignal,
            initialAction = entry.actionTaken,
            initialOutcome = entry.outcome,
            initialVerdict = ExperimentVerdict.fromWire(entry.verdict),
            isOutcomeOnly = true,
            onDismiss = { editingExperiment = null },
            onConfirm = { _, _, _, _, _, out, verdict ->
                editingExperiment = null
                onUpdateExperiment(entry.id, out, verdict)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClaimTrialDialog(
    onDismiss: () -> Unit,
    onConfirm: (LabFrameCategory, String, String, Int) -> Unit,
) {
    var category by remember { mutableStateOf(LabFrameCategory.DRACONIC_MEAN) }
    var statement by remember { mutableStateOf("") }
    var criterion by remember { mutableStateOf("") }
    var confidence by remember { mutableStateOf("75") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Falsifiable Science Lab Claim") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Frame / Hypothesis Source", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabFrameCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = statement,
                    onValueChange = { statement = it },
                    label = { Text("Claim / Prediction being tested") },
                    modifier = Modifier.fillMaxWidth().testTag("claim_statement_input"),
                )
                OutlinedTextField(
                    value = criterion,
                    onValueChange = { criterion = it },
                    label = { Text("Observable test criterion (what falsifies it?)") },
                    modifier = Modifier.fillMaxWidth().testTag("claim_criterion_input"),
                )
                OutlinedTextField(
                    value = confidence,
                    onValueChange = { confidence = it.filter(Char::isDigit).take(3) },
                    label = { Text("Predicted Confidence (50–100%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("claim_confidence_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val conf = (confidence.toIntOrNull() ?: 70).coerceIn(5, 100)
                    if (statement.isNotBlank()) {
                        onConfirm(category, statement, criterion, conf)
                    }
                },
                enabled = statement.isNotBlank(),
                modifier = Modifier.testTag("claim_save_button"),
            ) {
                Text("Log Claim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResolveClaimDialog(
    claim: ClaimTrial,
    onDismiss: () -> Unit,
    onConfirm: (ClaimOutcomeStatus, String) -> Unit,
) {
    var status by remember { mutableStateOf(claim.status) }
    var notes by remember { mutableStateOf(claim.evidenceNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Empirical Outcome") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(claim.claimStatement, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClaimOutcomeStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observed evidence & notes") },
                    modifier = Modifier.fillMaxWidth().testTag("claim_evidence_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(status, notes) },
                modifier = Modifier.testTag("claim_resolve_button"),
            ) {
                Text("Save Verdict")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ThreeLayerReadingAndSensitivity(
    chart: CalculatedChart,
    sensitivity: SensitivityReport?,
) {
    val card = remember(chart) { ReadingContentEngine.buildThreeLayerCard(chart) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("3-Layer Reading Discipline & Authority Pacing Audit", style = MaterialTheme.typography.titleLarge)
                DetailCallout("Layer 1 — Verifiable Chart Fact", card.chartFact)
                DetailCallout("Layer 2 — Possible Lived Experience", card.possibleExperience)
                DetailCallout("Layer 3 — 7-Day Reality Verification", card.realityVerification)
                DetailCallout("Authority Pacing Audit Checklist", card.authorityPacingAudit.joinToString("\n• ", prefix = "• "))
            }
        }

        if (sensitivity != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (sensitivity.checked) "Birth-Time Sensitivity (±${sensitivity.windowMinutes}m)" else "Line & Tone Cusp Precision Check (Exact Time)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (sensitivity.checked) {
                        Text(
                            text = if (sensitivity.stable) "Core mechanics remain stable across ${sensitivity.earlierTimeLabel} to ${sensitivity.laterTimeLabel}."
                            else "Shifts detected (${sensitivity.changedFields.joinToString()}):\n• Earlier (${sensitivity.earlierTimeLabel}): ${sensitivity.earlierSummary}\n• Later (${sensitivity.laterTimeLabel}): ${sensitivity.laterSummary}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (sensitivity.alerts.isEmpty()) {
                        Text("No Sun/Earth/Moon/Node gate, line, or Tone 3↔4 arrow cusp warnings near this birth minute.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    } else {
                        sensitivity.alerts.forEach { alert ->
                            Text("• [${alert.side} ${alert.pointLabel} ${alert.currentGateLine} T${alert.tone}] ${alert.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCallout(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExperimentDialog(
    title: String,
    initialDay: Int,
    initialHypothesis: String,
    initialContext: String,
    initialSignal: String,
    initialAction: String,
    initialOutcome: String,
    initialVerdict: ExperimentVerdict,
    isOutcomeOnly: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, String, String, String, String, String, ExperimentVerdict) -> Unit,
) {
    var day by remember { mutableIntStateOf(initialDay) }
    var hypothesis by remember { mutableStateOf(initialHypothesis) }
    var ctx by remember { mutableStateOf(initialContext) }
    var signal by remember { mutableStateOf(initialSignal) }
    var action by remember { mutableStateOf(initialAction) }
    var outcome by remember { mutableStateOf(initialOutcome) }
    var verdict by remember { mutableStateOf(initialVerdict) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isOutcomeOnly) {
                    OutlinedTextField(
                        value = day.toString(),
                        onValueChange = { v -> v.toIntOrNull()?.let { day = it.coerceIn(1, 30) } },
                        label = { Text("Day (1–30)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exp_day_input"),
                    )
                    OutlinedTextField(
                        value = hypothesis,
                        onValueChange = { hypothesis = it },
                        label = { Text("Hypothesis") },
                        modifier = Modifier.fillMaxWidth().testTag("exp_hypothesis_input"),
                    )
                    OutlinedTextField(
                        value = ctx,
                        onValueChange = { ctx = it },
                        label = { Text("Real-Life Situation / Invitation") },
                        modifier = Modifier.fillMaxWidth().testTag("exp_context_input"),
                    )
                    OutlinedTextField(
                        value = signal,
                        onValueChange = { signal = it },
                        label = { Text("Immediate Body / Authority Signal") },
                        modifier = Modifier.fillMaxWidth().testTag("exp_signal_input"),
                    )
                    OutlinedTextField(
                        value = action,
                        onValueChange = { action = it },
                        label = { Text("Decision & Action Taken") },
                        modifier = Modifier.fillMaxWidth().testTag("exp_action_input"),
                    )
                }
                OutlinedTextField(
                    value = outcome,
                    onValueChange = { outcome = it },
                    label = { Text("Observed Outcome (optional at start)") },
                    modifier = Modifier.fillMaxWidth().testTag("exp_outcome_input"),
                )
                Text("Verdict", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExperimentVerdict.entries.forEach { v ->
                        FilterChip(
                            selected = verdict == v,
                            onClick = { verdict = v },
                            label = { Text(v.displayLabel) },
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        },
                confirmButton = {
            Button(
                onClick = {
                    if (!isOutcomeOnly && (hypothesis.isBlank() || ctx.isBlank() || signal.isBlank() || action.isBlank())) {
                        errorMsg = "Please complete hypothesis, situation, body signal, and action taken."
                    } else {
                        onConfirm(day, hypothesis, ctx, signal, action, outcome, verdict)
                    }
                },
                modifier = Modifier.testTag("exp_save_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditResonanceBeaconDialog(
    initial: ResonanceBeacon,
    isSignedInUser: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean, Boolean) -> Unit,
) {
    var displayName by remember { mutableStateOf(initial.displayName) }
    var locationCity by remember { mutableStateOf(initial.locationCity) }
    var goalsAndDreams by remember { mutableStateOf(initial.goalsAndDreams) }
    var energeticOffering by remember { mutableStateOf(initial.energeticOffering) }
    var seekingSupport by remember { mutableStateOf(initial.seekingSupport) }
    var openForExchange by remember { mutableStateOf(initial.openForExchange) }
    var publishToCloud by remember { mutableStateOf(isSignedInUser) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Resonance Beacon") },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("beacon_name_input"),
                    )
                }
                item {
                    OutlinedTextField(
                        value = locationCity,
                        onValueChange = { locationCity = it },
                        label = { Text("Current City / Region (Location Match)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("beacon_location_input"),
                    )
                }
                item {
                    OutlinedTextField(
                        value = goalsAndDreams,
                        onValueChange = { goalsAndDreams = it },
                        label = { Text("Goals, Dreams & Direction") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("beacon_goals_input"),
                    )
                }
                item {
                    OutlinedTextField(
                        value = energeticOffering,
                        onValueChange = { energeticOffering = it },
                        label = { Text("What Potential / Energy You Offer") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("beacon_offering_input"),
                    )
                }
                item {
                    OutlinedTextField(
                        value = seekingSupport,
                        onValueChange = { seekingSupport = it },
                        label = { Text("What Support / Reflection You Seek") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("beacon_seeking_input"),
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Visible & open for exchanges", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = openForExchange, onCheckedChange = { openForExchange = it })
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Publish live to Cloud Network", style = MaterialTheme.typography.bodySmall)
                            if (!isSignedInUser) {
                                Text(
                                    "Sign in with Google via top-right menu to enable Cloud discovery.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = publishToCloud,
                            onCheckedChange = { publishToCloud = it },
                            enabled = isSignedInUser,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        displayName,
                        locationCity,
                        goalsAndDreams,
                        energeticOffering,
                        seekingSupport,
                        openForExchange,
                        publishToCloud && isSignedInUser,
                    )
                },
                modifier = Modifier.testTag("beacon_save_confirm"),
            ) {
                Text("Save Beacon")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ProposeResonanceDialog(
    match: ResonanceMatchResult,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var proposal by remember(match.candidate.userId) { mutableStateOf(match.suggestedExchange) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose Exchange · ${match.candidate.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Resonance ${match.totalScore}% · ${match.locationMatchNote}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = proposal,
                    onValueChange = { proposal = it },
                    label = { Text("Mutual energetic exchange proposal") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("propose_exchange_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(proposal) },
                enabled = proposal.isNotBlank(),
                modifier = Modifier.testTag("propose_exchange_confirm"),
            ) {
                Text("Send Proposal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
