package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AstrologyTranslationEngine
import com.example.engine.CalculatedChart
import com.example.engine.EphemerisEngine
import com.example.engine.HdConstantsBundle
import com.example.engine.PlanetBody
import com.example.engine.ReadingContentEngine
import com.example.engine.ResonanceEngine
import com.example.ui.theme.TerracottaDesign
import com.example.ui.viewmodel.InspectorTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MechanicInspectorSheet(
    target: InspectorTarget,
    chart: CalculatedChart,
    constants: HdConstantsBundle,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (target) {
                is InspectorTarget.Center -> {
                    val isDefined = chart.definedCenters.contains(target.centerId)
                    val meta = constants.centersMeta[target.centerId]
                    val gatesInCenter = chart.activatedGates.filter { it.center == target.centerId }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isDefined) definedCenterColor(target.centerId) else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                        Column {
                            Text(
                                text = "${target.centerId.displayName} Center",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = if (isDefined) "Defined (Fixed internal processing)" else "Undefined / Open (High contextual perception)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDefined) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }

                    InspectorCard(
                        label = if (isDefined) "Defined Mechanical Function" else "Open-Center Vulnerability & Wisdom",
                        body = if (isDefined) meta?.definedTheme.orEmpty() else meta?.undefinedTheme.orEmpty(),
                    )

                    InspectorCard(
                        label = "Your Active Gates Here (${gatesInCenter.size})",
                        body = if (gatesInCenter.isEmpty()) {
                            "0 active gates here in ${chart.zodiacFrame.label} — clean open receptor without fixed bias."
                        } else {
                            gatesInCenter.joinToString("\n") { g ->
                                "• Gate ${g.gate} ${g.name} [${g.owner.name.lowercase()}] — ${g.keyword}"
                            }
                        },
                    )
                }

                is InspectorTarget.Gate -> {
                    val gate = target.gate
                    val meta = constants.gatesMeta[gate.gate]
                    val highlight = ReadingContentEngine.GATE_TALENT_HIGHLIGHTS[gate.gate]
                    val connectedChannels = constants.channels.filter { it.gateA == gate.gate || it.gateB == gate.gate }
                    val boolInfo = AstrologyTranslationEngine.booleanInfoForGate(gate.gate)

                    Text(
                        text = "Gate ${gate.gate} — ${gate.name}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${gate.center.displayName} • ${gate.hexagram} • ${if (gate.isHanging) "Hanging Gate" else "Defined Channel"} • ${chart.zodiacFrame.shortLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    InspectorCard(
                        label = "Astrology & Planetary Imprints (${chart.zodiacFrame.label})",
                        body = buildString {
                            if (gate.designBodies.isNotEmpty()) {
                                val acts = chart.designActivations.filter { it.gate == gate.gate }
                                appendLine("Design (Red): " + acts.joinToString { "${it.body.displayName} ${it.fullSubstructure} [${EphemerisEngine.formatZodiacCompact(it.lonDeg)}]" })
                            }
                            if (gate.personalityBodies.isNotEmpty()) {
                                val acts = chart.personalityActivations.filter { it.gate == gate.gate }
                                append("Personality (Black): " + acts.joinToString { "${it.body.displayName} ${it.fullSubstructure} [${EphemerisEngine.formatZodiacCompact(it.lonDeg)}]" })
                            }
                        }.trim(),
                    )

                    InspectorCard(
                        label = "Boolean 6-Bit & Lo Shu Magic Square Coordinates",
                        body = "Binary (L1..L6): ${boolInfo.binaryBottomToTop} (${boolInfo.yangCount} Yang / ${boolInfo.yinCount} Yin)\n" +
                            "Lower Trigram: ${boolInfo.lowerTrigram.name} [${boolInfo.lowerTrigram.bits}] · Lo Shu ${boolInfo.lowerTrigram.loShuPosition}\n" +
                            "Upper Trigram: ${boolInfo.upperTrigram.name} [${boolInfo.upperTrigram.bits}] · Lo Shu ${boolInfo.upperTrigram.loShuPosition}\n" +
                            "8×8 Matrix: (${boolInfo.lowerTrigram.matrixIndex}, ${boolInfo.upperTrigram.matrixIndex}) · Complement Polarity: Gate ${boolInfo.complementGate}",
                    )

                    InspectorCard(
                        label = highlight?.first ?: "Core Keyword: ${meta?.keyword ?: gate.keyword}",
                        body = highlight?.second ?: "Carries sustained focus around '${gate.keyword}' anchored through ${gate.center.displayName}.",
                    )

                    if (highlight != null) {
                        InspectorCard(
                            label = "Conditioning / Shadow Alert",
                            body = highlight.third,
                        )
                    }

                    InspectorCard(
                        label = "Harmonic Channel Partners",
                        body = connectedChannels.joinToString("\n") { ch ->
                            val other = if (ch.gateA == gate.gate) ch.gateB else ch.gateA
                            val hasPartner = chart.allActivatedGateNumbers.contains(other)
                            "• ${ch.id} ${ch.name} (${if (hasPartner) "Defined in this layer" else "Seeks Gate $other in others/transits"})"
                        },
                    )
                }

                is InspectorTarget.Channel -> {
                    val ch = target.channel
                    Text(
                        text = "${ch.id} — ${ch.name}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${ch.centers.first.displayName} <-> ${ch.centers.second.displayName} • ${ch.circuitGroup} / ${ch.subCircuit}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InspectorCard(
                        label = "Embodied Flow",
                        body = ReadingContentEngine.CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine,
                    )
                    ReadingContentEngine.CHANNEL_MISUSES[ch.id]?.let { misuse ->
                        InspectorCard(label = "Misuse & Exhaustion Trap", body = misuse)
                    }
                    ReadingContentEngine.CHANNEL_PRACTICES[ch.id]?.let { practice ->
                        InspectorCard(label = "Real-World Practice", body = practice)
                    }
                }

                is InspectorTarget.Activation -> {
                    val act = target.activation
                    val gateMeta = constants.gatesMeta[act.gate]
                    val boolInfo = AstrologyTranslationEngine.booleanInfoForGate(act.gate)
                    val astro = AstrologyTranslationEngine.astrologyPlacementInfo(act.body, act.lonDeg)
                    val isDesign = target.sideLabel.startsWith("Design")
                    val crossRole = when {
                        act.body == PlanetBody.SUN && !isDesign -> "Personality Sun — Conscious Life Purpose & Incarnation Cross Anchor (${chart.incarnationCross.name})"
                        act.body == PlanetBody.EARTH && !isDesign -> "Personality Earth — Conscious Grounding Pillar of ${chart.incarnationCross.name}"
                        act.body == PlanetBody.SUN && isDesign -> "Design Sun — Unconscious Form Vehicle & Cross Fuel (${chart.incarnationCross.quarterName} Quarter)"
                        act.body == PlanetBody.EARTH && isDesign -> "Design Earth — Somatic Stabilization & Cross Root"
                        else -> null
                    }
                    Text(
                        text = "${act.body.symbol} ${act.body.displayName} — ${target.sideLabel}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isDesign) TerracottaDesign else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${astro.formattedDegree} -> Gate ${act.gate}.${act.line} • C${act.color} T${act.tone} B${act.base}${if (act.retrograde) " • ℞" else ""}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InspectorCard(
                        label = "Gate ${act.gate}.${act.line} & Line Expression",
                        body = "Gate ${act.gate}: ${gateMeta?.name.orEmpty()} (${gateMeta?.hexagram.orEmpty()}) • ${gateMeta?.keyword.orEmpty()}\n" +
                            "Line Resonance: ${ResonanceEngine.lineThemeFor(act.line)}\n" +
                            "Substructure: Color ${act.color} · Tone ${act.tone} · Base ${act.base} • Ecliptic ${"%.4f".format(act.lonDeg)}°" +
                            (crossRole?.let { "\nIncarnation Cross Role: $it" } ?: ""),
                    )
                    InspectorCard(
                        label = "Western Astrology Placement (${chart.zodiacFrame.shortLabel})",
                        body = "Sign: ${astro.signSymbol} ${astro.signName} (Decan ${astro.decan}) • ${astro.element} · ${astro.modality} · ${astro.polarity}\n" +
                            "Sign Ruler: ${astro.signRuler} • Planetary Dignity: ${astro.dignity}\n" +
                            "Principle: ${astro.signTheme}",
                    )
                    InspectorCard(
                        label = "Boolean & Lo Shu Magic Square Position",
                        body = "6-Bit Vector (L1..L6): ${boolInfo.binaryBottomToTop}\n" +
                            "Lower ${boolInfo.lowerTrigram.name} (Lo Shu ${boolInfo.lowerTrigram.loShuNumber}) · Upper ${boolInfo.upperTrigram.name} (Lo Shu ${boolInfo.upperTrigram.loShuNumber})\n" +
                            "Matrix Cell: (${boolInfo.lowerTrigram.matrixIndex}, ${boolInfo.upperTrigram.matrixIndex}) · Complement: Gate ${boolInfo.complementGate}",
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InspectorCard(label: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
