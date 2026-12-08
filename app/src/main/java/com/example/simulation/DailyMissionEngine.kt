package com.example.simulation

import com.example.model.DailyMission
import com.example.model.KrappySave
import com.example.model.MissionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object DailyMissionEngine {

    const val DAILY_MISSION_COUNT = 3
    const val ALL_CLEAR_BONUS_COINS = 25L
    const val MISSION_KARMA_REWARD = 10L
    const val ALL_CLEAR_BONUS_KARMA = 5L
    const val SLEEP_SECONDS_PER_HOUR = 3

    private data class MissionTemplate(
        val id: String,
        val type: MissionType,
        val title: String,
        val description: String,
        val unitLabel: String,
        val target: Long,
        val rewardCoins: Long,
    )

    private val missionPool = listOf(
        MissionTemplate(
            id = "m_sleep_8h",
            type = MissionType.SLEEP_HOURS,
            title = "Sleep for 8 hours",
            description = "Let Krappy crash for 8 in-game hours (~24s of napping).",
            unitLabel = "hrs",
            target = 8L,
            rewardCoins = 35L,
        ),
        MissionTemplate(
            id = "m_collect_5",
            type = MissionType.COLLECT_ITEMS,
            title = "Collect 5 items",
            description = "Snag 5 cash/cans in Street Hustle or grab gear in the Shop.",
            unitLabel = "items",
            target = 5L,
            rewardCoins = 40L,
        ),
        MissionTemplate(
            id = "m_feed_3",
            type = MissionType.FEED_TIMES,
            title = "Bodega Run",
            description = "Feed Krappy 3 times with snacks or street meals.",
            unitLabel = "meals",
            target = 3L,
            rewardCoins = 25L,
        ),
        MissionTemplate(
            id = "m_wash_2",
            type = MissionType.WASH_TIMES,
            title = "Clean Up Your Act",
            description = "Wash Krappy 2 times to keep grime off the block.",
            unitLabel = "washes",
            target = 2L,
            rewardCoins = 25L,
        ),
        MissionTemplate(
            id = "m_chair_15s",
            type = MissionType.CHAIR_REST,
            title = "Broken Chair Chill",
            description = "Let Krappy kick back on the broken chair for 15 seconds.",
            unitLabel = "sec",
            target = 15L,
            rewardCoins = 25L,
        ),
        MissionTemplate(
            id = "m_ragdoll_6",
            type = MissionType.RAGDOLL_PLAY,
            title = "Roughhouse Ragdoll",
            description = "Poke or toss Krappy 6 times around the apartment.",
            unitLabel = "hits",
            target = 6L,
            rewardCoins = 30L,
        ),
        MissionTemplate(
            id = "m_hustle_1",
            type = MissionType.MINIGAME_ROUND,
            title = "Street Hustle Shift",
            description = "Complete 1 full Street Hustle mini-game round.",
            unitLabel = "rounds",
            target = 1L,
            rewardCoins = 35L,
        ),
        MissionTemplate(
            id = "m_mood_20s",
            type = MissionType.KEEP_MOOD_UP,
            title = "Keep Spirits Up",
            description = "Hold Krappy's Happiness at 70% or higher for 20 seconds.",
            unitLabel = "sec",
            target = 20L,
            rewardCoins = 35L,
        ),
    )

    fun dateKeyFor(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun timeUntilMidnightText(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffSec = ((cal.timeInMillis - nowEpochMs) / 1000L).coerceAtLeast(0L)
        val hours = diffSec / 3600L
        val mins = (diffSec % 3600L) / 60L
        return "${hours}h ${mins}m"
    }

    fun generateRandomMissions(
        count: Int = DAILY_MISSION_COUNT,
        random: Random = Random.Default,
    ): List<DailyMission> {
        return missionPool
            .shuffled(random)
            .take(count.coerceIn(1, missionPool.size))
            .map { tpl ->
                DailyMission(
                    id = tpl.id,
                    type = tpl.type.name,
                    title = tpl.title,
                    description = tpl.description,
                    unitLabel = tpl.unitLabel,
                    target = tpl.target,
                    progress = 0L,
                    rewardCoins = tpl.rewardCoins,
                    claimed = false,
                )
            }
    }

    fun ensureDailyMissions(
        save: KrappySave,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): KrappySave {
        val todayKey = dateKeyFor(nowEpochMs)
        if (save.dailyMissionDateKey == todayKey && save.dailyMissions.isNotEmpty()) {
            return save
        }

        val hadPreviousDay = save.dailyMissionDateKey.isNotBlank() && save.dailyMissions.isNotEmpty()
        val preservedStreak = when {
            !hadPreviousDay -> save.dailyStreak
            save.dailyMissions.any { it.claimed } && isConsecutiveDate(save.dailyMissionDateKey, todayKey) -> save.dailyStreak
            else -> 0L
        }

        return save.copy(
            dailyMissionDateKey = todayKey,
            dailyMissions = generateRandomMissions(DAILY_MISSION_COUNT, random),
            dailyStreak = preservedStreak,
            dailyAllClearBonusClaimed = false,
        )
    }

    fun advanceProgress(
        save: KrappySave,
        type: MissionType,
        delta: Long = 1L,
    ): KrappySave {
        if (delta <= 0L || save.dailyMissions.isEmpty()) return save
        var changed = false
        val updated = save.dailyMissions.map { mission ->
            if (!mission.claimed &&
                MissionType.fromRaw(mission.type) == type &&
                mission.progress < mission.target
            ) {
                changed = true
                mission.copy(progress = (mission.progress + delta).coerceAtMost(mission.target))
            } else {
                mission
            }
        }
        return if (changed) save.copy(dailyMissions = updated) else save
    }

    data class ClaimResult(
        val updatedSave: KrappySave,
        val coinsAwarded: Long,
        val karmaAwarded: Long,
        val allClearBonusTriggered: Boolean,
    )

    fun claimMission(save: KrappySave, missionId: String): ClaimResult? {
        val targetMission = save.dailyMissions.firstOrNull { it.id == missionId } ?: return null
        if (targetMission.claimed || targetMission.progress < targetMission.target) return null

        val firstClaimToday = save.dailyMissions.none { it.claimed }
        val updatedList = save.dailyMissions.map { mission ->
            if (mission.id == missionId) mission.copy(claimed = true) else mission
        }

        val allClaimedNow = updatedList.isNotEmpty() && updatedList.all { it.claimed }
        val awardAllClear = allClaimedNow && !save.dailyAllClearBonusClaimed
        val totalBonusCoins = targetMission.rewardCoins + if (awardAllClear) ALL_CLEAR_BONUS_COINS else 0L
        val karmaAwarded = MISSION_KARMA_REWARD + if (awardAllClear) ALL_CLEAR_BONUS_KARMA else 0L
        val nextStreak = if (firstClaimToday) save.dailyStreak + 1L else save.dailyStreak

        val updatedSave = KarmaEngine.applyKarmaEvent(
            save = save.copy(
                coins = (save.coins + totalBonusCoins).coerceAtMost(10_000_000L),
                happiness = (save.happiness + 10.0).coerceIn(0.0, 100.0),
                dailyMissions = updatedList,
                dailyStreak = nextStreak.coerceAtMost(100_000L),
                dailyAllClearBonusClaimed = save.dailyAllClearBonusClaimed || awardAllClear,
            ),
            delta = karmaAwarded,
            reason = "Mission: ${targetMission.title}",
        )
        return ClaimResult(
            updatedSave = updatedSave,
            coinsAwarded = totalBonusCoins,
            karmaAwarded = karmaAwarded,
            allClearBonusTriggered = awardAllClear,
        )
    }

    private fun isConsecutiveDate(prevDateKey: String, newDateKey: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val prevDate = sdf.parse(prevDateKey) ?: return false
            val cal = Calendar.getInstance().apply {
                time = prevDate
                add(Calendar.DAY_OF_YEAR, 1)
            }
            sdf.format(cal.time) == newDateKey
        } catch (_: Exception) {
            false
        }
    }
}
