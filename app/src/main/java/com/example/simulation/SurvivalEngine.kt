package com.example.simulation

import com.example.model.CashTransaction
import com.example.model.GraffitiCatalog
import com.example.model.GraffitiStickerCatalog
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.model.WeatherType
import kotlin.math.min
import kotlin.math.roundToLong

object SurvivalEngine {

    const val WEATHER_PHASE_SECONDS = 120
    const val WINDOW_BARS_COST = 45L
    const val WINDOW_REINFORCED_COST = 35L
    private const val HUNGER_DECAY_PER_SEC = 0.048
    private const val SLEEP_DECAY_PER_SEC = 0.040
    private const val HYGIENE_DECAY_PER_SEC = 0.030

    fun isKnockedOut(save: KrappySave): Boolean {
        return save.energy <= 0.5 && (save.hunger <= 5.0 || save.sleep <= 5.0 || save.happiness <= 5.0)
    }

    data class SurvivalRates(
        val hungerPerSec: Double,
        val sleepPerSec: Double,
        val hygienePerSec: Double,
        val moodPerSec: Double,
        val energyPerSec: Double,
    )

    fun computeRates(
        save: KrappySave,
        isSleeping: Boolean,
        isSittingOnChair: Boolean,
    ): SurvivalRates {
        val weather = WeatherType.fromRaw(save.weather)
        val comfortMitigation = (save.comfortRating.coerceIn(0L, 100L) / 100.0) * 0.60
        val hasPlant = save.ownedFurnitureIds.contains("furn_potted_plant")
        val hasBoombox = save.ownedFurnitureIds.contains("furn_boombox")
        val hasFuton = save.ownedFurnitureIds.contains("furn_futon")
        val hasAirMattress = save.ownedFurnitureIds.contains("furn_air_mattress")
        val hasIronBed = save.ownedFurnitureIds.contains("furn_iron_frame_bed")
        val hasAnyBed = hasFuton || hasAirMattress || hasIronBed
        val hasTv = save.ownedFurnitureIds.contains("furn_arcade_tv") ||
            save.ownedFurnitureIds.contains("furn_smart_tv")
        val hasFridge = save.ownedFurnitureIds.contains("furn_mini_fridge")
        val hasMicrowave = save.ownedFurnitureIds.contains("furn_microwave")
        val hasBoxFan = save.ownedFurnitureIds.contains("furn_box_fan")
        val hasStereoDeck = save.ownedFurnitureIds.contains("furn_stereo_deck")
        val hasTurntable = save.ownedFurnitureIds.contains("furn_turntable")
        val hasGamingPc = save.ownedFurnitureIds.contains("furn_gaming_pc")
        val hasTrashCan = save.ownedFurnitureIds.contains("furn_trash_can")
        val hasExtraLights = save.ownedFurnitureIds.contains("furn_floor_lamp") ||
            save.ownedFurnitureIds.contains("furn_lava_lamp") ||
            save.ownedFurnitureIds.contains("furn_neon_sign")
        val hasClock = save.ownedFurnitureIds.contains("furn_wall_clock") ||
            save.ownedFurnitureIds.contains("furn_neon_clock") ||
            save.ownedFurnitureIds.contains("furn_alarm_radio")

        val fridgeMitigation = if (hasFridge) 0.80 else 1.0
        val hungerRate = -HUNGER_DECAY_PER_SEC * fridgeMitigation * (if (isSleeping) 0.45 else 1.0)
        val sleepRate = if (isSleeping) {
            when {
                hasIronBed -> 5.0
                hasFuton -> 4.2
                hasAirMattress -> 3.6
                else -> 2.8
            }
        } else {
            -SLEEP_DECAY_PER_SEC * (if (isSittingOnChair) 0.50 else 1.0)
        }
        val smogFactor = when {
            weather == WeatherType.SMOG && hasPlant && hasBoxFan -> 0.12
            weather == WeatherType.SMOG && (hasPlant || hasBoxFan) -> 0.22
            else -> 0.34
        }
        val smogExtra = weather.hygieneDeltaPerSec * smogFactor
        val trashHygieneFactor = if (hasTrashCan) 0.78 else 1.0
        val hygieneRate = -HYGIENE_DECAY_PER_SEC * trashHygieneFactor + smogExtra

        var moodDeltaPerSec = 0.0
        var energyDeltaPerSec = 0.0

        // Gentle hunger-driven energy drain when below 75% hunger; sharper drop when starving (<30%)
        if (!isSleeping && save.hunger < 75.0) {
            val hungerDeficit = (75.0 - save.hunger) / 75.0
            energyDeltaPerSec -= 0.11 * hungerDeficit
        }
        if (save.hunger < 30.0) {
            val severity = (30.0 - save.hunger) / 30.0
            moodDeltaPerSec -= 0.10 + 0.22 * severity
            energyDeltaPerSec -= 0.16 + 0.36 * severity
        }
        if (save.sleep < 30.0 && !isSleeping) {
            val severity = (30.0 - save.sleep) / 30.0
            moodDeltaPerSec -= 0.09 + 0.20 * severity
            energyDeltaPerSec -= 0.12 + 0.24 * severity
        }
        if (save.hygiene < 30.0) {
            val severity = (30.0 - save.hygiene) / 30.0
            moodDeltaPerSec -= 0.08 + 0.18 * severity
            energyDeltaPerSec -= 0.06 + 0.14 * severity
        }

        val hasShades = save.equippedAccessoryId == "acc_shades"
        val hasIncense = save.equippedAccessoryId == "acc_herbal_incense"
        val extraMoraleShield = (if (hasShades) 0.15 else 0.0) + (if (hasIncense) 0.15 else 0.0)
        val totalMoraleShield = (comfortMitigation + extraMoraleShield).coerceAtMost(0.85)
        val fanEnergyShield = (comfortMitigation + (if (hasBoxFan) 0.15 else 0.0)).coerceAtMost(0.85)

        val weatherMorale = if (weather.moraleDeltaPerSec < 0) {
            weather.moraleDeltaPerSec * 0.32 * (1.0 - totalMoraleShield)
        } else {
            weather.moraleDeltaPerSec * 0.70
        }
        val weatherEnergy = if (weather.energyDeltaPerSec < 0) {
            weather.energyDeltaPerSec * 0.32 * (1.0 - fanEnergyShield)
        } else {
            weather.energyDeltaPerSec * 0.70
        }

        moodDeltaPerSec += weatherMorale
        energyDeltaPerSec += weatherEnergy

        if (isSleeping) {
            val sleepHungerMultiplier = if (save.hunger < 25.0) 0.35 else 1.0
            energyDeltaPerSec += when {
                hasIronBed -> 3.6
                hasAnyBed -> 2.9
                else -> 1.9
            } * sleepHungerMultiplier
        } else if (isSittingOnChair) {
            energyDeltaPerSec -= 0.012
            moodDeltaPerSec += 0.10
        } else {
            energyDeltaPerSec -= 0.036
        }

        if (hasBoombox) moodDeltaPerSec += 0.08
        if (hasTv) moodDeltaPerSec += 0.08
        if (hasMicrowave) moodDeltaPerSec += 0.04
        if (hasStereoDeck) moodDeltaPerSec += 0.10
        if (hasTurntable) moodDeltaPerSec += 0.09
        if (hasGamingPc) moodDeltaPerSec += 0.10
        if (hasExtraLights) moodDeltaPerSec += 0.05
        if (hasClock) moodDeltaPerSec += 0.04
        if (save.ownedFurnitureIds.contains("furn_street_shrine")) moodDeltaPerSec += 0.12
        if (save.equippedAccessoryId == "acc_headphones") moodDeltaPerSec += 0.06
        if (save.equippedAccessoryId == "acc_bubblegum") moodDeltaPerSec += 0.05
        if (save.equippedAccessoryId == "acc_brass_dogtags") moodDeltaPerSec += 0.08

        // Busted street window exposes Krappy's 1st-floor unit to Downtown LA weather, smog & street noise
        if (save.windowCondition < 45.0) {
            val badWeather = weather == WeatherType.RAIN || weather == WeatherType.STORM || weather == WeatherType.SMOG
            moodDeltaPerSec -= if (badWeather) 0.11 else 0.06
            energyDeltaPerSec -= if (badWeather) 0.06 else 0.03
        }
        // Kicked-in or broken apartment door compromises security & draft warmth
        if (save.doorCondition < 45.0) {
            moodDeltaPerSec -= 0.05
            energyDeltaPerSec -= 0.03
        }

        val brokenWindowHygieneDrain = if (save.windowCondition < 45.0) {
            if (weather == WeatherType.RAIN || weather == WeatherType.STORM || weather == WeatherType.SMOG) -0.045 else -0.020
        } else {
            0.0
        }

        return SurvivalRates(
            hungerPerSec = hungerRate,
            sleepPerSec = sleepRate,
            hygienePerSec = hygieneRate + brokenWindowHygieneDrain,
            moodPerSec = moodDeltaPerSec,
            energyPerSec = energyDeltaPerSec,
        )
    }

    data class FurnitureWearProfile(
        val wearPerSec: Double,
        val tierLabel: String,
        val wearSpeedLabel: String,
        val fullRepairCost: Long,
        val impactMultiplier: Double,
    )

    private val FURNITURE_WEAR_PROFILES: Map<String, FurnitureWearProfile> = mapOf(
        // Fragile / Weak Items — wear quickly & need frequent repairs
        "furn_broken_chair" to FurnitureWearProfile(0.0110, "FRAGILE", "FAST WEAR", 8L, 1.25),
        "furn_air_mattress" to FurnitureWearProfile(0.0095, "FRAGILE", "FAST WEAR", 10L, 1.25),
        "furn_lava_lamp" to FurnitureWearProfile(0.0085, "FRAGILE", "FAST WEAR", 11L, 1.20),
        "furn_potted_plant" to FurnitureWearProfile(0.0078, "FRAGILE", "FAST WEAR", 9L, 1.15),
        "furn_crate_lamp" to FurnitureWearProfile(0.0072, "LIGHT", "QUICK WEAR", 10L, 1.15),

        // Light / Moderate Everyday Items
        "furn_neon_sign" to FurnitureWearProfile(0.0062, "LIGHT", "QUICK WEAR", 14L, 1.12),
        "furn_wall_clock" to FurnitureWearProfile(0.0056, "LIGHT", "QUICK WEAR", 8L, 1.10),
        "furn_box_fan" to FurnitureWearProfile(0.0052, "MODERATE", "MED WEAR", 10L, 1.05),
        "furn_futon" to FurnitureWearProfile(0.0048, "MODERATE", "MED WEAR", 14L, 1.00),
        "furn_boombox" to FurnitureWearProfile(0.0044, "MODERATE", "MED WEAR", 12L, 1.00),
        "furn_neon_clock" to FurnitureWearProfile(0.0042, "MODERATE", "MED WEAR", 11L, 1.00),
        "furn_alarm_radio" to FurnitureWearProfile(0.0038, "MODERATE", "MED WEAR", 10L, 0.98),
        "furn_floor_lamp" to FurnitureWearProfile(0.0035, "MODERATE", "MED WEAR", 11L, 0.95),

        // Solid / Durable Electronics
        "furn_microwave" to FurnitureWearProfile(0.0028, "DURABLE", "SLOW WEAR", 14L, 0.85),
        "furn_turntable" to FurnitureWearProfile(0.0026, "DURABLE", "SLOW WEAR", 16L, 0.85),
        "furn_arcade_tv" to FurnitureWearProfile(0.0023, "DURABLE", "SLOW WEAR", 18L, 0.82),
        "furn_stereo_deck" to FurnitureWearProfile(0.0021, "DURABLE", "SLOW WEAR", 16L, 0.80),
        "furn_gaming_pc" to FurnitureWearProfile(0.0019, "DURABLE", "SLOW WEAR", 22L, 0.78),
        "furn_smart_tv" to FurnitureWearProfile(0.0017, "DURABLE", "SLOW WEAR", 20L, 0.78),

        // Heavy-Duty Appliances & Reinforced Steel — last a long time before needing full repair
        "furn_trash_can" to FurnitureWearProfile(0.00085, "HEAVY-DUTY", "LONG LIFE", 9L, 0.60),
        "furn_mini_fridge" to FurnitureWearProfile(0.00075, "HEAVY-DUTY", "LONG LIFE", 18L, 0.55),
        "furn_street_shrine" to FurnitureWearProfile(0.00070, "HEAVY-DUTY", "LONG LIFE", 20L, 0.55),
        "furn_iron_frame_bed" to FurnitureWearProfile(0.00065, "HEAVY-DUTY", "LONG LIFE", 22L, 0.50),
    )

    fun furnitureWearProfile(itemId: String, item: ShopItem? = null): FurnitureWearProfile {
        FURNITURE_WEAR_PROFILES[itemId]?.let { return it }
        val price = item?.price ?: 60
        return when {
            price >= 140 -> FurnitureWearProfile(0.0018, "DURABLE", "SLOW WEAR", 18L, 0.80)
            price >= 80 -> FurnitureWearProfile(0.0034, "MODERATE", "MED WEAR", 14L, 0.95)
            else -> FurnitureWearProfile(0.0058, "LIGHT", "QUICK WEAR", 10L, 1.10)
        }
    }

    fun furnitureWearRatePerSec(
        itemId: String,
        save: KrappySave,
        item: ShopItem? = null,
    ): Double {
        if (save.unbreakableGearUnlocked) return 0.0
        val base = furnitureWearProfile(itemId, item).wearPerSec
        return if (itemId in save.storedFurnitureIds) base * 0.25 else base
    }

    fun repairCostForFurniture(
        itemId: String,
        condition: Double,
        item: ShopItem? = null,
    ): Long {
        if (condition >= 99.0) return 0L
        val profile = furnitureWearProfile(itemId, item)
        val damageFraction = ((100.0 - condition).coerceIn(0.0, 100.0)) / 100.0
        return (damageFraction * profile.fullRepairCost)
            .roundToLong()
            .coerceIn(3L, profile.fullRepairCost)
    }

    /**
     * Advances item wear according to each furniture item's individual durability profile.
     * Weaker items wear down faster and need earlier repairs; heavy-duty items like the fridge
     * last much longer before requiring full repairs.
     */
    fun tickFurnitureWear(save: KrappySave, dtSeconds: Double, catalog: List<ShopItem> = emptyList()): KrappySave {
        if (save.ownedFurnitureIds.isEmpty() || dtSeconds <= 0.0 || save.unbreakableGearUnlocked) return save
        val byId = if (catalog.isEmpty()) emptyMap() else catalog.associateBy { it.id }
        val conds = save.furnitureCondition.toMutableMap()
        var changed = false
        for (id in save.ownedFurnitureIds) {
            val current = conds[id] ?: 100.0
            if (current > 0.0) {
                val wearPerSec = furnitureWearRatePerSec(id, save, byId[id])
                if (wearPerSec <= 0.0) continue
                val next = (current - wearPerSec * dtSeconds).coerceAtLeast(0.0)
                if (next != current) {
                    conds[id] = next
                    changed = true
                }
            }
        }
        if (!changed) return save
        val newComfort = calculateComfort(save.ownedFurnitureIds, catalog, conds)
        return save.copy(
            furnitureCondition = conds,
            comfortRating = newComfort,
        )
    }

    fun tickSurvival(
        save: KrappySave,
        dtSeconds: Double,
        isSleeping: Boolean,
        isSittingOnChair: Boolean,
        nowEpochMs: Long,
        catalog: List<ShopItem> = emptyList(),
    ): KrappySave {
        if (dtSeconds <= 0.0) return save
        val cappedDt = min(dtSeconds, 600.0)
        val wornSave = tickFurnitureWear(save, cappedDt, catalog)
        val rates = computeRates(wornSave, isSleeping, isSittingOnChair)

        val hunger = (wornSave.hunger + rates.hungerPerSec * cappedDt).coerceIn(0.0, 100.0)
        val sleep = (wornSave.sleep + rates.sleepPerSec * cappedDt).coerceIn(0.0, 100.0)
        val hygiene = (wornSave.hygiene + rates.hygienePerSec * cappedDt).coerceIn(0.0, 100.0)
        val happiness = (wornSave.happiness + rates.moodPerSec * cappedDt).coerceIn(0.0, 100.0)
        val energy = (wornSave.energy + rates.energyPerSec * cappedDt).coerceIn(0.0, 100.0)

        return wornSave.copy(
            hunger = hunger,
            sleep = sleep,
            hygiene = hygiene,
            happiness = happiness,
            energy = energy,
            lastTickEpochMs = nowEpochMs,
        )
    }

    fun applyQuickFeed(save: KrappySave): KrappySave {
        val fridgeBonus = if (save.ownedFurnitureIds.contains("furn_mini_fridge")) 6.0 else 0.0
        val microBonus = if (save.ownedFurnitureIds.contains("furn_microwave")) 5.0 else 0.0
        return save.copy(
            hunger = (save.hunger + 16.0 + fridgeBonus + microBonus).coerceIn(0.0, 100.0),
            happiness = (save.happiness + 6.0 + (if (microBonus > 0) 3.0 else 0.0)).coerceIn(0.0, 100.0),
        )
    }

    fun applyConsumeItem(save: KrappySave, item: ShopItem): KrappySave {
        val microBonus = if (item.isFoodOrDrink && !item.isDrinkItem && save.ownedFurnitureIds.contains("furn_microwave")) {
            6.0
        } else {
            0.0
        }
        return save.copy(
            hunger = (save.hunger + item.hungerBonus + microBonus).coerceIn(0.0, 100.0),
            sleep = save.sleep,
            hygiene = (save.hygiene + item.hygieneBonus).coerceIn(0.0, 100.0),
            happiness = (save.happiness + item.moodBonus).coerceIn(0.0, 100.0),
            energy = (save.energy + item.energyBonus).coerceIn(0.0, 100.0),
        )
    }

    fun applyQuickWash(save: KrappySave): KrappySave {
        return save.copy(
            hygiene = (save.hygiene + 34.0).coerceIn(0.0, 100.0),
            happiness = (save.happiness + 9.0).coerceIn(0.0, 100.0),
        )
    }

    fun applyPokeReaction(save: KrappySave): KrappySave {
        val moodChange = if (save.energy > 20.0) 3.5 else -2.0
        return save.copy(
            happiness = (save.happiness + moodChange).coerceIn(0.0, 100.0),
            energy = (save.energy - 0.4).coerceIn(0.0, 100.0),
        )
    }

    fun applyThrowReaction(save: KrappySave, highSpeed: Boolean): KrappySave {
        val moodBoost = if (highSpeed) 6.5 else 3.0
        return save.copy(
            happiness = (save.happiness + moodBoost).coerceIn(0.0, 100.0),
            energy = (save.energy - 1.0).coerceIn(0.0, 100.0),
        )
    }

    fun applyPoseRelaxation(save: KrappySave): KrappySave {
        return save.copy(
            happiness = (save.happiness + 4.5).coerceIn(0.0, 100.0),
            energy = (save.energy + 2.5).coerceIn(0.0, 100.0),
        )
    }

    fun computeDynamicPawnPrice(item: ShopItem, save: KrappySave): Int {
        val weatherMod = when (WeatherType.fromRaw(save.weather)) {
            WeatherType.RAIN -> 0.10
            WeatherType.STORM -> 0.15
            WeatherType.SMOG -> 0.05
            WeatherType.SUNNY -> -0.10
            WeatherType.CLEAR -> -0.05
        }
        val karmaMod = when {
            save.karma >= 25L -> -0.10
            save.karma <= -10L -> 0.12
            else -> 0.0
        }
        val daySwing = if (save.dayCount % 2L == 0L) -0.05 else 0.05
        val multiplier = (1.0 + weatherMod + karmaMod + daySwing).coerceIn(0.75, 1.30)
        return kotlin.math.round(item.price * multiplier).toInt().coerceAtLeast(10)
    }

    fun applyPawnPurchase(
        save: KrappySave,
        item: ShopItem,
        catalog: List<ShopItem>,
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave? {
        if (item.category != ItemCategory.FURNITURE) return null
        if (save.ownedFurnitureIds.contains(item.id)) return null
        val dynamicPrice = computeDynamicPawnPrice(item, save).toLong()
        if (save.coins < dynamicPrice) return null
        val afterPay = recordTransaction(save, "Pawned ${item.name}", -dynamicPrice, "PAWN", nowMs)
        val updatedFurniture = (afterPay.ownedFurnitureIds + item.id).distinct()
        val updatedConds = afterPay.furnitureCondition + (item.id to 100.0)
        val newComfort = calculateComfort(updatedFurniture, catalog, updatedConds)
        return afterPay.copy(
            ownedFurnitureIds = updatedFurniture,
            storedFurnitureIds = afterPay.storedFurnitureIds.filterNot { it == item.id },
            furnitureCondition = updatedConds,
            comfortRating = newComfort,
            happiness = (afterPay.happiness + item.moodBonus.coerceAtLeast(2)).coerceIn(0.0, 100.0),
        )
    }

    fun applyRevive(save: KrappySave): KrappySave {
        return save.copy(
            hunger = save.hunger.coerceAtLeast(50.0),
            sleep = save.sleep.coerceAtLeast(50.0),
            hygiene = save.hygiene.coerceAtLeast(50.0),
            happiness = save.happiness.coerceAtLeast(45.0),
            energy = save.energy.coerceAtLeast(55.0),
        )
    }

    fun recordTransaction(
        save: KrappySave,
        title: String,
        amount: Long,
        category: String = "PAWN",
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave {
        val newCoins = (save.coins + amount).coerceAtLeast(0L)
        val newEarned = if (amount > 0) save.totalEarned + amount else save.totalEarned
        val newSpent = if (amount < 0) save.totalSpent + (-amount) else save.totalSpent
        val tx = CashTransaction(
            id = "tx_${nowMs}_${save.cashTransactions.size}",
            title = title,
            amount = amount,
            timestampEpochMs = nowMs,
            category = category,
        )
        val updatedList = (listOf(tx) + save.cashTransactions).take(30)
        return save.copy(
            coins = newCoins,
            totalEarned = newEarned,
            totalSpent = newSpent,
            cashTransactions = updatedList,
        )
    }

    fun applyPurchase(
        save: KrappySave,
        item: ShopItem,
        catalog: List<ShopItem>,
    ): KrappySave? {
        if (!KarmaEngine.isItemUnlocked(save, item)) return null
        if (save.coins < item.price) return null

        val txLabel = if (item.isFoodOrDrink) {
            "Stocked Fridge: ${item.name}"
        } else if (item.isCleaningSupply) {
            "Bought Supply: ${item.name}"
        } else {
            "Bought ${item.name}"
        }
        val afterPay = recordTransaction(save, txLabel, -item.price.toLong(), "SHOP")

        return when (item.category) {
            ItemCategory.CONSUMABLE -> {
                if (item.isFoodOrDrink) {
                    val fridgeAdd = InventoryEngine.addItem(
                        slots = afterPay.fridgeSlots,
                        capacity = InventoryEngine.FRIDGE_CAPACITY,
                        itemId = item.id,
                        amount = 1,
                    )
                    if (fridgeAdd.added > 0) {
                        afterPay.copy(fridgeSlots = fridgeAdd.slots)
                    } else {
                        val bagAdd = InventoryEngine.addItem(
                            slots = afterPay.backpackSlots,
                            capacity = InventoryEngine.BACKPACK_CAPACITY,
                            itemId = item.id,
                            amount = 1,
                        )
                        if (bagAdd.added > 0) afterPay.copy(backpackSlots = bagAdd.slots) else null
                    }
                } else {
                    val bagAdd = InventoryEngine.addItem(
                        slots = afterPay.backpackSlots,
                        capacity = InventoryEngine.BACKPACK_CAPACITY,
                        itemId = item.id,
                        amount = 1,
                    )
                    if (bagAdd.added > 0) afterPay.copy(backpackSlots = bagAdd.slots) else null
                }
            }
            ItemCategory.FURNITURE -> {
                if (save.ownedFurnitureIds.contains(item.id)) return null
                val updatedFurniture = (save.ownedFurnitureIds + item.id).distinct()
                val updatedConds = afterPay.furnitureCondition + (item.id to 100.0)
                val newComfort = calculateComfort(updatedFurniture, catalog, updatedConds)
                afterPay.copy(
                    ownedFurnitureIds = updatedFurniture,
                    furnitureCondition = updatedConds,
                    comfortRating = newComfort,
                    happiness = (afterPay.happiness + item.moodBonus).coerceIn(0.0, 100.0),
                )
            }
            else -> {
                if (save.ownedItemIds.contains(item.id)) return null
                val updatedItems = (save.ownedItemIds + item.id).distinct()
                val withItem = afterPay.copy(
                    ownedItemIds = updatedItems,
                    happiness = (afterPay.happiness + item.moodBonus).coerceIn(0.0, 100.0),
                    energy = (afterPay.energy + item.energyBonus).coerceIn(0.0, 100.0),
                    sleep = (afterPay.sleep + item.sleepBonus).coerceIn(0.0, 100.0),
                )
                equipOwnedItem(withItem, item)
            }
        }
    }

    fun equipOwnedItem(save: KrappySave, item: ShopItem): KrappySave {
        if (!save.ownedItemIds.contains(item.id) && !item.starter) return save
        return when (item.category) {
            ItemCategory.HAT -> save.copy(equippedHatId = item.id)
            ItemCategory.SHIRT -> save.copy(equippedShirtId = item.id)
            ItemCategory.PANTS -> save.copy(equippedPantsId = item.id)
            ItemCategory.SHOES -> save.copy(equippedShoesId = item.id)
            ItemCategory.ACCESSORY -> save.copy(equippedAccessoryId = item.id)
            else -> save
        }
    }

    fun sprayGraffiti(save: KrappySave, tagId: String): KrappySave? {
        val def = GraffitiCatalog.getDefinition(tagId) ?: return null
        if (save.sprayedGraffitiIds.contains(tagId)) return null
        if (save.coins < def.cost) return null

        val afterPay = recordTransaction(save, "Spray Graffiti ${def.name}", -def.cost, "GRAFFITI")
        val updatedSprayed = (afterPay.sprayedGraffitiIds + tagId).distinct()
        val newCred = afterPay.streetCred + def.streetCredBonus

        return afterPay.copy(
            sprayedGraffitiIds = updatedSprayed,
            streetCred = newCred,
            happiness = (afterPay.happiness + 15.0).coerceIn(0.0, 100.0),
        )
    }

    fun removeSprayedGraffiti(save: KrappySave, tagId: String): KrappySave {
        if (!save.sprayedGraffitiIds.contains(tagId)) return save
        val updated = save.sprayedGraffitiIds.filter { it != tagId }
        return save.copy(sprayedGraffitiIds = updated)
    }

    fun clearAllSprayedGraffiti(save: KrappySave): KrappySave {
        return save.copy(sprayedGraffitiIds = emptyList())
    }

    fun buyGraffitiSticker(save: KrappySave, stickerId: String): KrappySave? {
        val sticker = GraffitiStickerCatalog.getSticker(stickerId) ?: return null
        if (save.ownedItemIds.contains(stickerId)) return null
        if (save.coins < sticker.cost) return null

        val afterPay = recordTransaction(save, "Sticker ${sticker.name}", -sticker.cost, "STICKER")
        return afterPay.copy(
            ownedItemIds = (afterPay.ownedItemIds + stickerId).distinct(),
            happiness = (afterPay.happiness + 6.0).coerceIn(0.0, 100.0),
        )
    }

    fun applyGraffitiSticker(save: KrappySave, stickerId: String): KrappySave? {
        val sticker = GraffitiStickerCatalog.getSticker(stickerId) ?: return null
        if (!save.ownedItemIds.contains(stickerId)) return null
        if (save.sprayedGraffitiIds.contains(stickerId)) return null

        return save.copy(
            sprayedGraffitiIds = (save.sprayedGraffitiIds + stickerId).distinct(),
            streetCred = save.streetCred + sticker.streetCredBonus,
            comfortRating = (save.comfortRating + sticker.comfortBonus).coerceIn(0L, 100L),
            happiness = (save.happiness + 12.0).coerceIn(0.0, 100.0),
        )
    }

    fun calculateComfort(
        ownedFurnitureIds: List<String>,
        catalog: List<ShopItem>,
        conditions: Map<String, Double> = emptyMap(),
    ): Long {
        val byId = catalog.associateBy { it.id }
        var sum = 0.0
        for (id in ownedFurnitureIds.distinct()) {
            val item = byId[id] ?: continue
            val cond = conditions[id] ?: 100.0
            sum += item.comfortBonus * (cond / 100.0)
        }
        return sum.toLong().coerceIn(0L, 100L)
    }

    fun applyMinigameReward(save: KrappySave, earnedCoins: Int, score: Int): KrappySave {
        val earned = earnedCoins.coerceAtLeast(0).toLong()
        val afterEarn = if (earned > 0) {
            recordTransaction(save, "Street Hustle Payout", earned, "HUSTLE")
        } else {
            save
        }
        return afterEarn.copy(
            highScore = maxOf(afterEarn.highScore, score.toLong()),
            minigamesCompleted = (afterEarn.minigamesCompleted + 1L).coerceIn(0L, 10_000_000L),
            happiness = (afterEarn.happiness + 14.0).coerceIn(0.0, 100.0),
            energy = (afterEarn.energy - 12.0).coerceIn(0.0, 100.0),
            hygiene = (afterEarn.hygiene - 6.0).coerceIn(0.0, 100.0),
        )
    }

    const val FREE_DAILY_MINIGAME_PLAYS = 3

    fun hasUnlimitedPlays(save: KrappySave): Boolean =
        save.vipPassUnlocked || save.unlimitedPlaysUnlocked

    fun dailyPlaysUsedForDate(save: KrappySave, dateKey: String): Int =
        if (save.dailyMinigamePlaysDateKey == dateKey) save.dailyMinigamePlaysUsed else 0

    fun remainingFreeMinigamePlays(save: KrappySave, dateKey: String): Int {
        if (hasUnlimitedPlays(save)) return Int.MAX_VALUE
        val used = dailyPlaysUsedForDate(save, dateKey)
        return (FREE_DAILY_MINIGAME_PLAYS - used).coerceAtLeast(0)
    }

    fun canPlayLocationMinigame(save: KrappySave, dateKey: String): Boolean =
        hasUnlimitedPlays(save) || remainingFreeMinigamePlays(save, dateKey) > 0

    fun consumeLocationMinigamePlay(save: KrappySave, dateKey: String): KrappySave {
        if (hasUnlimitedPlays(save)) return save
        val used = dailyPlaysUsedForDate(save, dateKey)
        return save.copy(
            dailyMinigamePlaysDateKey = dateKey,
            dailyMinigamePlaysUsed = used + 1,
        )
    }

    fun grantBonusLocationMinigamePlay(save: KrappySave, dateKey: String): KrappySave {
        if (hasUnlimitedPlays(save)) return save
        val used = dailyPlaysUsedForDate(save, dateKey)
        return save.copy(
            dailyMinigamePlaysDateKey = dateKey,
            dailyMinigamePlaysUsed = (used - 1).coerceAtLeast(-5),
        )
    }

    fun applyLocationMinigameResult(
        save: KrappySave,
        gameTitle: String,
        earnedCoins: Int,
        score: Int,
        karmaDelta: Long,
        performedWell: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave {
        val clampedNetCoins = if (earnedCoins < 0) {
            -minOf(save.coins, (-earnedCoins).toLong())
        } else {
            earnedCoins.toLong()
        }
        val afterCash = if (clampedNetCoins != 0L) {
            recordTransaction(save, gameTitle, clampedNetCoins, "MINIGAME", nowMs)
        } else {
            save
        }
        val afterNeeds = if (performedWell) {
            afterCash.copy(
                highScore = maxOf(afterCash.highScore, score.toLong()),
                happiness = (afterCash.happiness + 12.0).coerceIn(0.0, 100.0),
                energy = (afterCash.energy + 8.0).coerceIn(0.0, 100.0),
            )
        } else {
            afterCash.copy(
                highScore = maxOf(afterCash.highScore, score.toLong()),
                hunger = (afterCash.hunger - 8.0).coerceIn(0.0, 100.0),
                sleep = (afterCash.sleep - 8.0).coerceIn(0.0, 100.0),
                happiness = (afterCash.happiness - 4.0).coerceIn(0.0, 100.0),
            )
        }
        val withCount = afterNeeds.copy(
            minigamesCompleted = (afterNeeds.minigamesCompleted + 1L).coerceIn(0L, 10_000_000L),
        )
        return if (karmaDelta != 0L) {
            KarmaEngine.applyKarmaEvent(withCount, karmaDelta, gameTitle)
        } else {
            withCount
        }
    }

    data class FurnitureBreakResult(
        val updatedSave: KrappySave,
        val brokenNames: List<String>,
    )

    fun damageDoor(save: KrappySave, amount: Double): KrappySave {
        return save.copy(
            doorCondition = (save.doorCondition - amount).coerceIn(5.0, 100.0),
        )
    }

    fun windowDamageMultiplier(save: KrappySave): Double = when {
        save.windowBarsInstalled && save.windowReinforcedGlass -> 0.15
        save.windowBarsInstalled -> 0.35
        save.windowReinforcedGlass -> 0.50
        else -> 1.0
    }

    fun damageWindow(save: KrappySave, amount: Double): KrappySave {
        val mitigated = amount * windowDamageMultiplier(save)
        return save.copy(
            windowCondition = (save.windowCondition - mitigated).coerceIn(5.0, 100.0),
        )
    }

    fun damageRandomFurniture(
        save: KrappySave,
        minCount: Int = 1,
        maxCount: Int = 2,
        damageAmount: Double = 60.0,
        catalog: List<ShopItem> = emptyList(),
        random: kotlin.random.Random = kotlin.random.Random.Default,
    ): FurnitureBreakResult {
        if (save.ownedFurnitureIds.isEmpty()) return FurnitureBreakResult(save, emptyList())
        val targetsCount = random.nextInt(minCount, maxCount + 1).coerceAtMost(save.ownedFurnitureIds.size)
        val targets = save.ownedFurnitureIds.shuffled(random).take(targetsCount)
        val conds = save.furnitureCondition.toMutableMap()
        val byId = if (catalog.isEmpty()) emptyMap() else catalog.associateBy { it.id }
        val brokenNames = mutableListOf<String>()
        for (id in targets) {
            val cur = conds[id] ?: 100.0
            val item = byId[id]
            val itemDmg = damageAmount * furnitureWearProfile(id, item).impactMultiplier
            conds[id] = (cur - itemDmg).coerceIn(5.0, 100.0)
            brokenNames += (item?.name ?: id.removePrefix("furn_").replace('_', ' ').uppercase())
        }
        val newComfort = calculateComfort(save.ownedFurnitureIds, catalog, conds)
        return FurnitureBreakResult(
            updatedSave = save.copy(
                furnitureCondition = conds,
                comfortRating = newComfort,
            ),
            brokenNames = brokenNames,
        )
    }

    fun repairDoor(
        save: KrappySave,
        cost: Long = 20L,
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave? {
        if (save.doorCondition >= 99.0 || save.coins < cost) return null
        return recordTransaction(save, "Repaired Apartment Door", -cost, "REPAIR", nowMs)
            .copy(doorCondition = 100.0)
    }

    fun repairWindow(
        save: KrappySave,
        cost: Long = 20L,
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave? {
        if (save.windowCondition >= 99.0 || save.coins < cost) return null
        return recordTransaction(save, "Replaced Street Window", -cost, "REPAIR", nowMs)
            .copy(windowCondition = 100.0)
    }

    fun upgradeWindowBars(
        save: KrappySave,
        cost: Long = WINDOW_BARS_COST,
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave? {
        if (save.windowBarsInstalled || save.coins < cost) return null
        return recordTransaction(save, "Installed Window Security Bars", -cost, "UPGRADE", nowMs)
            .copy(windowBarsInstalled = true)
    }

    fun upgradeWindowReinforced(
        save: KrappySave,
        cost: Long = WINDOW_REINFORCED_COST,
        nowMs: Long = System.currentTimeMillis(),
    ): KrappySave? {
        if (save.windowReinforcedGlass || save.coins < cost) return null
        return recordTransaction(save, "Installed Reinforced Window Glass", -cost, "UPGRADE", nowMs)
            .copy(windowReinforcedGlass = true)
    }
}
