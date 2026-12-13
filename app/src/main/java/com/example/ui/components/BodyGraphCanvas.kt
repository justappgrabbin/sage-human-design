package com.example.ui.components

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ActivationOwner
import com.example.engine.ActivatedGateSummary
import com.example.engine.ArrowDirection
import com.example.engine.CalculatedChart
import com.example.engine.CenterId
import com.example.engine.DefinedChannel
import com.example.engine.HdAssetLoader
import com.example.engine.HumanDesignVariables
import com.example.engine.PlanetaryActivation
import com.example.ui.theme.ActiveGateBadgeFill
import com.example.ui.theme.CenterAjnaFill
import com.example.ui.theme.CenterEgoFill
import com.example.ui.theme.CenterGFill
import com.example.ui.theme.CenterHeadFill
import com.example.ui.theme.CenterRootFill
import com.example.ui.theme.CenterSacralFill
import com.example.ui.theme.CenterSolarPlexusFill
import com.example.ui.theme.CenterSpleenFill
import com.example.ui.theme.CenterThroatFill
import com.example.ui.theme.PersonalityInk
import com.example.ui.theme.TerracottaDesign
import com.example.ui.viewmodel.InspectorTarget
import kotlin.math.hypot

private data class ParsedBodyGraphGeometry(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val gateSpanPath: Path,
    val gatePaths: Map<String, Path>,
    val centerPaths: Map<CenterId, Path>,
    val centerBounds: Map<CenterId, RectF>,
    val gateBadges: Map<Int, Offset>,
)

@Composable
fun RaveBodyGraphSection(
    chart: CalculatedChart,
    selectedInspector: InspectorTarget?,
    onSelectInspector: (InspectorTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val geometry = remember(context) {
        val raw = HdAssetLoader.bodyGraphTemplate(context)
        val parser = PathParser()
        val parsedGatePaths = raw.gatePaths.mapValues { (_, d) ->
            parser.parsePathString(d).toPath()
        }
        val parsedCenterPaths = CenterId.entries.associateWith { cid ->
            val d = raw.centerPaths[cid.svgKey].orEmpty()
            parser.parsePathString(d).toPath()
        }
        val centerBounds = parsedCenterPaths.mapValues { (_, path) ->
            val rect = RectF()
            @Suppress("DEPRECATION")
            path.asAndroidPath().computeBounds(rect, true)
            rect
        }
        ParsedBodyGraphGeometry(
            viewBoxWidth = raw.viewBoxWidth,
            viewBoxHeight = raw.viewBoxHeight,
            gateSpanPath = parser.parsePathString(raw.gateSpanPath).toPath(),
            gatePaths = parsedGatePaths,
            centerPaths = parsedCenterPaths,
            centerBounds = centerBounds,
            gateBadges = raw.gateBadges.mapValues { (_, b) -> Offset(b.cx, b.cy) },
        )
    }

    var showSubstructure by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VariablesBanner(
            variables = chart.variables,
            onToggleSubstructure = { showSubstructure = !showSubstructure },
            showSubstructure = showSubstructure,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Left column: Unconscious Design (Red)
                    PlanetaryColumn(
                        title = "DESIGN",
                        headerColor = TerracottaDesign,
                        activations = chart.designActivations,
                        isDesign = true,
                        showSubstructure = showSubstructure,
                        onTapActivation = { act ->
                            onSelectInspector(InspectorTarget.Activation("Design (Red)", act))
                        },
                        modifier = Modifier.weight(0.24f),
                    )

                    // Centerpiece: Authentic SVG Rave BodyGraph Canvas
                    BodyGraphCanvas(
                        geometry = geometry,
                        chart = chart,
                        selectedInspector = selectedInspector,
                        onSelectInspector = onSelectInspector,
                        modifier = Modifier
                            .weight(0.52f)
                            .padding(horizontal = 2.dp),
                    )

                    // Right column: Conscious Personality (Black)
                    PlanetaryColumn(
                        title = "PERSONALITY",
                        headerColor = MaterialTheme.colorScheme.onSurface,
                        activations = chart.personalityActivations,
                        isDesign = false,
                        showSubstructure = showSubstructure,
                        onTapActivation = { act ->
                            onSelectInspector(InspectorTarget.Activation("Personality (Black)", act))
                        },
                        modifier = Modifier.weight(0.24f),
                    )
                }

                // Legend + interactive hint
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendChip(color = TerracottaDesign, label = "Design")
                        LegendChip(color = MaterialTheme.colorScheme.onSurface, label = "Personality")
                        LegendChip(color = TerracottaDesign, secondaryColor = MaterialTheme.colorScheme.onSurface, label = "Dual")
                    }
                    Text(
                        text = "Tap any center, gate, or planet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
    secondaryColor: Color? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (secondaryColor == null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        } else {
            Row(modifier = Modifier.size(10.dp, 8.dp).clip(CircleShape)) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(color))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(secondaryColor))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VariablesBanner(
    variables: HumanDesignVariables,
    showSubstructure: Boolean,
    onToggleSubstructure: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable { onToggleSubstructure() }
            .testTag("variables_banner_toggle"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "VARIABLES ${variables.code}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "D: ${variables.determination.direction.arrowGlyph()} ${variables.determination.colorName} • E: ${variables.environment.direction.arrowGlyph()} ${variables.environment.colorName} • M: ${variables.motivation.direction.arrowGlyph()} ${variables.motivation.colorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (showSubstructure) "Hide C·T·B" else "Show C·T·B",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private fun ArrowDirection.arrowGlyph(): String = if (this == ArrowDirection.L) "\u2190" else "\u2192"

@Composable
private fun PlanetaryColumn(
    title: String,
    headerColor: Color,
    activations: List<PlanetaryActivation>,
    isDesign: Boolean,
    showSubstructure: Boolean,
    onTapActivation: (PlanetaryActivation) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = headerColor,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
        )
        activations.forEach { act ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable { onTapActivation(act) }
                    .padding(horizontal = 3.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isDesign) Arrangement.Start else Arrangement.End,
            ) {
                if (isDesign) {
                    Text(
                        text = act.body.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        color = TerracottaDesign,
                        modifier = Modifier.width(14.dp),
                    )
                    Text(
                        text = buildString {
                            append(act.gateLine)
                            if (act.retrograde) append("℞")
                            if (showSubstructure) append(" ${act.color}.${act.tone}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = TerracottaDesign,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = buildString {
                            if (showSubstructure) append("${act.color}.${act.tone} ")
                            append(act.gateLine)
                            if (act.retrograde) append("℞")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = act.body.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BodyGraphCanvas(
    geometry: ParsedBodyGraphGeometry,
    chart: CalculatedChart,
    selectedInspector: InspectorTarget?,
    onSelectInspector: (InspectorTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val strokeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val undefinedStrokeColor = MaterialTheme.colorScheme.outline
    val undefinedFillColor = MaterialTheme.colorScheme.surfaceVariant
    val inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val activeBadgeFillColor = MaterialTheme.colorScheme.background
    val channelBadgeFillColor = MaterialTheme.colorScheme.surface
    val inactiveBadgeFillColor = MaterialTheme.colorScheme.surfaceVariant
    val activeNumeralColor = MaterialTheme.colorScheme.onSurface
    val inactiveNumeralColor = MaterialTheme.colorScheme.onSurfaceVariant
    val personalityColor = MaterialTheme.colorScheme.onSurface
    val selectedOutlineColor = MaterialTheme.colorScheme.primary
    val gateMap = remember(chart) { chart.gateMap }
    val definedCenterSet = remember(chart) { chart.definedCenters.toSet() }
    val definedChannelSet = remember(chart) { chart.definedChannels }
    val activeBadgeKeys = remember(chart) { chart.allActivatedGateNumbers }
    val activeChannelGates = remember(chart) {
        chart.definedChannels.flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
    }

    val aspect = geometry.viewBoxWidth / geometry.viewBoxHeight

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .pointerInput(chart, geometry) {
                detectTapGestures { offset ->
                    val scaleX = size.width / geometry.viewBoxWidth
                    val scaleY = size.height / geometry.viewBoxHeight
                    val scale = minOf(scaleX, scaleY)
                    val dx = (size.width - geometry.viewBoxWidth * scale) / 2f
                    val dy = (size.height - geometry.viewBoxHeight * scale) / 2f
                    val vx = (offset.x - dx) / scale
                    val vy = (offset.y - dy) / scale

                    // 1) Check nearest activated or any gate badge within generous tap radius
                    val nearestBadge = geometry.gateBadges.entries
                        .minByOrNull { (_, pos) -> hypot(vx - pos.x, vy - pos.y) }
                    if (nearestBadge != null && hypot(vx - nearestBadge.value.x, vy - nearestBadge.value.y) <= 28f) {
                        val summary = gateMap[nearestBadge.key]
                        if (summary != null) {
                            onSelectInspector(InspectorTarget.Gate(summary))
                            return@detectTapGestures
                        }
                    }

                    // 2) Check Center bounds
                    val tappedCenter = geometry.centerBounds.entries
                        .firstOrNull { (_, rect) -> rect.contains(vx, vy) }
                        ?.key
                    if (tappedCenter != null) {
                        onSelectInspector(InspectorTarget.Center(tappedCenter))
                        return@detectTapGestures
                    }

                    // 3) Fallback: nearest defined channel midpoint
                    val nearestChannel = definedChannelSet.minByOrNull { ch ->
                        val p1 = geometry.gateBadges[ch.gates.first]
                        val p2 = geometry.gateBadges[ch.gates.second]
                        if (p1 == null || p2 == null) Float.MAX_VALUE
                        else hypot(vx - (p1.x + p2.x) / 2f, vy - (p1.y + p2.y) / 2f)
                    }
                    if (nearestChannel != null) {
                        val p1 = geometry.gateBadges[nearestChannel.gates.first]
                        val p2 = geometry.gateBadges[nearestChannel.gates.second]
                        if (p1 != null && p2 != null && hypot(vx - (p1.x + p2.x) / 2f, vy - (p1.y + p2.y) / 2f) <= 75f) {
                            onSelectInspector(InspectorTarget.Channel(nearestChannel))
                        }
                    }
                }
            }
            .testTag("bodygraph_canvas"),
    ) {
        val scaleX = size.width / geometry.viewBoxWidth
        val scaleY = size.height / geometry.viewBoxHeight
        val scale = minOf(scaleX, scaleY)
        val dx = (size.width - geometry.viewBoxWidth * scale) / 2f
        val dy = (size.height - geometry.viewBoxHeight * scale) / 2f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // Layer 1: All inactive gate tracks
            drawPath(path = geometry.gateSpanPath, color = inactiveTrackColor)
            geometry.gatePaths.values.forEach { path ->
                drawPath(path = path, color = inactiveTrackColor)
            }

            // Layer 2: Special 10-20-34-57 Integration bridge connectors
            drawIntegrationConnectors(geometry, gateMap, personalityColor)

            // Layer 3: Activated gate tracks (Design Coral-Red, Personality Ink, Both Diagonal Stripes)
            gateMap.forEach { (gateNum, summary) ->
                val path = geometry.gatePaths["Gate$gateNum"] ?: return@forEach
                drawActivatedGatePath(path = path, owner = summary.owner, personalityColor = personalityColor)
            }

            // Highlight selected channel gates
            if (selectedInspector is InspectorTarget.Channel) {
                listOf(selectedInspector.channel.gates.first, selectedInspector.channel.gates.second).forEach { g ->
                    geometry.gatePaths["Gate$g"]?.let { path ->
                        drawPath(path = path, color = selectedOutlineColor, style = Stroke(width = 6f))
                    }
                }
            }

            // Layer 4: 9 Centers
            CenterId.entries.forEach { centerId ->
                val path = geometry.centerPaths[centerId] ?: return@forEach
                val isDefined = definedCenterSet.contains(centerId)
                val fill = if (isDefined) definedCenterColor(centerId) else undefinedFillColor
                drawPath(path = path, color = fill)
                val isSelected = selectedInspector is InspectorTarget.Center && selectedInspector.centerId == centerId
                drawPath(
                    path = path,
                    color = when {
                        isSelected -> selectedOutlineColor
                        isDefined -> strokeColor
                        else -> undefinedStrokeColor
                    },
                    style = Stroke(width = if (isSelected) 7f else if (isDefined) 3.2f else 2.2f),
                )
            }

            // Layer 5: 64 Gate Badges & Crisp Numerals
            drawGateBadges(
                geometry = geometry,
                gateMap = gateMap,
                activeBadgeKeys = activeBadgeKeys,
                activeChannelGates = activeChannelGates,
                selectedInspector = selectedInspector,
                textMeasurer = textMeasurer,
                highlightColor = selectedOutlineColor,
                personalityColor = personalityColor,
                activeBadgeFillColor = activeBadgeFillColor,
                channelBadgeFillColor = channelBadgeFillColor,
                inactiveBadgeFillColor = inactiveBadgeFillColor,
                activeNumeralColor = activeNumeralColor,
                inactiveNumeralColor = inactiveNumeralColor,
            )
        }
    }
}

private fun DrawScope.drawIntegrationConnectors(
    geometry: ParsedBodyGraphGeometry,
    gateMap: Map<Int, ActivatedGateSummary>,
    personalityColor: Color,
) {
    // GateSpan joins 10/20/34/57 fork
    val spanOwners = listOfNotNull(gateMap[20]?.owner, gateMap[57]?.owner, gateMap[34]?.owner, gateMap[10]?.owner)
    if (gateMap.containsKey(20) && gateMap.containsKey(57)) {
        val owner = combineOwners(gateMap.getValue(20).owner, gateMap.getValue(57).owner)
        drawActivatedGatePath(geometry.gateSpanPath, owner, personalityColor)
    }
    if (gateMap.containsKey(10)) {
        geometry.gatePaths["GateConnect10"]?.let { p ->
            drawActivatedGatePath(p, gateMap.getValue(10).owner, personalityColor)
        }
    }
    if (gateMap.containsKey(34) && (gateMap.containsKey(57) || gateMap.containsKey(20) || gateMap.containsKey(10))) {
        geometry.gatePaths["GateConnect34"]?.let { p ->
            drawActivatedGatePath(p, gateMap.getValue(34).owner, personalityColor)
        }
    }
    if (spanOwners.size >= 2 && (gateMap.containsKey(10) || gateMap.containsKey(34)) && gateMap.containsKey(57)) {
        val lead = gateMap[10]?.owner ?: gateMap[34]?.owner ?: spanOwners.first()
        drawActivatedGatePath(geometry.gateSpanPath, lead, personalityColor)
    }
}

private fun combineOwners(a: ActivationOwner, b: ActivationOwner): ActivationOwner =
    if (a == b) a else ActivationOwner.BOTH

private fun DrawScope.drawActivatedGatePath(path: Path, owner: ActivationOwner, personalityColor: Color) {
    when (owner) {
        ActivationOwner.PERSONALITY -> drawPath(path = path, color = personalityColor)
        ActivationOwner.DESIGN -> drawPath(path = path, color = TerracottaDesign)
        ActivationOwner.BOTH -> {
            clipPath(path) {
                drawRect(color = TerracottaDesign)
                val bounds = RectF()
                @Suppress("DEPRECATION")
                path.asAndroidPath().computeBounds(bounds, true)
                val step = 18f
                val span = bounds.height() + bounds.width() + 80f
                var offset = -span
                while (offset < span) {
                    drawLine(
                        color = personalityColor,
                        start = Offset(bounds.left + offset, bounds.top - 20f),
                        end = Offset(bounds.left + offset - bounds.height() - 40f, bounds.bottom + 20f),
                        strokeWidth = 9f,
                    )
                    offset += step
                }
            }
        }
    }
}

private fun DrawScope.drawGateBadges(
    geometry: ParsedBodyGraphGeometry,
    gateMap: Map<Int, ActivatedGateSummary>,
    activeBadgeKeys: Set<Int>,
    activeChannelGates: Set<Int>,
    selectedInspector: InspectorTarget?,
    textMeasurer: TextMeasurer,
    highlightColor: Color,
    personalityColor: Color,
    activeBadgeFillColor: Color,
    channelBadgeFillColor: Color,
    inactiveBadgeFillColor: Color,
    activeNumeralColor: Color,
    inactiveNumeralColor: Color,
) {
    val activeStyle = TextStyle(
        color = activeNumeralColor,
        fontSize = 17.5.sp,
        fontWeight = FontWeight.Bold,
    )
    val inactiveStyle = TextStyle(
        color = inactiveNumeralColor,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Medium,
    )

    geometry.gateBadges.forEach { (gateNum, pos) ->
        val summary = gateMap[gateNum]
        val isActivated = activeBadgeKeys.contains(gateNum)
        val isInChannel = activeChannelGates.contains(gateNum)
        val isSelected = selectedInspector is InspectorTarget.Gate && selectedInspector.gate.gate == gateNum

        if (isActivated) {
            drawCircle(
                color = if (isInChannel) channelBadgeFillColor else activeBadgeFillColor,
                radius = 16.5f,
                center = pos,
            )
            val ringColor = when {
                isSelected -> highlightColor
                summary?.owner == ActivationOwner.DESIGN -> TerracottaDesign
                summary?.owner == ActivationOwner.PERSONALITY -> personalityColor
                else -> TerracottaDesign
            }
            drawCircle(
                color = ringColor,
                radius = 16.5f,
                center = pos,
                style = Stroke(width = if (isSelected) 4.5f else 2.8f),
            )
            if (summary?.owner == ActivationOwner.BOTH && !isSelected) {
                drawArc(
                    color = personalityColor,
                    startAngle = -45f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(pos.x - 16.5f, pos.y - 16.5f),
                    size = androidx.compose.ui.geometry.Size(33f, 33f),
                    style = Stroke(width = 2.8f),
                )
            }
        } else {
            drawCircle(
                color = inactiveBadgeFillColor.copy(alpha = 0.9f),
                radius = 13.5f,
                center = pos,
            )
        }

        val layout = textMeasurer.measure(
            text = gateNum.toString(),
            style = if (isActivated) activeStyle else inactiveStyle,
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(
                pos.x - layout.size.width / 2f,
                pos.y - layout.size.height / 2f,
            ),
        )
    }
}

fun definedCenterColor(centerId: CenterId): Color = when (centerId) {
    CenterId.HEAD -> CenterHeadFill
    CenterId.AJNA -> CenterAjnaFill
    CenterId.THROAT -> CenterThroatFill
    CenterId.G -> CenterGFill
    CenterId.HEART -> CenterEgoFill
    CenterId.SPLEEN -> CenterSpleenFill
    CenterId.SOLAR_PLEXUS -> CenterSolarPlexusFill
    CenterId.SACRAL -> CenterSacralFill
    CenterId.ROOT -> CenterRootFill
}
