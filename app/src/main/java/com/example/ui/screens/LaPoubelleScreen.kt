package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Deck
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.CharacterVoiceProfile
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.model.WeatherType
import com.example.simulation.DayNightCycleEngine
import com.example.simulation.GlobalLightProperties
import com.example.simulation.RagdollPhysics
import com.example.ui.components.PixelPanel
import com.example.ui.components.WillyGRoamingBar
import com.example.ui.components.parseHexColor
import com.example.ui.ragdoll.drawKrappyRagdoll3D
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class BistroMode {
    OUTSIDE_PATIO,
    FRONT,
    BACK,
}

@Composable
fun LaPoubelleScreen(
    save: KrappySave,
    onOrderBistroMeal: (String, Long, Double) -> Unit,
    onDumpsterDive: () -> Unit,
    onWillyGIntel: () -> Unit = {},
    onWillyGShoutout: () -> Unit = {},
    onSpeakNpcLine: (String, CharacterVoiceProfile) -> Unit = { _, _ -> },
    catalog: List<ShopItem> = emptyList(),
    dayCycleProgress: Float = DayNightCycleEngine.INITIAL_DAY_PROGRESS,
    weather: WeatherType = WeatherType.fromRaw(save.weather),
    lakersWinActive: Boolean = false,
    initialMode: BistroMode = BistroMode.OUTSIDE_PATIO,
    onOutsideBusk: () -> Unit = {},
    onSwipePatioScraps: () -> Unit = {},
    onPatioChill: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var timeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var playerXNorm by remember { mutableFloatStateOf(0.32f) }
    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }
    var patioHintText by remember { mutableStateOf("TAP SIDEWALK TO WALK • BUSK BY VELVET ROPE • TAP TABLE TO SWIPE SCRAPS") }

    val ragdoll = remember { RagdollPhysics() }
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }
    val latestMode by rememberUpdatedState(mode)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                lastNanos = nanos
                timeSec += dt
                frameTick = nanos

                if (latestMode == BistroMode.OUTSIDE_PATIO && canvasW > 0f && canvasH > 0f) {
                    val floorY = canvasH * 0.77f
                    ragdoll.initIfNeeded(canvasW * playerXNorm, floorY, boundsH = canvasH)
                    ragdoll.stepHustleRunner(
                        targetX = playerXNorm * canvasW,
                        boundsW = canvasW,
                        boundsH = canvasH,
                        floorY = floorY,
                        isRunning = true,
                        dtSec = dt,
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PixelPanel(borderColor = StreetAmber) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.LocalDining, contentDescription = null, tint = StreetAmber)
                    Text(
                        text = when (mode) {
                            BistroMode.OUTSIDE_PATIO -> "OUTSIDE LA POUBELLE (5907 FRANKLIN)"
                            BistroMode.FRONT -> "LA POUBELLE BISTRO (5907 FRANKLIN)"
                            BistroMode.BACK -> "LA POUBELLE BACK ALLEY"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "CASH: $${save.coins}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BodegaGreen,
                )
            }
        }

        // Sidewalk outside 5907 Franklin Ave: Willy G Cop-Watching
        WillyGRoamingBar(
            locationName = "5907 FRANKLIN AVE",
            onAskPoliceActivity = onWillyGIntel,
            onStreamShoutout = onWillyGShoutout,
            onSpeakVoice = { line -> onSpeakNpcLine(line, CharacterVoiceProfile.WILLY_G) },
        )

        // 3-Zone Switcher: Outside Patio | Front Bistro | Back Alley
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Button(
                onClick = { mode = BistroMode.OUTSIDE_PATIO },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mode == BistroMode.OUTSIDE_PATIO) RainCyan else SteelPanel,
                    contentColor = if (mode == BistroMode.OUTSIDE_PATIO) AsphaltBlack else ChalkWhite,
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("lapoubelle_tab_outside"),
            ) {
                Icon(Icons.Default.Deck, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    "OUTSIDE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    maxLines = 1,
                )
            }
            Button(
                onClick = { mode = BistroMode.FRONT },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mode == BistroMode.FRONT) StreetAmber else SteelPanel,
                    contentColor = if (mode == BistroMode.FRONT) AsphaltBlack else ChalkWhite,
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("lapoubelle_tab_front"),
            ) {
                Icon(Icons.Default.Fastfood, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    "BISTRO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    maxLines = 1,
                )
            }
            Button(
                onClick = { mode = BistroMode.BACK },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mode == BistroMode.BACK) NeonRed else SteelPanel,
                    contentColor = ChalkWhite,
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("lapoubelle_tab_back"),
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    "ALLEY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }

        // Visual Scene Viewport
        val canvasHeight = if (mode == BistroMode.OUTSIDE_PATIO) 235.dp else 185.dp
        val globalLight = DayNightCycleEngine.computeLightProperties(dayCycleProgress, weather)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight)
                .border(2.dp, BorderPixel, RoundedCornerShape(8.dp))
                .onSizeChanged { sz ->
                    canvasW = sz.width.toFloat()
                    canvasH = sz.height.toFloat()
                }
                .pointerInput(mode) {
                    if (mode != BistroMode.OUTSIDE_PATIO) return@pointerInput
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val xNorm = (offset.x / w).coerceIn(0.08f, 0.92f)
                        playerXNorm = xNorm
                        when {
                            xNorm in 0.62f..0.88f && offset.y > size.height * 0.45f -> {
                                patioHintText = "WALKED TO PATIO TABLE #3 — TAP 'SWIPE LEFTOVERS' FOR TRUFFLE FRIES!"
                                onSwipePatioScraps()
                            }
                            xNorm in 0.34f..0.54f && offset.y > size.height * 0.42f -> {
                                patioHintText = "PERFORMED OUTSIDE THE VELVET ROPE AT 5907 FRANKLIN!"
                                onOutsideBusk()
                            }
                            else -> {
                                patioHintText = "CRUISING FRANKLIN AVE SIDEWALK OUTSIDE LA POUBELLE"
                            }
                        }
                    }
                }
                .pointerInput(mode) {
                    if (mode != BistroMode.OUTSIDE_PATIO) return@pointerInput
                    detectHorizontalDragGestures { _, dragAmount ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        playerXNorm = (playerXNorm + dragAmount / w).coerceIn(0.08f, 0.92f)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick

                when (mode) {
                    BistroMode.OUTSIDE_PATIO -> {
                        drawOutsideLaPoubelleScene(
                            w = w,
                            h = h,
                            timeSec = timeSec,
                            weather = weather,
                            globalLight = globalLight,
                            lakersWinActive = lakersWinActive,
                        )
                        // Playable Walking 3D Ragdoll Krappy on the Franklin Ave sidewalk
                        val sidewalkFloorY = h * 0.77f
                        if (ragdoll.nodes.size == 15) {
                            val ragdollScale = (sidewalkFloorY / 530f).coerceIn(0.36f, 0.56f)
                            val pivotX = ragdoll.pelvisCenter().x
                            val hat = itemMap[save.equippedHatId]
                            val shirt = itemMap[save.equippedShirtId]
                            val pants = itemMap[save.equippedPantsId]
                            val shoes = itemMap[save.equippedShoesId]
                            val accessory = itemMap[save.equippedAccessoryId]
                            scale(scaleX = ragdollScale, scaleY = ragdollScale, pivot = Offset(pivotX, sidewalkFloorY)) {
                                drawKrappyRagdoll3D(
                                    ragdoll = ragdoll,
                                    floorY = sidewalkFloorY,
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
                                    isFlailing = false,
                                    hasOpenMoneyBag = false,
                                    hasPaperPlate = false,
                                    holdingBunOnPlate = false,
                                    hasDiceCup = false,
                                    diceCupCallHigh = false,
                                    isHoldingMic = false,
                                    timeSec = timeSec,
                                )
                            }
                        }
                    }
                    BistroMode.FRONT -> {
                        drawInsideLaPoubelleBistro(w = w, h = h, timeSec = timeSec)
                    }
                    BistroMode.BACK -> {
                        drawLaPoubelleBackAlley(w = w, h = h, timeSec = timeSec)
                    }
                }
            }

            if (mode == BistroMode.OUTSIDE_PATIO) {
                Surface(
                    color = AsphaltBlack.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(6.dp),
                ) {
                    Text(
                        text = patioHintText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = RainCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        // Zone Actions
        when (mode) {
            BistroMode.OUTSIDE_PATIO -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "OUTSIDE LA POUBELLE • FRANKLIN AVE SIDEWALK",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = RainCyan,
                    )
                    OutsidePatioActionCard(
                        title = "Busk Outside Velvet Rope",
                        subtitle = "Freestyle & strum for Franklin Ave patio diners (+$4-$15 tips, +4 Cred)",
                        actionLabel = "BUSK",
                        accentColor = StreetAmber,
                        icon = Icons.Default.MusicNote,
                        testTag = "btn_lapoubelle_outside_busk",
                        onClick = onOutsideBusk,
                    )
                    OutsidePatioActionCard(
                        title = "Swipe Patio Table Leftovers",
                        subtitle = "Grab warm truffle fries & sourdough from open patio table (+18% Hunger, +2 Scraps)",
                        actionLabel = "SWIPE",
                        accentColor = BodegaGreen,
                        icon = Icons.Default.Fastfood,
                        testTag = "btn_lapoubelle_outside_scraps",
                        onClick = onSwipePatioScraps,
                    )
                    OutsidePatioActionCard(
                        title = "People-Watch on Sidewalk Bench",
                        subtitle = "Unwind under Edison patio lights & watch Hollywood walk past (+15% Mood, +12% Energy)",
                        actionLabel = "CHILL",
                        accentColor = RainCyan,
                        icon = Icons.Default.Weekend,
                        testTag = "btn_lapoubelle_outside_chill",
                        onClick = onPatioChill,
                    )
                }
            }
            BistroMode.FRONT -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "UPMARKET FRENCH BISTRO MENU",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = StreetAmber,
                    )
                    BistroItemCard("Steak Frites & Herb Butter", "$35", "Restores +45 Hunger, +25 Happiness", save.coins >= 35L) {
                        onOrderBistroMeal("Steak Frites", 35L, 45.0)
                    }
                    BistroItemCard("Coq au Vin & Red Wine", "$25", "Restores +35 Hunger, +20 Happiness", save.coins >= 25L) {
                        onOrderBistroMeal("Coq au Vin", 25L, 35.0)
                    }
                    BistroItemCard("Baked Brie & Artisan Bread", "$15", "Restores +20 Hunger, +15 Happiness", save.coins >= 15L) {
                        onOrderBistroMeal("Baked Brie", 15L, 20.0)
                    }
                }
            }
            BistroMode.BACK -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "BACK-ALLEY GOURMET DUMPSTER DIVING",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonRed,
                    )
                    Text(
                        text = "Search behind La Poubelle for untouched bistro leftovers. Higher hunger restoration than street dumpsters, but watch out for staff patrols!",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = ChalkWhite.copy(alpha = 0.8f),
                    )
                    Button(
                        onClick = onDumpsterDive,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = ChalkWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            "RUMMAGE LA POUBELLE DUMPSTER (+40 HUNGER, -18 HYGIENE)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutsidePatioActionCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = BrickDark,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        color = ChalkWhite,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                        color = AshGrey,
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = AsphaltBlack),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold))
            }
        }
    }
}

@Composable
private fun BistroItemCard(
    title: String,
    price: String,
    effect: String,
    canAfford: Boolean,
    onOrder: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = BrickDark,
        border = BorderStroke(1.5.dp, if (canAfford) BodegaGreen else SteelPanel),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                Text(text = effect, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = ChalkWhite.copy(alpha = 0.75f))
            }
            Button(
                onClick = onOrder,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text(text = price, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

private fun DrawScope.drawOutsideLaPoubelleScene(
    w: Float,
    h: Float,
    timeSec: Float,
    weather: WeatherType,
    globalLight: GlobalLightProperties,
    lakersWinActive: Boolean,
) {
    val outline = Color(0xFF0A0C10)
    val sidewalkTop = h * 0.63f
    val curbY = h * 0.79f

    // 1. Hollywood Franklin Ave Sky synchronized with GlobalLightProperties
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(globalLight.skyTopArgb),
                Color(globalLight.skyMidArgb),
                Color(globalLight.skyHorizonArgb),
            ),
            startY = 0f,
            endY = sidewalkTop,
        ),
        size = Size(w, sidewalkTop),
    )
    if (globalLight.starAlpha > 0.04f) {
        for (i in 0..18) {
            val sx = ((i * 53f + 17f) % (w - 16f)) + 8f
            val sy = ((i * 19f + 7f) % (h * 0.25f)) + 6f
            val tw = (0.45f + 0.55f * sin(timeSec * 2.4f + i)) * globalLight.starAlpha
            drawCircle(Color.White.copy(alpha = tw.coerceIn(0f, 1f)), 1.3f, Offset(sx, sy))
        }
    }

    // Distant Hollywood Hills Silhouette + Palms
    val hillsPath = Path().apply {
        moveTo(0f, sidewalkTop)
        lineTo(0f, h * 0.36f)
        lineTo(w * 0.28f, h * 0.26f)
        lineTo(w * 0.56f, h * 0.34f)
        lineTo(w * 0.85f, h * 0.25f)
        lineTo(w, h * 0.35f)
        lineTo(w, sidewalkTop)
        close()
    }
    drawPath(hillsPath, Color(0xFF141824).copy(alpha = 0.68f))

    // Palm tree next to building
    val palmX = w * 0.90f
    drawLine(Color(0xFF3E2723), Offset(palmX, sidewalkTop), Offset(palmX - 6f, h * 0.14f), strokeWidth = 6f)
    for (angleIdx in 0..4) {
        val fx = palmX - 6f + (angleIdx - 2) * 14f
        val fy = h * 0.14f + abs(angleIdx - 2) * 5f + sin(timeSec * 2f + angleIdx) * 1.5f
        drawLine(Color(0xFF1B5E20), Offset(palmX - 6f, h * 0.14f), Offset(fx, fy), strokeWidth = 3f, cap = StrokeCap.Round)
    }

    // 2. La Poubelle Building Facade (5907 Franklin Ave)
    val bLeft = w * 0.10f
    val bRight = w * 0.82f
    val bTop = h * 0.15f
    drawRect(
        color = Color(0xFF4A2525),
        topLeft = Offset(bLeft, bTop),
        size = Size(bRight - bLeft, sidewalkTop - bTop),
    )
    drawRect(
        color = outline,
        topLeft = Offset(bLeft, bTop),
        size = Size(bRight - bLeft, sidewalkTop - bTop),
        style = Stroke(width = 2.2f),
    )
    // Upper Cornice & "5907" Plaque
    drawRect(Color(0xFF2B1414), Offset(bLeft - 4f, bTop), Size(bRight - bLeft + 8f, 10f))
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.41f, bTop + 14f), Size(w * 0.14f, 14f), CornerRadius(3f, 3f))
    drawRoundRect(StreetAmber, Offset(w * 0.41f, bTop + 14f), Size(w * 0.14f, 14f), CornerRadius(3f, 3f), style = Stroke(width = 1.2f))

    // Warm Glowing Bistro Windows (Left & Right of French Entrance)
    val winGlowAlpha = (0.55f + globalLight.cityWindowGlowAlpha * 0.40f).coerceIn(0.45f, 0.95f)
    for (wx in listOf(w * 0.14f, w * 0.56f)) {
        val ww = w * 0.22f
        val wy = h * 0.35f
        val wh = sidewalkTop - wy - 4f
        drawRoundRect(
            color = Color(0xFFFFB74D).copy(alpha = winGlowAlpha),
            topLeft = Offset(wx, wy),
            size = Size(ww, wh),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF1F1614),
            topLeft = Offset(wx, wy),
            size = Size(ww, wh),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 2.4f),
        )
        // Mullion crossbars
        drawLine(Color(0xFF1F1614), Offset(wx + ww * 0.5f, wy), Offset(wx + ww * 0.5f, wy + wh), strokeWidth = 1.8f)
        drawLine(Color(0xFF1F1614), Offset(wx, wy + wh * 0.5f), Offset(wx + ww, wy + wh * 0.5f), strokeWidth = 1.8f)
    }

    // Center Arched French Entrance Door + Velvet Stanchion Rope
    val doorW = w * 0.10f
    val doorLeft = w * 0.42f
    drawRoundRect(Color(0xFF2B1810), Offset(doorLeft, h * 0.36f), Size(doorW, sidewalkTop - h * 0.36f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFFFFCA28).copy(alpha = 0.72f), Offset(doorLeft + 6f, h * 0.40f), Size(doorW - 12f, h * 0.12f), CornerRadius(4f, 4f))

    // Iconic Red & Cream Striped Bistro Awning
    val awnLeft = w * 0.12f
    val awnW = w * 0.68f
    val awnTop = h * 0.25f
    val awnH = h * 0.11f
    val stripeCount = 12
    val stripeW = awnW / stripeCount
    for (s in 0 until stripeCount) {
        val sx = awnLeft + s * stripeW
        drawRect(
            color = if (s % 2 == 0) Color(0xFFD32F2F) else Color(0xFFFDF6E3),
            topLeft = Offset(sx, awnTop),
            size = Size(stripeW + 0.5f, awnH),
        )
    }
    drawRect(outline, Offset(awnLeft, awnTop), Size(awnW, awnH), style = Stroke(width = 2f))

    // Overhead String Edison Fairy Lights across Patio
    val bulbCount = 11
    for (b in 0..bulbCount) {
        val frac = b.toFloat() / bulbCount
        val lx = w * 0.08f + frac * (w * 0.80f)
        val sag = sin(frac * Math.PI.toFloat()) * 8f
        val ly = h * 0.37f + sag
        val flicker = 0.75f + 0.25f * sin(timeSec * 4.5f + b)
        drawCircle(Color(0xFFFFEE58).copy(alpha = flicker), 3.6f, Offset(lx, ly))
        drawCircle(Color(0xFFFFCA28).copy(alpha = flicker * 0.30f), 8.5f, Offset(lx, ly))
    }

    // 3. Concrete Sidewalk + Boxwood Planters + Franklin Ave Curb & Roadway
    drawRect(Color(0xFF6B7280), Offset(0f, sidewalkTop), Size(w, curbY - sidewalkTop))
    for (tileIdx in 1..6) {
        val tx = w * (tileIdx / 7f)
        drawLine(Color(0xFF4B5563), Offset(tx, sidewalkTop), Offset(tx - 12f, curbY), strokeWidth = 1.6f)
    }
    drawRect(Color(0xFF9CA3AF), Offset(0f, curbY - 4f), Size(w, 6f))
    drawRect(Color(0xFF181C24), Offset(0f, curbY + 2f), Size(w, h - curbY))

    // Dashed Yellow Franklin Ave Street Line
    for (dashIdx in 0..6) {
        val dx = dashIdx * (w * 0.16f) + 12f
        drawRect(Color(0xFFFACC15), Offset(dx, curbY + (h - curbY) * 0.48f), Size(w * 0.08f, 3f))
    }

    // Green Boxwood Sidewalk Planters & A-frame Chalkboard Menu
    for (px in listOf(w * 0.13f, w * 0.54f, w * 0.79f)) {
        drawRect(Color(0xFF2E7D32), Offset(px, sidewalkTop - 10f), Size(28f, 16f))
        drawRect(Color(0xFF1B5E20), Offset(px + 2f, sidewalkTop - 12f), Size(24f, 8f))
        drawRect(Color(0xFF3E2723), Offset(px, sidewalkTop + 4f), Size(28f, 10f))
    }
    // Red Velvet Stanchion Rope beside Host Stand (x ~ 0.38..0.49)
    drawLine(Color(0xFFD32F2F), Offset(w * 0.37f, h * 0.65f), Offset(w * 0.49f, h * 0.65f), strokeWidth = 3f)
    drawRect(Color(0xFFEAB308), Offset(w * 0.368f, h * 0.61f), Size(4f, 16f))
    drawRect(Color(0xFFEAB308), Offset(w * 0.488f, h * 0.61f), Size(4f, 16f))

    // 4. Three Outdoor Cafe Patio Tables + Diners + Table #3 Leftovers Hotspot
    val patioXs = listOf(w * 0.21f, w * 0.63f, w * 0.74f)
    patioXs.forEachIndexed { idx, tx ->
        val ty = h * 0.68f
        // Table pedestal & linen tabletop
        drawLine(Color(0xFF1F2937), Offset(tx, ty + 4f), Offset(tx, ty + 19f), strokeWidth = 3f)
        drawRoundRect(Color(0xFFF9FAFB), Offset(tx - 16f, ty), Size(32f, 8f), CornerRadius(3f, 3f))
        drawRoundRect(outline, Offset(tx - 16f, ty), Size(32f, 8f), CornerRadius(3f, 3f), style = Stroke(width = 1.4f))
        // Flickering candle
        val glow = 0.7f + 0.3f * sin(timeSec * 6f + idx)
        drawCircle(Color(0xFFFFB300).copy(alpha = glow), 2.5f, Offset(tx, ty - 3f))

        if (idx < 2) {
            // Occupied table: two animated diners in Hollywood/LA gear
            val dinerColor = if (idx == 0) Color(0xFF552583) else Color(0xFF005A9C)
            drawCircle(Color(0xFFDAB390), 5.5f, Offset(tx - 17f, ty - 5f))
            drawRoundRect(dinerColor, Offset(tx - 22f, ty + 1f), Size(10f, 13f), CornerRadius(2f, 2f))
            drawCircle(Color(0xFFC6986F), 5.5f, Offset(tx + 17f, ty - 5f))
            drawRoundRect(Color(0xFFE11D48), Offset(tx + 12f, ty + 1f), Size(10f, 13f), CornerRadius(2f, 2f))
        } else {
            // Table #3: Unattended fries plate hotspot (glowing slightly!)
            drawOval(Color(0xFFFDE047), Offset(tx - 8f, ty - 4f), Size(12f, 5f))
            drawCircle(BodegaGreen.copy(alpha = 0.45f), 8f, Offset(tx - 2f, ty - 2f))
        }
    }

    // 5. Strolling Sidewalk Pedestrians (Lakers, Dodgers & Hollywood locals)
    val npcSpecs = listOf(
        Triple(0.15f, 0.032f, Color(0xFF552583)), // Lakers purple
        Triple(0.58f, -0.028f, Color(0xFF005A9C)), // Dodgers blue
        Triple(0.84f, 0.022f, Color(0xFFFDB927)), // Lakers gold
    )
    npcSpecs.forEachIndexed { idx, (baseX, spd, shirt) ->
        val raw = (baseX + spd * timeSec) % 1.0f
        val nx = (if (raw < 0f) raw + 1f else raw) * w
        val ny = h * 0.73f + sin(timeSec * 6f + idx) * 1.4f
        drawRoundRect(shirt, Offset(nx - 6f, ny - 14f), Size(12f, 14f), CornerRadius(3f, 3f))
        drawCircle(Color(0xFFC6986F), 5f, Offset(nx, ny - 20f))
        drawRect(Color(0xFF1E293B), Offset(nx - 4f, ny), Size(3.5f, 8f))
        drawRect(Color(0xFF1E293B), Offset(nx + 0.5f, ny), Size(3.5f, 8f))
    }

    // 6. Franklin Ave Street Traffic (Cruisers, Sedans & Synced Lakers Convertible)
    val roadY = curbY + (h - curbY) * 0.42f
    val carX = ((timeSec * 0.22f) % 1.3f - 0.15f) * w
    drawRoundRect(Color(0xFF334155), Offset(carX, roadY), Size(54f, 18f), CornerRadius(5f, 5f))
    drawRoundRect(Color(0xFF94A3B8), Offset(carX + 10f, roadY - 8f), Size(28f, 9f), CornerRadius(3f, 3f))
    drawCircle(Color(0xFFFEF08A), 3f, Offset(carX + 54f, roadY + 7f))
    drawCircle(Color(0xFF111827), 5.5f, Offset(carX + 12f, roadY + 18f))
    drawCircle(Color(0xFF111827), 5.5f, Offset(carX + 42f, roadY + 18f))

    if (lakersWinActive) {
        val lakerX = (1.15f - ((timeSec * 0.18f) % 1.35f)) * w
        drawRoundRect(Color(0xFF552583), Offset(lakerX, roadY + 6f), Size(60f, 17f), CornerRadius(5f, 5f))
        drawRect(Color(0xFFFDB927), Offset(lakerX + 8f, roadY + 12f), Size(44f, 3.5f))
        drawCircle(Color(0xFF111827), 5.5f, Offset(lakerX + 13f, roadY + 23f))
        drawCircle(Color(0xFF111827), 5.5f, Offset(lakerX + 47f, roadY + 23f))
    }

    // Streetlamp Post casting warm cone on curb
    val lampX = w * 0.06f
    drawLine(Color(0xFF1F2937), Offset(lampX, curbY), Offset(lampX, h * 0.24f), strokeWidth = 4.5f)
    drawCircle(Color(0xFFFFEE58), 5f, Offset(lampX + 4f, h * 0.24f))
    drawCircle(Color(0xFFFFEE58).copy(alpha = 0.14f + globalLight.streetLampGlowAlpha * 0.18f), 28f, Offset(lampX + 4f, h * 0.28f))

    // 7. Rain Overlay on Franklin Ave during Rain/Storm
    if (weather == WeatherType.RAIN || weather == WeatherType.STORM) {
        for (r in 0..24) {
            val rx = ((r * 37f + timeSec * 120f) % w)
            val ry = ((r * 29f + timeSec * 260f) % h)
            drawLine(RainCyan.copy(alpha = 0.42f), Offset(rx, ry), Offset(rx - 4f, ry + 12f), strokeWidth = 1.4f)
        }
    }
}

private fun DrawScope.drawInsideLaPoubelleBistro(w: Float, h: Float, timeSec: Float) {
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF2B1114), Color(0xFF421A20), Color(0xFF1F1618))),
        size = Size(w, h),
    )
    // Checkered Bistro Floor
    val floorY = h * 0.72f
    val sqW = w / 10f
    for (col in 0..9) {
        drawRect(
            color = if (col % 2 == 0) Color(0xFFE5E7EB) else Color(0xFF1F2937),
            topLeft = Offset(col * sqW, floorY),
            size = Size(sqW + 0.5f, h - floorY),
        )
    }
    // Red Awning Valance & Brass Mirror Bar Shelf
    drawRoundRect(Color(0xFFDC2626), Offset(w * 0.15f, h * 0.10f), Size(w * 0.70f, h * 0.16f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFF451A03), Offset(w * 0.22f, h * 0.34f), Size(w * 0.56f, h * 0.05f), CornerRadius(3f, 3f))
    // Bottle Silhouettes
    for (b in 0..5) {
        drawRect(
            color = if (b % 2 == 0) Color(0xFF16A34A) else Color(0xFFD97706),
            topLeft = Offset(w * (0.28f + b * 0.08f), h * 0.25f),
            size = Size(10f, h * 0.09f),
        )
    }
    // Linen Table & Candle
    drawRoundRect(Color(0xFFF3F4F6), Offset(w * 0.35f, h * 0.56f), Size(w * 0.30f, h * 0.22f), CornerRadius(4f, 4f))
    val candle = 0.7f + 0.3f * sin(timeSec * 5f)
    drawCircle(Color(0xFFFFB300).copy(alpha = candle), 4f, Offset(w * 0.50f, h * 0.53f))
}

private fun DrawScope.drawLaPoubelleBackAlley(w: Float, h: Float, timeSec: Float) {
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1F2937), Color(0xFF111827))),
        size = Size(w, h),
    )
    // Brick Alley Wall & Flickering Sconce
    drawLine(Color(0xFF090D16), Offset(0f, h * 0.78f), Offset(w, h * 0.78f), strokeWidth = 3f)
    val bulb = 0.65f + 0.35f * sin(timeSec * 12f)
    drawCircle(Color(0xFFFDE047).copy(alpha = bulb), 5f, Offset(w * 0.18f, h * 0.22f))
    drawCircle(Color(0xFFFDE047).copy(alpha = bulb * 0.16f), 26f, Offset(w * 0.18f, h * 0.22f))

    // Overflowing Gourmet Steel Dumpster
    drawRoundRect(Color(0xFF14532D), Offset(w * 0.30f, h * 0.42f), Size(w * 0.40f, h * 0.42f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFF374151), Offset(w * 0.28f, h * 0.35f), Size(w * 0.44f, h * 0.09f), CornerRadius(4f, 4f))
    // Side Trash Bag & Alley Cat Eyes blinking in corner
    drawCircle(Color(0xFF0A0C10), 14f, Offset(w * 0.22f, h * 0.74f))
    if (sin(timeSec * 2f) > -0.6f) {
        drawCircle(Color(0xFF4ADE80), 2f, Offset(w * 0.80f, h * 0.72f))
        drawCircle(Color(0xFF4ADE80), 2f, Offset(w * 0.82f, h * 0.72f))
    }
}
