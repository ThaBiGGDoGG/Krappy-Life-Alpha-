package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DailyMission
import com.example.model.KrappySave
import com.example.model.MissionType
import com.example.simulation.AchievementEngine
import com.example.simulation.DailyMissionEngine
import com.example.simulation.KarmaEngine
import com.example.ui.components.PixelPanel
import com.example.ui.components.PixelProgressBar
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DimSlate
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

@Composable
fun MissionsScreen(
    save: KrappySave,
    onClaimMission: (String) -> Unit,
    onNavigateToTab: (GameTab) -> Unit,
    onOpenAchievements: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val missions = save.dailyMissions
    val completedCount = missions.count { it.progress >= it.target }
    val claimedCount = missions.count { it.claimed }
    val resetCountdown = DailyMissionEngine.timeUntilMidnightText()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Daily Missions Header & Streak Banner
        PixelPanel(borderColor = StreetAmber) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Daily Missions",
                            tint = StreetAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "DAILY MISSIONS",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChalkWhite,
                            )
                            Text(
                                text = "RESETS IN $resetCountdown",
                                style = MaterialTheme.typography.labelSmall,
                                color = AshGrey,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .background(AsphaltBlack)
                            .border(1.5.dp, NeonRed)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Daily Streak",
                            tint = NeonRed,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${save.dailyStreak}D STREAK",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonRed,
                            modifier = Modifier.testTag("missions_streak_badge"),
                        )
                    }
                }

                // All-clear bonus status strip + Karma Tier
                val allDone = missions.isNotEmpty() && claimedCount == missions.size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack)
                        .border(1.dp, if (allDone) BodegaGreen else BorderPixel)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (allDone) {
                            "ALL DAILY TASKS CLEARED!"
                        } else {
                            "ALL 3: +$${DailyMissionEngine.ALL_CLEAR_BONUS_COINS} & +${DailyMissionEngine.ALL_CLEAR_BONUS_KARMA}★"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (allDone) BodegaGreen else StreetAmber,
                    )
                    Text(
                        text = "$completedCount/${missions.size.coerceAtLeast(3)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChalkWhite,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack)
                        .border(1.dp, RainCyan.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Street Cred",
                            tint = RainCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "REP: ${KarmaEngine.tierLabel(save.karma)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RainCyan,
                        )
                    }
                    Text(
                        text = "${save.karma}★ KARMA",
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }

                val unlockedBadges = AchievementEngine.countUnlocked(save)
                val readyBadges = AchievementEngine.countUnclaimedRewards(save)
                val totalBadges = AchievementEngine.BADGES.size
                Button(
                    onClick = onOpenAchievements,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (readyBadges > 0) BodegaGreen else SteelPanel,
                        contentColor = if (readyBadges > 0) AsphaltBlack else ChalkWhite,
                    ),
                    border = BorderStroke(1.5.dp, if (readyBadges > 0) BodegaGreen else StreetAmber),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("missions_open_achievements_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.MilitaryTech,
                        contentDescription = "Open Achievements",
                        tint = if (readyBadges > 0) AsphaltBlack else StreetAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (readyBadges > 0) {
                            "ACHIEVEMENTS & BADGES ($unlockedBadges/$totalBadges • $readyBadges CLAIM!)"
                        } else {
                            "ACHIEVEMENTS & BADGES ($unlockedBadges/$totalBadges UNLOCKED)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        if (missions.isEmpty()) {
            PixelPanel(borderColor = BorderPixel) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "GENERATING TODAY'S BLOCK TASKS...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AshGrey,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(missions, key = { it.id }) { mission ->
                    DailyMissionCard(
                        mission = mission,
                        onClaim = { onClaimMission(mission.id) },
                        onGo = { onNavigateToTab(recommendedTabFor(MissionType.fromRaw(mission.type))) },
                    )
                }

                if (save.karmaLog.isNotEmpty()) {
                    item(key = "karma_log_card") {
                        PixelPanel(borderColor = RainCyan) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Recent Karma Log",
                                        tint = StreetAmber,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "RECENT KARMA LOG",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = RainCyan,
                                    )
                                }
                                save.karmaLog.forEach { entry ->
                                    Text(
                                        text = "• $entry",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (entry.startsWith("-")) NeonRed else AshGrey,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMissionCard(
    mission: DailyMission,
    onClaim: () -> Unit,
    onGo: () -> Unit,
) {
    val missionType = MissionType.fromRaw(mission.type)
    val isReady = !mission.claimed && mission.progress >= mission.target
    val borderColor = when {
        mission.claimed -> DimSlate
        isReady -> BodegaGreen
        else -> BorderPixel
    }
    val accentColor = when (missionType) {
        MissionType.SLEEP_HOURS -> RainCyan
        MissionType.COLLECT_ITEMS -> BodegaGreen
        MissionType.FEED_TIMES -> StreetAmber
        MissionType.WASH_TIMES -> RainCyan
        MissionType.CHAIR_REST -> NeonRed
        MissionType.RAGDOLL_PLAY -> StreetAmber
        MissionType.MINIGAME_ROUND -> BodegaGreen
        MissionType.KEEP_MOOD_UP -> NeonRed
    }

    PixelPanel(borderColor = borderColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(AsphaltBlack)
                            .border(1.5.dp, accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = iconForMission(missionType),
                            contentDescription = mission.title,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mission.title.uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (mission.claimed) AshGrey else ChalkWhite,
                        )
                        Text(
                            text = mission.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = AshGrey,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Reward pill
                Row(
                    modifier = Modifier
                        .background(AsphaltBlack)
                        .border(1.5.dp, BodegaGreen)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AttachMoney,
                        contentDescription = "Reward",
                        tint = BodegaGreen,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "+${mission.rewardCoins} +${DailyMissionEngine.MISSION_KARMA_REWARD}★",
                        style = MaterialTheme.typography.labelSmall,
                        color = BodegaGreen,
                    )
                }
            }

            val pct = (mission.progress.toDouble() / mission.target.coerceAtLeast(1L).toDouble()) * 100.0
            PixelProgressBar(
                label = "${mission.progress}/${mission.target} ${mission.unitLabel.uppercase()}",
                value = pct,
                barColor = if (isReady || mission.claimed) BodegaGreen else accentColor,
                icon = if (mission.claimed) Icons.Default.CheckCircle else iconForMission(missionType),
                isWarningLow = false,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    mission.claimed -> {
                        Row(
                            modifier = Modifier
                                .background(AsphaltBlack)
                                .border(1.dp, DimSlate)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Claimed",
                                tint = BodegaGreen,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "CLAIMED",
                                style = MaterialTheme.typography.labelLarge,
                                color = BodegaGreen,
                            )
                        }
                    }
                    isReady -> {
                        Button(
                            onClick = onClaim,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BodegaGreen,
                                contentColor = AsphaltBlack,
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_mission_${mission.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "CLAIM +$${mission.rewardCoins}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    else -> {
                        Button(
                            onClick = onGo,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SteelPanel,
                                contentColor = ChalkWhite,
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, accentColor, MaterialTheme.shapes.small)
                                .testTag("go_mission_${mission.id}"),
                        ) {
                            Text(
                                text = "GO DO IT",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Go to task",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun iconForMission(type: MissionType): ImageVector = when (type) {
    MissionType.SLEEP_HOURS -> Icons.Default.Bedtime
    MissionType.COLLECT_ITEMS -> Icons.Default.ShoppingBag
    MissionType.FEED_TIMES -> Icons.Default.Fastfood
    MissionType.WASH_TIMES -> Icons.Default.CleaningServices
    MissionType.CHAIR_REST -> Icons.Default.Chair
    MissionType.RAGDOLL_PLAY -> Icons.Default.TouchApp
    MissionType.MINIGAME_ROUND -> Icons.Default.SportsEsports
    MissionType.KEEP_MOOD_UP -> Icons.Default.Favorite
}

private fun recommendedTabFor(type: MissionType): GameTab = when (type) {
    MissionType.COLLECT_ITEMS,
    MissionType.MINIGAME_ROUND -> GameTab.MINIGAME
    else -> GameTab.APARTMENT
}
