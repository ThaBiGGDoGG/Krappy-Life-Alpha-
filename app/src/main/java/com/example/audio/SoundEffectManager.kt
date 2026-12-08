package com.example.audio

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.GameSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Grouping for cohesive volume balancing across UI feedback, menu motion,
 * gameplay events, and tactical radio/scanner audio.
 */
enum class SoundCategory(val categoryTrim: Float) {
    UI(0.68f),
    MENU(0.76f),
    GAMEPLAY(0.92f),
    SCANNER(0.86f),
}

/**
 * Centralized catalog of distinct procedural audio cues for menus, buttons,
 * scrap/arcade pickups, and apartment interactions.
 */
enum class SoundEffect(
    val category: SoundCategory,
    val relativeGain: Float,
    val minCooldownMs: Long,
) {
    // Menu & Screen Transitions
    MENU_OPEN(SoundCategory.MENU, 0.90f, 70L),
    MENU_CLOSE(SoundCategory.MENU, 0.86f, 70L),
    TAB_SWITCH(SoundCategory.MENU, 0.80f, 45L),

    // Button Clicks & UI Feedback
    BUTTON_CLICK(SoundCategory.UI, 0.84f, 32L),
    BUTTON_CONFIRM(SoundCategory.UI, 0.90f, 45L),
    BUTTON_BACK(SoundCategory.UI, 0.82f, 45L),
    BUTTON_ERROR(SoundCategory.UI, 0.88f, 90L),

    // Scrap Collection & Sorting Gameplay Cues
    SCRAP_COLLECT(SoundCategory.GAMEPLAY, 0.96f, 45L),
    SCRAP_SORT_RECYCLE(SoundCategory.GAMEPLAY, 0.96f, 45L),
    SCRAP_SORT_TRASH(SoundCategory.GAMEPLAY, 0.92f, 45L),
    SCRAP_WRONG_BIN(SoundCategory.GAMEPLAY, 0.92f, 65L),
    BIN_SLIDE(SoundCategory.GAMEPLAY, 0.68f, 180L),

    // Core Gameplay & Apartment Actions
    COIN_CATCH(SoundCategory.GAMEPLAY, 0.92f, 40L),
    SHOP_OPEN(SoundCategory.MENU, 0.90f, 70L),
    SHOP_BUY(SoundCategory.GAMEPLAY, 0.94f, 60L),
    EQUIP_ITEM(SoundCategory.GAMEPLAY, 0.88f, 50L),
    REPAIR_FIX(SoundCategory.GAMEPLAY, 0.94f, 60L),
    FEED(SoundCategory.GAMEPLAY, 0.90f, 60L),
    WASH(SoundCategory.GAMEPLAY, 0.90f, 60L),
    SLEEP(SoundCategory.GAMEPLAY, 0.86f, 60L),
    CHAIR_CREAK(SoundCategory.GAMEPLAY, 0.86f, 80L),
    POKE(SoundCategory.GAMEPLAY, 0.86f, 45L),
    THROW(SoundCategory.GAMEPLAY, 0.90f, 60L),
    THUMP(SoundCategory.GAMEPLAY, 0.92f, 50L),
    BRICK_HIT(SoundCategory.GAMEPLAY, 0.94f, 60L),
    BRICK_CLATTER(SoundCategory.GAMEPLAY, 0.88f, 60L),
    WINDOW_SHATTER(SoundCategory.GAMEPLAY, 0.96f, 80L),
    TRASH_CLANK(SoundCategory.GAMEPLAY, 0.90f, 60L),
    TRASH_CHIME(SoundCategory.GAMEPLAY, 0.94f, 80L),
    DOOR_OPEN(SoundCategory.GAMEPLAY, 0.88f, 70L),
    DOOR_SHUT(SoundCategory.GAMEPLAY, 0.88f, 70L),
    DOOR_KNOCK(SoundCategory.SCANNER, 0.95f, 120L),
    POLICE_DOOR_KNOCK(SoundCategory.SCANNER, 0.98f, 120L),
    DOOR_BREACH(SoundCategory.SCANNER, 0.98f, 120L),
    DELIVERY_BELL(SoundCategory.GAMEPLAY, 0.92f, 100L),
    SCAVENGE_RUMMAGE(SoundCategory.GAMEPLAY, 0.90f, 90L),
    SCAVENGE_JACKPOT(SoundCategory.GAMEPLAY, 0.98f, 100L),
    SCAVENGE_ALERT(SoundCategory.GAMEPLAY, 0.95f, 100L),
    SPRAY_PAINT_HISS(SoundCategory.GAMEPLAY, 0.92f, 155L),
    SPRAY_CAN_CLACK(SoundCategory.GAMEPLAY, 0.90f, 130L),
    CROWD_CHEER(SoundCategory.GAMEPLAY, 0.96f, 80L),
    CROWD_BOO(SoundCategory.GAMEPLAY, 0.92f, 100L),
    DICE_ROLL(SoundCategory.GAMEPLAY, 0.92f, 60L),
    CAR_CRASH(SoundCategory.GAMEPLAY, 0.98f, 150L),
    CAR_HORN(SoundCategory.GAMEPLAY, 0.90f, 100L),
    GUNSHOTS(SoundCategory.GAMEPLAY, 0.98f, 150L),
    FIRE_HORN(SoundCategory.GAMEPLAY, 0.95f, 120L),
    HANDCUFF_CLICK(SoundCategory.GAMEPLAY, 0.92f, 100L),
    LAKERS_CELEBRATION(SoundCategory.GAMEPLAY, 0.96f, 200L),

    // Scanner & Radio Telemetry
    POLICE_RADIO(SoundCategory.SCANNER, 0.90f, 80L),
    POLICE_SIREN(SoundCategory.SCANNER, 0.92f, 100L),
    SCANNER_POWER_ON(SoundCategory.SCANNER, 0.90f, 80L),
    SCANNER_POWER_OFF(SoundCategory.SCANNER, 0.86f, 80L),
    SCANNER_TICK(SoundCategory.SCANNER, 0.64f, 50L),
    SCANNER_QUINDAR(SoundCategory.SCANNER, 0.85f, 70L),
}

/**
 * Centralized SoundEffectManager providing distinct synthesized audio cues for
 * menu transitions, UI clicks, and gameplay events (including scrap collection),
 * with RMS/peak normalization and category gain leveling for consistent volume.
 */
class SoundEffectManager(
    private val soundManager: SoundManager? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val normalizedCache = ConcurrentHashMap<SoundEffect, ShortArray>()
    private val lastPlayedAtMs = ConcurrentHashMap<SoundEffect, Long>()
    private val playCounter = AtomicInteger(0)

    @Volatile
    private var settings: GameSettings = GameSettings()

    private val _lastTriggeredEffect = MutableStateFlow<SoundEffect?>(null)
    val lastTriggeredEffect: StateFlow<SoundEffect?> = _lastTriggeredEffect.asStateFlow()

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        soundManager?.updateSettings(newSettings)
    }

    fun totalEffectsPlayed(): Int = playCounter.get()

    /**
     * Plays a centralized [SoundEffect] with RMS-normalized PCM levels,
     * category volume balancing, and anti-spam cooldown protection.
     *
     * @return true if the cue passed mute/volume/cooldown checks and was dispatched.
     */
    fun play(effect: SoundEffect): Boolean {
        val gain = computeEffectiveGain(effect, settings, soundManager?.isMuted?.value == true)
        if (gain <= 0.01f) return false

        val now = clockMs()
        val prev = lastPlayedAtMs[effect]
        if (prev != null && now - prev < effect.minCooldownMs) {
            return false
        }
        lastPlayedAtMs[effect] = now
        playCounter.incrementAndGet()
        _lastTriggeredEffect.value = effect

        val samples = getOrBuildNormalizedPcm(effect)
        soundManager?.enqueuePcmWithGain(
            samples = samples,
            gain = gain,
            isScannerChannel = effect.category == SoundCategory.SCANNER,
        )
        return true
    }

    fun playMenuTransition(opening: Boolean): Boolean =
        play(if (opening) SoundEffect.MENU_OPEN else SoundEffect.MENU_CLOSE)

    fun playTabSwitch(): Boolean = play(SoundEffect.TAB_SWITCH)

    fun playButtonClick(): Boolean = play(SoundEffect.BUTTON_CLICK)

    fun playButtonConfirm(): Boolean = play(SoundEffect.BUTTON_CONFIRM)

    fun playButtonBack(): Boolean = play(SoundEffect.BUTTON_BACK)

    fun playButtonError(): Boolean = play(SoundEffect.BUTTON_ERROR)

    /**
     * Triggers the appropriate scrap collection / sorting cue based on bin or pickup type.
     */
    fun playScrapCollect(isRecycle: Boolean? = null): Boolean = when (isRecycle) {
        true -> play(SoundEffect.SCRAP_SORT_RECYCLE)
        false -> play(SoundEffect.SCRAP_SORT_TRASH)
        null -> play(SoundEffect.SCRAP_COLLECT)
    }

    fun playSprayHiss(): Boolean = play(SoundEffect.SPRAY_PAINT_HISS)

    fun playSprayCanClack(): Boolean = play(SoundEffect.SPRAY_CAN_CLACK)

    fun playCrowdCheer(): Boolean = play(SoundEffect.CROWD_CHEER)

    fun playCrowdBoo(): Boolean = play(SoundEffect.CROWD_BOO)

    fun playDiceRoll(): Boolean = play(SoundEffect.DICE_ROLL)

    fun playCarCrash(): Boolean = play(SoundEffect.CAR_CRASH)

    fun playCarHorn(): Boolean = play(SoundEffect.CAR_HORN)

    fun playGunshots(): Boolean = play(SoundEffect.GUNSHOTS)

    fun playFireHorn(): Boolean = play(SoundEffect.FIRE_HORN)

    fun playHandcuffClick(): Boolean = play(SoundEffect.HANDCUFF_CLICK)

    fun playLakersCelebration(): Boolean = play(SoundEffect.LAKERS_CELEBRATION)

    fun playBinSlide(): Boolean = play(SoundEffect.BIN_SLIDE)

    fun getOrBuildNormalizedPcm(effect: SoundEffect): ShortArray {
        return normalizedCache.getOrPut(effect) {
            val raw = synthesizeOrFetchRaw(effect)
            normalizePcmConsistent(raw)
        }
    }

    private fun synthesizeOrFetchRaw(effect: SoundEffect): ShortArray {
        val backendKey = when (effect) {
            SoundEffect.SCRAP_SORT_RECYCLE -> "SCRAP_SORT_RECYCLE"
            SoundEffect.SCRAP_SORT_TRASH -> "SCRAP_SORT_TRASH"
            SoundEffect.SCRAP_WRONG_BIN -> "SCRAP_WRONG_BIN"
            SoundEffect.BIN_SLIDE -> "BIN_SLIDE"
            SoundEffect.COIN_CATCH -> "COIN_CATCH"
            SoundEffect.SHOP_OPEN -> "SHOP_OPEN"
            SoundEffect.SHOP_BUY -> "SHOP_BUY"
            SoundEffect.EQUIP_ITEM -> "EQUIP"
            SoundEffect.REPAIR_FIX -> "REPAIR_FIX"
            SoundEffect.FEED -> "FEED"
            SoundEffect.WASH -> "WASH"
            SoundEffect.SLEEP -> "SLEEP"
            SoundEffect.CHAIR_CREAK -> "CHAIR_CREAK"
            SoundEffect.POKE -> "POKE"
            SoundEffect.THROW -> "THROW"
            SoundEffect.THUMP -> "THUMP"
            SoundEffect.BRICK_HIT -> "BRICK_HIT"
            SoundEffect.BRICK_CLATTER -> "BRICK_CLATTER"
            SoundEffect.WINDOW_SHATTER -> "WINDOW_SHATTER"
            SoundEffect.TRASH_CLANK -> "TRASH_CLANK"
            SoundEffect.TRASH_CHIME -> "TRASH_CHIME"
            SoundEffect.DOOR_OPEN -> "DOOR_OPEN"
            SoundEffect.DOOR_SHUT -> "DOOR_SHUT"
            SoundEffect.DOOR_KNOCK -> "DOOR_KNOCK"
            SoundEffect.POLICE_DOOR_KNOCK -> "POLICE_DOOR_KNOCK"
            SoundEffect.DOOR_BREACH -> "DOOR_BREACH"
            SoundEffect.DELIVERY_BELL -> "DELIVERY_BELL"
            SoundEffect.CROWD_CHEER -> "CROWD_CHEER"
            SoundEffect.CROWD_BOO -> "CROWD_BOO"
            SoundEffect.DICE_ROLL -> "DICE_ROLL"
            SoundEffect.CAR_CRASH -> "CAR_CRASH"
            SoundEffect.CAR_HORN -> "CAR_HORN"
            SoundEffect.GUNSHOTS -> "GUNSHOTS"
            SoundEffect.FIRE_HORN -> "FIRE_HORN"
            SoundEffect.HANDCUFF_CLICK -> "HANDCUFF_CLICK"
            SoundEffect.LAKERS_CELEBRATION -> "LAKERS_CELEBRATION"
            SoundEffect.SCAVENGE_RUMMAGE -> "SCAVENGE_RUMMAGE"
            SoundEffect.SCAVENGE_JACKPOT -> "SCAVENGE_JACKPOT"
            SoundEffect.SCAVENGE_ALERT -> "SCAVENGE_ALERT"
            SoundEffect.SPRAY_PAINT_HISS -> "SPRAY_PAINT_HISS"
            SoundEffect.SPRAY_CAN_CLACK -> "SPRAY_CAN_CLACK"
            SoundEffect.POLICE_RADIO -> "POLICE_RADIO"
            SoundEffect.POLICE_SIREN -> "POLICE_SIREN"
            SoundEffect.SCANNER_POWER_ON -> "SCANNER_POWER_ON"
            SoundEffect.SCANNER_POWER_OFF -> "SCANNER_POWER_OFF"
            SoundEffect.SCANNER_TICK -> "SCANNER_TICK"
            SoundEffect.SCANNER_QUINDAR -> "SCANNER_QUINDAR"
            else -> null
        }
        val fromBackend = backendKey?.let { soundManager?.pcmBufferForCue(it) }
        if (fromBackend != null && fromBackend.isNotEmpty()) return fromBackend

        return when (effect) {
            SoundEffect.MENU_OPEN -> synthMenuOpen()
            SoundEffect.MENU_CLOSE -> synthMenuClose()
            SoundEffect.TAB_SWITCH -> synthTabSwitch()
            SoundEffect.BUTTON_CLICK -> synthButtonClick()
            SoundEffect.BUTTON_CONFIRM -> synthButtonConfirm()
            SoundEffect.BUTTON_BACK -> synthButtonBack()
            SoundEffect.BUTTON_ERROR -> synthButtonError()
            SoundEffect.SCRAP_COLLECT, SoundEffect.SCRAP_SORT_RECYCLE -> synthScrapCollect()
            SoundEffect.SCRAP_SORT_TRASH -> synthSweep(150f, 52f, 95, 0.34f, triangle = true)
            SoundEffect.SCRAP_WRONG_BIN -> synthSweep(210f, 88f, 130, 0.32f, triangle = false)
            SoundEffect.BIN_SLIDE -> synthSweep(320f, 480f, 110, 0.40f, triangle = true)
            SoundEffect.CROWD_CHEER -> concat(
                synthSweep(440f, 880f, 180, 0.35f, triangle = true),
                synthSweep(660f, 1320f, 220, 0.38f, triangle = true),
            )
            SoundEffect.CROWD_BOO -> synthSweep(320f, 140f, 280, 0.36f, triangle = false)
            SoundEffect.DICE_ROLL -> concat(
                synthTone(1200f, 25, 0.28f),
                synthTone(1500f, 30, 0.30f),
                synthTone(950f, 40, 0.25f),
            )
            SoundEffect.CAR_CRASH -> concat(
                synthSweep(1200f, 240f, 80, 0.35f, triangle = false),
                synthSweep(140f, 50f, 200, 0.50f, triangle = true),
            )
            SoundEffect.CAR_HORN -> synthSweep(380f, 440f, 220, 0.38f, triangle = true)
            SoundEffect.GUNSHOTS -> concat(
                synthSweep(400f, 60f, 60, 0.60f, triangle = true),
                synthSweep(420f, 65f, 60, 0.62f, triangle = true),
            )
            SoundEffect.FIRE_HORN -> synthSweep(240f, 280f, 320, 0.48f, triangle = true)
            SoundEffect.HANDCUFF_CLICK -> concat(
                synthTone(2200f, 20, 0.35f),
                synthTone(2600f, 25, 0.40f),
            )
            SoundEffect.LAKERS_CELEBRATION -> concat(
                synthSweep(440f, 880f, 180, 0.35f, triangle = true),
                synthTone(349.23f, 70, 0.36f),
                synthTone(440.0f, 110, 0.40f),
            )
            SoundEffect.COIN_CATCH -> concat(
                synthTone(987.77f, 45, 0.28f),
                synthTone(1318.51f, 85, 0.30f),
            )
            SoundEffect.SHOP_BUY -> concat(
                synthTone(523.25f, 60, 0.28f),
                synthTone(659.25f, 60, 0.28f),
                synthTone(1046.50f, 120, 0.30f),
            )
            SoundEffect.SPRAY_PAINT_HISS -> synthSprayPaintHiss()
            SoundEffect.SPRAY_CAN_CLACK -> synthSprayCanClack()
            else -> synthButtonConfirm()
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val TARGET_RMS = 0.20f
        private const val MAX_PEAK = 0.72f

        /**
         * Computes deterministic gain across sound categories and user audio settings,
         * keeping UI clicks, menus, and gameplay events consistently leveled.
         */
        fun computeEffectiveGain(
            effect: SoundEffect,
            settings: GameSettings,
            backendMuted: Boolean = false,
        ): Float {
            if (backendMuted || settings.muteAll) return 0f
            val channelVol = when (effect.category) {
                SoundCategory.SCANNER -> settings.radioVolume
                else -> settings.sfxVolume
            }
            return (settings.masterVolume * channelVol * effect.category.categoryTrim * effect.relativeGain)
                .coerceIn(0f, 1f)
        }

        /**
         * Normalizes any synthesized PCM buffer to a consistent target RMS loudness
         * while safeguarding against peak clipping.
         */
        fun normalizePcmConsistent(
            samples: ShortArray,
            targetRms: Float = TARGET_RMS,
            maxPeak: Float = MAX_PEAK,
        ): ShortArray {
            if (samples.isEmpty()) return samples
            var sumSq = 0.0
            var peak = 0
            for (s in samples) {
                val absSample = abs(s.toInt())
                if (absSample > peak) peak = absSample
                val norm = s.toDouble() / Short.MAX_VALUE
                sumSq += norm * norm
            }
            if (peak == 0) return samples.copyOf()

            val currentRms = sqrt(sumSq / samples.size).toFloat().coerceAtLeast(0.001f)
            val currentPeakNorm = peak.toFloat() / Short.MAX_VALUE
            val rmsScale = targetRms / currentRms
            val peakLimitScale = maxPeak / currentPeakNorm
            val finalScale = minOf(rmsScale, peakLimitScale).coerceIn(0.15f, 4.0f)

            val out = ShortArray(samples.size)
            for (i in samples.indices) {
                val scaled = (samples[i] * finalScale).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[i] = scaled.toShort()
            }
            return out
        }

        private fun synthMenuOpen(): ShortArray = concat(
            synthSweep(340f, 660f, 55, 0.24f, triangle = true),
            synthTone(880f, 70, 0.26f),
        )

        private fun synthMenuClose(): ShortArray = concat(
            synthSweep(680f, 320f, 55, 0.24f, triangle = true),
            synthTone(293.66f, 65, 0.22f),
        )

        private fun synthTabSwitch(): ShortArray = concat(
            synthTone(740f, 26, 0.24f),
            synthTone(987.77f, 40, 0.24f),
        )

        private fun synthButtonClick(): ShortArray =
            synthSweep(1240f, 640f, 24, 0.28f, triangle = true)

        private fun synthButtonConfirm(): ShortArray = concat(
            synthTone(659.25f, 36, 0.26f),
            synthTone(987.77f, 62, 0.28f),
        )

        private fun synthButtonBack(): ShortArray = concat(
            synthTone(587.33f, 32, 0.24f),
            synthTone(440f, 52, 0.24f),
        )

        private fun synthButtonError(): ShortArray = concat(
            synthSweep(210f, 150f, 55, 0.28f, triangle = false),
            ShortArray(SAMPLE_RATE / 40),
            synthSweep(185f, 130f, 70, 0.28f, triangle = false),
        )

        private fun synthScrapCollect(): ShortArray = concat(
            mix(
                synthTone(1480f, 42, 0.24f),
                synthTone(2220f, 42, 0.18f),
            ),
            ShortArray(SAMPLE_RATE / 70),
            synthTone(1975.53f, 88, 0.26f),
        )

        private fun synthSprayPaintHiss(durationMs: Int = 185, amp: Float = 0.28f): ShortArray {
            val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
            val out = ShortArray(count)
            var state = 0x5F3759DF
            var prevNoise = 0f
            var hp = 0f
            var lp = 0f
            for (i in 0 until count) {
                state = state * 1664525 + 1013904223
                val white = ((state ushr 16) and 0xFFFF) / 32768f - 1f
                // High-pass + gentle air-valve band shaping for pressurized aerosol 'shhh'
                hp = 0.78f * (hp + white - prevNoise)
                prevNoise = white
                lp += 0.58f * (hp - lp)
                val t = i.toFloat() / count.toFloat()
                val attack = (t / 0.08f).coerceAtMost(1f)
                val release = ((1f - t) / 0.14f).coerceAtMost(1f)
                val valveMod = 0.90f + 0.10f * sin(t * 18f)
                val s = (lp * amp * attack * release * valveMod * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[i] = s.toShort()
            }
            return out
        }

        private fun synthSprayCanClack(): ShortArray {
            val hit1 = mix(
                synthSweep(2680f, 1780f, 18, 0.34f, triangle = true),
                synthTone(3420f, 14, 0.22f),
            )
            val gap = ShortArray(SAMPLE_RATE / 45) // ~22ms between double rattle ball tap
            val hit2 = mix(
                synthSweep(2350f, 1520f, 20, 0.30f, triangle = true),
                synthTone(3180f, 16, 0.18f),
            )
            return concat(hit1, gap, hit2)
        }

        private fun synthTone(hz: Float, durationMs: Int, amp: Float): ShortArray =
            synthSweep(hz, hz, durationMs, amp, triangle = true)

        private fun synthSweep(
            startHz: Float,
            endHz: Float,
            durationMs: Int,
            amp: Float,
            triangle: Boolean,
        ): ShortArray {
            val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
            val out = ShortArray(count)
            var phase = 0.0
            val attackSamples = (count * 0.08f).coerceAtLeast(1f)
            for (i in 0 until count) {
                val t = i.toFloat() / count.toFloat()
                val freq = startHz + (endHz - startHz) * t
                phase += freq.toDouble() / SAMPLE_RATE.toDouble()
                val frac = phase - phase.toLong()
                val wave = if (triangle) {
                    1.0 - 4.0 * abs(frac - 0.5)
                } else {
                    if (frac < 0.5) 0.7 else -0.7
                }
                val attack = (i / attackSamples).coerceAtMost(1f)
                val decay = exp((-3.4f * t).toDouble()).toFloat()
                val sample = (wave * amp * attack * decay * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[i] = sample.toShort()
            }
            return out
        }

        private fun concat(vararg chunks: ShortArray): ShortArray {
            val total = chunks.sumOf { it.size }
            val result = ShortArray(total)
            var offset = 0
            for (chunk in chunks) {
                chunk.copyInto(result, destinationOffset = offset)
                offset += chunk.size
            }
            return result
        }

        private fun mix(vararg layers: ShortArray): ShortArray {
            val maxLen = layers.maxOfOrNull { it.size } ?: return ShortArray(0)
            val out = ShortArray(maxLen)
            for (i in 0 until maxLen) {
                var sum = 0
                for (layer in layers) {
                    if (i < layer.size) sum += layer[i].toInt()
                }
                out[i] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return out
        }
    }
}

val LocalSoundEffectManager = staticCompositionLocalOf<SoundEffectManager?> { null }
