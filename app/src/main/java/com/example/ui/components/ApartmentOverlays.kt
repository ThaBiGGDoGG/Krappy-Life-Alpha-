package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.KarmaEngine
import com.example.simulation.PoliceVisitState
import com.example.simulation.ProceduralStreetArtPiece
import com.example.simulation.StorefrontEngine
import com.example.simulation.SurvivalEngine
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlin.math.roundToInt

private enum class PawnFilterCategory(val label: String) {
    ALL("ALL"),
    BEDS("BEDS"),
    LIGHTS("LIGHTS"),
    ELECTRONICS("TECH"),
    DECOR("DECOR"),
    GEAR("GEAR"),
    FOOD("FOOD"),
    UPGRADES("UPGRADES"),
    THEMES("THEMES"),
}

private val PAWN_BED_IDS = setOf(
    "furn_air_mattress",
    "furn_futon",
    "furn_iron_frame_bed",
)

private val PAWN_LIGHT_IDS = setOf(
    "furn_crate_lamp",
    "furn_floor_lamp",
    "furn_lava_lamp",
    "furn_neon_sign",
    "furn_neon_clock",
)

private val PAWN_ELECTRONICS_IDS = setOf(
    "furn_boombox",
    "furn_arcade_tv",
    "furn_smart_tv",
    "furn_gaming_pc",
    "furn_microwave",
    "furn_mini_fridge",
    "furn_stereo_deck",
    "furn_box_fan",
    "furn_alarm_radio",
    "furn_turntable",
)

/**
 * Persistent minimalist Raid progress bar pinned at the top of the screen while police are active.
 * Fills from 0 -> 1 over the remaining patrol/raid window before the WANTED alert clears.
 */
@Composable
fun RaidTopProgressBar(
    visit: PoliceVisitState?,
    modifier: Modifier = Modifier,
) {
    val active = visit != null && !visit.resolved && visit.secondsRemaining > 0
    AnimatedVisibility(
        visible = active,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(300)),
        modifier = modifier,
    ) {
        if (visit != null) {
            val total = visit.totalDurationSec.coerceAtLeast(1)
            val targetProgress = ((total - visit.secondsRemaining).toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val smoothProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = 450, easing = LinearEasing),
                label = "raid_top_progress",
            )
            val accent = if (visit.isSwatRaid) NeonRed else StreetAmber
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AsphaltBlack)
                    .border(1.dp, accent.copy(alpha = 0.75f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("raid_top_progress_bar"),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (visit.isSwatRaid) "RAID ACTIVE • SWAT OUTSIDE" else "WANTED • PATROL OUTSIDE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                    )
                    Text(
                        text = "CLEARS IN ${visit.secondsRemaining}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = ChalkWhite,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(ConcreteSurface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(smoothProgress.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .background(accent),
                    )
                }
            }
        }
    }
}

/**
 * Fading 'WANTED' alert overlay shown inside the apartment viewport when patrol lights hit outside.
 */
@Composable
fun WantedAlertOverlay(
    visible: Boolean,
    isSwatRaid: Boolean,
    secondsRemaining: Int,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
            initialOffsetY = { fullHeight -> -fullHeight - 20 },
        ) + fadeIn(tween(220)),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 190, easing = FastOutLinearInEasing),
            targetOffsetY = { fullHeight -> -fullHeight - 20 },
        ) + fadeOut(tween(180)),
        modifier = modifier,
    ) {
        val pulseTransition = rememberInfiniteTransition(label = "wanted_beacon_pulse")
        val beaconColor by pulseTransition.animateColor(
            initialValue = NeonRed,
            targetValue = RainCyan,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "wanted_color_cycle",
        )
        Row(
            modifier = Modifier
                .background(AsphaltBlack.copy(alpha = 0.88f), shape = RoundedCornerShape(4.dp))
                .border(1.5.dp, beaconColor, shape = RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("wanted_alert_overlay"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LocalPolice,
                contentDescription = "Wanted Police Patrol Alert",
                tint = beaconColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (isSwatRaid) "WANTED ★ RAID" else "WANTED",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = beaconColor,
                maxLines = 1,
            )
            Text(
                text = "${secondsRemaining}s",
                style = MaterialTheme.typography.labelSmall,
                color = ChalkWhite,
                maxLines = 1,
            )
        }
    }
}

/**
 * Compact HUD banner showing live Street Art Tagging mode, Street Cred, Vandalism Risk heat bar,
 * and quick button to regenerate procedural apartment wall stencils.
 */
@Composable
fun VandalismRiskHudBanner(
    visible: Boolean,
    isTagModeActive: Boolean,
    vandalismRisk: Float,
    streetCred: Long,
    activePiece: ProceduralStreetArtPiece?,
    untaggedCount: Int,
    claimedCount: Int = 0,
    fadingCount: Int = 0,
    rivalCount: Int = 0,
    onRegenerateArt: () -> Unit,
    onToggleTagMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
            initialOffsetY = { fullHeight -> -fullHeight - 24 },
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 190, easing = FastOutLinearInEasing),
            targetOffsetY = { fullHeight -> -fullHeight - 24 },
        ) + fadeOut(tween(170)),
        modifier = modifier,
    ) {
        val accent = when {
            vandalismRisk >= 70f || rivalCount > 0 -> NeonRed
            vandalismRisk >= 35f || fadingCount > 0 -> StreetAmber
            else -> BodegaGreen
        }
        val smoothRisk by animateFloatAsState(
            targetValue = (vandalismRisk / 100f).coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 180, easing = LinearEasing),
            label = "vandalism_risk_meter",
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141821).copy(alpha = 0.96f))
                .border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("vandalism_risk_hud_banner"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatPaint,
                        contentDescription = "Street Art Tagging",
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val titleText = when {
                        vandalismRisk >= 70f -> "VANDALISM RISK ${vandalismRisk.toInt()}% • HURRY!"
                        activePiece != null -> "${activePiece.riskZone.label} • ${vandalismRisk.toInt()}% HEAT"
                        rivalCount > 0 -> "TURF ALERT: $rivalCount RIVAL OVERPAINT! • $streetCred CRED"
                        fadingCount > 0 -> "TURF FADING ($fadingCount WORN) • $claimedCount OWNED • $streetCred CRED"
                        else -> "TURF $claimedCount/${claimedCount + untaggedCount} CLAIMED • $streetCred CRED"
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            rivalCount > 0 -> "Rival gangs painted over your walls! Re-tag them for bonus cred."
                            fadingCount > 0 -> "Old tags are fading—touch them up before rivals claim your blocks!"
                            isTagModeActive -> "Swipe/tap walls to claim turf. Busy windows & doors spike police risk!"
                            else -> "Cooldown active — stay low until police heat fades."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = ChalkWhite.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .background(RainCyan.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .border(1.dp, RainCyan, RoundedCornerShape(6.dp))
                        .clickable(onClick = onRegenerateArt)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("btn_regenerate_wall_art"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Generate New Wall Art",
                            tint = RainCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "NEW ART",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = RainCyan,
                        )
                    }
                }
                if (isTagModeActive) {
                    IconButton(
                        onClick = onToggleTagMode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_tag_mode"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Exit Tag Mode",
                            tint = ChalkWhite,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(ConcreteSurface, RoundedCornerShape(3.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(smoothRisk.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .background(accent, RoundedCornerShape(3.dp)),
                )
            }
        }
    }
}

/**
 * Non-blocking tactical top HUD banner shown during live stealth object-hiding or the
 * left-side Fire Escape ground-level street chase so players can watch Krappy & sprint/hide.
 */
@Composable
fun StealthPursuitHudBanner(
    isStealthHiding: Boolean,
    hidingObjectLabel: String?,
    isBehindCover: Boolean,
    nearestOfficerDistPx: Float,
    isFireEscapeChase: Boolean,
    onFleeFireEscape: () -> Unit,
    onSprintBoost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        isFireEscapeChase -> StreetAmber
        !isBehindCover || nearestOfficerDistPx < 130f -> NeonRed
        else -> BodegaGreen
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .background(AsphaltBlack.copy(alpha = 0.92f), RoundedCornerShape(6.dp))
            .border(2.dp, accent, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("stealth_pursuit_hud_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (isFireEscapeChase) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Default.VisibilityOff,
            contentDescription = if (isFireEscapeChase) "Fire Escape Chase" else "Stealth Cover",
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when {
                    isFireEscapeChase -> "FIRE ESCAPE CHASE • 6TH ST"
                    isBehindCover && hidingObjectLabel != null -> "HIDDEN BEHIND $hidingObjectLabel"
                    else -> "EXPOSED! DRAG/TAP OBJECT TO HIDE!"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    isFireEscapeChase -> "Run past windows back to the right apartment door!"
                    nearestOfficerDistPx < 140f -> "OFFICER CLOSE! Move to another object or flee!"
                    else -> "Cops can't see you behind cover unless they get close."
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val actionLabel = if (isFireEscapeChase) "SPRINT!" else "ESCAPE"
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .background(accent.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
                .border(1.5.dp, accent, RoundedCornerShape(5.dp))
                .clickable(onClick = if (isFireEscapeChase) onSprintBoost else onFleeFireEscape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("stealth_pursuit_action_btn"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
    }
}

/**
 * Compact HUD button in the apartment viewport for opening Krappy's Minecraft-style Backpack & Fridge inventory.
 */
@Composable
fun BackpackHudButton(
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (itemCount > 0) BodegaGreen else BorderPixel
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 56.dp)
            .background(
                color = AsphaltBlack.copy(alpha = 0.90f),
                shape = RoundedCornerShape(6.dp),
            )
            .border(1.5.dp, accent, shape = RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .testTag("apt_backpack_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Backpack,
            contentDescription = "Open Krappy Backpack Inventory",
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Column {
            Text(
                text = "BAG",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = ChalkWhite,
                maxLines = 1,
            )
            Text(
                text = "$itemCount ITEMS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = BodegaGreen,
                maxLines = 1,
            )
        }
    }
}



/**
 * Edit Apartment mode toolbar toggled via the Hammer button in the top HUD.
 * Lets players lock/unlock individual items by tapping them or lock/unlock all items at once.
 */
@Composable
fun EditAptModeBanner(
    lockedCount: Int,
    totalCount: Int,
    onLockAll: () -> Unit,
    onUnlockAll: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(AsphaltBlack.copy(alpha = 0.94f), shape = RoundedCornerShape(6.dp))
            .border(1.5.dp, StreetAmber, shape = RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("edit_apt_banner"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Hardware,
                contentDescription = "Edit Apartment Mode",
                tint = StreetAmber,
                modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = "EDIT APT ($lockedCount/$totalCount LOCKED)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = StreetAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Tap items to lock/unlock • Drag unlocked",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDone,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("edit_apt_done_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit Edit Apartment Mode",
                    tint = ChalkWhite,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onLockAll,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RainCyan,
                    contentColor = AsphaltBlack,
                ),
                shape = RoundedCornerShape(5.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_apt_lock_all_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Lock All Items",
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "LOCK ALL",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }
            Button(
                onClick = onUnlockAll,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BodegaGreen,
                    contentColor = AsphaltBlack,
                ),
                shape = RoundedCornerShape(5.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_apt_unlock_all_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = "Unlock All Items",
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "UNLOCK ALL",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Modal for taking packed furniture back out into the apartment or packing active floor pieces away.
 */
@Composable
fun ApartmentInventoryBoxDialog(
    save: KrappySave,
    catalog: List<ShopItem>,
    onRetrieveItem: (String) -> Unit,
    onStoreItem: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ApartmentInventoryBoxContent(
            save = save,
            catalog = catalog,
            onRetrieveItem = onRetrieveItem,
            onStoreItem = onStoreItem,
            onClose = onDismiss,
            showHeader = true,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.94f)
                .background(BrickDark, shape = RoundedCornerShape(8.dp))
                .border(2.dp, StreetAmber, shape = RoundedCornerShape(8.dp))
                .padding(14.dp),
        )
    }
}

@Composable
fun ApartmentInventoryBoxContent(
    save: KrappySave,
    catalog: List<ShopItem>,
    onRetrieveItem: (String) -> Unit,
    onStoreItem: (String) -> Unit,
    onClose: () -> Unit = {},
    showHeader: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val itemById = remember(catalog) { catalog.associateBy { it.id } }
    val storedItems = remember(save.storedFurnitureIds, itemById) {
        save.storedFurnitureIds.distinct().mapNotNull { id -> itemById[id] }
    }
    val placedItems = remember(save.ownedFurnitureIds, save.storedFurnitureIds, itemById) {
        save.ownedFurnitureIds.distinct()
            .filterNot { it in save.storedFurnitureIds }
            .mapNotNull { id -> itemById[id] }
    }

    Column(
        modifier = modifier.testTag("apt_inventory_box_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showHeader) {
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
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = StreetAmber,
                    )
                    Column {
                        Text(
                            text = "APARTMENT STORAGE BOX",
                            style = MaterialTheme.typography.titleMedium,
                            color = StreetAmber,
                        )
                        Text(
                            text = "Tap items to unpack or pack floor items away.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("apt_box_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Inventory Box",
                        tint = ChalkWhite,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header_stored") {
                Text(
                    text = "STORED IN BOX (${storedItems.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = RainCyan,
                )
            }
            if (storedItems.isEmpty()) {
                item(key = "empty_stored") {
                    Text(
                        text = "Storage is empty. Pack apartment items below to tidy up.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AshGrey,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AsphaltBlack, RoundedCornerShape(6.dp))
                            .padding(10.dp),
                    )
                }
            } else {
                items(storedItems, key = { "stored_${it.id}" }) { item ->
                    InventoryBoxRow(
                        item = item,
                        actionLabel = "GET OUT",
                        actionColor = BodegaGreen,
                        actionTag = "box_retrieve_${item.id}",
                        onAction = { onRetrieveItem(item.id) },
                    )
                }
            }

            item(key = "header_placed") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ON APARTMENT FLOOR (${placedItems.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = StreetAmber,
                )
            }
            items(placedItems, key = { "placed_${it.id}" }) { item ->
                InventoryBoxRow(
                    item = item,
                    actionLabel = "PACK",
                    actionColor = SteelPanel,
                    actionTextColor = ChalkWhite,
                    actionTag = "box_pack_${item.id}",
                    onAction = { onStoreItem(item.id) },
                )
            }
        }
    }
}

@Composable
private fun InventoryBoxRow(
    item: ShopItem,
    actionLabel: String,
    actionColor: Color,
    actionTextColor: Color = AsphaltBlack,
    actionTag: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AsphaltBlack, shape = RoundedCornerShape(6.dp))
            .border(1.dp, BorderPixel, shape = RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PixelFurnitureIcon(
            itemId = item.id,
            primaryHex = item.primaryColorHex,
            secondaryHex = item.secondaryColorHex,
            modifier = Modifier
                .size(44.dp)
                .background(ConcreteSurface, RoundedCornerShape(4.dp))
                .border(1.dp, BorderPixel, RoundedCornerShape(4.dp))
                .padding(4.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "+${item.comfortBonus}% COMF • +${item.moodBonus}% MOOD",
                style = MaterialTheme.typography.labelSmall,
                color = AshGrey,
                maxLines = 1,
            )
        }
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = actionColor,
                contentColor = actionTextColor,
            ),
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(actionTag),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

/**
 * Pawn Shop UI Overlay focused on Beds, Lighting Fixtures, and Electronics with pixel-art icons
 * and dynamic market price tags that add purchased items directly to persistent apartment inventory.
 */
@Composable
fun PawnShopOverlayDialog(
    save: KrappySave,
    catalog: List<ShopItem>,
    onPurchaseItem: (ShopItem) -> Unit,
    onDismiss: () -> Unit,
    onPurchaseCatalogItem: (ShopItem) -> Unit = onPurchaseItem,
    onEquipItem: (ShopItem) -> Unit = {},
    onPurchaseUpgrade: (String) -> Unit = {},
    onPurchaseTheme: (String) -> Unit = {},
) {
    var selectedFilter by remember { mutableStateOf(PawnFilterCategory.ALL) }
    val filteredItems = remember(catalog, selectedFilter) {
        when (selectedFilter) {
            PawnFilterCategory.ALL -> catalog
            PawnFilterCategory.BEDS -> catalog.filter { it.id in PAWN_BED_IDS }
            PawnFilterCategory.LIGHTS -> catalog.filter { it.id in PAWN_LIGHT_IDS }
            PawnFilterCategory.ELECTRONICS -> catalog.filter { it.id in PAWN_ELECTRONICS_IDS }
            PawnFilterCategory.DECOR -> catalog.filter {
                it.category == ItemCategory.FURNITURE &&
                    it.id !in PAWN_BED_IDS &&
                    it.id !in PAWN_LIGHT_IDS &&
                    it.id !in PAWN_ELECTRONICS_IDS
            }
            PawnFilterCategory.GEAR -> catalog.filter {
                it.category == ItemCategory.HAT ||
                    it.category == ItemCategory.SHIRT ||
                    it.category == ItemCategory.PANTS ||
                    it.category == ItemCategory.SHOES ||
                    it.category == ItemCategory.ACCESSORY
            }
            PawnFilterCategory.FOOD -> catalog.filter { it.category == ItemCategory.CONSUMABLE }
            PawnFilterCategory.UPGRADES, PawnFilterCategory.THEMES -> emptyList()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.95f)
                .background(BrickDark, shape = RoundedCornerShape(8.dp))
                .border(2.dp, StreetAmber, shape = RoundedCornerShape(8.dp))
                .padding(14.dp)
                .testTag("pawn_shop_overlay"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = StreetAmber,
                    )
                    Column {
                        Text(
                            text = "6TH ST PAWN SHOP",
                            style = MaterialTheme.typography.titleMedium,
                            color = StreetAmber,
                        )
                        Text(
                            text = "CASH $${save.coins} • Full gear, room, upgrades & themes",
                            style = MaterialTheme.typography.labelSmall,
                            color = BodegaGreen,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pawn_shop_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Pawn Shop",
                        tint = ChalkWhite,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PawnFilterCategory.entries.forEach { cat ->
                    val selected = cat == selectedFilter
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .background(
                                color = if (selected) StreetAmber else AsphaltBlack,
                                shape = RoundedCornerShape(6.dp),
                            )
                            .border(1.5.dp, if (selected) StreetAmber else BorderPixel, RoundedCornerShape(6.dp))
                            .clickable { selectedFilter = cat }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) AsphaltBlack else ChalkWhite,
                            maxLines = 1,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val isFurniture = item.category == ItemCategory.FURNITURE
                    val owned = when (item.category) {
                        ItemCategory.FURNITURE -> save.ownedFurnitureIds.contains(item.id)
                        ItemCategory.CONSUMABLE -> false
                        else -> save.ownedItemIds.contains(item.id)
                    }
                    val isEquipped = when (item.category) {
                        ItemCategory.HAT -> save.equippedHatId == item.id
                        ItemCategory.SHIRT -> save.equippedShirtId == item.id
                        ItemCategory.PANTS -> save.equippedPantsId == item.id
                        ItemCategory.SHOES -> save.equippedShoesId == item.id
                        ItemCategory.ACCESSORY -> save.equippedAccessoryId == item.id
                        else -> false
                    }
                    val karmaUnlocked = KarmaEngine.isItemUnlocked(save, item)
                    val displayPrice = if (isFurniture) {
                        SurvivalEngine.computeDynamicPawnPrice(item, save)
                    } else {
                        item.price
                    }
                    val priceDiff = if (isFurniture) displayPrice - item.price else 0
                    val tagColor = when {
                        priceDiff < 0 -> BodegaGreen
                        priceDiff > 0 -> NeonRed
                        else -> StreetAmber
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AsphaltBlack, shape = RoundedCornerShape(6.dp))
                            .border(1.dp, if (owned) BodegaGreen.copy(alpha = 0.7f) else BorderPixel, shape = RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isFurniture) {
                            PixelFurnitureIcon(
                                itemId = item.id,
                                primaryHex = item.primaryColorHex,
                                secondaryHex = item.secondaryColorHex,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(ConcreteSurface, RoundedCornerShape(4.dp))
                                    .border(1.dp, BorderPixel, RoundedCornerShape(4.dp))
                                    .padding(4.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(parseHexColor(item.primaryColorHex), RoundedCornerShape(4.dp))
                                    .border(1.5.dp, parseHexColor(item.secondaryColorHex), RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val icon = when {
                                    !owned && !karmaUnlocked -> Icons.Default.Lock
                                    item.category == ItemCategory.CONSUMABLE -> Icons.Default.Fastfood
                                    item.category == ItemCategory.ACCESSORY -> Icons.Default.Star
                                    else -> Icons.Default.Checkroom
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = item.name,
                                    tint = if (!owned && !karmaUnlocked) StreetAmber else ChalkWhite,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = AshGrey,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val statLine = if (isFurniture) {
                                "+${item.comfortBonus}% COMF • +${item.moodBonus}% MOOD"
                            } else {
                                buildList {
                                    if (item.hungerBonus > 0) add("+${item.hungerBonus} HUNG")
                                    if (item.energyBonus > 0) add("+${item.energyBonus} ENER")
                                    if (item.hygieneBonus > 0) add("+${item.hygieneBonus} HYG")
                                    if (item.moodBonus > 0) add("+${item.moodBonus} MOOD")
                                }.joinToString(" • ").ifBlank { item.category.label }
                            }
                            Text(
                                text = statLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = RainCyan,
                                maxLines = 1,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val tagPrefix = when {
                                priceDiff < 0 -> "DEAL "
                                priceDiff > 0 -> "SURGE "
                                else -> ""
                            }
                            Text(
                                text = "$tagPrefix$$displayPrice",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tagColor,
                            )
                            when {
                                isEquipped -> {
                                    Button(
                                        onClick = {},
                                        enabled = false,
                                        colors = ButtonDefaults.buttonColors(
                                            disabledContainerColor = SteelPanel,
                                            disabledContentColor = BodegaGreen,
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("ON", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                                owned && isFurniture -> {
                                    Button(
                                        onClick = {},
                                        enabled = false,
                                        colors = ButtonDefaults.buttonColors(
                                            disabledContainerColor = SteelPanel,
                                            disabledContentColor = ChalkWhite,
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pawn_buy_${item.id}"),
                                    ) {
                                        Text("OWNED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                                owned -> {
                                    Button(
                                        onClick = { onEquipItem(item) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SteelPanel,
                                            contentColor = ChalkWhite,
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pawn_equip_${item.id}"),
                                    ) {
                                        Text("EQUIP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = {
                                            if (isFurniture) onPurchaseItem(item) else onPurchaseCatalogItem(item)
                                        },
                                        enabled = karmaUnlocked && save.coins >= displayPrice.toLong(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BodegaGreen,
                                            contentColor = AsphaltBlack,
                                            disabledContainerColor = ConcreteSurface,
                                            disabledContentColor = AshGrey,
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pawn_buy_${item.id}"),
                                    ) {
                                        Text(
                                            text = if (karmaUnlocked) "BUY" else "${item.requiredKarma}★",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (selectedFilter == PawnFilterCategory.ALL || selectedFilter == PawnFilterCategory.UPGRADES) {
                    items(StorefrontEngine.PRODUCTS, key = { "pawn_${it.id}" }) { product ->
                        val unlocked = when (product.id) {
                            "upgrade_pro_scanner" -> save.proScannerUnlocked
                            "upgrade_auto_wash" -> save.autoWashUnlocked
                            "upgrade_unbreakable_gear" -> save.unbreakableGearUnlocked
                            "upgrade_big_cash_stash" -> save.bigCashStashUnlocked
                            "upgrade_unlimited_plays" -> save.unlimitedPlaysUnlocked
                            "pass_vip_ad_free" -> save.vipPassUnlocked
                            else -> false
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AsphaltBlack, shape = RoundedCornerShape(6.dp))
                                .border(1.dp, if (unlocked) BodegaGreen else BorderPixel, shape = RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(ConcreteSurface, RoundedCornerShape(4.dp))
                                    .border(1.dp, StreetAmber, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (product.id.contains("pro_scanner")) Icons.Default.Security else Icons.Default.Star,
                                    contentDescription = product.name,
                                    tint = if (unlocked) BodegaGreen else StreetAmber,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                                Text(product.description, style = MaterialTheme.typography.labelSmall, color = AshGrey, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onPurchaseUpgrade(product.id) },
                                enabled = !unlocked,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BodegaGreen,
                                    contentColor = AsphaltBlack,
                                    disabledContainerColor = SteelPanel,
                                    disabledContentColor = BodegaGreen,
                                ),
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(if (unlocked) "OWNED" else product.priceUsd, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
                if (selectedFilter == PawnFilterCategory.ALL || selectedFilter == PawnFilterCategory.THEMES) {
                    items(StorefrontEngine.APARTMENT_THEMES, key = { "pawn_theme_${it.id}" }) { theme ->
                        val isOwned = save.unlockedApartmentThemes.contains(theme.id)
                        val isActive = save.activeApartmentTheme == theme.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AsphaltBlack, shape = RoundedCornerShape(6.dp))
                                .border(1.dp, if (isActive) RainCyan else BorderPixel, shape = RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(parseHexColor(theme.primaryHex), RoundedCornerShape(4.dp))
                                    .border(1.dp, RainCyan, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = theme.name, tint = ChalkWhite)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(theme.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                                Text(theme.description, style = MaterialTheme.typography.labelSmall, color = AshGrey, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onPurchaseTheme(theme.id) },
                                enabled = !isActive && (isOwned || save.coins >= theme.costCoins),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOwned) SteelPanel else StreetAmber,
                                    contentColor = if (isOwned) ChalkWhite else AsphaltBlack,
                                    disabledContainerColor = ConcreteSurface,
                                    disabledContentColor = RainCyan,
                                ),
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = when {
                                        isActive -> "ACTIVE"
                                        isOwned -> "EQUIP"
                                        else -> "$${theme.costCoins}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom crisp pixel-art Canvas renderer for Pawn Shop & Apartment Inventory Box furniture icons.
 */
@Composable
fun PixelFurnitureIcon(
    itemId: String,
    primaryHex: String,
    secondaryHex: String,
    modifier: Modifier = Modifier,
) {
    val primary = remember(primaryHex) { parseSafeColor(primaryHex, StreetAmber) }
    val secondary = remember(secondaryHex) { parseSafeColor(secondaryHex, RainCyan) }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val px = w / 16f
        val py = h / 16f
        fun block(gx: Float, gy: Float, gw: Float, gh: Float, color: Color) {
            drawRect(
                color = color,
                topLeft = Offset(gx * px, gy * py),
                size = Size(gw * px, gh * py),
            )
        }

        when {
            itemId in PAWN_BED_IDS -> drawPixelBed(::block, itemId, primary, secondary)
            itemId in PAWN_LIGHT_IDS -> drawPixelLight(::block, itemId, primary, secondary)
            itemId == "furn_mini_fridge" -> {
                block(4f, 2f, 8f, 12f, primary)
                block(5f, 3f, 6f, 4f, Color.White.copy(alpha = 0.25f))
                block(4f, 7f, 8f, 1f, AsphaltBlack)
                block(10f, 4f, 1f, 2f, secondary)
                block(10f, 9f, 1f, 3f, secondary)
            }
            itemId == "furn_gaming_pc" -> {
                block(2f, 3f, 8f, 7f, AsphaltBlack)
                block(3f, 4f, 6f, 5f, RainCyan.copy(alpha = 0.7f))
                block(5f, 10f, 2f, 2f, primary)
                block(3f, 12f, 6f, 1.5f, primary)
                block(11f, 4f, 4f, 9.5f, primary)
                block(12f, 5.5f, 2f, 2f, secondary)
                block(12f, 9f, 2f, 2f, secondary)
            }
            itemId in setOf("furn_arcade_tv", "furn_smart_tv") -> {
                block(1.5f, 3f, 13f, 8.5f, primary)
                block(2.5f, 4f, 11f, 6.5f, secondary.copy(alpha = 0.8f))
                block(4f, 5f, 3f, 4f, ChalkWhite.copy(alpha = 0.3f))
                block(6.5f, 11.5f, 3f, 1.5f, AsphaltBlack)
                block(4.5f, 13f, 7f, 1f, SteelPanel)
            }
            itemId == "furn_microwave" -> {
                block(2f, 4f, 12f, 8f, primary)
                block(3f, 5.5f, 7f, 5f, AsphaltBlack)
                block(4f, 6.5f, 5f, 3f, secondary.copy(alpha = 0.65f))
                block(11f, 6f, 2f, 1.5f, secondary)
                block(11f, 9f, 2f, 1.5f, ChalkWhite)
            }
            itemId == "furn_box_fan" -> {
                block(2.5f, 2.5f, 11f, 11f, primary)
                block(4f, 4f, 8f, 8f, secondary)
                block(7f, 5f, 2f, 6f, RainCyan)
                block(5f, 7f, 6f, 2f, RainCyan)
                block(7.2f, 7.2f, 1.6f, 1.6f, StreetAmber)
            }
            itemId == "furn_turntable" -> {
                block(1.5f, 5f, 13f, 7f, primary)
                block(3f, 6f, 6f, 5f, AsphaltBlack)
                block(5.2f, 7.7f, 1.6f, 1.6f, secondary)
                block(10f, 6f, 3f, 1f, ChalkWhite)
                block(12f, 6f, 1f, 4f, ChalkWhite)
            }
            itemId == "furn_boombox" || itemId == "furn_stereo_deck" || itemId == "furn_alarm_radio" -> {
                block(1.5f, 5f, 13f, 8f, primary)
                block(5f, 3f, 6f, 1.5f, secondary)
                block(2.5f, 6.5f, 3.5f, 5f, AsphaltBlack)
                block(10f, 6.5f, 3.5f, 5f, AsphaltBlack)
                block(6.5f, 7f, 3f, 2f, secondary)
                block(6.5f, 10f, 3f, 1.5f, RainCyan)
            }
            else -> {
                // Default furniture (chair, plant, trash, clock, shrine)
                block(3f, 4f, 10f, 8f, primary)
                block(4f, 12f, 2f, 2.5f, secondary)
                block(10f, 12f, 2f, 2.5f, secondary)
                block(5f, 5.5f, 6f, 3f, secondary.copy(alpha = 0.6f))
            }
        }
    }
}

private fun DrawScope.drawPixelBed(
    block: (Float, Float, Float, Float, Color) -> Unit,
    itemId: String,
    primary: Color,
    secondary: Color,
) {
    block(1f, 6f, 2f, 8f, SteelPanel) // Headboard
    block(13f, 8f, 2f, 6f, SteelPanel) // Footboard
    block(2f, 9f, 12f, 3f, primary) // Mattress / quilt
    block(2.5f, 7.2f, 3.5f, 1.8f, ChalkWhite) // Pillow
    if (itemId == "furn_iron_frame_bed") {
        block(5.5f, 7.2f, 3f, 1.8f, ChalkWhite.copy(alpha = 0.85f))
        block(8f, 9f, 5.5f, 3f, secondary)
    }
    block(1.5f, 12f, 13f, 1.5f, AsphaltBlack)
}

private fun DrawScope.drawPixelLight(
    block: (Float, Float, Float, Float, Color) -> Unit,
    itemId: String,
    primary: Color,
    secondary: Color,
) {
    when (itemId) {
        "furn_neon_sign", "furn_neon_clock" -> {
            block(2f, 4f, 12f, 8f, AsphaltBlack)
            block(3f, 5f, 10f, 1.5f, primary)
            block(3f, 9.5f, 10f, 1.5f, secondary)
            block(4f, 7f, 8f, 2f, ChalkWhite)
        }
        "furn_lava_lamp" -> {
            block(5f, 12f, 6f, 2f, SteelPanel)
            block(6f, 4f, 4f, 8f, secondary.copy(alpha = 0.45f))
            block(6.5f, 5f, 2f, 2.5f, primary)
            block(7.5f, 8.5f, 2f, 2.5f, primary)
            block(6.5f, 2.5f, 3f, 1.5f, SteelPanel)
        }
        "furn_floor_lamp" -> {
            block(5f, 2.5f, 6f, 3.5f, primary)
            block(7.5f, 6f, 1f, 7.5f, secondary)
            block(5f, 13.5f, 6f, 1.5f, secondary)
        }
        else -> {
            // Crate & lamp
            block(5f, 2.5f, 6f, 3.5f, primary)
            block(7.5f, 6f, 1f, 2.5f, AsphaltBlack)
            block(4.5f, 8.5f, 7f, 5.5f, secondary)
            block(5.5f, 10f, 5f, 1f, ChalkWhite.copy(alpha = 0.35f))
        }
    }
}

private fun parseSafeColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
