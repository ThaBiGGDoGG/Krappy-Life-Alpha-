package com.example.model

import android.content.Context

enum class VisualStyleMode(
    val displayTitle: String,
    val chipLabel: String,
    val description: String,
) {
    CLEAN(
        displayTitle = "CLEAN (NO SCAN LINES)",
        chipLabel = "OFF",
        description = "Crisp modern UI with scan lines removed",
    ),
    SCAN_LINES(
        displayTitle = "SCAN LINES",
        chipLabel = "SCAN LINES",
        description = "Horizontal CRT raster scanlines & beam sweep",
    ),
    RETRO(
        displayTitle = "RETRO CRT",
        chipLabel = "RETRO",
        description = "1990s phosphor CRT tint, vignette & arcade warmth",
    ),
    PIXEL(
        displayTitle = "PIXEL 8-BIT",
        chipLabel = "PIXEL",
        description = "Sharp pixel corners, 8-bit grid & bold pixel HUD",
    );

    companion object {
        fun fromRaw(raw: String?): VisualStyleMode =
            entries.firstOrNull { it.name == raw } ?: CLEAN
    }
}

data class GameSettings(
    val masterVolume: Float = 1.0f,
    val sfxVolume: Float = 0.8f,
    val weatherVolume: Float = 0.8f,
    val radioVolume: Float = 0.85f,
    val muteAll: Boolean = false,
    val streamerSafeAudio: Boolean = false,
    val backgroundScannerEnabled: Boolean = true,
    val screenShakeAndFlashEnabled: Boolean = true,
    val visualStyle: VisualStyleMode = VisualStyleMode.CLEAN,
    val scannerAutoExpand: Boolean = true,
    val scannerColorThemeId: String = "SPECTRUM",
    val scannerNeonGlowEnabled: Boolean = true,
    val discordWebhookUrl: String = "",
    val discordAutoSync: Boolean = false,
) {
    val crtScanlinesEnabled: Boolean
        get() = visualStyle == VisualStyleMode.SCAN_LINES || visualStyle == VisualStyleMode.RETRO
}

object GameSettingsStore {
    private const val PREFS_NAME = "krappy_display_audio_prefs"
    private const val KEY_VISUAL_STYLE = "visual_style_mode"
    private const val KEY_MASTER_VOL = "master_volume"
    private const val KEY_SFX_VOL = "sfx_volume"
    private const val KEY_WEATHER_VOL = "weather_volume"
    private const val KEY_RADIO_VOL = "radio_volume"
    private const val KEY_MUTE_ALL = "mute_all"
    private const val KEY_STREAMER_SAFE = "streamer_safe_audio"
    private const val KEY_BG_SCANNER = "background_scanner_enabled"
    private const val KEY_SHAKE_FLASH = "screen_shake_flash_enabled"

    fun load(
        context: Context,
        discordWebhookUrl: String = "",
        discordAutoSync: Boolean = false,
    ): GameSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return GameSettings(
            masterVolume = prefs.getFloat(KEY_MASTER_VOL, 1.0f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOL, 0.8f).coerceIn(0f, 1f),
            weatherVolume = prefs.getFloat(KEY_WEATHER_VOL, 0.8f).coerceIn(0f, 1f),
            radioVolume = prefs.getFloat(KEY_RADIO_VOL, 0.85f).coerceIn(0f, 1f),
            muteAll = prefs.getBoolean(KEY_MUTE_ALL, false),
            streamerSafeAudio = prefs.getBoolean(KEY_STREAMER_SAFE, false),
            backgroundScannerEnabled = prefs.getBoolean(KEY_BG_SCANNER, true),
            screenShakeAndFlashEnabled = prefs.getBoolean(KEY_SHAKE_FLASH, true),
            visualStyle = VisualStyleMode.fromRaw(prefs.getString(KEY_VISUAL_STYLE, VisualStyleMode.CLEAN.name)),
            discordWebhookUrl = discordWebhookUrl,
            discordAutoSync = discordAutoSync,
        )
    }

    fun save(context: Context, settings: GameSettings) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_VISUAL_STYLE, settings.visualStyle.name)
            .putFloat(KEY_MASTER_VOL, settings.masterVolume)
            .putFloat(KEY_SFX_VOL, settings.sfxVolume)
            .putFloat(KEY_WEATHER_VOL, settings.weatherVolume)
            .putFloat(KEY_RADIO_VOL, settings.radioVolume)
            .putBoolean(KEY_MUTE_ALL, settings.muteAll)
            .putBoolean(KEY_STREAMER_SAFE, settings.streamerSafeAudio)
            .putBoolean(KEY_BG_SCANNER, settings.backgroundScannerEnabled)
            .putBoolean(KEY_SHAKE_FLASH, settings.screenShakeAndFlashEnabled)
            .apply()
    }
}
