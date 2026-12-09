package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simulation.DoorDashVisitState
import com.example.simulation.NeighborChoice
import com.example.simulation.NeighborVisitState
import com.example.simulation.PoliceChoice
import com.example.simulation.PoliceVisitState
import com.example.simulation.UrbanEncounterChoice
import com.example.simulation.UrbanEncounterState
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import com.example.viewmodel.KrappySessionState

fun activeDoorwayEventKey(session: KrappySessionState): String? {
    session.policeVisit?.takeIf { !it.resolved && it.secondsRemaining > 0 }?.let { visit ->
        return "police_${visit.visitId}_${visit.doorOpened}_${visit.isSwatRaid}"
    }
    session.doorDashVisit?.takeIf { !it.resolved && it.secondsRemaining > 0 }?.let { dash ->
        return "dash_${dash.deliveryId}_${dash.doorOpened}"
    }
    session.neighborVisit?.takeIf { !it.resolved && it.secondsRemaining > 0 }?.let { neighbor ->
        return "neighbor_${neighbor.visitId}_${neighbor.doorOpened}"
    }
    session.urbanEncounter?.takeIf { !it.resolved && it.secondsRemaining > 0 }?.let { enc ->
        return "encounter_${enc.encounterSeq}"
    }
    return null
}

private sealed interface ActiveDoorwayAlert {
    val secondsRemaining: Int
    val maxDurationSec: Int

    data class Police(val visit: PoliceVisitState) : ActiveDoorwayAlert {
        override val secondsRemaining: Int get() = visit.secondsRemaining
        override val maxDurationSec: Int get() = if (visit.doorOpened) 20 else if (visit.isSwatRaid) 14 else 18
    }

    data class DoorDash(val visit: DoorDashVisitState) : ActiveDoorwayAlert {
        override val secondsRemaining: Int get() = visit.secondsRemaining
        override val maxDurationSec: Int get() = 20
    }

    data class Neighbor(val visit: NeighborVisitState) : ActiveDoorwayAlert {
        override val secondsRemaining: Int get() = visit.secondsRemaining
        override val maxDurationSec: Int get() = 20
    }

    data class UrbanEncounter(val encounter: UrbanEncounterState) : ActiveDoorwayAlert {
        override val secondsRemaining: Int get() = encounter.secondsRemaining
        override val maxDurationSec: Int get() = encounter.scenario.secondsRemaining
    }
}

/**
 * Animated doorway alert window & minimized pill anchored in the lower right.
 * Strictly closes when the countdown timer reaches 0, collapses toward the lower-right corner,
 * and flies out diagonally from that same lower-right direction.
 */
@Composable
fun DoorwayEventAlertOverlay(
    session: KrappySessionState,
    coins: Long,
    knockedOut: Boolean,
    isMinimized: Boolean,
    screenShakeAndFlashEnabled: Boolean,
    onAnswerDoor: () -> Unit,
    onPoliceChoice: (PoliceChoice) -> Unit,
    onDoorDashPurchase: () -> Unit,
    onDoorDashDeny: () -> Unit,
    onNeighborChoice: (NeighborChoice) -> Unit,
    onUrbanEncounterChoice: (UrbanEncounterChoice) -> Unit,
    onMinimize: () -> Unit,
    onReopen: () -> Unit,
    topClearance: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    val activePolice = session.policeVisit?.takeIf { !it.resolved && it.secondsRemaining > 0 }
    val activeDash = if (activePolice == null) {
        session.doorDashVisit?.takeIf { !it.resolved && it.secondsRemaining > 0 }
    } else {
        null
    }
    val activeNeighbor = if (activePolice == null && activeDash == null) {
        session.neighborVisit?.takeIf { !it.resolved && it.secondsRemaining > 0 }
    } else {
        null
    }
    val activeEncounter = if (activePolice == null && activeDash == null && activeNeighbor == null) {
        session.urbanEncounter?.takeIf { !it.resolved && it.secondsRemaining > 0 }
    } else {
        null
    }

    val liveAlert: ActiveDoorwayAlert? = when {
        activePolice != null -> ActiveDoorwayAlert.Police(activePolice)
        activeDash != null -> ActiveDoorwayAlert.DoorDash(activeDash)
        activeNeighbor != null -> ActiveDoorwayAlert.Neighbor(activeNeighbor)
        activeEncounter != null -> ActiveDoorwayAlert.UrbanEncounter(activeEncounter)
        else -> null
    }

    var cachedAlert by remember { mutableStateOf<ActiveDoorwayAlert?>(null) }
    if (liveAlert != null) {
        cachedAlert = liveAlert
    }

    val isExpanded = liveAlert != null && !isMinimized && !knockedOut
    val isPillVisible = liveAlert != null && isMinimized && !knockedOut

    BackHandler(enabled = isExpanded) {
        onMinimize()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val alertForLayout = liveAlert ?: cachedAlert
        val isPolicePopup = alertForLayout is ActiveDoorwayAlert.Police
        val compactMode = maxHeight < 420.dp || maxWidth < 360.dp
        val maxPopupWidth = (maxWidth - 12.dp).coerceAtLeast(240.dp).coerceAtMost(410.dp)
        val topReserve = topClearance
        val maxPopupHeight = (maxHeight - topReserve - 8.dp).coerceAtLeast(180.dp)
        val expandedAlignment = Alignment.TopCenter
        val expandedPadding = PaddingValues(start = 6.dp, end = 6.dp, top = topReserve, bottom = 8.dp)

        // Expanded alert card: pinned near top with action buttons always visible at bottom
        AnimatedVisibility(
            visible = isExpanded,
            enter = slideIn(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffset = { size -> IntOffset(x = 0, y = -size.height) },
            ) + scaleIn(
                initialScale = 0.85f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(durationMillis = 190)),
            exit = slideOut(
                animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
                targetOffset = { size -> IntOffset(x = 0, y = -size.height) },
            ) + scaleOut(
                targetScale = 0.85f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = 170)),
            modifier = Modifier
                .align(expandedAlignment)
                .padding(expandedPadding),
        ) {
            val alert = alertForLayout
            if (alert != null) {
                Box(
                    modifier = Modifier
                        .widthIn(max = maxPopupWidth)
                        .fillMaxWidth(if (isPolicePopup) 0.98f else 0.96f)
                        .heightIn(max = maxPopupHeight)
                        .testTag("doorway_event_popup_dialog"),
                ) {
                    when (alert) {
                        is ActiveDoorwayAlert.Police -> if (alert.visit.isSwatRaid) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AsphaltBlack)
                                    .border(2.dp, NeonRed),
                            ) {
                                PopupWindowTopBar(
                                    title = "PRIORITY EVENT • SWAT BREACH",
                                    accent = NeonRed,
                                    secondsRemaining = alert.secondsRemaining,
                                    maxDurationSec = alert.maxDurationSec,
                                    onMinimize = onMinimize,
                                    showPoliceLights = true,
                                    isSwatRaid = true,
                                    compactMode = compactMode,
                                )
                                SwatBreachOverlay(
                                    visit = alert.visit,
                                    screenShakeAndFlashEnabled = screenShakeAndFlashEnabled,
                                    onBarricade = { onPoliceChoice(PoliceChoice.BARRICADE) },
                                    onHideCloset = { onPoliceChoice(PoliceChoice.HIDE_CLOSET) },
                                    onSurrender = { onPoliceChoice(PoliceChoice.COOPERATE) },
                                    onEvadeFireEscape = { onPoliceChoice(PoliceChoice.EVADE_FIRE_ESCAPE) },
                                    compactMode = compactMode,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        } else {
                            PoliceEventChoiceCard(
                                visit = alert.visit,
                                maxDurationSec = alert.maxDurationSec,
                                onAnswerDoor = onAnswerDoor,
                                onChoice = onPoliceChoice,
                                onMinimize = onMinimize,
                                compactMode = compactMode,
                            )
                        }

                        is ActiveDoorwayAlert.DoorDash -> {
                            DoorDashEventChoiceCard(
                                visit = alert.visit,
                                coins = coins,
                                maxDurationSec = alert.maxDurationSec,
                                onAnswerDoor = onAnswerDoor,
                                onAccept = onDoorDashPurchase,
                                onDeny = onDoorDashDeny,
                                onMinimize = onMinimize,
                                compactMode = compactMode,
                            )
                        }

                        is ActiveDoorwayAlert.Neighbor -> {
                            NeighborEventChoiceCard(
                                visit = alert.visit,
                                maxDurationSec = alert.maxDurationSec,
                                onAnswerDoor = onAnswerDoor,
                                onChoice = onNeighborChoice,
                                onMinimize = onMinimize,
                                compactMode = compactMode,
                            )
                        }

                        is ActiveDoorwayAlert.UrbanEncounter -> {
                            UrbanEncounterEventChoiceCard(
                                state = alert.encounter,
                                coins = coins,
                                maxDurationSec = alert.maxDurationSec,
                                onChoice = onUrbanEncounterChoice,
                                onMinimize = onMinimize,
                                compactMode = compactMode,
                            )
                        }
                    }
                }
            }
        }

        // Android-style heads-up notification dropping down into the upper viewport strip
        AnimatedVisibility(
            visible = isPillVisible,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                initialOffsetY = { fullHeight -> -fullHeight - 24 },
            ) + fadeIn(animationSpec = tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 190, easing = FastOutLinearInEasing),
                targetOffsetY = { fullHeight -> -fullHeight - 24 },
            ) + fadeOut(animationSpec = tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topClearance, start = 8.dp, end = 8.dp),
        ) {
            ActiveEventMinimizedPill(
                session = session,
                onReopen = onReopen,
            )
        }
    }
}

@Composable
fun ActiveEventMinimizedPill(
    session: KrappySessionState,
    onReopen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (appLabel, headline, detail, timerSec, accent) = when {
        session.policeVisit != null && !session.policeVisit.resolved && session.policeVisit.secondsRemaining > 0 -> {
            val v = session.policeVisit
            val app = if (v.isSwatRaid) "LAPD SWAT ALERT" else "6TH ST PATROL"
            val title = if (v.isSwatRaid) "SWAT BREACH AT DOOR!" else "KNOCK: ${v.officerName}"
            val sub = if (v.doorOpened) "Tap to respond at doorway" else "Tap to check peephole or hide"
            listOf(app, title, sub, v.secondsRemaining, if (v.isSwatRaid) NeonRed else RainCyan)
        }
        session.doorDashVisit != null && !session.doorDashVisit.resolved && session.doorDashVisit.secondsRemaining > 0 -> {
            val d = session.doorDashVisit
            listOf(
                "DOOR SMASH DELIVERY",
                "${d.dasherName} • ${d.food.name.uppercase()}",
                "Tap notification to answer or decline",
                d.secondsRemaining,
                StreetAmber,
            )
        }
        session.neighborVisit != null && !session.neighborVisit.resolved && session.neighborVisit.secondsRemaining > 0 -> {
            val n = session.neighborVisit
            listOf(
                "240 E 6TH NEIGHBOR",
                "STOOP VISIT: ${n.profile.name}",
                "Tap notification to chat or trade",
                n.secondsRemaining,
                BodegaGreen,
            )
        }
        session.urbanEncounter != null && !session.urbanEncounter.resolved && session.urbanEncounter.secondsRemaining > 0 -> {
            val e = session.urbanEncounter
            listOf(
                "6TH ST URBAN ENCOUNTER",
                e.scenario.title,
                "Tap notification for survival choices",
                e.secondsRemaining,
                Color(android.graphics.Color.parseColor(e.scenario.accentHex)),
            )
        }
        else -> return
    }
    val appTitle = appLabel as String
    val mainHeadline = headline as String
    val subText = detail as String
    val remaining = timerSec as Int
    val accentColor = accent as Color
    val iconVector = when {
        session.policeVisit != null && !session.policeVisit.resolved -> Icons.Default.LocalPolice
        session.doorDashVisit != null && !session.doorDashVisit.resolved -> Icons.Default.Fastfood
        else -> Icons.Default.Person
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(elevation = 10.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF141821).copy(alpha = 0.96f))
            .border(1.5.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .clickable(onClick = onReopen)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("doorway_event_minimized_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.20f))
                .border(1.dp, accentColor.copy(alpha = 0.70f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = "Active Doorway Notification",
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "$appTitle • ${remaining}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = mainHeadline,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = AshGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = "Open Doorway Notification",
                tint = accentColor,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun PopupWindowTopBar(
    title: String,
    accent: Color,
    secondsRemaining: Int,
    maxDurationSec: Int,
    onMinimize: () -> Unit,
    showPoliceLights: Boolean = false,
    isSwatRaid: Boolean = false,
    compactMode: Boolean = false,
) {
    val fraction = (secondsRemaining.toFloat() / maxDurationSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val timerBarColor = if (secondsRemaining <= 5) NeonRed else accent
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showPoliceLights) {
            PoliceCruiserLightbarStrip(isSwatRaid = isSwatRaid)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrickDark)
                .padding(start = if (compactMode) 10.dp else 12.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compactMode) 10.5.sp else 12.sp,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onMinimize,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_minimize_event_popup"),
            ) {
                Icon(
                    imageVector = Icons.Default.SouthEast,
                    contentDescription = "Collapse Alert to Lower Right",
                    tint = ChalkWhite,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(AsphaltBlack),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(timerBarColor),
            )
        }
    }
}

@Composable
private fun PoliceEventChoiceCard(
    visit: PoliceVisitState,
    maxDurationSec: Int,
    onAnswerDoor: () -> Unit,
    onChoice: (PoliceChoice) -> Unit,
    onMinimize: () -> Unit,
    compactMode: Boolean = false,
) {
    val accent = RainCyan
    val contentPad = if (compactMode) 10.dp else 12.dp
    val sectionGap = if (compactMode) 8.dp else 10.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AsphaltBlack)
            .border(2.dp, accent)
            .testTag("police_inspection_panel"),
    ) {
        PopupWindowTopBar(
            title = if (visit.doorOpened) "LAPD DOORWAY CHECK" else "DOORBELL • POLICE AT DOOR",
            accent = accent,
            secondsRemaining = visit.secondsRemaining,
            maxDurationSec = maxDurationSec,
            onMinimize = onMinimize,
            showPoliceLights = true,
            isSwatRaid = false,
            compactMode = compactMode,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = contentPad, end = contentPad, top = contentPad, bottom = sectionGap),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
        ) {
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
                        imageVector = Icons.Default.LocalPolice,
                        contentDescription = "Police Officer Check",
                        tint = accent,
                        modifier = Modifier.size(if (compactMode) 18.dp else 22.dp),
                    )
                    Text(
                        text = visit.officerName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (compactMode) 13.sp else 15.sp,
                        ),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = accent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent),
                ) {
                    Text(
                        text = "${visit.secondsRemaining}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = StreetAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConcreteSurface)
                    .border(1.dp, SteelPanel)
                    .padding(if (compactMode) 8.dp else 10.dp),
            ) {
                Text(
                    text = "\"${visit.officerLine}\"",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compactMode) 12.sp else 13.sp,
                        lineHeight = if (compactMode) 16.sp else 18.sp,
                    ),
                    color = ChalkWhite,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = contentPad, end = contentPad, bottom = contentPad),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!visit.doorOpened) {
                Button(
                    onClick = onAnswerDoor,
                    colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_door_police"),
                ) {
                    Icon(Icons.Default.DoorFront, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OPEN DOOR",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            } else {
                Button(
                    onClick = { onChoice(PoliceChoice.COOPERATE) },
                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("police_btn_cooperate"),
                ) {
                    Text(
                        text = "COOPERATE POLITELY (+KARMA / SAFE)",
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onChoice(PoliceChoice.SHOW_CLEAN_CRIB) },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("police_btn_clean"),
                    ) {
                        Text(
                            text = "SHOW CRIB",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    Button(
                        onClick = { onChoice(PoliceChoice.ACT_SHADY) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = ChalkWhite),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("police_btn_shady"),
                    ) {
                        Text(
                            text = "BLUFF",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onChoice(PoliceChoice.HIDE_CLOSET) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F2D3D), contentColor = RainCyan),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("police_btn_hide"),
                ) {
                    Text(
                        text = "HIDE / EVADE",
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
                Button(
                    onClick = { onChoice(PoliceChoice.EVADE_FIRE_ESCAPE) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E2723), contentColor = StreetAmber),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("police_btn_fire_escape"),
                ) {
                    Text(
                        text = "FIRE ESCAPE",
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
private fun DoorDashEventChoiceCard(
    visit: DoorDashVisitState,
    coins: Long,
    maxDurationSec: Int,
    onAnswerDoor: () -> Unit,
    onAccept: () -> Unit,
    onDeny: () -> Unit,
    onMinimize: () -> Unit,
    compactMode: Boolean = false,
) {
    val cost = if (visit.didKrappyOrder) 0L else visit.food.price
    val contentPad = if (compactMode) 10.dp else 14.dp
    val sectionGap = if (compactMode) 8.dp else 12.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AsphaltBlack)
            .border(2.dp, StreetAmber)
            .testTag("door_dash_panel"),
    ) {
        PopupWindowTopBar(
            title = if (visit.doorOpened) "DOOR SMASH DELIVERY" else "KNOCK KNOCK • DELIVERY",
            accent = StreetAmber,
            secondsRemaining = visit.secondsRemaining,
            maxDurationSec = maxDurationSec,
            onMinimize = onMinimize,
            compactMode = compactMode,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = contentPad, end = contentPad, top = contentPad, bottom = sectionGap),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
        ) {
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
                        imageVector = Icons.Default.Fastfood,
                        contentDescription = "Door Smash Delivery",
                        tint = StreetAmber,
                        modifier = Modifier.size(if (compactMode) 18.dp else 22.dp),
                    )
                    Column {
                        Text(
                            text = visit.dasherName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (compactMode) 13.sp else 15.sp,
                            ),
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${visit.food.name} • ${visit.food.restaurant}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StreetAmber,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = BodegaGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BodegaGreen),
                ) {
                    Text(
                        text = "${visit.secondsRemaining}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = BodegaGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConcreteSurface)
                    .border(1.dp, SteelPanel)
                    .padding(if (compactMode) 8.dp else 10.dp),
            ) {
                Text(
                    text = "\"${visit.dasherLine}\"",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compactMode) 12.sp else 14.sp,
                        lineHeight = if (compactMode) 16.sp else 19.sp,
                    ),
                    color = ChalkWhite,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = contentPad, end = contentPad, bottom = contentPad),
        ) {
            if (!visit.doorOpened) {
                Button(
                    onClick = onAnswerDoor,
                    colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_door_dash"),
                ) {
                    Icon(Icons.Default.DoorFront, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OPEN DOOR FOR DOOR SMASH",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onAccept,
                        enabled = coins >= cost,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BodegaGreen,
                            contentColor = AsphaltBlack,
                            disabledContainerColor = ConcreteSurface,
                            disabledContentColor = AshGrey,
                        ),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("doordash_btn_accept"),
                    ) {
                        Text(
                            text = if (cost == 0L) "RECEIVE FREE" else "TAKE ($$cost)",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    Button(
                        onClick = onDeny,
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("doordash_btn_deny"),
                    ) {
                        Text(
                            text = "NOT MINE",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeighborEventChoiceCard(
    visit: NeighborVisitState,
    maxDurationSec: Int,
    onAnswerDoor: () -> Unit,
    onChoice: (NeighborChoice) -> Unit,
    onMinimize: () -> Unit,
    compactMode: Boolean = false,
) {
    val contentPad = if (compactMode) 10.dp else 14.dp
    val sectionGap = if (compactMode) 8.dp else 12.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AsphaltBlack)
            .border(2.dp, BodegaGreen)
            .testTag("neighbor_visit_panel"),
    ) {
        PopupWindowTopBar(
            title = if (visit.doorOpened) "STOOP VISIT • NEIGHBOR" else "KNOCK KNOCK • NEIGHBOR",
            accent = BodegaGreen,
            secondsRemaining = visit.secondsRemaining,
            maxDurationSec = maxDurationSec,
            onMinimize = onMinimize,
            compactMode = compactMode,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = contentPad, end = contentPad, top = contentPad, bottom = sectionGap),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
        ) {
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
                        imageVector = Icons.Default.Person,
                        contentDescription = "Neighbor Visit",
                        tint = BodegaGreen,
                        modifier = Modifier.size(if (compactMode) 18.dp else 22.dp),
                    )
                    Text(
                        text = visit.profile.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (compactMode) 13.sp else 15.sp,
                        ),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = BodegaGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BodegaGreen),
                ) {
                    Text(
                        text = "${visit.secondsRemaining}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = StreetAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConcreteSurface)
                    .border(1.dp, SteelPanel)
                    .padding(if (compactMode) 8.dp else 10.dp),
            ) {
                Text(
                    text = "\"${visit.greetingLine}\"",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compactMode) 12.sp else 14.sp,
                        lineHeight = if (compactMode) 16.sp else 19.sp,
                    ),
                    color = ChalkWhite,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = contentPad, end = contentPad, bottom = contentPad),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!visit.doorOpened) {
                Button(
                    onClick = onAnswerDoor,
                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_door_neighbor"),
                ) {
                    Icon(Icons.Default.DoorFront, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OPEN DOOR",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            } else {
                Button(
                    onClick = { onChoice(NeighborChoice.TRADE_FAVOR) },
                    colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("neighbor_btn_favor"),
                ) {
                    Text(
                        text = visit.favorTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onChoice(NeighborChoice.CHILL_CHAT) },
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("neighbor_btn_chill"),
                    ) {
                        Text(
                            text = "CHILL CHAT",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    Button(
                        onClick = { onChoice(NeighborChoice.TURN_AWAY) },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("neighbor_btn_decline"),
                    ) {
                        Text(
                            text = "MAYBE LATER",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrbanEncounterEventChoiceCard(
    state: UrbanEncounterState,
    coins: Long,
    maxDurationSec: Int,
    onChoice: (UrbanEncounterChoice) -> Unit,
    onMinimize: () -> Unit,
    compactMode: Boolean = false,
) {
    val sc = state.scenario
    val accent = Color(android.graphics.Color.parseColor(sc.accentHex))
    val contentPad = if (compactMode) 10.dp else 14.dp
    val sectionGap = if (compactMode) 8.dp else 12.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AsphaltBlack)
            .border(2.dp, accent)
            .testTag("urban_encounter_panel"),
    ) {
        PopupWindowTopBar(
            title = if (state.resolved) "ENCOUNTER RESOLVED" else sc.title,
            accent = accent,
            secondsRemaining = state.secondsRemaining,
            maxDurationSec = maxDurationSec,
            onMinimize = onMinimize,
            compactMode = compactMode,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = contentPad, end = contentPad, top = contentPad, bottom = sectionGap),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(if (compactMode) 24.dp else 28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = sc.npcName,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = sc.npcName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (compactMode) 13.sp else 15.sp,
                        ),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent),
                ) {
                    Text(
                        text = "${state.secondsRemaining}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConcreteSurface)
                    .border(1.dp, SteelPanel)
                    .padding(if (compactMode) 8.dp else 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = sc.description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (compactMode) 12.sp else 13.sp,
                            lineHeight = if (compactMode) 16.sp else 18.sp,
                        ),
                        color = ChalkWhite,
                    )
                    Text(
                        text = sc.promptQuestion,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compactMode) 11.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accent,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = contentPad, end = contentPad, bottom = contentPad),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onChoice(UrbanEncounterChoice.OPTION_A) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AsphaltBlack),
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("urban_encounter_btn_option_a"),
            ) {
                Text(
                    text = sc.optionATitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onChoice(UrbanEncounterChoice.OPTION_B) },
                    colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("urban_encounter_btn_option_b"),
                ) {
                    Text(
                        text = sc.optionBTitle,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
                Button(
                    onClick = { onChoice(UrbanEncounterChoice.DISMISS) },
                    colors = ButtonDefaults.buttonColors(containerColor = ConcreteSurface, contentColor = AshGrey),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(0.8f)
                        .heightIn(min = 48.dp)
                        .testTag("urban_encounter_btn_dismiss"),
                ) {
                    Text(
                        text = "DISMISS",
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
