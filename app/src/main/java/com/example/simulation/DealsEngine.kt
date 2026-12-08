package com.example.simulation

import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.MissionType
import com.example.model.ShopItem
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DealCycleTier(
    val title: String,
    val badgeLabel: String,
    val accentColorHex: String,
    val discountPercent: Int,
) {
    LIMITED_TIME(
        title = "LIMITED TIME PURCHASE",
        badgeLabel = "FLASH 60% OFF",
        accentColorHex = "#FF3B30",
        discountPercent = 60,
    ),
    DAILY(
        title = "DAILY DISCOUNT",
        badgeLabel = "DAILY 30% OFF",
        accentColorHex = "#38BDF8",
        discountPercent = 30,
    ),
    WEEKLY(
        title = "WEEKLY DROP",
        badgeLabel = "WEEKLY 40% OFF",
        accentColorHex = "#FFB74D",
        discountPercent = 40,
    ),
    MONTHLY(
        title = "MONTHLY STEAL",
        badgeLabel = "MONTHLY 50% OFF",
        accentColorHex = "#4ADE80",
        discountPercent = 50,
    ),
}

sealed interface DealRewardPayload {
    data class CatalogItem(val item: ShopItem) : DealRewardPayload
    data class LimitedFlashBundle(
        val bundleId: String,
        val title: String,
        val subtitle: String,
        val consumableIds: List<String>,
        val karmaBonus: Long,
        val repairDoorAndWindow: Boolean,
        val primaryColorHex: String,
        val secondaryColorHex: String,
    ) : DealRewardPayload
}

data class DiscountDealOffer(
    val offerId: String,
    val claimToken: String,
    val tier: DealCycleTier,
    val title: String,
    val description: String,
    val originalPrice: Int,
    val discountedPrice: Int,
    val discountPercent: Int,
    val expiresAtEpochMs: Long,
    val isClaimedInCycle: Boolean,
    val isAlreadyOwnedPermanent: Boolean,
    val karmaRequirement: Int,
    val payload: DealRewardPayload,
)

data class DealPurchaseOutcome(
    val updatedSave: KrappySave,
    val offer: DiscountDealOffer,
    val statusBanner: String,
    val speechText: String,
)

object DealsEngine {

    const val LIMITED_WINDOW_MS = 15L * 60L * 1000L // 15-minute rotating flash window

    private val LIMITED_BUNDLES = listOf(
        DealRewardPayload.LimitedFlashBundle(
            bundleId = "flash_care_crate",
            title = "6th St Flash Care Crate",
            subtitle = "Limited Bundle: 2x Chopped Cheese + 2x Mint Soap + Door/Window Patch + 10★ Cred",
            consumableIds = listOf("food_chopped_cheese", "food_chopped_cheese", "care_soap_bar", "care_soap_bar"),
            karmaBonus = 10L,
            repairDoorAndWindow = true,
            primaryColorHex = "#FF3B30",
            secondaryColorHex = "#FFD54F",
        ),
        DealRewardPayload.LimitedFlashBundle(
            bundleId = "flash_midnight_stash",
            title = "Midnight Bodega Blitz Pack",
            subtitle = "Limited Bundle: 2x Teriyaki Rice + 2x Neon Volt + 1x Mop Kit + 12★ Cred",
            consumableIds = listOf("food_chicken_plate", "food_chicken_plate", "drink_energy_can", "drink_energy_can", "clean_mop_bucket"),
            karmaBonus = 12L,
            repairDoorAndWindow = false,
            primaryColorHex = "#00E5FF",
            secondaryColorHex = "#FF1744",
        ),
        DealRewardPayload.LimitedFlashBundle(
            bundleId = "flash_crib_fortify",
            title = "Flash Emergency Fortify Pack",
            subtitle = "Limited Bundle: 2x Alley Burrito + 2x Bleach Spray + Full Door & Window Patch + 15★ Cred",
            consumableIds = listOf("food_bodega_burrito", "food_bodega_burrito", "clean_bleach_spray", "clean_bleach_spray"),
            karmaBonus = 15L,
            repairDoorAndWindow = true,
            primaryColorHex = "#FFB300",
            secondaryColorHex = "#10B981",
        ),
    )

    fun discountedPrice(originalPrice: Int, discountPercent: Int): Int {
        if (originalPrice <= 0) return 0
        val factor = (100 - discountPercent.coerceIn(5, 85)) / 100.0
        return (originalPrice * factor).roundToInt().coerceAtLeast(1)
    }

    fun getActiveDeals(
        save: KrappySave,
        catalog: List<ShopItem>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<DiscountDealOffer> {
        val paidItems = catalog.filter { it.price > 0 && !it.starter }
        if (paidItems.isEmpty()) return emptyList()

        val zoned = Instant.ofEpochMilli(nowMs).atZone(zoneId)
        val dayKey = "%04d-%02d-%02d".format(zoned.year, zoned.monthValue, zoned.dayOfMonth)
        val isoWeekYear = zoned.get(IsoFields.WEEK_BASED_YEAR)
        val isoWeek = zoned.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        val weekKey = "%04d-W%02d".format(isoWeekYear, isoWeek)
        val monthKey = "%04d-%02d".format(zoned.year, zoned.monthValue)
        val limitedWindowIdx = (nowMs / LIMITED_WINDOW_MS).coerceAtLeast(0L)

        val dayEndMs = zoned.toLocalDate().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nextMonday = zoned.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        val weekEndMs = nextMonday.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nextMonthStart = zoned.toLocalDate().withDayOfMonth(1).plusMonths(1)
        val monthEndMs = nextMonthStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val limitedEndMs = (limitedWindowIdx + 1L) * LIMITED_WINDOW_MS

        val claimed = save.claimedDealIds.toSet()
        val offers = mutableListOf<DiscountDealOffer>()

        // 1. LIMITED TIME PURCHASE (Exclusive Flash Bundle + Flash Catalog Steal)
        val flashBundle = LIMITED_BUNDLES[(abs(limitedWindowIdx.toInt()) % LIMITED_BUNDLES.size)]
        val bundleOriginalPrice = 62
        val bundleDiscounted = discountedPrice(bundleOriginalPrice, DealCycleTier.LIMITED_TIME.discountPercent)
        val bundleToken = "limited_${limitedWindowIdx}_${flashBundle.bundleId}"
        offers += DiscountDealOffer(
            offerId = "deal_limited_bundle",
            claimToken = bundleToken,
            tier = DealCycleTier.LIMITED_TIME,
            title = flashBundle.title,
            description = flashBundle.subtitle,
            originalPrice = bundleOriginalPrice,
            discountedPrice = bundleDiscounted,
            discountPercent = DealCycleTier.LIMITED_TIME.discountPercent,
            expiresAtEpochMs = limitedEndMs,
            isClaimedInCycle = bundleToken in claimed,
            isAlreadyOwnedPermanent = false,
            karmaRequirement = 0,
            payload = flashBundle,
        )

        val flashCatalogPool = paidItems.filter { it.price >= 35 }
            .ifEmpty { paidItems }
        val flashItem = pickItemForCycle(
            pool = flashCatalogPool,
            save = save,
            seed = "limited_$limitedWindowIdx",
            offset = 0,
        )
        if (flashItem != null) {
            val token = "limited_${limitedWindowIdx}_${flashItem.id}"
            offers += buildCatalogDealOffer(
                offerId = "deal_limited_item",
                claimToken = token,
                tier = DealCycleTier.LIMITED_TIME,
                item = flashItem,
                expiresAtEpochMs = limitedEndMs,
                save = save,
                claimed = claimed,
            )
        }

        // 2. DAILY DISCOUNT ITEMS (1 consumable deal + 1 gear/apparel deal)
        val dailyFoodOrCare = paidItems.filter { it.category == ItemCategory.CONSUMABLE }
            .ifEmpty { paidItems }
        val dailyConsumable = pickItemForCycle(dailyFoodOrCare, save, "daily_$dayKey", offset = 0)
        if (dailyConsumable != null) {
            offers += buildCatalogDealOffer(
                offerId = "deal_daily_1",
                claimToken = "daily_${dayKey}_${dailyConsumable.id}",
                tier = DealCycleTier.DAILY,
                item = dailyConsumable,
                expiresAtEpochMs = dayEndMs,
                save = save,
                claimed = claimed,
            )
        }
        val dailyGearPool = paidItems.filter { it.category != ItemCategory.CONSUMABLE && it.price <= 95 }
            .ifEmpty { paidItems }
        val dailyGear = pickItemForCycle(dailyGearPool, save, "daily_$dayKey", offset = 3, excludeId = dailyConsumable?.id)
        if (dailyGear != null) {
            offers += buildCatalogDealOffer(
                offerId = "deal_daily_2",
                claimToken = "daily_${dayKey}_${dailyGear.id}",
                tier = DealCycleTier.DAILY,
                item = dailyGear,
                expiresAtEpochMs = dayEndMs,
                save = save,
                claimed = claimed,
            )
        }

        // 3. WEEKLY DISCOUNT ITEMS (2 rotating mid/high-tier items at 40% off)
        val weeklyPool = paidItems.filter { it.category != ItemCategory.CONSUMABLE }
            .ifEmpty { paidItems }
        val weeklyOne = pickItemForCycle(weeklyPool, save, "weekly_$weekKey", offset = 1)
        if (weeklyOne != null) {
            offers += buildCatalogDealOffer(
                offerId = "deal_weekly_1",
                claimToken = "weekly_${weekKey}_${weeklyOne.id}",
                tier = DealCycleTier.WEEKLY,
                item = weeklyOne,
                expiresAtEpochMs = weekEndMs,
                save = save,
                claimed = claimed,
            )
        }
        val weeklyTwo = pickItemForCycle(paidItems, save, "weekly_$weekKey", offset = 5, excludeId = weeklyOne?.id)
        if (weeklyTwo != null) {
            offers += buildCatalogDealOffer(
                offerId = "deal_weekly_2",
                claimToken = "weekly_${weekKey}_${weeklyTwo.id}",
                tier = DealCycleTier.WEEKLY,
                item = weeklyTwo,
                expiresAtEpochMs = weekEndMs,
                save = save,
                claimed = claimed,
            )
        }

        // 4. MONTHLY DISCOUNT ITEMS (2 high-ticket luxury/furniture steals at 50% off)
        val monthlyPool = paidItems.filter { it.price >= 75 || it.category == ItemCategory.FURNITURE }
            .ifEmpty { paidItems }
        val monthlyOne = pickItemForCycle(monthlyPool, save, "monthly_$monthKey", offset = 2)
        if (monthlyOne != null) {
            offers += buildCatalogDealOffer(
                offerId = "deal_monthly_1",
                claimToken = "monthly_${monthKey}_${monthlyOne.id}",
                tier = DealCycleTier.MONTHLY,
                item = monthlyOne,
                expiresAtEpochMs = monthEndMs,
                save = save,
                claimed = claimed,
            )
        }
        val monthlyTwo = pickItemForCycle(monthlyPool, save, "monthly_$monthKey", offset = 7, excludeId = monthlyOne?.id)
        if (monthlyTwo != null) {
            offers += buildCatalogDealOffer(
                offerId = "deal_monthly_2",
                claimToken = "monthly_${monthKey}_${monthlyTwo.id}",
                tier = DealCycleTier.MONTHLY,
                item = monthlyTwo,
                expiresAtEpochMs = monthEndMs,
                save = save,
                claimed = claimed,
            )
        }

        return offers
    }

    private fun pickItemForCycle(
        pool: List<ShopItem>,
        save: KrappySave,
        seed: String,
        offset: Int,
        excludeId: String? = null,
    ): ShopItem? {
        val candidates = pool.filter { it.id != excludeId }
        if (candidates.isEmpty()) return null
        val unowned = candidates.filter { item ->
            when (item.category) {
                ItemCategory.CONSUMABLE -> true
                ItemCategory.FURNITURE -> item.id !in save.ownedFurnitureIds
                else -> item.id !in save.ownedItemIds
            }
        }
        val effective = unowned.ifEmpty { candidates }
        val hash = abs(seed.hashCode() + offset * 31)
        return effective[hash % effective.size]
    }

    private fun buildCatalogDealOffer(
        offerId: String,
        claimToken: String,
        tier: DealCycleTier,
        item: ShopItem,
        expiresAtEpochMs: Long,
        save: KrappySave,
        claimed: Set<String>,
    ): DiscountDealOffer {
        val isPermOwned = when (item.category) {
            ItemCategory.CONSUMABLE -> false
            ItemCategory.FURNITURE -> item.id in save.ownedFurnitureIds
            else -> item.id in save.ownedItemIds
        }
        return DiscountDealOffer(
            offerId = offerId,
            claimToken = claimToken,
            tier = tier,
            title = item.name,
            description = item.description,
            originalPrice = item.price,
            discountedPrice = discountedPrice(item.price, tier.discountPercent),
            discountPercent = tier.discountPercent,
            expiresAtEpochMs = expiresAtEpochMs,
            isClaimedInCycle = claimToken in claimed,
            isAlreadyOwnedPermanent = isPermOwned,
            karmaRequirement = item.requiredKarma,
            payload = DealRewardPayload.CatalogItem(item),
        )
    }

    fun formatCountdown(expiresAtEpochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val remainingMs = (expiresAtEpochMs - nowMs).coerceAtLeast(0L)
        val totalSeconds = remainingMs / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L -> "${hours}h ${minutes}m"
            else -> "%02d:%02d".format(minutes, seconds)
        }
    }

    fun applyDealPurchase(
        save: KrappySave,
        offer: DiscountDealOffer,
        catalog: List<ShopItem>,
        nowMs: Long = System.currentTimeMillis(),
    ): DealPurchaseOutcome? {
        if (offer.isClaimedInCycle || offer.isAlreadyOwnedPermanent) return null
        if (offer.karmaRequirement > 0 && save.karma < offer.karmaRequirement) return null
        if (save.coins < offer.discountedPrice) return null

        return when (val payload = offer.payload) {
            is DealRewardPayload.CatalogItem -> {
                val discountedItem = payload.item.copy(price = offer.discountedPrice)
                val bought = SurvivalEngine.applyPurchase(save, discountedItem, catalog) ?: return null
                val withDealToken = bought.copy(
                    claimedDealIds = (bought.claimedDealIds + offer.claimToken).distinct().takeLast(30),
                )
                val missionUpdated = DailyMissionEngine.advanceProgress(
                    withDealToken,
                    MissionType.COLLECT_ITEMS,
                    1L,
                )
                val karmaApplied = KarmaEngine.applyKarmaEvent(
                    missionUpdated,
                    2L,
                    "${offer.tier.title}: ${offer.title}",
                )
                DealPurchaseOutcome(
                    updatedSave = karmaApplied,
                    offer = offer,
                    statusBanner = "${offer.tier.badgeLabel}: BOUGHT ${offer.title.uppercase()} FOR $${offer.discountedPrice} (WAS $${offer.originalPrice})!",
                    speechText = "SCORED ${offer.title.uppercase()} AT ${offer.discountPercent}% OFF!",
                )
            }

            is DealRewardPayload.LimitedFlashBundle -> {
                var updated = SurvivalEngine.recordTransaction(
                    save = save,
                    title = "Flash Bundle: ${payload.title}",
                    amount = -offer.discountedPrice.toLong(),
                    category = "DEAL",
                    nowMs = nowMs,
                )
                for (itemId in payload.consumableIds) {
                    val item = catalog.firstOrNull { it.id == itemId }
                    if (item == null || item.isFoodOrDrink) {
                        val fridgeRes = InventoryEngine.addItem(
                            slots = updated.fridgeSlots,
                            capacity = InventoryEngine.FRIDGE_CAPACITY,
                            itemId = itemId,
                            amount = 1,
                        )
                        if (fridgeRes.added > 0) {
                            updated = updated.copy(fridgeSlots = fridgeRes.slots)
                        } else {
                            val bagRes = InventoryEngine.addItem(
                                slots = updated.backpackSlots,
                                capacity = InventoryEngine.BACKPACK_CAPACITY,
                                itemId = itemId,
                                amount = 1,
                            )
                            if (bagRes.added > 0) {
                                updated = updated.copy(backpackSlots = bagRes.slots)
                            }
                        }
                    } else {
                        val bagRes = InventoryEngine.addItem(
                            slots = updated.backpackSlots,
                            capacity = InventoryEngine.BACKPACK_CAPACITY,
                            itemId = itemId,
                            amount = 1,
                        )
                        if (bagRes.added > 0) {
                            updated = updated.copy(backpackSlots = bagRes.slots)
                        }
                    }
                }
                if (payload.repairDoorAndWindow) {
                    updated = updated.copy(
                        doorCondition = 100.0,
                        windowCondition = 100.0,
                    )
                }
                updated = updated.copy(
                    claimedDealIds = (updated.claimedDealIds + offer.claimToken).distinct().takeLast(30),
                )
                updated = DailyMissionEngine.advanceProgress(updated, MissionType.COLLECT_ITEMS, 2L)
                updated = KarmaEngine.applyKarmaEvent(updated, payload.karmaBonus, "Limited Flash: ${payload.title}")

                DealPurchaseOutcome(
                    updatedSave = updated,
                    offer = offer,
                    statusBanner = "LIMITED TIME PURCHASE: ${payload.title.uppercase()} (-$${offer.discountedPrice}, +${payload.karmaBonus}★)",
                    speechText = "SNAGGED THE LIMITED ${payload.title.uppercase()} BEFORE TIME RAN OUT!",
                )
            }
        }
    }
}
