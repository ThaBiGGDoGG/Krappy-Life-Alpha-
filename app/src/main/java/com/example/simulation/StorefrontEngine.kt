package com.example.simulation

import com.example.model.KrappySave

data class StoreProduct(
    val id: String,
    val name: String,
    val priceUsd: String,
    val description: String,
    val isMicroUpgrade: Boolean,
    val coinEquivalent: Long,
)

object StorefrontEngine {

    val PRODUCTS = listOf(
        StoreProduct(
            id = "upgrade_pro_scanner",
            name = "Pro Scanner Battery",
            priceUsd = "$9.99",
            description = "Permanent infinite scanner battery (0% drain, always ON unless manually turned off) & threat lock.",
            isMicroUpgrade = false,
            coinEquivalent = 2500L,
        ),
        StoreProduct(
            id = "upgrade_auto_wash",
            name = "Auto-Wash & Workout Boost",
            priceUsd = "$0.99",
            description = "Passively slows Hygiene decay and boosts Gym workout efficiency by 50%.",
            isMicroUpgrade = true,
            coinEquivalent = 300L,
        ),
        StoreProduct(
            id = "upgrade_unbreakable_gear",
            name = "Unbreakable Gear Kit",
            priceUsd = "$0.99",
            description = "Reinforces apartment furniture, entry door, and windows so they never break.",
            isMicroUpgrade = true,
            coinEquivalent = 300L,
        ),
        StoreProduct(
            id = "upgrade_big_cash_stash",
            name = "Big Hustler Cash Stash",
            priceUsd = "$0.99",
            description = "Instant cash injection of +500 Street Bucks to fund your Skid Row empire.",
            isMicroUpgrade = true,
            coinEquivalent = 500L,
        ),
        StoreProduct(
            id = "upgrade_unlimited_plays",
            name = "Unlimited Daily Plays",
            priceUsd = "$0.99",
            description = "Removes all daily minigame limits and cooldowns for endless hustle payouts.",
            isMicroUpgrade = true,
            coinEquivalent = 300L,
        ),
        StoreProduct(
            id = "pass_vip_ad_free",
            name = "VIP Priority Pass",
            priceUsd = "$0.99",
            description = "Grants lifetime priority access and 2x bonus cash rewards across all activities.",
            isMicroUpgrade = true,
            coinEquivalent = 350L,
        ),
    )

    val APARTMENT_THEMES = listOf(
        ThemeOption("SLUM", "Skid Row Slum", "Classic 240 E 6th St concrete and cardboard walls.", 0L, "#181A20"),
        ThemeOption("NEON_LOFT", "DTLA Neon Loft", "Acid rain green lighting, brick walls, and cyberpunk neon trim.", 500L, "#0F2E23"),
        ThemeOption("PENTHOUSE_WATCH_LOUNGE", "Skyscraper Penthouse", "High-rise glass windows overlooking DTLA skyline and jumbotron.", 1500L, "#102030"),
        ThemeOption("UNDERGROUND_BUNKER", "Terminal Bunker", "Reinforced steel blast doors and emergency radio racks.", 2500L, "#1C1917"),
    )

    fun applyPurchase(save: KrappySave, productId: String, nowMs: Long): KrappySave {
        return when (productId) {
            "upgrade_pro_scanner" -> save.copy(
                proScannerUnlocked = true,
                scannerManualPowerOff = false,
                updatedAt = com.google.firebase.Timestamp(nowMs / 1000, 0),
            )
            "upgrade_auto_wash" -> save.copy(autoWashUnlocked = true)
            "upgrade_unbreakable_gear" -> save.copy(
                unbreakableGearUnlocked = true,
                doorCondition = 100.0,
                windowCondition = 100.0,
            )
            "upgrade_big_cash_stash" -> save.copy(
                bigCashStashUnlocked = true,
                coins = save.coins + 500L,
                totalEarned = save.totalEarned + 500L,
            )
            "upgrade_unlimited_plays" -> save.copy(unlimitedPlaysUnlocked = true)
            "pass_vip_ad_free" -> save.copy(vipPassUnlocked = true)
            else -> save
        }
    }

    fun applyThemePurchase(save: KrappySave, themeId: String): KrappySave {
        val theme = APARTMENT_THEMES.firstOrNull { it.id == themeId } ?: return save
        if (save.coins < theme.costCoins && !save.unlockedApartmentThemes.contains(themeId)) return save
        val newCoins = if (save.unlockedApartmentThemes.contains(themeId)) save.coins else save.coins - theme.costCoins
        val newThemes = if (save.unlockedApartmentThemes.contains(themeId)) save.unlockedApartmentThemes else save.unlockedApartmentThemes + themeId
        return save.copy(
            coins = newCoins.coerceAtLeast(0L),
            unlockedApartmentThemes = newThemes,
            activeApartmentTheme = themeId,
        )
    }
}

data class ThemeOption(
    val id: String,
    val name: String,
    val description: String,
    val costCoins: Long,
    val primaryHex: String,
)
