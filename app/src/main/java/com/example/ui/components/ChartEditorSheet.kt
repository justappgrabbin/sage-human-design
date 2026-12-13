package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.firebase.NodeCalculationMode

private data class TimezonePreset(
    val id: String,
    val label: String,
    val defaultOffsetMin: Int,
)

private val COMMON_TIMEZONES = listOf(
    TimezonePreset("America/New_York", "New York (America/New_York)", -240),
    TimezonePreset("America/Chicago", "Chicago (America/Chicago)", -300),
    TimezonePreset("America/Los_Angeles", "Los Angeles (America/Los_Angeles)", -420),
    TimezonePreset("Europe/London", "London (Europe/London)", 0),
    TimezonePreset("Europe/Paris", "Paris / Berlin (Europe/Paris)", 60),
    TimezonePreset("Asia/Shanghai", "Beijing / Shanghai (Asia/Shanghai)", 480),
    TimezonePreset("Asia/Taipei", "Taipei (Asia/Taipei)", 480),
    TimezonePreset("Asia/Tokyo", "Tokyo (Asia/Tokyo)", 540),
    TimezonePreset("Asia/Singapore", "Singapore (Asia/Singapore)", 480),
    TimezonePreset("Australia/Sydney", "Sydney (Australia/Sydney)", 600),
    TimezonePreset("UTC", "UTC (Universal Time)", 0),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChartEditorSheet(
    title: String,
    initialInput: BirthInput,
    initialPrimary: Boolean,
    allowDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (BirthInput, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialInput.name) }
    var birthDate by remember { mutableStateOf(initialInput.birthDate) }
    var birthTime by remember { mutableStateOf(initialInput.birthTime) }
    var timezoneId by remember { mutableStateOf(initialInput.timezoneId) }
    var offsetMinutesText by remember { mutableStateOf(initialInput.utcOffsetMinutes.toString()) }
    var placeLabel by remember { mutableStateOf(initialInput.placeLabel.orEmpty()) }
    var uncertaintyMinutes by remember { mutableIntStateOf(initialInput.uncertaintyMinutes) }
    var nodeMode by remember { mutableStateOf(initialInput.nodeMode) }
    var primaryChart by remember { mutableStateOf(initialPrimary) }
    var tzMenuExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val draftInput = BirthInput(
        name = name.trim(),
        birthDate = birthDate.trim(),
        birthTime = birthTime.trim(),
        timezoneId = timezoneId.trim(),
        utcOffsetMinutes = offsetMinutesText.toIntOrNull() ?: 0,
        uncertaintyMinutes = uncertaintyMinutes,
        nodeMode = nodeMode,
        placeLabel = placeLabel.trim().takeIf { it.isNotEmpty() },
    )
    val showsChinaDstAdvisory = remember(draftInput) {
        BodyGraphAnalyzer.isChinaDstRisk(draftInput)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Chart Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_chart_name"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text("Birth Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.1f).testTag("editor_birth_date"),
                )
                OutlinedTextField(
                    value = birthTime,
                    onValueChange = { birthTime = it },
                    label = { Text("Time (HH:mm 24h)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f).testTag("editor_birth_time"),
                )
            }

            ExposedDropdownMenuBox(
                expanded = tzMenuExpanded,
                onExpandedChange = { tzMenuExpanded = !tzMenuExpanded },
            ) {
                OutlinedTextField(
                    value = timezoneId,
                    onValueChange = { timezoneId = it },
                    label = { Text("IANA Timezone (DST-aware)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzMenuExpanded) },
                    singleLine = true,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("editor_timezone_dropdown"),
                )
                ExposedDropdownMenu(
                    expanded = tzMenuExpanded,
                    onDismissRequest = { tzMenuExpanded = false },
                ) {
                    COMMON_TIMEZONES.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.label) },
                            onClick = {
                                timezoneId = preset.id
                                offsetMinutesText = preset.defaultOffsetMin.toString()
                                tzMenuExpanded = false
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = placeLabel,
                    onValueChange = { placeLabel = it },
                    label = { Text("Birth City / Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f).testTag("editor_place_label"),
                )
                OutlinedTextField(
                    value = offsetMinutesText,
                    onValueChange = { offsetMinutesText = it },
                    label = { Text("Fallback Offset (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f).testTag("editor_offset_minutes"),
                )
            }

            if (showsChinaDstAdvisory) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = "China Daylight Saving advisory",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "China Daylight Saving Advisory (1986–1991, Apr–Sep): Verify whether the recorded clock time was daylight-saving summer time (+1 hour vs standard time). Asia/Shanghai applies historical IANA rules automatically; use ±60m uncertainty if unsure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Birth-Time Uncertainty Window (±minutes)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(0, 15, 30, 60, 120).forEach { mins ->
                        FilterChip(
                            selected = uncertaintyMinutes == mins,
                            onClick = { uncertaintyMinutes = mins },
                            label = { Text(if (mins == 0) "Exact (0m)" else "±${mins}m") },
                            modifier = Modifier.testTag("editor_uncertainty_$mins"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Lunar Node Calculation",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NodeCalculationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = nodeMode == mode,
                            onClick = { nodeMode = mode },
                            label = { Text(mode.displayLabel) },
                            modifier = Modifier.testTag("editor_node_${mode.wireValue}"),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Set as Primary Chart",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Loads automatically on launch across all maps and transits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = primaryChart,
                    onCheckedChange = { primaryChart = it },
                    modifier = Modifier.testTag("editor_primary_switch"),
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (allowDelete && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.height(48.dp).testTag("editor_delete_button"),
                    ) {
                        Text("Delete")
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("editor_cancel_button"),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val dateOk = Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(birthDate.trim())
                        val timeOk = Regex("^\\d{2}:\\d{2}$").matches(birthTime.trim())
                        val parsedTimeOk = runCatching {
                            java.time.LocalDate.parse(birthDate.trim())
                            java.time.LocalTime.parse(birthTime.trim())
                        }.isSuccess
                        when {
                            name.trim().isEmpty() -> validationError = "Please enter a chart name."
                            !dateOk || !timeOk || !parsedTimeOk -> validationError = "Use valid YYYY-MM-DD and 24h HH:mm."
                            timezoneId.trim().isEmpty() -> validationError = "Timezone identifier cannot be blank."
                            else -> onSave(draftInput, primaryChart)
                        }
                    },
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("editor_save_button"),
                ) {
                    Text("Save & Calculate")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
