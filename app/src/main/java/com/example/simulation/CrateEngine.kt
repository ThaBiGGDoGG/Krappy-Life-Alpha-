package com.example.simulation

import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.MissionType
import com.example.model.ShopItem
import java.util.Locale
import kotlin.random.Random

enum class CrateItemRarity(
    val label: String,
    val badgeHex: String,
) {
    COMMON("COMMON", "#94A3B8"),
    RARE("RARE", "#38BDF8"),
    EXOTIC("EXOTIC", "#E879F9"),
    LEGENDARY("LEGENDARY", "#FFB74D"),
}

enum class CrateTier(
    val id: String,
    val label: String,
    val productId: String,
    val baseIapCents: Int,
    val baseCoins: Long,
    val accentHex: String,
    val itemCount: Int,
    val guaranteedMinRarity: CrateItemRarity,
    val bonusCashMin: Long,
    val bonusCashMax: Long,
    val description: String,
) {
    COMMON(
        id = "crate_common",
        label = "Common Crate",
        productId = "iap_crate_common",
        baseIapCents = 100,
        baseCoins = 60L,
        accentHex = "#94A3B8",
        itemCount = 2,
        guaranteedMinRarity = CrateItemRarity.COMMON,
        bonusCashMin = 10L,
        bonusCashMax = 28L,
        description = "2 random street drops, snacks & everyday gear.",
    ),
    RARE(
        id = "crate_rare",
        label = "Rare Crate",
        productId = "iap_crate_rare",
        baseIapCents = 249,
        baseCoins = 140L,
        accentHex = "#38BDF8",
        itemCount = 2,
        guaranteedMinRarity = CrateItemRarity.RARE,
        bonusCashMin = 30L,
        bonusCashMax = 65L,
        description = "2 random drops with at least 1 Rare+ item & cash boost.",
    ),
    EXOTIC(
        id = "crate_exotic",
        label = "Exotic Crate",
        productId = "iap_crate_exotic",
        baseIapCents = 499,
        baseCoins = 280L,
        accentHex = "#E879F9",
        itemCount = 3,
        guaranteedMinRarity = CrateItemRarity.EXOTIC,
        bonusCashMin = 70L,
        bonusCashMax = 145L,
        description = "3 premium random drops with guaranteed Exotic+ drip.",
    ),
    LEGENDARY(
        id = "crate_legendary",
        label = "Legendary Crate",
        productId = "iap_crate_legendary",
        baseIapCents = 999,
        baseCoins = 550L,
        accentHex = "#FFB74D",
        itemCount = 3,
        guaranteedMinRarity = CrateItemRarity.LEGENDARY,
        bonusCashMin = 160L,
        bonusCashMax = 340L,
        description = "3 vault random drops with guaranteed Legendary loot & big cash.",
    ),
}

data class CrateSaleWindow(
    val saleTier: CrateTier,
    val windowIndex: Long,
    val expiresAtEpochMs: Long,
    val remainingMs: Long,
) {
    fun isHalfOff(tier: CrateTier): Boolean = tier == saleTier

    fun effectiveIapCents(tier: CrateTier): Int {
        return if (tier == saleTier) {
            (tier.baseIapCents / 2).coerceAtLeast(50)
        } else {
            tier.baseIapCents
        }
    }

    fun effectiveCoins(tier: CrateTier): Long {
        return if (tier == saleTier) {
            (tier.baseCoins / 2L).coerceAtLeast(15L)
        } else {
            tier.baseCoins
        }
    }
}

data class CrateDropEntry(
    val item: ShopItem,
    val rarity: CrateItemRarity,
    val isDuplicateConverted: Boolean,
    val duplicateCoins: Long,
    val destinationLabel: String,
)

data class CrateOpenOutcome(
    val updatedSave: KrappySave,
    val tier: CrateTier,
    val drops: List<CrateDropEntry>,
    val bonusCoins: Long,
    val duplicateTotalCoins: Long,
    val viaIap: Boolean,
    val wasHalfOffSale: Boolean,
    val openedAtMs: Long,
)

object CrateEngine {

    const val SALE_WINDOW_MS = 4L * 60L * 60L * 1000L // 4 hours in milliseconds

    fun formatUsdCents(cents: Int): String {
        return "$%.2f".format(Locale.US, cents.coerceAtLeast(0) / 100.0)
    }

    fun formatCountdown(remainingMs: Long): String {
        val totalSeconds = (remainingMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return "%02d:%02d:%02d".format(Locale.US, hours, minutes, seconds)
    }

    /**
     * Picks a deterministic random crate tier every 4 hours, guaranteed to differ
     * from the previous 4-hour window so every rotation puts a new crate on 1/2 off sale.
     */
    fun currentSaleWindow(nowMs: Long = System.currentTimeMillis()): CrateSaleWindow {
        val windowIndex = (nowMs / SALE_WINDOW_MS).coerceAtLeast(0L)
        val tiers = CrateTier.entries
        val block = windowIndex / tiers.size.toLong()
        val slot = (windowIndex % tiers.size.toLong()).toInt()
        val perm = blockPermutation(block, tiers.size)
        var pickedIdx = perm[slot]
        if (slot == 0 && block > 0L) {
            val prevBlockPerm = blockPermutation(block - 1L, tiers.size)
            val prevLast = prevBlockPerm.last()
            if (pickedIdx == prevLast) {
                pickedIdx = perm[1]
            }
        }
        val expiresAt = (windowIndex + 1L) * SALE_WINDOW_MS
        val remaining = (expiresAt - nowMs).coerceAtLeast(0L)
        return CrateSaleWindow(
            saleTier = tiers[pickedIdx],
            windowIndex = windowIndex,
            expiresAtEpochMs = expiresAt,
            remainingMs = remaining,
        )
    }

    private fun blockPermutation(block: Long, size: Int): IntArray {
        val arr = IntArray(size) { it }
        val rng = Random(block * 6364136223846793005L + 1442695040888963407L)
        for (i in size - 1 downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = arr[i]
            arr[i] = arr[j]
            arr[j] = tmp
        }
        return arr
    }

    fun classifyRarity(item: ShopItem): CrateItemRarity {
        return when {
            item.price >= 190 -> CrateItemRarity.LEGENDARY
            item.price >= 100 -> CrateItemRarity.EXOTIC
            item.price >= 42 -> CrateItemRarity.RARE
            else -> CrateItemRarity.COMMON
        }
    }

    fun openCrate(
        save: KrappySave,
        tier: CrateTier,
        catalog: List<ShopItem>,
        viaIap: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        random: Random = Random(nowMs xor save.coins xor tier.ordinal.toLong()),
    ): CrateOpenOutcome? {
        val saleWindow = currentSaleWindow(nowMs)
        val isHalfOff = saleWindow.isHalfOff(tier)
        val coinCost = saleWindow.effectiveCoins(tier)
        if (!viaIap && save.coins < coinCost) {
            return null
        }

        val eligiblePool = catalog.filter { it.price > 0 && !it.starter }
        if (eligiblePool.isEmpty()) return null

        val byRarity = CrateItemRarity.entries.associateWith { r ->
            eligiblePool.filter { classifyRarity(it) == r }
        }

        val drops = mutableListOf<CrateDropEntry>()
        var updatedSave = if (viaIap) {
            val iapLabel = formatUsdCents(saleWindow.effectiveIapCents(tier))
            SurvivalEngine.recordTransaction(
                save = save,
                title = "IAP ${tier.label} ($iapLabel${if (isHalfOff) " 50% OFF" else ""})",
                amount = 0L,
                category = "CRATE",
                nowMs = nowMs,
            )
        } else {
            SurvivalEngine.recordTransaction(
                save = save,
                title = "Opened ${tier.label}${if (isHalfOff) " (50% OFF)" else ""}",
                amount = -coinCost,
                category = "CRATE",
                nowMs = nowMs,
            )
        }

        var duplicateCoinsTotal = 0L
        val pickedIdsInCrate = mutableSetOf<String>()

        for (slotIdx in 0 until tier.itemCount) {
            val rolledRarity = if (slotIdx == 0) {
                tier.guaranteedMinRarity
            } else {
                rollWeightedRarity(tier, random)
            }
            val candidatePool = pickFallbackPool(rolledRarity, byRarity, eligiblePool)
            val unpicked = candidatePool.filter { it.id !in pickedIdsInCrate }.ifEmpty { candidatePool }
            val chosen = unpicked[random.nextInt(unpicked.size)]
            pickedIdsInCrate += chosen.id

            val rarity = classifyRarity(chosen)
            when (chosen.category) {
                ItemCategory.CONSUMABLE -> {
                    if (chosen.isFoodOrDrink) {
                        val fridgeRes = InventoryEngine.addItem(
                            slots = updatedSave.fridgeSlots,
                            capacity = InventoryEngine.FRIDGE_CAPACITY,
                            itemId = chosen.id,
                            amount = 1,
                        )
                        if (fridgeRes.added > 0) {
                            updatedSave = updatedSave.copy(fridgeSlots = fridgeRes.slots)
                            drops += CrateDropEntry(chosen, rarity, false, 0L, "MINI FRIDGE")
                        } else {
                            val bagRes = InventoryEngine.addItem(
                                slots = updatedSave.backpackSlots,
                                capacity = InventoryEngine.BACKPACK_CAPACITY,
                                itemId = chosen.id,
                                amount = 1,
                            )
                            if (bagRes.added > 0) {
                                updatedSave = updatedSave.copy(backpackSlots = bagRes.slots)
                                drops += CrateDropEntry(chosen, rarity, false, 0L, "BACKPACK")
                            } else {
                                val refund = (chosen.price.toLong().coerceAtLeast(10L))
                                duplicateCoinsTotal += refund
                                drops += CrateDropEntry(chosen, rarity, true, refund, "+$$refund FULL BAG")
                            }
                        }
                    } else {
                        val bagRes = InventoryEngine.addItem(
                            slots = updatedSave.backpackSlots,
                            capacity = InventoryEngine.BACKPACK_CAPACITY,
                            itemId = chosen.id,
                            amount = 1,
                        )
                        if (bagRes.added > 0) {
                            updatedSave = updatedSave.copy(backpackSlots = bagRes.slots)
                            drops += CrateDropEntry(chosen, rarity, false, 0L, "BACKPACK")
                        } else {
                            val refund = (chosen.price.toLong().coerceAtLeast(12L))
                            duplicateCoinsTotal += refund
                            drops += CrateDropEntry(chosen, rarity, true, refund, "+$$refund FULL BAG")
                        }
                    }
                }

                ItemCategory.FURNITURE -> {
                    if (chosen.id !in updatedSave.ownedFurnitureIds) {
                        updatedSave = updatedSave.copy(
                            ownedFurnitureIds = (updatedSave.ownedFurnitureIds + chosen.id).distinct(),
                        )
                        drops += CrateDropEntry(chosen, rarity, false, 0L, "APARTMENT")
                    } else {
                        val refund = (chosen.price / 2L).coerceAtLeast(18L)
                        duplicateCoinsTotal += refund
                        drops += CrateDropEntry(chosen, rarity, true, refund, "DUPE +$$refund")
                    }
                }

                else -> {
                    if (chosen.id !in updatedSave.ownedItemIds) {
                        updatedSave = updatedSave.copy(
                            ownedItemIds = (updatedSave.ownedItemIds + chosen.id).distinct(),
                        )
                        drops += CrateDropEntry(chosen, rarity, false, 0L, "WARDROBE")
                    } else {
                        val refund = (chosen.price / 2L).coerceAtLeast(15L)
                        duplicateCoinsTotal += refund
                        drops += CrateDropEntry(chosen, rarity, true, refund, "DUPE +$$refund")
                    }
                }
            }
        }

        val bonusRange = (tier.bonusCashMax - tier.bonusCashMin + 1L).coerceAtLeast(1L)
        val bonusCoins = tier.bonusCashMin + random.nextLong(bonusRange)
        val totalCashGrant = bonusCoins + duplicateCoinsTotal
        if (totalCashGrant > 0L) {
            updatedSave = SurvivalEngine.recordTransaction(
                save = updatedSave,
                title = "${tier.label} Cash & Dupe Loot",
                amount = totalCashGrant,
                category = "CRATE",
                nowMs = nowMs,
            )
        }
        updatedSave = DailyMissionEngine.advanceProgress(
            updatedSave,
            MissionType.COLLECT_ITEMS,
            drops.size.toLong().coerceAtLeast(1L),
        )
        val credReward = when (tier) {
            CrateTier.COMMON -> 2L
            CrateTier.RARE -> 5L
            CrateTier.EXOTIC -> 10L
            CrateTier.LEGENDARY -> 18L
        }
        updatedSave = KarmaEngine.applyKarmaEvent(
            save = updatedSave,
            delta = credReward,
            reason = "Opened ${tier.label}",
        ).copy(lastTickEpochMs = nowMs)

        return CrateOpenOutcome(
            updatedSave = updatedSave,
            tier = tier,
            drops = drops,
            bonusCoins = bonusCoins,
            duplicateTotalCoins = duplicateCoinsTotal,
            viaIap = viaIap,
            wasHalfOffSale = isHalfOff,
            openedAtMs = nowMs,
        )
    }

    private fun rollWeightedRarity(tier: CrateTier, random: Random): CrateItemRarity {
        val roll = random.nextInt(100)
        return when (tier) {
            CrateTier.COMMON -> when {
                roll < 74 -> CrateItemRarity.COMMON
                roll < 95 -> CrateItemRarity.RARE
                roll < 99 -> CrateItemRarity.EXOTIC
                else -> CrateItemRarity.LEGENDARY
            }
            CrateTier.RARE -> when {
                roll < 35 -> CrateItemRarity.COMMON
                roll < 82 -> CrateItemRarity.RARE
                roll < 96 -> CrateItemRarity.EXOTIC
                else -> CrateItemRarity.LEGENDARY
            }
            CrateTier.EXOTIC -> when {
                roll < 18 -> CrateItemRarity.RARE
                roll < 76 -> CrateItemRarity.EXOTIC
                else -> CrateItemRarity.LEGENDARY
            }
            CrateTier.LEGENDARY -> when {
                roll < 45 -> CrateItemRarity.EXOTIC
                else -> CrateItemRarity.LEGENDARY
            }
        }
    }

    private fun pickFallbackPool(
        target: CrateItemRarity,
        byRarity: Map<CrateItemRarity, List<ShopItem>>,
        allEligible: List<ShopItem>,
    ): List<ShopItem> {
        val exact = byRarity[target].orEmpty()
        if (exact.isNotEmpty()) return exact
        val order = CrateItemRarity.entries
        val targetIdx = order.indexOf(target)
        for (dist in 1 until order.size) {
            val higher = order.getOrNull(targetIdx + dist)?.let { byRarity[it] }.orEmpty()
            if (higher.isNotEmpty()) return higher
            val lower = order.getOrNull(targetIdx - dist)?.let { byRarity[it] }.orEmpty()
            if (lower.isNotEmpty()) return lower
        }
        return allEligible
    }
}
