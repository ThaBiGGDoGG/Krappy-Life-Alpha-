package com.example.model

data class GameSettings(
    val masterVolume: Float = 1.0f,
    val sfxVolume: Float = 0.8f,
    val weatherVolume: Float = 0.8f,
    val radioVolume: Float = 0.85f,
    val muteAll: Boolean = false,
    val streamerSafeAudio: Boolean = false,
    val backgroundScannerEnabled: Boolean = true,
    val screenShakeAndFlashEnabled: Boolean = true,
    val crtScanlinesEnabled: Boolean = false,
    val scannerAutoExpand: Boolean = true,
    val scannerColorThemeId: String = "SPECTRUM",
    val scannerNeonGlowEnabled: Boolean = true,
    val discordWebhookUrl: String = "",
    val discordAutoSync: Boolean = false,
)
