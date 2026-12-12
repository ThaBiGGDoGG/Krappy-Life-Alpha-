package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LocalSoundEffectManager
import com.example.audio.SoundEffect
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.NpcActorRole
import com.example.simulation.RagdollPhysics
import com.example.ui.components.PixelPanel
import com.example.ui.components.parseHexColor
import com.example.ui.ragdoll.CanvasTextCache
import com.example.ui.ragdoll.drawKrappyRagdoll3D
import com.example.ui.ragdoll.drawNpcRagdoll3D
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PixelCrtAmber
import com.example.ui.theme.PixelCrtGreen
import com.example.ui.theme.PixelDeepVoid
import com.example.ui.theme.PixelNeonCyan
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private enum class GravityPreset(val label: String, val scale: Float) {
    EARTH("1G", 1.0f),
    MOON("MOON", 0.35f),
    ZERO_G("0G", 0.0f),
    HEAVY("HEAVY", 1.75f),
}

private enum class SandboxPropKind(val label: String, val radius: Float, val primaryHex: String, val accentHex: String) {
    CRATE("CRATE", 24f, "#8D6E63", "#D7CCC8"),
    TIRE("TIRE", 22f, "#212121", "#616161"),
    CAN("SCRAP CAN", 15f, "#29B6F6", "#E1F5FE"),
    RADIO("BOOMBOX", 22f, "#37474F", "#FFB300"),
    EXPLOSIVE_BARREL("EXPLOSIVE BARREL", 23f, "#D32F2F", "#FFEB3B"),
}

private data class SandboxProp(
    val id: Int,
    val kind: SandboxPropKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angleDeg: Float,
    var spinVel: Float,
)

private data class ShockwaveRing(
    val x: Float,
    val y: Float,
    var radius: Float,
    val maxRadius: Float,
    val color: Color,
    var lifeSec: Float,
    val maxLifeSec: Float,
)

private data class SandboxSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var lifeSec: Float,
)

private data class SandboxCashPopup(
    val id: Int,
    val x: Float,
    var y: Float,
    val label: String,
    val color: Color,
    var lifeSec: Float = 0.9f,
)

private data class NpcSandboxActor(
    val name: String,
    val role: NpcActorRole,
    val primaryColor: Color,
    val accentColor: Color,
    val skinToneIdx: Int,
    val hatStyle: String,
    val ragdoll: RagdollPhysics = RagdollPhysics(),
)

/**
 * Interactive 3D physics-based ragdoll sandbox arena where tapping, whipping ragdolls,
 * or physically shaking the device triggers street chaos impacts and earns cash.
 */
@Composable
fun RagdollSandboxScreen(
    save: KrappySave,
    catalog: List<ShopItem>,
    onBankSandboxCash: (coinsEarned: Long, chaosScore: Int, impactCount: Int) -> Unit,
    onOpenJunkCrew: () -> Unit,
    onImpactSfx: () -> Unit = {},
    onCoinSfx: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val sfx = LocalSoundEffectManager.current
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }
    val textMeasurer = rememberTextMeasurer()
    val textCache = remember { CanvasTextCache() }

    val krappyRagdoll = remember { RagdollPhysics() }
    val npcActors = remember {
        listOf(
            NpcSandboxActor(
                name = "BIG TINA",
                role = NpcActorRole.NEIGHBOR,
                primaryColor = Color(0xFFFF5722),
                accentColor = Color(0xFFFFD54F),
                skinToneIdx = 2,
                hatStyle = "CAP",
            ),
            NpcSandboxActor(
                name = "OFC. REYES",
                role = NpcActorRole.POLICE,
                primaryColor = Color(0xFF1E3A5F),
                accentColor = Color(0xFFFFD54F),
                skinToneIdx = 1,
                hatStyle = "POLICE_CAP",
            ),
            NpcSandboxActor(
                name = "POOKIE",
                role = NpcActorRole.DASHER,
                primaryColor = Color(0xFF00C853),
                accentColor = Color(0xFF18FFFF),
                skinToneIdx = 3,
                hatStyle = "BEANIE",
            ),
        )
    }

    var gravityPreset by remember { mutableStateOf(GravityPreset.EARTH) }
    var arenaW by remember { mutableFloatStateOf(0f) }
    var arenaH by remember { mutableFloatStateOf(0f) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var shakeOffsetX by remember { mutableFloatStateOf(0f) }
    var shakeOffsetY by remember { mutableFloatStateOf(0f) }
    var shakeDecay by remember { mutableFloatStateOf(0f) }
    var dumpsterWobble by remember { mutableFloatStateOf(0f) }
    var hydrantWobble by remember { mutableFloatStateOf(0f) }

    var unbankedCash by remember { mutableLongStateOf(0L) }
    var chaosScore by remember { mutableIntStateOf(0) }
    var impactCount by remember { mutableIntStateOf(0) }
    var comboMultiplier by remember { mutableIntStateOf(1) }
    var comboTimerSec by remember { mutableFloatStateOf(0f) }
    var lastCashEventAtMs by remember { mutableLongStateOf(0L) }
    var lastShakeAtMs by remember { mutableLongStateOf(0L) }
    var grabbedActorIdx by remember { mutableIntStateOf(-1) } // 0 = Krappy, 1..3 = NPCs

    val props = remember { mutableStateListOf<SandboxProp>() }
    val shockwaves = remember { mutableStateListOf<ShockwaveRing>() }
    val sparks = remember { mutableStateListOf<SandboxSpark>() }
    val popups = remember { mutableStateListOf<SandboxCashPopup>() }

    val latestUnbankedCash by rememberUpdatedState(unbankedCash)
    val latestChaosScore by rememberUpdatedState(chaosScore)
    val latestImpactCount by rememberUpdatedState(impactCount)
    val latestOnBank by rememberUpdatedState(onBankSandboxCash)

    // Auto-bank accumulated chaos cash when navigating away
    DisposableEffect(Unit) {
        onDispose {
            if (latestUnbankedCash > 0L) {
                latestOnBank(latestUnbankedCash, latestChaosScore, latestImpactCount)
            }
        }
    }

    fun spawnSparks(x: Float, y: Float, count: Int, color: Color) {
        repeat(count) {
            if (sparks.size > 90) sparks.removeAt(0)
            val ang = Random.nextFloat() * 6.283185f
            val spd = 90f + Random.nextFloat() * 260f
            sparks += SandboxSpark(
                x = x,
                y = y,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd - 90f,
                color = color,
                lifeSec = 0.42f + Random.nextFloat() * 0.25f,
            )
        }
    }

    fun awardChaosCash(baseCoins: Long, scoreGain: Int, x: Float, y: Float, color: Color, labelPrefix: String = "+$") {
        val now = System.currentTimeMillis()
        if (now - lastCashEventAtMs > 1800L) {
            comboMultiplier = 1
        }
        lastCashEventAtMs = now
        comboTimerSec = 2.4f
        val finalCoins = (baseCoins * comboMultiplier).coerceIn(1L, 35L)
        unbankedCash += finalCoins
        chaosScore += scoreGain * comboMultiplier
        impactCount += 1
        if (impactCount % 3 == 0 && comboMultiplier < 5) {
            comboMultiplier += 1
        }
        if (popups.size > 16) popups.removeAt(0)
        popups += SandboxCashPopup(
            id = (now % 100000L).toInt() + popups.size,
            x = x.coerceIn(48f, (arenaW - 48f).coerceAtLeast(48f)),
            y = y.coerceIn(48f, (arenaH - 60f).coerceAtLeast(48f)),
            label = if (comboMultiplier > 1) "$labelPrefix$finalCoins x$comboMultiplier" else "$labelPrefix$finalCoins",
            color = color,
        )
    }

    fun triggerShockwaveBlast(originX: Float, originY: Float, radius: Float = 380f, strength: Float = 26f, earnCash: Boolean = true) {
        if (arenaW <= 0f || arenaH <= 0f) return
        val hitKrappy = krappyRagdoll.applyRadialExplosion(originX, originY, radius, strength, upwardLift = 16f)
        var hitNpcCount = 0
        npcActors.forEach { actor ->
            if (actor.ragdoll.applyRadialExplosion(originX, originY, radius, strength * 0.95f, upwardLift = 15f)) {
                hitNpcCount++
            }
        }
        for (p in props) {
            val dx = p.x - originX
            val dy = p.y - originY
            val dist = hypot(dx, dy).coerceAtLeast(12f)
            if (dist <= radius) {
                val falloff = (1f - dist / radius).coerceIn(0.25f, 1f)
                p.vx += (dx / dist) * 720f * falloff
                p.vy += (dy / dist) * 720f * falloff - 420f * falloff
                p.spinVel += ((Random.nextFloat() - 0.5f) * 620f)
            }
        }

        shockwaves += ShockwaveRing(
            x = originX,
            y = originY,
            radius = 18f,
            maxRadius = radius * 0.48f,
            color = StreetAmber,
            lifeSec = 0.38f,
            maxLifeSec = 0.38f,
        )
        spawnSparks(originX, originY, count = 14, color = PixelCrtAmber)
        shakeDecay = max(shakeDecay, 9f)
        onImpactSfx()

        if (earnCash) {
            val hitBonus = (if (hitKrappy) 1L else 0L) + hitNpcCount
            val payout = (1L + hitBonus).coerceIn(1L, 6L)
            awardChaosCash(payout, scoreGain = 15 + hitBonus.toInt() * 10, x = originX, y = originY - 24f, color = BodegaGreen)
            onCoinSfx()
        }
    }

    fun triggerQuakeChaos(dirX: Float, dirY: Float, intensity: Float = 24f) {
        if (arenaW <= 0f || arenaH <= 0f) return
        val now = System.currentTimeMillis()
        if (now - lastShakeAtMs < 380L) return
        lastShakeAtMs = now

        krappyRagdoll.applyShakeQuake(dirX, dirY, intensity)
        npcActors.forEachIndexed { idx, actor ->
            val sign = if (idx % 2 == 0) 1f else -1f
            actor.ragdoll.applyShakeQuake(dirX + sign * 0.28f, dirY - 0.3f, intensity * 0.96f)
        }
        for (p in props) {
            p.vx += (dirX * 680f + (Random.nextFloat() - 0.5f) * 420f)
            p.vy -= (460f + Random.nextFloat() * 340f)
            p.spinVel += (Random.nextFloat() - 0.5f) * 760f
        }
        dumpsterWobble = 14f
        hydrantWobble = 14f
        shakeDecay = 18f
        shockwaves += ShockwaveRing(
            x = arenaW * 0.5f,
            y = arenaH * 0.72f,
            radius = 28f,
            maxRadius = arenaW * 0.45f,
            color = PixelNeonCyan,
            lifeSec = 0.48f,
            maxLifeSec = 0.48f,
        )
        spawnSparks(arenaW * 0.5f, arenaH * 0.7f, count = 22, color = StreetAmber)
        sfx?.play(SoundEffect.CAR_CRASH)
        awardChaosCash(baseCoins = 5L, scoreGain = 45, x = arenaW * 0.5f, y = arenaH * 0.38f, color = PixelNeonCyan, labelPrefix = "QUAKE +$")
        onCoinSfx()
    }

    fun dropRandomProp() {
        if (arenaW <= 0f || arenaH <= 0f) return
        if (props.size >= 10) props.removeAt(0)
        val kind = SandboxPropKind.entries[Random.nextInt(SandboxPropKind.entries.size)]
        val px = (arenaW * (0.22f + Random.nextFloat() * 0.56f))
        props += SandboxProp(
            id = (System.currentTimeMillis() % 100000L).toInt() + props.size,
            kind = kind,
            x = px,
            y = 42f,
            vx = (Random.nextFloat() - 0.5f) * 260f,
            vy = 140f,
            angleDeg = (Random.nextFloat() - 0.5f) * 25f,
            spinVel = (Random.nextFloat() - 0.5f) * 240f,
        )
        sfx?.play(SoundEffect.TRASH_CLANK)
    }

    // Real Accelerometer Shake Sensor (no permission required!)
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = if (sensorManager != null && accelSensor != null) {
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val ax = event.values[0]
                    val ay = event.values[1]
                    val az = event.values[2]
                    val gForce = sqrt(ax * ax + ay * ay + az * az) / SensorManager.GRAVITY_EARTH
                    if (gForce > 2.05f) {
                        val dirX = (-ax / SensorManager.GRAVITY_EARTH).coerceIn(-1.4f, 1.4f)
                        val dirY = (-ay / SensorManager.GRAVITY_EARTH).coerceIn(-1.4f, 1.4f)
                        triggerQuakeChaos(dirX, dirY, intensity = (gForce * 11f).coerceIn(18f, 34f))
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
        } else {
            null
        }
        if (sensorManager != null && accelSensor != null && listener != null) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            if (sensorManager != null && listener != null) {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    // Main 60 FPS 3D Ragdoll Physics Loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var lastImpactAwardMs = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0.004f, 0.04f)
                lastNanos = nanos
                animTimeSec += dt
                frameTick = nanos

                if (comboTimerSec > 0f) {
                    comboTimerSec = max(0f, comboTimerSec - dt)
                    if (comboTimerSec == 0f) comboMultiplier = 1
                }
                if (shakeDecay > 0f) {
                    shakeOffsetX = (Random.nextFloat() - 0.5f) * shakeDecay * 2f
                    shakeOffsetY = (Random.nextFloat() - 0.5f) * shakeDecay * 1.4f
                    shakeDecay = max(0f, shakeDecay - dt * 36f)
                } else {
                    shakeOffsetX = 0f
                    shakeOffsetY = 0f
                }
                dumpsterWobble = max(0f, dumpsterWobble - dt * 28f)
                hydrantWobble = max(0f, hydrantWobble - dt * 28f)

                val w = arenaW
                val h = arenaH
                if (w > 40f && h > 80f) {
                    val floorY = h * 0.87f
                    val dumpsterRect = Rect(
                        left = 18f,
                        top = floorY - 82f,
                        right = 132f,
                        bottom = floorY,
                    )
                    val hydrantRect = Rect(
                        left = w - 64f,
                        top = floorY - 56f,
                        right = w - 22f,
                        bottom = floorY,
                    )
                    val obstacles = listOf(dumpsterRect, hydrantRect)

                    krappyRagdoll.initIfNeeded(w * 0.50f, floorY, h)
                    npcActors.forEachIndexed { idx, actor ->
                        val startX = when (idx) {
                            0 -> w * 0.28f
                            1 -> w * 0.70f
                            else -> w * 0.82f
                        }
                        actor.ragdoll.initIfNeeded(startX, floorY, h)
                    }

                    if (props.isEmpty()) {
                        props += SandboxProp(1, SandboxPropKind.CRATE, w * 0.38f, floorY - 120f, 0f, 0f, 0f, 0f)
                        props += SandboxProp(2, SandboxPropKind.TIRE, w * 0.62f, floorY - 90f, 0f, 0f, 0f, 0f)
                    }

                    var peakImpact = krappyRagdoll.stepSandboxRagdoll(
                        boundsW = w,
                        boundsH = h,
                        floorY = floorY,
                        gravityScale = gravityPreset.scale,
                        obstacles = obstacles,
                        standBiasX = w * 0.50f,
                        dtSec = dt,
                    )
                    var hitLocation = krappyRagdoll.pelvisCenter()

                    npcActors.forEachIndexed { idx, actor ->
                        val bias = when (idx) {
                            0 -> w * 0.28f
                            1 -> w * 0.70f
                            else -> w * 0.82f
                        }
                        val imp = actor.ragdoll.stepSandboxRagdoll(
                            boundsW = w,
                            boundsH = h,
                            floorY = floorY,
                            gravityScale = gravityPreset.scale,
                            obstacles = obstacles,
                            standBiasX = bias,
                            dtSec = dt,
                        )
                        if (imp > peakImpact) {
                            peakImpact = imp
                            hitLocation = actor.ragdoll.pelvisCenter()
                        }
                    }

                    // Step physics props & resolve ragdoll collisions
                    val propGrav = 980f * gravityPreset.scale
                    for (p in props) {
                        p.vy += propGrav * dt
                        p.vx *= 0.992f
                        p.vy *= 0.992f
                        p.x += p.vx * dt
                        p.y += p.vy * dt
                        p.angleDeg = (p.angleDeg + p.spinVel * dt) % 360f
                        p.spinVel *= 0.985f

                        val r = p.kind.radius
                        if (p.x < r + 10f) {
                            p.x = r + 10f
                            p.vx = abs(p.vx) * 0.68f
                        } else if (p.x > w - r - 10f) {
                            p.x = w - r - 10f
                            p.vx = -abs(p.vx) * 0.68f
                        }
                        if (p.y < r + 10f) {
                            p.y = r + 10f
                            p.vy = abs(p.vy) * 0.68f
                        } else if (p.y > floorY - r) {
                            p.y = floorY - r
                            if (abs(p.vy) > 95f) {
                                p.vy = -abs(p.vy) * 0.58f
                            } else {
                                p.vy = 0f
                            }
                            p.vx *= 0.90f
                        }

                        // Knock ragdoll actors when fast prop hits them
                        val pSpeed = hypot(p.vx, p.vy)
                        if (p.kind == SandboxPropKind.EXPLOSIVE_BARREL) {
                            val actors = listOf(krappyRagdoll) + npcActors.map { it.ragdoll }
                            var detonated = pSpeed > 160f
                            if (!detonated) {
                                for (rd in actors) {
                                    val pc = rd.pelvisCenter()
                                    if (hypot(pc.x - p.x, pc.y - p.y) < r + 38f && rd.currentSpeed() > 5f) {
                                        detonated = true
                                        break
                                    }
                                }
                            }
                            if (detonated) {
                                triggerShockwaveBlast(p.x, p.y, radius = 350f, strength = 34f, earnCash = false)
                                awardChaosCash(8L, scoreGain = 85, x = p.x, y = p.y - 22f, color = NeonRed, labelPrefix = "BOOM +$")
                                spawnSparks(p.x, p.y, count = 18, color = StreetAmber)
                                p.vy = -600f
                                p.vx = (Random.nextFloat() - 0.5f) * 400f
                            }
                        } else if (pSpeed > 180f) {
                            val actors = listOf(krappyRagdoll) + npcActors.map { it.ragdoll }
                            actors.forEach { rd ->
                                val pc = rd.pelvisCenter()
                                val d = hypot(pc.x - p.x, pc.y - p.y)
                                if (d < r + 48f) {
                                    rd.applyRadialExplosion(p.x, p.y, radius = 140f, strength = 15f, upwardLift = 8f)
                                    peakImpact = max(peakImpact, 14f)
                                    hitLocation = pc
                                    p.vx = -p.vx * 0.65f
                                    p.vy = -abs(p.vy) * 0.65f - 120f
                                }
                            }
                        }
                    }

                    // High-speed slam rewards cash & sparks
                    val now = System.currentTimeMillis()
                    if (peakImpact > 11.5f && now - lastImpactAwardMs > 280L) {
                        lastImpactAwardMs = now
                        val cashGain = when {
                            peakImpact > 24f -> 4L
                            peakImpact > 17f -> 2L
                            else -> 1L
                        }
                        if (hitLocation.x < 160f) dumpsterWobble = 8f
                        if (hitLocation.x > w - 100f) hydrantWobble = 8f
                        spawnSparks(hitLocation.x, hitLocation.y, count = 8, color = StreetAmber)
                        awardChaosCash(cashGain, scoreGain = peakImpact.toInt(), x = hitLocation.x, y = hitLocation.y - 32f, color = StreetAmber)
                        onImpactSfx()
                    }
                }

                // Step shockwaves, sparks & popups
                val swIter = shockwaves.listIterator()
                while (swIter.hasNext()) {
                    val ring = swIter.next()
                    ring.lifeSec -= dt
                    val prog = 1f - (ring.lifeSec / ring.maxLifeSec).coerceIn(0f, 1f)
                    ring.radius = 18f + (ring.maxRadius - 18f) * prog
                    if (ring.lifeSec <= 0f) swIter.remove()
                }

                val spIter = sparks.listIterator()
                while (spIter.hasNext()) {
                    val sp = spIter.next()
                    sp.vy += 460f * dt
                    sp.x += sp.vx * dt
                    sp.y += sp.vy * dt
                    sp.lifeSec -= dt
                    if (sp.lifeSec <= 0f) spIter.remove()
                }

                val popIter = popups.listIterator()
                while (popIter.hasNext()) {
                    val pop = popIter.next()
                    pop.y -= 48f * dt
                    pop.lifeSec -= dt
                    if (pop.lifeSec <= 0f) popIter.remove()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Top Sandbox HUD Bar
        PixelPanel(borderColor = PixelNeonCyan) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "3D Ragdoll Physics Arena",
                            tint = PixelNeonCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "3D RAGDOLL CHAOS ARENA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "STASH: +$$unbankedCash  •  CHAOS: $chaosScore  •  ${comboMultiplier}x COMBO",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = if (comboMultiplier > 1) StreetAmber else BodegaGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    color = if (save.pendingJunkCash > 0L) StreetAmber.copy(alpha = 0.2f) else SteelPanel,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (save.pendingJunkCash > 0L) StreetAmber else BorderPixel),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            sfx?.playMenuTransition(opening = true)
                            onOpenJunkCrew()
                        }
                        .testTag("btn_sandbox_open_junk_crew"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Open Idle Junk Crew",
                            tint = StreetAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "CREW +$${save.pendingJunkCash}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 3D Physics Canvas Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .border(2.dp, BorderPixel, RoundedCornerShape(8.dp))
                .background(PixelDeepVoid),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ragdoll_sandbox_canvas")
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            triggerShockwaveBlast(offset.x, offset.y)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val allActors = listOf(krappyRagdoll) + npcActors.map { it.ragdoll }
                                var bestIdx = -1
                                var bestDist = 140f
                                allActors.forEachIndexed { idx, rd ->
                                    val d = rd.distanceToKrappyTorso(start.x, start.y)
                                    if (d < bestDist && rd.grabNearest(start.x, start.y, maxDist = 145f)) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                if (bestIdx >= 0) {
                                    allActors.forEachIndexed { idx, rd ->
                                        if (idx != bestIdx && rd.isGrabbed()) rd.releaseGrab(0f, 0f)
                                    }
                                    grabbedActorIdx = bestIdx
                                    sfx?.play(SoundEffect.POKE)
                                } else {
                                    triggerShockwaveBlast(start.x, start.y, radius = 280f, strength = 21f, earnCash = true)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val targetRd = when (grabbedActorIdx) {
                                    0 -> krappyRagdoll
                                    in 1..npcActors.size -> npcActors[grabbedActorIdx - 1].ragdoll
                                    else -> null
                                }
                                targetRd?.moveGrab(change.position.x, change.position.y)
                            },
                            onDragEnd = {
                                val targetRd = when (grabbedActorIdx) {
                                    0 -> krappyRagdoll
                                    in 1..npcActors.size -> npcActors[grabbedActorIdx - 1].ragdoll
                                    else -> null
                                }
                                if (targetRd != null) {
                                    val vx = (Random.nextFloat() - 0.5f) * 1800f
                                    val vy = -1200f
                                    targetRd.releaseGrab(vx, vy)
                                    awardChaosCash(2L, scoreGain = 20, x = targetRd.pelvisCenter().x, y = targetRd.pelvisCenter().y, color = RainCyan)
                                    sfx?.play(SoundEffect.THROW)
                                }
                                grabbedActorIdx = -1
                            },
                            onDragCancel = {
                                krappyRagdoll.releaseGrab(0f, 0f)
                                npcActors.forEach { it.ragdoll.releaseGrab(0f, 0f) }
                                grabbedActorIdx = -1
                            },
                        )
                    },
            ) {
                @Suppress("UNUSED_VARIABLE")
                val tickRead = frameTick
                arenaW = size.width
                arenaH = size.height
                val floorY = size.height * 0.87f

                translate(left = shakeOffsetX, top = shakeOffsetY) {
                    drawSandbox3DBackAlley(
                        floorY = floorY,
                        timeSec = animTimeSec,
                        dumpsterWobble = dumpsterWobble,
                        hydrantWobble = hydrantWobble,
                        bumCount = save.bumCollectorsCount,
                        raccoonCount = save.raccoonCollectorsCount,
                    )

                    // Bouncy 3D props
                    for (p in props) {
                        drawSandboxProp3D(p)
                    }

                    // 3 Urban NPC Ragdoll Actors
                    if (npcActors.all { it.ragdoll.nodes.size == 15 }) {
                        val ragdollScale = (floorY / 560f).coerceIn(0.56f, 0.82f)
                        npcActors.forEach { actor ->
                            val pivotX = actor.ragdoll.pelvisCenter().x
                            scale(scaleX = ragdollScale, scaleY = ragdollScale, pivot = Offset(pivotX, floorY)) {
                                drawNpcRagdoll3D(
                                    ragdoll = actor.ragdoll,
                                    floorY = floorY,
                                    role = actor.role,
                                    displayName = actor.name,
                                    primaryColor = actor.primaryColor,
                                    accentColor = actor.accentColor,
                                    skinToneIdx = actor.skinToneIdx,
                                    hatStyle = actor.hatStyle,
                                    timeSec = animTimeSec,
                                    textMeasurer = textMeasurer,
                                    showNamePill = true,
                                    textCache = textCache,
                                )
                            }
                        }
                    }

                    // Krappy 3D Ragdoll Actor wearing live wardrobe
                    if (krappyRagdoll.nodes.size == 15) {
                        val ragdollScale = (floorY / 540f).coerceIn(0.58f, 0.85f)
                        val pivotX = krappyRagdoll.pelvisCenter().x
                        val hat = itemMap[save.equippedHatId]
                        val shirt = itemMap[save.equippedShirtId]
                        val pants = itemMap[save.equippedPantsId]
                        val shoes = itemMap[save.equippedShoesId]
                        val accessory = itemMap[save.equippedAccessoryId]
                        scale(scaleX = ragdollScale, scaleY = ragdollScale, pivot = Offset(pivotX, floorY)) {
                            drawKrappyRagdoll3D(
                                ragdoll = krappyRagdoll,
                                floorY = floorY,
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
                                isFlailing = krappyRagdoll.isGrabbed() || krappyRagdoll.currentSpeed() > 7f,
                                hasOpenMoneyBag = true,
                                timeSec = animTimeSec,
                            )
                        }
                    }

                    // Shockwave rings
                    for (ring in shockwaves) {
                        val alpha = (ring.lifeSec / ring.maxLifeSec).coerceIn(0f, 1f)
                        drawCircle(
                            color = ring.color.copy(alpha = alpha * 0.85f),
                            radius = ring.radius,
                            center = Offset(ring.x, ring.y),
                            style = Stroke(width = 4.5f * alpha + 1.5f),
                        )
                    }

                    // Sparks
                    for (sp in sparks) {
                        val alpha = (sp.lifeSec / 0.6f).coerceIn(0f, 1f)
                        drawCircle(
                            color = sp.color.copy(alpha = alpha),
                            radius = 3.5f,
                            center = Offset(sp.x, sp.y),
                        )
                    }

                    // Cash popups
                    for (pop in popups) {
                        val alpha = (pop.lifeSec / 0.9f).coerceIn(0f, 1f)
                        val measured = textMeasurer.measure(
                            text = pop.label,
                            style = TextStyle(
                                color = pop.color.copy(alpha = alpha),
                                fontSize = 13.sp,
                                fontFamily = SilkscreenFamily,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                (pop.x - measured.size.width * 0.5f).coerceIn(8f, (size.width - measured.size.width - 8f).coerceAtLeast(8f)),
                                pop.y.coerceIn(12f, size.height - 28f),
                            ),
                        )
                    }
                }
            }

            // Corner Physics Instruction Hint Pill
            Surface(
                color = AsphaltBlack.copy(alpha = 0.82f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, PixelCrtGreen.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = "TAP TO BLAST  •  DRAG & FLING  •  SHAKE PHONE",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = PixelCrtGreen,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
        }

        // Bottom Controls Row (All >= 48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { triggerQuakeChaos(dirX = 0.9f, dirY = -0.8f, intensity = 26f) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = ChalkWhite),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_sandbox_shake"),
            ) {
                Icon(
                    imageVector = Icons.Default.Vibration,
                    contentDescription = "Trigger Shake Quake",
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "SHAKE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }

            OutlinedButton(
                onClick = {
                    sfx?.playButtonClick()
                    val nextIdx = (gravityPreset.ordinal + 1) % GravityPreset.entries.size
                    gravityPreset = GravityPreset.entries[nextIdx]
                },
                border = BorderStroke(1.5.dp, PixelNeonCyan),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_sandbox_gravity"),
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Cycle Gravity Preset",
                    tint = PixelNeonCyan,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = gravityPreset.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PixelNeonCyan,
                    maxLines = 1,
                )
            }

            OutlinedButton(
                onClick = { dropRandomProp() },
                border = BorderStroke(1.5.dp, StreetAmber),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_sandbox_drop_prop"),
            ) {
                Icon(
                    imageVector = Icons.Default.AddBox,
                    contentDescription = "Drop Physics Prop",
                    tint = StreetAmber,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "PROP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StreetAmber,
                    maxLines = 1,
                )
            }

            OutlinedButton(
                onClick = {
                    sfx?.playButtonClick()
                    val w = arenaW.coerceAtLeast(360f)
                    val h = arenaH.coerceAtLeast(480f)
                    val floorY = h * 0.87f
                    krappyRagdoll.resetSandboxPose(w * 0.50f, floorY, h)
                    npcActors.forEachIndexed { idx, actor ->
                        val startX = when (idx) {
                            0 -> w * 0.28f
                            1 -> w * 0.70f
                            else -> w * 0.82f
                        }
                        actor.ragdoll.resetSandboxPose(startX, floorY, h)
                    }
                },
                border = BorderStroke(1.5.dp, BorderPixel),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_sandbox_reset"),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Ragdoll Poses",
                    tint = AshGrey,
                    modifier = Modifier.size(17.dp),
                )
            }

            Button(
                onClick = {
                    if (unbankedCash > 0L) {
                        onBankSandboxCash(unbankedCash, chaosScore, impactCount)
                        unbankedCash = 0L
                        chaosScore = 0
                        impactCount = 0
                        onCoinSfx()
                    } else {
                        sfx?.playButtonClick()
                    }
                },
                enabled = unbankedCash > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BodegaGreen,
                    contentColor = AsphaltBlack,
                    disabledContainerColor = SteelPanel,
                    disabledContentColor = AshGrey,
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_sandbox_bank_cash"),
            ) {
                Icon(
                    imageVector = Icons.Default.AttachMoney,
                    contentDescription = "Bank Sandbox Cash",
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "BANK $$unbankedCash",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun DrawScope.drawSandbox3DBackAlley(
    floorY: Float,
    timeSec: Float,
    dumpsterWobble: Float,
    hydrantWobble: Float,
    bumCount: Int,
    raccoonCount: Int,
) {
    val w = size.width
    val h = size.height

    // 1. Gritty Night Sky + Distant Skyline Silhouettes
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF070910), Color(0xFF131826), BrickDark),
            startY = 0f,
            endY = floorY,
        ),
        size = Size(w, floorY),
    )

    // Back-wall perspective brick courses
    val brickRows = 9
    val brickH = floorY / brickRows
    for (row in 0 until brickRows) {
        val y = row * brickH
        drawLine(Color(0x30000000), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
        val offset = if (row % 2 == 0) 0f else 28f
        var x = offset
        while (x < w) {
            drawLine(Color(0x22000000), Offset(x, y), Offset(x, y + brickH), strokeWidth = 1.5f)
            x += 56f
        }
    }

    // Sodium vapor streetlamp + radial light cone
    val lampX = w * 0.50f
    drawLine(Color(0xFF2B3040), Offset(lampX, 0f), Offset(lampX, 34f), strokeWidth = 6f)
    drawOval(Color(0xFFFFC107), Offset(lampX - 18f, 26f), Size(36f, 14f))
    val conePath = Path().apply {
        moveTo(lampX - 16f, 36f)
        lineTo(lampX + 16f, 36f)
        lineTo(lampX + w * 0.38f, floorY)
        lineTo(lampX - w * 0.38f, floorY)
        close()
    }
    drawPath(
        path = conePath,
        brush = Brush.verticalGradient(
            listOf(Color(0x28FFC107), Color(0x06FFC107)),
            startY = 36f,
            endY = floorY,
        ),
    )

    // Alley sidewalk + 3D perspective asphalt joints
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF242834), Color(0xFF161922), AsphaltBlack),
            startY = floorY,
            endY = h,
        ),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY),
    )
    drawLine(BorderPixel, Offset(0f, floorY), Offset(w, floorY), strokeWidth = 3f)
    for (i in 1..5) {
        val frac = i / 6f
        val topX = w * frac
        val botX = w * 0.5f + (topX - w * 0.5f) * 1.28f
        drawLine(Color(0x35000000), Offset(topX, floorY), Offset(botX, h), strokeWidth = 2f)
    }

    // Animated miniature Urban Bums & Stray Raccoons hustling in the alley background
    val bumDisplayCount = bumCount.coerceIn(0, 4)
    for (i in 0 until bumDisplayCount) {
        val wanderX = (150f + ((timeSec * (18f + i * 5f) + i * 95f) % max(120f, w - 240f)))
        drawMiniAlleyBum(x = wanderX, footY = floorY - 2f, phase = timeSec * 4.5f + i)
    }
    val racDisplayCount = raccoonCount.coerceIn(0, 4)
    for (i in 0 until racDisplayCount) {
        val scurryX = (110f + abs(sin(timeSec * (0.9f + i * 0.25f) + i * 1.7f)) * max(100f, w - 210f))
        drawMiniAlleyRaccoon(x = scurryX, footY = floorY - 1f, phase = timeSec * 8f + i * 2f)
    }

    // Left 3D Green Dumpster Obstacle (Rect: 18f .. 132f, floorY - 82f .. floorY)
    val dShakeX = sin(timeSec * 45f) * dumpsterWobble * 0.4f
    translate(left = dShakeX, top = -dumpsterWobble * 0.25f) {
        drawRoundRect(
            color = Color(0xFF1B5E20),
            topLeft = Offset(18f, floorY - 82f),
            size = Size(114f, 82f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        // 3D top beveled lid
        drawRoundRect(
            color = Color(0xFF2E7D32),
            topLeft = Offset(14f, floorY - 90f),
            size = Size(122f, 14f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF0A0C10),
            topLeft = Offset(18f, floorY - 82f),
            size = Size(114f, 82f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(2.5f),
        )
        // Dumpster vertical ribs
        for (rx in listOf(42f, 75f, 108f)) {
            drawLine(Color(0xFF103E14), Offset(rx, floorY - 72f), Offset(rx, floorY - 10f), strokeWidth = 4f)
        }
    }

    // Right 3D Red Fire Hydrant Obstacle (Rect: w-64f .. w-22f, floorY - 56f .. floorY)
    val hShakeX = sin(timeSec * 48f) * hydrantWobble * 0.35f
    translate(left = hShakeX, top = -hydrantWobble * 0.2f) {
        val hx = w - 43f
        drawRoundRect(
            color = Color(0xFFC62828),
            topLeft = Offset(hx - 14f, floorY - 46f),
            size = Size(28f, 46f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawOval(Color(0xFFE53935), Offset(hx - 16f, floorY - 58f), Size(32f, 18f))
        drawRect(Color(0xFFB71C1C), Offset(hx - 21f, floorY - 34f), Size(42f, 10f))
        drawCircle(Color(0xFFE0E0E0), radius = 4f, center = Offset(hx, floorY - 30f))
    }
}

private fun DrawScope.drawMiniAlleyBum(x: Float, footY: Float, phase: Float) {
    val bob = abs(sin(phase)) * 2.5f
    // Coat torso + knit beanie
    drawRoundRect(Color(0xFF546E7A), Offset(x - 7f, footY - 26f - bob), Size(14f, 18f), CornerRadius(3f, 3f))
    drawCircle(Color(0xFFC6986F), radius = 5.5f, center = Offset(x, footY - 31f - bob))
    drawOval(Color(0xFFFFB300), Offset(x - 6f, footY - 38f - bob), Size(12f, 6f))
    // Tiny wire shopping cart in front
    drawRect(Color(0xFF90A4AE), Offset(x + 9f, footY - 18f), Size(14f, 10f), style = Stroke(1.8f))
    drawLine(Color(0xFF78909C), Offset(x + 7f, footY - 20f), Offset(x + 9f, footY - 18f), strokeWidth = 2f)
    drawCircle(Color(0xFF212121), 2.5f, Offset(x + 11f, footY - 4f))
    drawCircle(Color(0xFF212121), 2.5f, Offset(x + 21f, footY - 4f))
}

private fun DrawScope.drawMiniAlleyRaccoon(x: Float, footY: Float, phase: Float) {
    val hop = abs(sin(phase)) * 3.5f
    // Striped bushy tail + bandit body
    drawOval(Color(0xFF455A64), Offset(x - 16f, footY - 11f - hop), Size(10f, 6f))
    drawOval(Color(0xFF78909C), Offset(x - 8f, footY - 12f - hop), Size(16f, 10f))
    drawCircle(Color(0xFF90A4AE), 5f, Offset(x + 7f, footY - 11f - hop))
    // Bandit mask
    drawRect(Color(0xFF101218), Offset(x + 4f, footY - 12f - hop), Size(6f, 2.5f))
}

private fun DrawScope.drawSandboxProp3D(p: SandboxProp) {
    val primary = parseHexColor(p.kind.primaryHex)
    val accent = parseHexColor(p.kind.accentHex)
    val r = p.kind.radius
    rotate(degrees = p.angleDeg, pivot = Offset(p.x, p.y)) {
        when (p.kind) {
            SandboxPropKind.TIRE -> {
                drawCircle(primary, r, Offset(p.x, p.y))
                drawCircle(accent, r * 0.52f, Offset(p.x, p.y))
                drawCircle(AsphaltBlack, r * 0.30f, Offset(p.x, p.y))
            }
            SandboxPropKind.CAN -> {
                drawRoundRect(primary, Offset(p.x - r * 0.7f, p.y - r), Size(r * 1.4f, r * 2f), CornerRadius(4f, 4f))
                drawRect(accent, Offset(p.x - r * 0.7f, p.y - 3f), Size(r * 1.4f, 6f))
            }
            SandboxPropKind.RADIO -> {
                drawRoundRect(primary, Offset(p.x - r, p.y - r * 0.65f), Size(r * 2f, r * 1.3f), CornerRadius(5f, 5f))
                drawCircle(accent, r * 0.35f, Offset(p.x - r * 0.45f, p.y))
                drawCircle(accent, r * 0.35f, Offset(p.x + r * 0.45f, p.y))
            }
            SandboxPropKind.CRATE -> {
                drawRoundRect(primary, Offset(p.x - r, p.y - r), Size(r * 2f, r * 2f), CornerRadius(4f, 4f))
                drawLine(accent, Offset(p.x - r, p.y - r), Offset(p.x + r, p.y + r), strokeWidth = 2.5f)
                drawLine(accent, Offset(p.x + r, p.y - r), Offset(p.x - r, p.y + r), strokeWidth = 2.5f)
                drawRoundRect(Color(0xFF0A0C10), Offset(p.x - r, p.y - r), Size(r * 2f, r * 2f), CornerRadius(4f, 4f), style = Stroke(2f))
            }
            SandboxPropKind.EXPLOSIVE_BARREL -> {
                drawRoundRect(primary, Offset(p.x - r * 0.85f, p.y - r), Size(r * 1.7f, r * 2f), CornerRadius(6f, 6f))
                drawRect(accent, Offset(p.x - r * 0.85f, p.y - 4f), Size(r * 1.7f, 8f))
                drawRect(accent, Offset(p.x - r * 0.85f, p.y - r * 0.6f), Size(r * 1.7f, 6f))
                drawCircle(Color.Black, r * 0.28f, Offset(p.x, p.y - r + 3f))
            }
        }
    }
}
