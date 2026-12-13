package com.example.engine

import android.content.Context
import com.example.firebase.ResonanceBeacon
import com.example.firebase.SavedChart
import kotlin.math.abs
import kotlin.math.roundToInt

data class ResonanceMatchResult(
    val candidate: ResonanceBeacon,
    val isLocalCircle: Boolean,
    val totalScore: Int,
    val mechanicsScore: Int,
    val directionCrossScore: Int,
    val goalPotentialScore: Int,
    val locationScore: Int,
    val electromagneticChannels: List<String>,
    val companionshipChannels: List<String>,
    val harmonicGateLineMatches: List<String>,
    val crossAndMultiFrameNote: String,
    val locationMatchNote: String,
    val suggestedExchange: String,
)

object ResonanceEngine {

    private val LINE_THEMES = mapOf(
        1 to "Line 1 Investigator (Needs solid foundational certainty)",
        2 to "Line 2 Hermit (Natural innate gift called out by resonance)",
        3 to "Line 3 Martyr (Experiential trial-and-error innovator)",
        4 to "Line 4 Opportunist (Influences through trusted network bonds)",
        5 to "Line 5 Heretic (Projected practical problem-solver / universalizer)",
        6 to "Line 6 Role Model (Tri-phasic observer & living example)",
    )

    fun lineThemeFor(line: Int): String = LINE_THEMES[line] ?: "Line $line"

    fun beaconFromCharts(
        userId: String,
        displayName: String,
        tropicalChart: CalculatedChart,
        allFrameCharts: Map<ZodiacFrame, CalculatedChart>,
        locationCity: String,
        goalsAndDreams: String,
        energeticOffering: String,
        seekingSupport: String,
        openForExchange: Boolean = true,
    ): ResonanceBeacon {
        val pSun = tropicalChart.personalityActivations.first { it.body == PlanetBody.SUN }
        val pEarth = tropicalChart.personalityActivations.first { it.body == PlanetBody.EARTH }
        val dSun = tropicalChart.designActivations.first { it.body == PlanetBody.SUN }
        val dEarth = tropicalChart.designActivations.first { it.body == PlanetBody.EARTH }

        val dracMeanSun = allFrameCharts[ZodiacFrame.DRACONIC_MEAN]
            ?.personalityActivations?.firstOrNull { it.body == PlanetBody.SUN }?.gate ?: pSun.gate
        val dracTrueSun = allFrameCharts[ZodiacFrame.DRACONIC_TRUE]
            ?.personalityActivations?.firstOrNull { it.body == PlanetBody.SUN }?.gate ?: pSun.gate
        val faganSun = allFrameCharts[ZodiacFrame.SIDEREAL_FAGAN]
            ?.personalityActivations?.firstOrNull { it.body == PlanetBody.SUN }?.gate ?: pSun.gate

        return ResonanceBeacon(
            id = userId,
            userId = userId,
            displayName = displayName.trim().ifEmpty { tropicalChart.input.name }.take(80),
            hdType = tropicalChart.type.name,
            authority = tropicalChart.authority.name,
            profileCode = tropicalChart.profile.code,
            incarnationCross = tropicalChart.incarnationCross.name,
            incarnationQuarter = tropicalChart.incarnationCross.quarterName,
            definedCenters = tropicalChart.definedCenters.map { it.wireId },
            activatedGates = tropicalChart.allActivatedGateNumbers.toList().sorted(),
            sunEarthGateLines = listOf(pSun.gateLine, pEarth.gateLine, dSun.gateLine, dEarth.gateLine),
            draconicMeanSunGate = dracMeanSun,
            draconicTrueSunGate = dracTrueSun,
            faganSunGate = faganSun,
            locationCity = locationCity.trim().take(120),
            timezoneId = tropicalChart.input.timezoneId.take(80),
            utcOffsetMinutes = tropicalChart.input.utcOffsetMinutes,
            goalsAndDreams = goalsAndDreams.trim().take(1200),
            energeticOffering = energeticOffering.trim().take(800),
            seekingSupport = seekingSupport.trim().take(800),
            openForExchange = openForExchange,
        )
    }

    fun savedChartToBeacon(
        saved: SavedChart,
        context: Context,
        customGoals: String = "",
        customOffering: String = "",
        customSeeking: String = "",
        customLocation: String = "",
    ): ResonanceBeacon {
        val input = BirthInput(
            name = saved.name.ifBlank { "Chart" },
            birthDate = saved.birthDate,
            birthTime = saved.birthTime,
            timezoneId = saved.timezoneId,
            utcOffsetMinutes = saved.utcOffsetMinutes.toInt(),
            uncertaintyMinutes = saved.uncertaintyMinutes.toInt(),
            nodeMode = com.example.firebase.NodeCalculationMode.fromWire(saved.nodeMode),
            placeLabel = saved.placeLabel,
        )
        val trop = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.TROPICAL, context)
        val dracMean = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.DRACONIC_MEAN, context)
        val dracTrue = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.DRACONIC_TRUE, context)
        val fagan = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.SIDEREAL_FAGAN, context)
        val frames = mapOf(
            ZodiacFrame.TROPICAL to trop,
            ZodiacFrame.DRACONIC_MEAN to dracMean,
            ZodiacFrame.DRACONIC_TRUE to dracTrue,
            ZodiacFrame.SIDEREAL_FAGAN to fagan,
        )
        val defaultOffering = trop.definedChannels.take(2).joinToString(", ") { "${it.id} ${it.name}" }
            .ifBlank { "${trop.type.name} perspective (${trop.authority.name})" }
        return beaconFromCharts(
            userId = "saved_${saved.id}",
            displayName = saved.name,
            tropicalChart = trop,
            allFrameCharts = frames,
            locationCity = customLocation.ifBlank { saved.placeLabel ?: saved.timezoneId },
            goalsAndDreams = customGoals.ifBlank { "Incarnation Cross: ${trop.incarnationCross.formatted}" },
            energeticOffering = customOffering.ifBlank { defaultOffering },
            seekingSupport = customSeeking.ifBlank {
                "Open centers (${trop.undefinedCenters.take(3).joinToString { it.displayName }})"
            },
            openForExchange = true,
        )
    }

    fun scoreMatch(
        self: ResonanceBeacon,
        candidate: ResonanceBeacon,
        isLocalCircle: Boolean,
        context: Context,
    ): ResonanceMatchResult {
        val constants = HdAssetLoader.constants(context)
        val selfGates = self.activatedGates.toSet()
        val candGates = candidate.activatedGates.toSet()
        val selfCenters = self.definedCenters.toSet()
        val candCenters = candidate.definedCenters.toSet()

        // 1. Electromagnetic & Companionship channels
        val emChannels = mutableListOf<String>()
        val compChannels = mutableListOf<String>()
        val emBridgedCenters = mutableSetOf<String>()

        constants.channels.forEach { ch ->
            val a = ch.gateA
            val b = ch.gateB
            val selfHasA = selfGates.contains(a)
            val selfHasB = selfGates.contains(b)
            val candHasA = candGates.contains(a)
            val candHasB = candGates.contains(b)

            val selfFull = selfHasA && selfHasB
            val candFull = candHasA && candHasB
            when {
                selfFull && candFull -> compChannels += "${ch.id} ${ch.name}"
                !selfFull && !candFull && ((selfHasA && candHasB) || (selfHasB && candHasA)) -> {
                    val selfGate = if (selfHasA) a else b
                    val candGate = if (selfGate == a) b else a
                    emChannels += "${ch.id} ${ch.name} (You: $selfGate • Them: $candGate)"
                    emBridgedCenters += ch.centerA.wireId
                    emBridgedCenters += ch.centerB.wireId
                }
            }
        }

        val unionCenters = (selfCenters + candCenters + emBridgedCenters).size
        val centerFillScore = ((unionCenters / 9.0) * 40.0)
        val emScore = (emChannels.size * 18.0).coerceAtMost(45.0)
        val compScore = (compChannels.size * 8.0).coerceAtMost(15.0)
        val mechanicsScore = (centerFillScore + emScore + compScore).roundToInt().coerceIn(5, 100)

        // 2. Incarnation Cross, Quarter, Profile Harmonics & Multi-Frame (Draconic Mean/True, Fagan)
        val harmonicMatches = mutableListOf<String>()
        val selfLines = self.sunEarthGateLines.mapNotNull { parseGateLine(it) }
        val candLines = candidate.sunEarthGateLines.mapNotNull { parseGateLine(it) }
        selfLines.forEach { (sg, sl) ->
            candLines.forEach { (cg, cl) ->
                when {
                    sg == cg -> harmonicMatches += "Shared Sun/Earth Gate $sg ($sg.$sl <-> $cg.$cl)"
                    abs(sl - cl) == 3 -> harmonicMatches += "Harmonic Line ${sl}-${cl} ($sg.$sl <-> $cg.$cl)"
                }
            }
        }
        val uniqueHarmonics = harmonicMatches.distinct().take(4)

        var dirPoints = 20
        val multiFrameNotes = mutableListOf<String>()
        if (self.incarnationQuarter.isNotBlank() && self.incarnationQuarter == candidate.incarnationQuarter) {
            dirPoints += 22
            multiFrameNotes += "Same Quarter (${self.incarnationQuarter})"
        } else if (self.incarnationQuarter.isNotBlank() && candidate.incarnationQuarter.isNotBlank()) {
            dirPoints += 8
            multiFrameNotes += "Complementary Quarters (${self.incarnationQuarter} × ${candidate.incarnationQuarter})"
        }
        if (self.incarnationCross.isNotBlank() && self.incarnationCross == candidate.incarnationCross) {
            dirPoints += 25
            multiFrameNotes += "Shared Cross (${self.incarnationCross})"
        }
        if (self.draconicMeanSunGate == candidate.draconicMeanSunGate ||
            candGates.contains(self.draconicMeanSunGate) ||
            selfGates.contains(candidate.draconicMeanSunGate)
        ) {
            dirPoints += 14
            multiFrameNotes += "Draconic Mean Individuality link (Gate ${self.draconicMeanSunGate}/${candidate.draconicMeanSunGate})"
        }
        if (self.draconicTrueSunGate == candidate.draconicTrueSunGate ||
            candGates.contains(self.draconicTrueSunGate) ||
            selfGates.contains(candidate.draconicTrueSunGate)
        ) {
            dirPoints += 12
            multiFrameNotes += "Draconic True Ego link (Gate ${self.draconicTrueSunGate}/${candidate.draconicTrueSunGate})"
        }
        if (self.faganSunGate == candidate.faganSunGate ||
            candGates.contains(self.faganSunGate) ||
            selfGates.contains(candidate.faganSunGate)
        ) {
            dirPoints += 12
            multiFrameNotes += "Fagan Sidereal Mind resonance (Gate ${self.faganSunGate}/${candidate.faganSunGate})"
        }
        dirPoints += (uniqueHarmonics.size * 5).coerceAtMost(15)
        val directionCrossScore = dirPoints.coerceIn(10, 100)

        // 3. Goals, Dreams, Potential Offering <-> Seeking Complementarity
        val selfOfferTokens = tokenize("${self.energeticOffering} ${self.goalsAndDreams}")
        val selfSeekTokens = tokenize("${self.seekingSupport} ${self.goalsAndDreams}")
        val candOfferTokens = tokenize("${candidate.energeticOffering} ${candidate.goalsAndDreams}")
        val candSeekTokens = tokenize("${candidate.seekingSupport} ${candidate.goalsAndDreams}")

        val selfHelpsCand = selfOfferTokens.intersect(candSeekTokens)
        val candHelpsSelf = candOfferTokens.intersect(selfSeekTokens)
        val mutualGoalOverlap = tokenize(self.goalsAndDreams).intersect(tokenize(candidate.goalsAndDreams))

        val goalRaw = 22 +
            (selfHelpsCand.size * 14).coerceAtMost(30) +
            (candHelpsSelf.size * 14).coerceAtMost(30) +
            (mutualGoalOverlap.size * 9).coerceAtMost(18)
        val goalPotentialScore = goalRaw.coerceIn(15, 100)

        // 4. Location & Timezone Proximity
        val selfCityNorm = self.locationCity.trim().lowercase()
        val candCityNorm = candidate.locationCity.trim().lowercase()
        val offsetDiffHours = abs(self.utcOffsetMinutes - candidate.utcOffsetMinutes) / 60.0
        val (locationScore, locationNote) = when {
            selfCityNorm.isNotBlank() && candCityNorm.isNotBlank() &&
                (selfCityNorm == candCityNorm || selfCityNorm.split(",").first() == candCityNorm.split(",").first()) ->
                100 to "Local match (${candidate.locationCity}) — ideal for in-person energetic co-working"
            offsetDiffHours <= 1.0 ->
                82 to "Same timezone window (±${offsetDiffHours.roundToInt()}h · ${candidate.locationCity.ifBlank { candidate.timezoneId }})"
            offsetDiffHours <= 3.0 ->
                65 to "Shared live exchange window (±${offsetDiffHours.roundToInt()}h · ${candidate.locationCity.ifBlank { candidate.timezoneId }})"
            else ->
                40 to "Async global exchange (±${offsetDiffHours.roundToInt()}h · ${candidate.locationCity.ifBlank { candidate.timezoneId }})"
        }

        val totalScore = (
            mechanicsScore * 0.36 +
                directionCrossScore * 0.24 +
                goalPotentialScore * 0.26 +
                locationScore * 0.14
            ).roundToInt().coerceIn(1, 99)

        val suggestedExchange = buildSuggestedExchange(
            self = self,
            candidate = candidate,
            emChannels = emChannels,
            selfHelpsCand = selfHelpsCand,
            candHelpsSelf = candHelpsSelf,
            locationNote = locationNote,
        )

        return ResonanceMatchResult(
            candidate = candidate,
            isLocalCircle = isLocalCircle,
            totalScore = totalScore,
            mechanicsScore = mechanicsScore,
            directionCrossScore = directionCrossScore,
            goalPotentialScore = goalPotentialScore,
            locationScore = locationScore,
            electromagneticChannels = emChannels,
            companionshipChannels = compChannels,
            harmonicGateLineMatches = uniqueHarmonics,
            crossAndMultiFrameNote = multiFrameNotes.joinToString(" · ").ifBlank {
                "Distinct directional trajectories (${self.profileCode} × ${candidate.profileCode})"
            },
            locationMatchNote = locationNote,
            suggestedExchange = suggestedExchange,
        )
    }

    private fun buildSuggestedExchange(
        self: ResonanceBeacon,
        candidate: ResonanceBeacon,
        emChannels: List<String>,
        selfHelpsCand: Set<String>,
        candHelpsSelf: Set<String>,
        locationNote: String,
    ): String {
        val bridgeText = emChannels.firstOrNull()
            ?: "${self.profileCode} perspective meets ${candidate.profileCode} trajectory"
        val give = if (selfHelpsCand.isNotEmpty()) {
            "You bring ${selfHelpsCand.take(3).joinToString(", ")} (${self.hdType} potential)"
        } else {
            "You bring ${self.energeticOffering.ifBlank { "${self.hdType} / ${self.authority} clarity" }}"
        }
        val receive = if (candHelpsSelf.isNotEmpty()) {
            "They bring ${candHelpsSelf.take(3).joinToString(", ")} (${candidate.hdType} potential)"
        } else {
            "They bring ${candidate.energeticOffering.ifBlank { "${candidate.hdType} / ${candidate.authority} clarity" }}"
        }
        val cadence = when {
            self.authority.contains("Emotional", true) || candidate.authority.contains("Emotional", true) ->
                "Wait through 1 full emotional wave before locking joint commitments."
            self.hdType.contains("Projector", true) || candidate.hdType.contains("Projector", true) ->
                "Use an explicit invitation + 45-min focused session."
            else ->
                "Run a reversible 72-hour sacred/intuitive exchange trial."
        }
        return "Bridge: $bridgeText. $give; $receive. $cadence ($locationNote)"
    }

    private fun parseGateLine(raw: String): Pair<Int, Int>? {
        val parts = raw.split(".")
        if (parts.size != 2) return null
        val g = parts[0].toIntOrNull() ?: return null
        val l = parts[1].toIntOrNull() ?: return null
        return g to l
    }

    private val STOP_WORDS = setOf(
        "and", "the", "for", "with", "that", "this", "from", "into", "your", "their", "have",
        "will", "what", "about", "more", "some", "open", "centers", "goal", "goals", "dream", "dreams",
    )

    private fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .toSet()
}
