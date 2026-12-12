package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WeatherType(
    val label: String,
    val moraleDeltaPerSec: Double,
    val energyDeltaPerSec: Double,
    val hygieneDeltaPerSec: Double,
    val effectSummary: String,
) {
    SUNNY(
        label = "SUNNY",
        moraleDeltaPerSec = 0.25,
        energyDeltaPerSec = 0.12,
        hygieneDeltaPerSec = 0.0,
        effectSummary = "+MORALE +ENERGY",
    ),
    CLEAR(
        label = "CLEAR",
        moraleDeltaPerSec = 0.08,
        energyDeltaPerSec = 0.0,
        hygieneDeltaPerSec = 0.0,
        effectSummary = "STEADY",
    ),
    RAIN(
        label = "RAIN",
        moraleDeltaPerSec = -0.22,
        energyDeltaPerSec = -0.14,
        hygieneDeltaPerSec = -0.06,
        effectSummary = "-MORALE -ENERGY",
    ),
    SMOG(
        label = "SMOG",
        moraleDeltaPerSec = -0.16,
        energyDeltaPerSec = -0.22,
        hygieneDeltaPerSec = -0.20,
        effectSummary = "-ENERGY -HYGIENE",
    ),
    STORM(
        label = "STORM",
        moraleDeltaPerSec = -0.35,
        energyDeltaPerSec = -0.28,
        hygieneDeltaPerSec = -0.10,
        effectSummary = "--MORALE --ENERGY",
    );

    companion object {
        fun fromRaw(raw: String?): WeatherType =
            entries.firstOrNull { it.name == raw } ?: CLEAR
    }
}

enum class ItemCategory(val label: String) {
    HAT("HATS"),
    SHIRT("SHIRTS"),
    PANTS("PANTS"),
    SHOES("SHOES"),
    ACCESSORY("GEAR"),
    CONSUMABLE("CARE"),
    FURNITURE("APARTMENT");

    companion object {
        fun fromRaw(raw: String?): ItemCategory =
            entries.firstOrNull { it.name == raw } ?: ACCESSORY
    }
}

data class ShopItem(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val price: Int,
    val description: String,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val moodBonus: Int = 0,
    val energyBonus: Int = 0,
    val hungerBonus: Int = 0,
    val sleepBonus: Int = 0,
    val hygieneBonus: Int = 0,
    val comfortBonus: Int = 0,
    val starter: Boolean = false,
    val requiredKarma: Int = 0,
    val streetCredTier: String = "",
) {
    val isCleaningSupply: Boolean
        get() = category == ItemCategory.CONSUMABLE &&
            (id.startsWith("clean_") || id.startsWith("care_"))

    val isDrinkItem: Boolean
        get() = category == ItemCategory.CONSUMABLE &&
            (id.startsWith("drink_") || id == "food_cold_brew")

    val isFoodOrDrink: Boolean
        get() = category == ItemCategory.CONSUMABLE && !isCleaningSupply
}

@Keep
@IgnoreExtraProperties
data class InventorySlot(
    val itemId: String = "",
    val count: Int = 0,
) {
    val isEmpty: Boolean get() = itemId.isBlank() || count <= 0

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "itemId" to itemId.take(64),
        "count" to count.coerceIn(0, 64),
    )
}

enum class MissionType {
    SLEEP_HOURS,
    COLLECT_ITEMS,
    FEED_TIMES,
    WASH_TIMES,
    CHAIR_REST,
    RAGDOLL_PLAY,
    MINIGAME_ROUND,
    KEEP_MOOD_UP;

    companion object {
        fun fromRaw(raw: String?): MissionType =
            entries.firstOrNull { it.name == raw } ?: COLLECT_ITEMS
    }
}

@Keep
@IgnoreExtraProperties
data class DailyMission(
    val id: String = "",
    val type: String = MissionType.COLLECT_ITEMS.name,
    val title: String = "",
    val description: String = "",
    val unitLabel: String = "",
    val target: Long = 1L,
    val progress: Long = 0L,
    val rewardCoins: Long = 25L,
    val claimed: Boolean = false,
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { "m_task" }.take(64),
        "type" to type.ifBlank { MissionType.COLLECT_ITEMS.name }.take(40),
        "title" to title.ifBlank { "Mission" }.take(80),
        "description" to description.take(160),
        "unitLabel" to unitLabel.take(24),
        "target" to target.coerceIn(1L, 1000L),
        "progress" to progress.coerceIn(0L, 1000L),
        "rewardCoins" to rewardCoins.coerceIn(1L, 1000L),
        "claimed" to claimed,
    )
}

@Keep
@IgnoreExtraProperties
data class CashTransaction(
    val id: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val timestampEpochMs: Long = 0L,
    val category: String = "PAWN",
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { "tx" }.take(64),
        "title" to title.ifBlank { "Transaction" }.take(80),
        "amount" to amount.coerceIn(-10_000_000L, 10_000_000L),
        "timestampEpochMs" to timestampEpochMs.coerceAtLeast(0L),
        "category" to category.ifBlank { "PAWN" }.take(32),
    )
}

@Keep
@IgnoreExtraProperties
data class AuctionItem(
    val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val itemName: String = "",
    val itemCategory: String = "",
    val currentBid: Long = 10L,
    val buyoutPrice: Long = 100L,
    val topBidderId: String = "",
    val topBidderName: String = "",
    val expiresAtEpochMs: Long = 0L,
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "sellerId" to sellerId,
        "sellerName" to sellerName,
        "itemName" to itemName,
        "itemCategory" to itemCategory,
        "currentBid" to currentBid,
        "buyoutPrice" to buyoutPrice,
        "topBidderId" to topBidderId,
        "topBidderName" to topBidderName,
        "expiresAtEpochMs" to expiresAtEpochMs,
    )
}

@Keep
@IgnoreExtraProperties
data class KrappySave(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hunger: Double = 85.0,
    val sleep: Double = 85.0,
    val hygiene: Double = 85.0,
    val happiness: Double = 80.0,
    val energy: Double = 85.0,
    val coins: Long = 45L,
    val totalEarned: Long = 45L,
    val totalSpent: Long = 0L,
    val cashTransactions: List<CashTransaction> = emptyList(),
    val comfortRating: Long = 10L,
    val highScore: Long = 0L,
    val dayCount: Long = 1L,
    val weather: String = WeatherType.CLEAR.name,
    val equippedHatId: String = "hat_raiders_cap",
    val equippedShirtId: String = "shirt_raiders_jersey",
    val equippedPantsId: String = "pants_dark_jeans",
    val equippedShoesId: String = "shoes_retro_sneakers",
    val equippedAccessoryId: String = "acc_gold_chain",
    val ownedItemIds: List<String> = DEFAULT_OWNED_ITEMS,
    val ownedFurnitureIds: List<String> = DEFAULT_OWNED_FURNITURE,
    val storedFurnitureIds: List<String> = emptyList(),
    val lockedFurnitureIds: List<String> = emptyList(),
    val furniturePositions: Map<String, String> = emptyMap(),
    val furnitureCondition: Map<String, Double> = mapOf(
        "furn_broken_chair" to 100.0,
        "furn_mini_fridge" to 100.0,
    ),
    val fridgeSlots: List<InventorySlot> = DEFAULT_FRIDGE_SLOTS,
    val backpackSlots: List<InventorySlot> = DEFAULT_BACKPACK_SLOTS,
    val doorCondition: Double = 100.0,
    val windowCondition: Double = 100.0,
    val windowBarsInstalled: Boolean = false,
    val windowReinforcedGlass: Boolean = false,
    val lastTickEpochMs: Long = 0L,
    val dailyMissionDateKey: String = "",
    val dailyMissions: List<DailyMission> = emptyList(),
    val dailyStreak: Long = 0L,
    val dailyAllClearBonusClaimed: Boolean = false,
    val karma: Long = 0L,
    val karmaLog: List<String> = emptyList(),
    val streetCred: Long = 0L,
    val sprayedGraffitiIds: List<String> = emptyList(),
    val proScannerUnlocked: Boolean = false,
    val scannerManualPowerOff: Boolean = false,
    val autoWashUnlocked: Boolean = false,
    val unbreakableGearUnlocked: Boolean = false,
    val bigCashStashUnlocked: Boolean = false,
    val unlimitedPlaysUnlocked: Boolean = false,
    val vipPassUnlocked: Boolean = false,
    val activeApartmentTheme: String = "SLUM",
    val unlockedApartmentThemes: List<String> = listOf("SLUM"),
    val dailyMinigamePlaysDateKey: String = "",
    val dailyMinigamePlaysUsed: Int = 0,
    val scrapsCollected: Long = 0L,
    val scrapCategoryCounts: Map<String, Long> = emptyMap(),
    val minigamesCompleted: Long = 0L,
    val claimedAchievementIds: List<String> = emptyList(),
    val claimedDealIds: List<String> = emptyList(),
    val bumCollectorsCount: Int = 1,
    val raccoonCollectorsCount: Int = 1,
    val junkCartUpgradeLevel: Int = 1,
    val pendingJunkCash: Long = 0L,
    val pendingJunkCount: Long = 0L,
    val lastJunkCollectEpochMs: Long = 0L,
    val territoryBlocks: List<TerritoryBlockState> = emptyList(),
    val lastTerritoryTickEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val totalTerritoryStash: Long
        get() = territoryBlocks.sumOf { it.accumulatedCash }

    @get:Exclude
    val controlledBlocksCount: Int
        get() = territoryBlocks.count { it.isControlled }

    @get:Exclude
    val sprayedTagOnlyIds: List<String>
        get() = sprayedGraffitiIds.filter { !GraffitiStickerCatalog.isStickerId(it) }

    @get:Exclude
    val ownedStickerIds: List<String>
        get() = ownedItemIds.filter { GraffitiStickerCatalog.isStickerId(it) }

    @get:Exclude
    val appliedStickerIds: List<String>
        get() = sprayedGraffitiIds.filter { GraffitiStickerCatalog.isStickerId(it) }

    companion object {
        val DEFAULT_OWNED_ITEMS = listOf(
            "hat_raiders_cap",
            "shirt_raiders_jersey",
            "pants_dark_jeans",
            "shoes_retro_sneakers",
            "acc_gold_chain",
            "acc_police_scanner",
        )
        val DEFAULT_OWNED_FURNITURE = listOf("furn_broken_chair", "furn_mini_fridge")
        val DEFAULT_FRIDGE_SLOTS: List<InventorySlot> = List(18) { idx ->
            when (idx) {
                0 -> InventorySlot("food_dollar_slice", 2)
                1 -> InventorySlot("drink_soda_sixpack", 1)
                else -> InventorySlot()
            }
        }
        val DEFAULT_BACKPACK_SLOTS: List<InventorySlot> = List(18) { idx ->
            when (idx) {
                0 -> InventorySlot("care_soap_bar", 1)
                else -> InventorySlot()
            }
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
