package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.firebase.LabFrameCategory
import com.example.firebase.SelfManualProfile
import com.example.firebase.StudyLibraryStore
import com.example.ui.viewmodel.AiConsultantUiState
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.ConsultantMode
import com.example.ui.viewmodel.DraftSelfManual
import com.example.ui.viewmodel.ResonanceDistilledDraft
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiConsultantScreen(
    chart: CalculatedChart?,
    state: AiConsultantUiState,
    isSignedInUser: Boolean,
    onSelectMode: (ConsultantMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onAnalyzeChoice: (dilemma: String, optionA: String, optionB: String, context: String) -> Unit,
    onSynthesizeManual: () -> Unit,
    onConfirmSaveManual: (allowChoiceSupportMemory: Boolean) -> Unit,
    onDismissDraftManual: () -> Unit,
    onDeleteManual: (String) -> Unit,
    onDistillResonanceProfile: () -> Unit,
    onConfirmSaveResonanceProfile: (
        displayName: String,
        locationCity: String,
        goalsAndDreams: String,
        energeticOffering: String,
        seekingSupport: String,
        openForExchange: Boolean,
        publishToCloud: Boolean,
    ) -> Unit,
    onDismissResonanceDraft: () -> Unit,
    onImportStudyUri: (Uri) -> Unit,
    onAddStudyNote: (title: String, body: String) -> Unit,
    onToggleStudyDoc: (docId: String, enabled: Boolean) -> Unit,
    onDeleteStudyDoc: (docId: String) -> Unit,
    onSaveClaimToLab: (LabFrameCategory, String, String, Int) -> Unit,
    onClearChat: () -> Unit,
    onDismissInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var showChoiceForm by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showStudyLibraryExpanded by remember { mutableStateOf(false) }
    var viewedManual by remember { mutableStateOf<SelfManualProfile?>(null) }
    var claimSeedText by remember { mutableStateOf<String?>(null) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        uris.forEach(onImportStudyUri)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.streamState) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    if (chart == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Create or select a birth chart first.")
        }
        return
    }

    val calibration = remember(state.claims) { StudyLibraryStore.computeCalibration(state.claims) }
    val enabledDocCount = remember(state.studyDocs) { state.studyDocs.count { it.enabled } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header + Clear
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Personal Consultant & Coach", style = MaterialTheme.typography.headlineSmall)
                if (state.messages.isNotEmpty()) {
                    TextButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("clear_chat_button"),
                    ) {
                        Text("Clear Thread")
                    }
                }
            }

            // Mode selector chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ConsultantMode.entries) { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.label, maxLines = 1) },
                        modifier = Modifier.testTag("consultant_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            // Study Library & Book Grounding Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Outlined.Book,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = "Study Library (${enabledDocCount}/${state.studyDocs.size} grounded) · Lab ${calibration.overallAccuracyPct?.let { "$it%" } ?: "No resolved trials"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Attach PDFs/notes from Drive or device directly into Gemini prompts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { showStudyLibraryExpanded = !showStudyLibraryExpanded },
                            modifier = Modifier.testTag("toggle_study_library_button"),
                        ) {
                            Icon(
                                if (showStudyLibraryExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showStudyLibraryExpanded) "Collapse Study Library" else "Expand Study Library",
                            )
                        }
                    }

                    if (showStudyLibraryExpanded) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    docPickerLauncher.launch(
                                        arrayOf("application/pdf", "text/plain", "text/markdown", "text/*")
                                    )
                                },
                                modifier = Modifier.testTag("import_study_doc_button"),
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Import PDF / Drive Doc")
                            }
                            OutlinedButton(
                                onClick = { showNoteDialog = true },
                                modifier = Modifier.testTag("add_study_note_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Paste Book Note")
                            }
                        }

                        if (state.studyDocs.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                state.studyDocs.forEach { doc ->
                                    val sizeLabel = if (doc.byteSize >= 1024L * 1024L) {
                                        "${(doc.byteSize / (1024L * 1024L))}MB"
                                    } else {
                                        "${(doc.byteSize / 1024L).coerceAtLeast(1)}KB"
                                    }
                                    val kindTag = if (doc.mimeType == "application/pdf") "PDF" else "TXT"
                                    FilterChip(
                                        selected = doc.enabled,
                                        onClick = { onToggleStudyDoc(doc.id, !doc.enabled) },
                                        label = {
                                            Text("$kindTag · ${doc.title.take(22)} ($sizeLabel)", maxLines = 1)
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { onDeleteStudyDoc(doc.id) },
                                                modifier = Modifier.size(20.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Close,
                                                    contentDescription = "Remove ${doc.title}",
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Tip: Tap 'Import PDF / Drive Doc' to pick your Human Design, Astrology, or Magic Square books straight from Google Drive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Mode action strip
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.mode.subtitle, style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when (state.mode) {
                            ConsultantMode.CHART_READER -> {
                                val quickPrompts = listOf(
                                    "Compare my Tropical, Draconic Mean (Indiv.), True (Ego) & Fagan (Mind) layers.",
                                    "Read my current Secondary Progressions + Boolean bit-flips vs Natal.",
                                    "Audit where my open centers are pulling me off-track + propose a lab test.",
                                )
                                quickPrompts.forEachIndexed { idx, prompt ->
                                    AssistChip(
                                        onClick = { onSendMessage(prompt) },
                                        label = { Text(prompt, maxLines = 1) },
                                        modifier = Modifier.testTag("quick_prompt_$idx"),
                                    )
                                }
                            }
                            ConsultantMode.LIFE_COACH -> {
                                val coachPrompts = listOf(
                                    "Give me a 72-hour action plan + 1 testable Science Lab claim",
                                    "Compare my Tropical, Draconic Mean (Indiv.), True (Ego) & Fagan (Mind)",
                                    "Audit my Science Lab calibration & design a falsifiable test",
                                )
                                coachPrompts.forEachIndexed { idx, prompt ->
                                    AssistChip(
                                        onClick = { onSendMessage(prompt) },
                                        label = { Text(prompt, maxLines = 1) },
                                        modifier = Modifier.testTag("coach_prompt_$idx"),
                                    )
                                }
                                Button(
                                    onClick = onDistillResonanceProfile,
                                    enabled = !state.isDistillingResonance,
                                    modifier = Modifier.height(48.dp).testTag("distill_resonance_button"),
                                ) {
                                    if (state.isDistillingResonance) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Sync Goals -> Resonance Beacon")
                                    }
                                }
                            }
                            ConsultantMode.MIMO_INTERVIEW -> {
                                AssistChip(
                                    onClick = {
                                        onSendMessage("Start my Stage-1 Self-Manual interview around one recent major choice and what price I chose to pay.")
                                    },
                                    label = { Text("Begin Guided Interview") },
                                    modifier = Modifier.testTag("start_mimo_interview"),
                                )
                                Button(
                                    onClick = onSynthesizeManual,
                                    enabled = !state.isSynthesizingManual,
                                    modifier = Modifier.height(48.dp).testTag("synthesize_manual_button"),
                                ) {
                                    if (state.isSynthesizingManual) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Synthesize Self-Manual")
                                    }
                                }
                            }
                            ConsultantMode.CHOICE_ASSISTANT -> {
                                Button(
                                    onClick = { showChoiceForm = true },
                                    modifier = Modifier.height(48.dp).testTag("open_choice_form_button"),
                                ) {
                                    Text("Weigh Specific Dilemma (A vs B)")
                                }
                            }
                        }
                    }

                    if (state.savedManuals.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.savedManuals, key = { it.id }) { manual ->
                                AssistChip(
                                    onClick = { viewedManual = manual },
                                    leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = {
                                        Text(
                                            text = "V${manual.version}: ${manual.title.take(20)}${if (manual.consentedForChoiceSupport) " ✓" else ""}",
                                            maxLines = 1,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (state.infoMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(state.infoMessage, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissInfo) { Text("OK") }
                    }
                }
            }

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.messages.isEmpty() && state.streamState is AiStreamState.Idle) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                        ) {
                            Text(
                                text = "Connected to ${chart.input.name} (${chart.type.name} · ${chart.authority.name} · ${chart.profile.code}) with all 4 ephemeris frames, Secondary Progressions, Boolean Lo Shu vectors, and $enabledDocCount grounded study document(s). Ask a question, start Life Coach mode, or save AI predictions straight to Science Lab.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                items(state.messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant,
                                    shape = MaterialTheme.shapes.medium,
                                ),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                msg.mapContext?.let { tag ->
                                    Text(
                                        text = if (isUser) "You · $tag" else "Consultant · $tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!isUser) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        TextButton(
                                            onClick = { claimSeedText = extractClaimSeed(msg.content) },
                                            modifier = Modifier.testTag("save_claim_from_ai_${msg.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Save Claim to Science Lab")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when (val s = state.streamState) {
                    is AiStreamState.Loading -> {
                        item {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Synthesizing multi-frame grounded reading...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AiStreamState.Streaming -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
                            ) {
                                Text(
                                    text = s.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    is AiStreamState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = s.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    AiStreamState.Idle -> Unit
                }
            }

            // Input bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask about Draconic/Fagan frames, Life Coach action, or attached books...") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f).testTag("consultant_message_input"),
                )
                IconButton(
                    onClick = {
                        val trimmed = inputText.trim()
                        if (trimmed.isNotEmpty()) {
                            inputText = ""
                            onSendMessage(trimmed)
                        }
                    },
                    enabled = inputText.isNotBlank() &&
                        state.streamState !is AiStreamState.Loading &&
                        state.streamState !is AiStreamState.Streaming,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                        .testTag("consultant_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send consultation message",
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }

    // Paste Study Note Dialog
    if (showNoteDialog) {
        AddStudyNoteDialog(
            onDismiss = { showNoteDialog = false },
            onSave = { title, body ->
                showNoteDialog = false
                onAddStudyNote(title, body)
            },
        )
    }

    // Quick Save Claim to Science Lab Dialog
    claimSeedText?.let { seed ->
        QuickSaveClaimDialog(
            initialClaim = seed,
            defaultCategory = if (state.mode == ConsultantMode.LIFE_COACH) LabFrameCategory.LIFE_COACH else LabFrameCategory.TROPICAL,
            onDismiss = { claimSeedText = null },
            onSave = { cat, claim, criterion, conf ->
                claimSeedText = null
                onSaveClaimToLab(cat, claim, criterion, conf)
            },
        )
    }

    // Choice Dilemma Builder Dialog
    if (showChoiceForm) {
        ChoiceDilemmaDialog(
            onDismiss = { showChoiceForm = false },
            onSubmit = { dilemma, optA, optB, ctx ->
                showChoiceForm = false
                onAnalyzeChoice(dilemma, optA, optB, ctx)
            },
        )
    }

    // Draft Self-Manual Explicit Consent & Save Dialog
    state.draftSelfManual?.let { draft ->
        DraftSelfManualConsentDialog(
            draft = draft,
            onDismiss = onDismissDraftManual,
            onSave = onConfirmSaveManual,
        )
    }

    // Coach-Distilled Resonance Beacon Dialog
    state.draftResonanceProfile?.let { draft ->
        DraftResonanceBeaconDialog(
            defaultDisplayName = chart.input.name,
            draft = draft,
            isSignedInUser = isSignedInUser,
            onDismiss = onDismissResonanceDraft,
            onConfirmSave = onConfirmSaveResonanceProfile,
        )
    }

    // Saved Self-Manual Viewer Dialog
    viewedManual?.let { manual ->
        AlertDialog(
            onDismissRequest = { viewedManual = null },
            title = { Text("V${manual.version} · ${manual.title}") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            text = if (manual.consentedForChoiceSupport) {
                                "Choice Assistant Memory: Authorized (read during dilemmas)"
                            } else {
                                "Choice Assistant Memory: Document only (not read automatically)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item { Text("Value Hierarchy:\n${manual.valueHierarchy}", style = MaterialTheme.typography.bodySmall) }
                    item { Text("Decision Principles:\n${manual.decisionPrinciples}", style = MaterialTheme.typography.bodySmall) }
                    item { Text("Core Tension & Blind Spots:\n${manual.coreTension}", style = MaterialTheme.typography.bodySmall) }
                    item { Text("Operating Questions:\n${manual.operatingQuestions}", style = MaterialTheme.typography.bodySmall) }
                    item { Text(manual.fullMarkdown, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = {
                        onDeleteManual(manual.id)
                        viewedManual = null
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Self-Manual")
                    }
                    OutlinedButton(onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, manual.title)
                            putExtra(Intent.EXTRA_TEXT, manual.fullMarkdown)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Personal Self-Manual"))
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Share")
                    }
                    TextButton(onClick = { viewedManual = null }) { Text("Close") }
                }
            },
        )
    }
}

private fun extractClaimSeed(content: String): String {
    val lines = content.lines().map { it.trim() }.filter { it.isNotBlank() }
    val explicitClaim = lines.firstOrNull {
        it.contains("Claim:", ignoreCase = true) ||
            it.contains("Testable", ignoreCase = true) ||
            it.contains("Layer 3", ignoreCase = true)
    }
    return (explicitClaim ?: lines.lastOrNull() ?: content).take(220)
}

@Composable
private fun AddStudyNoteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste Book Note or Rules Excerpt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Source Title (e.g., Lo Shu Magic Square Rules)") },
                    modifier = Modifier.fillMaxWidth().testTag("study_note_title_input"),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Excerpts, formulas, or correlations") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("study_note_body_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (body.isNotBlank()) onSave(title, body) },
                enabled = body.isNotBlank(),
                modifier = Modifier.testTag("save_study_note_confirm"),
            ) {
                Text("Save to Library")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSaveClaimDialog(
    initialClaim: String,
    defaultCategory: LabFrameCategory,
    onDismiss: () -> Unit,
    onSave: (LabFrameCategory, String, String, Int) -> Unit,
) {
    var category by remember { mutableStateOf(defaultCategory) }
    var claim by remember { mutableStateOf(initialClaim) }
    var criterion by remember { mutableStateOf("") }
    var confidence by remember { mutableFloatStateOf(70f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log AI Claim in Science Lab") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabFrameCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, maxLines = 1) },
                        )
                    }
                }
                OutlinedTextField(
                    value = claim,
                    onValueChange = { claim = it },
                    label = { Text("Claim statement") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = criterion,
                    onValueChange = { criterion = it },
                    label = { Text("Observable test criterion (what confirms/falsifies)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Initial Confidence: ${confidence.roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = confidence,
                    onValueChange = { confidence = it },
                    valueRange = 10f..95f,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (claim.isNotBlank()) {
                        onSave(
                            category,
                            claim,
                            criterion.ifBlank { "Observe lived outcome within 72h–7d against this claim." },
                            confidence.roundToInt(),
                        )
                    }
                },
                enabled = claim.isNotBlank(),
            ) {
                Text("Log Hypothesis")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ChoiceDilemmaDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String) -> Unit,
) {
    var dilemma by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var stake by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choice Assistant — Dilemma Matrix") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dilemma,
                    onValueChange = { dilemma = it },
                    label = { Text("What choice are you facing?") },
                    modifier = Modifier.fillMaxWidth().testTag("choice_dilemma_input"),
                )
                OutlinedTextField(
                    value = optA,
                    onValueChange = { optA = it },
                    label = { Text("Option A (Stay / Current path)") },
                    modifier = Modifier.fillMaxWidth().testTag("choice_opt_a_input"),
                )
                OutlinedTextField(
                    value = optB,
                    onValueChange = { optB = it },
                    label = { Text("Option B (Change / Alternative)") },
                    modifier = Modifier.fillMaxWidth().testTag("choice_opt_b_input"),
                )
                OutlinedTextField(
                    value = stake,
                    onValueChange = { stake = it },
                    label = { Text("Fears, irreversible costs, or timeline") },
                    modifier = Modifier.fillMaxWidth().testTag("choice_stake_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (dilemma.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) {
                        onSubmit(dilemma, optA, optB, stake)
                    }
                },
                enabled = dilemma.isNotBlank() && optA.isNotBlank() && optB.isNotBlank(),
                modifier = Modifier.testTag("choice_submit_button"),
            ) {
                Text("Analyze Trade-offs")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DraftSelfManualConsentDialog(
    draft: DraftSelfManual,
    onDismiss: () -> Unit,
    onSave: (Boolean) -> Unit,
) {
    var allowChoiceMemory by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review & Save Self-Manual V${draft.version}") },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(draft.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Non-diagnostic decision framework grounded in your lived turning points — you may revise or delete anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item { Text("Values:\n${draft.valueHierarchy}", style = MaterialTheme.typography.bodySmall) }
                item { Text("Decision Principles:\n${draft.decisionPrinciples}", style = MaterialTheme.typography.bodySmall) }
                item { Text("Core Tension & Blind Spots:\n${draft.coreTension}", style = MaterialTheme.typography.bodySmall) }
                item { Text("Operating System Questions:\n${draft.operatingQuestions}", style = MaterialTheme.typography.bodySmall) }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = allowChoiceMemory,
                            onCheckedChange = { allowChoiceMemory = it },
                            modifier = Modifier.testTag("manual_consent_checkbox"),
                        )
                        Text(
                            text = "Allow Choice Assistant to reference these distilled value rankings & principles in future decisions (raw private stories stay omitted).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(allowChoiceMemory) },
                modifier = Modifier.testTag("save_self_manual_confirm"),
            ) {
                Text(if (allowChoiceMemory) "Save & Authorize" else "Save Document Only")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Discard") }
        },
    )
}

@Composable
private fun DraftResonanceBeaconDialog(
    defaultDisplayName: String,
    draft: ResonanceDistilledDraft,
    isSignedInUser: Boolean,
    onDismiss: () -> Unit,
    onConfirmSave: (String, String, String, String, String, Boolean, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(defaultDisplayName) }
    var locationCity by remember { mutableStateOf(draft.locationCity) }
    var goalsAndDreams by remember { mutableStateOf(draft.goalsAndDreams) }
    var energeticOffering by remember { mutableStateOf(draft.energeticOffering) }
    var seekingSupport by remember { mutableStateOf(draft.seekingSupport) }
    var openForExchange by remember { mutableStateOf(true) }
    var publishCloud by remember { mutableStateOf(isSignedInUser) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Coach-Distilled Resonance Beacon") },
        text = {
            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = "Review and refine what the Life Coach learned about your direction before saving to the Resonance Network.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Beacon Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = locationCity,
                        onValueChange = { locationCity = it },
                        label = { Text("Location / City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = goalsAndDreams,
                        onValueChange = { goalsAndDreams = it },
                        label = { Text("Goals & Dreams") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = energeticOffering,
                        onValueChange = { energeticOffering = it },
                        label = { Text("Energetic Offering") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = seekingSupport,
                        onValueChange = { seekingSupport = it },
                        label = { Text("Seeking Support") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Open for energetic exchanges", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = openForExchange, onCheckedChange = { openForExchange = it })
                    }
                }
                if (isSignedInUser) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Publish live to Cloud Network", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = publishCloud, onCheckedChange = { publishCloud = it })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmSave(
                        name,
                        locationCity,
                        goalsAndDreams,
                        energeticOffering,
                        seekingSupport,
                        openForExchange,
                        publishCloud && isSignedInUser,
                    )
                },
                modifier = Modifier.testTag("save_distilled_resonance_confirm"),
            ) {
                Text("Save to Resonance Network")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Discard") }
        },
    )
}
