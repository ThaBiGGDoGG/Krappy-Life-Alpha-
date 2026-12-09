package com.example.simulation

import com.example.model.KrappySave
import com.example.model.MissionType
import kotlin.math.roundToLong
import kotlin.random.Random

enum class JunkCollectorRole(val label: String) {
    URBAN_BUM("URBAN BUM"),
    STRAY_RACCOON("STRAY RACCOON"),
}

data class JunkCollectorProfile(
    val id: String,
    val name: String,
    val role: JunkCollectorRole,
    val specialty: String,
    val primaryHex: String,
    val accentHex: String,
)

data class JunkCatalogItem(
    val id: String,
    val name: String,
    val baseCoins: Long,
    val favoredRole: JunkCollectorRole?,
    val weight: Int,
)

data class JunkFindEvent(
    val collectorName: String,
    val role: JunkCollectorRole,
    val itemName: String,
    val coinsEarned: Long,
    val timestampEpochMs: Long,
) {
    fun formatLine(): String {
        val tag = if (role == JunkCollectorRole.STRAY_RACCOON) "RACCOON" else "BUM"
        return "[$tag] $collectorName hauled $itemName (+$$coinsEarned)"
    }
}

data class IdleJunkTickOutcome(
    val updatedSave: KrappySave,
    val coinsAdded: Long,
    val itemsAdded: Long,
    val finds: List<JunkFindEvent>,
    val nextProgressCarry: Double,
    val stashFull: Boolean,
)

data class JunkCrewRates(
    val coinsPerMinute: Double,
    val itemsPerMinute: Double,
    val cartMultiplier: Double,
    val maxStashCoins: Long,
)

data class JunkCollectOutcome(
    val updatedSave: KrappySave,
    val collectedCoins: Long,
    val collectedItems: Long,
)

/**
 * Passive idle cash generator where hired urban bums and adopted stray raccoons
 * scavenge street junk over time into a collectable stash.
 */
object IdleJunkCollectorEngine {

    const val MAX_BUMS = 6
    const val MAX_RACCOONS = 6
    const val MAX_CART_LEVEL = 5

    // Item discovery rates per second per collector
    private const val BUM_ITEMS_PER_SEC = 0.085       // ~5.1 items/min per bum
    private const val RACCOON_ITEMS_PER_SEC = 0.115   // ~6.9 items/min per raccoon (agile night scavengers)

    val URBAN_BUMS: List<JunkCollectorProfile> = listOf(
        JunkCollectorProfile("bum_sal", "SCRAPPER SAL", JunkCollectorRole.URBAN_BUM, "Copper & wire", "#546E7A", "#FFB300"),
        JunkCollectorProfile("bum_lou", "CARTMAN LOU", JunkCollectorRole.URBAN_BUM, "Shopping cart heavy hauls", "#4E342E", "#4CAF50"),
        JunkCollectorProfile("bum_carl", "COPPER CARL", JunkCollectorRole.URBAN_BUM, "Catalytic & conduit", "#37474F", "#29B6F6"),
        JunkCollectorProfile("bum_pete", "TIN-CAN PETE", JunkCollectorRole.URBAN_BUM, "Alley aluminum king", "#5D4037", "#FF7043"),
        JunkCollectorProfile("bum_duke", "ALLEY DUKE", JunkCollectorRole.URBAN_BUM, "Backlot electronics", "#263238", "#AB47BC"),
        JunkCollectorProfile("bum_don", "DUMPSTER DON", JunkCollectorRole.URBAN_BUM, "6th St freight salvage", "#424242", "#FFD54F"),
    )

    val STRAY_RACCOONS: List<JunkCollectorProfile> = listOf(
        JunkCollectorProfile("rac_bandit", "BANDIT", JunkCollectorRole.STRAY_RACCOON, "Shiny rim & coin snatcher", "#616161", "#E0E0E0"),
        JunkCollectorProfile("rac_panda", "TRASH PANDA", JunkCollectorRole.STRAY_RACCOON, "Dumpster diver", "#546E7A", "#ECEFF1"),
        JunkCollectorProfile("rac_masky", "MASKY", JunkCollectorRole.STRAY_RACCOON, "Night vent crawler", "#455A64", "#CFD8DC"),
        JunkCollectorProfile("rac_rex", "RUMMAGE REX", JunkCollectorRole.STRAY_RACCOON, "Loose pocket finder", "#6D4C41", "#FFE082"),
        JunkCollectorProfile("rac_whisker", "NIGHTWHISKER", JunkCollectorRole.STRAY_RACCOON, "Cable & phone scavenger", "#37474F", "#80DEEA"),
        JunkCollectorProfile("rac_sparky", "SPARKY", JunkCollectorRole.STRAY_RACCOON, "Lost watch collector", "#4E342E", "#FFCC80"),
    )

    val JUNK_TABLE: List<JunkCatalogItem> = listOf(
        JunkCatalogItem("junk_cans", "Crushed Soda Cans", 1L, JunkCollectorRole.STRAY_RACCOON, 28),
        JunkCatalogItem("junk_bottles", "Deposit Glass Bottles", 2L, JunkCollectorRole.URBAN_BUM, 24),
        JunkCatalogItem("junk_foil", "Shiny Foil & Caps", 1L, JunkCollectorRole.STRAY_RACCOON, 22),
        JunkCatalogItem("junk_wire", "Stripped Copper Wire", 3L, JunkCollectorRole.URBAN_BUM, 18),
        JunkCatalogItem("junk_hubcap", "Chrome Hubcap", 4L, JunkCollectorRole.URBAN_BUM, 12),
        JunkCatalogItem("junk_toaster", "Busted Toaster Coil", 3L, null, 14),
        JunkCatalogItem("junk_watch", "Scratched Wristwatch", 5L, JunkCollectorRole.STRAY_RACCOON, 9),
        JunkCatalogItem("junk_cart", "Retro 8-Bit Cartridge", 6L, JunkCollectorRole.STRAY_RACCOON, 6),
        JunkCatalogItem("junk_chain", "Pawnable Link Chain", 7L, JunkCollectorRole.URBAN_BUM, 5),
        JunkCatalogItem("junk_meter", "Scrap Utility Brass", 9L, JunkCollectorRole.URBAN_BUM, 3),
    )

    fun cartValueMultiplier(level: Int): Double = when (level.coerceIn(1, MAX_CART_LEVEL)) {
        1 -> 1.00
        2 -> 1.35
        3 -> 1.75
        4 -> 2.25
        else -> 2.85
    }

    fun maxStashCoins(save: KrappySave): Long {
        val lvl = save.junkCartUpgradeLevel.coerceIn(1, MAX_CART_LEVEL)
        val baseCap = 80L + (lvl - 1) * 65L
        return if (save.bigCashStashUnlocked) baseCap * 2L else baseCap
    }

    fun hireBumCost(currentCount: Int): Long {
        val clamped = currentCount.coerceIn(0, MAX_BUMS)
        return 35L + clamped * 30L
    }

    fun adoptRaccoonCost(currentCount: Int): Long {
        val clamped = currentCount.coerceIn(0, MAX_RACCOONS)
        return 25L + clamped * 22L
    }

    fun upgradeCartCost(currentLevel: Int): Long {
        val clamped = currentLevel.coerceIn(1, MAX_CART_LEVEL)
        return 60L + (clamped - 1) * 75L
    }

    fun computeRates(save: KrappySave): JunkCrewRates {
        val bums = save.bumCollectorsCount.coerceIn(0, MAX_BUMS)
        val raccoons = save.raccoonCollectorsCount.coerceIn(0, MAX_RACCOONS)
        val mult = cartValueMultiplier(save.junkCartUpgradeLevel)
        // Average base junk coin value is ~2.35 for bums and ~1.85 for raccoons
        val itemsPerMin = (bums * BUM_ITEMS_PER_SEC + raccoons * RACCOON_ITEMS_PER_SEC) * 60.0
        val baseCoinsPerMin = (bums * BUM_ITEMS_PER_SEC * 2.6 + raccoons * RACCOON_ITEMS_PER_SEC * 1.9) * 60.0
        return JunkCrewRates(
            coinsPerMinute = baseCoinsPerMin * mult,
            itemsPerMinute = itemsPerMin,
            cartMultiplier = mult,
            maxStashCoins = maxStashCoins(save),
        )
    }

    fun activeCollectors(save: KrappySave): List<JunkCollectorProfile> {
        val bums = URBAN_BUMS.take(save.bumCollectorsCount.coerceIn(0, MAX_BUMS))
        val raccoons = STRAY_RACCOONS.take(save.raccoonCollectorsCount.coerceIn(0, MAX_RACCOONS))
        return bums + raccoons
    }

    /**
     * Advances passive junk collection by [elapsedSec] using an accumulating fractional item progress
     * carry ([progressCarry]) so ticks feel lively during real-time play and accurate across offline gaps.
     */
    fun tickIdleCollectors(
        save: KrappySave,
        elapsedSec: Double,
        progressCarry: Double = 0.0,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): IdleJunkTickOutcome {
        val bums = save.bumCollectorsCount.coerceIn(0, MAX_BUMS)
        val raccoons = save.raccoonCollectorsCount.coerceIn(0, MAX_RACCOONS)
        val capCoins = maxStashCoins(save)

        if (elapsedSec <= 0.0 || (bums == 0 && raccoons == 0)) {
            return IdleJunkTickOutcome(
                updatedSave = save,
                coinsAdded = 0L,
                itemsAdded = 0L,
                finds = emptyList(),
                nextProgressCarry = progressCarry,
                stashFull = save.pendingJunkCash >= capCoins,
            )
        }
        if (save.pendingJunkCash >= capCoins) {
            return IdleJunkTickOutcome(
                updatedSave = save.copy(pendingJunkCash = capCoins),
                coinsAdded = 0L,
                itemsAdded = 0L,
                finds = emptyList(),
                nextProgressCarry = 0.0,
                stashFull = true,
            )
        }

        val itemsRatePerSec = bums * BUM_ITEMS_PER_SEC + raccoons * RACCOON_ITEMS_PER_SEC
        val totalProgress = progressCarry.coerceAtLeast(0.0) + itemsRatePerSec * elapsedSec
        val itemsToGenerate = totalProgress.toInt().coerceIn(0, 120)
        val remainingCarry = (totalProgress - itemsToGenerate).coerceIn(0.0, 0.9999)

        if (itemsToGenerate <= 0) {
            return IdleJunkTickOutcome(
                updatedSave = save,
                coinsAdded = 0L,
                itemsAdded = 0L,
                finds = emptyList(),
                nextProgressCarry = remainingCarry,
                stashFull = false,
            )
        }

        val mult = cartValueMultiplier(save.junkCartUpgradeLevel)
        val activeBums = URBAN_BUMS.take(bums)
        val activeRaccoons = STRAY_RACCOONS.take(raccoons)
        val bumShare = if (itemsRatePerSec > 0.0) (bums * BUM_ITEMS_PER_SEC) / itemsRatePerSec else 0.5

        var addedCoins = 0L
        var addedItems = 0L
        val finds = mutableListOf<JunkFindEvent>()
        var currentCoins = save.pendingJunkCash

        for (i in 0 until itemsToGenerate) {
            if (currentCoins >= capCoins) break
            val role = if (activeBums.isNotEmpty() && (activeRaccoons.isEmpty() || random.nextDouble() < bumShare)) {
                JunkCollectorRole.URBAN_BUM
            } else {
                JunkCollectorRole.STRAY_RACCOON
            }
            val crewPool = if (role == JunkCollectorRole.URBAN_BUM) activeBums else activeRaccoons
            val profile = crewPool[random.nextInt(crewPool.size)]
            val junk = pickJunkForRole(role, random)
            val scaledCoins = (junk.baseCoins * mult).roundToLong().coerceAtLeast(1L)
            val room = (capCoins - currentCoins).coerceAtLeast(0L)
            val granted = minOf(room, scaledCoins)
            if (granted <= 0L) break

            currentCoins += granted
            addedCoins += granted
            addedItems += 1L
            if (finds.size < 4) {
                finds += JunkFindEvent(
                    collectorName = profile.name,
                    role = role,
                    itemName = junk.name,
                    coinsEarned = granted,
                    timestampEpochMs = nowEpochMs,
                )
            }
        }

        val updated = save.copy(
            pendingJunkCash = (save.pendingJunkCash + addedCoins).coerceIn(0L, capCoins),
            pendingJunkCount = (save.pendingJunkCount + addedItems).coerceAtLeast(0L),
        )
        return IdleJunkTickOutcome(
            updatedSave = updated,
            coinsAdded = addedCoins,
            itemsAdded = addedItems,
            finds = finds,
            nextProgressCarry = remainingCarry,
            stashFull = updated.pendingJunkCash >= capCoins,
        )
    }

    private fun pickJunkForRole(role: JunkCollectorRole, random: Random): JunkCatalogItem {
        val weighted = JUNK_TABLE.map { item ->
            val bonus = if (item.favoredRole == role) 2 else 1
            item to (item.weight * bonus)
        }
        val totalWeight = weighted.sumOf { it.second }.coerceAtLeast(1)
        var roll = random.nextInt(totalWeight)
        for ((item, w) in weighted) {
            roll -= w
            if (roll < 0) return item
        }
        return JUNK_TABLE.first()
    }

    fun collectStash(save: KrappySave, nowEpochMs: Long = System.currentTimeMillis()): JunkCollectOutcome? {
        val payout = save.pendingJunkCash.coerceAtLeast(0L)
        val count = save.pendingJunkCount.coerceAtLeast(0L)
        if (payout <= 0L && count <= 0L) return null

        val afterTx = if (payout > 0L) {
            SurvivalEngine.recordTransaction(
                save = save,
                title = "Junk Crew Haul ($count scrap)",
                amount = payout,
                category = "JUNK_CREW",
                nowMs = nowEpochMs,
            )
        } else {
            save
        }
        val withScraps = if (count > 0L) {
            AchievementEngine.addScraps(afterTx, count)
        } else {
            afterTx
        }
        val withMissions = if (count > 0L) {
            DailyMissionEngine.advanceProgress(withScraps, MissionType.COLLECT_ITEMS, minOf(count, 25L))
        } else {
            withScraps
        }
        val updated = withMissions.copy(
            pendingJunkCash = 0L,
            pendingJunkCount = 0L,
            lastJunkCollectEpochMs = nowEpochMs,
            lastTickEpochMs = nowEpochMs,
        )
        return JunkCollectOutcome(
            updatedSave = updated,
            collectedCoins = payout,
            collectedItems = count,
        )
    }

    fun hireUrbanBum(save: KrappySave, nowEpochMs: Long = System.currentTimeMillis()): KrappySave? {
        if (save.bumCollectorsCount >= MAX_BUMS) return null
        val cost = hireBumCost(save.bumCollectorsCount)
        if (save.coins < cost) return null
        val nextCount = save.bumCollectorsCount + 1
        val bumName = URBAN_BUMS.getOrNull(nextCount - 1)?.name ?: "STREET BUM #$nextCount"
        val afterPay = SurvivalEngine.recordTransaction(
            save = save,
            title = "Hired $bumName (Junk Crew)",
            amount = -cost,
            category = "JUNK_CREW",
            nowMs = nowEpochMs,
        )
        return afterPay.copy(
            bumCollectorsCount = nextCount,
            happiness = (afterPay.happiness + 4.0).coerceIn(0.0, 100.0),
            lastTickEpochMs = nowEpochMs,
        )
    }

    fun adoptStrayRaccoon(save: KrappySave, nowEpochMs: Long = System.currentTimeMillis()): KrappySave? {
        if (save.raccoonCollectorsCount >= MAX_RACCOONS) return null
        val cost = adoptRaccoonCost(save.raccoonCollectorsCount)
        if (save.coins < cost) return null
        val nextCount = save.raccoonCollectorsCount + 1
        val raccoonName = STRAY_RACCOONS.getOrNull(nextCount - 1)?.name ?: "RACCOON #$nextCount"
        val afterPay = SurvivalEngine.recordTransaction(
            save = save,
            title = "Adopted $raccoonName (Junk Crew)",
            amount = -cost,
            category = "JUNK_CREW",
            nowMs = nowEpochMs,
        )
        return afterPay.copy(
            raccoonCollectorsCount = nextCount,
            happiness = (afterPay.happiness + 6.0).coerceIn(0.0, 100.0),
            lastTickEpochMs = nowEpochMs,
        )
    }

    fun upgradeJunkCart(save: KrappySave, nowEpochMs: Long = System.currentTimeMillis()): KrappySave? {
        if (save.junkCartUpgradeLevel >= MAX_CART_LEVEL) return null
        val cost = upgradeCartCost(save.junkCartUpgradeLevel)
        if (save.coins < cost) return null
        val nextLevel = save.junkCartUpgradeLevel + 1
        val afterPay = SurvivalEngine.recordTransaction(
            save = save,
            title = "Junk Cart Rig Lv.$nextLevel",
            amount = -cost,
            category = "JUNK_CREW",
            nowMs = nowEpochMs,
        )
        return afterPay.copy(
            junkCartUpgradeLevel = nextLevel,
            lastTickEpochMs = nowEpochMs,
        )
    }
}
