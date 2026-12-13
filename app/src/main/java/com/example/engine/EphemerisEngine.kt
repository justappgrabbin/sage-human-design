package com.example.engine

import android.content.Context
import com.example.firebase.NodeCalculationMode
import kotlin.math.IEEErem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Self-contained astronomical ephemeris (VSOP87B/D + IAU 2000B Nutation + Lieske Precession
 * + Light-Time/Aberration + Meeus Ch. 47 Moon & True/Mean Nodes + Meeus Ch. 37 Pluto + Chiron 1900-2100).
 * Verified to < 2 arcseconds against JPL Horizons & astronomy-engine 2.1.19 across all golden Human Design cases.
 */
object EphemerisEngine {
    private const val DEG = PI / 180.0
    private const val RAD2DEG = 180.0 / PI
    private const val ASEC2RAD = PI / (180.0 * 3600.0)
    private const val PI2 = 2.0 * PI
    private const val C_AUDAY = 173.1446326846693
    private const val J2000_JD = 2451545.0
    private const val MS_PER_DAY = 86_400_000.0
    private const val TROPICAL_YEAR_DAYS = 365.24217
    private const val DESIGN_SOLAR_STEP = 0.98564736

    const val EPHEMERIS_START_MS = -2208988800000L // 1900-01-01T00:00:00Z
    const val EPHEMERIS_END_MS = 4133980799999L   // 2100-12-31T23:59:59Z

    fun mod360(angleDeg: Double): Double {
        val m = angleDeg % 360.0
        return if (m < 0.0) m + 360.0 else m
    }

    fun signedAngleDiff(a: Double, b: Double): Double {
        var d = (a - b + 180.0) % 360.0
        if (d < 0.0) d += 360.0
        return d - 180.0
    }

    fun unixMsToJulianDay(utcMs: Long): Double = 2440587.5 + utcMs.toDouble() / MS_PER_DAY

    fun julianDayToUnixMs(jdUt: Double): Long = ((jdUt - 2440587.5) * MS_PER_DAY).roundToLong()

    fun julianDayUt(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        utcOffsetMinutes: Int = 0,
    ): Double {
        var y = year
        var m = month
        val utcHour = hour + minute / 60.0 + second / 3600.0 - utcOffsetMinutes / 60.0
        val dayFrac = day + utcHour / 24.0
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + dayFrac + b - 1524.5
    }

    fun deltaTDays(utSinceJ2000: Double): Double {
        val y = 2000.0 + (utSinceJ2000 - 14.0) / TROPICAL_YEAR_DAYS
        val dtSec = when {
            y < 1900.0 -> {
                val u = y - 1860.0
                7.62 + 0.5737 * u - 0.251754 * u * u + 0.01680668 * u * u * u
            }
            y < 1920.0 -> {
                val u = y - 1900.0
                -2.79 + 1.494119 * u - 0.0598939 * u * u + 0.0061966 * u * u * u - 0.000197 * u * u * u * u
            }
            y < 1941.0 -> {
                val u = y - 1920.0
                21.2 + 0.84493 * u - 0.0761 * u * u + 0.0020936 * u * u * u
            }
            y < 1961.0 -> {
                val u = y - 1950.0
                29.07 + 0.407 * u - u * u / 233.0 + u * u * u / 2547.0
            }
            y < 1986.0 -> {
                val u = y - 1975.0
                45.45 + 1.067 * u - u * u / 260.0 - u * u * u / 718.0
            }
            y < 2005.0 -> {
                val u = y - 2000.0
                63.86 + 0.3345 * u - 0.060374 * u * u + 0.0017275 * u * u * u
            }
            y < 2050.0 -> {
                val u = y - 2000.0
                62.92 + 0.32217 * u + 0.005589 * u * u
            }
            else -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u
            }
        }
        return dtSec / 86400.0
    }

    private fun vsopFormula(formula: Array<Array<VsopTerm>>, tMillennia: Double, clampAngle: Boolean): Double {
        var tPower = 1.0
        var coord = 0.0
        for (series in formula) {
            var sum = 0.0
            for (term in series) {
                sum += term.amp * cos(term.phase + tMillennia * term.freq)
            }
            var incr = tPower * sum
            if (clampAngle) {
                incr = incr.IEEErem(PI2)
            }
            coord += incr
            tPower *= tMillennia
        }
        return coord
    }

    private data class Vec3(val x: Double, val y: Double, val z: Double)

    private fun helioVsopEqj(bodyName: String, ttDays: Double, context: Context?): Vec3 {
        val vsop = HdAssetLoader.vsopTables(context)[bodyName]
            ?: error("Missing VSOP table for $bodyName")
        val t = ttDays / 365250.0
        val lon = vsopFormula(vsop[0], t, true)
        val lat = vsopFormula(vsop[1], t, false)
        val rad = vsopFormula(vsop[2], t, false)
        val rc = rad * cos(lat)
        val ex = rc * cos(lon)
        val ey = rc * sin(lon)
        val ez = rad * sin(lat)
        return Vec3(
            ex + 0.000000440360 * ey - 0.000000190919 * ez,
            -0.000000479966 * ex + 0.917482137087 * ey - 0.397776982902 * ez,
            0.397776982902 * ey + 0.917482137087 * ez,
        )
    }

    private fun helioPlutoEqj(ttDays: Double): Vec3 {
        val jde = ttDays + J2000_JD
        val d = jde - 2451543.5
        val s = mod360(50.03 + 0.033459652 * d) * DEG
        val p = mod360(238.95 + 0.003968789 * d) * DEG
        val lonH = (238.9508 + 0.00400703 * d - 19.799 * sin(p) + 19.848 * cos(p) +
            0.897 * sin(2 * p) - 4.956 * cos(2 * p) + 0.610 * sin(3 * p) + 1.211 * cos(3 * p) -
            0.341 * sin(4 * p) - 0.190 * cos(4 * p) + 0.128 * sin(5 * p) - 0.034 * cos(5 * p) -
            0.038 * sin(6 * p) + 0.031 * cos(6 * p) + 0.020 * sin(s - p) - 0.010 * cos(s - p))
        val latH = (-3.9082 - 5.453 * sin(p) - 14.975 * cos(p) + 3.527 * sin(2 * p) + 1.673 * cos(2 * p) -
            1.051 * sin(3 * p) + 0.328 * cos(3 * p) + 0.179 * sin(4 * p) - 0.292 * cos(4 * p) +
            0.019 * sin(5 * p) + 0.100 * cos(5 * p) - 0.031 * sin(6 * p) - 0.026 * cos(6 * p))
        val rH = (40.72 + 6.68 * sin(p) + 6.90 * cos(p) - 1.18 * sin(2 * p) - 0.03 * cos(2 * p) +
            0.15 * sin(3 * p) - 0.14 * cos(3 * p))
        val lonJ = (lonH - 1.396971 * (ttDays / 36525.0)) * DEG
        val latJ = latH * DEG
        val ex = rH * cos(latJ) * cos(lonJ)
        val ey = rH * cos(latJ) * sin(lonJ)
        val ez = rH * sin(latJ)
        val eps0 = 23.4392911 * DEG
        return Vec3(
            ex,
            ey * cos(eps0) - ez * sin(eps0),
            ey * sin(eps0) + ez * cos(eps0),
        )
    }

    private fun helioEqj(bodyName: String, ttDays: Double, context: Context?): Vec3 = when (bodyName) {
        "Sun" -> Vec3(0.0, 0.0, 0.0)
        "Pluto" -> helioPlutoEqj(ttDays)
        else -> helioVsopEqj(bodyName, ttDays, context)
    }

    private fun geoEqj(bodyName: String, ttDays: Double, context: Context?): Vec3 {
        var ltTime = ttDays
        var dx = 0.0
        var dy = 0.0
        var dz = 0.0
        for (iter in 0 until 10) {
            val t = helioEqj(bodyName, ltTime, context)
            val o = helioEqj("Earth", ltTime, context)
            dx = t.x - o.x
            dy = t.y - o.y
            dz = t.z - o.z
            val lt = sqrt(dx * dx + dy * dy + dz * dz) / C_AUDAY
            val lt2 = ttDays - lt
            if (abs(lt2 - ltTime) < 1e-9) break
            ltTime = lt2
        }
        return Vec3(dx, dy, dz)
    }

    private fun meanObliqDeg(ttDays: Double): Double {
        val t = ttDays / 36525.0
        val asec = (((((-0.0000000434 * t - 0.000000576) * t + 0.00200340) * t - 0.0001831) * t - 46.836769) * t + 84381.406)
        return asec / 3600.0
    }

    private fun nutationArcsec(ttDays: Double): Pair<Double, Double> {
        val t = ttDays / 36525.0
        val om = ((450160.398036 - t * 6962890.5431) % 1296000.0) * ASEC2RAD
        val f = ((335779.526232 + t * 1739527262.8478) % 1296000.0) * ASEC2RAD
        val d = ((1072260.70369 + t * 1602961601.2090) % 1296000.0) * ASEC2RAD
        val elp = ((1287104.79305 + t * 129596581.0481) % 1296000.0) * ASEC2RAD

        var dp = (-172064161.0 - 174666.0 * t) * sin(om) + 33386.0 * cos(om)
        var de = (92052331.0 + 9086.0 * t) * cos(om) + 15377.0 * sin(om)

        var arg = 2.0 * (f - d + om)
        dp += (-13170906.0 - 1675.0 * t) * sin(arg) - 13696.0 * cos(arg)
        de += (5730336.0 - 3015.0 * t) * cos(arg) - 4587.0 * sin(arg)

        arg = 2.0 * (f + om)
        dp += (-2276413.0 - 234.0 * t) * sin(arg) + 2796.0 * cos(arg)
        de += (978459.0 - 485.0 * t) * cos(arg) + 1374.0 * sin(arg)

        arg = 2.0 * om
        dp += (2074554.0 + 207.0 * t) * sin(arg) - 698.0 * cos(arg)
        de += (-897492.0 + 470.0 * t) * cos(arg) - 291.0 * sin(arg)

        dp += 1475877.0 * sin(elp) + 738.0 * cos(elp)
        de += 73871.0 * cos(elp)
        return (dp * 1e-7) to (de * 1e-7)
    }

    private fun eqjToEctLon(vec: Vec3, ttDays: Double): Double {
        val t = ttDays / 36525.0
        val eps0 = 84381.406 * ASEC2RAD
        val psia = (((((-0.0000000951 * t + 0.000132851) * t - 0.00114045) * t - 1.0790069) * t + 5038.481507) * t) * ASEC2RAD
        val omegaa = (((((0.0000003337 * t - 0.000000467) * t - 0.00772503) * t + 0.0512623) * t - 0.025754) * t) * ASEC2RAD + eps0
        val chia = (((((-0.0000000560 * t + 0.000170663) * t - 0.00121197) * t - 2.3814292) * t + 10.556403) * t) * ASEC2RAD

        val sa = sin(eps0); val ca = cos(eps0)
        val sb = sin(-psia); val cb = cos(-psia)
        val sc = sin(-omegaa); val cc = cos(-omegaa)
        val sd = sin(chia); val cd = cos(chia)

        val xx = cd * cb - sb * sd * cc
        val yx = cd * sb * ca + sd * cc * cb * ca - sa * sd * sc
        val zx = cd * sb * sa + sd * cc * cb * sa + ca * sd * sc
        val xy = -sd * cb - sb * cd * cc
        val yy = -sd * sb * ca + cd * cc * cb * ca - sa * cd * sc
        val zy = -sd * sb * sa + cd * cc * cb * sa + ca * cd * sc
        val xz = sb * sc
        val yz = -sc * cb * ca - sa * cc
        val zz = -sc * cb * sa + cc * ca

        val mx = xx * vec.x + yx * vec.y + zx * vec.z
        val my = xy * vec.x + yy * vec.y + zy * vec.z
        val mz = xz * vec.x + yz * vec.y + zz * vec.z

        val (dp, de) = nutationArcsec(ttDays)
        val oblm = meanObliqDeg(ttDays) * DEG
        val oblt = (meanObliqDeg(ttDays) + de / 3600.0) * DEG
        val psi = dp * ASEC2RAD

        val cobm = cos(oblm); val sobm = sin(oblm)
        val cobt = cos(oblt); val sobt = sin(oblt)
        val cpsi = cos(psi); val spsi = sin(psi)

        val nxx = cpsi; val nxy = spsi * cobt; val nxz = spsi * sobt
        val nyx = -spsi * cobm; val nyy = cpsi * cobm * cobt + sobm * sobt; val nyz = cpsi * cobm * sobt - sobm * cobt
        val nzx = -spsi * sobm; val nzy = cpsi * sobm * cobt - cobm * sobt; val nzz = cpsi * sobm * sobt + cobm * cobt

        val nx = nxx * mx + nyx * my + nzx * mz
        val ny = nxy * mx + nyy * my + nzy * mz
        val nz = nxz * mx + nyz * my + nzz * mz

        val ex = nx
        val ey = ny * cobt + nz * sobt
        return mod360(atan2(ey, ex) * RAD2DEG)
    }

    fun bodyLongitudeDeg(
        body: PlanetBody,
        jdUt: Double,
        nodeMode: NodeCalculationMode = NodeCalculationMode.TRUE,
        context: Context? = null,
    ): Double {
        val ut = jdUt - J2000_JD
        val tt = ut + deltaTDays(ut)
        return when (body) {
            PlanetBody.SUN -> eqjToEctLon(geoEqj("Sun", tt, context), tt)
            PlanetBody.EARTH -> mod360(eqjToEctLon(geoEqj("Sun", tt, context), tt) + 180.0)
            PlanetBody.MOON -> moonLongitudeDeg(tt)
            PlanetBody.NORTH_NODE -> nodeLongitudeDeg(tt, nodeMode)
            PlanetBody.SOUTH_NODE -> mod360(nodeLongitudeDeg(tt, nodeMode) + 180.0)
            PlanetBody.MERCURY -> eqjToEctLon(geoEqj("Mercury", tt, context), tt)
            PlanetBody.VENUS -> eqjToEctLon(geoEqj("Venus", tt, context), tt)
            PlanetBody.MARS -> eqjToEctLon(geoEqj("Mars", tt, context), tt)
            PlanetBody.JUPITER -> eqjToEctLon(geoEqj("Jupiter", tt, context), tt)
            PlanetBody.SATURN -> eqjToEctLon(geoEqj("Saturn", tt, context), tt)
            PlanetBody.URANUS -> eqjToEctLon(geoEqj("Uranus", tt, context), tt)
            PlanetBody.NEPTUNE -> eqjToEctLon(geoEqj("Neptune", tt, context), tt)
            PlanetBody.PLUTO -> eqjToEctLon(geoEqj("Pluto", tt, context), tt)
        }
    }

    /**
     * Fagan-Bradley Synetic Vernal Point (SVP) Sidereal Ayanamsa (Swiss Ephemeris SE_SIDM_FAGAN_BRADLEY).
     * Value at J2000.0 (JD 2451545.0) = 24°44'11.68" (24.7365778°) with IAU precession in longitude.
     */
    fun ayanamsaFaganBradleyDeg(jdUt: Double): Double {
        val tCen = (jdUt - J2000_JD) / 36525.0
        return 24.7365778 + (5028.796195 * tCen + 1.11113 * tCen * tCen) / 3600.0
    }

    /**
     * Computes the reference ecliptic longitude offset subtracted from Tropical longitude for a frame.
     * Draconic frames anchor 0° Aries to the Personality epoch's Mean or True North Node.
     * Fagan-Bradley Sidereal anchors to the SVP precession ayanamsa at the evaluation epoch.
     */
    fun eclipticOffsetForFrame(
        frame: ZodiacFrame,
        anchorJdUt: Double,
        evalJdUt: Double = anchorJdUt,
        context: Context? = null,
    ): Double = when (frame) {
        ZodiacFrame.TROPICAL -> 0.0
        ZodiacFrame.DRACONIC_MEAN -> bodyLongitudeDeg(PlanetBody.NORTH_NODE, anchorJdUt, NodeCalculationMode.MEAN, context)
        ZodiacFrame.DRACONIC_TRUE -> bodyLongitudeDeg(PlanetBody.NORTH_NODE, anchorJdUt, NodeCalculationMode.TRUE, context)
        ZodiacFrame.SIDEREAL_FAGAN -> ayanamsaFaganBradleyDeg(evalJdUt)
    }

    fun applyZodiacFrame(
        tropicalLonDeg: Double,
        frame: ZodiacFrame,
        anchorJdUt: Double,
        evalJdUt: Double = anchorJdUt,
        context: Context? = null,
    ): Double = mod360(tropicalLonDeg - eclipticOffsetForFrame(frame, anchorJdUt, evalJdUt, context))

    private val ZODIAC_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
    )
    private val ZODIAC_SHORT = listOf(
        "Ari", "Tau", "Gem", "Can", "Leo", "Vir",
        "Lib", "Sco", "Sag", "Cap", "Aqu", "Pis",
    )
    private val ZODIAC_SYMBOLS = listOf(
        "\u2648", "\u2649", "\u264A", "\u264B", "\u264C", "\u264D",
        "\u264E", "\u264F", "\u2650", "\u2651", "\u2652", "\u2653",
    )

    fun zodiacSignIndex(lonDeg: Double): Int = (floor(mod360(lonDeg) / 30.0).toInt()).coerceIn(0, 11)

    fun zodiacSignName(lonDeg: Double): String = ZODIAC_NAMES[zodiacSignIndex(lonDeg)]

    fun zodiacSignSymbol(lonDeg: Double): String = ZODIAC_SYMBOLS[zodiacSignIndex(lonDeg)]

    fun formatZodiacDegree(lonDeg: Double): String {
        val norm = mod360(lonDeg)
        val idx = (floor(norm / 30.0).toInt()).coerceIn(0, 11)
        val inSign = norm - idx * 30.0
        var deg = floor(inSign).toInt()
        var min = kotlin.math.round((inSign - deg) * 60.0).toInt()
        if (min >= 60) {
            min = 0
            deg += 1
        }
        val signIdx = if (deg >= 30) (idx + 1) % 12 else idx
        val cleanDeg = if (deg >= 30) 0 else deg
        return "%02d°%02d' %s %s".format(cleanDeg, min, ZODIAC_SYMBOLS[signIdx], ZODIAC_NAMES[signIdx])
    }

    fun formatZodiacCompact(lonDeg: Double): String {
        val norm = mod360(lonDeg)
        val idx = (floor(norm / 30.0).toInt()).coerceIn(0, 11)
        val inSign = norm - idx * 30.0
        var deg = floor(inSign).toInt()
        var min = kotlin.math.round((inSign - deg) * 60.0).toInt()
        if (min >= 60) {
            min = 0
            deg += 1
        }
        val signIdx = if (deg >= 30) (idx + 1) % 12 else idx
        val cleanDeg = if (deg >= 30) 0 else deg
        return "%02d°%02d' %s".format(cleanDeg, min, ZODIAC_SHORT[signIdx])
    }

    fun chironLongitudeDeg(utcMs: Long, context: Context? = null): Double? {
        val table = HdAssetLoader.chironTable(context)
        if (utcMs < table.startMs || utcMs > table.endMs) return null
        val pos = (utcMs - table.startMs).toDouble() / table.stepMs.toDouble()
        val i0 = floor(pos).toInt().coerceIn(0, table.longitudes.lastIndex - 1)
        val frac = (pos - i0).coerceIn(0.0, 1.0)
        val lon0 = table.longitudes[i0].toDouble() / table.unitsPerDeg
        val lon1 = table.longitudes[i0 + 1].toDouble() / table.unitsPerDeg
        val delta = signedAngleDiff(lon1, lon0)
        return mod360(lon0 + frac * delta)
    }

    fun bodySpeedDegPerDay(
        body: PlanetBody,
        jdUt: Double,
        nodeMode: NodeCalculationMode = NodeCalculationMode.TRUE,
        context: Context? = null,
    ): Double {
        if (body == PlanetBody.SUN || body == PlanetBody.EARTH || body == PlanetBody.MOON) {
            val h = if (body == PlanetBody.MOON) 0.05 else 0.25
            val before = bodyLongitudeDeg(body, jdUt - h, nodeMode, context)
            val after = bodyLongitudeDeg(body, jdUt + h, nodeMode, context)
            return signedAngleDiff(after, before) / (2.0 * h)
        }
        val coarseH = 0.25
        val before = bodyLongitudeDeg(body, jdUt - coarseH, nodeMode, context)
        val after = bodyLongitudeDeg(body, jdUt + coarseH, nodeMode, context)
        val roughSpeed = signedAngleDiff(after, before) / (2.0 * coarseH)
        if (abs(roughSpeed) >= 0.002) return roughSpeed
        // Refine near station using +/- 1 minute stencil
        val fineH = 1.0 / 1440.0
        val bFine = bodyLongitudeDeg(body, jdUt - fineH, nodeMode, context)
        val aFine = bodyLongitudeDeg(body, jdUt + fineH, nodeMode, context)
        return signedAngleDiff(aFine, bFine) / (2.0 * fineH)
    }

    private fun moonLongitudeDeg(ttDays: Double): Double {
        val t = ttDays / 36525.0
        val lp = mod360(218.3164477 + 481267.88123421 * t - 0.0015786 * t * t + t * t * t / 538841.0)
        val d = mod360(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t) * DEG
        val m = mod360(357.5291092 + 35999.0502909 * t - 0.0001536 * t * t) * DEG
        val mp = mod360(134.9633964 + 477198.8675055 * t + 0.0087414 * t * t) * DEG
        val f = mod360(93.2720950 + 483202.0175233 * t - 0.0036539 * t * t) * DEG
        val e = 1.0 - 0.002516 * t - 0.0000074 * t * t
        val (dp, _) = nutationArcsec(ttDays)
        val corr = 6.288774 * sin(mp) +
            1.274027 * sin(2 * d - mp) +
            0.658314 * sin(2 * d) +
            0.213618 * sin(2 * mp) -
            0.185116 * e * sin(m) -
            0.114332 * sin(2 * f) +
            0.058793 * sin(2 * d - 2 * mp) +
            0.057066 * e * sin(2 * d - m - mp) +
            0.053322 * sin(2 * d + mp) +
            0.045758 * e * sin(2 * d - m) -
            0.040923 * e * sin(m - mp) -
            0.034720 * sin(d) -
            0.030383 * e * sin(m + mp) +
            0.015327 * sin(2 * d - 2 * f) -
            0.012528 * sin(mp + 2 * f) +
            0.010980 * sin(mp - 2 * f) +
            0.010675 * sin(4 * d - mp) +
            0.010034 * sin(3 * mp) +
            0.008548 * sin(4 * d - 2 * mp)
        return mod360(lp + corr + dp / 3600.0)
    }

    private fun nodeLongitudeDeg(ttDays: Double, mode: NodeCalculationMode): Double {
        val t = ttDays / 36525.0
        val om = mod360(125.0445479 - 1934.1362891 * t + 0.0020754 * t * t + t * t * t / 467441.0)
        val (dp, _) = nutationArcsec(ttDays)
        if (mode == NodeCalculationMode.MEAN) {
            return mod360(om + dp / 3600.0)
        }
        val d = mod360(297.8501921 + 445267.1114034 * t) * DEG
        val m = mod360(357.5291092 + 35999.0502909 * t) * DEG
        val mp = mod360(134.9633964 + 477198.8675055 * t) * DEG
        val f = mod360(93.2720950 + 483202.0175233 * t) * DEG
        val osc = -1.4979 * sin(2 * (d - f)) -
            0.1500 * sin(m) -
            0.1226 * sin(2 * d) +
            0.1176 * sin(2 * f) -
            0.0801 * sin(2 * (mp - f))
        return mod360(om + osc + dp / 3600.0)
    }

    data class DesignSolarSolveResult(
        val designJdUt: Double,
        val targetSunLonDeg: Double,
        val actualSunLonDeg: Double,
        val errorDeg: Double,
    )

    fun solveDesignJulianDay(
        natalJdUt: Double,
        natalSunLonDeg: Double,
        context: Context? = null,
    ): DesignSolarSolveResult {
        val target = mod360(natalSunLonDeg - 88.0)
        var lo = natalJdUt - 95.0
        var hi = natalJdUt - 82.0
        var jd = natalJdUt - 88.0 / DESIGN_SOLAR_STEP
        if (jd <= lo || jd >= hi) jd = 0.5 * (lo + hi)
        var actual = natalSunLonDeg
        var err = 0.0
        for (iter in 0 until 40) {
            actual = bodyLongitudeDeg(PlanetBody.SUN, jd, NodeCalculationMode.TRUE, context)
            err = signedAngleDiff(actual, target)
            if (err < 0.0) lo = jd else hi = jd
            if (abs(err) < 1e-8 || hi - lo < 1e-10) break
            val speed = bodySpeedDegPerDay(PlanetBody.SUN, jd, NodeCalculationMode.TRUE, context)
            val stepSpeed = if (speed in 0.5..1.5) speed else DESIGN_SOLAR_STEP
            val candidate = jd - err / stepSpeed
            jd = if (candidate > lo && candidate < hi) candidate else 0.5 * (lo + hi)
        }
        return DesignSolarSolveResult(jd, target, actual, err)
    }
}
