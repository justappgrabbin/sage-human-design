package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BirthInput
import com.example.engine.BodyGraphAnalyzer
import com.example.engine.CenterId
import com.example.engine.CompositeAnalyzer
import com.example.engine.CyclesCalculator
import com.example.engine.DefinitionId
import com.example.engine.EphemerisEngine
import com.example.engine.HdAssetLoader
import com.example.engine.HumanDesignTypeId
import com.example.engine.InnerAuthorityId
import com.example.engine.PlanetaryActivation
import com.example.engine.PlanetBody
import com.example.engine.ReadingContentEngine
import com.example.engine.SensitivityAnalyzer
import com.example.engine.ZodiacFrame
import com.example.ui.viewmodel.DeepMapKind
import com.example.ui.viewmodel.QuestionLensKind
import com.example.ui.viewmodel.TopicFocusKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HumanDesignEngineTest {

    private val ctx: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun mandalaAndDesignSolarArcBoundaryParity() {
        val g41 = BodyGraphAnalyzer.longitudeToGateSubstructure(302.0, ctx)
        assertEquals(41, g41.gate)
        assertEquals(1, g41.line)

        val g60 = BodyGraphAnalyzer.longitudeToGateSubstructure(301.999, ctx)
        assertEquals(60, g60.gate)
        assertEquals(6, g60.line)

        val g25Before0 = BodyGraphAnalyzer.longitudeToGateSubstructure(359.9, ctx)
        val g25After0 = BodyGraphAnalyzer.longitudeToGateSubstructure(0.1, ctx)
        assertEquals(25, g25Before0.gate)
        assertEquals(25, g25After0.gate)

        assertEquals(1.0, EphemerisEngine.signedAngleDiff(0.5, 359.5), 1e-9)
        assertEquals(-1.0, EphemerisEngine.signedAngleDiff(359.5, 0.5), 1e-9)

        val janJd = EphemerisEngine.julianDayUt(2020, 1, 5, 12, 0, 0, 0)
        val janSun = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, janJd, context = ctx)
        val janDesign = EphemerisEngine.solveDesignJulianDay(janJd, janSun, ctx)
        assertTrue(abs(janDesign.errorDeg) < 1e-6)

        val julJd = EphemerisEngine.julianDayUt(2020, 7, 5, 12, 0, 0, 0)
        val julSun = EphemerisEngine.bodyLongitudeDeg(PlanetBody.SUN, julJd, context = ctx)
        val julDesign = EphemerisEngine.solveDesignJulianDay(julJd, julSun, ctx)
        assertTrue(abs(julDesign.errorDeg) < 1e-6)
    }

    @Test
    fun goldenFixturesFromAllThreeEngineReposMatch() {
        // 1. explicit-offset-shanghai (1988-10-09 20:30 +08:00)
        val c1 = BodyGraphAnalyzer.calculateChart(
            BirthInput("Shanghai Sample", "1988-10-09", "20:30", "Asia/Shanghai", 480),
            ctx
        )
        assertEquals(HumanDesignTypeId.PROJECTOR, c1.type.id)
        assertEquals(InnerAuthorityId.EGO_PROJECTED, c1.authority.id)
        assertEquals("2/4", c1.profile.code)
        assertEquals(DefinitionId.SINGLE, c1.definition.id)
        assertEquals(listOf("25-51"), c1.definedChannels.map { it.id })
        assertEquals("57.2", c1.personalityActivations.first { it.body == PlanetBody.SUN }.gateLine)
        assertEquals("53.4", c1.designActivations.first { it.body == PlanetBody.SUN }.gateLine)

        // 2. explicit-offset-new-york (1992-01-03 06:15 -05:00)
        val c2 = BodyGraphAnalyzer.calculateChart(
            BirthInput("New York Sample", "1992-01-03", "06:15", "America/New_York", -300),
            ctx
        )
        assertEquals(HumanDesignTypeId.GENERATOR, c2.type.id)
        assertEquals(InnerAuthorityId.SACRAL, c2.authority.id)
        assertEquals("4/6", c2.profile.code)
        assertEquals(DefinitionId.SINGLE, c2.definition.id)
        assertEquals(listOf("32-54", "34-57"), c2.definedChannels.map { it.id }.sorted())
        assertEquals("38.4", c2.personalityActivations.first { it.body == PlanetBody.SUN }.gateLine)
        assertEquals("48.6", c2.designActivations.first { it.body == PlanetBody.SUN }.gateLine)

        // 3. timezone-name-london (2001-06-21 14:45 Europe/London BST)
        val c3 = BodyGraphAnalyzer.calculateChart(
            BirthInput("London BST", "2001-06-21", "14:45", "Europe/London", 60),
            ctx
        )
        assertEquals(HumanDesignTypeId.GENERATOR, c3.type.id)
        assertEquals(InnerAuthorityId.EMOTIONAL, c3.authority.id)
        assertEquals("3/5", c3.profile.code)
        assertEquals(DefinitionId.SPLIT, c3.definition.id)
        assertEquals(listOf("19-49", "5-15"), c3.definedChannels.map { it.id }.sorted())

        // 4. timezone-name-tokyo (1977-12-01 23:59 Asia/Tokyo)
        val c4 = BodyGraphAnalyzer.calculateChart(
            BirthInput("Tokyo", "1977-12-01", "23:59", "Asia/Tokyo", 540),
            ctx
        )
        // 5-15 (Sacral<->G) + 7-31 (G<->Throat) connects Sacral to Throat => Manifesting Generator
        assertEquals(HumanDesignTypeId.MANIFESTING_GENERATOR, c4.type.id)
        assertEquals(InnerAuthorityId.EMOTIONAL, c4.authority.id)
        assertEquals("4/6", c4.profile.code)
        assertEquals(DefinitionId.SPLIT, c4.definition.id)
        assertEquals(listOf("10-57", "16-48", "37-40", "5-15", "7-31"), c4.definedChannels.map { it.id }.sorted())

        // 5. assumed-utc-naive (1999-03-14 08:05 UTC)
        val c5 = BodyGraphAnalyzer.calculateChart(
            BirthInput("UTC Sample", "1999-03-14", "08:05", "UTC", 0),
            ctx
        )
        assertEquals(HumanDesignTypeId.MANIFESTING_GENERATOR, c5.type.id)
        assertEquals(InnerAuthorityId.EMOTIONAL, c5.authority.id)
        assertEquals("1/3", c5.profile.code)
        assertEquals(listOf("12-22", "19-49", "3-60"), c5.definedChannels.map { it.id }.sorted())

        // 6. human-design-reader Regression Sample (1990-06-15 14:30 -05:00)
        val c6 = BodyGraphAnalyzer.calculateChart(
            BirthInput("Reader Regression", "1990-06-15", "14:30", "UTC-05:00", -300),
            ctx
        )
        assertEquals(HumanDesignTypeId.MANIFESTOR, c6.type.id)
        assertEquals(InnerAuthorityId.EMOTIONAL, c6.authority.id)
        assertEquals(listOf("12-22", "13-33"), c6.definedChannels.map { it.id }.sorted())
        assertEquals(9, c6.definedCenters.size + c6.undefinedCenters.size)

        // 7. China DST advisory check (1990-05-15 14:30 Asia/Shanghai)
        val c7 = BodyGraphAnalyzer.calculateChart(
            BirthInput("China DST Case", "1990-05-15", "14:30", "Asia/Shanghai", 480),
            ctx
        )
        assertTrue(c7.chinaDstAdvisory)
        assertEquals(23, c7.personalityActivations.first { it.body == PlanetBody.SUN }.gate)
    }

    @Test
    fun graphLogicDistinguishesReflectorSplitGeneratorMgAndEgoAuthorities() {
        fun dummy(overrides: Map<PlanetBody, Pair<Int, Int>>): List<PlanetaryActivation> =
            PlanetBody.entries.map { b ->
                val (g, l) = overrides[b] ?: (41 to 1)
                PlanetaryActivation(b, 302.0, false, CenterId.ROOT, g, l, 1, 2, 1)
            }

        val input = BirthInput("Graph Test", "1995-01-01", "12:00", "UTC", 0)
        val ref = BodyGraphAnalyzer.analyzeFromActivations(
            input, "1995-01-01T12:00:00Z", "1994-10-05T12:00:00Z", 2449719.0, 2449630.0, 0.0, 0.0,
            dummy(mapOf(PlanetBody.SUN to (1 to 4), PlanetBody.EARTH to (2 to 4))),
            dummy(mapOf(PlanetBody.SUN to (41 to 1), PlanetBody.EARTH to (31 to 1))),
            ctx
        )
        assertEquals(HumanDesignTypeId.REFLECTOR, ref.type.id)
        assertEquals(InnerAuthorityId.LUNAR, ref.authority.id)
        assertEquals("4/1", ref.profile.code)

        val splitGen = BodyGraphAnalyzer.analyzeFromActivations(
            input, "1995-01-01T12:00:00Z", "1994-10-05T12:00:00Z", 2449719.0, 2449630.0, 0.0, 0.0,
            dummy(mapOf(PlanetBody.SUN to (6 to 3), PlanetBody.EARTH to (59 to 3))),
            dummy(mapOf(PlanetBody.SUN to (62 to 5), PlanetBody.EARTH to (17 to 5))),
            ctx
        )
        assertEquals(DefinitionId.SPLIT, splitGen.definition.id)
        assertEquals(HumanDesignTypeId.GENERATOR, splitGen.type.id)
        assertEquals(InnerAuthorityId.EMOTIONAL, splitGen.authority.id)

        val mg = BodyGraphAnalyzer.analyzeFromActivations(
            input, "1995-01-01T12:00:00Z", "1994-10-05T12:00:00Z", 2449719.0, 2449630.0, 0.0, 0.0,
            dummy(mapOf(PlanetBody.SUN to (2 to 1), PlanetBody.EARTH to (14 to 1))),
            dummy(mapOf(PlanetBody.SUN to (8 to 3), PlanetBody.EARTH to (1 to 3))),
            ctx
        )
        assertEquals(HumanDesignTypeId.MANIFESTING_GENERATOR, mg.type.id)
        assertEquals(InnerAuthorityId.SACRAL, mg.authority.id)
    }

    @Test
    fun sensitivityCyclesAndCompositeWorkEndToEnd() {
        val chartA = BodyGraphAnalyzer.calculateChart(
            BirthInput("Alex", "1990-06-15", "14:30", "America/New_York", -240, uncertaintyMinutes = 30),
            ctx
        )
        val chartB = BodyGraphAnalyzer.calculateChart(
            BirthInput("Jamie", "1988-10-09", "20:30", "Asia/Shanghai", 480),
            ctx
        )

        val sens = SensitivityAnalyzer.analyzeSensitivity(chartA, ctx)
        assertTrue(sens.checked)
        assertEquals(30, sens.windowMinutes)

        val returns = CyclesCalculator.calculateLifeReturns(chartB, 2026, ctx)
        assertFalse(returns.solarReturn.passes.isEmpty())
        assertTrue(returns.saturnReturn1.passes.isNotEmpty())
        assertTrue(returns.chironReturn.passes.isNotEmpty())

        val transit = CyclesCalculator.calculateTransitOverlay(chartA, Instant.parse("2026-04-23T10:00:00Z"), ctx)
        assertEquals(13, transit.transitActivations.size)
        assertTrue(transit.mergedDefinedCenters.size >= chartA.definedCenters.size)

        val composite = CompositeAnalyzer.analyzeComposite(chartA, chartB, ctx)
        assertTrue(composite.compositeDefinedCenters.isNotEmpty())
        assertTrue(composite.centerRatioLabel.contains("-"))
    }

    @Test
    fun bodyGraphSvgGeometryAndReadingContentEngineAreComplete() {
        val constants = HdAssetLoader.constants(ctx)
        val template = HdAssetLoader.bodyGraphTemplate(ctx)
        assertEquals(64, template.gateBadges.size)
        assertEquals(9, CenterId.entries.count { template.centerPaths[it.svgKey]?.isNotBlank() == true })
        assertTrue(template.gatePaths.size >= 64)

        val chart = BodyGraphAnalyzer.calculateChart(
            BirthInput("Synthesis Sample", "1992-01-03", "06:15", "America/New_York", -300, uncertaintyMinutes = 30),
            ctx
        )
        val three = ReadingContentEngine.firstKnowThreeThings(chart)
        assertEquals(3, three.size)

        DeepMapKind.entries.forEach { kind ->
            val pkg = ReadingContentEngine.buildDeepMap(kind, chart, constants)
            assertTrue(pkg.overview.isNotBlank())
            assertTrue(pkg.sections.isNotEmpty())
            assertEquals(3, pkg.followupQuestions.size)
        }

        val threeLayer = ReadingContentEngine.buildThreeLayerCard(chart)
        assertTrue(threeLayer.chartFact.isNotBlank())
        assertTrue(threeLayer.authorityPacingAudit.isNotEmpty())

        QuestionLensKind.entries.forEach { lens ->
            val q = ReadingContentEngine.buildQuestionLens(lens, chart)
            assertTrue(q.findings.isNotEmpty())
        }

        TopicFocusKind.entries.forEach { topic ->
            val (_, bullets) = ReadingContentEngine.buildTopicLensSummary(topic, chart, constants)
            assertTrue(bullets.isNotEmpty())
        }

        val booklet = ReadingContentEngine.exportReadingBookletMarkdown(chart, SensitivityAnalyzer.analyzeSensitivity(chart, ctx), constants)
        assertTrue(booklet.contains("## First Know These Three Things"))
        assertTrue(booklet.contains("## 6 Deep Maps Summary"))
    }

    @Test
    fun multiFrameDraconicFaganProgressionsBooleanAstrologyAndLabCalibrationWork() {
        val j2000Ayanamsa = EphemerisEngine.ayanamsaFaganBradleyDeg(2451545.0)
        assertEquals(24.7366, j2000Ayanamsa, 0.05)

        val input = BirthInput("MultiFrame Sample", "1990-06-15", "14:30", "America/New_York", -240)
        val trop = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.TROPICAL, ctx)
        val dracMean = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.DRACONIC_MEAN, ctx)
        val dracTrue = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.DRACONIC_TRUE, ctx)
        val sidFagan = BodyGraphAnalyzer.calculateChartInFrame(input, ZodiacFrame.SIDEREAL_FAGAN, ctx)

        listOf(trop, dracMean, dracTrue, sidFagan).forEach { c ->
            assertTrue(abs(c.solarArcErrorDeg) < 1e-6)
            assertEquals(13, c.personalityActivations.size)
            assertEquals(13, c.designActivations.size)
        }

        val dracTrueNode = dracTrue.personalityActivations.first { it.body == PlanetBody.NORTH_NODE }
        assertEquals(0.0, dracTrueNode.lonDeg, 1e-6)
        assertEquals(25, dracTrueNode.gate)

        val dracMeanNode = dracMean.personalityActivations.first { it.body == PlanetBody.NORTH_NODE }
        assertTrue(abs(dracMeanNode.lonDeg) < 2.5 || abs(dracMeanNode.lonDeg - 360.0) < 2.5)

        val dracMeanStrict = BodyGraphAnalyzer.calculateChartInFrame(
            input.copy(nodeMode = com.example.firebase.NodeCalculationMode.MEAN),
            ZodiacFrame.DRACONIC_MEAN,
            ctx,
        )
        val dracMeanStrictNode = dracMeanStrict.personalityActivations.first { it.body == PlanetBody.NORTH_NODE }
        assertEquals(0.0, dracMeanStrictNode.lonDeg, 1e-6)
        assertEquals(25, dracMeanStrictNode.gate)

        val sidSun = sidFagan.personalityActivations.first { it.body == PlanetBody.SUN }
        val tropSun = trop.personalityActivations.first { it.body == PlanetBody.SUN }
        val deltaSun = ((tropSun.lonDeg - sidSun.lonDeg) + 360.0) % 360.0
        assertEquals(EphemerisEngine.ayanamsaFaganBradleyDeg(trop.birthJdUt), deltaSun, 0.05)

        val progTrop = CyclesCalculator.calculateSecondaryProgression(
            trop,
            Instant.parse("2020-06-15T14:30:00Z"),
            ZodiacFrame.TROPICAL,
            ctx,
        )
        val progSunDelta = ((progTrop.progressedChart.personalityActivations.first { it.body == PlanetBody.SUN }.lonDeg - tropSun.lonDeg) + 360.0) % 360.0
        assertEquals(30.0, progSunDelta, 4.0)
        assertEquals(13, progTrop.progressedChart.designActivations.size)

        val progFagan = CyclesCalculator.calculateSecondaryProgression(
            sidFagan,
            Instant.parse("2020-06-15T14:30:00Z"),
            ZodiacFrame.SIDEREAL_FAGAN,
            ctx,
        )
        assertEquals(ZodiacFrame.SIDEREAL_FAGAN, progFagan.zodiacFrame)

        assertEquals(64, com.example.engine.AstrologyTranslationEngine.GATE_BINARY.size)
        assertEquals(64, com.example.engine.AstrologyTranslationEngine.GATE_BINARY.values.distinct().size)
        val b1 = com.example.engine.AstrologyTranslationEngine.booleanInfoForGate(1)
        assertEquals("111111", b1.binaryBottomToTop)
        assertEquals(2, b1.complementGate)
        val diff1to2 = com.example.engine.AstrologyTranslationEngine.compareGatesBoolean(1, 2, ZodiacFrame.DRACONIC_MEAN)
        assertEquals(6, diff1to2.hammingDistance)
        assertEquals("111111", diff1to2.xorMask)

        val astroSun = com.example.engine.AstrologyTranslationEngine.astrologyPlacementInfo(PlanetBody.SUN, 130.0) // ~10 Leo
        assertEquals("Leo", astroSun.signName)
        assertEquals("Fire", astroSun.element)
        assertEquals("Fixed", astroSun.modality)
        assertEquals("Domicile (Rulership)", astroSun.dignity)

        val claims = listOf(
            com.example.firebase.ClaimTrial(
                id = "c1",
                chartId = "chart1",
                frameCategory = com.example.firebase.LabFrameCategory.DRACONIC_MEAN,
                claimStatement = "Test 1",
                observableCriterion = "Obs 1",
                confidencePct = 80,
                status = com.example.firebase.ClaimOutcomeStatus.CONFIRMED,
                evidenceNotes = "Yes",
                createdAtMs = 1L,
                resolvedAtMs = 2L,
            ),
            com.example.firebase.ClaimTrial(
                id = "c2",
                chartId = "chart1",
                frameCategory = com.example.firebase.LabFrameCategory.SIDEREAL_FAGAN,
                claimStatement = "Test 2",
                observableCriterion = "Obs 2",
                confidencePct = 60,
                status = com.example.firebase.ClaimOutcomeStatus.FALSIFIED,
                evidenceNotes = "No",
                createdAtMs = 3L,
                resolvedAtMs = 4L,
            ),
        )
        val summary = com.example.firebase.StudyLibraryStore.computeCalibration(claims)
        assertEquals(2, summary.totalClaims)
        assertEquals(2, summary.resolvedClaims)
        assertEquals(50, summary.overallAccuracyPct)
        assertEquals(70, summary.avgConfidenceResolvedPct)
    }

    @Test
    fun themesAndResonanceNetworkScoringWorkEndToEnd() {
        val presetLabels = com.example.ui.theme.AppThemePreset.entries.map { it.label }
        assertEquals(listOf("Celestial", "Venom", "Siren", "Prime", "Echo"), presetLabels)
        assertTrue(com.example.ui.theme.AppThemePreset.entries.all { it.isDark })
        assertEquals(
            com.example.ui.theme.AppThemePreset.CELESTIAL,
            com.example.ui.theme.AppThemePreset.load(ctx),
        )

        val alexInput = BirthInput("Alex", "1990-06-15", "14:30", "America/New_York", -240)
        val jamieInput = BirthInput("Jamie", "1988-10-09", "20:30", "Asia/Shanghai", 480)
        val alexFrames = ZodiacFrame.entries.associateWith { BodyGraphAnalyzer.calculateChartInFrame(alexInput, it, ctx) }
        val jamieFrames = ZodiacFrame.entries.associateWith { BodyGraphAnalyzer.calculateChartInFrame(jamieInput, it, ctx) }

        val selfBeacon = com.example.engine.ResonanceEngine.beaconFromCharts(
            userId = "u1",
            displayName = "Alex",
            tropicalChart = alexFrames.getValue(ZodiacFrame.TROPICAL),
            allFrameCharts = alexFrames,
            locationCity = "New York, NY",
            goalsAndDreams = "Build empirical Human Design software and research Magic Squares",
            energeticOffering = "Manifestor initiation and architecture strategy",
            seekingSupport = "Grounded Generator consistency and intuitive editing",
        )
        val candBeacon = com.example.engine.ResonanceEngine.beaconFromCharts(
            userId = "u2",
            displayName = "Jamie",
            tropicalChart = jamieFrames.getValue(ZodiacFrame.TROPICAL),
            allFrameCharts = jamieFrames,
            locationCity = "New York, NY",
            goalsAndDreams = "Refine intuitive coaching and co-create software architecture",
            energeticOffering = "Intuitive editing, splenal clarity, and Generator feedback",
            seekingSupport = "Strategy initiation and structured design research",
        )

        val match = com.example.engine.ResonanceEngine.scoreMatch(selfBeacon, candBeacon, isLocalCircle = true, context = ctx)
        assertTrue(match.totalScore in 1..99)
        assertEquals(100, match.locationScore)
        assertTrue(match.goalPotentialScore > 30)
        assertTrue(match.suggestedExchange.contains("New York"))
        assertTrue(com.example.engine.ResonanceEngine.lineThemeFor(4).contains("Opportunist"))
    }
}
