package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KrappySave
import com.example.ui.components.PixelPanel
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class TerrletSymbol(
    val emoji: String,
    val label: String,
    val weight: Int,
    val tripleMultiplier: Int,
) {
    TOILET("🚽", "TERRLET", weight = 16, tripleMultiplier = 20),
    PLUNGER("🪠", "PLUNGER", weight = 24, tripleMultiplier = 8),
    TP_ROLL("🧻", "TP ROLL", weight = 26, tripleMultiplier = 5),
    POOP("💩", "JACKPOT", weight = 16, tripleMultiplier = 50),
    WRENCH("🔧", "WRENCH", weight = 18, tripleMultiplier = 12),
}

private data class TerrletSpinEvaluation(
    val reels: List<TerrletSymbol>,
    val payoutMultiplier: Int,
    val payoutCoins: Long,
    val isJackpot: Boolean,
    val resultTitle: String,
)

private fun rollWeightedTerrletSymbol(random: Random = Random.Default): TerrletSymbol {
    val totalWeight = TerrletSymbol.entries.sumOf { it.weight }
    var roll = random.nextInt(totalWeight)
    for (sym in TerrletSymbol.entries) {
        if (roll < sym.weight) return sym
        roll -= sym.weight
    }
    return TerrletSymbol.TP_ROLL
}

private fun evaluateTerrletSpin(
    reels: List<TerrletSymbol>,
    wager: Long,
): TerrletSpinEvaluation {
    val a = reels[0]
    val b = reels[1]
    val c = reels[2]
    val effectiveBase = wager.coerceAtLeast(0L)

    return when {
        a == TerrletSymbol.POOP && b == TerrletSymbol.POOP && c == TerrletSymbol.POOP -> {
            val win = if (effectiveBase == 0L) 25L else effectiveBase * 50L
            TerrletSpinEvaluation(
                reels = reels,
                payoutMultiplier = 50,
                payoutCoins = win,
                isJackpot = true,
                resultTitle = "💩💩💩 JACKPOT!! +$$win!",
            )
        }
        a == b && b == c -> {
            val mult = a.tripleMultiplier
            val win = if (effectiveBase == 0L) mult.toLong() else effectiveBase * mult.toLong()
            TerrletSpinEvaluation(
                reels = reels,
                payoutMultiplier = mult,
                payoutCoins = win,
                isJackpot = false,
                resultTitle = "${a.emoji}${b.emoji}${c.emoji} TRIPLE ${a.label}! +$$win",
            )
        }
        listOf(a, b, c).count { it == TerrletSymbol.POOP } == 2 -> {
            val win = if (effectiveBase == 0L) 4L else effectiveBase * 3L
            TerrletSpinEvaluation(
                reels = reels,
                payoutMultiplier = 3,
                payoutCoins = win,
                isJackpot = false,
                resultTitle = "💩💩 DOUBLE POOP! +$$win",
            )
        }
        a == b || b == c || a == c -> {
            val paired = if (a == b || a == c) a else b
            val win = if (effectiveBase == 0L) 2L else effectiveBase * 2L
            TerrletSpinEvaluation(
                reels = reels,
                payoutMultiplier = 2,
                payoutCoins = win,
                isJackpot = false,
                resultTitle = "${paired.emoji}${paired.emoji} PAIR WIN! +$$win",
            )
        }
        else -> {
            TerrletSpinEvaluation(
                reels = reels,
                payoutMultiplier = 0,
                payoutCoins = 0L,
                isJackpot = false,
                resultTitle = "NO MATCH — PULL AGAIN!",
            )
        }
    }
}

@Composable
fun TerrletWarzScreen(
    save: KrappySave,
    onSpinSettled: (wagerCoins: Long, payoutCoins: Long, isJackpot: Boolean) -> Unit,
    onTickSfx: () -> Unit = {},
    onWinSfx: () -> Unit = {},
    onJackpotSfx: () -> Unit = {},
    onMissSfx: () -> Unit = {},
    onShareWinNow: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val reels = remember {
        mutableStateListOf(TerrletSymbol.TOILET, TerrletSymbol.POOP, TerrletSymbol.PLUNGER)
    }
    var reel1Spinning by remember { mutableStateOf(false) }
    var reel2Spinning by remember { mutableStateOf(false) }
    var reel3Spinning by remember { mutableStateOf(false) }
    val isSpinning = reel1Spinning || reel2Spinning || reel3Spinning

    var selectedBet by remember { mutableLongStateOf(5L) }
    var lastWinCoins by remember { mutableLongStateOf(0L) }
    var lastWasJackpot by remember { mutableStateOf(false) }
    var statusHeadline by remember { mutableStateOf("PULL THE LEVER • 💩💩💩 = JACKPOT!") }
    var totalSpinsSession by remember { mutableIntStateOf(0) }
    var marqueePhase by remember { mutableIntStateOf(0) }

    // Blinking classic Vegas cabinet marquee bulbs
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(if (lastWasJackpot) 180L else 420L)
            marqueePhase = (marqueePhase + 1) % 4
        }
    }

    val betChoices = remember { listOf(1L, 5L, 10L, 25L, 50L) }
    val effectiveBet = when {
        save.coins <= 0L -> 0L
        selectedBet > save.coins -> betChoices.lastOrNull { it <= save.coins } ?: save.coins
        else -> selectedBet
    }

    val spinLeverScale by animateFloatAsState(
        targetValue = if (isSpinning) 0.94f else 1f,
        animationSpec = tween(140),
        label = "spin_btn_scale",
    )

    fun triggerSpin() {
        if (isSpinning) return
        val wagerNow = effectiveBet
        lastWasJackpot = false
        statusHeadline = if (wagerNow == 0L) "FREE DEMO SPIN ROLLING..." else "SPINNING FOR $$wagerNow..."

        scope.launch {
            val targets = listOf(
                rollWeightedTerrletSymbol(),
                rollWeightedTerrletSymbol(),
                rollWeightedTerrletSymbol(),
            )
            reel1Spinning = true
            reel2Spinning = true
            reel3Spinning = true

            val allSymbols = TerrletSymbol.entries
            for (step in 0 until 20) {
                delay(70L)
                if (reel1Spinning) reels[0] = allSymbols[(step + 0) % allSymbols.size]
                if (reel2Spinning) reels[1] = allSymbols[(step + 2) % allSymbols.size]
                if (reel3Spinning) reels[2] = allSymbols[(step + 4) % allSymbols.size]
                if (step % 2 == 0) onTickSfx()

                if (step == 8) {
                    reel1Spinning = false
                    reels[0] = targets[0]
                    onTickSfx()
                }
                if (step == 13) {
                    reel2Spinning = false
                    reels[1] = targets[1]
                    onTickSfx()
                }
                if (step == 19) {
                    reel3Spinning = false
                    reels[2] = targets[2]
                }
            }

            val eval = evaluateTerrletSpin(targets, wagerNow)
            lastWinCoins = eval.payoutCoins
            lastWasJackpot = eval.isJackpot
            statusHeadline = eval.resultTitle
            totalSpinsSession += 1

            when {
                eval.isJackpot -> onJackpotSfx()
                eval.payoutCoins > 0L -> onWinSfx()
                else -> onMissSfx()
            }
            onSpinSettled(wagerNow, eval.payoutCoins, eval.isJackpot)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .verticalScroll(rememberScrollState())
            .padding(6.dp)
            .testTag("terrlet_warz_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Classic Slot Cabinet Crown & Chaser Bulbs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF451A03), Color(0xFF291408), Color(0xFF14171F)),
                    ),
                )
                .border(
                    width = 2.dp,
                    color = if (lastWasJackpot) StreetAmber else Color(0xFFD97706),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Top blinking marquee bulbs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(9) { idx ->
                        val lit = (idx % 2 == marqueePhase % 2) || lastWasJackpot
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !lit -> Color(0xFF334155)
                                        idx % 3 == 0 -> NeonRed
                                        idx % 3 == 1 -> StreetAmber
                                        else -> RainCyan
                                    },
                                ),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = "Terrlet Warz Casino Machine",
                        tint = StreetAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "TERRLET WARZ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SilkscreenFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                        ),
                        color = StreetAmber,
                    )
                }

                Text(
                    text = "CLASSIC ALLEY SLOTS • VIRTUAL STREET BUCKS ONLY",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = AshGrey,
                )

                Surface(
                    color = if (lastWasJackpot) NeonRed else AsphaltBlack,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.5.dp, if (lastWasJackpot) ChalkWhite else StreetAmber),
                ) {
                    Text(
                        text = "💩 💩 💩 JACKPOT = 50x BET!",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (lastWasJackpot) ChalkWhite else StreetAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Bankroll, Bet, and Last Win HUD
        PixelPanel(borderColor = RainCyan) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("BANKROLL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = AshGrey)
                    Text(
                        text = "$${save.coins}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BodegaGreen,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("WAGER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = AshGrey)
                    Text(
                        text = if (effectiveBet == 0L) "FREE" else "$$effectiveBet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StreetAmber,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("LAST WIN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = AshGrey)
                    Text(
                        text = "+$$lastWinCoins",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (lastWinCoins > 0L) RainCyan else DimSlateColor,
                    )
                }
            }
        }

        // Classic 3-Reel Chrome Window
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A)),
                    ),
                )
                .border(
                    width = 3.dp,
                    color = if (lastWasJackpot) StreetAmber else Color(0xFF94A3B8),
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(12.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Payline header indicator
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = when {
                        lastWasJackpot -> StreetAmber
                        lastWinCoins > 0L -> BodegaGreen
                        isSpinning -> RainCyan
                        else -> ChalkWhite
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("terrlet_warz_status_text"),
                )

                // The 3 spinning reel drums
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    reels.forEachIndexed { idx, symbol ->
                        val spinningThis = when (idx) {
                            0 -> reel1Spinning
                            1 -> reel2Spinning
                            else -> reel3Spinning
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(112.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFFE2E8F0),
                                            Color(0xFFFFFFFF),
                                            Color(0xFFF8FAFC),
                                            Color(0xFFCBD5E1),
                                        ),
                                    ),
                                )
                                .border(
                                    width = 2.5.dp,
                                    color = when {
                                        spinningThis -> RainCyan
                                        lastWasJackpot -> NeonRed
                                        else -> Color(0xFF334155)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .testTag("terrlet_reel_$idx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = symbol.emoji,
                                    fontSize = 44.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = symbol.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = Color(0xFF1E293B),
                                )
                            }
                        }
                    }
                }

                // Bottom cabinet plaque + optional share on win
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SYMBOLS: 🚽 🪠 🧻 💩 🔧 • SPINS: $totalSpinsSession",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = ChalkWhite.copy(alpha = 0.78f),
                    )
                    if (lastWinCoins > 0L && onShareWinNow != null) {
                        Surface(
                            color = StreetAmber,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clickable {
                                    onShareWinNow(
                                        if (lastWasJackpot) {
                                            "Hit 💩💩💩 JACKPOT on Terrlet Warz for +$$lastWinCoins Street Bucks!"
                                        } else {
                                            "Won +$$lastWinCoins Street Bucks playing Terrlet Warz slots!"
                                        },
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Win", tint = AsphaltBlack, modifier = Modifier.size(13.dp))
                                Text("FLEX", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = AsphaltBlack)
                            }
                        }
                    }
                }
            }
        }

        // Bet Selector Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            betChoices.forEach { betAmt ->
                val enabled = save.coins >= betAmt
                val isSelected = effectiveBet == betAmt
                Surface(
                    color = if (isSelected) StreetAmber else SteelPanel,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.5.dp, if (isSelected) ChalkWhite else BorderPixel),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable(enabled = !isSpinning && enabled) {
                            selectedBet = betAmt
                        }
                        .testTag("terrlet_bet_$betAmt"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$$betAmt",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = when {
                                isSelected -> AsphaltBlack
                                enabled -> ChalkWhite
                                else -> AshGrey.copy(alpha = 0.4f)
                            },
                        )
                    }
                }
            }
        }

        // Big Chrome Pull-Lever / SPIN Button
        Button(
            onClick = { triggerSpin() },
            enabled = !isSpinning,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (lastWasJackpot) StreetAmber else NeonRed,
                contentColor = if (lastWasJackpot) AsphaltBlack else ChalkWhite,
                disabledContainerColor = ConcreteSurface,
                disabledContentColor = AshGrey,
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .scale(spinLeverScale)
                .testTag("terrlet_warz_spin_btn"),
        ) {
            Text(
                text = when {
                    isSpinning -> "REELS SPINNING..."
                    effectiveBet == 0L -> "PULL LEVER (FREE DEMO SPIN)"
                    else -> "PULL LEVER • SPIN ($$effectiveBet)"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SilkscreenFamily,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
        }

        // Classic Slot Paytable
        PixelPanel(borderColor = BorderPixel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "CLASSIC PAYTABLE (VIRTUAL STREET BUCKS)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = StreetAmber,
                )
                Spacer(modifier = Modifier.height(2.dp))
                PaytableRow("💩 💩 💩", "50x JACKPOT!", StreetAmber)
                PaytableRow("🚽 🚽 🚽", "20x ROYAL FLUSH", RainCyan)
                PaytableRow("🔧 🔧 🔧", "12x PIPE WRENCH", BodegaGreen)
                PaytableRow("🪠 🪠 🪠", "8x POWER PLUNGER", ChalkWhite)
                PaytableRow("🧻 🧻 🧻", "5x CHARMIN ROLL", ChalkWhite)
                PaytableRow("💩 💩 (+ANY)", "3x DOUBLE POOP", StreetAmber)
                PaytableRow("ANY 2 MATCH", "2x PAIR PAYOUT", AshGrey)
            }
        }
    }
}

@Composable
private fun PaytableRow(
    combo: String,
    reward: String,
    rewardColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ConcreteSurface.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = combo, style = MaterialTheme.typography.labelMedium, color = ChalkWhite)
        Text(
            text = reward,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = rewardColor,
        )
    }
}

private val DimSlateColor = Color(0xFF64748B)
