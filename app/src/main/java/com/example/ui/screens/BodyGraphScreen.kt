package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.BirthInput
import com.example.engine.CalculatedChart
import com.example.engine.HdAssetLoader
import com.example.engine.PlanetaryActivation
import com.example.engine.ReadingContentEngine
import com.example.engine.SensitivityReport
import com.example.engine.ZodiacFrame
import com.example.firebase.NodeCalculationMode
import com.example.firebase.SavedChart
import com.example.firebase.UiState
import com.example.ui.components.ChartEditorSheet
import com.example.ui.components.MechanicInspectorSheet
import com.example.ui.components.RaveBodyGraphSection
import com.example.ui.viewmodel.AtlasUiState
import com.example.ui.viewmodel.InspectorTarget

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyGraphScreen(
    state: AtlasUiState,
    onSelectChart: (String) -> Unit,
    onSelectZodiacFrame: (ZodiacFrame) -> Unit,
    onSaveChart: (existingId: String?, BirthInput, primary: Boolean) -> Unit,
    onDeleteChart: (String) -> Unit,
    onOpenInspector: (InspectorTarget?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val constants = remember(context) { HdAssetLoader.constants(context) }

    var editingExistingChart by remember { mutableStateOf<SavedChart?>(null) }
    var showCreateChartSheet by remember { mutableStateOf(false) }
    var showTrustChainDialog by remember { mutableStateOf(false) }

    val chartsList = (state.chartsState as? UiState.Success)?.data.orEmpty()
    val activeSaved = chartsList.firstOrNull { it.id == state.selectedChartId }
    val chart = state.activeFrameChart

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1) Chart Switcher & Action Bar
            item {
                ChartSwitcherHeader(
                    charts = chartsList,
                    selectedChartId = state.selectedChartId,
                    onSelectChart = onSelectChart,
                    onCreateNew = { showCreateChartSheet = true },
                    onEditCurrent = { editingExistingChart = activeSaved },
                )
            }

            if (state.chartsState is UiState.Loading || (state.isCalculatingChart && chart == null)) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Computing Tropical, Draconic Mean/True & Fagan-Bradley ephemeris...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (state.chartsState is UiState.Error) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.chartsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else if (chart != null) {
                // 2) Birth Timestamp, Sensitivity Pill & Calculation Trust Chain
                item {
                    ChartMetadataRibbon(
                        chart = chart,
                        sensitivity = state.sensitivityReport,
                        onOpenTrustChain = { showTrustChainDialog = true },
                        onEditBirthTime = { editingExistingChart = activeSaved },
                    )
                }

                // 2b) Multi-Frame Consciousness Layer Selector (Tropical / Draconic Mean / Draconic True / Fagan Sidereal)
                item {
                    ZodiacFrameLayerSelector(
                        selectedFrame = state.selectedZodiacFrame,
                        activeChart = chart,
                        onSelectFrame = onSelectZodiacFrame,
                    )
                }

                // 3) Interactive Authentic Rave BodyGraph + Symmetrical Planet Tables + Variables
                item {
                    RaveBodyGraphSection(
                        chart = chart,
                        selectedInspector = state.inspectorTarget,
                        onSelectInspector = onOpenInspector,
                    )
                }

                // 4) 4-Column Quick Mechanics Grid + Incarnation Cross
                item {
                    QuickMechanicsCard(chart = chart)
                }

                // 4b) Astrology Placements Table (Sign, Element, Modality, Decan, Dignity + Gate.Line)
                item {
                    AstrologyPlacementsSection(
                        chart = chart,
                        onSelectActivation = { side, act ->
                            onOpenInspector(InspectorTarget.Activation(side, act))
                        },
                    )
                }

                // 5) "First Know These Three Things"
                item {
                    FirstThreeThingsSection(chart = chart)
                }

                // 6) Defined Channels Expanded Cards
                item {
                    DefinedChannelsSection(
                        chart = chart,
                        onSelectChannel = { ch -> onOpenInspector(InspectorTarget.Channel(ch)) },
                    )
                }

                // 7) Circuitry Balance & Hanging / Split-Bridge Gates
                item {
                    CircuitryAndHangingSection(
                        chart = chart,
                        constants = constants,
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showCreateChartSheet) {
        ChartEditorSheet(
            title = "New Birth Chart",
            initialInput = BirthInput(),
            initialPrimary = chartsList.isEmpty(),
            allowDelete = false,
            onDismiss = { showCreateChartSheet = false },
            onSave = { input, primary ->
                showCreateChartSheet = false
                onSaveChart(null, input, primary)
            },
        )
    }

    editingExistingChart?.let { saved ->
        ChartEditorSheet(
            title = "Edit Birth Chart",
            initialInput = BirthInput(
                name = saved.name,
                birthDate = saved.birthDate,
                birthTime = saved.birthTime,
                timezoneId = saved.timezoneId,
                utcOffsetMinutes = saved.utcOffsetMinutes.toInt(),
                uncertaintyMinutes = saved.uncertaintyMinutes.toInt(),
                nodeMode = NodeCalculationMode.fromWire(saved.nodeMode),
                placeLabel = saved.placeLabel,
            ),
            initialPrimary = saved.primaryChart,
            allowDelete = chartsList.size > 1,
            onDismiss = { editingExistingChart = null },
            onSave = { input, primary ->
                editingExistingChart = null
                onSaveChart(saved.id, input, primary)
            },
            onDelete = {
                editingExistingChart = null
                onDeleteChart(saved.id)
            },
        )
    }

    if (showTrustChainDialog && chart != null) {
        AlertDialog(
            onDismissRequest = { showTrustChainDialog = false },
            title = { Text("Calculation Trust Chain (${chart.zodiacFrame.label})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Every planetary activation is computed natively on-device with no remote ephemeris proxies:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text("• Planetary Engine: Embedded VSOP87B/D (Sun through Neptune), Meeus Ch. 47 Lunar Theory + True/Mean Nodes, Meeus Ch. 37 Pluto, and 15-day Chiron ephemeris.", style = MaterialTheme.typography.bodySmall)
                    Text("• Frame Anchor: ${chart.frameAnchorNote.ifBlank { chart.zodiacFrame.roleSubtitle }}", style = MaterialTheme.typography.bodySmall)
                    Text("• Design Moment: Regula-falsi solver targeting exact -88.0000° solar arc before Personality Sun (Residual error: ${"%.6f".format(chart.solarArcErrorDeg)}°).", style = MaterialTheme.typography.bodySmall)
                    Text("• Mandala Substructure: Exact 1/192° rational base arithmetic (302° Rave Wheel offset; 64 Gates x 6 Lines x 6 Colors x 6 Tones x 5 Bases).", style = MaterialTheme.typography.bodySmall)
                    Text("• Birth UTC: ${chart.birthUtcIso}\n• Design UTC: ${chart.designUtcIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrustChainDialog = false }) { Text("Close") }
            },
        )
    }

    state.inspectorTarget?.let { target ->
        if (chart != null) {
            MechanicInspectorSheet(
                target = target,
                chart = chart,
                constants = constants,
                onDismiss = { onOpenInspector(null) },
            )
        }
    }
}

@Composable
private fun ZodiacFrameLayerSelector(
    selectedFrame: ZodiacFrame,
    activeChart: CalculatedChart,
    onSelectFrame: (ZodiacFrame) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "CONSCIOUSNESS LAYER (PERSONALITY SUN ANCHOR)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ZodiacFrame.entries) { frame ->
                    FilterChip(
                        selected = selectedFrame == frame,
                        onClick = { onSelectFrame(frame) },
                        label = {
                            Text(
                                text = when (frame) {
                                    ZodiacFrame.TROPICAL -> "Tropical (Form)"
                                    ZodiacFrame.DRACONIC_MEAN -> "Drac. Mean (Indiv.)"
                                    ZodiacFrame.DRACONIC_TRUE -> "Drac. True (Ego)"
                                    ZodiacFrame.SIDEREAL_FAGAN -> "Fagan Sidereal (Mind)"
                                },
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.testTag("frame_chip_${frame.id}"),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${selectedFrame.label} — ${selectedFrame.roleTitle}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = activeChart.frameAnchorNote.ifBlank { selectedFrame.roleSubtitle },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChartSwitcherHeader(
    charts: List<SavedChart>,
    selectedChartId: String?,
    onSelectChart: (String) -> Unit,
    onCreateNew: () -> Unit,
    onEditCurrent: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(charts, key = { it.id }) { item ->
                FilterChip(
                    selected = item.id == selectedChartId,
                    onClick = { onSelectChart(item.id) },
                    label = {
                        Text(
                            text = if (item.primaryChart) "${item.name} ★" else item.name,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("chart_chip_${item.id}"),
                )
            }
        }
        IconButton(
            onClick = onEditCurrent,
            enabled = selectedChartId != null,
            modifier = Modifier.size(48.dp).testTag("edit_chart_button"),
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit active chart")
        }
        OutlinedButton(
            onClick = onCreateNew,
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.height(48.dp).testTag("add_chart_button"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("New")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartMetadataRibbon(
    chart: CalculatedChart,
    sensitivity: SensitivityReport?,
    onOpenTrustChain: () -> Unit,
    onEditBirthTime: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chart.input.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${chart.input.birthDate} · ${chart.input.birthTime} (${chart.input.timezoneId}) · ${chart.input.nodeMode.displayLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AssistChip(
                    onClick = onOpenTrustChain,
                    leadingIcon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Trust Chain") },
                    modifier = Modifier.testTag("trust_chain_chip"),
                )
            }

            if (chart.chinaDstAdvisory) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
                        .clickable { onEditBirthTime() }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "China Daylight Saving (1986–1991, Apr–Sep) period detected — double-check clock vs standard time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            if (sensitivity != null && !sensitivity.stable) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "±${sensitivity.windowMinutes}m Sensitivity Alert: ${sensitivity.changedFields.joinToString()} shift across your time window. Review both scenarios in the Readings & Lab tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickMechanicsCard(chart: CalculatedChart) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "CORE MECHANICS AT A GLANCE (${chart.zodiacFrame.shortLabel.uppercase()})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2,
            ) {
                MechanicTile("Type & Strategy", "${chart.type.name}\n${chart.type.strategyShort}", Modifier.weight(1f))
                MechanicTile("Inner Authority", "${chart.authority.name}\n${chart.definition.name}", Modifier.weight(1f))
                MechanicTile("Profile & Angle", "${chart.profile.code} ${chart.profile.name}\n${chart.profile.angle.displayName}", Modifier.weight(1f))
                MechanicTile("Signature / Not-Self", "${chart.type.signature}\nvs ${chart.type.notSelf}", Modifier.weight(1f))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                    .padding(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Incarnation Cross (${chart.incarnationCross.quarterName})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = chart.incarnationCross.formatted,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = chart.incarnationCross.quarterTheme,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AstrologyPlacementsSection(
    chart: CalculatedChart,
    onSelectActivation: (String, PlanetaryActivation) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showDesignSide by remember { mutableStateOf(false) }
    val activeList = if (showDesignSide) chart.designActivations else chart.personalityActivations
    val sideTitle = if (showDesignSide) "Design (-88° Red)" else "Personality (Birth Black)"

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("toggle_astrology_placements_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Astrology Placement Details (${chart.zodiacFrame.shortLabel})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Signs, Elements, Modalities, Decans, Dignities & Gates for all 26 bodies",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = if (expanded) "Hide" else "Show All",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (expanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showDesignSide,
                        onClick = { showDesignSide = false },
                        label = { Text("Personality (13)") },
                        modifier = Modifier.testTag("astro_side_personality"),
                    )
                    FilterChip(
                        selected = showDesignSide,
                        onClick = { showDesignSide = true },
                        label = { Text("Design -88° (13)") },
                        modifier = Modifier.testTag("astro_side_design"),
                    )
                }
                activeList.forEach { act ->
                    val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                    val boolInfo = AstrologyTranslationEngine.booleanInfoForGate(act.gate)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSelectActivation(sideTitle, act) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${act.body.symbol} ${act.body.displayName}${if (act.retrograde) " ℞" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${astro.compactDegree} -> Gate ${act.gateLine} (C${act.color}.T${act.tone}.B${act.base})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "${astro.element} · ${astro.modality} · Decan ${astro.decan} · Ruler: ${astro.signRuler} · ${astro.dignity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${astro.signTheme} | Bin ${boolInfo.binaryBottomToTop} · Lo Shu ${boolInfo.lowerTrigram.loShuNumber}/${boolInfo.upperTrigram.loShuNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MechanicTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FirstThreeThingsSection(chart: CalculatedChart) {
    val things = remember(chart) { ReadingContentEngine.firstKnowThreeThings(chart) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "First Know These Three Things",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Whole-chart orientation before zooming into isolated gates — honoring your body mechanics in plain life terms.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        things.forEach { thing ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = thing.number,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = thing.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = thing.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = thing.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Observation Hook: ${thing.verificationHook}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DefinedChannelsSection(
    chart: CalculatedChart,
    onSelectChannel: (com.example.engine.DefinedChannel) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Defined Channels (${chart.definedChannels.size}/36)",
            style = MaterialTheme.typography.headlineSmall,
        )
        if (chart.definedChannels.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Text(
                    text = "0 Defined Channels (Reflector architecture in this layer). Intelligence reflects groups, environments, and long lunar timing rather than fixed internal motor-channel grooves.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            chart.definedChannels.forEach { ch ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                        .clickable { onSelectChannel(ch) }
                        .testTag("defined_channel_${ch.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${ch.id} — ${ch.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${ch.circuitGroup} · ${ch.subCircuit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = "${ch.centers.first.displayName} <-> ${ch.centers.second.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = ReadingContentEngine.CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        ReadingContentEngine.CHANNEL_MISUSES[ch.id]?.let { misuse ->
                            Text(
                                text = "Watch Misuse: $misuse",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircuitryAndHangingSection(
    chart: CalculatedChart,
    constants: com.example.engine.HdConstantsBundle,
) {
    val groups = remember(chart, constants) { ReadingContentEngine.hangingGateGroups(chart, constants) }
    val balance = chart.circuitryBalance

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Circuitry Balance & Hanging Gate Bridges",
                style = MaterialTheme.typography.titleLarge,
            )

            if (balance.totalDefinedChannels > 0) {
                listOf("individual" to "Individual (Empowerment & Mutative)", "tribal" to "Tribal (Support, Agreements & Craft)", "collective" to "Collective (Logic, Sensing & Sharing)")
                    .forEach { (key, label) ->
                        val share = balance.groups[key]
                        val pct = ((share?.ratio ?: 0.0) * 100).toInt()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall)
                                Text("${share?.count ?: 0} ch ($pct%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { (share?.ratio ?: 0.0).toFloat() },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.extraSmall),
                            )
                        }
                    }
            }

            if (groups.crossIslandBridges.isNotEmpty()) {
                GateGroupBlock("Cross-Island Split Bridges (Strong Interpersonal Magnetism)", groups.crossIslandBridges)
            }
            if (groups.definedCenterHanging.isNotEmpty()) {
                GateGroupBlock("Defined-Center Hanging Gates", groups.definedCenterHanging)
            }
            if (groups.undefinedCenterDormant.isNotEmpty()) {
                GateGroupBlock("Undefined-Center Dormant Gates (Activated in Contact / Transits)", groups.undefinedCenterDormant)
            }
            if (groups.openCenterContracts.isNotEmpty()) {
                GateGroupBlock("Open-Center Conditioning Contracts", groups.openCenterContracts)
            }
        }
    }
}

@Composable
private fun GateGroupBlock(title: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        items.forEach { item ->
            Text(
                text = "• $item",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
