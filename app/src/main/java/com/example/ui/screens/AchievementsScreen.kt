package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KrappySave
import com.example.simulation.AchievementCategory
import com.example.simulation.AchievementEngine
import com.example.simulation.AchievementIconType
import com.example.simulation.AchievementProgress
import com.example.simulation.AchievementTier
import com.example.ui.components.PixelPanel
import com.example.ui.components.PixelProgressBar
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.DimSlate
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

@Composable
fun AchievementsScreen(
    save: KrappySave,
    onClaimBadge: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(AchievementCategory.ALL) }

    val allProgress = remember(save) {
        AchievementEngine.evaluateAll(save)
    }
    val unlockedCount = remember(allProgress) {
        allProgress.count { it.isUnlocked }
    }
    val claimableCount = remember(allProgress) {
        allProgress.count { it.isUnlocked && !it.isClaimed }
    }
    val filteredBadges = remember(allProgress, selectedCategory) {
        val list = if (selectedCategory == AchievementCategory.ALL) {
            allProgress
        } else {
            allProgress.filter { it.badge.category == selectedCategory }
        }
        // Sort claimable unlocked first, then locked by closest completion, then claimed
        list.sortedWith(
            compareByDescending<AchievementProgress> { it.isUnlocked && !it.isClaimed }
                .thenByDescending { it.isUnlocked }
                .thenByDescending { it.progressFraction }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("achievements_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Banner & Lifetime Milestone Counters
        PixelPanel(borderColor = StreetAmber) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("achievements_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Game",
                                tint = ChalkWhite,
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Achievements Trophy",
                            tint = StreetAmber,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "ACHIEVEMENTS & BADGES",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$unlockedCount / ${allProgress.size} MILESTONES UNLOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlockedCount > 0) BodegaGreen else AshGrey,
                            )
                        }
                    }

                    if (claimableCount > 0) {
                        Surface(
                            color = BodegaGreen.copy(alpha = 0.2f),
                            border = BorderStroke(1.5.dp, BodegaGreen),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                text = "$claimableCount READY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BodegaGreen,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("achievements_ready_badge"),
                            )
                        }
                    }
                }

                // Overall Unlock Progress Bar
                PixelProgressBar(
                    label = "DTLA BADGE CASE",
                    value = if (allProgress.isNotEmpty()) {
                        (unlockedCount * 100.0) / allProgress.size.toDouble()
                    } else {
                        0.0
                    },
                    barColor = StreetAmber,
                    icon = Icons.Default.EmojiEvents,
                    isWarningLow = false,
                    rateBadge = "$unlockedCount/${allProgress.size}",
                )

                // Key Milestone Readout Row: Days Survived, Scraps Collected, Arcade Rounds, Karma
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MilestoneStatPill(
                        label = "DAYS",
                        value = "${save.dayCount}",
                        accent = StreetAmber,
                        modifier = Modifier.weight(1f),
                    )
                    MilestoneStatPill(
                        label = "SCRAPS",
                        value = "${save.scrapsCollected}",
                        accent = RainCyan,
                        modifier = Modifier.weight(1f),
                    )
                    MilestoneStatPill(
                        label = "ARCADE",
                        value = "${save.minigamesCompleted}",
                        accent = BodegaGreen,
                        modifier = Modifier.weight(1f),
                    )
                    MilestoneStatPill(
                        label = "KARMA",
                        value = "${save.karma}★",
                        accent = NeonRed,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AchievementCategory.entries.forEach { category ->
                val isSelected = selectedCategory == category
                val catCount = if (category == AchievementCategory.ALL) {
                    allProgress.count { it.isUnlocked }
                } else {
                    allProgress.count { it.badge.category == category && it.isUnlocked }
                }
                val catTotal = if (category == AchievementCategory.ALL) {
                    allProgress.size
                } else {
                    allProgress.count { it.badge.category == category }
                }

                Button(
                    onClick = { selectedCategory = category },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) StreetAmber else SteelPanel,
                        contentColor = if (isSelected) AsphaltBlack else ChalkWhite,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) ChalkWhite else BorderPixel,
                    ),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ach_filter_${category.name.lowercase()}"),
                ) {
                    Text(
                        text = "${category.label} ($catCount/$catTotal)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
        }

        // Unlockable Badges List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("achievements_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            items(filteredBadges, key = { it.badge.id }) { item ->
                AchievementBadgeCard(
                    item = item,
                    onClaim = { onClaimBadge(item.badge.id) },
                )
            }
        }
    }
}

@Composable
private fun MilestoneStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(ConcreteSurface, RoundedCornerShape(4.dp))
            .border(1.dp, BorderPixel, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = AshGrey,
            maxLines = 1,
        )
    }
}

@Composable
private fun AchievementBadgeCard(
    item: AchievementProgress,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badge = item.badge
    val tierColor = parseHexColor(badge.tier.primaryColorHex, StreetAmber)
    val tierBorder = parseHexColor(badge.tier.borderColorHex, BorderPixel)
    val cardBorderColor = when {
        item.isUnlocked && !item.isClaimed -> BodegaGreen
        item.isUnlocked -> tierColor
        else -> BorderPixel
    }

    PixelPanel(
        borderColor = cardBorderColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("achievement_card_${badge.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (item.isUnlocked) {
                            listOf(
                                tierColor.copy(alpha = 0.14f),
                                AsphaltBlack,
                            )
                        } else {
                            listOf(BrickDark.copy(alpha = 0.65f), AsphaltBlack)
                        }
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Custom Drawn Metallic Crest Badge Emblem
                BadgeEmblemCrest(
                    iconType = badge.iconType,
                    tier = badge.tier,
                    unlocked = item.isUnlocked,
                    claimed = item.isClaimed,
                    tierColor = tierColor,
                    tierBorder = tierBorder,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = badge.title.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (item.isUnlocked) ChalkWhite else AshGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Surface(
                            color = if (item.isUnlocked) tierColor.copy(alpha = 0.2f) else SteelPanel,
                            border = BorderStroke(1.dp, if (item.isUnlocked) tierColor else DimSlate),
                            shape = RoundedCornerShape(3.dp),
                        ) {
                            Text(
                                text = badge.tier.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (item.isUnlocked) tierColor else AshGrey,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = badge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.isUnlocked) ChalkWhite.copy(alpha = 0.88f) else AshGrey,
                    )

                    // Reward Tags
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = null,
                                tint = BodegaGreen,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "+$${badge.rewardCoins}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BodegaGreen,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StreetAmber,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "+${badge.rewardKarma}★ KARMA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StreetAmber,
                            )
                        }
                    }
                }
            }

            // Progress Bar
            val progressText = if (badge.unitLabel == "$") {
                "$${item.currentValue.coerceAtMost(badge.target)} / $${badge.target}"
            } else {
                "${item.currentValue.coerceAtMost(badge.target)} / ${badge.target} ${badge.unitLabel}"
            }
            PixelProgressBar(
                label = if (item.isUnlocked) "UNLOCKED" else "PROGRESS",
                value = (item.progressFraction * 100f).toDouble(),
                barColor = if (item.isUnlocked) BodegaGreen else tierColor,
                icon = if (item.isUnlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                isWarningLow = false,
                rateBadge = progressText,
            )

            // Action / Unlock Footer
            if (item.isClaimed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SteelPanel.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .border(1.dp, tierColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("badge_claimed_${badge.id}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Badge Claimed",
                        tint = tierColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BADGE EARNED & REWARD CLAIMED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tierColor,
                    )
                }
            } else if (item.isUnlocked) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BodegaGreen,
                        contentColor = AsphaltBlack,
                    ),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_badge_${badge.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "UNLOCKED! CLAIM +$${badge.rewardCoins} & +${badge.rewardKarma}★",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ConcreteSurface, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderPixel, RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = AshGrey,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val remaining = (badge.target - item.currentValue).coerceAtLeast(0L)
                    val remainingLabel = if (badge.unitLabel == "$") {
                        "LOCKED • EARN $$remaining MORE"
                    } else {
                        "LOCKED • $remaining ${badge.unitLabel.uppercase()} TO GO"
                    }
                    Text(
                        text = remainingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AshGrey,
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeEmblemCrest(
    iconType: AchievementIconType,
    tier: AchievementTier,
    unlocked: Boolean,
    claimed: Boolean,
    tierColor: Color,
    tierBorder: Color,
) {
    val icon: ImageVector = when (iconType) {
        AchievementIconType.SURVIVE_DAYS -> Icons.Default.Today
        AchievementIconType.SCRAP_MAGNET -> Icons.Default.Build
        AchievementIconType.CASH_STACK -> Icons.Default.AttachMoney
        AchievementIconType.ARCADE_CROWN -> Icons.Default.SportsEsports
        AchievementIconType.HIGH_SCORE -> Icons.Default.MilitaryTech
        AchievementIconType.KARMA_STAR -> Icons.Default.Star
        AchievementIconType.SPRAY_CAN -> Icons.Default.Brush
        AchievementIconType.CRIB_COMFORT -> Icons.Default.Home
        AchievementIconType.STREAK_FLAME -> Icons.Default.LocalFireDepartment
    }

    Box(
        modifier = Modifier.size(62.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shieldPath = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.20f)
                lineTo(w * 0.86f, h * 0.64f)
                lineTo(w * 0.5f, h * 0.96f)
                lineTo(w * 0.14f, h * 0.64f)
                lineTo(w * 0.08f, h * 0.20f)
                close()
            }
            val fillColors = if (unlocked) {
                listOf(tierColor.copy(alpha = 0.45f), tierBorder.copy(alpha = 0.85f))
            } else {
                listOf(SteelPanel.copy(alpha = 0.55f), AsphaltBlack)
            }
            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(fillColors),
            )
            drawPath(
                path = shieldPath,
                color = if (unlocked) tierColor else DimSlate,
                style = Stroke(width = 3.5f),
            )
            if (unlocked && tier == AchievementTier.PLATINUM) {
                drawCircle(
                    color = ChalkWhite.copy(alpha = 0.28f),
                    radius = w * 0.14f,
                    center = Offset(w * 0.36f, h * 0.28f),
                )
            }
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (unlocked) ChalkWhite else AshGrey.copy(alpha = 0.45f),
            modifier = Modifier.size(26.dp),
        )

        if (!unlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .background(AsphaltBlack, RoundedCornerShape(4.dp))
                    .border(1.dp, DimSlate, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked badge",
                    tint = AshGrey,
                    modifier = Modifier.size(12.dp),
                )
            }
        } else if (claimed) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .background(BodegaGreen, RoundedCornerShape(4.dp))
                    .border(1.dp, ChalkWhite, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Claimed badge",
                    tint = AsphaltBlack,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
