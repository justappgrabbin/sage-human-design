package com.example.engine

data class TrigramSpec(
    val bits: String, // Bottom-to-Top (L1, L2, L3)
    val name: String,
    val loShuNumber: Int,
    val loShuPosition: String,
    val matrixIndex: Int, // 0..7 Shao Yong / Binary index
)

data class BooleanHexagramInfo(
    val gate: Int,
    val binaryBottomToTop: String, // 6 bits L1..L6 (1=Yang, 0=Yin)
    val lowerTrigram: TrigramSpec,
    val upperTrigram: TrigramSpec,
    val complementGate: Int,
    val yangCount: Int,
    val yinCount: Int,
    val loShuPairSum: Int,
)

data class BooleanDelta(
    val baseGate: Int,
    val targetGate: Int,
    val baseBinary: String,
    val targetBinary: String,
    val xorMask: String,
    val flippedLines: List<Int>,
    val hammingDistance: Int,
    val sameLowerTrigram: Boolean,
    val sameUpperTrigram: Boolean,
    val structuralInference: String,
)

data class AstrologyPlacementDetail(
    val formattedDegree: String,
    val compactDegree: String,
    val signName: String,
    val signSymbol: String,
    val element: String,
    val modality: String,
    val polarity: String,
    val decan: Int,
    val signRuler: String,
    val dignity: String,
    val signTheme: String,
)

data class AstroTranslationEntry(
    val side: String, // "Personality" or "Design"
    val body: PlanetBody,
    val baseActivation: PlanetaryActivation,
    val targetActivation: PlanetaryActivation,
    val baseZodiac: String,
    val targetZodiac: String,
    val targetAstroDetail: AstrologyPlacementDetail,
    val targetBoolean: BooleanHexagramInfo,
    val delta: BooleanDelta,
)

object AstrologyTranslationEngine {

    private val TRIGRAMS_BY_BITS: Map<String, TrigramSpec> = listOf(
        TrigramSpec("000", "Earth (Kun)", 2, "SW (2)", 0),
        TrigramSpec("001", "Mountain (Gen)", 8, "NE (8)", 1),
        TrigramSpec("010", "Water (Kan)", 1, "N (1)", 2),
        TrigramSpec("011", "Wind (Xun)", 4, "SE (4)", 3),
        TrigramSpec("100", "Thunder (Zhen)", 3, "E (3)", 4),
        TrigramSpec("101", "Fire (Li)", 9, "S (9)", 5),
        TrigramSpec("110", "Lake (Dui)", 7, "W (7)", 6),
        TrigramSpec("111", "Heaven (Qian)", 6, "NW (6)", 7),
    ).associateBy { it.bits }

    // Canonical King Wen 64 Hexagrams (Bottom Line 1 -> Top Line 6; 1=Yang, 0=Yin)
    val GATE_BINARY: Map<Int, String> = mapOf(
        1 to "111111", 2 to "000000", 3 to "100010", 4 to "010001",
        5 to "111010", 6 to "010111", 7 to "010000", 8 to "000010",
        9 to "111011", 10 to "110111", 11 to "111000", 12 to "000111",
        13 to "101111", 14 to "111101", 15 to "001000", 16 to "000100",
        17 to "100110", 18 to "011001", 19 to "110000", 20 to "000011",
        21 to "100101", 22 to "101001", 23 to "000001", 24 to "100000",
        25 to "100111", 26 to "111001", 27 to "100001", 28 to "011110",
        29 to "010010", 30 to "101101", 31 to "001110", 32 to "011100",
        33 to "001111", 34 to "111100", 35 to "000101", 36 to "101000",
        37 to "101011", 38 to "110101", 39 to "001010", 40 to "010100",
        41 to "110001", 42 to "100011", 43 to "111110", 44 to "011111",
        45 to "000110", 46 to "011000", 47 to "010110", 48 to "011010",
        49 to "101110", 50 to "011101", 51 to "100100", 52 to "001001",
        53 to "001011", 54 to "110100", 55 to "101100", 56 to "001101",
        57 to "011011", 58 to "110110", 59 to "010011", 60 to "110010",
        61 to "110011", 62 to "001100", 63 to "101010", 64 to "010101",
    )

    private val BINARY_TO_GATE: Map<String, Int> = GATE_BINARY.entries.associate { (g, b) -> b to g }

    fun booleanInfoForGate(gate: Int): BooleanHexagramInfo {
        val bits = GATE_BINARY[gate] ?: "000000"
        val lowerBits = bits.substring(0, 3)
        val upperBits = bits.substring(3, 6)
        val lower = TRIGRAMS_BY_BITS.getValue(lowerBits)
        val upper = TRIGRAMS_BY_BITS.getValue(upperBits)
        val invertedBits = bits.map { if (it == '1') '0' else '1' }.joinToString("")
        val complement = BINARY_TO_GATE[invertedBits] ?: gate
        val yang = bits.count { it == '1' }
        return BooleanHexagramInfo(
            gate = gate,
            binaryBottomToTop = bits,
            lowerTrigram = lower,
            upperTrigram = upper,
            complementGate = complement,
            yangCount = yang,
            yinCount = 6 - yang,
            loShuPairSum = lower.loShuNumber + upper.loShuNumber,
        )
    }

    fun compareGatesBoolean(
        baseGate: Int,
        targetGate: Int,
        targetFrame: ZodiacFrame,
    ): BooleanDelta {
        val b1 = GATE_BINARY[baseGate] ?: "000000"
        val b2 = GATE_BINARY[targetGate] ?: "000000"
        val xorChars = CharArray(6)
        val flipped = mutableListOf<Int>()
        for (i in 0 until 6) {
            val differs = b1[i] != b2[i]
            xorChars[i] = if (differs) '1' else '0'
            if (differs) flipped += (i + 1)
        }
        val sameLower = b1.substring(0, 3) == b2.substring(0, 3)
        val sameUpper = b1.substring(3, 6) == b2.substring(3, 6)
        val hamming = flipped.size

        val layerContext = when (targetFrame) {
            ZodiacFrame.TROPICAL -> "Baseline Tropical"
            ZodiacFrame.DRACONIC_MEAN -> "Individuality/Information (Draconic Mean)"
            ZodiacFrame.DRACONIC_TRUE -> "Ego (Draconic True)"
            ZodiacFrame.SIDEREAL_FAGAN -> "Mind/Transgenerational (Fagan Sidereal)"
        }

        val inference = when {
            hamming == 0 -> "$layerContext preserves exact 6-bit hexagram state (XOR 000000 — structural identity across frames)."
            hamming == 6 -> "$layerContext inverts all 6 bits (XOR 111111 — exact Yin/Yang polarity complement Gate $baseGate <-> $targetGate)."
            sameLower -> "$layerContext preserves Lower Trigram (Lines 1–3); shifts only Upper expression (Lines ${flipped.joinToString(",")})."
            sameUpper -> "$layerContext preserves Upper Trigram (Lines 4–6); shifts only Lower foundation (Lines ${flipped.joinToString(",")})."
            else -> "$layerContext flips $hamming/6 Boolean lines (L${flipped.joinToString(",L")}); XOR ${String(xorChars)} bridges Lower & Upper palettes."
        }

        return BooleanDelta(
            baseGate = baseGate,
            targetGate = targetGate,
            baseBinary = b1,
            targetBinary = b2,
            xorMask = String(xorChars),
            flippedLines = flipped,
            hammingDistance = hamming,
            sameLowerTrigram = sameLower,
            sameUpperTrigram = sameUpper,
            structuralInference = inference,
        )
    }

    private data class SignMeta(
        val name: String,
        val symbol: String,
        val element: String,
        val modality: String,
        val polarity: String,
        val ruler: String,
        val theme: String,
    )

    private val SIGN_META = listOf(
        SignMeta("Aries", "\u2648", "Fire", "Cardinal", "Yang (+)", "Mars", "Initiation, raw impulse, pioneering directness"),
        SignMeta("Taurus", "\u2649", "Earth", "Fixed", "Yin (-)", "Venus", "Embodiment, material endurance, sensory stabilization"),
        SignMeta("Gemini", "\u264A", "Air", "Mutable", "Yang (+)", "Mercury", "Curiosity, dual inquiry, rapid translation"),
        SignMeta("Cancer", "\u264B", "Water", "Cardinal", "Yin (-)", "Moon", "Nurturing containment, memory, emotional shelter"),
        SignMeta("Leo", "\u264C", "Fire", "Fixed", "Yang (+)", "Sun", "Radiant authorship, creative willpower, heart vitality"),
        SignMeta("Virgo", "\u264D", "Earth", "Mutable", "Yin (-)", "Mercury", "Refinement, discernment, practical craft calibration"),
        SignMeta("Libra", "\u264E", "Air", "Cardinal", "Yang (+)", "Venus", "Relational proportion, aesthetic weighing, synthesis"),
        SignMeta("Scorpio", "\u264F", "Water", "Fixed", "Yin (-)", "Mars / Pluto", "Depth alchemy, intensity, regenerative truth"),
        SignMeta("Sagittarius", "\u2650", "Fire", "Mutable", "Yang (+)", "Jupiter", "Horizon seeking, philosophical synthesis, trajectory"),
        SignMeta("Capricorn", "\u2651", "Earth", "Cardinal", "Yin (-)", "Saturn", "Architecture, stewardship, earned long-arc mastery"),
        SignMeta("Aquarius", "\u2652", "Air", "Fixed", "Yang (+)", "Saturn / Uranus", "Systemic pattern rupture, collective objectivity"),
        SignMeta("Pisces", "\u2653", "Water", "Mutable", "Yin (-)", "Jupiter / Neptune", "Boundary dissolution, resonance, holistic imagination"),
    )

    private fun dignityLabel(body: PlanetBody, signIdx: Int): String = when (body) {
        PlanetBody.SUN -> when (signIdx) {
            4 -> "Domicile (Rulership)"
            0 -> "Exaltation"
            10 -> "Detriment"
            6 -> "Fall"
            else -> "Peregrine"
        }
        PlanetBody.MOON -> when (signIdx) {
            3 -> "Domicile (Rulership)"
            1 -> "Exaltation"
            9 -> "Detriment"
            7 -> "Fall"
            else -> "Peregrine"
        }
        PlanetBody.MERCURY -> when (signIdx) {
            2 -> "Domicile (Rulership)"
            5 -> "Domicile & Exaltation"
            8, 11 -> "Detriment"
            else -> "Peregrine"
        }
        PlanetBody.VENUS -> when (signIdx) {
            1, 6 -> "Domicile (Rulership)"
            11 -> "Exaltation"
            0, 7 -> "Detriment"
            5 -> "Fall"
            else -> "Peregrine"
        }
        PlanetBody.MARS -> when (signIdx) {
            0, 7 -> "Domicile (Rulership)"
            9 -> "Exaltation"
            1, 6 -> "Detriment"
            3 -> "Fall"
            else -> "Peregrine"
        }
        PlanetBody.JUPITER -> when (signIdx) {
            8, 11 -> "Domicile (Rulership)"
            3 -> "Exaltation"
            2, 5 -> "Detriment"
            9 -> "Fall"
            else -> "Peregrine"
        }
        PlanetBody.SATURN -> when (signIdx) {
            9, 10 -> "Domicile (Rulership)"
            6 -> "Exaltation"
            3, 4 -> "Detriment"
            0 -> "Fall"
            else -> "Peregrine"
        }
        PlanetBody.URANUS -> when (signIdx) {
            10 -> "Modern Domicile"
            7 -> "Modern Exaltation"
            4 -> "Modern Detriment"
            1 -> "Modern Fall"
            else -> "Peregrine"
        }
        PlanetBody.NEPTUNE -> when (signIdx) {
            11 -> "Modern Domicile"
            3 -> "Modern Exaltation"
            5 -> "Modern Detriment"
            9 -> "Modern Fall"
            else -> "Peregrine"
        }
        PlanetBody.PLUTO -> when (signIdx) {
            7 -> "Modern Domicile"
            4 -> "Modern Exaltation"
            1 -> "Modern Detriment"
            10 -> "Modern Fall"
            else -> "Peregrine"
        }
        PlanetBody.NORTH_NODE -> when (signIdx) {
            2 -> "Traditional Exaltation"
            8 -> "Traditional Fall"
            else -> "Nodal Vector"
        }
        PlanetBody.SOUTH_NODE -> when (signIdx) {
            8 -> "Traditional Exaltation"
            2 -> "Traditional Fall"
            else -> "Nodal Vector"
        }
        PlanetBody.EARTH -> "Heliocentric Counterweight (Opposite Sun)"
    }

    fun astrologyPlacementInfo(body: PlanetBody, lonDeg: Double): AstrologyPlacementDetail {
        val norm = EphemerisEngine.mod360(lonDeg)
        val signIdx = EphemerisEngine.zodiacSignIndex(norm)
        val inSign = norm - signIdx * 30.0
        val decan = ((inSign / 10.0).toInt() + 1).coerceIn(1, 3)
        val meta = SIGN_META[signIdx]
        return AstrologyPlacementDetail(
            formattedDegree = EphemerisEngine.formatZodiacDegree(norm),
            compactDegree = EphemerisEngine.formatZodiacCompact(norm),
            signName = meta.name,
            signSymbol = meta.symbol,
            element = meta.element,
            modality = meta.modality,
            polarity = meta.polarity,
            decan = decan,
            signRuler = meta.ruler,
            dignity = dignityLabel(body, signIdx),
            signTheme = meta.theme,
        )
    }

    fun buildTranslationComparison(
        tropicalChart: CalculatedChart,
        targetChart: CalculatedChart,
    ): List<AstroTranslationEntry> {
        val entries = mutableListOf<AstroTranslationEntry>()
        val pTargetMap = targetChart.personalityActivations.associateBy { it.body }
        val dTargetMap = targetChart.designActivations.associateBy { it.body }

        tropicalChart.personalityActivations.forEach { baseAct ->
            val targetAct = pTargetMap.getValue(baseAct.body)
            entries += AstroTranslationEntry(
                side = "Personality",
                body = baseAct.body,
                baseActivation = baseAct,
                targetActivation = targetAct,
                baseZodiac = EphemerisEngine.formatZodiacCompact(baseAct.lonDeg),
                targetZodiac = EphemerisEngine.formatZodiacCompact(targetAct.lonDeg),
                targetAstroDetail = astrologyPlacementInfo(targetAct.body, targetAct.lonDeg),
                targetBoolean = booleanInfoForGate(targetAct.gate),
                delta = compareGatesBoolean(baseAct.gate, targetAct.gate, targetChart.zodiacFrame),
            )
        }
        tropicalChart.designActivations.forEach { baseAct ->
            val targetAct = dTargetMap.getValue(baseAct.body)
            entries += AstroTranslationEntry(
                side = "Design",
                body = baseAct.body,
                baseActivation = baseAct,
                targetActivation = targetAct,
                baseZodiac = EphemerisEngine.formatZodiacCompact(baseAct.lonDeg),
                targetZodiac = EphemerisEngine.formatZodiacCompact(targetAct.lonDeg),
                targetAstroDetail = astrologyPlacementInfo(targetAct.body, targetAct.lonDeg),
                targetBoolean = booleanInfoForGate(targetAct.gate),
                delta = compareGatesBoolean(baseAct.gate, targetAct.gate, targetChart.zodiacFrame),
            )
        }
        return entries
    }

    fun buildMultiFrameAiSummary(
        frameCharts: Map<ZodiacFrame, CalculatedChart>,
        progression: SecondaryProgressionResult?,
    ): String = buildString {
        val trop = frameCharts[ZodiacFrame.TROPICAL] ?: return ""
        appendLine("MULTI-FRAME PLACEMENTS (All Draconic/Sidereal anchored on Personality Sun epoch):")
        ZodiacFrame.entries.forEach { frame ->
            val c = frameCharts[frame] ?: return@forEach
            val pSun = c.personalityActivations.first { it.body == PlanetBody.SUN }
            val dSun = c.designActivations.first { it.body == PlanetBody.SUN }
            val pMoon = c.personalityActivations.first { it.body == PlanetBody.MOON }
            appendLine("• [${frame.label} — ${frame.roleTitle}]: Type=${c.type.name}, Auth=${c.authority.name}, Profile=${c.profile.code}, Channels=${c.definedChannels.joinToString { it.id }.ifEmpty { "None" }}")
            appendLine("  P-Sun=${EphemerisEngine.formatZodiacCompact(pSun.lonDeg)} -> Gate ${pSun.gateLine} (Bin ${booleanInfoForGate(pSun.gate).binaryBottomToTop}) | D-Sun=${EphemerisEngine.formatZodiacCompact(dSun.lonDeg)} -> Gate ${dSun.gateLine} | P-Moon=${EphemerisEngine.formatZodiacCompact(pMoon.lonDeg)} -> Gate ${pMoon.gateLine}")
        }
        progression?.let { prog ->
            val prPSun = prog.progressedChart.personalityActivations.first { it.body == PlanetBody.SUN }
            appendLine("• [Secondary Progression (${prog.zodiacFrame.label}, ${"%.2f".format(prog.yearsElapsed)}y)]: Merged Type=${prog.mergedType.displayName}, Auth=${prog.mergedAuthority.displayName}, Progressed P-Sun=${EphemerisEngine.formatZodiacCompact(prPSun.lonDeg)} -> Gate ${prPSun.gateLine}")
        }
        val drMean = frameCharts[ZodiacFrame.DRACONIC_MEAN]
        if (drMean != null) {
            val sunDelta = compareGatesBoolean(
                trop.personalityActivations.first { it.body == PlanetBody.SUN }.gate,
                drMean.personalityActivations.first { it.body == PlanetBody.SUN }.gate,
                ZodiacFrame.DRACONIC_MEAN,
            )
            appendLine("• [Boolean Delta Trop->Drac.Mean P-Sun]: ${sunDelta.baseBinary} -> ${sunDelta.targetBinary} (XOR ${sunDelta.xorMask}, Hamming ${sunDelta.hammingDistance}/6)")
        }
    }

    fun exportAstroHdBooleanMarkdown(
        tropicalChart: CalculatedChart,
        targetChart: CalculatedChart,
    ): String = buildString {
        val entries = buildTranslationComparison(tropicalChart, targetChart)
        appendLine("# Astrology -> Human Design & Boolean / Lo Shu Correlation Sheet")
        appendLine("- Chart: **${tropicalChart.input.name}** (${tropicalChart.input.birthDate} ${tropicalChart.input.birthTime} ${tropicalChart.input.timezoneId})")
        appendLine("- Baseline Frame: **Tropical** -> ${tropicalChart.type.name} | ${tropicalChart.authority.name} | ${tropicalChart.profile.code}")
        appendLine("- Target Frame: **${targetChart.zodiacFrame.label}** (*${targetChart.zodiacFrame.roleTitle}*) -> ${targetChart.type.name} | ${targetChart.authority.name} | ${targetChart.profile.code}")
        appendLine("- Defined Channels in ${targetChart.zodiacFrame.shortLabel}: ${targetChart.definedChannels.joinToString { "${it.id} ${it.name}" }.ifEmpty { "None" }}")
        appendLine()
        appendLine("| Side | Body | Trop Zodiac | Trop Gate | ${targetChart.zodiacFrame.shortLabel} Zodiac (Sign/Elem/Dignity) | ${targetChart.zodiacFrame.shortLabel} Gate | Binary (L1..L6) | Trigrams (Lo/Up · LoShu) | XOR | Hamming |")
        appendLine("|---|---|---|---:|---|---:|---|---|---|---:|")
        entries.forEach { row ->
            val b = row.targetBoolean
            val astro = row.targetAstroDetail
            appendLine(
                "| ${row.side} | ${row.body.displayName} | ${row.baseZodiac} | ${row.baseActivation.gateLine} | ${row.targetZodiac} (${astro.element}/${astro.modality}, ${astro.dignity}) | ${row.targetActivation.gateLine} | `${b.binaryBottomToTop}` | ${b.lowerTrigram.name} (${b.lowerTrigram.loShuNumber}) / ${b.upperTrigram.name} (${b.upperTrigram.loShuNumber}) | `${row.delta.xorMask}` | ${row.delta.hammingDistance}/6 |"
            )
        }
    }
}
