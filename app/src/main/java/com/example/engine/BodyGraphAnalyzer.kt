package com.example.engine

import android.content.Context
import com.example.firebase.NodeCalculationMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sign

data class GateSubstructure(
    val gate: Int,
    val line: Int,
    val color: Int,
    val tone: Int,
    val base: Int,
)

object BodyGraphAnalyzer {
    private const val MANDALA_OFFSET_DEG = 302.0
    private const val BASE_UNITS_PER_DEG = 192L // 64 gates * 6 lines * 6 colors * 6 tones * 5 bases / 360 = 192
    private const val BASES_PER_TONE = 5L
    private const val BASES_PER_COLOR = 6L * BASES_PER_TONE // 30
    private const val BASES_PER_LINE = 6L * BASES_PER_COLOR // 180
    private const val BASES_PER_GATE = 6L * BASES_PER_LINE  // 1080
    private const val TOTAL_BASE_UNITS = 64L * BASES_PER_GATE // 69120 = 360 * 192

    private val MOTOR_CENTERS = setOf(
        CenterId.SACRAL, CenterId.HEART, CenterId.SOLAR_PLEXUS, CenterId.ROOT
    )

    private val activationCache = ConcurrentHashMap<String, List<PlanetaryActivation>>()

    fun longitudeToGateSubstructure(lonDeg: Double, context: Context? = null): GateSubstructure {
        val constants = HdAssetLoader.constants(context)
        val norm = EphemerisEngine.mod360(lonDeg)
        val rawUnits = floor(norm * BASE_UNITS_PER_DEG).toLong()
        val shifted = ((rawUnits - (MANDALA_OFFSET_DEG.toLong() * BASE_UNITS_PER_DEG)) % TOTAL_BASE_UNITS + TOTAL_BASE_UNITS) % TOTAL_BASE_UNITS
        val gateIdx = (shifted / BASES_PER_GATE).toInt().coerceIn(0, 63)
        val remGate = shifted % BASES_PER_GATE
        val line = (remGate / BASES_PER_LINE).toInt() + 1
        val remLine = remGate % BASES_PER_LINE
        val color = (remLine / BASES_PER_COLOR).toInt() + 1
        val remColor = remLine % BASES_PER_COLOR
        val tone = (remColor / BASES_PER_TONE).toInt() + 1
        val base = (remColor % BASES_PER_TONE).toInt() + 1
        return GateSubstructure(
            gate = constants.raveMandalaOrder[gateIdx],
            line = line,
            color = color,
            tone = tone,
            base = base,
        )
    }

    fun resolveBirthInstant(input: BirthInput): Pair<Instant, Double> {
        val date = LocalDate.parse(input.birthDate)
        val time = LocalTime.parse(input.birthTime)
        val ldt = LocalDateTime.of(date, time)
        return try {
            val zone = ZoneId.of(input.timezoneId)
            val zdt = ZonedDateTime.of(ldt, zone)
            val offsetSec = zdt.offset.totalSeconds
            zdt.toInstant() to (offsetSec / 3600.0)
        } catch (_: Exception) {
            val offset = ZoneOffset.ofTotalSeconds(input.utcOffsetMinutes * 60)
            ldt.toInstant(offset) to (input.utcOffsetMinutes / 60.0)
        }
    }

    fun isChinaDstRisk(input: BirthInput): Boolean {
        val year = input.birthDate.take(4).toIntOrNull() ?: return false
        if (year !in 1986..1991) return false
        val month = input.birthDate.substring(5, 7).toIntOrNull() ?: return false
        if (month !in 4..9) return false
        val tzLower = input.timezoneId.lowercase()
        val placeLower = (input.placeLabel ?: "").lowercase()
        return tzLower.contains("shanghai") || tzLower.contains("chongqing") ||
            tzLower.contains("urumqi") || tzLower.contains("harbin") ||
            placeLower.contains("china") || placeLower.contains("beijing") ||
            placeLower.contains("shanghai")
    }

    fun computeThirteenActivations(
        jdUt: Double,
        nodeMode: NodeCalculationMode = NodeCalculationMode.TRUE,
        context: Context? = null,
    ): List<PlanetaryActivation> = computeThirteenActivationsInFrame(
        jdUt = jdUt,
        frame = ZodiacFrame.TROPICAL,
        anchorJdUt = jdUt,
        nodeMode = nodeMode,
        context = context,
    )

    fun computeThirteenActivationsInFrame(
        jdUt: Double,
        frame: ZodiacFrame = ZodiacFrame.TROPICAL,
        anchorJdUt: Double = jdUt,
        nodeMode: NodeCalculationMode = NodeCalculationMode.TRUE,
        context: Context? = null,
    ): List<PlanetaryActivation> {
        val key = "${frame.id}:${nodeMode.wireValue}:${"%.8f".format(anchorJdUt)}:${"%.8f".format(jdUt)}"
        activationCache[key]?.let { return it }
        val constants = HdAssetLoader.constants(context)

        val frameOffset = EphemerisEngine.eclipticOffsetForFrame(frame, anchorJdUt, jdUt, context)
        val sunLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, jdUt, nodeMode, context)
        val sunSpeed = EphemerisEngine.bodySpeedDegPerDay(PlanetBody.SUN, jdUt, nodeMode, context)
        val nodeLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.NORTH_NODE, jdUt, nodeMode, context)
        val nodeSpeed = EphemerisEngine.bodySpeedDegPerDay(PlanetBody.NORTH_NODE, jdUt, nodeMode, context)

        val result = PlanetBody.entries.map { body ->
            val (tropLon, speed) = when (body) {
                PlanetBody.SUN -> sunLon to sunSpeed
                PlanetBody.EARTH -> EphemerisEngine.mod360(sunLon + 180.0) to sunSpeed
                PlanetBody.NORTH_NODE -> nodeLon to nodeSpeed
                PlanetBody.SOUTH_NODE -> EphemerisEngine.mod360(nodeLon + 180.0) to nodeSpeed
                else -> EphemerisEngine.bodyLongitudeDeg(body, jdUt, nodeMode, context) to
                    EphemerisEngine.bodySpeedDegPerDay(body, jdUt, nodeMode, context)
            }
            val shiftedLon = EphemerisEngine.mod360(tropLon - frameOffset)
            val sub = longitudeToGateSubstructure(shiftedLon, context)
            val gateMeta = constants.gatesMeta[sub.gate]
                ?: error("Missing gate metadata for gate ${sub.gate}")
            PlanetaryActivation(
                body = body,
                lonDeg = shiftedLon,
                retrograde = speed < 0.0,
                center = gateMeta.center,
                gate = sub.gate,
                line = sub.line,
                color = sub.color,
                tone = sub.tone,
                base = sub.base,
            )
        }
        if (activationCache.size > 1024) activationCache.clear()
        activationCache[key] = result
        return result
    }

    data class DerivedGraphState(
        val definedCenters: List<CenterId>,
        val undefinedCenters: List<CenterId>,
        val openCenters: List<CenterId>,
        val components: List<List<CenterId>>,
        val typeId: HumanDesignTypeId,
        val authorityId: InnerAuthorityId,
        val definitionId: DefinitionId,
    )

    fun deriveBodyGraphDefinition(
        definedChannels: List<ChannelMetaData>,
        activatedGates: Set<Int> = emptySet(),
        context: Context? = null,
    ): DerivedGraphState {
        val adjacency = CenterId.entries.associateWith { mutableSetOf<CenterId>() }
        val connectedCenters = mutableSetOf<CenterId>()
        for (ch in definedChannels) {
            adjacency.getValue(ch.centerA).add(ch.centerB)
            adjacency.getValue(ch.centerB).add(ch.centerA)
            connectedCenters.add(ch.centerA)
            connectedCenters.add(ch.centerB)
        }

        val definedCenters = CenterId.entries.filter { connectedCenters.contains(it) }
        val undefinedCenters = CenterId.entries.filter { !connectedCenters.contains(it) }

        val constants = HdAssetLoader.constants(context)
        val centersWithGates = activatedGates.mapNotNull { constants.gatesMeta[it]?.center }.toSet()
        val openCenters = undefinedCenters.filter { !centersWithGates.contains(it) }

        val components = mutableListOf<List<CenterId>>()
        val componentIndex = mutableMapOf<CenterId, Int>()
        for (start in definedCenters) {
            if (componentIndex.containsKey(start)) continue
            val comp = mutableListOf<CenterId>()
            val queue = ArrayDeque<CenterId>()
            val compIdx = components.size
            componentIndex[start] = compIdx
            queue.addLast(start)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                comp.add(cur)
                for (nxt in adjacency.getValue(cur)) {
                    if (!componentIndex.containsKey(nxt)) {
                        componentIndex[nxt] = compIdx
                        queue.addLast(nxt)
                    }
                }
            }
            components.add(comp)
        }

        val throatComp = componentIndex[CenterId.THROAT]
        val motorToThroat = throatComp != null && MOTOR_CENTERS.any { componentIndex[it] == throatComp }
        val isDefined: (CenterId) -> Boolean = { connectedCenters.contains(it) }

        val typeId = when {
            components.isEmpty() -> HumanDesignTypeId.REFLECTOR
            isDefined(CenterId.SACRAL) ->
                if (motorToThroat) HumanDesignTypeId.MANIFESTING_GENERATOR else HumanDesignTypeId.GENERATOR
            motorToThroat -> HumanDesignTypeId.MANIFESTOR
            else -> HumanDesignTypeId.PROJECTOR
        }

        val authorityId = when {
            components.isEmpty() -> InnerAuthorityId.LUNAR
            isDefined(CenterId.SOLAR_PLEXUS) -> InnerAuthorityId.EMOTIONAL
            isDefined(CenterId.SACRAL) -> InnerAuthorityId.SACRAL
            isDefined(CenterId.SPLEEN) -> InnerAuthorityId.SPLENIC
            isDefined(CenterId.HEART) -> {
                if (throatComp != null && componentIndex[CenterId.HEART] == throatComp) {
                    InnerAuthorityId.EGO_MANIFESTED
                } else {
                    InnerAuthorityId.EGO_PROJECTED
                }
            }
            isDefined(CenterId.G) -> InnerAuthorityId.SELF_PROJECTED
            else -> InnerAuthorityId.MENTAL
        }

        val definitionId = when (min(4, components.size)) {
            0 -> DefinitionId.NONE
            1 -> DefinitionId.SINGLE
            2 -> DefinitionId.SPLIT
            3 -> DefinitionId.TRIPLE_SPLIT
            else -> DefinitionId.QUADRUPLE_SPLIT
        }

        return DerivedGraphState(
            definedCenters = definedCenters,
            undefinedCenters = undefinedCenters,
            openCenters = openCenters,
            components = components,
            typeId = typeId,
            authorityId = authorityId,
            definitionId = definitionId,
        )
    }

    fun calculateChart(input: BirthInput, context: Context? = null): CalculatedChart =
        calculateChartInFrame(input, ZodiacFrame.TROPICAL, context)

    fun calculateChartInFrame(
        input: BirthInput,
        frame: ZodiacFrame = ZodiacFrame.TROPICAL,
        context: Context? = null,
    ): CalculatedChart {
        val (instant, offsetHours) = resolveBirthInstant(input)
        val birthJdUt = EphemerisEngine.unixMsToJulianDay(instant.toEpochMilli())
        val natalSunLon = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, birthJdUt, input.nodeMode, context)
        val designSolve = EphemerisEngine.solveDesignJulianDay(birthJdUt, natalSunLon, context)
        val designMs = EphemerisEngine.julianDayToUnixMs(designSolve.designJdUt)

        val pActs = computeThirteenActivationsInFrame(birthJdUt, frame, birthJdUt, input.nodeMode, context)
        val dActs = computeThirteenActivationsInFrame(designSolve.designJdUt, frame, birthJdUt, input.nodeMode, context)

        val offsetDeg = EphemerisEngine.eclipticOffsetForFrame(frame, birthJdUt, birthJdUt, context)
        val anchorNote = when (frame) {
            ZodiacFrame.TROPICAL -> "Tropical 0° Aries baseline (-88° Design Sun arc)"
            ZodiacFrame.DRACONIC_MEAN -> "0° Aries anchored to Personality Mean North Node (${EphemerisEngine.formatZodiacCompact(offsetDeg)}) · Individuality/Information"
            ZodiacFrame.DRACONIC_TRUE -> "0° Aries anchored to Personality True North Node (${EphemerisEngine.formatZodiacCompact(offsetDeg)}) · Ego layer"
            ZodiacFrame.SIDEREAL_FAGAN -> "Fagan-Bradley SVP ayanamsa (-${"%.4f".format(offsetDeg)}°) · Mind / Transgenerational Consciousness"
        }

        return analyzeFromActivations(
            input = input,
            birthUtcIso = instant.toString(),
            designUtcIso = Instant.ofEpochMilli(designMs).toString(),
            birthJdUt = birthJdUt,
            designJdUt = designSolve.designJdUt,
            solarArcErrorDeg = designSolve.errorDeg,
            resolvedUtcOffsetHours = offsetHours,
            personalityActivations = pActs,
            designActivations = dActs,
            context = context,
            zodiacFrame = frame,
            frameAnchorNote = anchorNote,
        )
    }

    fun analyzeFromActivations(
        input: BirthInput,
        birthUtcIso: String,
        designUtcIso: String,
        birthJdUt: Double,
        designJdUt: Double,
        solarArcErrorDeg: Double,
        resolvedUtcOffsetHours: Double,
        personalityActivations: List<PlanetaryActivation>,
        designActivations: List<PlanetaryActivation>,
        context: Context? = null,
        zodiacFrame: ZodiacFrame = ZodiacFrame.TROPICAL,
        frameAnchorNote: String = "",
    ): CalculatedChart {
        val constants = HdAssetLoader.constants(context)

        val pByGate = mutableMapOf<Int, MutableList<PlanetBody>>()
        val dByGate = mutableMapOf<Int, MutableList<PlanetBody>>()
        val pByBody = personalityActivations.associateBy { it.body }
        val dByBody = designActivations.associateBy { it.body }

        for (act in personalityActivations) {
            pByGate.getOrPut(act.gate) { mutableListOf() }.add(act.body)
        }
        for (act in designActivations) {
            dByGate.getOrPut(act.gate) { mutableListOf() }.add(act.body)
        }

        val allGateNumbers = (pByGate.keys + dByGate.keys).toSortedSet()
        val rawDefinedChannels = constants.channels.filter {
            allGateNumbers.contains(it.gateA) && allGateNumbers.contains(it.gateB)
        }

        val definedChannels = rawDefinedChannels.map { meta ->
            val pGates = listOf(meta.gateA, meta.gateB).filter { pByGate.containsKey(it) }
            val dGates = listOf(meta.gateA, meta.gateB).filter { dByGate.containsKey(it) }
            DefinedChannel(
                id = meta.id,
                paddedId = meta.paddedId,
                gates = meta.gateA to meta.gateB,
                centers = meta.centerA to meta.centerB,
                name = meta.name,
                circuitGroup = meta.circuitGroup,
                subCircuit = meta.subCircuit,
                userLine = meta.userLine,
                personalityGates = pGates,
                designGates = dGates,
            )
        }

        val channelGateSet = definedChannels.flatMap { listOf(it.gates.first, it.gates.second) }.toSet()
        val derived = deriveBodyGraphDefinition(rawDefinedChannels, allGateNumbers, context)

        val activatedGates = allGateNumbers.map { g ->
            val meta = constants.gatesMeta.getValue(g)
            val pBodies = pByGate[g].orEmpty()
            val dBodies = dByGate[g].orEmpty()
            val owner = when {
                pBodies.isNotEmpty() && dBodies.isNotEmpty() -> ActivationOwner.BOTH
                pBodies.isNotEmpty() -> ActivationOwner.PERSONALITY
                else -> ActivationOwner.DESIGN
            }
            ActivatedGateSummary(
                gate = g,
                center = meta.center,
                name = meta.name,
                hexagram = meta.hexagram,
                keyword = meta.keyword,
                personalityBodies = pBodies,
                designBodies = dBodies,
                owner = owner,
                isHanging = !channelGateSet.contains(g),
            )
        }
        val hangingGates = activatedGates.filter { it.isHanging }

        val pSun = pByBody.getValue(PlanetBody.SUN)
        val pEarth = pByBody.getValue(PlanetBody.EARTH)
        val pNode = pByBody.getValue(PlanetBody.NORTH_NODE)
        val dSun = dByBody.getValue(PlanetBody.SUN)
        val dEarth = dByBody.getValue(PlanetBody.EARTH)
        val dNode = dByBody.getValue(PlanetBody.NORTH_NODE)

        val profileCode = "${pSun.line}/${dSun.line}"
        val profileMeta = constants.profilesMeta[profileCode]
            ?: error("Invalid profile code: $profileCode")
        val angle = profileMeta.angle
        val crossMeta = constants.crossesBySunGate.getValue(pSun.gate)
        val crossName = when (angle) {
            CrossAngleId.RIGHT_ANGLE -> crossMeta.rightAngle
            CrossAngleId.JUXTAPOSITION -> crossMeta.juxtaposition
            CrossAngleId.LEFT_ANGLE -> crossMeta.leftAngle
        }
        val sunGateMeta = constants.gatesMeta.getValue(pSun.gate)
        val qMeta = constants.quarterMeta.getValue(sunGateMeta.quarter)

        fun buildArrow(kind: String, act: PlanetaryActivation): VariableArrow {
            val labels = constants.phsColors.getValue(kind)
            val dir = if (act.tone <= 3) ArrowDirection.L else ArrowDirection.R
            val cName = labels.getOrElse(act.color) { "Color ${act.color}" }
            return VariableArrow(kind, dir, act.color, cName, act.tone, act.base)
        }

        val det = buildArrow("determination", dSun)
        val env = buildArrow("environment", dNode)
        val mot = buildArrow("motivation", pSun)
        val per = buildArrow("perspective", pNode)
        val varCode = "P${mot.direction.name}${per.direction.name} D${det.direction.name}${env.direction.name}"

        val circBalance = calculateCircuitryBalance(definedChannels)
        val tMeta = constants.typeMeta.getValue(derived.typeId)
        val aMeta = constants.authorityMeta.getValue(derived.authorityId)
        val dMeta = constants.definitionMeta.getValue(derived.definitionId)

        return CalculatedChart(
            input = input,
            birthUtcIso = birthUtcIso,
            designUtcIso = designUtcIso,
            birthJdUt = birthJdUt,
            designJdUt = designJdUt,
            solarArcErrorDeg = solarArcErrorDeg,
            resolvedUtcOffsetHours = resolvedUtcOffsetHours,
            chinaDstAdvisory = isChinaDstRisk(input),
            type = TypeSummary(
                id = derived.typeId,
                name = tMeta.name,
                strategy = tMeta.strategy,
                strategyShort = tMeta.strategyShort,
                signature = tMeta.signature,
                notSelf = tMeta.notSelf,
                aura = tMeta.aura,
            ),
            authority = AuthoritySummary(
                id = derived.authorityId,
                name = aMeta.name,
                guidance = aMeta.guidance,
            ),
            definition = DefinitionSummary(
                id = derived.definitionId,
                name = dMeta.name,
                note = dMeta.note,
                componentCount = derived.components.size,
                components = derived.components,
            ),
            profile = ProfileSummary(
                code = profileMeta.code,
                name = profileMeta.name,
                angle = profileMeta.angle,
                personalityLineTheme = profileMeta.line1Theme,
                designLineTheme = profileMeta.line2Theme,
                personalitySunLine = pSun.line,
                designSunLine = dSun.line,
            ),
            incarnationCross = IncarnationCross(
                angle = angle,
                name = crossName,
                quarter = qMeta.id,
                quarterName = qMeta.name,
                quarterTheme = qMeta.theme,
                personalitySunGate = pSun.gate,
                personalityEarthGate = pEarth.gate,
                designSunGate = dSun.gate,
                designEarthGate = dEarth.gate,
            ),
            variables = HumanDesignVariables(varCode, det, env, mot, per),
            circuitryBalance = circBalance,
            definedCenters = derived.definedCenters,
            undefinedCenters = derived.undefinedCenters,
            openCenters = derived.openCenters,
            definedChannels = definedChannels,
            activatedGates = activatedGates,
            hangingGates = hangingGates,
            personalityActivations = personalityActivations,
            designActivations = designActivations,
            zodiacFrame = zodiacFrame,
            frameAnchorNote = frameAnchorNote,
        )
    }

    fun calculateCircuitryBalance(definedChannels: List<DefinedChannel>): CircuitryBalance {
        val groupCounts = mutableMapOf("individual" to 0, "tribal" to 0, "collective" to 0)
        val subCounts = mutableMapOf(
            "integration" to 0,
            "knowing" to 0,
            "centering" to 0,
            "ego" to 0,
            "defense" to 0,
            "understanding" to 0,
            "sensing" to 0,
        )
        for (ch in definedChannels) {
            val grp = if (ch.circuitGroup == "integration") "individual" else ch.circuitGroup
            groupCounts[grp] = (groupCounts[grp] ?: 0) + 1
            subCounts[ch.subCircuit] = (subCounts[ch.subCircuit] ?: 0) + 1
        }
        val total = definedChannels.size.toDouble().coerceAtLeast(1.0)
        val totalRaw = definedChannels.size
        return CircuitryBalance(
            totalDefinedChannels = totalRaw,
            groups = groupCounts.mapValues { (_, c) -> CircuitryShare(c, if (totalRaw == 0) 0.0 else c / total) },
            subcircuits = subCounts.mapValues { (_, c) -> CircuitryShare(c, if (totalRaw == 0) 0.0 else c / total) },
        )
    }
}

object SensitivityAnalyzer {
    private val DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    fun shiftInput(input: BirthInput, deltaMinutes: Int): BirthInput {
        val ldt = LocalDateTime.of(LocalDate.parse(input.birthDate), LocalTime.parse(input.birthTime))
        val shifted = ldt.plusMinutes(deltaMinutes.toLong())
        return input.copy(
            birthDate = shifted.toLocalDate().format(DATE_FMT),
            birthTime = shifted.toLocalTime().format(TIME_FMT),
        )
    }

    fun analyzeSensitivity(baseChart: CalculatedChart, context: Context? = null): SensitivityReport {
        val alerts = mutableListOf<BoundaryRiskAlert>()
        // Always audit sub-minute Variable/Tone cusp proximity (~10 minutes of Solar/Nodal time ~0.007° or Tone flip)
        val pActs = baseChart.personalityActivations.associateBy { it.body }
        val dActs = baseChart.designActivations.associateBy { it.body }
        val auditPoints = listOf(
            Triple("Sun (Motivation)", "Personality", pActs.getValue(PlanetBody.SUN)),
            Triple("Sun (Determination)", "Design", dActs.getValue(PlanetBody.SUN)),
            Triple("North Node (Perspective)", "Personality", pActs.getValue(PlanetBody.NORTH_NODE)),
            Triple("North Node (Environment)", "Design", dActs.getValue(PlanetBody.NORTH_NODE)),
            Triple("Moon (Emotions/Filter)", "Personality", pActs.getValue(PlanetBody.MOON)),
        )
        for ((label, side, act) in auditPoints) {
            val units = floor(EphemerisEngine.mod360(act.lonDeg) * 192.0)
            val fracInTone = (units % 5.0).toInt()
            if (act.tone in listOf(3, 4) && (fracInTone == 0 || fracInTone == 4)) {
                alerts += BoundaryRiskAlert(
                    pointLabel = label,
                    side = side,
                    currentGateLine = act.gateLine,
                    tone = act.tone,
                    message = "$side $label sits right on the Tone 3/4 L-R Variable threshold (Base ${act.base}/5); even a 1–3 minute shift can flip Left/Right Variable arrow orientation.",
                )
            }
            // Check Line cusp (<0.05 deg from 0.9375° line width)
            val offsetInGate = ((units - (units / 1080L) * 1080L) % 180L).toInt()
            if (offsetInGate <= 8 || offsetInGate >= 172) {
                alerts += BoundaryRiskAlert(
                    pointLabel = label,
                    side = side,
                    currentGateLine = act.gateLine,
                    tone = act.tone,
                    message = "$side $label is near a Line cusp (${act.gateLine}); verify recorded birth minutes before locking Profile or Cross conclusions.",
                )
            }
        }

        val win = baseChart.input.uncertaintyMinutes
        if (win <= 0) {
            return SensitivityReport(
                checked = false,
                windowMinutes = 0,
                earlierTimeLabel = baseChart.input.birthTime,
                laterTimeLabel = baseChart.input.birthTime,
                stable = alerts.isEmpty(),
                changedFields = emptyList(),
                alerts = alerts,
                earlierSummary = "",
                laterSummary = "",
            )
        }

        val earlierInput = shiftInput(baseChart.input, -win)
        val laterInput = shiftInput(baseChart.input, win)
        val earlierChart = BodyGraphAnalyzer.calculateChart(earlierInput, context)
        val laterChart = BodyGraphAnalyzer.calculateChart(laterInput, context)

        val changed = mutableListOf<String>()
        if (earlierChart.type.id != baseChart.type.id || laterChart.type.id != baseChart.type.id) {
            changed += "Type (${earlierChart.type.name} -> ${baseChart.type.name} -> ${laterChart.type.name})"
        }
        if (earlierChart.authority.id != baseChart.authority.id || laterChart.authority.id != baseChart.authority.id) {
            changed += "Inner Authority (${earlierChart.authority.name} -> ${baseChart.authority.name} -> ${laterChart.authority.name})"
        }
        if (earlierChart.profile.code != baseChart.profile.code || laterChart.profile.code != baseChart.profile.code) {
            changed += "Profile (${earlierChart.profile.code} -> ${baseChart.profile.code} -> ${laterChart.profile.code})"
        }
        if (earlierChart.definition.id != baseChart.definition.id || laterChart.definition.id != baseChart.definition.id) {
            changed += "Definition (${earlierChart.definition.name} -> ${baseChart.definition.name} -> ${laterChart.definition.name})"
        }
        val baseCh = baseChart.definedChannels.map { it.id }.toSet()
        if (earlierChart.definedChannels.map { it.id }.toSet() != baseCh ||
            laterChart.definedChannels.map { it.id }.toSet() != baseCh
        ) {
            changed += "Defined Channels"
        }
        if (earlierChart.variables.code != baseChart.variables.code || laterChart.variables.code != baseChart.variables.code) {
            changed += "Variable Arrows (${earlierChart.variables.code} -> ${baseChart.variables.code} -> ${laterChart.variables.code})"
        }

        return SensitivityReport(
            checked = true,
            windowMinutes = win,
            earlierTimeLabel = "${earlierInput.birthDate} ${earlierInput.birthTime}",
            laterTimeLabel = "${laterInput.birthDate} ${laterInput.birthTime}",
            stable = changed.isEmpty(),
            changedFields = changed,
            alerts = alerts,
            earlierSummary = "${earlierChart.type.name} · ${earlierChart.profile.code} · ${earlierChart.variables.code}",
            laterSummary = "${laterChart.type.name} · ${laterChart.profile.code} · ${laterChart.variables.code}",
        )
    }
}

object CyclesCalculator {
    private const val MS_PER_DAY = 86_400_000.0
    private const val TROPICAL_YEAR_DAYS = 365.24217

    private data class Sample(val timeMs: Long, val diffDeg: Double)

    private fun lonAtMs(bodyKey: String, utcMs: Long, context: Context?): Double {
        if (bodyKey == "chiron") {
            return EphemerisEngine.chironLongitudeDeg(utcMs, context) ?: 0.0
        }
        val body = when (bodyKey) {
            "sun" -> PlanetBody.SUN
            "saturn" -> PlanetBody.SATURN
            "uranus" -> PlanetBody.URANUS
            else -> error("Unsupported return body $bodyKey")
        }
        return EphemerisEngine.bodyLongitudeDeg(
            body,
            EphemerisEngine.unixMsToJulianDay(utcMs),
            NodeCalculationMode.TRUE,
            context,
        )
    }

    private fun refineCrossing(
        first: Sample,
        last: Sample,
        at: (Long) -> Sample,
    ): Sample {
        var left = first
        var right = last
        for (i in 0 until 32) {
            if (right.timeMs - left.timeMs <= 1000L) break
            val denom = right.diffDeg - left.diffDeg
            val estimate = if (abs(denom) > 1e-12 && i % 4 != 3) {
                (left.timeMs - left.diffDeg * (right.timeMs - left.timeMs) / denom).roundToLong()
            } else {
                (left.timeMs + right.timeMs) / 2L
            }
            val next = if (estimate > left.timeMs && estimate < right.timeMs) {
                estimate
            } else {
                (left.timeMs + right.timeMs) / 2L
            }
            val mid = at(next)
            if (abs(mid.diffDeg) < 1e-7) return mid
            if (sign(mid.diffDeg) == sign(left.diffDeg)) left = mid else right = mid
        }
        return if (abs(left.diffDeg) <= abs(right.diffDeg)) left else right
    }

    fun findExactLongitudePasses(
        bodyKey: String,
        title: String,
        targetLonDeg: Double?,
        startMs: Long,
        endMs: Long,
        stepDays: Double = 1.0,
        context: Context? = null,
    ): PlanetaryReturnResult {
        val cStart = startMs.coerceAtLeast(EphemerisEngine.EPHEMERIS_START_MS)
        val cEnd = endMs.coerceAtMost(EphemerisEngine.EPHEMERIS_END_MS)
        if (targetLonDeg == null || cStart >= cEnd) {
            return PlanetaryReturnResult(
                bodyName = bodyKey.replaceFirstChar { it.uppercase() },
                title = title,
                status = "out_of_range",
                targetLongitudeDeg = targetLonDeg,
                windowStartUtc = Instant.ofEpochMilli(startMs).toString(),
                windowEndUtc = Instant.ofEpochMilli(endMs).toString(),
                passes = emptyList(),
                primaryPass = null,
                annualGatesTheme = null,
                bridgedChannels = emptyList(),
            )
        }

        val stepMs = (stepDays * MS_PER_DAY).roundToLong().coerceAtLeast(3_600_000L)
        val sampleAt: (Long) -> Sample = { t ->
            Sample(t, EphemerisEngine.signedAngleDiff(lonAtMs(bodyKey, t, context), targetLonDeg))
        }

        val passes = mutableListOf<ReturnPass>()
        var prev = sampleAt(cStart)
        var t = cStart + stepMs
        while (t <= cEnd + stepMs) {
            val clampedT = min(t, cEnd)
            val cur = sampleAt(clampedT)
            val diffJump = abs(cur.diffDeg - prev.diffDeg)
            if (diffJump < 90.0) {
                val cross = (prev.diffDeg <= 0.0 && cur.diffDeg > 0.0) || (prev.diffDeg >= 0.0 && cur.diffDeg < 0.0)
                if (cross) {
                    val exact = refineCrossing(prev, cur, sampleAt)
                    val lonBefore = lonAtMs(bodyKey, exact.timeMs - 21_600_000L, context)
                    val lonAfter = lonAtMs(bodyKey, exact.timeMs + 21_600_000L, context)
                    val speedPerDay = EphemerisEngine.signedAngleDiff(lonAfter, lonBefore) / 0.5
                    val dir = when {
                        abs(speedPerDay) < 1e-4 -> "stationary"
                        speedPerDay > 0.0 -> "direct"
                        else -> "retrograde"
                    }
                    val actualLon = lonAtMs(bodyKey, exact.timeMs, context)
                    val sunSub = if (bodyKey == "sun") {
                        val s = BodyGraphAnalyzer.longitudeToGateSubstructure(actualLon, context)
                        "${s.gate}.${s.line}"
                    } else null
                    // Avoid duplicate close passes
                    if (passes.none { abs(it.exactTimeMs - exact.timeMs) < 86_400_000L }) {
                        passes += ReturnPass(
                            exactTimeUtc = Instant.ofEpochMilli(exact.timeMs).toString(),
                            exactTimeMs = exact.timeMs,
                            longitudeDeg = actualLon,
                            direction = dir,
                            sunGateLine = sunSub,
                        )
                    }
                }
            }
            prev = cur
            if (clampedT == cEnd) break
            t += stepMs
        }

        return PlanetaryReturnResult(
            bodyName = bodyKey.replaceFirstChar { it.uppercase() },
            title = title,
            status = if (passes.isNotEmpty()) "ok" else "not_found",
            targetLongitudeDeg = targetLonDeg,
            windowStartUtc = Instant.ofEpochMilli(cStart).toString(),
            windowEndUtc = Instant.ofEpochMilli(cEnd).toString(),
            passes = passes,
            primaryPass = passes.firstOrNull(),
            annualGatesTheme = null,
            bridgedChannels = emptyList(),
        )
    }

    fun calculateLifeReturns(
        natalChart: CalculatedChart,
        referenceYear: Int = LocalDate.now().year,
        context: Context? = null,
    ): LifeReturnsResult {
        val natalInstant = Instant.parse(natalChart.birthUtcIso)
        val natalZdt = natalInstant.atZone(ZoneOffset.UTC)
        val natalMs = natalInstant.toEpochMilli()
        val natalYear = natalZdt.year
        val targetYear = referenceYear.coerceAtLeast(natalYear + 1)

        val natalSunLon = natalChart.personalityActivations.first { it.body == PlanetBody.SUN }.lonDeg
        val natalSaturnLon = natalChart.personalityActivations.first { it.body == PlanetBody.SATURN }.lonDeg
        val natalUranusLon = natalChart.personalityActivations.first { it.body == PlanetBody.URANUS }.lonDeg
        val natalChironLon = EphemerisEngine.chironLongitudeDeg(natalMs, context)

        val annivMs = ZonedDateTime.of(targetYear, natalZdt.monthValue, min(natalZdt.dayOfMonth, 28), natalZdt.hour, natalZdt.minute, 0, 0, ZoneOffset.UTC)
            .toInstant().toEpochMilli()
        val srStart = (annivMs - 5L * 86_400_000L).coerceAtLeast(natalMs + 86_400_000L)
        val srEnd = annivMs + 5L * 86_400_000L
        val rawSr = findExactLongitudePasses("sun", "Solar Return ($targetYear)", natalSunLon, srStart, srEnd, 0.5, context)

        var annualTheme: String? = null
        var bridged: List<DefinedChannel> = emptyList()
        var designReturn: PlanetaryReturnResult? = null
        rawSr.primaryPass?.let { srPass ->
            val srJd = EphemerisEngine.unixMsToJulianDay(srPass.exactTimeMs)
            val srPActs = BodyGraphAnalyzer.computeThirteenActivations(srJd, natalChart.input.nodeMode, context)
            val drStart = srPass.exactTimeMs - 95L * 86_400_000L
            val drEnd = srPass.exactTimeMs - 82L * 86_400_000L
            val dr = findExactLongitudePasses(
                "sun",
                "Design Solar Return ($targetYear · -88°)",
                EphemerisEngine.mod360(natalSunLon - 88.0),
                drStart,
                drEnd,
                0.5,
                context,
            )
            designReturn = dr
            val drActs = dr.primaryPass?.let {
                BodyGraphAnalyzer.computeThirteenActivations(
                    EphemerisEngine.unixMsToJulianDay(it.exactTimeMs),
                    natalChart.input.nodeMode,
                    context,
                )
            }.orEmpty()
            val srNn = srPActs.first { it.body == PlanetBody.NORTH_NODE }
            val srSn = srPActs.first { it.body == PlanetBody.SOUTH_NODE }
            val natalS = natalChart.personalityActivations.first { it.body == PlanetBody.SUN }
            val natalE = natalChart.personalityActivations.first { it.body == PlanetBody.EARTH }
            annualTheme = "Sun/Earth ${natalS.gate}.${natalS.line}/${natalE.gate}.${natalE.line} · Nodes S.${srSn.gate}.${srSn.line} -> N.${srNn.gate}.${srNn.line}"

            val natalGates = natalChart.allActivatedGateNumbers
            val movingGates = (srPActs + drActs).map { it.gate }.toSet()
            val constants = HdAssetLoader.constants(context)
            bridged = constants.channels.filter { ch ->
                (natalGates.contains(ch.gateA) || movingGates.contains(ch.gateA)) &&
                    (natalGates.contains(ch.gateB) || movingGates.contains(ch.gateB)) &&
                    !(natalGates.contains(ch.gateA) && natalGates.contains(ch.gateB))
            }.map { meta ->
                DefinedChannel(
                    id = meta.id, paddedId = meta.paddedId, gates = meta.gateA to meta.gateB,
                    centers = meta.centerA to meta.centerB, name = meta.name,
                    circuitGroup = meta.circuitGroup, subCircuit = meta.subCircuit,
                    userLine = meta.userLine, personalityGates = emptyList(), designGates = emptyList(),
                )
            }
        }
        val solarReturn = rawSr.copy(annualGatesTheme = annualTheme, bridgedChannels = bridged)

        fun ageMs(age: Double): Long = natalMs + (age * TROPICAL_YEAR_DAYS * MS_PER_DAY).roundToLong()

        val saturn1 = findExactLongitudePasses(
            "saturn", "1st Saturn Return (Age ~28–31)", natalSaturnLon, ageMs(27.5), ageMs(31.5), 2.0, context
        )
        val saturn2 = findExactLongitudePasses(
            "saturn", "2nd Saturn Return (Age ~57–61)", natalSaturnLon, ageMs(57.0), ageMs(61.0), 2.0, context
        )
        val uranusOpp = findExactLongitudePasses(
            "uranus", "Uranus Opposition (Midlife · Age ~38–44)", EphemerisEngine.mod360(natalUranusLon + 180.0), ageMs(36.0), ageMs(46.0), 3.0, context
        )
        val chiron = findExactLongitudePasses(
            "chiron", "Chiron Return (Age ~49–52)", natalChironLon, ageMs(48.0), ageMs(53.0), 3.0, context
        )

        return LifeReturnsResult(
            natalYear = natalYear,
            referenceYear = targetYear,
            solarReturn = solarReturn,
            designReturn = designReturn,
            saturnReturn1 = saturn1,
            saturnReturn2 = saturn2,
            uranusOpposition = uranusOpp,
            chironReturn = chiron,
        )
    }

    fun calculateTransitOverlay(
        natalChart: CalculatedChart,
        transitInstant: Instant = Instant.now(),
        context: Context? = null,
        frame: ZodiacFrame = ZodiacFrame.TROPICAL,
    ): TransitOverlayResult {
        val constants = HdAssetLoader.constants(context)
        val natalFrameChart = if (natalChart.zodiacFrame == frame) natalChart
        else BodyGraphAnalyzer.calculateChartInFrame(natalChart.input, frame, context)

        val jd = EphemerisEngine.unixMsToJulianDay(transitInstant.toEpochMilli())
        val transitActs = BodyGraphAnalyzer.computeThirteenActivationsInFrame(
            jdUt = jd,
            frame = frame,
            anchorJdUt = natalFrameChart.birthJdUt,
            nodeMode = natalFrameChart.input.nodeMode,
            context = context,
        )

        val natalGates = natalFrameChart.allActivatedGateNumbers
        val transitGates = transitActs.map { it.gate }.toSortedSet()
        val mergedGates = natalGates + transitGates
        val mergedChannelsMeta = constants.channels.filter { mergedGates.contains(it.gateA) && mergedGates.contains(it.gateB) }
        val mergedDerived = BodyGraphAnalyzer.deriveBodyGraphDefinition(mergedChannelsMeta, mergedGates, context)

        val classified = mergedChannelsMeta.map { meta ->
            val nPresent = listOf(meta.gateA, meta.gateB).filter { natalGates.contains(it) }
            val tPresent = listOf(meta.gateA, meta.gateB).filter { transitGates.contains(it) }
            val fullN = nPresent.size == 2
            val fullT = tPresent.size == 2
            val kind = when {
                fullN && fullT -> TransitChannelKind.COMPANIONSHIP
                fullN && tPresent.size == 1 -> TransitChannelKind.REINFORCEMENT
                fullN -> TransitChannelKind.DOMINANCE
                nPresent.isEmpty() -> TransitChannelKind.PURE_TRANSIT
                nPresent.size == 1 && fullT -> TransitChannelKind.COMPROMISE
                else -> TransitChannelKind.ELECTROMAGNETIC
            }
            TransitChannelInfo(
                channel = DefinedChannel(
                    id = meta.id, paddedId = meta.paddedId, gates = meta.gateA to meta.gateB,
                    centers = meta.centerA to meta.centerB, name = meta.name,
                    circuitGroup = meta.circuitGroup, subCircuit = meta.subCircuit,
                    userLine = meta.userLine, personalityGates = nPresent, designGates = tPresent,
                ),
                kind = kind,
                natalGatesPresent = nPresent,
                transitGatesPresent = tPresent,
            )
        }

        val newlyDefined = mergedDerived.definedCenters.filter { !natalFrameChart.definedCenters.contains(it) }
        return TransitOverlayResult(
            referenceTimeUtc = transitInstant.toString(),
            zodiacFrame = frame,
            transitActivations = transitActs,
            transitGates = transitGates.toList(),
            mergedType = mergedDerived.typeId,
            typeChanged = mergedDerived.typeId != natalFrameChart.type.id,
            mergedAuthority = mergedDerived.authorityId,
            authorityChanged = mergedDerived.authorityId != natalFrameChart.authority.id,
            newlyDefinedCenters = newlyDefined,
            mergedDefinedCenters = mergedDerived.definedCenters,
            channels = classified,
        )
    }

    /**
     * Secondary Progressions (1 ephemeris day after birth = 1 tropical year) anchored on Personality Sun,
     * with full -88° Design calculation before Progressed Personality Sun across any ZodiacFrame.
     */
    fun calculateSecondaryProgression(
        natalChart: CalculatedChart,
        targetInstant: Instant = Instant.now(),
        frame: ZodiacFrame = ZodiacFrame.TROPICAL,
        context: Context? = null,
    ): SecondaryProgressionResult {
        val constants = HdAssetLoader.constants(context)
        val natalFrameChart = if (natalChart.zodiacFrame == frame) natalChart
        else BodyGraphAnalyzer.calculateChartInFrame(natalChart.input, frame, context)

        val natalMs = Instant.parse(natalFrameChart.birthUtcIso).toEpochMilli()
        val yearsElapsed = ((targetInstant.toEpochMilli() - natalMs) / (TROPICAL_YEAR_DAYS * MS_PER_DAY)).coerceAtLeast(0.0)
        val progBirthJd = natalFrameChart.birthJdUt + yearsElapsed
        val progSunLon = EphemerisEngine.bodyLongitudeDeg(
            PlanetBody.SUN,
            progBirthJd,
            natalFrameChart.input.nodeMode,
            context,
        )
        val progDesignSolve = EphemerisEngine.solveDesignJulianDay(progBirthJd, progSunLon, context)
        val progPActs = BodyGraphAnalyzer.computeThirteenActivationsInFrame(
            jdUt = progBirthJd,
            frame = frame,
            anchorJdUt = natalFrameChart.birthJdUt,
            nodeMode = natalFrameChart.input.nodeMode,
            context = context,
        )
        val progDActs = BodyGraphAnalyzer.computeThirteenActivationsInFrame(
            jdUt = progDesignSolve.designJdUt,
            frame = frame,
            anchorJdUt = natalFrameChart.birthJdUt,
            nodeMode = natalFrameChart.input.nodeMode,
            context = context,
        )
        val progBirthMs = EphemerisEngine.julianDayToUnixMs(progBirthJd)
        val progDesignMs = EphemerisEngine.julianDayToUnixMs(progDesignSolve.designJdUt)
        val progressedChart = BodyGraphAnalyzer.analyzeFromActivations(
            input = natalFrameChart.input.copy(name = "${natalFrameChart.input.name} (Progressed +${"%.1f".format(yearsElapsed)}y)"),
            birthUtcIso = Instant.ofEpochMilli(progBirthMs).toString(),
            designUtcIso = Instant.ofEpochMilli(progDesignMs).toString(),
            birthJdUt = progBirthJd,
            designJdUt = progDesignSolve.designJdUt,
            solarArcErrorDeg = progDesignSolve.errorDeg,
            resolvedUtcOffsetHours = natalFrameChart.resolvedUtcOffsetHours,
            personalityActivations = progPActs,
            designActivations = progDActs,
            context = context,
            zodiacFrame = frame,
            frameAnchorNote = "1 Day = 1 Tropical Year (+${"%.2f".format(yearsElapsed)}y) · ${frame.label}",
        )

        val natalGates = natalFrameChart.allActivatedGateNumbers
        val progGates = progressedChart.allActivatedGateNumbers
        val mergedGates = natalGates + progGates
        val mergedChannelsMeta = constants.channels.filter { mergedGates.contains(it.gateA) && mergedGates.contains(it.gateB) }
        val mergedDerived = BodyGraphAnalyzer.deriveBodyGraphDefinition(mergedChannelsMeta, mergedGates, context)

        val bridged = mergedChannelsMeta
            .filter { !(natalGates.contains(it.gateA) && natalGates.contains(it.gateB)) }
            .map { meta ->
                DefinedChannel(
                    id = meta.id, paddedId = meta.paddedId, gates = meta.gateA to meta.gateB,
                    centers = meta.centerA to meta.centerB, name = meta.name,
                    circuitGroup = meta.circuitGroup, subCircuit = meta.subCircuit,
                    userLine = meta.userLine,
                    personalityGates = listOf(meta.gateA, meta.gateB).filter { natalGates.contains(it) },
                    designGates = listOf(meta.gateA, meta.gateB).filter { progGates.contains(it) },
                )
            }

        val newlyDefined = mergedDerived.definedCenters.filter { !natalFrameChart.definedCenters.contains(it) }
        return SecondaryProgressionResult(
            referenceTimeUtc = targetInstant.toString(),
            yearsElapsed = yearsElapsed,
            zodiacFrame = frame,
            natalFrameChart = natalFrameChart,
            progressedChart = progressedChart,
            mergedType = mergedDerived.typeId,
            typeChanged = mergedDerived.typeId != natalFrameChart.type.id,
            mergedAuthority = mergedDerived.authorityId,
            authorityChanged = mergedDerived.authorityId != natalFrameChart.authority.id,
            newlyDefinedCenters = newlyDefined,
            mergedDefinedCenters = mergedDerived.definedCenters,
            bridgedChannels = bridged,
        )
    }
}

object CompositeAnalyzer {
    fun analyzeComposite(
        primary: CalculatedChart,
        secondary: CalculatedChart,
        context: Context? = null,
    ): CompositeChartResult {
        val constants = HdAssetLoader.constants(context)
        val firstGates = primary.allActivatedGateNumbers
        val secondGates = secondary.allActivatedGateNumbers
        val unionGates = firstGates + secondGates

        val combinedChannelMetas = constants.channels.filter { unionGates.contains(it.gateA) && unionGates.contains(it.gateB) }
        val derived = BodyGraphAnalyzer.deriveBodyGraphDefinition(combinedChannelMetas, unionGates, context)

        val classified = combinedChannelMetas.map { meta ->
            val p1 = listOf(meta.gateA, meta.gateB).filter { firstGates.contains(it) }
            val p2 = listOf(meta.gateA, meta.gateB).filter { secondGates.contains(it) }
            val full1 = p1.size == 2
            val full2 = p2.size == 2
            val kind = when {
                full1 && full2 -> CompositeChannelKind.COMPANIONSHIP
                !full1 && !full2 -> CompositeChannelKind.ELECTROMAGNETIC
                p1.isNotEmpty() && p2.isNotEmpty() -> CompositeChannelKind.COMPROMISE
                else -> CompositeChannelKind.DOMINANCE
            }
            val carrier = when {
                full1 && full2 -> "Both independently"
                full1 -> primary.input.name
                full2 -> secondary.input.name
                else -> "${primary.input.name} (${p1.joinToString()}) + ${secondary.input.name} (${p2.joinToString()})"
            }
            CompositeChannelInfo(
                channel = DefinedChannel(
                    id = meta.id, paddedId = meta.paddedId, gates = meta.gateA to meta.gateB,
                    centers = meta.centerA to meta.centerB, name = meta.name,
                    circuitGroup = meta.circuitGroup, subCircuit = meta.subCircuit,
                    userLine = meta.userLine, personalityGates = p1, designGates = p2,
                ),
                kind = kind,
                primaryGatesPresent = p1,
                secondaryGatesPresent = p2,
                carrierLabel = carrier,
            )
        }

        val definedCount = derived.definedCenters.size
        val openCount = derived.undefinedCenters.size
        val ratioLabel = "$definedCount-$openCount"
        val ratioSummary = when (ratioLabel) {
            "9-0" -> "9-0 Nowhere to Go: Complete mutual self-sufficiency; almost all conditioning locks inside the bond — scheduling deliberate solo decompression time prevents suffocation."
            "8-1" -> "8-1 One Window Open: Strong internal chemistry anchored around one shared sensitive center (${derived.undefinedCenters.firstOrNull()?.displayName ?: "Open"}) that keeps both open to external life."
            "7-2" -> "7-2 Balanced Companionship: Two shared open centers leave breathing room and external curiosity while maintaining clear relational glue."
            "6-3", "5-4" -> "$ratioLabel Spacious Flow: Significant open terrain invites external collaborators and flexibility, asking for explicit agreements on shared commitments."
            else -> "$ratioLabel Open Connection: High mutual openness where communication, shared environment, and clear rhythm matter more than fixed structural pressure."
        }
        val newlyDefined = derived.definedCenters.filter {
            !primary.definedCenters.contains(it) && !secondary.definedCenters.contains(it)
        }

        return CompositeChartResult(
            primaryChart = primary,
            secondaryChart = secondary,
            compositeDefinedCenters = derived.definedCenters,
            compositeOpenCenters = derived.undefinedCenters,
            newlyDefinedCenters = newlyDefined,
            centerRatioLabel = ratioLabel,
            centerRatioSummary = ratioSummary,
            compositeType = derived.typeId,
            compositeAuthority = derived.authorityId,
            compositeDefinition = derived.definitionId,
            channels = classified,
            electromagneticCount = classified.count { it.kind == CompositeChannelKind.ELECTROMAGNETIC },
            companionshipCount = classified.count { it.kind == CompositeChannelKind.COMPANIONSHIP },
            dominanceCount = classified.count { it.kind == CompositeChannelKind.DOMINANCE },
            compromiseCount = classified.count { it.kind == CompositeChannelKind.COMPROMISE },
        )
    }
}
