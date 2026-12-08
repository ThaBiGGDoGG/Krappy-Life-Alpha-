package com.example.simulation

import com.example.model.KrappySave

enum class AchievementCategory(val label: String) {
    ALL("ALL"),
    SURVIVAL("SURVIVAL"),
    SCRAPS("SCRAPS & LOOT"),
    HUSTLE("ARCADE & CASH"),
    STREET("BLOCK & CRIB"),
}

enum class ScrapCategory(
    val label: String,
    val shortLabel: String,
    val accentColorHex: String,
    val itemsSummary: String,
) {
    METAL(
        label = "Metals & Tools",
        shortLabel = "METALS",
        accentColorHex = "#FFB74D",
        itemsSummary = "Copper coils, wrenches, watches & hardware",
    ),
    RECYCLE(
        label = "Cans & Bottles",
        shortLabel = "RECYCLE",
        accentColorHex = "#38BDF8",
        itemsSummary = "Aluminum cans, plastic bottles & yard sort",
    ),
    TECH(
        label = "Tech & Power",
        shortLabel = "TECH",
        accentColorHex = "#CE93D8",
        itemsSummary = "Transistor radios & D-cell scanner batteries",
    ),
    FOOD(
        label = "Food & Rations",
        shortLabel = "FOOD",
        accentColorHex = "#4ADE80",
        itemsSummary = "Canned beans, burritos, water & alley food",
    ),
    HYGIENE(
        label = "Care & Boosters",
        shortLabel = "CARE",
        accentColorHex = "#60A5FA",
        itemsSummary = "Bar soap, med wipes, coffee & energy shots",
    ),
    ALLEY(
        label = "Alley Salvage",
        shortLabel = "ALLEY",
        accentColorHex = "#FB923C",
        itemsSummary = "Trash bags, boots, coin stashes & hustle",
    ),
}

data class ScrapCategoryBreakdownItem(
    val category: ScrapCategory,
    val count: Long,
    val shareFraction: Float,
)

enum class AchievementTier(
    val label: String,
    val primaryColorHex: String,
    val borderColorHex: String,
) {
    BRONZE("BRONZE", "#D97706", "#92400E"),
    SILVER("SILVER", "#CBD5E1", "#64748B"),
    GOLD("GOLD", "#FBBF24", "#B45309"),
    PLATINUM("PLATINUM", "#38BDF8", "#0284C7"),
}

enum class AchievementIconType {
    SURVIVE_DAYS,
    SCRAP_MAGNET,
    CASH_STACK,
    ARCADE_CROWN,
    HIGH_SCORE,
    KARMA_STAR,
    SPRAY_CAN,
    CRIB_COMFORT,
    STREAK_FLAME,
}

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val unitLabel: String,
    val category: AchievementCategory,
    val tier: AchievementTier,
    val iconType: AchievementIconType,
    val target: Long,
    val rewardCoins: Long,
    val rewardKarma: Long,
    val currentValueProvider: (KrappySave) -> Long,
)

data class AchievementProgress(
    val badge: AchievementBadge,
    val currentValue: Long,
    val isUnlocked: Boolean,
    val isClaimed: Boolean,
    val progressFraction: Float,
)

data class AchievementClaimResult(
    val updatedSave: KrappySave,
    val badge: AchievementBadge,
    val coinsAwarded: Long,
    val karmaAwarded: Long,
)

object AchievementEngine {

    val BADGES: List<AchievementBadge> = listOf(
        // SURVIVAL MILESTONES
        AchievementBadge(
            id = "ach_survive_3_days",
            title = "Survived 3 Days",
            description = "Make it through 3 straight days hustling on E 6th St.",
            unitLabel = "days",
            category = AchievementCategory.SURVIVAL,
            tier = AchievementTier.BRONZE,
            iconType = AchievementIconType.SURVIVE_DAYS,
            target = 3L,
            rewardCoins = 25L,
            rewardKarma = 5L,
            currentValueProvider = { it.dayCount },
        ),
        AchievementBadge(
            id = "ach_survive_7_days",
            title = "Survived 7 Days",
            description = "Survive a full 7-day week in Downtown LA.",
            unitLabel = "days",
            category = AchievementCategory.SURVIVAL,
            tier = AchievementTier.SILVER,
            iconType = AchievementIconType.SURVIVE_DAYS,
            target = 7L,
            rewardCoins = 75L,
            rewardKarma = 15L,
            currentValueProvider = { it.dayCount },
        ),
        AchievementBadge(
            id = "ach_survive_14_days",
            title = "Survived 14 Days",
            description = "Endure two full weeks of rain, smog, and patrols.",
            unitLabel = "days",
            category = AchievementCategory.SURVIVAL,
            tier = AchievementTier.GOLD,
            iconType = AchievementIconType.SURVIVE_DAYS,
            target = 14L,
            rewardCoins = 160L,
            rewardKarma = 30L,
            currentValueProvider = { it.dayCount },
        ),
        AchievementBadge(
            id = "ach_survive_30_days",
            title = "Survived 30 Days",
            description = "Become a true 30-day E 6th St survival legend.",
            unitLabel = "days",
            category = AchievementCategory.SURVIVAL,
            tier = AchievementTier.PLATINUM,
            iconType = AchievementIconType.SURVIVE_DAYS,
            target = 30L,
            rewardCoins = 400L,
            rewardKarma = 75L,
            currentValueProvider = { it.dayCount },
        ),
        AchievementBadge(
            id = "ach_daily_streak_5",
            title = "5-Day Grind Streak",
            description = "Clear your daily mission streak for 5 days.",
            unitLabel = "streak",
            category = AchievementCategory.SURVIVAL,
            tier = AchievementTier.GOLD,
            iconType = AchievementIconType.STREAK_FLAME,
            target = 5L,
            rewardCoins = 100L,
            rewardKarma = 20L,
            currentValueProvider = { it.dailyStreak },
        ),

        // SCRAP & SALVAGE MILESTONES
        AchievementBadge(
            id = "ach_scraps_50",
            title = "Collected 50 Scraps",
            description = "Salvage 50 scraps from Scavenger runs, Sorting Yard, or Dumpsters.",
            unitLabel = "scraps",
            category = AchievementCategory.SCRAPS,
            tier = AchievementTier.BRONZE,
            iconType = AchievementIconType.SCRAP_MAGNET,
            target = 50L,
            rewardCoins = 30L,
            rewardKarma = 5L,
            currentValueProvider = { it.scrapsCollected },
        ),
        AchievementBadge(
            id = "ach_scraps_250",
            title = "Collected 250 Scraps",
            description = "Haul 250 metal, cans, and street salvage items across DTLA.",
            unitLabel = "scraps",
            category = AchievementCategory.SCRAPS,
            tier = AchievementTier.SILVER,
            iconType = AchievementIconType.SCRAP_MAGNET,
            target = 250L,
            rewardCoins = 90L,
            rewardKarma = 15L,
            currentValueProvider = { it.scrapsCollected },
        ),
        AchievementBadge(
            id = "ach_scraps_1000",
            title = "Collected 1000 Scraps",
            description = "Hoard 1,000 scraps as the undisputed 6th St Salvage King.",
            unitLabel = "scraps",
            category = AchievementCategory.SCRAPS,
            tier = AchievementTier.PLATINUM,
            iconType = AchievementIconType.SCRAP_MAGNET,
            target = 1000L,
            rewardCoins = 450L,
            rewardKarma = 80L,
            currentValueProvider = { it.scrapsCollected },
        ),

        // ARCADE & CASH MILESTONES
        AchievementBadge(
            id = "ach_earned_150",
            title = "First $150 Hustled",
            description = "Earn $150 total Street Bucks across gigs and arcade runs.",
            unitLabel = "$",
            category = AchievementCategory.HUSTLE,
            tier = AchievementTier.BRONZE,
            iconType = AchievementIconType.CASH_STACK,
            target = 150L,
            rewardCoins = 25L,
            rewardKarma = 5L,
            currentValueProvider = { it.totalEarned },
        ),
        AchievementBadge(
            id = "ach_earned_1000",
            title = "Grand Hustler ($1,000)",
            description = "Stack $1,000 lifetime Street Bucks without folding.",
            unitLabel = "$",
            category = AchievementCategory.HUSTLE,
            tier = AchievementTier.GOLD,
            iconType = AchievementIconType.CASH_STACK,
            target = 1000L,
            rewardCoins = 175L,
            rewardKarma = 30L,
            currentValueProvider = { it.totalEarned },
        ),
        AchievementBadge(
            id = "ach_arcade_10",
            title = "Arcade Alley Regular",
            description = "Finish 10 Arcade & Location minigame rounds.",
            unitLabel = "rounds",
            category = AchievementCategory.HUSTLE,
            tier = AchievementTier.SILVER,
            iconType = AchievementIconType.ARCADE_CROWN,
            target = 10L,
            rewardCoins = 65L,
            rewardKarma = 15L,
            currentValueProvider = { it.minigamesCompleted },
        ),
        AchievementBadge(
            id = "ach_highscore_500",
            title = "High Score 500+",
            description = "Put up a 500+ score in any Krappy Life Arcade game.",
            unitLabel = "pts",
            category = AchievementCategory.HUSTLE,
            tier = AchievementTier.GOLD,
            iconType = AchievementIconType.HIGH_SCORE,
            target = 500L,
            rewardCoins = 110L,
            rewardKarma = 20L,
            currentValueProvider = { it.highScore },
        ),

        // BLOCK & APARTMENT MILESTONES
        AchievementBadge(
            id = "ach_karma_100",
            title = "100★ Block Legend",
            description = "Build 100★ Karma & Street Cred around Downtown LA.",
            unitLabel = "★",
            category = AchievementCategory.STREET,
            tier = AchievementTier.GOLD,
            iconType = AchievementIconType.KARMA_STAR,
            target = 100L,
            rewardCoins = 120L,
            rewardKarma = 25L,
            currentValueProvider = { it.karma.coerceAtLeast(0L) },
        ),
        AchievementBadge(
            id = "ach_graffiti_3",
            title = "DTLA Tag Artist",
            description = "Hit 3 graffiti walls around 6th St and Arts District.",
            unitLabel = "tags",
            category = AchievementCategory.STREET,
            tier = AchievementTier.SILVER,
            iconType = AchievementIconType.SPRAY_CAN,
            target = 3L,
            rewardCoins = 60L,
            rewardKarma = 15L,
            currentValueProvider = { it.sprayedGraffitiIds.size.toLong() },
        ),
        AchievementBadge(
            id = "ach_comfort_60",
            title = "Crib Upgrade (60+)",
            description = "Furnish and maintain your apartment to 60+ comfort rating.",
            unitLabel = "comfort",
            category = AchievementCategory.STREET,
            tier = AchievementTier.GOLD,
            iconType = AchievementIconType.CRIB_COMFORT,
            target = 60L,
            rewardCoins = 125L,
            rewardKarma = 20L,
            currentValueProvider = { it.comfortRating },
        ),
    )

    fun evaluateAll(save: KrappySave): List<AchievementProgress> {
        val claimedSet = save.claimedAchievementIds.toSet()
        return BADGES.map { badge ->
            val current = badge.currentValueProvider(save).coerceAtLeast(0L)
            val unlocked = current >= badge.target
            val claimed = badge.id in claimedSet
            val fraction = (current.toFloat() / badge.target.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
            AchievementProgress(
                badge = badge,
                currentValue = current,
                isUnlocked = unlocked,
                isClaimed = claimed,
                progressFraction = fraction,
            )
        }
    }

    fun countUnlocked(save: KrappySave): Int =
        evaluateAll(save).count { it.isUnlocked }

    fun countUnclaimedRewards(save: KrappySave): Int =
        evaluateAll(save).count { it.isUnlocked && !it.isClaimed }

    fun categoryForScavengedItem(item: ScavengedItem): ScrapCategory = when {
        item.id == ScavengerEngine.ITEM_TRANSISTOR_RADIO.id || item.category == ScavengeItemCategory.BATTERY -> ScrapCategory.TECH
        item.id == ScavengerEngine.ITEM_COPPER_WIRE_ROLL.id ||
            item.id == ScavengerEngine.ITEM_VINTAGE_WATCH.id ||
            item.category == ScavengeItemCategory.REPAIR -> ScrapCategory.METAL
        item.category == ScavengeItemCategory.FOOD -> ScrapCategory.FOOD
        item.category == ScavengeItemCategory.HYGIENE || item.category == ScavengeItemCategory.ENERGY -> ScrapCategory.HYGIENE
        else -> ScrapCategory.ALLEY
    }

    fun addScraps(
        save: KrappySave,
        amount: Long,
        category: ScrapCategory = ScrapCategory.ALLEY,
    ): KrappySave {
        if (amount <= 0L) return save
        val updatedCounts = save.scrapCategoryCounts.toMutableMap()
        val prev = updatedCounts[category.name] ?: 0L
        updatedCounts[category.name] = (prev + amount).coerceIn(0L, 100_000_000L)
        return save.copy(
            scrapsCollected = (save.scrapsCollected + amount).coerceIn(0L, 100_000_000L),
            scrapCategoryCounts = updatedCounts,
        )
    }

    fun addScrapBreakdown(
        save: KrappySave,
        breakdown: Map<ScrapCategory, Long>,
    ): KrappySave {
        var totalAdded = 0L
        val updatedCounts = save.scrapCategoryCounts.toMutableMap()
        for ((cat, qty) in breakdown) {
            if (qty <= 0L) continue
            totalAdded += qty
            val prev = updatedCounts[cat.name] ?: 0L
            updatedCounts[cat.name] = (prev + qty).coerceIn(0L, 100_000_000L)
        }
        if (totalAdded <= 0L) return save
        return save.copy(
            scrapsCollected = (save.scrapsCollected + totalAdded).coerceIn(0L, 100_000_000L),
            scrapCategoryCounts = updatedCounts,
        )
    }

    fun addScavengeScraps(
        save: KrappySave,
        items: List<ScavengedItem>,
        scrapsPerItem: Long = 5L,
        fallbackAmount: Long = 3L,
    ): KrappySave {
        if (items.isEmpty()) {
            return addScraps(save, fallbackAmount, ScrapCategory.ALLEY)
        }
        val breakdown = mutableMapOf<ScrapCategory, Long>()
        for (item in items) {
            val cat = categoryForScavengedItem(item)
            breakdown[cat] = (breakdown[cat] ?: 0L) + scrapsPerItem.coerceAtLeast(1L)
        }
        return addScrapBreakdown(save, breakdown)
    }

    fun getScrapBreakdown(save: KrappySave): List<ScrapCategoryBreakdownItem> {
        val rawCounts = ScrapCategory.entries.associateWith { cat ->
            (save.scrapCategoryCounts[cat.name] ?: 0L).coerceAtLeast(0L)
        }.toMutableMap()
        val categorizedSum = rawCounts.values.sum()
        val total = maxOf(save.scrapsCollected.coerceAtLeast(0L), categorizedSum)
        // Preserve consistency for legacy saves collected before per-category tracking
        if (save.scrapsCollected > categorizedSum) {
            rawCounts[ScrapCategory.ALLEY] = (rawCounts[ScrapCategory.ALLEY] ?: 0L) + (save.scrapsCollected - categorizedSum)
        }
        return ScrapCategory.entries.map { cat ->
            val count = rawCounts[cat] ?: 0L
            val fraction = if (total > 0L) {
                (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            ScrapCategoryBreakdownItem(
                category = cat,
                count = count,
                shareFraction = fraction,
            )
        }
    }

    fun recordMinigameCompleted(save: KrappySave): KrappySave {
        return save.copy(
            minigamesCompleted = (save.minigamesCompleted + 1L).coerceIn(0L, 10_000_000L),
        )
    }

    fun claimBadgeReward(
        save: KrappySave,
        badgeId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): AchievementClaimResult? {
        val badge = BADGES.firstOrNull { it.id == badgeId } ?: return null
        if (badge.id in save.claimedAchievementIds) return null
        val current = badge.currentValueProvider(save)
        if (current < badge.target) return null

        val withCash = SurvivalEngine.recordTransaction(
            save = save,
            title = "Badge: ${badge.title}",
            amount = badge.rewardCoins,
            category = "ACHIEVEMENT",
            nowMs = nowMs,
        )
        val withKarma = KarmaEngine.applyKarmaEvent(
            save = withCash,
            delta = badge.rewardKarma,
            reason = "Badge Unlocked: ${badge.title}",
        )
        val updated = withKarma.copy(
            claimedAchievementIds = (withKarma.claimedAchievementIds + badge.id).distinct(),
        )
        return AchievementClaimResult(
            updatedSave = updated,
            badge = badge,
            coinsAwarded = badge.rewardCoins,
            karmaAwarded = badge.rewardKarma,
        )
    }
}
