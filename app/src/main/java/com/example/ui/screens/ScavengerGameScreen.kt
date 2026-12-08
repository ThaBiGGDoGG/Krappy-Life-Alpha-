package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EnergySavingsLeaf
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sanitizer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.PoliceScannerState
import com.example.simulation.RagdollPhysics
import com.example.simulation.ScavengeItemCategory
import com.example.simulation.ScavengeLocationId
import com.example.simulation.ScavengeRunState
import com.example.simulation.ScavengeSpot
import com.example.simulation.ScavengedItem
import com.example.simulation.ScavengerEngine
import com.example.ui.components.parseHexColor
import com.example.ui.ragdoll.RagdollEmotionSystem
import com.example.ui.ragdoll.drawKrappyRagdoll3D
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
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ScavengerGameScreen(
    save: KrappySave,
    onUseItem: (ScavengedItem) -> Unit,
    onFinishHaul: (items: List<ScavengedItem>, coins: Int, locationTitle: String) -> Unit,
    onPlayRummageSfx: () -> Unit,
    onPlayJackpotSfx: () -> Unit,
    onPlayAlertSfx: () -> Unit,
    modifier: Modifier = Modifier,
    scannerState: PoliceScannerState = PoliceScannerState(),
    onToggleOrAcquireScanner: () -> Unit = {},
    onCycleScannerChannel: () -> Unit = {},
    onToggleScannerCollapse: () -> Unit = {},
    onToggleScannerHold: () -> Unit = {},
    onCycleScannerBank: () -> Unit = {},
    onCycleScannerArea: () -> Unit = {},
    onShareArcadeNow: (gameTitle: String, summary: String, preferVideo: Boolean) -> Unit = { _, _, _ -> },
    onArcadeRoundStart: (String) -> Unit = {},
    catalog: List<ShopItem> = emptyList(),
) {
    var selectedLocation by remember { mutableStateOf(ScavengeLocationId.SIXTH_ST_ALLEY) }
    var runState by remember { mutableStateOf(ScavengerEngine.createInitialRun(selectedLocation)) }
    var showStashModal by remember { mutableStateOf(false) }
    var showLootModal by remember { mutableStateOf(false) }
    var animClockSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }
    val ragdoll = remember { RagdollPhysics() }
    val emotionSystem = remember { RagdollEmotionSystem() }
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }

    // Sync location change to run state
    fun startNewExpedition(loc: ScavengeLocationId) {
        selectedLocation = loc
        showLootModal = false
        showStashModal = false
        runState = ScavengerEngine.createInitialRun(loc)
        onArcadeRoundStart("DUMPSTER SEARCH")
    }

    val brokenJunkItems = remember(runState.collectedItems) {
        runState.collectedItems.filter { it.category == ScavengeItemCategory.BROKEN_JUNK }
    }
    val brokenJunkTotalValue = remember(brokenJunkItems) {
        brokenJunkItems.sumOf { it.coinValue }
    }

    fun sellAllBrokenJunk() {
        if (brokenJunkItems.isEmpty()) return
        val cashEarned = brokenJunkTotalValue
        val countSold = brokenJunkItems.size
        brokenJunkItems.forEach { junk -> onUseItem(junk) }
        onPlayJackpotSfx()
        runState = runState.copy(
            collectedItems = runState.collectedItems.filterNot { it.category == ScavengeItemCategory.BROKEN_JUNK },
            notificationBanner = "SOLD $countSold BROKEN ITEMS FOR +$$cashEarned CASH!",
        )
    }

    // Main real-time simulation & ragdoll physics loop
    val latestRunState by rememberUpdatedState(runState)
    val latestSave by rememberUpdatedState(save)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0.008f, 0.05f)
                lastNanos = nanos
                animClockSec += dt
                frameTick = nanos
                emotionSystem.step(dt)

                val current = latestRunState
                if (canvasW > 0f && canvasH > 0f) {
                    val groundY = canvasH * 0.78f
                    ragdoll.initIfNeeded(canvasW * 0.5f, groundY)
                    ragdoll.stepHustleRunner(
                        targetX = current.playerXNorm * canvasW,
                        boundsW = canvasW,
                        boundsH = canvasH,
                        floorY = groundY,
                        isRunning = !current.isRunFinished,
                        dtSec = dt,
                        isCrouching = current.isSearching,
                    )
                }

                if (!current.isRunFinished) {
                    val updated = ScavengerEngine.tickRun(current, dt)
                    if (updated != current) {
                        if (updated.lastDiscoveredItem != null && updated.dumpstersSearchedCount > current.dumpstersSearchedCount) {
                            onPlayJackpotSfx()
                            ragdoll.triggerHustleCatch()
                            if (canvasW > 0f && canvasH > 0f) {
                                emotionSystem.spawnPokeBurst(
                                    origin = Offset(current.playerXNorm * canvasW, canvasH * 0.55f),
                                    happiness = latestSave.happiness.coerceAtLeast(80.0),
                                    energy = latestSave.energy.coerceAtLeast(80.0),
                                )
                            }
                        }
                        if (!current.isPatrolAlertActive && updated.isPatrolAlertActive) {
                            onPlayAlertSfx()
                            if (canvasW > 0f && canvasH > 0f) {
                                ragdoll.triggerHustleHit(current.playerXNorm * canvasW, canvasH * 0.65f)
                            }
                        }
                        if (updated.isRunFinished && !current.isRunFinished) {
                            onPlayAlertSfx()
                            showLootModal = true
                        }
                        runState = updated
                    }
                }
            }
        }
    }

    // Nearby dumpster detection (generous range matched to realistic commercial dumpster width)
    val nearbySpot = remember(runState.playerXNorm, runState.spots, runState.isRunFinished) {
        if (runState.isRunFinished) {
            null
        } else {
            runState.spots.firstOrNull { spot ->
                !spot.isSearched && abs(spot.xNorm - runState.playerXNorm) <= 0.105f
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top Location Selector & Alert / Stash Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = BrickDark),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, BorderPixel, RoundedCornerShape(8.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = StreetAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = runState.location.areaCode,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = SilkscreenFamily,
                            ),
                            color = StreetAmber,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                onShareArcadeNow(
                                    "URBAN SCAVENGER",
                                    "${runState.location.title} • +$${runState.totalCoinsFound} • ${runState.collectedItems.size} items",
                                    true,
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RainCyan,
                                contentColor = AsphaltBlack,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("btn_scavenge_share_now"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Highlight Now",
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "SHARE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                            )
                        }

                        // Stash Sack Button
                        Button(
                            onClick = { showStashModal = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SteelPanel,
                                contentColor = ChalkWhite,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scavenge_stash_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = "Stash",
                                modifier = Modifier.size(14.dp),
                                tint = BodegaGreen,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "STASH (${runState.collectedItems.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            )
                        }
                    }
                }

                // Location Title, 30s Countdown Timer & Dumpsters Searched
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = runState.location.title.uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = parseHexColor(runState.location.primaryColorHex),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "DUMPSTERS: ${runState.dumpstersSearchedCount} • BAG: ${runState.collectedItems.size} • JUNK: $$brokenJunkTotalValue",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = ChalkWhite.copy(alpha = 0.85f),
                        )
                    }

                    // Prominent 30s Countdown Clock Badge
                    val secsLeft = runState.timeLeftSec.toInt().coerceAtLeast(0)
                    val timerColor = when {
                        secsLeft <= 5 -> NeonRed
                        secsLeft <= 10 -> StreetAmber
                        else -> BodegaGreen
                    }
                    Surface(
                        color = timerColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, timerColor),
                        modifier = Modifier.testTag("scavenge_timer_badge"),
                    ) {
                        Text(
                            text = "${secsLeft}s LEFT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = SilkscreenFamily,
                            ),
                            color = timerColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // 30-Second Timer Progress Bar
                val timerFraction = (runState.timeLeftSec / runState.totalTimeLimitSec).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { timerFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = when {
                        runState.timeLeftSec <= 5f -> NeonRed
                        runState.timeLeftSec <= 10f -> StreetAmber
                        else -> BodegaGreen
                    },
                    trackColor = ConcreteSurface,
                )

                // Location Switcher Pills (allows jumping between DTLA 6th St spots)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(ScavengeLocationId.entries) { loc ->
                        val isSelected = loc == runState.location
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) parseHexColor(loc.primaryColorHex).copy(alpha = 0.25f) else SteelPanel,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) parseHexColor(loc.primaryColorHex) else DimSlate,
                            ),
                            modifier = Modifier
                                .clickable {
                                    if (!runState.isSearching) {
                                        startNewExpedition(loc)
                                    }
                                }
                                .testTag("scavenge_loc_${loc.name.lowercase()}"),
                        ) {
                            Text(
                                text = loc.title.substringBefore(" ").uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (isSelected) ChalkWhite else AshGrey,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Notification / Status Banner
        Surface(
            color = if (runState.isPatrolAlertActive) NeonRed.copy(alpha = 0.25f) else Color(0xFF1B202A),
            shape = RoundedCornerShape(4.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (runState.isPatrolAlertActive) NeonRed else StreetAmber.copy(alpha = 0.6f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (runState.isPatrolAlertActive) {
                        "PATROL SPOTLIGHT SWEEP! DUCK BEHIND COVER [${runState.patrolCountdownSec}s]!"
                    } else {
                        runState.notificationBanner
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = if (runState.isPatrolAlertActive) NeonRed else StreetAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 2D Gritty Urban Scavenging Environment Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .border(2.dp, BorderPixel, RoundedCornerShape(8.dp)),
        ) {
            val textMeasurer = rememberTextMeasurer()

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { sz ->
                        canvasW = sz.width.toFloat()
                        canvasH = sz.height.toFloat()
                    }
                    .pointerInput(runState.isSearching) {
                        detectTapGestures { offset ->
                            // Tap-to-walk across location ground
                            if (!runState.isSearching && size.width > 0) {
                                val targetNorm = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                                runState = runState.copy(playerXNorm = targetNorm)
                            }
                        }
                    }
                    .testTag("scavenge_world_canvas"),
            ) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                drawScavengeEnvironment(
                    location = runState.location,
                    timeSec = animClockSec,
                    w = size.width,
                    h = size.height,
                    alertActive = runState.isPatrolAlertActive,
                )

                // Draw Realistic Commercial Dumpsters scaled in authentic ratio to Krappy
                val groundY = size.height * 0.78f
                val ragdollScale = (groundY / 530f).coerceIn(0.56f, 0.84f)
                runState.spots.forEach { spot ->
                    val sx = spot.xNorm * size.width
                    drawScavengeSpotGraphic(
                        spot = spot,
                        x = sx,
                        groundY = groundY,
                        ragdollScale = ragdollScale,
                        isTargeted = nearbySpot?.id == spot.id,
                        isBeingSearched = runState.isSearching && runState.searchSpotId == spot.id,
                        timeSec = animClockSec,
                        textMeasurer = textMeasurer,
                    )
                }

                // Draw Articulated 3D Krappy Ragdoll holding expanding black Garbage Bag
                val px = runState.playerXNorm * size.width
                if (ragdoll.nodes.size == 15) {
                    val pivotX = ragdoll.pelvisCenter().x
                    val hat = itemMap[save.equippedHatId]
                    val shirt = itemMap[save.equippedShirtId]
                    val pants = itemMap[save.equippedPantsId]
                    val shoes = itemMap[save.equippedShoesId]
                    val accessory = itemMap[save.equippedAccessoryId]
                    scale(scaleX = ragdollScale, scaleY = ragdollScale, pivot = Offset(pivotX, groundY)) {
                        drawKrappyRagdoll3D(
                            ragdoll = ragdoll,
                            floorY = groundY,
                            hatColor = parseHexColor(hat?.primaryColorHex ?: "#1B1D24"),
                            hatAccent = parseHexColor(hat?.secondaryColorHex ?: "#B0B7C3"),
                            hatId = save.equippedHatId,
                            shirtColor = parseHexColor(shirt?.primaryColorHex ?: "#181A20"),
                            shirtAccent = parseHexColor(shirt?.secondaryColorHex ?: "#8C93A0"),
                            shirtId = save.equippedShirtId,
                            pantsColor = parseHexColor(pants?.primaryColorHex ?: "#1F2633"),
                            pantsAccent = parseHexColor(pants?.secondaryColorHex ?: "#3B4659"),
                            shoeColor = parseHexColor(shoes?.primaryColorHex ?: "#CFD4DC"),
                            shoeAccent = parseHexColor(shoes?.secondaryColorHex ?: "#4E545E"),
                            shoeId = save.equippedShoesId,
                            accessoryId = save.equippedAccessoryId,
                            accessoryColor = parseHexColor(accessory?.primaryColorHex ?: "#E6B422"),
                            save = save,
                            isSleeping = false,
                            isKnockedOut = false,
                            isFlailing = ragdoll.isHustleHitActive() || runState.isPatrolAlertActive,
                            hasOpenMoneyBag = false,
                            hasGarbageBag = true,
                            garbageBagFillCount = runState.collectedItems.size,
                            timeSec = animClockSec,
                        )
                    }
                }
                emotionSystem.draw(this, textMeasurer)

                // Draw Search Progress Bar above Krappy when rummaging
                if (runState.isSearching) {
                    val barW = 70f
                    val barH = 8f
                    val barX = px - barW / 2f
                    val barY = groundY - 210f * (groundY / 530f).coerceIn(0.56f, 0.84f)
                    drawRoundRect(
                        color = AsphaltBlack.copy(alpha = 0.85f),
                        topLeft = Offset(barX - 2, barY - 2),
                        size = Size(barW + 4, barH + 4),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                    drawRoundRect(
                        color = BodegaGreen,
                        topLeft = Offset(barX, barY),
                        size = Size(barW * runState.searchProgress, barH),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }

                // Sweeping Patrol Spotlight Beam
                if (runState.isPatrolAlertActive) {
                    val sweepPhase = sin(animClockSec * 4.5f)
                    val spotX = size.width * (0.5f + 0.4f * sweepPhase)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(spotX, groundY - 20f),
                            radius = 90f,
                        ),
                        radius = 90f,
                        center = Offset(spotX, groundY - 20f),
                    )
                }
            }

            // Quick Floating Search Prompt
            if (nearbySpot != null && !runState.isSearching) {
                Surface(
                    color = AsphaltBlack.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, BodegaGreen),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .clickable {
                            onPlayRummageSfx()
                            runState = ScavengerEngine.startSearching(runState, nearbySpot.id)
                        }
                        .testTag("scavenge_search_prompt_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = BodegaGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "SEARCH ${nearbySpot.name.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                        )
                    }
                }
            }
        }

        // Tactile Control Bar: Move Left, Search, Move Right, Extraction
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Move Left Button
            Button(
                onClick = {
                    if (!runState.isSearching) {
                        val nextX = (runState.playerXNorm - 0.08f).coerceIn(0.08f, 0.92f)
                        runState = runState.copy(playerXNorm = nextX)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SteelPanel),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("scavenge_move_left_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Move Left",
                    tint = ChalkWhite,
                    modifier = Modifier.size(24.dp),
                )
            }

            // Primary Context Action Button (SEARCH / CANCEL / RESTART)
            Button(
                onClick = {
                    when {
                        runState.isSearching -> {
                            runState = ScavengerEngine.cancelSearching(runState)
                        }
                        nearbySpot != null -> {
                            onPlayRummageSfx()
                            runState = ScavengerEngine.startSearching(runState, nearbySpot.id)
                        }
                        runState.isRunFinished -> {
                            startNewExpedition(runState.location)
                        }
                    }
                },
                enabled = nearbySpot != null || runState.isSearching || runState.isRunFinished,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        runState.isSearching -> NeonRed
                        nearbySpot != null -> BodegaGreen
                        else -> SteelPanel
                    },
                    contentColor = if (nearbySpot != null && !runState.isSearching) AsphaltBlack else ChalkWhite,
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1.8f)
                    .height(48.dp)
                    .testTag("scavenge_action_btn"),
            ) {
                when {
                    runState.isSearching -> {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CANCEL", style = MaterialTheme.typography.titleSmall)
                    }
                    nearbySpot != null -> {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RUMMAGE", style = MaterialTheme.typography.titleSmall)
                    }
                    runState.isRunFinished -> {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESET RUN", style = MaterialTheme.typography.titleSmall)
                    }
                    else -> {
                        Text("WALK TO SPOT", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            // Move Right Button
            Button(
                onClick = {
                    if (!runState.isSearching) {
                        val nextX = (runState.playerXNorm + 0.08f).coerceIn(0.08f, 0.92f)
                        runState = runState.copy(playerXNorm = nextX)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SteelPanel),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("scavenge_move_right_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Move Right",
                    tint = ChalkWhite,
                    modifier = Modifier.size(24.dp),
                )
            }

            // Finish & Sell / Extract Button
            if (runState.isRunFinished) {
                Button(
                    onClick = { showLootModal = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StreetAmber,
                        contentColor = AsphaltBlack,
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("btn_scavenge_open_summary"),
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "CASH IN",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            } else {
                Button(
                    onClick = {
                        runState = runState.copy(isRunFinished = true, isSearching = false)
                        showLootModal = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StreetAmber,
                        contentColor = AsphaltBlack,
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("scavenge_extract_btn"),
                ) {
                    Text(
                        text = "CASH IN",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    // Stash Inventory Modal
    if (showStashModal) {
        Dialog(onDismissRequest = { showStashModal = false }) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrickDark,
                border = androidx.compose.foundation.BorderStroke(2.dp, BorderPixel),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SCAVENGE STASH (${runState.collectedItems.size})",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = SilkscreenFamily,
                            ),
                            color = StreetAmber,
                        )
                        IconButton(onClick = { showStashModal = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = ChalkWhite)
                        }
                    }

                    if (runState.collectedItems.isEmpty()) {
                        Text(
                            text = "Your loot sack is empty! Walk to glowing containers and tap RUMMAGE to scavenge food, tools, and cash.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AshGrey,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                        ) {
                            items(runState.collectedItems) { item ->
                                ScavengeItemRow(
                                    item = item,
                                    onUseNow = {
                                        onUseItem(item)
                                        // Remove consumed item from run haul
                                        val remaining = runState.collectedItems.toMutableList()
                                        remaining.remove(item)
                                        runState = runState.copy(collectedItems = remaining)
                                    },
                                )
                            }
                        }
                    }

                    if (brokenJunkItems.isNotEmpty()) {
                        Button(
                            onClick = { sellAllBrokenJunk() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StreetAmber,
                                contentColor = AsphaltBlack,
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_sell_all_broken_junk_stash"),
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SELL ${brokenJunkItems.size} BROKEN ITEMS FOR +$$brokenJunkTotalValue CASH",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = { showStashModal = false },
                            colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        ) {
                            Text("DONE")
                        }
                    }
                }
            }
        }
    }

    // 30s Run Complete / Pawn & Extraction Modal
    if (showLootModal) {
        val totalRemainingCash = runState.collectedItems.sumOf { it.coinValue }
        Dialog(onDismissRequest = { showLootModal = false }) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrickDark,
                border = androidx.compose.foundation.BorderStroke(2.dp, StreetAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = if (runState.timeLeftSec <= 0f) "30S TIME'S UP!" else "DUMPSTER HAUL",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = SilkscreenFamily,
                                ),
                                color = StreetAmber,
                            )
                            Text(
                                text = "SEARCHED ${runState.dumpstersSearchedCount} DUMPSTERS • ${runState.collectedItems.size} ITEMS IN BAG",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = RainCyan,
                            )
                        }
                        IconButton(onClick = { showLootModal = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = ChalkWhite)
                        }
                    }

                    if (brokenJunkItems.isNotEmpty()) {
                        Button(
                            onClick = { sellAllBrokenJunk() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StreetAmber,
                                contentColor = AsphaltBlack,
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_sell_all_broken_junk_summary"),
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PAWN ALL BROKEN ITEMS (+$$brokenJunkTotalValue CASH)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }

                    if (runState.collectedItems.isEmpty()) {
                        Text(
                            text = "Garbage bag cashed out! Ready for another 30-second dumpster rush.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BodegaGreen,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                        ) {
                            items(runState.collectedItems) { item ->
                                ScavengeItemRow(
                                    item = item,
                                    onUseNow = {
                                        onUseItem(item)
                                        onPlayJackpotSfx()
                                        val remaining = runState.collectedItems.toMutableList()
                                        remaining.remove(item)
                                        runState = runState.copy(collectedItems = remaining)
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (runState.collectedItems.isNotEmpty()) {
                            Button(
                                onClick = {
                                    onFinishHaul(
                                        runState.collectedItems,
                                        totalRemainingCash,
                                        runState.location.title,
                                    )
                                    onPlayJackpotSfx()
                                    runState = runState.copy(collectedItems = emptyList())
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BodegaGreen,
                                    contentColor = AsphaltBlack,
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_cash_in_all_haul"),
                            ) {
                                Text(
                                    text = "COLLECT ALL (+$$totalRemainingCash)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                        Button(
                            onClick = { startNewExpedition(runState.location) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RainCyan,
                                contentColor = AsphaltBlack,
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_new_30s_dumpster_run"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "NEW 30s RUN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScavengeItemRow(
    item: ScavengedItem,
    onUseNow: () -> Unit,
) {
    val isBrokenJunk = item.category == ScavengeItemCategory.BROKEN_JUNK
    Surface(
        color = SteelPanel,
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, parseHexColor(item.rarityColorHex)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = parseHexColor(item.rarityColorHex),
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.5.sp),
                    color = ChalkWhite.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // Buff indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    if (isBrokenJunk) Text("BROKEN JUNK", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = Color(0xFF94A3B8))
                    if (item.hungerBonus > 0) Text("+${item.hungerBonus.toInt()} FOOD", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = BodegaGreen)
                    if (item.hygieneBonus > 0) Text("+${item.hygieneBonus.toInt()} SOAP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = RainCyan)
                    if (item.energyBonus > 0) Text("+${item.energyBonus.toInt()} ENERGY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = StreetAmber)
                    if (item.furnitureRepairBonus > 0) Text("+${item.furnitureRepairBonus.toInt()}% REPAIR", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = Color(0xFFFFB74D))
                    if (item.coinValue > 0) Text("+$${item.coinValue}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = StreetAmber)
                }
            }

            Button(
                onClick = onUseNow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBrokenJunk) StreetAmber else BodegaGreen,
                    contentColor = AsphaltBlack,
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("use_scavenged_item_${item.id}"),
            ) {
                Text(
                    text = if (isBrokenJunk) "SELL +$${item.coinValue}" else "USE NOW",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

private fun DrawScope.drawScavengeEnvironment(
    location: ScavengeLocationId,
    timeSec: Float,
    w: Float,
    h: Float,
    alertActive: Boolean,
) {
    val groundY = h * 0.78f

    // Sky / Back wall gradient
    val skyTop = when (location) {
        ScavengeLocationId.SIXTH_ST_ALLEY -> Color(0xFF181416)
        ScavengeLocationId.LA_VIADUCT_YARD -> Color(0xFF141A16)
        ScavengeLocationId.ALAMEDA_RAILYARD -> Color(0xFF12171E)
        ScavengeLocationId.LA_RIVER_WASH -> Color(0xFF10191B)
    }
    val skyBottom = when (location) {
        ScavengeLocationId.SIXTH_ST_ALLEY -> Color(0xFF261D1E)
        ScavengeLocationId.LA_VIADUCT_YARD -> Color(0xFF1F281E)
        ScavengeLocationId.ALAMEDA_RAILYARD -> Color(0xFF1A222C)
        ScavengeLocationId.LA_RIVER_WASH -> Color(0xFF162428)
    }
    drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBottom), endY = groundY),
        size = Size(w, groundY),
    )

    // Location-specific environmental backdrop
    when (location) {
        ScavengeLocationId.SIXTH_ST_ALLEY -> {
            // Brick DTLA tenements with fire escapes and streetlight
            drawRect(Color(0xFF382324), topLeft = Offset(10f, groundY - 140f), size = Size(w * 0.35f, 140f))
            drawRect(Color(0xFF2E1C1D), topLeft = Offset(w * 0.45f, groundY - 160f), size = Size(w * 0.5f, 160f))
            for (i in 0 until 5) {
                val ly = groundY - 40f - i * 22f
                drawLine(Color(0xFF55383A), Offset(w * 0.50f, ly), Offset(w * 0.62f, ly), strokeWidth = 3f)
            }
            drawLine(Color(0xFF4A4444), Offset(w * 0.12f, groundY), Offset(w * 0.12f, groundY - 120f), strokeWidth = 4f)
            drawCircle(Color(0xFFFFEE58).copy(alpha = 0.5f), 10f, Offset(w * 0.12f, groundY - 120f))
        }
        ScavengeLocationId.LA_VIADUCT_YARD -> {
            // Concrete 6th Street Viaduct arches & palm tree silhouette
            drawLine(Color(0xFF2E3D2A), Offset(w * 0.08f, groundY), Offset(w * 0.08f, groundY - 150f), strokeWidth = 8f)
            for (m in -2..2) {
                drawLine(Color(0xFF43583C), Offset(w * 0.08f, groundY - 150f), Offset(w * 0.08f + m * 14f, groundY - 135f + abs(m) * 4f), strokeWidth = 3f)
            }
            val archPath = Path().apply {
                moveTo(w * 0.35f, groundY)
                lineTo(w * 0.95f, groundY)
                lineTo(w * 0.92f, groundY - 90f)
                lineTo(w * 0.40f, groundY - 90f)
                close()
            }
            drawPath(archPath, Color(0xFF4D4742))
            drawOval(skyBottom, Offset(w * 0.50f, groundY - 62f), Size(w * 0.25f, 65f))
        }
        ScavengeLocationId.ALAMEDA_RAILYARD -> {
            // Alameda / BNSF Freight boxcars on siding
            drawRoundRect(Color(0xFF243343), topLeft = Offset(w * 0.05f, groundY - 95f), size = Size(w * 0.40f, 95f), cornerRadius = CornerRadius(4f, 4f))
            drawRoundRect(Color(0xFF1E2B38), topLeft = Offset(w * 0.55f, groundY - 95f), size = Size(w * 0.40f, 95f), cornerRadius = CornerRadius(4f, 4f))
            drawLine(Color(0xFF424F60), Offset(0f, groundY - 8f), Offset(w, groundY - 8f), strokeWidth = 4f)
            drawLine(Color(0xFF323B47), Offset(0f, groundY - 2f), Offset(w, groundY - 2f), strokeWidth = 3f)
        }
        ScavengeLocationId.LA_RIVER_WASH -> {
            // Sloped LA River concrete channel pilings & storm water reflection
            for (p in 0 until 4) {
                val px = w * (0.15f + p * 0.25f)
                drawRect(Color(0xFF2A3438), topLeft = Offset(px, groundY - 120f), size = Size(24f, 120f))
            }
            for (r in 0 until 10) {
                val rx = w * (0.04f + r * 0.09f)
                val ripple = sin(timeSec * 3f + r) * 5f
                drawLine(Color(0xFF385258), Offset(rx, groundY - 8f), Offset(rx + 22f + ripple, groundY - 8f), strokeWidth = 2.5f)
            }
        }
    }

    // Muddy / Asphault Ground plane
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF1E2228), Color(0xFF0F1115)),
            startY = groundY,
        ),
        topLeft = Offset(0f, groundY),
        size = Size(w, h - groundY),
    )
    drawLine(Color(0xFF3A424E), Offset(0f, groundY), Offset(w, groundY), strokeWidth = 2.5f)
}

private fun DrawScope.drawScavengeSpotGraphic(
    spot: ScavengeSpot,
    x: Float,
    groundY: Float,
    ragdollScale: Float,
    isTargeted: Boolean,
    isBeingSearched: Boolean,
    timeSec: Float,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
) {
    // Commercial 4-yard dumpster sized realistically relative to Krappy's scaled body height
    val spotW = (138f * ragdollScale).coerceIn(82f, 134f)
    val spotH = (102f * ragdollScale).coerceIn(64f, 102f)
    val wheelR = (6.5f * ragdollScale).coerceIn(4f, 7f)
    val bodyBottomY = groundY - wheelR * 1.4f
    val topY = bodyBottomY - spotH
    val leftX = x - spotW * 0.5f
    val rightX = x + spotW * 0.5f
    val outline = Color(0xFF0A0C10)

    val pulse = if (isTargeted) (0.65f + 0.35f * sin(timeSec * 8f)) else 0f
    val accentColor = if (spot.isSearched) DimSlate else if (isTargeted) BodegaGreen else StreetAmber

    // Ground shadow beneath dumpster
    drawOval(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(leftX - 6f, groundY - 5f),
        size = Size(spotW + 12f, 11f),
    )

    // Pulsing target halo when Krappy stands close
    if (isTargeted && !spot.isSearched) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(BodegaGreen.copy(alpha = 0.35f * pulse), Color.Transparent),
                center = Offset(x, bodyBottomY - spotH * 0.5f),
                radius = spotW * 0.85f,
            ),
            radius = spotW * 0.85f,
            center = Offset(x, bodyBottomY - spotH * 0.5f),
        )
    }

    // Choose authentic commercial steel dumpster paint color per bin
    val (paintTop, paintBottom) = when {
        spot.isSearched -> Color(0xFF333B3F) to Color(0xFF1F2428)
        spot.name.contains("Blue", ignoreCase = true) -> Color(0xFF1D4ED8) to Color(0xFF1E3A8A)
        spot.name.contains("Rusty", ignoreCase = true) -> Color(0xFF7C2D12) to Color(0xFF431407)
        spot.name.contains("Industrial", ignoreCase = true) || spot.name.contains("Skid Row", ignoreCase = true) ->
            Color(0xFFCA8A04) to Color(0xFF854D0E)
        spot.name.contains("Roll-Off", ignoreCase = true) -> Color(0xFF475569) to Color(0xFF1E293B)
        else -> Color(0xFF15803D) to Color(0xFF14532D) // Classic commercial green dumpster
    }

    // Steel caster wheels
    val wheelOffsets = listOf(leftX + spotW * 0.16f, rightX - spotW * 0.16f)
    for (wx in wheelOffsets) {
        drawRect(Color(0xFF475569), Offset(wx - 4f, bodyBottomY - 3f), Size(8f, wheelR))
        drawCircle(Color(0xFF0F172A), wheelR, Offset(wx, groundY - wheelR * 0.85f))
        drawCircle(Color(0xFF64748B), wheelR * 0.42f, Offset(wx, groundY - wheelR * 0.85f))
        drawCircle(outline, wheelR, Offset(wx, groundY - wheelR * 0.85f), style = Stroke(1.5f))
    }

    // Slight dumpster rattle shake while Krappy is actively rummaging
    val shakeX = if (isBeingSearched) sin(timeSec * 36f) * 2.2f else 0f

    // Tapered commercial steel trapezoid hull (wider top rim, slightly narrower base)
    val hullPath = Path().apply {
        moveTo(leftX + shakeX, topY)
        lineTo(rightX + shakeX, topY)
        lineTo(rightX - spotW * 0.05f + shakeX, bodyBottomY)
        lineTo(leftX + spotW * 0.05f + shakeX, bodyBottomY)
        close()
    }
    drawPath(
        path = hullPath,
        brush = Brush.verticalGradient(listOf(paintTop, paintBottom), startY = topY, endY = bodyBottomY),
    )
    drawPath(hullPath, outline, style = Stroke(2.2f))

    // Vertical stamped steel reinforcement ribs
    val ribCount = 4
    for (i in 1..ribCount) {
        val frac = i / (ribCount + 1f)
        val rx = leftX + spotW * frac + shakeX
        drawLine(Color.Black.copy(alpha = 0.28f), Offset(rx, topY + 8f), Offset(rx, bodyBottomY - 6f), strokeWidth = 3f)
        drawLine(Color.White.copy(alpha = 0.14f), Offset(rx + 2f, topY + 8f), Offset(rx + 2f, bodyBottomY - 6f), strokeWidth = 1.4f)
    }

    // Rust & alley grime streaks near base
    drawRect(
        color = Color(0xFF451A03).copy(alpha = if (spot.isSearched) 0.18f else 0.34f),
        topLeft = Offset(leftX + spotW * 0.06f + shakeX, bodyBottomY - spotH * 0.18f),
        size = Size(spotW * 0.88f, spotH * 0.17f),
    )

    // Welded side forklift sleeve / pocket in the middle-lower face
    val pocketY = topY + spotH * 0.44f
    val pocketH = spotH * 0.20f
    drawRoundRect(
        color = paintBottom.copy(alpha = 0.95f),
        topLeft = Offset(leftX + 3f + shakeX, pocketY),
        size = Size(spotW - 6f, pocketH),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(leftX + 3f + shakeX, pocketY),
        size = Size(spotW - 6f, pocketH),
        cornerRadius = CornerRadius(2f, 2f),
        style = Stroke(1.6f),
    )
    // Dark hollow forklift tine channels on left & right ends
    drawRect(Color(0xFF090D12), Offset(leftX + 6f + shakeX, pocketY + 3f), Size(spotW * 0.14f, pocketH - 6f))
    drawRect(Color(0xFF090D12), Offset(rightX - 6f - spotW * 0.14f + shakeX, pocketY + 3f), Size(spotW * 0.14f, pocketH - 6f))

    // Yellow/black reflective caution stencil plate on front center
    val plateW = spotW * 0.36f
    val plateH = spotH * 0.14f
    drawRect(
        color = if (spot.isSearched) Color(0xFF475569) else Color(0xFFFACC15),
        topLeft = Offset(x - plateW * 0.5f + shakeX, topY + spotH * 0.18f),
        size = Size(plateW, plateH),
    )
    drawRect(
        color = outline,
        topLeft = Offset(x - plateW * 0.5f + shakeX, topY + spotH * 0.18f),
        size = Size(plateW, plateH),
        style = Stroke(1.2f),
    )

    // Top rolled heavy steel bumper lip
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(leftX - 4f + shakeX, topY - 4f),
        size = Size(spotW + 8f, 9f),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(leftX - 4f + shakeX, topY - 4f),
        size = Size(spotW + 8f, 9f),
        cornerRadius = CornerRadius(2f, 2f),
        style = Stroke(1.6f),
    )

    // Dual heavy ribbed black HDPE plastic split-lids
    val lidHalfW = spotW * 0.50f
    // Left lid stays closed
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(leftX - 2f + shakeX, topY - 12f),
        size = Size(lidHalfW, 10f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(leftX - 2f + shakeX, topY - 12f),
        size = Size(lidHalfW, 10f),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(1.6f),
    )

    // Right lid props open when targeted, being searched, or overflowing with trash
    val lidOpenLift = when {
        isBeingSearched -> 24f + sin(timeSec * 14f) * 4f
        isTargeted && !spot.isSearched -> 16f
        spot.isSearched -> 6f
        else -> 10f
    }
    if (!spot.isSearched) {
        // Cardboard box corner & black trash bag peeking out under propped lid
        drawRect(Color(0xFFB48A5A), Offset(x + 4f + shakeX, topY - 12f), Size(spotW * 0.22f, 10f))
        drawCircle(Color(0xFF1E293B), 7f, Offset(x + spotW * 0.30f + shakeX, topY - 6f))
    }
    val rightLidPath = Path().apply {
        moveTo(x + 2f + shakeX, topY - 4f)
        lineTo(rightX + 3f + shakeX, topY - 4f - lidOpenLift)
        lineTo(rightX + 5f + shakeX, topY - 11f - lidOpenLift)
        lineTo(x + 2f + shakeX, topY - 11f)
        close()
    }
    drawPath(rightLidPath, Color(0xFF1E293B))
    drawPath(rightLidPath, outline, style = Stroke(1.8f))

    // Status beacon above dumpster
    val badgeY = topY - 22f - (if (isBeingSearched) 8f else 0f)
    if (spot.isSearched) {
        drawCircle(Color(0xFF4CAF50), 6.5f, Offset(x, badgeY))
        drawLine(Color.White, Offset(x - 3f, badgeY), Offset(x - 0.5f, badgeY + 2.5f), strokeWidth = 2f)
        drawLine(Color.White, Offset(x - 0.5f, badgeY + 2.5f), Offset(x + 3.5f, badgeY - 2.5f), strokeWidth = 2f)
    } else {
        drawCircle(accentColor, 7f, Offset(x, badgeY))
        drawCircle(Color.White, 2.5f, Offset(x, badgeY))
    }
}

private fun DrawScope.drawKrappyScavenger(
    x: Float,
    groundY: Float,
    isSearching: Boolean,
    isAlerted: Boolean,
    timeSec: Float,
) {
    val headRadius = 22f
    val bodyH = 34f
    val walkBounce = if (!isSearching) sin(timeSec * 8f) * 3f else sin(timeSec * 16f) * 2f

    val headY = groundY - bodyH - headRadius * 2f + walkBounce
    val pelvisY = groundY - 12f + walkBounce

    // Legs
    val lFootX = x - 7f + (if (!isSearching) sin(timeSec * 8f) * 6f else 0f)
    val rFootX = x + 7f - (if (!isSearching) sin(timeSec * 8f) * 6f else 0f)
    drawLine(Color(0xFF1E2A38), Offset(x - 4f, pelvisY), Offset(lFootX, groundY), strokeWidth = 5f)
    drawLine(Color(0xFF1E2A38), Offset(x + 4f, pelvisY), Offset(rFootX, groundY), strokeWidth = 5f)

    // Torso (Shirt)
    val shirtColor = if (isAlerted) NeonRed else Color(0xFFC62828)
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(x - 9f, headY + headRadius * 1.5f),
        size = Size(18f, bodyH * 0.75f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    // Double Size Head
    drawCircle(Color(0xFFD7CCC8), headRadius, Offset(x, headY + headRadius))
    // Raiders Cap visor (scaled)
    drawLine(Color(0xFF101318), Offset(x - 22f, headY + 10f), Offset(x + 24f, headY + 8f), strokeWidth = 6f)

    // Scavenger Arms (reaching down rummaging if searching, swinging if walking)
    val handY = if (isSearching) groundY - 16f + sin(timeSec * 14f) * 4f else groundY - 24f
    val lHandX = if (isSearching) x + 8f else x - 12f
    val rHandX = if (isSearching) x + 16f else x + 12f
    drawLine(Color(0xFFD7CCC8), Offset(x - 8f, headY + headRadius * 2f), Offset(lHandX, handY), strokeWidth = 4f)
    drawLine(Color(0xFFD7CCC8), Offset(x + 8f, headY + headRadius * 2f), Offset(rHandX, handY), strokeWidth = 4f)

    // Scavenge Burlap Sack on Back
    drawCircle(Color(0xFF8D6E63), 11f, Offset(x - 12f, headY + headRadius * 2.5f))
}
