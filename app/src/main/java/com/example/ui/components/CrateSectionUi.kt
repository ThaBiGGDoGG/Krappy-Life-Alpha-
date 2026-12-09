package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.simulation.CrateEngine
import com.example.simulation.CrateOpenOutcome
import com.example.simulation.CrateSaleWindow
import com.example.simulation.CrateTier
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
import kotlinx.coroutines.isActive

@Composable
fun rememberCrateSaleClockMs(): Long {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }
    return nowMs
}

fun LazyListScope.crateMarketplaceItems(
    save: KrappySave,
    saleWindow: CrateSaleWindow,
    onPurchaseCrateIap: (CrateTier) -> Unit,
    onPurchaseCrateCoins: (CrateTier) -> Unit,
) {
    item(key = "crates_sale_banner") {
        val saleTier = saleWindow.saleTier
        val saleAccent = parseHexColor(saleTier.accentHex, StreetAmber)
        val countdown = CrateEngine.formatCountdown(saleWindow.remainingMs)
        val origUsd = CrateEngine.formatUsdCents(saleTier.baseIapCents)
        val halfUsd = CrateEngine.formatUsdCents(saleWindow.effectiveIapCents(saleTier))
        val halfCoins = saleWindow.effectiveCoins(saleTier)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2D121E), Color(0xFF1A1826), Color(0xFF10151E)),
                    ),
                )
                .border(1.5.dp, saleAccent, RoundedCornerShape(10.dp))
                .padding(12.dp)
                .testTag("crate_half_off_banner"),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "4-Hour Crate Flash Sale",
                            tint = StreetAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "4-HR FLASH SALE • 1/2 OFF",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = StreetAmber,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonRed.copy(alpha = 0.25f))
                            .border(1.dp, NeonRed, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Sale Countdown",
                            tint = ChalkWhite,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = countdown,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SilkscreenFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ChalkWhite,
                        )
                    }
                }

                Text(
                    text = "${saleTier.label.uppercase()} — 50% OFF ($origUsd -> $halfUsd OR $$halfCoins)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = saleAccent,
                )
                Text(
                    text = "New random crate rotates to 50% OFF every 4 hours! Every crate drops random store loot + Street Bucks.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = AshGrey,
                )
            }
        }
    }

    items(CrateTier.entries.toList(), key = { it.id }) { tier ->
        CrateTierCard(
            tier = tier,
            save = save,
            saleWindow = saleWindow,
            onBuyIap = { onPurchaseCrateIap(tier) },
            onBuyCoins = { onPurchaseCrateCoins(tier) },
        )
    }
}

@Composable
fun CrateTierCard(
    tier: CrateTier,
    save: KrappySave,
    saleWindow: CrateSaleWindow,
    onBuyIap: () -> Unit,
    onBuyCoins: () -> Unit,
) {
    val accent = parseHexColor(tier.accentHex, StreetAmber)
    val isHalfOff = saleWindow.isHalfOff(tier)
    val baseUsd = CrateEngine.formatUsdCents(tier.baseIapCents)
    val effectiveUsd = CrateEngine.formatUsdCents(saleWindow.effectiveIapCents(tier))
    val effectiveCoins = saleWindow.effectiveCoins(tier)
    val canAffordCoins = save.coins >= effectiveCoins

    Card(
        colors = CardDefaults.cardColors(containerColor = BrickDark),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isHalfOff) 2.dp else 1.5.dp,
                color = if (isHalfOff) NeonRed else accent.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
            )
            .testTag("crate_card_${tier.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.5.dp, accent, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = tier.label,
                        tint = accent,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = tier.label.uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isHalfOff) {
                            Surface(
                                color = NeonRed,
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "1/2 OFF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                    color = ChalkWhite,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = tier.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = ChalkWhite.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${tier.itemCount} RANDOM DROPS • BONUS $${tier.bonusCashMin}–$${tier.bonusCashMax}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = StreetAmber,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onBuyIap,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isHalfOff) NeonRed else BodegaGreen,
                        contentColor = if (isHalfOff) ChalkWhite else AsphaltBlack,
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("crate_iap_buy_${tier.id}"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isHalfOff) {
                                Text(
                                    text = baseUsd,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDecoration = TextDecoration.LineThrough,
                                        fontSize = 10.sp,
                                    ),
                                    color = ChalkWhite.copy(alpha = 0.78f),
                                )
                            }
                            Text(
                                text = "IAP $effectiveUsd",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                        if (isHalfOff) {
                            Text(
                                text = "50% SALE ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                Button(
                    onClick = onBuyCoins,
                    enabled = canAffordCoins,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StreetAmber,
                        contentColor = AsphaltBlack,
                        disabledContainerColor = ConcreteSurface,
                        disabledContentColor = DimSlate,
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 48.dp)
                        .testTag("crate_coin_buy_${tier.id}"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isHalfOff) {
                                Text(
                                    text = "$${tier.baseCoins}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDecoration = TextDecoration.LineThrough,
                                        fontSize = 10.sp,
                                    ),
                                    color = AsphaltBlack.copy(alpha = 0.65f),
                                )
                            }
                            Text(
                                text = "$$effectiveCoins",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                        Text(
                            text = "STREET BUCKS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CrateOpenRevealDialog(
    outcome: CrateOpenOutcome,
    onDismiss: () -> Unit,
) {
    val accent = parseHexColor(outcome.tier.accentHex, StreetAmber)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrickDark,
        titleContentColor = ChalkWhite,
        textContentColor = ChalkWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Crate Loot Revealed",
                    tint = accent,
                )
                Column {
                    Text(
                        text = "${outcome.tier.label.uppercase()} UNBOXED!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                    )
                    if (outcome.wasHalfOffSale) {
                        Text(
                            text = "SCORED ON 4-HR 50% OFF SALE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonRed,
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                outcome.drops.forEach { drop ->
                    val dropColor = parseHexColor(drop.rarity.badgeHex, StreetAmber)
                    Surface(
                        color = ConcreteSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, dropColor.copy(alpha = 0.85f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            when (drop.item.category) {
                                ItemCategory.CONSUMABLE -> PixelConsumableObjectIcon(
                                    itemId = drop.item.id,
                                    primaryHex = drop.item.primaryColorHex,
                                    secondaryHex = drop.item.secondaryColorHex,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(AsphaltBlack, RoundedCornerShape(6.dp))
                                        .border(1.dp, dropColor, RoundedCornerShape(6.dp))
                                        .padding(3.dp),
                                )
                                ItemCategory.FURNITURE -> PixelFurnitureIcon(
                                    itemId = drop.item.id,
                                    primaryHex = drop.item.primaryColorHex,
                                    secondaryHex = drop.item.secondaryColorHex,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(AsphaltBlack, RoundedCornerShape(6.dp))
                                        .border(1.dp, dropColor, RoundedCornerShape(6.dp))
                                        .padding(3.dp),
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(parseHexColor(drop.item.primaryColorHex), RoundedCornerShape(6.dp))
                                        .border(1.5.dp, parseHexColor(drop.item.secondaryColorHex), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Checkroom,
                                        contentDescription = drop.item.name,
                                        tint = ChalkWhite,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = drop.item.name.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ChalkWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = drop.rarity.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = dropColor,
                                    )
                                    Text(
                                        text = "• ${drop.destinationLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = if (drop.isDuplicateConverted) StreetAmber else BodegaGreen,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = SteelPanel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BodegaGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CRATE CASH BONUS",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RainCyan,
                        )
                        Text(
                            text = "+$${outcome.bonusCoins + outcome.duplicateTotalCoins}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BodegaGreen,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AsphaltBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("crate_reveal_collect_btn"),
            ) {
                Text("COLLECT LOOT", fontWeight = FontWeight.ExtraBold)
            }
        },
    )
}
