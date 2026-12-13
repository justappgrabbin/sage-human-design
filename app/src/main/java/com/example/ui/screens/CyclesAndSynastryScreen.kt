package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.BirthInput
import com.example.engine.CompositeChannelKind
import com.example.engine.PlanetaryReturnResult
import com.example.engine.ReadingContentEngine
import com.example.engine.TransitChannelKind
import com.example.engine.ZodiacFrame
import com.example.firebase.SavedChart
import com.example.firebase.UiState
import com.example.ui.viewmodel.AtlasUiState
import java.time.Instant
import java.time.temporal.ChronoUnit

private enum class CyclesSubTab(val label: String) {
    TRANSITS("Transits"),
    PROGRESSIONS("Progressions"),
    ASTRO_BOOLEAN("Astro-HD & Boolean"),
    RETURNS("Life Returns"),
    SYNASTRY("Synastry"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CyclesAndSynastryScreen(
    state: AtlasUiState,
    onUpdateTransitInstant: (Instant) -> Unit,
    onSelectTransitFrame: (ZodiacFrame) -> Unit,
    onUpdateProgressionInstant: (Instant) -> Unit,
    onSelectProgressionFrame: (ZodiacFrame) -> Unit,
    onUpdateReturnsYear: (Int) -> Unit,
    onSelectPartnerSavedChart: (String) -> Unit,
    onApplyCustomPartner: (BirthInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(CyclesSubTab.TRANSITS) }
    var booleanTargetFrame by remember { mutableStateOf(ZodiacFrame.DRACONIC_MEAN) }
    var showProgDesign by remember { mutableStateOf(false) }

    val chart = state.calculatedChart
    val savedCharts = (state.chartsState as? UiState.Success)?.data.orEmpty()
    val partnerOptions = remember(savedCharts, state.selectedChartId) {
        savedCharts.filter { it.id != state.selectedChartId }
    }
    val booleanTargetChart = chart?.let { state.allFrameCharts[booleanTargetFrame] ?: it }
    val booleanEntries = remember(chart, booleanTargetChart) {
        if (chart != null && booleanTargetChart != null) {
            AstrologyTranslationEngine.buildTranslationComparison(chart, booleanTargetChart)
        } else {
            emptyList()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (chart == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Load a birth chart first to explore cycles, progressions, and correlations.")
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cycles, Progressions & Astro-HD Matrix", style = MaterialTheme.typography.headlineSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CyclesSubTab.entries) { tab ->
                            FilterChip(
                                selected = subTab == tab,
                                onClick = { subTab = tab },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("cycles_subtab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            when (subTab) {
                CyclesSubTab.TRANSITS -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Planetary Transit Weather (${state.transitFrame.label})", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${state.transitFrame.roleTitle} · UTC Window: ${state.transitInstant.truncatedTo(ChronoUnit.MINUTES)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ZodiacFrame.entries) { frame ->
                                        FilterChip(
                                            selected = state.transitFrame == frame,
                                            onClick = { onSelectTransitFrame(frame) },
                                            label = { Text(frame.shortLabel) },
                                            modifier = Modifier.testTag("transit_frame_${frame.id}"),
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedButton(onClick = { onUpdateTransitInstant(state.transitInstant.minus(7, ChronoUnit.DAYS)) }) { Text("-7d") }
                                    OutlinedButton(onClick = { onUpdateTransitInstant(state.transitInstant.minus(1, ChronoUnit.DAYS)) }) { Text("-1d") }
                                    Button(onClick = { onUpdateTransitInstant(Instant.now()) }) { Text("Now") }
                                    OutlinedButton(onClick = { onUpdateTransitInstant(state.transitInstant.plus(1, ChronoUnit.DAYS)) }) { Text("+1d") }
                                    OutlinedButton(onClick = { onUpdateTransitInstant(state.transitInstant.plus(7, ChronoUnit.DAYS)) }) { Text("+7d") }
                                }
                            }
                        }
                    }

                    state.transitOverlay?.let { transit ->
                        val baseFrameChart = state.allFrameCharts[state.transitFrame] ?: chart
                        item {
                            val synthesis = ReadingContentEngine.buildTimingSynthesis(baseFrameChart, transit)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Merged Type (${transit.zodiacFrame.shortLabel}): ${transit.mergedType.displayName} · Authority: ${transit.mergedAuthority.displayName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = if (transit.newlyDefinedCenters.isEmpty()) "No open centers newly conditioned in this frame." else "Temporarily Defined: ${transit.newlyDefinedCenters.joinToString { it.displayName }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    synthesis.forEach { (title, body) ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                            Text(body, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("Active Transit Sky (13 Planets · ${transit.zodiacFrame.shortLabel})", style = MaterialTheme.typography.titleMedium)
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    transit.transitActivations.forEach { act ->
                                        val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${act.body.symbol} ${act.body.displayName}${if (act.retrograde) " ℞" else ""}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = "${astro.compactDegree} -> Gate ${act.gateLine} (${act.center.displayName})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            Text(
                                                text = "${astro.element} · ${astro.modality} · Decan ${astro.decan} · ${astro.dignity}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(transit.channels.filter { it.kind != TransitChannelKind.DOMINANCE }) { tc ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${tc.channel.id} ${tc.channel.name}", style = MaterialTheme.typography.titleSmall)
                                        Text(tc.kind.displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Text(ReadingContentEngine.CHANNEL_EXPRESSIONS[tc.channel.id] ?: tc.channel.userLine, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                CyclesSubTab.PROGRESSIONS -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Secondary Progressions (1 Ephemeris Day = 1 Tropical Year)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Anchored on Personality Sun (${state.progressionFrame.label} · ${state.progressionFrame.roleTitle})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ZodiacFrame.entries) { frame ->
                                        FilterChip(
                                            selected = state.progressionFrame == frame,
                                            onClick = { onSelectProgressionFrame(frame) },
                                            label = { Text(frame.shortLabel) },
                                            modifier = Modifier.testTag("prog_frame_${frame.id}"),
                                        )
                                    }
                                }
                                Text(
                                    text = "Target Date: ${state.progressionInstant.toString().take(10)}",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedButton(onClick = { onUpdateProgressionInstant(state.progressionInstant.minus(365L * 5, ChronoUnit.DAYS)) }) { Text("-5y") }
                                    OutlinedButton(onClick = { onUpdateProgressionInstant(state.progressionInstant.minus(365L, ChronoUnit.DAYS)) }) { Text("-1y") }
                                    Button(onClick = { onUpdateProgressionInstant(Instant.now()) }) { Text("Today") }
                                    OutlinedButton(onClick = { onUpdateProgressionInstant(state.progressionInstant.plus(365L, ChronoUnit.DAYS)) }) { Text("+1y") }
                                    OutlinedButton(onClick = { onUpdateProgressionInstant(state.progressionInstant.plus(365L * 5, ChronoUnit.DAYS)) }) { Text("+5y") }
                                }
                            }
                        }
                    }

                    state.secondaryProgression?.let { prog ->
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Age +${"%.2f".format(prog.yearsElapsed)} Years · ${prog.zodiacFrame.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Solo Progressed BodyGraph: ${prog.progressedChart.type.name} | ${prog.progressedChart.authority.name} | Profile ${prog.progressedChart.profile.code}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Natal + Progressed Overlay: ${prog.mergedType.displayName} | ${prog.mergedAuthority.displayName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = if (prog.newlyDefinedCenters.isEmpty()) {
                                            "No additional centers bridged onto your natal ${prog.zodiacFrame.shortLabel} layer."
                                        } else {
                                            "Progressed Newly Defined Centers: ${prog.newlyDefinedCenters.joinToString { it.displayName }}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    if (prog.bridgedChannels.isNotEmpty()) {
                                        Text(
                                            text = "Bridged Channels: ${prog.bridgedChannels.joinToString { "${it.id} ${it.name}" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !showProgDesign,
                                    onClick = { showProgDesign = false },
                                    label = { Text("Progressed Personality (13)") },
                                )
                                FilterChip(
                                    selected = showProgDesign,
                                    onClick = { showProgDesign = true },
                                    label = { Text("Progressed Design -88° (13)") },
                                )
                            }
                        }

                        val progList = if (showProgDesign) prog.progressedChart.designActivations else prog.progressedChart.personalityActivations
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    progList.forEach { act ->
                                        val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${act.body.symbol} ${act.body.displayName}${if (act.retrograde) " ℞" else ""}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = "${astro.compactDegree} -> Gate ${act.gateLine} (C${act.color}.T${act.tone}.B${act.base})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                            Text(
                                                text = "${astro.element} · ${astro.modality} · Decan ${astro.decan} · Ruler: ${astro.signRuler} · ${astro.dignity}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CyclesSubTab.ASTRO_BOOLEAN -> {
                    val targetChart = booleanTargetChart ?: chart
                    val entries = booleanEntries

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Astrology -> HD & Boolean / Magic Squares", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Exact binary hexagram vectors (L1..L6), Later-Heaven Lo Shu Magic Square coordinates, and XOR shifts from Tropical Form.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val md = AstrologyTranslationEngine.exportAstroHdBooleanMarkdown(chart, targetChart)
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Astrology-HD Boolean Sheet — ${chart.input.name}")
                                                putExtra(Intent.EXTRA_TEXT, md)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Export Boolean Correlation Sheet"))
                                        },
                                        modifier = Modifier.height(48.dp).testTag("export_boolean_sheet_button"),
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Export")
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(ZodiacFrame.DRACONIC_MEAN, ZodiacFrame.DRACONIC_TRUE, ZodiacFrame.SIDEREAL_FAGAN)) { frame ->
                                        FilterChip(
                                            selected = booleanTargetFrame == frame,
                                            onClick = { booleanTargetFrame = frame },
                                            label = { Text("${frame.shortLabel} (${frame.roleTitle.substringBefore(" ")})") },
                                            modifier = Modifier.testTag("boolean_target_${frame.id}"),
                                        )
                                    }
                                }
                                Text(
                                    text = "${targetChart.zodiacFrame.label}: ${targetChart.type.name} · ${targetChart.authority.name} · ${targetChart.profile.code} · ${targetChart.definedChannels.size} ch",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    items(entries, key = { "${it.side}_${it.body.key}" }) { row ->
                        val b = row.targetBoolean
                        val astro = row.targetAstroDetail
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "${row.side} ${row.body.symbol} ${row.body.displayName}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Trop ${row.baseActivation.gateLine} -> ${row.targetActivation.gateLine} (XOR ${row.delta.xorMask} · Δ${row.delta.hammingDistance}/6)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = "${row.targetZodiac} (${astro.element} · ${astro.modality} · Decan ${astro.decan} · ${astro.dignity}) | Baseline: ${row.baseZodiac}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "Bin ${b.binaryBottomToTop} | Lo: ${b.lowerTrigram.name} [LoShu ${b.lowerTrigram.loShuNumber}] · Up: ${b.upperTrigram.name} [LoShu ${b.upperTrigram.loShuNumber}] · 8×8(${b.lowerTrigram.matrixIndex},${b.upperTrigram.matrixIndex})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = row.delta.structuralInference,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }

                CyclesSubTab.RETURNS -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text("Solar Return Reference Year", style = MaterialTheme.typography.titleMedium)
                                    Text("Natal Year: ${state.lifeReturns?.natalYear ?: chart.input.birthDate.take(4)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onUpdateReturnsYear(state.returnsReferenceYear - 1) }) { Text("-1") }
                                    Text("${state.returnsReferenceYear}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedButton(onClick = { onUpdateReturnsYear(state.returnsReferenceYear + 1) }) { Text("+1") }
                                }
                            }
                        }
                    }

                    state.lifeReturns?.let { ret ->
                        val itemsList = listOfNotNull(
                            ret.solarReturn,
                            ret.designReturn,
                            ret.saturnReturn1,
                            ret.uranusOpposition,
                            ret.chironReturn,
                            ret.saturnReturn2,
                        )
                        items(itemsList) { item ->
                            ReturnCard(item)
                        }
                    }
                }

                CyclesSubTab.SYNASTRY -> {
                    item {
                        SynastryPartnerSelector(
                            partnerOptions = partnerOptions,
                            selectedPartnerId = state.partnerChartId,
                            useCustom = state.useCustomPartner,
                            customInput = state.customPartnerInput,
                            onSelectSavedPartner = onSelectPartnerSavedChart,
                            onApplyCustom = onApplyCustomPartner,
                        )
                    }

                    state.compositeResult?.let { comp ->
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${comp.primaryChart.input.name} x ${comp.secondaryChart.input.name}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Center Split ${comp.centerRatioLabel} · Composite ${comp.compositeType.displayName} (${comp.compositeDefinition.displayName})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(comp.centerRatioSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(
                                        text = "Electro: ${comp.electromagneticCount} · Companion: ${comp.companionshipCount} · Compromise: ${comp.compromiseCount} · Dominance: ${comp.dominanceCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }

                        val synthesis = ReadingContentEngine.buildCompositeSynthesis(comp)
                        items(synthesis) { (title, body) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        items(comp.channels) { ch ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${ch.channel.id} ${ch.channel.name}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = ch.kind.displayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ch.kind == CompositeChannelKind.COMPROMISE) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text("Carrier: ${ch.carrierLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ch.kind.themeSummary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ReturnCard(ret: PlanetaryReturnResult) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ret.title, style = MaterialTheme.typography.titleMedium)
                Text(ret.bodyName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (ret.passes.isEmpty()) {
                Text("Search window: ${ret.windowStartUtc.take(10)} to ${ret.windowEndUtc.take(10)} (${ret.status})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                ret.passes.forEachIndexed { idx, pass ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Pass ${idx + 1} (${pass.direction})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(pass.exactTimeUtc.replace("T", " ").take(19) + " UTC", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                        pass.sunGateLine?.let { gl ->
                            Text("Gate $gl", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            ret.annualGatesTheme?.let { theme ->
                Text("Return Incarnation / Nodal Focus: $theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SynastryPartnerSelector(
    partnerOptions: List<SavedChart>,
    selectedPartnerId: String?,
    useCustom: Boolean,
    customInput: BirthInput,
    onSelectSavedPartner: (String) -> Unit,
    onApplyCustom: (BirthInput) -> Unit,
) {
    var partnerName by remember(customInput) { mutableStateOf(customInput.name) }
    var partnerDate by remember(customInput) { mutableStateOf(customInput.birthDate) }
    var partnerTime by remember(customInput) { mutableStateOf(customInput.birthTime) }
    var partnerOffset by remember(customInput) { mutableStateOf(customInput.utcOffsetMinutes.toString()) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Partner Selection for Composite BodyGraph", style = MaterialTheme.typography.titleMedium)
            if (partnerOptions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(partnerOptions, key = { it.id }) { chart ->
                        FilterChip(
                            selected = !useCustom && selectedPartnerId == chart.id,
                            onClick = { onSelectSavedPartner(chart.id) },
                            label = { Text(chart.name) },
                        )
                    }
                }
            }
            Text("Or compare against custom birth data:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = partnerName,
                    onValueChange = { partnerName = it },
                    label = { Text("Partner Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = partnerDate,
                    onValueChange = { partnerDate = it },
                    label = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = partnerTime,
                    onValueChange = { partnerTime = it },
                    label = { Text("HH:mm") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = partnerOffset,
                    onValueChange = { partnerOffset = it },
                    label = { Text("UTC Offset (min)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val validDate = runCatching { java.time.LocalDate.parse(partnerDate.trim()) }.isSuccess
                        val validTime = runCatching { java.time.LocalTime.parse(partnerTime.trim()) }.isSuccess
                        if (validDate && validTime && partnerName.isNotBlank()) {
                            onApplyCustom(
                                BirthInput(
                                    name = partnerName.trim(),
                                    birthDate = partnerDate.trim(),
                                    birthTime = partnerTime.trim(),
                                    timezoneId = "UTC",
                                    utcOffsetMinutes = (partnerOffset.toIntOrNull() ?: 0).coerceIn(-720, 840),
                                )
                            )
                        }
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Compare")
                }
            }
        }
    }
}
