package com.example.engine

import com.example.firebase.NodeCalculationMode

enum class CenterId(val wireId: String, val svgKey: String, val displayName: String) {
    HEAD("head", "Head", "Head"),
    AJNA("ajna", "Ajna", "Ajna"),
    THROAT("throat", "Throat", "Throat"),
    G("g", "G", "G Center"),
    HEART("heart", "Ego", "Heart / Ego"),
    SACRAL("sacral", "Sacral", "Sacral"),
    SPLEEN("spleen", "Spleen", "Spleen"),
    SOLAR_PLEXUS("solarPlexus", "SolarPlexus", "Solar Plexus"),
    ROOT("root", "Root", "Root");

    companion object {
        fun fromWire(id: String): CenterId = entries.first { it.wireId == id }
    }
}

enum class PlanetBody(val key: String, val symbol: String, val displayName: String) {
    SUN("sun", "\u2609", "Sun"),
    EARTH("earth", "\u2295", "Earth"),
    NORTH_NODE("north_node", "\u260A", "North Node"),
    SOUTH_NODE("south_node", "\u260B", "South Node"),
    MOON("moon", "\u263D", "Moon"),
    MERCURY("mercury", "\u263F", "Mercury"),
    VENUS("venus", "\u2640", "Venus"),
    MARS("mars", "\u2642", "Mars"),
    JUPITER("jupiter", "\u2643", "Jupiter"),
    SATURN("saturn", "\u2644", "Saturn"),
    URANUS("uranus", "\u2645", "Uranus"),
    NEPTUNE("neptune", "\u2646", "Neptune"),
    PLUTO("pluto", "\u2647", "Pluto");

    companion object {
        fun fromKey(key: String): PlanetBody = entries.first { it.key == key }
    }
}

enum class HumanDesignTypeId(val wireId: String, val displayName: String) {
    MANIFESTOR("manifestor", "Manifestor"),
    GENERATOR("generator", "Generator"),
    MANIFESTING_GENERATOR("manifestingGenerator", "Manifesting Generator"),
    PROJECTOR("projector", "Projector"),
    REFLECTOR("reflector", "Reflector");
}

enum class InnerAuthorityId(val wireId: String, val displayName: String) {
    EMOTIONAL("emotional", "Emotional / Solar Plexus"),
    SACRAL("sacral", "Sacral"),
    SPLENIC("splenic", "Splenic"),
    EGO_MANIFESTED("egoManifested", "Ego Manifested"),
    EGO_PROJECTED("egoProjected", "Ego Projected"),
    SELF_PROJECTED("selfProjected", "Self-Projected"),
    MENTAL("mental", "Mental / Environment"),
    LUNAR("lunar", "Lunar Cycle (28 Days)");
}

enum class DefinitionId(val wireId: String, val displayName: String) {
    NONE("none", "No Definition"),
    SINGLE("single", "Single Definition"),
    SPLIT("split", "Split Definition"),
    TRIPLE_SPLIT("tripleSplit", "Triple Split"),
    QUADRUPLE_SPLIT("quadrupleSplit", "Quadruple Split");
}

enum class CrossAngleId(val wireId: String, val displayName: String) {
    RIGHT_ANGLE("rightAngle", "Right Angle"),
    JUXTAPOSITION("juxtaposition", "Juxtaposition"),
    LEFT_ANGLE("leftAngle", "Left Angle");
}

enum class ActivationOwner {
    PERSONALITY, DESIGN, BOTH
}

enum class ArrowDirection { L, R }

enum class ZodiacFrame(
    val id: String,
    val label: String,
    val shortLabel: String,
    val roleTitle: String,
    val roleSubtitle: String,
) {
    TROPICAL(
        id = "tropical",
        label = "Tropical",
        shortLabel = "Tropical",
        roleTitle = "Form & Aura Baseline",
        roleSubtitle = "Standard Rave BodyGraph anchored to Tropical 0° Aries.",
    ),
    DRACONIC_MEAN(
        id = "draconicMean",
        label = "Draconic Mean",
        shortLabel = "Drac. Mean",
        roleTitle = "Individuality & Information Layer",
        roleSubtitle = "0° Aries aligned to Personality Mean North Node; tracks structural information & individuality.",
    ),
    DRACONIC_TRUE(
        id = "draconicTrue",
        label = "Draconic True",
        shortLabel = "Drac. True",
        roleTitle = "Ego Layer",
        roleSubtitle = "0° Aries aligned to Personality True North Node; tracks willpower, heart/ego resonance & oscillation.",
    ),
    SIDEREAL_FAGAN(
        id = "siderealFagan",
        label = "Fagan-Bradley Sidereal",
        shortLabel = "Sidereal",
        roleTitle = "Mind & Transgenerational Consciousness",
        roleSubtitle = "Fagan-Bradley SVP sidereal zodiac (fixed star frame); reflects thought patterns & transgenerational consciousness.",
    );
}

data class BirthInput(
    val name: String = "Primary Chart",
    val birthDate: String = "1990-06-15",
    val birthTime: String = "14:30",
    val timezoneId: String = "America/New_York",
    val utcOffsetMinutes: Int = -240,
    val uncertaintyMinutes: Int = 0,
    val nodeMode: NodeCalculationMode = NodeCalculationMode.TRUE,
    val placeLabel: String? = null,
)

data class PlanetaryActivation(
    val body: PlanetBody,
    val lonDeg: Double,
    val retrograde: Boolean,
    val center: CenterId,
    val gate: Int,
    val line: Int,
    val color: Int,
    val tone: Int,
    val base: Int,
) {
    val gateLine: String get() = "$gate.$line"
    val fullSubstructure: String get() = "$gate.$line · C$color T$tone B$base"
}

data class VariableArrow(
    val kind: String,
    val direction: ArrowDirection,
    val color: Int,
    val colorName: String,
    val tone: Int,
    val base: Int,
)

data class HumanDesignVariables(
    val code: String,
    val determination: VariableArrow,
    val environment: VariableArrow,
    val motivation: VariableArrow,
    val perspective: VariableArrow,
)

data class DefinedChannel(
    val id: String,
    val paddedId: String,
    val gates: Pair<Int, Int>,
    val centers: Pair<CenterId, CenterId>,
    val name: String,
    val circuitGroup: String,
    val subCircuit: String,
    val userLine: String,
    val personalityGates: List<Int>,
    val designGates: List<Int>,
)

data class ActivatedGateSummary(
    val gate: Int,
    val center: CenterId,
    val name: String,
    val hexagram: String,
    val keyword: String,
    val personalityBodies: List<PlanetBody>,
    val designBodies: List<PlanetBody>,
    val owner: ActivationOwner,
    val isHanging: Boolean,
)

data class CircuitryShare(
    val count: Int,
    val ratio: Double,
)

data class CircuitryBalance(
    val totalDefinedChannels: Int,
    val groups: Map<String, CircuitryShare>,
    val subcircuits: Map<String, CircuitryShare>,
)

data class ProfileSummary(
    val code: String,
    val name: String,
    val angle: CrossAngleId,
    val personalityLineTheme: String,
    val designLineTheme: String,
    val personalitySunLine: Int,
    val designSunLine: Int,
)

data class IncarnationCross(
    val angle: CrossAngleId,
    val name: String,
    val quarter: String,
    val quarterName: String,
    val quarterTheme: String,
    val personalitySunGate: Int,
    val personalityEarthGate: Int,
    val designSunGate: Int,
    val designEarthGate: Int,
) {
    val formatted: String
        get() = "$name ($personalitySunGate/$personalityEarthGate | $designSunGate/$designEarthGate)"
}

data class TypeSummary(
    val id: HumanDesignTypeId,
    val name: String,
    val strategy: String,
    val strategyShort: String,
    val signature: String,
    val notSelf: String,
    val aura: String,
)

data class AuthoritySummary(
    val id: InnerAuthorityId,
    val name: String,
    val guidance: String,
)

data class DefinitionSummary(
    val id: DefinitionId,
    val name: String,
    val note: String,
    val componentCount: Int,
    val components: List<List<CenterId>>,
)

data class CalculatedChart(
    val input: BirthInput,
    val birthUtcIso: String,
    val designUtcIso: String,
    val birthJdUt: Double,
    val designJdUt: Double,
    val solarArcErrorDeg: Double,
    val resolvedUtcOffsetHours: Double,
    val chinaDstAdvisory: Boolean,
    val type: TypeSummary,
    val authority: AuthoritySummary,
    val definition: DefinitionSummary,
    val profile: ProfileSummary,
    val incarnationCross: IncarnationCross,
    val variables: HumanDesignVariables,
    val circuitryBalance: CircuitryBalance,
    val definedCenters: List<CenterId>,
    val undefinedCenters: List<CenterId>,
    val openCenters: List<CenterId>,
    val definedChannels: List<DefinedChannel>,
    val activatedGates: List<ActivatedGateSummary>,
    val hangingGates: List<ActivatedGateSummary>,
    val personalityActivations: List<PlanetaryActivation>,
    val designActivations: List<PlanetaryActivation>,
    val zodiacFrame: ZodiacFrame = ZodiacFrame.TROPICAL,
    val frameAnchorNote: String = "",
) {
    val allActivatedGateNumbers: Set<Int> by lazy { activatedGates.map { it.gate }.toSet() }
    val gateMap: Map<Int, ActivatedGateSummary> by lazy { activatedGates.associateBy { it.gate } }
    val motorCenterCount: Int by lazy {
        definedCenters.count { it == CenterId.SACRAL || it == CenterId.HEART || it == CenterId.SOLAR_PLEXUS || it == CenterId.ROOT }
    }
    val hasDirectMotorToThroat: Boolean by lazy {
        type.id == HumanDesignTypeId.MANIFESTOR || type.id == HumanDesignTypeId.MANIFESTING_GENERATOR
    }
}

data class BoundaryRiskAlert(
    val pointLabel: String,
    val side: String,
    val currentGateLine: String,
    val tone: Int,
    val message: String,
)

data class SensitivityReport(
    val checked: Boolean,
    val windowMinutes: Int,
    val earlierTimeLabel: String,
    val laterTimeLabel: String,
    val stable: Boolean,
    val changedFields: List<String>,
    val alerts: List<BoundaryRiskAlert>,
    val earlierSummary: String,
    val laterSummary: String,
)

data class ReturnPass(
    val exactTimeUtc: String,
    val exactTimeMs: Long,
    val longitudeDeg: Double,
    val direction: String, // "direct", "retrograde", "stationary"
    val sunGateLine: String?,
)

data class PlanetaryReturnResult(
    val bodyName: String,
    val title: String,
    val status: String,
    val targetLongitudeDeg: Double?,
    val windowStartUtc: String,
    val windowEndUtc: String,
    val passes: List<ReturnPass>,
    val primaryPass: ReturnPass?,
    val annualGatesTheme: String?,
    val bridgedChannels: List<DefinedChannel>,
)

data class LifeReturnsResult(
    val natalYear: Int,
    val referenceYear: Int,
    val solarReturn: PlanetaryReturnResult,
    val designReturn: PlanetaryReturnResult?,
    val saturnReturn1: PlanetaryReturnResult,
    val saturnReturn2: PlanetaryReturnResult,
    val uranusOpposition: PlanetaryReturnResult,
    val chironReturn: PlanetaryReturnResult,
)

enum class TransitChannelKind(val displayLabel: String) {
    ELECTROMAGNETIC("Electromagnetic Bridge"),
    COMPANIONSHIP("Companionship Resonance"),
    DOMINANCE("Natal Dominance"),
    COMPROMISE("Transit Compromise"),
    REINFORCEMENT("Channel Reinforcement"),
    PURE_TRANSIT("Pure Transit Condition"),
}

data class TransitChannelInfo(
    val channel: DefinedChannel,
    val kind: TransitChannelKind,
    val natalGatesPresent: List<Int>,
    val transitGatesPresent: List<Int>,
)

data class TransitOverlayResult(
    val referenceTimeUtc: String,
    val zodiacFrame: ZodiacFrame = ZodiacFrame.TROPICAL,
    val transitActivations: List<PlanetaryActivation>,
    val transitGates: List<Int>,
    val mergedType: HumanDesignTypeId,
    val typeChanged: Boolean,
    val mergedAuthority: InnerAuthorityId,
    val authorityChanged: Boolean,
    val newlyDefinedCenters: List<CenterId>,
    val mergedDefinedCenters: List<CenterId>,
    val channels: List<TransitChannelInfo>,
)

data class SecondaryProgressionResult(
    val referenceTimeUtc: String,
    val yearsElapsed: Double,
    val zodiacFrame: ZodiacFrame,
    val natalFrameChart: CalculatedChart,
    val progressedChart: CalculatedChart,
    val mergedType: HumanDesignTypeId,
    val typeChanged: Boolean,
    val mergedAuthority: InnerAuthorityId,
    val authorityChanged: Boolean,
    val newlyDefinedCenters: List<CenterId>,
    val mergedDefinedCenters: List<CenterId>,
    val bridgedChannels: List<DefinedChannel>,
)

enum class CompositeChannelKind(val displayLabel: String, val themeSummary: String) {
    ELECTROMAGNETIC(
        "Electromagnetic",
        "Magnetic attraction where one person brings one gate and the partner completes the channel — spark, chemistry, and complementary tension."
    ),
    COMPANIONSHIP(
        "Companionship",
        "Both charts independently define the same complete channel — effortless mutual understanding and natural rhythm without needing to prove or translate."
    ),
    DOMINANCE(
        "Dominance",
        "One person carries the complete channel while the other has neither gate — the carrier sets the weather here, and the partner learns through witnessing."
    ),
    COMPROMISE(
        "Compromise",
        "One person holds the entire channel while the other carries only one gate inside it — friction unless the single-gate carrier respects boundaries and doesn't force authorship."
    ),
}

data class CompositeChannelInfo(
    val channel: DefinedChannel,
    val kind: CompositeChannelKind,
    val primaryGatesPresent: List<Int>,
    val secondaryGatesPresent: List<Int>,
    val carrierLabel: String,
)

data class CompositeChartResult(
    val primaryChart: CalculatedChart,
    val secondaryChart: CalculatedChart,
    val compositeDefinedCenters: List<CenterId>,
    val compositeOpenCenters: List<CenterId>,
    val newlyDefinedCenters: List<CenterId>,
    val centerRatioLabel: String,
    val centerRatioSummary: String,
    val compositeType: HumanDesignTypeId,
    val compositeAuthority: InnerAuthorityId,
    val compositeDefinition: DefinitionId,
    val channels: List<CompositeChannelInfo>,
    val electromagneticCount: Int,
    val companionshipCount: Int,
    val dominanceCount: Int,
    val compromiseCount: Int,
)
