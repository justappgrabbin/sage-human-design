package com.example.engine

import com.example.ui.viewmodel.DeepMapKind
import com.example.ui.viewmodel.QuestionLensKind
import com.example.ui.viewmodel.TopicFocusKind

data class ThreeCoreThing(
    val number: String,
    val title: String,
    val badge: String,
    val body: String,
    val verificationHook: String,
)

data class DeepMapSectionContent(
    val key: String,
    val title: String,
    val subtitle: String,
    val chartBasis: String,
    val professionalBasis: String,
    val userLanguage: String,
    val lifeScenes: List<String>,
    val embodiedExpression: String,
    val blindSpots: List<String>,
    val stuckPatterns: List<String>,
    val stuckCauses: List<String>,
    val commonBlocks: List<String>,
    val practices: List<String>,
)

data class DeepMapPackage(
    val kind: DeepMapKind,
    val overview: String,
    val sections: List<DeepMapSectionContent>,
    val followupQuestions: List<String>,
)

data class QuestionLensReading(
    val lens: QuestionLensKind,
    val premise: String,
    val findings: List<Pair<String, String>>,
    val experimentPrompt: String,
    val notSupportedGuardrails: List<String>,
)

data class ThreeLayerCardData(
    val chartFact: String,
    val possibleExperience: String,
    val realityVerification: String,
    val authorityPacingAudit: List<String>,
    val notSupportedHere: List<String>,
)

data class HangingGateGroups(
    val crossIslandBridges: List<String>,
    val definedCenterHanging: List<String>,
    val undefinedCenterDormant: List<String>,
    val openCenterContracts: List<String>,
)

data class BodyAndCareerReport(
    val workRhythmTitle: String,
    val workRhythmBody: String,
    val idealEnvironment: String,
    val careerPitfalls: List<String>,
    val bodyDecompression: List<String>,
    val centerMapNotes: List<Triple<CenterId, Boolean, String>>,
)

object ReadingContentEngine {

    val CHANNEL_EXPRESSIONS: Map<String, String> = mapOf(
        "01-08" to "Brings fresh individual perspective that draws attention naturally when you simply live out your own authentic style.",
        "02-14" to "Senses direction quietly and powers long-term, resource-generating work once the body says a real yes.",
        "03-60" to "Carries innovation and pulse through healthy constraints, translating raw tension into real systemic upgrades.",
        "04-63" to "Spots logical gaps and builds testable hypotheses before rushing into premature certainty.",
        "05-15" to "Thrives inside a lived daily rhythm that adapts flexibly across extreme seasons without losing its core tempo.",
        "06-59" to "Opens intimate emotional warmth and creative bonding when the aura enters with clear timing and trust.",
        "07-31" to "Steps into recognized representative leadership only when people ask for steadiness and direction.",
        "09-52" to "Anchors restless attention onto one worthwhile detail or problem until its real structure settles clear.",
        "10-20" to "Demonstrates alive self-consistency in action when speech and movement spring from the present moment.",
        "10-34" to "Holds independent physical conviction — strongest when moving on what truly lights up your own path.",
        "10-57" to "Instant survival-tuned intuition rooted in self-preservation — hears a clean yes or no in the very first second.",
        "11-56" to "Distills lived experience and scattered ideas into resonant stories that stimulate new perspectives.",
        "12-22" to "Transmits deep emotional nuance through voice and tone whenever mood and listener readiness align.",
        "13-33" to "Holds human stories, reflects in solitude, and crystallizes past cycles into practical collective wisdom.",
        "16-48" to "Turns quiet talent and deep technical depth into recognized mastery through steady, visible repetition.",
        "17-62" to "Frames big-picture patterns into structured details and actionable language when invited to advise.",
        "18-58" to "Spots what needs correction and injects joy into repairing flawed systems for lasting vitality.",
        "19-49" to "Attunes to foundational human needs and negotiates explicit mutual principles for belonging.",
        "20-34" to "Sustains high-speed active busyness when physical response initiates the task — magnetism without needing to explain.",
        "20-57" to "Translates immediate in-the-moment intuitive clarity directly into speech and instant course-correction.",
        "21-45" to "Coordinates people, budgets, and tangible resources with sovereign autonomy when leadership is clearly established.",
        "23-43" to "Delivers original breakthrough insight cleanly once timing and permission turn abstract thought into plain speech.",
        "24-61" to "Revisits essential existential mysteries in quiet cycles until a sudden, silent internal clarity clicks.",
        "25-51" to "Brings competitive courage to enter unfamiliar territory first and remind others of inner resilience.",
        "26-44" to "Senses pattern memory and instinctively highlights the highest-value truth to close real, mutual agreements.",
        "27-50" to "Builds sustainable care, stewardship, and clear communal boundaries that nourish without burning out.",
        "28-38" to "Commits stubborn life-force to meaningful challenges that truly deserve struggle and personal risk.",
        "29-46" to "Discovers mastery and lucky serendipity through total body immersion inside experiences you genuinely chose.",
        "30-41" to "Ignites rich desire and experiential imagination — learns by crossing into one real cycle at a time.",
        "32-54" to "Transforms grounded ambition into enduring upward momentum when rooted in loyal, practical alliances.",
        "34-57" to "Acts with sudden empowered survival instinct, protecting safety and vitality in the split-second.",
        "35-36" to "Collects rich emotional change and unexpected lessons, translating crisis and novelty into seasoned maturity.",
        "37-40" to "Maintains loyal reciprocal agreements between work, home, and rest when expectations are openly spoken.",
        "39-55" to "Moves stagnant moods into creative or emotional fullness by honoring solo depth and musical/artistic spirit.",
        "42-53" to "Understands both beginning impulses and completing cycles thoroughly so energy produces finished work.",
        "47-64" to "Waits patiently through fragmented memories and mental fog until a timeless story suddenly reveals coherence.",
    )

    val CHANNEL_MISUSES: Map<String, String> = mapOf(
        "01-08" to "Forcing uniqueness for attention instead of letting real work speak for itself.",
        "02-14" to "Pouring sustained energy and resources into obligations your body never lit up for.",
        "03-60" to "Treating temporary creative blockage or necessary limits as personal failure.",
        "04-63" to "Demanding instant airtight answers and spinning in anxious skepticism.",
        "05-15" to "Forcing yourself into someone else's rigid schedule while denying your own organic cycle.",
        "06-59" to "Lowering boundaries out of urgency or chasing chemistry before emotional clarity arrives.",
        "07-31" to "Speaking up with advice to feel needed before anyone actually invited leadership.",
        "09-52" to "Dumping intense focus into trivial micro-details while drifting past the real problem.",
        "10-20" to "Performing an idealized image of authenticity until speech and behavior contradict each other.",
        "10-34" to "Turning healthy autonomy into rigid isolation that hears every suggestion as interference.",
        "10-57" to "Letting after-the-fact rationalization or outside opinions drown out your first-second signal.",
        "11-56" to "Treating every stimulating idea as a mandatory project, splintering attention across stories.",
        "12-22" to "Speaking heavy feelings in the wrong emotional timing, then shutting down when misheard.",
        "13-33" to "Carrying everyone else's secrets without taking quiet retreat time to digest what you heard.",
        "16-48" to "Postponing real public testing endlessly under the excuse of 'I still need more preparation.'",
        "17-62" to "Using facts to prove superiority instead of checking whether the other person actually wants analysis.",
        "18-58" to "Turning structural improvement into nitpicking people's flaws until joy drains away.",
        "19-49" to "Swallowing unspoken needs and boundaries until resentment snaps into sudden rupture.",
        "20-34" to "Launching into frantic high-speed motion before a genuine response or request ever happened.",
        "20-57" to "Trying to justify instant intuition with long logic after the real window already passed.",
        "21-45" to "Equating responsibility with micromanaging every coin and detail until no collaborator has room.",
        "23-43" to "Dropping disruptive insights on unready listeners, then blaming yourself when they blink blankly.",
        "24-61" to "Torturing the mind to force immediate enlightenment on loops that lack fresh lived input.",
        "25-51" to "Seeking artificial crisis just to prove courage or insisting on surviving every shock solo.",
        "26-44" to "Stretching claims just to clinch persuasion, winning today while eroding long-term trust.",
        "27-50" to "Making caretaking your identity so you over-give to everyone and resentfully keep score.",
        "28-38" to "Picking constant uphill battles merely to feel alive without asking if the prize is worth it.",
        "29-46" to "Saying yes too quickly to keep an identity promise even while your body has already checked out.",
        "30-41" to "Living inside vivid fantasies and mistaking longing before action for real fulfillment.",
        "32-54" to "Racing upward without groundwork, timing, or reciprocal allies until ambition feels brittle.",
        "34-57" to "Letting brute drive charge forward while leaving subtle intuition behind in regret.",
        "35-36" to "Chasing constant novelty to numb boredom before harvesting any insight from the last chapter.",
        "37-40" to "Assuming unstated expectations around fairness, turning quiet exhaustion into unspoken debt.",
        "39-55" to "Provoking emotional reactions just to verify impact or mistaking a low wave for emptiness.",
        "42-53" to "Launching wave after wave of fresh starts without closing open loops so real harvests compound.",
        "47-64" to "Forcing half-formed fragments into an instant verdict instead of trusting gradual synthesis.",
    )

    val CHANNEL_PRACTICES: Map<String, String> = mapOf(
        "02-14" to "Pick one active track and log four weeks of two metrics: rising body energy and compounding tangible output. If neither moves, stop adding effort.",
        "16-48" to "Choose one grounded skill and ship a concrete piece of work publicly once a week for four weeks; trade perfectionism for real market calibration.",
        "21-45" to "Audit your current projects into three columns: what you must steward, what you must delegate, and what requires shared agreement.",
        "35-36" to "After every major new experience, distill one reusable principle before stepping into the next cycle.",
    )

    val AUTHORITY_PRACTICES: Map<InnerAuthorityId, String> = mapOf(
        InnerAuthorityId.EMOTIONAL to "Never seal major commitments at an emotional high or low. Wait through at least one sleep cycle and check how clear the wave settles.",
        InnerAuthorityId.SACRAL to "Translate vague decisions into specific yes/no prompts and notice whether the gut swells forward or flatlines in the first second.",
        InnerAuthorityId.SPLENIC to "Write down your quiet first-second physical tightening or ease before your mind invents ten sensible reasons to override it.",
        InnerAuthorityId.EGO_MANIFESTED to "Before committing, pause and ask: 'Do my heart and willpower genuinely want to pay this cost, or am I proving worth?'",
        InnerAuthorityId.EGO_PROJECTED to "Speak out loud what you actually want and ask whether it honors your own long-term appetite.",
        InnerAuthorityId.SELF_PROJECTED to "Talk decisions aloud with a non-prescriptive sounding board and listen for which words sound unmistakably like your core direction.",
        InnerAuthorityId.MENTAL to "Test big decisions across two quiet trusted conversations in distinct environments and notice where your mental clarity settles cleanly.",
        InnerAuthorityId.LUNAR to "Let high-stakes choices breathe across a full ~28-day lunar cycle while noticing how different daily mirrors illuminate the whole decision.",
    )

    val GATE_TALENT_HIGHLIGHTS: Map<Int, Triple<String, String, String>> = mapOf(
        2 to Triple("Quiet Compass", "Natural orientation toward true direction — sees what belongs next even before logic catches up.", "Avoid pretending confusion just to look flexible or borrowing someone else's map out of politeness."),
        14 to Triple("Resource Fuel", "Sustains value-generating power when work resonates; builds tangible momentum through commitment.", "Do not burn this fuel on obligation; wrong work drains energy faster than rest can refill."),
        5 to Triple("Fixed Living Rhythm", "Stabilizes chaotic workflows into healthy predictable cadence that supports everyone around it.", "Avoid judging yourself against erratic sprint schedules or rushing rhythm out of anxiety."),
        13 to Triple("Witness & Listener", "People open up quickly around you; turns lived human patterns into durable memory and counsel.", "Guard regular solitude to process absorbed stories and never carry responsibility for solving everyone's past."),
        17 to Triple("Structural Eye", "Connects scattered observations into clear frameworks, diagnostics, and future-ready roadmaps.", "Share views only when invited; unasked criticism rarely lands regardless of accuracy."),
        27 to Triple("Protective Stewardship", "Brings grounded care, healthy nourishment, and practical protection to systems and people you claim.", "Check who actually earned your care; chronic rescue drains both health and mutual respect."),
        28 to Triple("Meaning Fighter", "Unfazed by deep difficulty when a challenge truly carries existential purpose.", "Never fight meaningless friction merely to feel engaged or important."),
        29 to Triple("Total Immersion", "Once an honest commitment lands, delivers extraordinary depth, reliability, and perseverance.", "Your 'yes' is expensive — saying yes lightly drags health and reputation into unfinished exhaustion."),
        34 to Triple("Pure Kinetic Power", "Carries self-contained physical horsepower capable of rapid execution when lit by real response.", "Do not launch power into unchosen obligations; strong horsepower going the wrong direction burns deep."),
        35 to Triple("Experience Translator", "Distills transitions, setbacks, and fresh chapters into relatable lessons others can immediately apply.", "Resist chasing perpetual stimulation before harvesting wisdom from the current cycle."),
        60 to Triple("Mutation Through Limits", "Finds creative breakthrough inside tight constraints and real-world boundaries.", "Never mistake slow timing or material limits for failure; transformation matures inside form."),
        61 to Triple("Core Truth Inquiry", "Stays with essential mysteries until genuine insight illuminates root causes.", "Release the demand to answer every deep question immediately on cue."),
        63 to Triple("Diagnostic Skepticism", "Detects weak evidence, faulty assumptions, and hidden flaws before a plan launches.", "Apply skepticism to problems worth testing — never turn logical doubt against your own self-worth."),
        64 to Triple("Synthesis Under Fog", "Assembles fragmented memories and complex ambiguity into unexpected coherence.", "Wait out mental fog patiently rather than forcing premature conclusions while data is still settling."),
    )

    fun firstKnowThreeThings(chart: CalculatedChart): List<ThreeCoreThing> {
        val defCount = chart.definedCenters.size
        val openCount = chart.undefinedCenters.size
        val firstChannel = chart.definedChannels.firstOrNull()
        val channelHook = if (firstChannel != null) {
            "Anchor on ${firstChannel.id} (${firstChannel.name}) as a known steadiness line."
        } else {
            "With 0 defined channels, treat your consistent temperament as your reflector mirror across places and companions."
        }

        val auraDesc = when (chart.type.id) {
            HumanDesignTypeId.GENERATOR -> "Your energy works best when life brings concrete prompts in front of you. Trying to force starts from cold ambition drains the battery, whereas responding honestly to tangible cues creates unmistakable physical traction."
            HumanDesignTypeId.MANIFESTING_GENERATOR -> "You carry both responsive Sacral power and direct Throat expression: you respond first, test quickly, often weave multi-threaded paths, and spot shortcuts that save wasted effort once an authentic signal lands."
            HumanDesignTypeId.PROJECTOR -> "Your strength lies in guiding people and systems rather than competing on raw physical grind. Wait for genuine recognition and clean invitation before pouring deep guidance — efficiency beats sheer endurance."
            HumanDesignTypeId.MANIFESTOR -> "You carry direct initiating horsepower meant to spark movement autonomously. Because your aura naturally guards autonomy, informing key stakeholders before acting dramatically reduces resistance."
            HumanDesignTypeId.REFLECTOR -> "With all 9 centers open, you read groups and environments with crystal precision. Rather than rushing permanent commitments in one mood, your clarity grows when decisions breathe across shifting days and trusted places."
        }

        return listOf(
            ThreeCoreThing(
                number = "01",
                title = "How Your Energy Meets the World",
                badge = chart.type.name,
                body = "$auraDesc Your chart holds $defCount defined and $openCount open centers (${chart.definition.name}).",
                verificationHook = channelHook,
            ),
            ThreeCoreThing(
                number = "02",
                title = "Entrance & Decision Check",
                badge = "${chart.type.strategyShort} + ${chart.authority.name}",
                body = "${chart.type.strategy} ${AUTHORITY_PRACTICES[chart.authority.id] ?: chart.authority.guidance}",
                verificationHook = "Profile ${chart.profile.code} (${chart.profile.name}): conscious Line ${chart.profile.personalitySunLine} shows how you consciously handle situations; unconscious Line ${chart.profile.designSunLine} shows how your body builds trust over years.",
            ),
            ThreeCoreThing(
                number = "03",
                title = "Body Feedback Dashboard",
                badge = "${chart.type.signature} vs ${chart.type.notSelf}",
                body = "Treat '${chart.type.signature}' as your green dashboard light showing alignment with Strategy & Authority, and '${chart.type.notSelf}' as an early instrument gauge — never as a moral flaw — signaling that you likely pushed timing or borrowed open-center urgency.",
                verificationHook = "Pause whenever ${chart.type.notSelf.lowercase()} spikes and trace back to what you committed to without clean confirmation.",
            ),
        )
    }

    fun hangingGateGroups(chart: CalculatedChart, constants: HdConstantsBundle): HangingGateGroups {
        val definedSet = chart.definedCenters.toSet()
        val natalGates = chart.allActivatedGateNumbers
        val centerComponent = mutableMapOf<CenterId, Int>()
        chart.definition.components.forEachIndexed { idx, comp ->
            comp.forEach { centerComponent[it] = idx }
        }

        val crossIsland = mutableListOf<String>()
        val definedHanging = mutableListOf<String>()
        val dormant = mutableListOf<String>()

        for (h in chart.hangingGates) {
            val isDefinedCenter = definedSet.contains(h.center)
            val selfComp = centerComponent[h.center]
            val partnerChannels = constants.channels.filter { it.gateA == h.gate || it.gateB == h.gate }
            val partnerTexts = partnerChannels.mapNotNull { ch ->
                val partner = if (ch.gateA == h.gate) ch.gateB else ch.gateA
                if (natalGates.contains(partner)) return@mapNotNull null
                val otherCenter = if (ch.centerA == h.center) ch.centerB else ch.centerA
                val otherComp = centerComponent[otherCenter]
                val isBridge = isDefinedCenter && selfComp != null && otherComp != null && selfComp != otherComp
                Triple(partner, "${ch.id} ${ch.name} (seeks Gate $partner at ${otherCenter.displayName})", isBridge)
            }
            val ownerTag = when (h.owner) {
                ActivationOwner.PERSONALITY -> "Black"
                ActivationOwner.DESIGN -> "Red"
                ActivationOwner.BOTH -> "Dual"
            }
            val desc = "Gate ${h.gate} ${h.name} [$ownerTag]" +
                if (partnerTexts.isNotEmpty()) " -> ${partnerTexts.joinToString("; ") { it.second }}" else ""
            when {
                !isDefinedCenter -> dormant.add(desc)
                partnerTexts.any { it.third } -> crossIsland.add(desc)
                else -> definedHanging.add(desc)
            }
        }

        val openContracts = chart.undefinedCenters.map { center ->
            val dormantCount = chart.hangingGates.count { it.center == center }
            val baseHint = when (center) {
                CenterId.HEAD -> "Open Head absorbs other people's questions as urgent mental pressure; ask 'Is this even my question to solve today?'"
                CenterId.AJNA -> "Open Ajna pushes for premature certainty on ambiguous problems; practice holding multiple working hypotheses comfortably."
                CenterId.THROAT -> "Open Throat feels tempted to speak fast or perform to attract attention; let invitation and timing unlock voice."
                CenterId.G -> "Open G mirrors direction and identity from place and companions; choosing the right physical setting & peers transforms clarity."
                CenterId.HEART -> "Open Heart/Ego over-promises to prove worth; drop artificial proving and price/commit strictly from true capacity."
                CenterId.SACRAL -> "Open Sacral borrows teammates' hustle and struggles to recognize 'enough' before exhaustion hits; step away slightly early to rest."
                CenterId.SPLEEN -> "Open Spleen clings to stale routines or draining relationships for familiar safety; verify safety objectively rather than out of fear."
                CenterId.SOLAR_PLEXUS -> "Open Solar Plexus magnifies surrounding emotional storms and avoids necessary conflict to keep peace; step outside before deciding."
                CenterId.ROOT -> "Open Root mistakes borrowed adrenaline urgency for genuine deadlines; finish pressure cleanly rather than perpetually racing."
            }
            val gateNote = if (dormantCount == 0) "Completely Open (0 gates — high environmental sensitivity)."
            else "$dormantCount dormant gate(s) magnetize matching partner gates cleanly."
            "${center.displayName}: $baseHint ($gateNote)"
        }

        return HangingGateGroups(
            crossIslandBridges = crossIsland,
            definedCenterHanging = definedHanging,
            undefinedCenterDormant = dormant,
            openCenterContracts = openContracts,
        )
    }

    fun buildDeepMap(kind: DeepMapKind, chart: CalculatedChart, constants: HdConstantsBundle): DeepMapPackage {
        val channelsText = chart.definedChannels.joinToString(", ") { "${it.id} ${it.name}" }.ifEmpty { "None (open channel flow)" }
        val openText = chart.undefinedCenters.joinToString(", ") { it.displayName }.ifEmpty { "None (all 9 defined)" }
        val defText = chart.definedCenters.joinToString(", ") { it.displayName }.ifEmpty { "None (Reflector)" }
        val authPractice = AUTHORITY_PRACTICES[chart.authority.id] ?: chart.authority.guidance
        val topGateItems = prioritizeTalentGates(chart).take(4)

        val overview = when (kind) {
            DeepMapKind.BODY -> "Your body first enters commitments via '${chart.type.strategyShort}' and verifies whether to invest via ${chart.authority.name}. Real resilience comes from spotting borrowed open-center urgency before fatigue forces a reset."
            DeepMapKind.TALENT -> "Talent here is never a generic job label. Profile ${chart.profile.code} (${chart.profile.name}) dictates how skills mature, while ${channelsText} describe which capacities naturally lock together into your signature craft."
            DeepMapKind.WEALTH -> "Sustainable wealth flows from three mechanics: clean opportunity entrance (${chart.type.strategyShort}), repeatable capability (${channelsText}), and promise boundaries so unaligned commitments stop consuming margin."
            DeepMapKind.RELATIONSHIP -> "Compatible partnership respects how fast or slow your ${chart.authority.name} settles, honors Profile ${chart.profile.code} rhythm, and keeps open centers ($openText) honest rather than reactive."
            DeepMapKind.MISSION -> "Your Incarnation Cross '${chart.incarnationCross.name}' is not a forced job description — it is a recurring life theme that unfolds organically when you enter opportunities with clean timing and compound honest work."
            DeepMapKind.CHANNELS -> if (chart.definedChannels.isEmpty()) {
                "Your BodyGraph has 0 fixed defined channels. Your gift is multi-contextual perception: choosing right environments and trusted collaborators naturally activates latent strengths without locking you into one rigid groove."
            } else {
                "Your BodyGraph connects ${chart.definedChannels.size} defined channel(s): $channelsText. Below is every channel's embodied flow, misuse trap, and how Profile ${chart.profile.code} and ${chart.authority.name} govern real deployment."
            }
        }

        val sections = mutableListOf<DeepMapSectionContent>()
        when (kind) {
            DeepMapKind.BODY -> {
                sections += DeepMapSectionContent(
                    key = "body.entrance",
                    title = "Entry & Authority Verification Rhythm",
                    subtitle = "${chart.type.name} • ${chart.authority.name}",
                    chartBasis = "Type ${chart.type.name}; Defined: $defText; Open: $openText.",
                    professionalBasis = "${chart.type.strategy} + ${chart.authority.name}.",
                    userLanguage = "Instead of thinking harder to overcome hesitation, notice the exact difference between an authentic physical readiness signal and borrowed mental pressure.",
                    lifeScenes = listOf(
                        "Agreeing immediately in a lively meeting, then feeling exhausted two hours later when the room quiets down.",
                        "Confusing sudden urgency from open centers with genuine internal desire to commit.",
                    ),
                    embodiedExpression = "Decisions move at natural body cadence; energy stays clean after the initial excitement wears off.",
                    blindSpots = listOf(
                        "Explaining away ${chart.type.notSelf.lowercase()} as 'just normal adult stress'.",
                        "Overriding ${chart.authority.name} with social politeness or urgency.",
                    ),
                    stuckPatterns = listOf("Saying yes prematurely without passing through your authority check", "Evaluating endurance in crowded rooms rather than alone"),
                    stuckCauses = listOf("Attempting to match external pace with ${chart.undefinedCenters.size} open receptive centers"),
                    commonBlocks = listOf("Waiting for mental 100% certainty before honoring a clear somatic yes or no"),
                    practices = listOf(authPractice, "Log '${chart.type.signature}' vs '${chart.type.notSelf}' daily for 14 days beside the decision you made beforehand."),
                )
                if (chart.undefinedCenters.isNotEmpty()) {
                    sections += DeepMapSectionContent(
                        key = "body.open",
                        title = "Open-Center Amplification & Decompression",
                        subtitle = "${chart.undefinedCenters.size} Receptive Center(s)",
                        chartBasis = "Open / Undefined Centers: $openText.",
                        professionalBasis = "Undefined centers take in and amplify external frequencies without fixed internal filtering.",
                        userLanguage = "Where your chart is white, you act like an acoustic room: you sense others clearly, which becomes either perceptive wisdom or exhausting noise if you mistake it as your own baseline.",
                        lifeScenes = listOf(
                            "Carrying tension, haste, or sadness right after spending hours in a crowded workspace or anxious conversation.",
                            if (chart.undefinedCenters.contains(CenterId.SACRAL)) "Pushing late into the night alongside high-energy peers until sleep itself won't settle." else "Feeling urgency around unresolved tasks belonging to someone else.",
                        ),
                        embodiedExpression = "High situational empathy combined with clear separation between your true energy and room weather.",
                        blindSpots = listOf("Mistaking amplified temporary emotion or hustle for permanent personal identity."),
                        stuckPatterns = listOf("Refusing to step away cleanly before burnout", "Resolving every crisis in the room"),
                        stuckCauses = listOf("Zero deliberate solitude buffer between intense group interactions and rest"),
                        commonBlocks = listOf("Assuming tiredness equals laziness"),
                        practices = listOf(
                            "Spend 20 quiet minutes solo after intense days before making dinner/bedtime promises.",
                            "When sudden pressure hits, ask aloud: 'Whose urgency am I carrying right now?'",
                        ),
                    )
                }
            }

            DeepMapKind.TALENT -> {
                sections += DeepMapSectionContent(
                    key = "talent.profile",
                    title = "How Your Talent Matures (${chart.profile.code})",
                    subtitle = chart.profile.name,
                    chartBasis = "Profile ${chart.profile.code}: Conscious Line ${chart.profile.personalitySunLine} (${chart.profile.personalityLineTheme}) / Body Line ${chart.profile.designSunLine} (${chart.profile.designLineTheme}).",
                    professionalBasis = "Conscious Sun Line ${chart.incarnationCross.personalitySunGate}.${chart.profile.personalitySunLine} & Design Sun Line ${chart.incarnationCross.designSunGate}.${chart.profile.designSunLine}.",
                    userLanguage = "People often dismiss what comes effortlessly as 'not special'. Your Profile lines describe the actual maturation route by which your gifts become unmistakably valuable to others.",
                    lifeScenes = listOf(
                        "Feeling imposter resistance around abilities teammates rely on you for effortlessly.",
                        "Rushing to emulate someone else's public style instead of honoring how Line ${chart.profile.personalitySunLine}/${chart.profile.designSunLine} builds trust.",
                    ),
                    embodiedExpression = "Skills deepen naturally when practiced on real challenges entered cleanly via ${chart.type.strategyShort}.",
                    blindSpots = listOf("Demanding mastery without letting Line ${chart.profile.designSunLine}'s slower experiential curve unfold."),
                    stuckPatterns = listOf("Over-preparing quietly instead of testing one concrete deliverable in reality"),
                    stuckCauses = listOf("Undervaluing effortless native patterns while chasing prestigious difficult skills"),
                    commonBlocks = listOf("Waiting for external validation to begin cultivating a clear gift"),
                    practices = listOf("Identify the recurring request friends or colleagues keep bringing to you and turn one instance into a structured asset this week."),
                )
                topGateItems.forEach { gateSummary ->
                    val highlight = GATE_TALENT_HIGHLIGHTS[gateSummary.gate]
                    sections += DeepMapSectionContent(
                        key = "talent.gate.${gateSummary.gate}",
                        title = "Key Talent Gate ${gateSummary.gate}: ${highlight?.first ?: gateSummary.name}",
                        subtitle = "${gateSummary.center.displayName} • ${gateSummary.hexagram}",
                        chartBasis = "Activated Gate ${gateSummary.gate} (${gateSummary.owner.name.lowercase()}) — ${gateSummary.keyword}.",
                        professionalBasis = "Gate ${gateSummary.gate} in ${gateSummary.center.displayName} center.",
                        userLanguage = highlight?.second ?: "Carries consistent thematic sensitivity toward ${gateSummary.keyword.lowercase()} whenever engaged cleanly.",
                        lifeScenes = listOf("Reaching effortlessly for clarity or traction around '${gateSummary.keyword.lowercase()}' when collaborators feel stuck."),
                        embodiedExpression = highlight?.second ?: gateSummary.keyword,
                        blindSpots = listOf(highlight?.third ?: "Using this sensitivity reactively from open-center pressure."),
                        stuckPatterns = listOf(highlight?.third ?: "Applying Gate ${gateSummary.gate} to fix uninvited situations"),
                        stuckCauses = listOf("Uncalibrated boundary between natural pattern detection and self-criticism"),
                        commonBlocks = listOf("Treating subtle strength as 'nothing special'"),
                        practices = listOf("Observe three real moments this week where Gate ${gateSummary.gate} ('${gateSummary.keyword}') solved a snag naturally."),
                    )
                }
            }

            DeepMapKind.WEALTH -> {
                sections += DeepMapSectionContent(
                    key = "wealth.engine",
                    title = "Value Creation & Margin Boundaries",
                    subtitle = "${chart.circuitryBalance.totalDefinedChannels} Defined Channel(s) • ${chart.type.name}",
                    chartBasis = "Channels: $channelsText; Heart/Ego ${if (chart.definedCenters.contains(CenterId.HEART)) "Defined" else "Open"}.",
                    professionalBasis = "Channel monetization alignment + Ego/Heart boundary + Authority pricing clarity.",
                    userLanguage = "Income stalls either when you say yes to cheap draining obligations to stay safe, or when a strong skill lacks a clear repeatable container people recognize and pay for.",
                    lifeScenes = listOf(
                        "Taking on custom work out of politeness or open-Heart proving, then resenting the actual hours spent.",
                        "Packaging a repeatable deliverable around your actual channel capacity instead of selling raw time.",
                    ),
                    embodiedExpression = "Clear pricing, explicit scope agreements, and work that leaves core vitality intact at project close.",
                    blindSpots = listOf(
                        if (!chart.definedCenters.contains(CenterId.HEART)) "Open Heart/Ego underpricing or over-delivering to earn approval."
                        else "Defined Heart/Ego committing willpower out of pride rather than clean ${chart.authority.name}.",
                    ),
                    stuckPatterns = listOf("Absorbing unpaid scope creep", "Changing offers endlessly instead of refining what already converts"),
                    stuckCauses = listOf("Separating financial agreements from Strategy & Authority"),
                    commonBlocks = listOf("Equating hard suffering with high earning value"),
                    practices = listOf(
                        "Audit active clients/tasks: keep what adds both margin and physical aliveness; renegotiate or exit one chronic energy leak.",
                        authPractice,
                    ),
                )
            }

            DeepMapKind.RELATIONSHIP -> {
                sections += DeepMapSectionContent(
                    key = "rel.bond",
                    title = "Attachment Rhythm, Aura & Honest Boundaries",
                    subtitle = "${chart.definition.name} • Profile ${chart.profile.code}",
                    chartBasis = "${chart.definition.name} (${chart.definition.componentCount} island(s)); Open: $openText.",
                    professionalBasis = "Cross-island Split bridges + Solar Plexus/Spleen/Heart conditioning in intimacy.",
                    userLanguage = "Relationship friction is rarely just 'personality clash' — often one nervous system settles instantly while the other needs wave/cycle time, or split bridges project unconscious hunger onto one partner.",
                    lifeScenes = listOf(
                        if (chart.definition.componentCount >= 2) "Feeling an almost magnetic pull toward a person solely because their aura completes your split bridge — then wondering why other dynamics clash."
                        else "Moving fairly self-contained through choices, occasionally forgetting to communicate inner shifts aloud to a partner.",
                    ),
                    embodiedExpression = "Mutual clarity about pacing differences without turning silence or processing time into rejection.",
                    blindSpots = listOf(
                        if (!chart.definedCenters.contains(CenterId.SOLAR_PLEXUS)) "Open Solar Plexus avoiding necessary truth to preserve fragile harmony."
                        else "Defined Solar Plexus expecting partners to surf emotional waves on your exact schedule.",
                    ),
                    stuckPatterns = listOf("Holding back true feelings until resentment explodes", "Evaluating partners by instant chemistry alone"),
                    stuckCauses = listOf("Silent assumptions replacing explicit reciprocal agreements"),
                    commonBlocks = listOf("Expecting one partner to satisfy every split bridge simultaneously"),
                    practices = listOf(
                        "State your real decision pace explicitly ('Let me sleep on this until tomorrow') before high-stakes relationship talks.",
                        "Protect solo recovery space whenever open centers feel saturated.",
                    ),
                )
            }

            DeepMapKind.MISSION -> {
                sections += DeepMapSectionContent(
                    key = "mission.cross",
                    title = chart.incarnationCross.name,
                    subtitle = "${chart.incarnationCross.angle.displayName} • Quarter of ${chart.incarnationCross.quarterName}",
                    chartBasis = "Cross: ${chart.incarnationCross.formatted}; Quarter Theme: ${chart.incarnationCross.quarterTheme}.",
                    professionalBasis = "Sun/Earth Conscious (${chart.incarnationCross.personalitySunGate}/${chart.incarnationCross.personalityEarthGate}) + Design (${chart.incarnationCross.designSunGate}/${chart.incarnationCross.designEarthGate}).",
                    userLanguage = "Your Cross describes the recurring central question and atmospheric role your life expresses across decades — through craft, relationships, and everyday presence alike, not merely one grand title.",
                    lifeScenes = listOf(
                        "Looking back across seemingly unrelated chapters and realizing every meaningful turning point circled the same underlying tension.",
                    ),
                    embodiedExpression = "A quiet steadiness where daily decisions via ${chart.authority.name} weave an unmistakably coherent life arc.",
                    blindSpots = listOf("Chasing dramatic 'calling' stories while ignoring concrete craft already asking to be deepened."),
                    stuckPatterns = listOf("Delaying real commitment while hunting a mythical perfect mission"),
                    stuckCauses = listOf("Treating Incarnation Cross as a top-down command rather than an emergent result of aligned choices"),
                    commonBlocks = listOf("Comparing your outer trajectory to friends built on a completely different Type & Angle"),
                    practices = listOf(
                        "Ask of your current main work: after 90 days of effort, did vitality increase, capability compound, and real people benefit?",
                    ),
                )
            }

            DeepMapKind.CHANNELS -> {
                if (chart.definedChannels.isEmpty()) {
                    sections += DeepMapSectionContent(
                        key = "channels.none",
                        title = "Open Channel Reflectivity",
                        subtitle = "No fixed complete channels",
                        chartBasis = "${chart.hangingGates.size} hanging gates across ${chart.activatedGates.size} activated gates.",
                        professionalBasis = "Unchannelled Reflector / Multi-contextual configuration.",
                        userLanguage = "Because no channel fixes you into one permanent output mode, your brilliance lies in sampling, contrasting, and reading the health of whole teams and environments.",
                        lifeScenes = listOf("Becoming noticeably sharp, decisive, or vocal in certain healthy circles, then quiet and spacious at home."),
                        embodiedExpression = "Clear environmental discernment — trusting what feels clean over what looks impressive.",
                        blindSpots = listOf("Absorbing temporary transit or partner channels and mistaking them for permanent identity demands."),
                        stuckPatterns = listOf("Forcing rigid productivity sameness every day"),
                        stuckCauses = listOf("Measuring worth by fixed channel output metrics"),
                        commonBlocks = listOf("Remaining in unhealthy rooms out of habit"),
                        practices = listOf("Track which places and companions consistently bring delight vs disappointment over 28 days."),
                    )
                } else {
                    chart.definedChannels.forEach { ch ->
                        sections += DeepMapSectionContent(
                            key = "channels.${ch.id}",
                            title = "${ch.id} — ${ch.name}",
                            subtitle = "${ch.centers.first.displayName} <-> ${ch.centers.second.displayName} • ${ch.circuitGroup} / ${ch.subCircuit}",
                            chartBasis = "Gates ${ch.gates.first} & ${ch.gates.second} (${ch.userLine}).",
                            professionalBasis = "${ch.circuitGroup} Circuit (${ch.subCircuit}).",
                            userLanguage = CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine,
                            lifeScenes = listOf("Notice when ${ch.name} activates effortlessly: that is your reliable lifelong capacity rather than passing mood."),
                            embodiedExpression = CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine,
                            blindSpots = listOf(CHANNEL_MISUSES[ch.id] ?: "Using channel intensity without waiting for Inner Authority confirmation."),
                            stuckPatterns = listOf(CHANNEL_MISUSES[ch.id] ?: "Over-driving this channel under open-center pressure"),
                            stuckCauses = listOf("Forcing ${ch.name} into unchosen timing"),
                            commonBlocks = listOf("Treating reliable talent as obligation rather than gift"),
                            practices = listOf(CHANNEL_PRACTICES[ch.id] ?: "Observe one moment this week where ${ch.name} clicked cleanly after honoring '${chart.type.strategyShort}' vs when it strained."),
                        )
                    }
                }
            }
        }

        val followups = when (kind) {
            DeepMapKind.BODY -> listOf(
                "How do I sharpen my ${chart.authority.name} signal in noisy daily work?",
                "Which open center is currently pulling me off-center most often?",
                "What should my 15-minute daily reset look like when drained?",
            )
            DeepMapKind.TALENT -> listOf(
                "Which defined capability should become my signature deliverable right now?",
                "How does Profile ${chart.profile.code} ask me to balance preparation with public iteration?",
                "Why have I underestimated my most natural strength?",
            )
            DeepMapKind.WEALTH -> listOf(
                "How should I structure pricing and scope boundaries around my energy?",
                "Which collaborations amplify my value vs quietly bleed time?",
                "How do I package ${channelsText.ifEmpty { "my perspective" }} sustainably?",
            )
            DeepMapKind.RELATIONSHIP -> listOf(
                "What boundary protects both intimacy and my autonomy cleanly?",
                "How should I communicate my decision timing to partners?",
                "Where do open centers make me over-accommodate?",
            )
            DeepMapKind.MISSION -> listOf(
                "How does '${chart.incarnationCross.name}' show up concretely over the next 90 days?",
                "What separates healthy stretch from '${chart.type.notSelf}' misalignment?",
                "Which daily decisions compound my long-term cross?",
            )
            DeepMapKind.CHANNELS -> listOf(
                "How do my channels work together inside one real project?",
                "Which channel misuse is silently costing me energy this month?",
                "How can I validate a channel strength over 14 days?",
            )
        }

        return DeepMapPackage(
            kind = kind,
            overview = overview,
            sections = sections,
            followupQuestions = followups,
        )
    }

    fun buildThreeLayerCard(chart: CalculatedChart): ThreeLayerCardData {
        val primaryChannel = chart.definedChannels.firstOrNull()
        val firstOpen = chart.undefinedCenters.firstOrNull()
        val chartFact = buildString {
            append("${chart.type.name} (${chart.definition.name}), Authority: ${chart.authority.name}, Profile ${chart.profile.code}.")
            append(" Defined Centers (${chart.definedCenters.size}/9): ${chart.definedCenters.joinToString { it.displayName }.ifEmpty { "None" }}.")
            if (primaryChannel != null) {
                append(" Primary Channel: ${primaryChannel.id} ${primaryChannel.name}.")
            }
        }
        val possibleExperience = buildString {
            append("Life tends to click smoothly when you enter via '${chart.type.strategyShort}' and let ${chart.authority.name} verify timing.")
            if (firstOpen != null) {
                append(" Meanwhile, your open ${firstOpen.displayName} acts as a high-sensitivity antenna — sharp insight when calm, noisy urgency when crowded.")
            }
        }
        val realityVerification = "Notice over the next 7–14 days: track two similar commitments side by side — one chosen after your ${chart.authority.name} settled, and one accepted from social haste — and compare energy & results at Day 7."

        val pacingAudit = listOf(
            "Entrance check: Did I enter via '${chart.type.strategyShort}' or rush to relieve discomfort?",
            "Authority check: ${AUTHORITY_PRACTICES[chart.authority.id] ?: chart.authority.guidance}",
            if (!chart.definedCenters.contains(CenterId.HEART)) "Open Heart check: Am I discounting rates or promising extra labor just to appear reliable?" else "Heart check: Does my genuine willpower stand behind this commitment cleanly?",
            if (chart.undefinedCenters.contains(CenterId.SOLAR_PLEXUS)) "Open Solar Plexus check: Am I saying 'fine' to keep peace when something actually feels wrong?" else "Solar Plexus check: Have I slept on emotional highs and lows before confirming?",
        )

        val notSupported = listOf(
            "Does NOT restrict you to one job title or industry.",
            "Does NOT mean open centers are 'weaknesses' — they are perception antennas requiring boundary clarity.",
            "Does NOT excuse bypassing real-world craft, timing, or reciprocal agreements via type labels.",
            if (chart.input.uncertaintyMinutes > 0 || chart.chinaDstAdvisory) {
                "DOES flag birth-time sensitivity (±${chart.input.uncertaintyMinutes}m${if (chart.chinaDstAdvisory) " + China 1986–1991 DST notice" else ""}) — verify close gate/line shifts in Sensitivity Audit."
            } else {
                "Does NOT override lived somatic testing: geometry proposes hypotheses; life verifies them."
            },
        )

        return ThreeLayerCardData(
            chartFact = chartFact,
            possibleExperience = possibleExperience,
            realityVerification = realityVerification,
            authorityPacingAudit = pacingAudit,
            notSupportedHere = notSupported,
        )
    }

    fun buildQuestionLens(lens: QuestionLensKind, chart: CalculatedChart): QuestionLensReading {
        val definedSet = chart.definedCenters.toSet()
        val hasDirectThroat = chart.hasDirectMotorToThroat
        val premise = when (lens) {
            QuestionLensKind.COMPREHENSIVE -> "Five airtight operational lenses grounded directly in your ${chart.type.name} structure, ${chart.definition.name}, and ${chart.authority.name}."
            QuestionLensKind.WORK_DIRECTION -> "Evaluates stamina profile, voice/communication bridge (${if (definedSet.contains(CenterId.THROAT)) "Defined Throat" else "Open Throat"}), and optimal collaboration format."
            QuestionLensKind.ENTREPRENEURSHIP -> "Examines solo ignition vs responsive scaling, pricing/Ego boundaries, and sustainable creative cycle completion."
            QuestionLensKind.INTIMATE_RELATIONSHIPS -> "Maps emotional wave overlap, split-definition magnetism, and long-term boundaries without enmeshment."
        }

        val findings = when (lens) {
            QuestionLensKind.COMPREHENSIVE -> listOf(
                "Q1 Decision Anchor" to "${chart.authority.name}: ${AUTHORITY_PRACTICES[chart.authority.id] ?: chart.authority.guidance}",
                "Q2 Action Cadence" to "${chart.type.name} with ${chart.motorCenterCount}/4 Motors (${if (hasDirectThroat) "Direct Motor-to-Throat expression" else "Guided / Responsive pacing without solo Motor-to-Throat rush"}).",
                "Q3 Where Energy Leaks" to "Open ${chart.undefinedCenters.joinToString(", ") { it.displayName }.ifEmpty { "edges" }} amplify external haste until '${chart.type.notSelf}' appears.",
                "Q4 Deep Strength Pattern" to (chart.definedChannels.firstOrNull()?.let { "${it.id} ${it.name}: ${CHANNEL_EXPRESSIONS[it.id] ?: it.userLine}" } ?: "Contextual clarity across environments with all 9 centers reflective."),
                "Q5 Optimal Environment" to "Environment Variable (${chart.variables.environment.colorName}, ${chart.variables.environment.direction.name}): seek peers who respect ${chart.profile.code} cadence.",
            )
            QuestionLensKind.WORK_DIRECTION -> listOf(
                "Energy & Motor Base" to (if (definedSet.contains(CenterId.SACRAL)) "Consistent Sacral endurance for chosen, lit-up work — dangerous burnout if stuck on empty routine." else "Non-Sacral strategic/perceptive focus — thrive in bounded focused bursts with clean rest rather than 10-hour grind."),
                "Visibility & Throat Bridge" to (if (definedSet.contains(CenterId.THROAT)) "Steady natural voice channel — communication lands crisply when aligned with Strategy." else "Open Throat shines brightest when invited onto the right stage rather than fighting for airtime."),
                "Split Bridge Clues" to (if (chart.definition.componentCount >= 2) "${chart.definition.name} — notice which missing gates make certain team roles feel magnetic, while remembering you don't need teammates to think identically." else "${chart.definition.name} — self-contained inner workflow once direction clicks."),
            )
            QuestionLensKind.ENTREPRENEURSHIP -> listOf(
                "Offer Validation" to "Use Profile ${chart.profile.code}: let Line ${chart.profile.personalitySunLine} lead customer discovery before scaling heavy overhead.",
                "Pricing & Scope Boundaries" to (if (definedSet.contains(CenterId.HEART)) "Defined Will/Heart backs promises cleanly once Authority clears — watch over-committing pride." else "Open Heart thrives on written scope sheets & market benchmarks rather than improvising rates emotionally."),
                "Execution Partner Fit" to "Balance your ${chart.motorCenterCount} defined motor(s): pair strategic clarity with reliable cycle completion rather than solo heroics.",
            )
            QuestionLensKind.INTIMATE_RELATIONSHIPS -> listOf(
                "Emotional Weather" to (if (definedSet.contains(CenterId.SOLAR_PLEXUS)) "Share honestly when you are mid-wave rather than locking verdicts in extreme highs or lows." else "Distinguish amplified partner mood from your own steadiness before reacting or placating."),
                "Loyalty vs Holding On" to (if (definedSet.contains(CenterId.SPLEEN)) "Defined Spleen gives sharp immediate instinct on safety — avoid clinging intellectually past expiry." else "Open Spleen can stay in familiar discomfort too long; review objective facts calmly."),
                "Direction & Home Identity" to (if (definedSet.contains(CenterId.G)) "Defined G carries steady self-direction inside intimacy; allow partners room for their own curve." else "Open G feels different beside different people — verify that the dynamic lifts your clarity overall."),
            )
        }

        val experiment = "7-Day Hypothesis: Apply '${chart.type.strategyShort}' on every request inside '${lens.title}' and record whether '${chart.type.signature}' increases."
        val guardrails = buildThreeLayerCard(chart).notSupportedHere
        return QuestionLensReading(lens, premise, findings, experiment, guardrails)
    }

    fun buildTopicLensSummary(topic: TopicFocusKind, chart: CalculatedChart, constants: HdConstantsBundle): Pair<String, List<String>> {
        val hanging = hangingGateGroups(chart, constants)
        val channelsList = chart.definedChannels.map { "${it.id} ${it.name}: ${CHANNEL_EXPRESSIONS[it.id] ?: it.userLine}" }
        return when (topic) {
            TopicFocusKind.OVERVIEW -> "Whole-Chart Synthesis (${chart.type.name} • ${chart.profile.code})" to listOf(
                "Core Engine: ${chart.type.name}, ${chart.authority.name}, ${chart.definition.name}.",
                "Signature vs Not-Self: ${chart.type.signature} vs ${chart.type.notSelf}.",
                "Incarnation Cross: ${chart.incarnationCross.formatted}.",
                "Variables: ${chart.variables.code} (${chart.variables.determination.colorName} / ${chart.variables.environment.colorName} / ${chart.variables.motivation.colorName} / ${chart.variables.perspective.colorName}).",
            )
            TopicFocusKind.GROWTH -> "Inner Growth & Conditioning" to (hanging.openCenterContracts.take(4).ifEmpty { listOf("All 9 centers defined — growth focuses on noticing habitual channel rigidity and emotional/split-bridge blind spots.") })
            TopicFocusKind.CAREER -> "Career & Work Fit" to (channelsList.ifEmpty { listOf("Open channels thrive in advisory, diagnostic, curatorial, and environment-sensing roles aligned with ${chart.type.strategyShort}.") })
            TopicFocusKind.RELATIONSHIP -> "Connection & Bridges" to (
                hanging.crossIslandBridges.map { "Bridge Pull: $it" }.ifEmpty {
                    listOf("${chart.definition.name}: focus on explicit pacing transparency around ${chart.authority.name}.")
                }
            )
            TopicFocusKind.TALENT -> "Innate Strengths" to prioritizeTalentGates(chart).take(4).map { g ->
                val hl = GATE_TALENT_HIGHLIGHTS[g.gate]
                "Gate ${g.gate} (${g.name}): ${hl?.second ?: g.keyword}"
            }
            TopicFocusKind.DECISION -> "Decision & Pressure Audit" to buildThreeLayerCard(chart).authorityPacingAudit
            TopicFocusKind.EMOTION -> "Solar Plexus & Mood" to listOf(
                if (chart.definedCenters.contains(CenterId.SOLAR_PLEXUS)) "Defined Solar Plexus generates its own endogenous emotional wave — never finalize decisions at crest or trough."
                else "Open Solar Plexus picks up and magnifies emotional intensity around you; step into quiet solitude before deciding.",
                "Channels touching Emotion: ${chart.definedChannels.filter { it.centers.first == CenterId.SOLAR_PLEXUS || it.centers.second == CenterId.SOLAR_PLEXUS }.joinToString { "${it.id} ${it.name}" }.ifEmpty { "None (open Solar Plexus)" }}",
            )
            TopicFocusKind.INTUITION -> "Spleen & Somatic Instinct" to listOf(
                if (chart.definedCenters.contains(CenterId.SPLEEN)) "Defined Spleen gives quiet, one-time survival & health signals in the immediate now."
                else "Open Spleen reads ambient health/safety shifts effortlessly; build objective health routines instead of clinging from fear.",
                "Body Variables: Determination ${chart.variables.determination.colorName} (Tone ${chart.variables.determination.tone}).",
            )
            TopicFocusKind.VOICE -> "Throat & Expression" to listOf(
                if (chart.definedCenters.contains(CenterId.THROAT)) "Defined Throat expresses consistently through: ${chart.definedChannels.filter { it.centers.first == CenterId.THROAT || it.centers.second == CenterId.THROAT }.joinToString { "${it.id} ${it.name}" }}"
                else "Open Throat adapts voice seamlessly to listeners; wait for true recognition so speaking carries clean weight.",
            )
            TopicFocusKind.IDENTITY -> "G Center & Quarter" to listOf(
                if (chart.definedCenters.contains(CenterId.G)) "Defined G maintains an internal magnetic sense of identity & direction across environments."
                else "Open G becomes a sensitive chameleon reflecting place and people — prioritize uplifting surroundings first.",
                "Quarter of ${chart.incarnationCross.quarterName}: ${chart.incarnationCross.quarterTheme}",
            )
            TopicFocusKind.DRIVE -> "Action, Motors & Pacing" to listOf(
                "Active Motors (${chart.motorCenterCount}/4): ${chart.definedCenters.filter { it in listOf(CenterId.SACRAL, CenterId.HEART, CenterId.SOLAR_PLEXUS, CenterId.ROOT) }.joinToString { it.displayName }.ifEmpty { "None" }}",
                "Channel Circuitry Balance: Individual ${((chart.circuitryBalance.groups["individual"]?.ratio ?: 0.0) * 100).toInt()}% • Tribal ${((chart.circuitryBalance.groups["tribal"]?.ratio ?: 0.0) * 100).toInt()}% • Collective ${((chart.circuitryBalance.groups["collective"]?.ratio ?: 0.0) * 100).toInt()}%",
            )
            TopicFocusKind.SPIRIT -> "Life Meaning & Perspective" to listOf(
                "Cross: ${chart.incarnationCross.formatted}",
                "Motivation ${chart.variables.motivation.colorName} • Perspective ${chart.variables.perspective.colorName}",
                "Quarter of ${chart.incarnationCross.quarterName}: ${chart.incarnationCross.quarterTheme}",
            )
        }
    }

    fun buildBodyAndCareerReport(chart: CalculatedChart, constants: HdConstantsBundle): BodyAndCareerReport {
        val definedSet = chart.definedCenters.toSet()
        val hasSacral = definedSet.contains(CenterId.SACRAL)
        val workTitle = when (chart.type.id) {
            HumanDesignTypeId.GENERATOR -> "Responsive Builder — Energy Compounds in What Truly Lights You Up"
            HumanDesignTypeId.MANIFESTING_GENERATOR -> "Multi-Threaded Builder — Fast Iteration Guided by Real Gut Response"
            HumanDesignTypeId.PROJECTOR -> "System Guide & Strategist — High-Leverage Seeing Over Endurance"
            HumanDesignTypeId.MANIFESTOR -> "Autonomous Initiator — Sparking New Tracks With Clean Informing"
            HumanDesignTypeId.REFLECTOR -> "Environmental Barometer — Reading Organizational & Cultural Health"
        }
        val workBody = when {
            hasSacral -> "Your Sacral provides deep sustainable stamina on genuinely lit-up projects, while dropping dramatically on pure obligation. Protect clear sleep/shutdown cycles so momentum resets fresh each morning."
            else -> "Without consistent Sacral motor fuel, trying to out-grind Sacral peers for 10+ hours triggers quick fatigue. Excel through focused high-clarity sessions, systems design, timing, and clean decompression windows."
        }
        val env = "Look for settings matching your ${chart.variables.environment.colorName} environment (${chart.variables.environment.direction.name}) where your ${chart.profile.code} work rhythm is valued rather than micromanaged."

        val pitfalls = mutableListOf(
            "Replacing ${chart.authority.name} with external urgency or open-center social pressure.",
            if (!definedSet.contains(CenterId.HEART)) "Over-committing deliverables or under-pricing to win trust." else "Taking burdens onto pride rather than genuine willpower alignment.",
        )
        chart.definedChannels.take(2).forEach { ch ->
            CHANNEL_MISUSES[ch.id]?.let { pitfalls.add("${ch.id} Misuse: $it") }
        }

        val decompression = listOf(
            "Discharge absorbed open-center static with 15–30 minutes of quiet solo movement or lying horizontal before sleep.",
            if (!hasSacral) "Leave workspaces and stop heavy output slightly BEFORE exhaustion sets in." else "Spend leftover healthy Sacral energy physically before evening wind-down so sleep restores deeply.",
            "Keep one honest daily '${chart.type.signature}' vs '${chart.type.notSelf}' check-in note.",
        )

        val centerNotes = CenterId.entries.map { cid ->
            val meta = constants.centersMeta[cid]
            val isDef = definedSet.contains(cid)
            val note = if (isDef) {
                meta?.definedTheme ?: "Defined steady expression."
            } else {
                meta?.undefinedTheme ?: "Open receptive sensitivity."
            }
            Triple(cid, isDef, note)
        }

        return BodyAndCareerReport(
            workRhythmTitle = workTitle,
            workRhythmBody = workBody,
            idealEnvironment = env,
            careerPitfalls = pitfalls,
            bodyDecompression = decompression,
            centerMapNotes = centerNotes,
        )
    }

    fun buildTimingSynthesis(chart: CalculatedChart, transit: TransitOverlayResult): List<Pair<String, String>> {
        val natalDefined = chart.definedCenters.toSet()
        val electro = transit.channels.filter { it.kind == TransitChannelKind.ELECTROMAGNETIC }
        val comp = transit.channels.filter { it.kind == TransitChannelKind.COMPROMISE }
        val pure = transit.channels.filter { it.kind == TransitChannelKind.PURE_TRANSIT }

        val weatherDesc = if (transit.newlyDefinedCenters.isNotEmpty()) {
            "Today's transits temporarily define ${transit.newlyDefinedCenters.joinToString { it.displayName }} (shifting Type display from ${chart.type.name} to ${transit.mergedType.displayName}). Treat this borrowed capacity like weather — enjoy the scenery without mistaking temporary energy for permanent baseline."
        } else {
            "Current transits reinforce existing terrain without anchoring new defined centers — making this a cleaner window to move at your natal rhythm."
        }

        val channelsDesc = buildString {
            if (electro.isNotEmpty()) append("Electromagnetic Sparks: ${electro.joinToString { "${it.channel.id} ${it.channel.name}" }}. ")
            if (comp.isNotEmpty()) append("Transit Compromise Themes: ${comp.joinToString { "${it.channel.id} ${it.channel.name}" }}. ")
            if (pure.isNotEmpty()) append("Collective Background Weather: ${pure.joinToString { "${it.channel.id} ${it.channel.name}" }}.")
            if (isBlank()) append("No transient composite channels formed right now — subtle gate-level themes predominate.")
        }

        val decisionRule = "Your Decision Authority stays ${chart.authority.name}${if (transit.authorityChanged) " (though transient Solar Plexus/Emotional weather may make feelings feel louder today — double-check your pause!)" else ""}. ${AUTHORITY_PRACTICES[chart.authority.id] ?: ""}"

        val openPressured = transit.newlyDefinedCenters.filter { !natalDefined.contains(it) }
        val practice = if (openPressured.isNotEmpty()) {
            "Observe any sudden impulse in ${openPressured.joinToString { it.displayName }} over the next 48 hours as transient planetary atmosphere before making irreversible promises."
        } else {
            "Test small reversible steps in gates activated today (${transit.transitGates.take(5).joinToString(", ")}) and track clarity."
        }

        return listOf(
            "Current Planetary Atmosphere" to weatherDesc,
            "Active Transit Bridges" to channelsDesc,
            "Decision Window Discipline" to decisionRule,
            "Stage Practice" to practice,
        )
    }

    fun buildCompositeSynthesis(composite: CompositeChartResult): List<Pair<String, String>> {
        val p1 = composite.primaryChart
        val p2 = composite.secondaryChart
        val sameType = p1.type.id == p2.type.id
        val sameAuth = p1.authority.id == p2.authority.id

        val skeleton = "Composite Center Split ${composite.centerRatioLabel} (${composite.compositeDefinition.displayName}): ${composite.centerRatioSummary} " +
            if (sameAuth) "Both decide through ${p1.authority.name}, making shared pacing intuitive."
            else "${p1.input.name} decides via ${p1.authority.name} while ${p2.input.name} uses ${p2.authority.name} — pacing differences reflect design mechanics, not lack of care."

        val resonance = buildString {
            append("${composite.electromagneticCount} Electromagnetic spark(s) + ${composite.companionshipCount} Companionship channel(s). ")
            val electroList = composite.channels.filter { it.kind == CompositeChannelKind.ELECTROMAGNETIC }
            if (electroList.isNotEmpty()) {
                append("Magnetic attraction concentrates in: ${electroList.joinToString { "${it.channel.id} ${it.channel.name}" }}.")
            } else {
                append("Connection relies more on shared Companionship or peaceful spaciousness than dramatic magnetic friction.")
            }
        }

        val friction = buildString {
            append("${composite.compromiseCount} Compromise + ${composite.dominanceCount} Dominance channel(s). ")
            val compList = composite.channels.filter { it.kind == CompositeChannelKind.COMPROMISE }
            if (compList.isNotEmpty()) {
                append("Watch Compromise expectations around ${compList.joinToString { "${it.channel.id} ${it.channel.name} (${it.carrierLabel})" }}: respect boundaries instead of demanding identical output.")
            } else {
                append("Minimal structural Compromise friction — check open centers and timing expectations gently.")
            }
        }

        val ritual = if (!sameType) {
            "Practice honoring different entry doors: let ${p1.input.name} enter via '${p1.type.strategyShort}' and ${p2.input.name} via '${p2.type.strategyShort}' without forcing identical starts."
        } else {
            "Preserve intentional decompression blocks when open centers sit near zero (${composite.centerRatioLabel}) so mutual magnetism stays fresh."
        }

        return listOf(
            "Relationship Skeleton" to skeleton,
            "Resonance & Chemistry" to resonance,
            "Friction & Compromise Edges" to friction,
            "30-Day Shared Practice" to ritual,
        )
    }

    fun exportReadingBookletMarkdown(
        chart: CalculatedChart,
        sensitivity: SensitivityReport?,
        constants: HdConstantsBundle,
    ): String = buildString {
        appendLine("# Human Design Living Reading — ${chart.input.name}")
        appendLine()
        appendLine("- **Birth Input**: ${chart.input.birthDate} ${chart.input.birthTime} (${chart.input.timezoneId}, ±${chart.uncertaintyMinutesLabel()})")
        appendLine("- **Node Mode**: ${chart.input.nodeMode.displayLabel} • **Solar Arc Error**: ${"%.5f".format(chart.solarArcErrorDeg)}°")
        appendLine("- **Type / Strategy**: ${chart.type.name} — ${chart.type.strategyShort}")
        appendLine("- **Inner Authority**: ${chart.authority.name}")
        appendLine("- **Definition & Profile**: ${chart.definition.name} • Profile ${chart.profile.code} (${chart.profile.name})")
        appendLine("- **Incarnation Cross**: ${chart.incarnationCross.formatted}")
        appendLine("- **Variables**: ${chart.variables.code}")
        appendLine()
        appendLine("## First Know These Three Things")
        firstKnowThreeThings(chart).forEach { thing ->
            appendLine("### ${thing.number}. ${thing.title} (${thing.badge})")
            appendLine(thing.body)
            appendLine("> Check: ${thing.verificationHook}")
            appendLine()
        }
        appendLine("## Defined Channels (${chart.definedChannels.size})")
        if (chart.definedChannels.isEmpty()) {
            appendLine("- No fixed complete channels; open reflective configuration.")
        } else {
            chart.definedChannels.forEach { ch ->
                appendLine("- **${ch.id} ${ch.name}** (${ch.centers.first.displayName} <-> ${ch.centers.second.displayName}): ${CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine}")
            }
        }
        appendLine()
        val threeLayer = buildThreeLayerCard(chart)
        appendLine("## 3-Layer Verification & Guardrails")
        appendLine("- **Chart Fact**: ${threeLayer.chartFact}")
        appendLine("- **Possible Experience**: ${threeLayer.possibleExperience}")
        appendLine("- **Reality Verification**: ${threeLayer.realityVerification}")
        appendLine()
        if (sensitivity != null) {
            appendLine("## Sensitivity Check (±${sensitivity.windowMinutes} min)")
            appendLine("- Earlier (${sensitivity.earlierTimeLabel}): ${sensitivity.earlierSummary}")
            appendLine("- Later (${sensitivity.laterTimeLabel}): ${sensitivity.laterSummary}")
            appendLine("- **Verdict**: ${if (sensitivity.stable) "Stable across core mechanics" else "Boundary sensitivity detected: ${sensitivity.changedFields.joinToString()}"}")
        }
        appendLine()
        appendLine("## 6 Deep Maps Summary")
        DeepMapKind.entries.forEach { kind ->
            val pkg = buildDeepMap(kind, chart, constants)
            appendLine("### ${kind.title}")
            appendLine(pkg.overview)
            pkg.sections.firstOrNull()?.let { sec ->
                appendLine("- **Core Insight**: ${sec.userLanguage}")
                sec.practices.firstOrNull()?.let { appendLine("- **Practice**: $it") }
            }
            appendLine()
        }
    }

    private fun CalculatedChart.uncertaintyMinutesLabel(): String = "${input.uncertaintyMinutes}m uncertainty"

    private fun prioritizeTalentGates(chart: CalculatedChart): List<ActivatedGateSummary> {
        val priorityOrder = listOf(2, 14, 63, 64, 5, 35, 13, 17, 27, 28, 29, 34, 60, 61)
        val crossGates = listOf(
            chart.incarnationCross.personalitySunGate,
            chart.incarnationCross.personalityEarthGate,
            chart.incarnationCross.designSunGate,
            chart.incarnationCross.designEarthGate,
        )
        val byGate = chart.gateMap
        val result = mutableListOf<ActivatedGateSummary>()
        for (g in (crossGates + priorityOrder)) {
            val found = byGate[g]
            if (found != null && !result.contains(found)) result.add(found)
        }
        chart.activatedGates.forEach { if (!result.contains(it)) result.add(it) }
        return result
    }
}
