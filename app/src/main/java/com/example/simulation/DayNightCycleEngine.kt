package com.example.simulation

import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class DayPhase(
    val label: String,
    val shortLabel: String,
) {
    SUNRISE("SUNRISE", "DAWN"),
    MORNING("MORNING", "MORN"),
    MIDDAY("MIDDAY", "NOON"),
    SUNSET("SUNSET", "SNST"),
    TWILIGHT("CITY DUSK", "DUSK"),
    DEEP_NIGHT("DEEP NIGHT", "NGHT"),
}

data class GlobalLightProperties(
    val progress: Float,
    val phase: DayPhase,
    val formattedClock: String,
    val skyTopArgb: Long,
    val skyMidArgb: Long,
    val skyHorizonArgb: Long,
    val sunElevation: Float,
    val sunXNorm: Float,
    val sunYNorm: Float,
    val sunAlpha: Float,
    val sunCoreArgb: Long,
    val sunGlowArgb: Long,
    val moonAlpha: Float,
    val moonXNorm: Float,
    val moonYNorm: Float,
    val starAlpha: Float,
    val cityWindowGlowAlpha: Float,
    val streetLampGlowAlpha: Float,
    val wallTopArgb: Long,
    val wallMidArgb: Long,
    val wallBotArgb: Long,
    val floorTopArgb: Long,
    val floorMidArgb: Long,
    val floorBotArgb: Long,
    val windowShaftColorArgb: Long,
    val windowShaftAlpha: Float,
    val windowShaftSkewX: Float,
    val floorSheenColorArgb: Long,
    val floorSheenAlpha: Float,
    val ambientTintArgb: Long,
    val ambientTintAlpha: Float,
    val darknessOverlayAlpha: Float,
    val indoorLampBoost: Float,
)

private data class LightKeyframe(
    val t: Float,
    val skyTop: Long,
    val skyMid: Long,
    val skyHorizon: Long,
    val wallTop: Long,
    val wallMid: Long,
    val wallBot: Long,
    val floorTop: Long,
    val floorMid: Long,
    val floorBot: Long,
    val ambientTint: Long,
    val ambientAlpha: Float,
    val darknessAlpha: Float,
    val shaftColor: Long,
    val shaftAlpha: Float,
    val sheenColor: Long,
    val sheenAlpha: Float,
    val sunGlow: Long,
    val sunCore: Long,
    val sunAlpha: Float,
    val moonAlpha: Float,
    val starAlpha: Float,
    val cityWindowAlpha: Float,
    val streetLampAlpha: Float,
    val indoorLampBoost: Float,
)

object DayNightCycleEngine {

    /** 3 minutes per full 24-hour Sunrise -> Midday -> Sunset -> Deep City Night cycle. */
    const val DEFAULT_CYCLE_DURATION_SECONDS = 180.0

    /** Start right at early sunrise (05:45 AM) so progression begins with golden dawn. */
    const val INITIAL_DAY_PROGRESS = 0.24f

    val PRESET_PHASE_PROGRESS = listOf(
        0.24f, // 05:45 AM Sunrise
        0.38f, // 09:07 AM Morning
        0.52f, // 12:29 PM Midday
        0.74f, // 17:45 PM Sunset
        0.82f, // 19:40 PM City Dusk
        0.96f, // 23:02 PM Deep City Night
    )

    private val KEYFRAMES = listOf(
        // 00:00 Midnight — Deep City Night
        LightKeyframe(
            t = 0.00f,
            skyTop = 0xFF02040CL,
            skyMid = 0xFF060B1FL,
            skyHorizon = 0xFF0E1733L,
            wallTop = 0xFF10131EL,
            wallMid = 0xFF131724L,
            wallBot = 0xFF0A0D16L,
            floorTop = 0xFF1D1714L,
            floorMid = 0xFF261D17L,
            floorBot = 0xFF140F0CL,
            ambientTint = 0xFF091230L,
            ambientAlpha = 0.26f,
            darknessAlpha = 0.44f,
            shaftColor = 0xFF6B8CE8L,
            shaftAlpha = 0.09f,
            sheenColor = 0xFF7B9CFFL,
            sheenAlpha = 0.08f,
            sunGlow = 0xFFFFB74DL,
            sunCore = 0xFFFFE082L,
            sunAlpha = 0f,
            moonAlpha = 0.96f,
            starAlpha = 0.95f,
            cityWindowAlpha = 0.94f,
            streetLampAlpha = 1.00f,
            indoorLampBoost = 1.00f,
        ),
        // 04:05 AM Late Deep Night (still dark city streets before pre-dawn)
        LightKeyframe(
            t = 0.17f,
            skyTop = 0xFF040714L,
            skyMid = 0xFF0B132BL,
            skyHorizon = 0xFF1A2242L,
            wallTop = 0xFF121623L,
            wallMid = 0xFF161A28L,
            wallBot = 0xFF0C0F18L,
            floorTop = 0xFF1F1815L,
            floorMid = 0xFF281F18L,
            floorBot = 0xFF16110DL,
            ambientTint = 0xFF0D1638L,
            ambientAlpha = 0.22f,
            darknessAlpha = 0.38f,
            shaftColor = 0xFF81A4FFL,
            shaftAlpha = 0.10f,
            sheenColor = 0xFF8AA8FFL,
            sheenAlpha = 0.08f,
            sunGlow = 0xFFFFAB40L,
            sunCore = 0xFFFFE082L,
            sunAlpha = 0f,
            moonAlpha = 0.80f,
            starAlpha = 0.78f,
            cityWindowAlpha = 0.82f,
            streetLampAlpha = 0.96f,
            indoorLampBoost = 0.94f,
        ),
        // 05:45 AM Sunrise — Rose/Amber Horizon spilling warm light into apartment
        LightKeyframe(
            t = 0.24f,
            skyTop = 0xFF1E325CL,
            skyMid = 0xFFD96F57L,
            skyHorizon = 0xFFFFBE64L,
            wallTop = 0xFF3A2A2BL,
            wallMid = 0xFF2F252BL,
            wallBot = 0xFF1C171EL,
            floorTop = 0xFF39271CL,
            floorMid = 0xFF4D3324L,
            floorBot = 0xFF2B1D14L,
            ambientTint = 0xFFFF9A56L,
            ambientAlpha = 0.16f,
            darknessAlpha = 0.11f,
            shaftColor = 0xFFFFB76BL,
            shaftAlpha = 0.26f,
            sheenColor = 0xFFFFC578L,
            sheenAlpha = 0.20f,
            sunGlow = 0xFFFF8F3FL,
            sunCore = 0xFFFFF3C4L,
            sunAlpha = 0.92f,
            moonAlpha = 0.08f,
            starAlpha = 0.06f,
            cityWindowAlpha = 0.24f,
            streetLampAlpha = 0.42f,
            indoorLampBoost = 0.56f,
        ),
        // 08:24 AM Bright Morning — Crisp Golden Daylight
        LightKeyframe(
            t = 0.35f,
            skyTop = 0xFF2366D6L,
            skyMid = 0xFF6BB2F8L,
            skyHorizon = 0xFFFFD89BL,
            wallTop = 0xFF383C4BL,
            wallMid = 0xFF2E3240L,
            wallBot = 0xFF1D202CL,
            floorTop = 0xFF3A2C21L,
            floorMid = 0xFF4F3B2CL,
            floorBot = 0xFF2E2219L,
            ambientTint = 0xFFFFF0D4L,
            ambientAlpha = 0.07f,
            darknessAlpha = 0.02f,
            shaftColor = 0xFFFFE5A3L,
            shaftAlpha = 0.22f,
            sheenColor = 0xFFFFE8B8L,
            sheenAlpha = 0.22f,
            sunGlow = 0xFFFFD54FL,
            sunCore = 0xFFFFFDE7L,
            sunAlpha = 1.00f,
            moonAlpha = 0f,
            starAlpha = 0f,
            cityWindowAlpha = 0.04f,
            streetLampAlpha = 0.08f,
            indoorLampBoost = 0.26f,
        ),
        // 12:30 PM High Noon — Clean Saturated SoCal Sun
        LightKeyframe(
            t = 0.52f,
            skyTop = 0xFF1B5CD1L,
            skyMid = 0xFF64B5F6L,
            skyHorizon = 0xFFC5E3FFL,
            wallTop = 0xFF3A4152L,
            wallMid = 0xFF313746L,
            wallBot = 0xFF1F2430L,
            floorTop = 0xFF3C2E23L,
            floorMid = 0xFF543F2FL,
            floorBot = 0xFF31241AL,
            ambientTint = 0xFFEAF4FFL,
            ambientAlpha = 0.05f,
            darknessAlpha = 0.00f,
            shaftColor = 0xFFFFF7D9L,
            shaftAlpha = 0.19f,
            sheenColor = 0xFFFFF2C8L,
            sheenAlpha = 0.24f,
            sunGlow = 0xFFFFEB80L,
            sunCore = 0xFFFFFFFFL,
            sunAlpha = 1.00f,
            moonAlpha = 0f,
            starAlpha = 0f,
            cityWindowAlpha = 0.02f,
            streetLampAlpha = 0.05f,
            indoorLampBoost = 0.20f,
        ),
        // 16:33 PM Late Afternoon — Warm Golden-Hour Shift
        LightKeyframe(
            t = 0.69f,
            skyTop = 0xFF28488CL,
            skyMid = 0xFFCA7B59L,
            skyHorizon = 0xFFFFC169L,
            wallTop = 0xFF393238L,
            wallMid = 0xFF2E2931L,
            wallBot = 0xFF1B1921L,
            floorTop = 0xFF37271DL,
            floorMid = 0xFF4A3426L,
            floorBot = 0xFF2A1D15L,
            ambientTint = 0xFFFFB266L,
            ambientAlpha = 0.12f,
            darknessAlpha = 0.06f,
            shaftColor = 0xFFFFB861L,
            shaftAlpha = 0.24f,
            sheenColor = 0xFFFFCA80L,
            sheenAlpha = 0.19f,
            sunGlow = 0xFFFF9E40L,
            sunCore = 0xFFFFF2C2L,
            sunAlpha = 0.96f,
            moonAlpha = 0f,
            starAlpha = 0.05f,
            cityWindowAlpha = 0.22f,
            streetLampAlpha = 0.35f,
            indoorLampBoost = 0.45f,
        ),
        // 18:14 PM Sunset — Fiery DTLA Copper & Magenta Dusk
        LightKeyframe(
            t = 0.76f,
            skyTop = 0xFF1F1238L,
            skyMid = 0xFFB83A3DL,
            skyHorizon = 0xFFFF9638L,
            wallTop = 0xFF2D1E2AL,
            wallMid = 0xFF251A26L,
            wallBot = 0xFF15111AL,
            floorTop = 0xFF2E1E19L,
            floorMid = 0xFF3D271EL,
            floorBot = 0xFF221510L,
            ambientTint = 0xFFE6614FL,
            ambientAlpha = 0.19f,
            darknessAlpha = 0.17f,
            shaftColor = 0xFFFF7D4DL,
            shaftAlpha = 0.24f,
            sheenColor = 0xFFFF8F5EL,
            sheenAlpha = 0.15f,
            sunGlow = 0xFFFF6D38L,
            sunCore = 0xFFFFD180L,
            sunAlpha = 0.78f,
            moonAlpha = 0.22f,
            starAlpha = 0.28f,
            cityWindowAlpha = 0.62f,
            streetLampAlpha = 0.78f,
            indoorLampBoost = 0.76f,
        ),
        // 20:09 PM City Dusk / Twilight — Neon & Indigo Shadows Take Over
        LightKeyframe(
            t = 0.84f,
            skyTop = 0xFF0A0D22L,
            skyMid = 0xFF221D42L,
            skyHorizon = 0xFF6B2D4AL,
            wallTop = 0xFF191929L,
            wallMid = 0xFF181A28L,
            wallBot = 0xFF0F101BL,
            floorTop = 0xFF221A17L,
            floorMid = 0xFF2C211BL,
            floorBot = 0xFF19120EL,
            ambientTint = 0xFF202254L,
            ambientAlpha = 0.24f,
            darknessAlpha = 0.31f,
            shaftColor = 0xFF9C7DFFL,
            shaftAlpha = 0.12f,
            sheenColor = 0xFF95A8FFL,
            sheenAlpha = 0.10f,
            sunGlow = 0xFFFF5722L,
            sunCore = 0xFFFFAB40L,
            sunAlpha = 0.10f,
            moonAlpha = 0.68f,
            starAlpha = 0.72f,
            cityWindowAlpha = 0.88f,
            streetLampAlpha = 0.95f,
            indoorLampBoost = 0.92f,
        ),
        // 22:05 PM Deep City Night
        LightKeyframe(
            t = 0.92f,
            skyTop = 0xFF03050FL,
            skyMid = 0xFF080E24L,
            skyHorizon = 0xFF111B3AL,
            wallTop = 0xFF111521L,
            wallMid = 0xFF141826L,
            wallBot = 0xFF0B0E17L,
            floorTop = 0xFF1D1714L,
            floorMid = 0xFF271E17L,
            floorBot = 0xFF15100CL,
            ambientTint = 0xFF0A1436L,
            ambientAlpha = 0.26f,
            darknessAlpha = 0.43f,
            shaftColor = 0xFF6F91F0L,
            shaftAlpha = 0.09f,
            sheenColor = 0xFF7B9CFFL,
            sheenAlpha = 0.08f,
            sunGlow = 0xFFFFB74DL,
            sunCore = 0xFFFFE082L,
            sunAlpha = 0f,
            moonAlpha = 0.94f,
            starAlpha = 0.94f,
            cityWindowAlpha = 0.95f,
            streetLampAlpha = 1.00f,
            indoorLampBoost = 1.00f,
        ),
        // 24:00 Midnight (exact wrap match to 0.00f)
        LightKeyframe(
            t = 1.00f,
            skyTop = 0xFF02040CL,
            skyMid = 0xFF060B1FL,
            skyHorizon = 0xFF0E1733L,
            wallTop = 0xFF10131EL,
            wallMid = 0xFF131724L,
            wallBot = 0xFF0A0D16L,
            floorTop = 0xFF1D1714L,
            floorMid = 0xFF261D17L,
            floorBot = 0xFF140F0CL,
            ambientTint = 0xFF091230L,
            ambientAlpha = 0.26f,
            darknessAlpha = 0.44f,
            shaftColor = 0xFF6B8CE8L,
            shaftAlpha = 0.09f,
            sheenColor = 0xFF7B9CFFL,
            sheenAlpha = 0.08f,
            sunGlow = 0xFFFFB74DL,
            sunCore = 0xFFFFE082L,
            sunAlpha = 0f,
            moonAlpha = 0.96f,
            starAlpha = 0.95f,
            cityWindowAlpha = 0.94f,
            streetLampAlpha = 1.00f,
            indoorLampBoost = 1.00f,
        ),
    )

    fun normalizeProgress(progress: Float): Float {
        if (!progress.isFinite()) return INITIAL_DAY_PROGRESS
        val wrapped = progress % 1.0f
        return if (wrapped < 0f) wrapped + 1.0f else wrapped
    }

    fun advanceCycle(
        currentProgress: Float,
        dtSeconds: Double,
        cycleDurationSec: Double = DEFAULT_CYCLE_DURATION_SECONDS,
    ): Float {
        if (cycleDurationSec <= 0.0 || dtSeconds <= 0.0) return normalizeProgress(currentProgress)
        val delta = (dtSeconds / cycleDurationSec).toFloat()
        return normalizeProgress(currentProgress + delta)
    }

    fun nextPresetProgress(currentProgress: Float): Float {
        val p = normalizeProgress(currentProgress)
        return PRESET_PHASE_PROGRESS.firstOrNull { it > p + 0.03f } ?: PRESET_PHASE_PROGRESS.first()
    }

    fun resolvePhase(progress: Float): DayPhase {
        val p = normalizeProgress(progress)
        return when {
            p in 0.20f..0.31f -> DayPhase.SUNRISE
            p > 0.31f && p <= 0.44f -> DayPhase.MORNING
            p > 0.44f && p <= 0.66f -> DayPhase.MIDDAY
            p > 0.66f && p <= 0.78f -> DayPhase.SUNSET
            p > 0.78f && p <= 0.86f -> DayPhase.TWILIGHT
            else -> DayPhase.DEEP_NIGHT
        }
    }

    fun formatClock(progress: Float): String {
        val p = normalizeProgress(progress)
        val totalMinutes = (p * 24f * 60f).roundToInt() % (24 * 60)
        val hour24 = totalMinutes / 60
        val minute = totalMinutes % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "%02d:%02d %s".format(hour12, minute, amPm)
    }

    fun computeLightProperties(
        progress: Float,
        weather: WeatherType = WeatherType.CLEAR,
    ): GlobalLightProperties {
        val p = normalizeProgress(progress)
        val phase = resolvePhase(p)
        val clock = formatClock(p)

        var k0 = KEYFRAMES.first()
        var k1 = KEYFRAMES.last()
        for (i in 0 until KEYFRAMES.lastIndex) {
            val a = KEYFRAMES[i]
            val b = KEYFRAMES[i + 1]
            if (p >= a.t && p <= b.t) {
                k0 = a
                k1 = b
                break
            }
        }
        val span = (k1.t - k0.t).coerceAtLeast(0.0001f)
        val rawF = ((p - k0.t) / span).coerceIn(0f, 1f)
        // Smoothstep easing so dawn, noon, sunset & night transitions glide organically
        val f = rawF * rawF * (3f - 2f * rawF)

        var skyTop = lerpArgb(k0.skyTop, k1.skyTop, f)
        var skyMid = lerpArgb(k0.skyMid, k1.skyMid, f)
        var skyHorizon = lerpArgb(k0.skyHorizon, k1.skyHorizon, f)
        var wallTop = lerpArgb(k0.wallTop, k1.wallTop, f)
        var wallMid = lerpArgb(k0.wallMid, k1.wallMid, f)
        var wallBot = lerpArgb(k0.wallBot, k1.wallBot, f)
        var floorTop = lerpArgb(k0.floorTop, k1.floorTop, f)
        var floorMid = lerpArgb(k0.floorMid, k1.floorMid, f)
        var floorBot = lerpArgb(k0.floorBot, k1.floorBot, f)
        var ambientTint = lerpArgb(k0.ambientTint, k1.ambientTint, f)
        var ambientAlpha = lerpFloat(k0.ambientAlpha, k1.ambientAlpha, f)
        var darknessAlpha = lerpFloat(k0.darknessAlpha, k1.darknessAlpha, f)
        var shaftColor = lerpArgb(k0.shaftColor, k1.shaftColor, f)
        var shaftAlpha = lerpFloat(k0.shaftAlpha, k1.shaftAlpha, f)
        var sheenColor = lerpArgb(k0.sheenColor, k1.sheenColor, f)
        var sheenAlpha = lerpFloat(k0.sheenAlpha, k1.sheenAlpha, f)
        val sunGlow = lerpArgb(k0.sunGlow, k1.sunGlow, f)
        val sunCore = lerpArgb(k0.sunCore, k1.sunCore, f)
        var sunAlpha = lerpFloat(k0.sunAlpha, k1.sunAlpha, f)
        var moonAlpha = lerpFloat(k0.moonAlpha, k1.moonAlpha, f)
        var starAlpha = lerpFloat(k0.starAlpha, k1.starAlpha, f)
        val cityWindowAlpha = lerpFloat(k0.cityWindowAlpha, k1.cityWindowAlpha, f)
        val streetLampAlpha = lerpFloat(k0.streetLampAlpha, k1.streetLampAlpha, f)
        var indoorLampBoost = lerpFloat(k0.indoorLampBoost, k1.indoorLampBoost, f)

        // Sun & Moon arcs across the 3 studio windows
        val daylightNorm = ((p - 0.22f) / 0.56f).coerceIn(0f, 1f)
        val sunElevation = -cos(p * 2.0 * PI).toFloat()
        val sunXNorm = 0.14f + daylightNorm * 0.72f
        val sunYNorm = 0.45f - sin(daylightNorm * PI).toFloat() * 0.36f

        val nightNorm = normalizeProgress(p - 0.76f) / 0.48f
        val moonArc = nightNorm.coerceIn(0f, 1f)
        val moonXNorm = 0.18f + moonArc * 0.66f
        val moonYNorm = 0.36f - sin(moonArc * PI).toFloat() * 0.24f

        // Window shaft skew swings from strong right-ward beams at Sunrise to overhead at Noon to left-ward at Sunset
        val windowShaftSkewX = when {
            p in 0.20f..0.80f -> (0.52f - p) * 2.6f
            else -> 0.18f * cos(p * 2.0 * PI).toFloat()
        }

        // Modulate global lighting by active WeatherType while preserving time-of-day contrast
        when (weather) {
            WeatherType.STORM -> {
                skyTop = lerpArgb(skyTop, 0xFF070B14L, 0.72f)
                skyMid = lerpArgb(skyMid, 0xFF141B2FL, 0.68f)
                skyHorizon = lerpArgb(skyHorizon, 0xFF212942L, 0.65f)
                wallTop = lerpArgb(wallTop, 0xFF111520L, 0.45f)
                wallMid = lerpArgb(wallMid, 0xFF141824L, 0.40f)
                ambientTint = lerpArgb(ambientTint, 0xFF0A1426L, 0.60f)
                ambientAlpha = (ambientAlpha + 0.08f).coerceAtMost(0.36f)
                darknessAlpha = (darknessAlpha + 0.12f).coerceAtMost(0.54f)
                sunAlpha *= 0.12f
                moonAlpha *= 0.18f
                starAlpha = 0f
                shaftAlpha *= 0.30f
                sheenAlpha *= 0.40f
                indoorLampBoost = (indoorLampBoost + 0.18f).coerceAtMost(1.0f)
            }
            WeatherType.RAIN -> {
                skyTop = lerpArgb(skyTop, 0xFF151E30L, 0.50f)
                skyMid = lerpArgb(skyMid, 0xFF27344BL, 0.45f)
                skyHorizon = lerpArgb(skyHorizon, 0xFF3B4A63L, 0.42f)
                ambientTint = lerpArgb(ambientTint, 0xFF17263BL, 0.45f)
                ambientAlpha = (ambientAlpha + 0.05f).coerceAtMost(0.32f)
                darknessAlpha = (darknessAlpha + 0.06f).coerceAtMost(0.50f)
                sunAlpha *= 0.30f
                moonAlpha *= 0.35f
                starAlpha *= 0.10f
                shaftAlpha *= 0.45f
                sheenAlpha *= 0.55f
                indoorLampBoost = (indoorLampBoost + 0.10f).coerceAtMost(1.0f)
            }
            WeatherType.SMOG -> {
                skyTop = lerpArgb(skyTop, 0xFF473624L, 0.55f)
                skyMid = lerpArgb(skyMid, 0xFF705838L, 0.55f)
                skyHorizon = lerpArgb(skyHorizon, 0xFF917349L, 0.55f)
                wallTop = lerpArgb(wallTop, 0xFF33281FL, 0.35f)
                ambientTint = lerpArgb(ambientTint, 0xFFB8884BL, 0.45f)
                shaftColor = lerpArgb(shaftColor, 0xFFE6AC63L, 0.45f)
                ambientAlpha = (ambientAlpha + 0.05f).coerceAtMost(0.32f)
                sunAlpha *= 0.65f
                starAlpha *= 0.25f
                shaftAlpha *= 0.72f
            }
            WeatherType.SUNNY -> {
                sunAlpha = (sunAlpha * 1.08f).coerceIn(0f, 1f)
                shaftAlpha = (shaftAlpha * 1.18f).coerceAtMost(0.34f)
                sheenAlpha = (sheenAlpha * 1.15f).coerceAtMost(0.28f)
                darknessAlpha = (darknessAlpha * 0.90f).coerceAtLeast(0f)
            }
            WeatherType.CLEAR -> Unit
        }

        return GlobalLightProperties(
            progress = p,
            phase = phase,
            formattedClock = clock,
            skyTopArgb = skyTop,
            skyMidArgb = skyMid,
            skyHorizonArgb = skyHorizon,
            sunElevation = sunElevation,
            sunXNorm = sunXNorm,
            sunYNorm = sunYNorm,
            sunAlpha = sunAlpha,
            sunCoreArgb = sunCore,
            sunGlowArgb = sunGlow,
            moonAlpha = moonAlpha,
            moonXNorm = moonXNorm,
            moonYNorm = moonYNorm,
            starAlpha = starAlpha,
            cityWindowGlowAlpha = cityWindowAlpha,
            streetLampGlowAlpha = streetLampAlpha,
            wallTopArgb = wallTop,
            wallMidArgb = wallMid,
            wallBotArgb = wallBot,
            floorTopArgb = floorTop,
            floorMidArgb = floorMid,
            floorBotArgb = floorBot,
            windowShaftColorArgb = shaftColor,
            windowShaftAlpha = shaftAlpha,
            windowShaftSkewX = windowShaftSkewX,
            floorSheenColorArgb = sheenColor,
            floorSheenAlpha = sheenAlpha,
            ambientTintArgb = ambientTint,
            ambientTintAlpha = ambientAlpha,
            darknessOverlayAlpha = darknessAlpha,
            indoorLampBoost = indoorLampBoost,
        )
    }

    private fun lerpFloat(a: Float, b: Float, f: Float): Float = a + (b - a) * f

    private fun lerpArgb(c0: Long, c1: Long, f: Float): Long {
        val a0 = ((c0 ushr 24) and 0xFFL).toFloat()
        val r0 = ((c0 ushr 16) and 0xFFL).toFloat()
        val g0 = ((c0 ushr 8) and 0xFFL).toFloat()
        val b0 = (c0 and 0xFFL).toFloat()

        val a1 = ((c1 ushr 24) and 0xFFL).toFloat()
        val r1 = ((c1 ushr 16) and 0xFFL).toFloat()
        val g1 = ((c1 ushr 8) and 0xFFL).toFloat()
        val b1 = (c1 and 0xFFL).toFloat()

        val a = (a0 + (a1 - a0) * f).roundToInt().coerceIn(0, 255).toLong()
        val r = (r0 + (r1 - r0) * f).roundToInt().coerceIn(0, 255).toLong()
        val g = (g0 + (g1 - g0) * f).roundToInt().coerceIn(0, 255).toLong()
        val b = (b0 + (b1 - b0) * f).roundToInt().coerceIn(0, 255).toLong()

        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
