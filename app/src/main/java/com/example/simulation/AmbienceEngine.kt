package com.example.simulation

import com.example.model.WeatherType

data class AmbienceMixProfile(
    val trafficIntensity: Float,
    val sirenFrequencyMultiplier: Float,
    val streetBustleIntensity: Float,
    val chopperProbability: Float,
    val reverbEchoMix: Float,
)

object AmbienceEngine {

    /**
     * Computes layered Los Angeles city noise intensities based on day progress (0.0 to 1.0) and weather condition.
     */
    fun computeAmbienceMix(dayProgress: Float, weather: WeatherType): AmbienceMixProfile {
        val hour = (dayProgress * 24f) % 24f

        // Traffic intensity curve in DTLA (peaks during morning and evening rush hours, quiet at 3am)
        val traffic = when {
            hour in 7.0..10.0 -> 0.95f // Morning rush hour
            hour in 16.0..19.0 -> 1.0f // Evening rush hour
            hour in 10.0..16.0 -> 0.75f // Daytime hustle
            hour in 19.0..23.0 -> 0.55f // Evening traffic
            else -> 0.25f // Late night 6th St quiet
        }

        // Street bustle & sidewalk chatter (busy during midday & afternoon, low at night)
        val bustle = when {
            hour in 10.0..18.0 -> 0.85f
            hour in 7.0..10.0 -> 0.65f
            hour in 18.0..22.0 -> 0.45f
            else -> 0.15f
        }

        // Police sirens & LAPD activity (frequent at night and evening in DTLA Skid Row)
        val sirenMultiplier = when {
            hour >= 20.0 || hour <= 4.0 -> 1.6f // Nighttime sirens peak
            hour in 16.0..20.0 -> 1.3f
            else -> 1.0f
        }

        // Chopper probability
        val chopperProb = if (hour >= 19.0 || hour <= 3.0) 0.08f else 0.03f

        // Weather modifiers
        val weatherTrafficMod = if (weather == WeatherType.RAIN || weather == WeatherType.STORM) 0.8f else 1.0f
        val reverb = if (weather == WeatherType.STORM) 0.9f else 0.6f

        return AmbienceMixProfile(
            trafficIntensity = (traffic * weatherTrafficMod).coerceIn(0.1f, 1.0f),
            sirenFrequencyMultiplier = sirenMultiplier,
            streetBustleIntensity = (bustle * weatherTrafficMod).coerceIn(0.1f, 1.0f),
            chopperProbability = chopperProb,
            reverbEchoMix = reverb,
        )
    }
}
