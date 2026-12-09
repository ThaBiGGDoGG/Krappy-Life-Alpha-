package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.KrappySave
import com.example.simulation.IdleJunkCollectorEngine
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.PixelCrtAmber
import com.example.ui.theme.PixelCrtGreen
import com.example.ui.theme.PixelDeepVoid
import com.example.ui.theme.PixelNeonCyan
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive Idle Junk Crew manager where hired urban bums and stray raccoons
 * scavenge alley scrap passively into a collectable cash stash.
 */
@Composable
fun JunkCrewOverlayDialog(
    save: KrappySave,
    recentFinds: List<String>,
    onCollectStash: () -> Unit,
    onHireBum: () -> Unit,
    onAdoptRaccoon: () -> Unit,
    onUpgradeCart: () -> Unit,
    onOpenRagdollArena: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rates = remember(
        save.bumCollectorsCount,
        save.raccoonCollectorsCount,
        save.junkCartUpgradeLevel,
        save.bigCashStashUnlocked,
    ) {
        IdleJunkCollectorEngine.computeRates(save)
    }

    var animTimeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L) {
                    animTimeSec += ((nanos - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                }
                last = nanos
            }
        }
    }

    val bumCost = IdleJunkCollectorEngine.hireBumCost(save.bumCollectorsCount)
    val raccoonCost = IdleJunkCollectorEngine.adoptRaccoonCost(save.raccoonCollectorsCount)
    val cartCost = IdleJunkCollectorEngine.upgradeCartCost(save.junkCartUpgradeLevel)

    val bumMaxed = save.bumCollectorsCount >= IdleJunkCollectorEngine.MAX_BUMS
    val raccoonMaxed = save.raccoonCollectorsCount >= IdleJunkCollectorEngine.MAX_RACCOONS
    val cartMaxed = save.junkCartUpgradeLevel >= IdleJunkCollectorEngine.MAX_CART_LEVEL

    val stashFraction = if (rates.maxStashCoins > 0L) {
        (save.pendingJunkCash.toFloat() / rates.maxStashCoins.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = AsphaltBlack,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(2.dp, StreetAmber),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("junk_crew_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Alley Junk Crew",
                            tint = StreetAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "6TH ST JUNK CREW",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "~${rates.coinsPerMinute.roundToInt()} CASH/MIN  •  ${rates.itemsPerMinute.roundToInt()} SCRAP/MIN",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = PixelCrtGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_junk_crew"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Junk Crew",
                            tint = ChalkWhite,
                        )
                    }
                }

                // Animated Alley Salvage Diorama Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, BorderPixel, RoundedCornerShape(8.dp))
                        .background(PixelDeepVoid),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawJunkCrewAlleyScene(
                            timeSec = animTimeSec,
                            bumCount = save.bumCollectorsCount,
                            raccoonCount = save.raccoonCollectorsCount,
                            cartLevel = save.junkCartUpgradeLevel,
                        )
                    }
                    Surface(
                        color = AsphaltBlack.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = "${save.bumCollectorsCount} BUMS  •  ${save.raccoonCollectorsCount} RACCOONS  •  CART LV.${save.junkCartUpgradeLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = PixelCrtAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Stash Progress + Collect Button
                Surface(
                    color = ConcreteSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, if (save.pendingJunkCash > 0L) BodegaGreen else BorderPixel),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "PASSIVE ALLEY STASH",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AshGrey,
                            )
                            Text(
                                text = "$${save.pendingJunkCash} / $${rates.maxStashCoins} (${save.pendingJunkCount} junk)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (save.pendingJunkCash >= rates.maxStashCoins) PixelCrtAmber else BodegaGreen,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { stashFraction },
                            color = if (save.pendingJunkCash >= rates.maxStashCoins) StreetAmber else BodegaGreen,
                            trackColor = AsphaltBlack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onCollectStash,
                                enabled = save.pendingJunkCash > 0L || save.pendingJunkCount > 0L,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BodegaGreen,
                                    contentColor = AsphaltBlack,
                                    disabledContainerColor = SteelPanel,
                                    disabledContentColor = AshGrey,
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_collect_junk_stash"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachMoney,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "COLLECT +$${save.pendingJunkCash}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenRagdollArena,
                                border = BorderStroke(1.5.dp, PixelNeonCyan),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_open_ragdoll_arena"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsKabaddi,
                                    contentDescription = null,
                                    tint = PixelNeonCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "3D ARENA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PixelNeonCyan,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Crew Upgrades & Live Finds
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        JunkCrewUpgradeCard(
                            title = "HIRE URBAN BUM (${save.bumCollectorsCount}/${IdleJunkCollectorEngine.MAX_BUMS})",
                            subtitle = "Collects copper wire, glass bottles & scrap hardware",
                            icon = Icons.Default.ShoppingCart,
                            accent = StreetAmber,
                            costLabel = if (bumMaxed) "MAXED" else "$$bumCost",
                            enabled = !bumMaxed && save.coins >= bumCost,
                            testTag = "btn_hire_bum_collector",
                            onClick = onHireBum,
                        )
                    }
                    item {
                        JunkCrewUpgradeCard(
                            title = "ADOPT STRAY RACCOON (${save.raccoonCollectorsCount}/${IdleJunkCollectorEngine.MAX_RACCOONS})",
                            subtitle = "Fast alley bandit snatches cans, watches & retro carts",
                            icon = Icons.Default.Pets,
                            accent = RainCyan,
                            costLabel = if (raccoonMaxed) "MAXED" else "$$raccoonCost",
                            enabled = !raccoonMaxed && save.coins >= raccoonCost,
                            testTag = "btn_adopt_raccoon_collector",
                            onClick = onAdoptRaccoon,
                        )
                    }
                    item {
                        JunkCrewUpgradeCard(
                            title = "UPGRADE JUNK CART (LV.${save.junkCartUpgradeLevel}/${IdleJunkCollectorEngine.MAX_CART_LEVEL})",
                            subtitle = "Boosts scrap payout (${rates.cartMultiplier}x) & expands alley stash cap",
                            icon = Icons.Default.Build,
                            accent = BodegaGreen,
                            costLabel = if (cartMaxed) "MAXED" else "$$cartCost",
                            enabled = !cartMaxed && save.coins >= cartCost,
                            testTag = "btn_upgrade_junk_cart",
                            onClick = onUpgradeCart,
                        )
                    }
                    if (recentFinds.isNotEmpty()) {
                        item {
                            Surface(
                                color = BrickDark,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, BorderPixel),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "RECENT ALLEY SCAVENGE FEED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = PixelCrtAmber,
                                    )
                                    recentFinds.take(4).forEach { line ->
                                        Text(
                                            text = "• $line",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = ChalkWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
}

@Composable
private fun JunkCrewUpgradeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    costLabel: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = ConcreteSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AsphaltBlack)
                    .border(1.dp, accent, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = AshGrey,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = AsphaltBlack,
                    disabledContainerColor = SteelPanel,
                    disabledContentColor = AshGrey,
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
            ) {
                Text(
                    text = costLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        }
    }
}

private fun DrawScope.drawJunkCrewAlleyScene(
    timeSec: Float,
    bumCount: Int,
    raccoonCount: Int,
    cartLevel: Int,
) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawRect(
        brush = Brush.verticalGradient(listOf(BrickDark, Color(0xFF1A1E2B))),
        size = Size(w, floorY),
    )
    drawRect(
        color = AsphaltBlack,
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY),
    )
    drawLine(BorderPixel, Offset(0f, floorY), Offset(w, floorY), strokeWidth = 2f)

    // Left Dumpster + Junk Pile
    drawRoundRect(
        color = Color(0xFF1B5E20),
        topLeft = Offset(14f, floorY - 46f),
        size = Size(64f, 46f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
        color = Color(0xFF2E7D32),
        topLeft = Offset(10f, floorY - 52f),
        size = Size(72f, 9f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = Color(0xFF0A0C10),
        topLeft = Offset(14f, floorY - 46f),
        size = Size(64f, 46f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(1.5f),
    )

    // Right Junk Cart Rig (scales in visual bling with cartLevel)
    val cartX = w - 76f
    val cartTint = if (cartLevel >= 4) StreetAmber else Color(0xFF90A4AE)
    drawRect(cartTint, Offset(cartX, floorY - 30f), Size(46f, 22f), style = Stroke(2.2f))
    repeat(cartLevel.coerceIn(1, 5)) { idx ->
        drawCircle(
            color = if (idx % 2 == 0) PixelCrtAmber else PixelNeonCyan,
            radius = 4f,
            center = Offset(cartX + 8f + idx * 7.5f, floorY - 22f - (idx % 2) * 4f),
        )
    }
    drawCircle(Color(0xFF424242), 4.5f, Offset(cartX + 8f, floorY - 4f))
    drawCircle(Color(0xFF424242), 4.5f, Offset(cartX + 38f, floorY - 4f))

    // Urban Bums hauling junk
    val span = (w - 190f).coerceAtLeast(80f)
    for (i in 0 until bumCount.coerceIn(0, 6)) {
        val px = 96f + ((timeSec * (26f + i * 7f) + i * 54f) % span)
        val bob = abs(sin(timeSec * 5.2f + i)) * 2.5f
        drawRoundRect(Color(0xFF546E7A), Offset(px - 6f, floorY - 26f - bob), Size(12f, 18f), CornerRadius(3f, 3f))
        drawCircle(Color(0xFFC6986F), 5f, Offset(px, floorY - 31f - bob))
        drawOval(Color(0xFFFFB300), Offset(px - 5.5f, floorY - 37f - bob), Size(11f, 5.5f))
        // Glowing scrap bag
        drawCircle(Color(0xFF8D6E63), 5.5f, Offset(px + 9f, floorY - 14f - bob))
    }

    // Stray Raccoons scurrying with shiny cans/coins
    for (i in 0 until raccoonCount.coerceIn(0, 6)) {
        val rx = 86f + abs(sin(timeSec * (1.1f + i * 0.25f) + i * 1.4f)) * span
        val hop = abs(sin(timeSec * 9f + i)) * 3.2f
        drawOval(Color(0xFF455A64), Offset(rx - 14f, floorY - 10f - hop), Size(9f, 5f))
        drawOval(Color(0xFF78909C), Offset(rx - 7f, floorY - 11f - hop), Size(14f, 9f))
        drawCircle(Color(0xFF90A4AE), 4.5f, Offset(rx + 6f, floorY - 10f - hop))
        drawRect(Color(0xFF0E1016), Offset(rx + 3.5f, floorY - 11f - hop), Size(5f, 2f))
        drawCircle(PixelCrtAmber, 2.2f, Offset(rx + 11f, floorY - 8f - hop))
    }
}
