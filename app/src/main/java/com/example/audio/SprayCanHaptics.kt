package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Tactile haptic feedback controller simulating the mechanical trigger click,
 * mixing-ball rattle, and pressurized aerosol nozzle buzz of a spray-paint can.
 */
class SprayCanHaptics(
    context: Context? = null,
    private val hostView: View? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val dispatchHaptic: ((isClack: Boolean) -> Boolean)? = null,
) {
    private val vibrator: Vibrator? = context?.let { resolveVibrator(it) }
    private var lastNozzlePulseAtMs: Long = 0L
    private var lastClackPulseAtMs: Long = 0L

    /**
     * Textured pressurized-aerosol vibration pulse played on screen press & continuous drag.
     * Throttled by [NOZZLE_COOLDOWN_MS] so held/dragged presses feel like a steady spray hiss.
     */
    fun triggerNozzlePulse(): Boolean {
        val now = clockMs()
        if (now - lastNozzlePulseAtMs < NOZZLE_COOLDOWN_MS) return false
        lastNozzlePulseAtMs = now

        if (dispatchHaptic != null) {
            return dispatchHaptic.invoke(false)
        }
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            vibrateNozzleWaveform(vib)
            return true
        }
        return hostView?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) ?: false
    }

    /**
     * Sharp mechanical mixing-ball / nozzle-valve click pulse played on initial press or clack cue.
     */
    fun triggerCanClackPulse(): Boolean {
        val now = clockMs()
        if (now - lastClackPulseAtMs < CLACK_COOLDOWN_MS) return false
        lastClackPulseAtMs = now

        if (dispatchHaptic != null) {
            return dispatchHaptic.invoke(true)
        }
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            vibrateClackImpulse(vib)
            return true
        }
        return hostView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) ?: false
    }

    /**
     * Immediately halts any ongoing spray-can vibration when the finger leaves the screen.
     */
    fun stop() {
        runCatching { vibrator?.cancel() }
    }

    private fun vibrateNozzleWaveform(vib: Vibrator) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vib.hasAmplitudeControl()) {
                    // Micro-flutter waveform simulating pressurized paint mist rushing past the nozzle
                    val effect = VibrationEffect.createWaveform(
                        NOZZLE_TIMINGS_MS,
                        NOZZLE_AMPLITUDES,
                        -1,
                    )
                    vib.vibrate(effect)
                } else {
                    vib.vibrate(VibrationEffect.createOneShot(26L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(26L)
            }
        }
    }

    private fun vibrateClackImpulse(vib: Vibrator) {
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val amp = if (vib.hasAmplitudeControl()) 195 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(24L, amp))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(24L)
                }
            }
        }
    }

    companion object {
        const val NOZZLE_COOLDOWN_MS = 85L
        const val CLACK_COOLDOWN_MS = 130L
        val NOZZLE_TIMINGS_MS = longArrayOf(0L, 18L, 10L, 22L, 10L, 18L)
        val NOZZLE_AMPLITUDES = intArrayOf(0, 74, 30, 96, 36, 68)

        private fun resolveVibrator(context: Context): Vibrator? {
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            }.getOrNull()
        }
    }
}
