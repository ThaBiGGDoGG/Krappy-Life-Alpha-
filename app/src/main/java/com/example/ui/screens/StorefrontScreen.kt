package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GraffitiStickerCatalog
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.CrateEngine
import com.example.simulation.CrateTier
import com.example.simulation.InventoryEngine
import com.example.simulation.KarmaEngine
import com.example.simulation.StoreProduct
import com.example.simulation.StorefrontEngine
import com.example.simulation.ThemeOption
import com.example.ui.components.PixelConsumableObjectIcon
import com.example.ui.components.PixelPanel
import com.example.ui.components.crateMarketplaceItems
import com.example.ui.components.parseHexColor
import com.example.ui.components.rememberCrateSaleClockMs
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

@Composable
fun StorefrontScreen(
    save: KrappySave,
    catalog: List<ShopItem> = emptyList(),
    onPurchaseUpgrade: (String) -> Unit,
    onPurchaseTheme: (String) -> Unit,
    onPurchaseConsumable: (ShopItem) -> Unit = {},
    onUseConsumableFromInventory: (ShopItem) -> Unit = {},
    onPurchaseSticker: (String) -> Unit = {},
    onApplySticker: (String) -> Unit = {},
    onPurchaseCrateIap: (CrateTier) -> Unit = {},
    onPurchaseCrateCoins: (CrateTier) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember {
        mutableStateOf(if (catalog.isNotEmpty()) StoreTab.CRATES else StoreTab.UPGRADES)
    }

    val crateClockMs = rememberCrateSaleClockMs()
    val crateSaleWindow = remember(crateClockMs / 1000L) {
        CrateEngine.currentSaleWindow(crateClockMs)
    }

    val foodAndDrinkItems = remember(catalog) { catalog.filter { it.isFoodOrDrink } }
    val cleaningItems = remember(catalog) { catalog.filter { it.isCleaningSupply } }
    val fridgeTotal = remember(save.fridgeSlots) { InventoryEngine.totalItemCount(save.fridgeSlots) }
    val bagTotal = remember(save.backpackSlots) { InventoryEngine.totalItemCount(save.backpackSlots) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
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
                ) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = StreetAmber)
                    Column {
                        Text(
                            text = "SKID ROW STOREFRONT",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Kitchen, contentDescription = "Fridge Stock", tint = RainCyan, modifier = Modifier.size(12.dp))
                                Text("FRIDGE: $fridgeTotal", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = RainCyan)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Backpack, contentDescription = "Backpack Stock", tint = StreetAmber, modifier = Modifier.size(12.dp))
                                Text("BAG: $bagTotal", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = StreetAmber)
                            }
                        }
                    }
                }
                Text(
                    text = "CASH: $${save.coins}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BodegaGreen,
                )
            }
        }

        // Sub-tabs: Food & Drinks, Cleaning, Upgrades & Passes, Apartment Themes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StoreTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .background(
                            color = if (selected) StreetAmber else SteelPanel,
                            shape = RoundedCornerShape(6.dp),
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (selected) ChalkWhite else BorderPixel,
                            shape = RoundedCornerShape(6.dp),
                        )
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("store_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) AsphaltBlack else ChalkWhite,
                        maxLines = 1,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (selectedTab) {
                StoreTab.CRATES -> {
                    crateMarketplaceItems(
                        save = save,
                        saleWindow = crateSaleWindow,
                        onPurchaseCrateIap = onPurchaseCrateIap,
                        onPurchaseCrateCoins = onPurchaseCrateCoins,
                    )
                }
                StoreTab.FOOD_DRINKS -> {
                    item(key = "food_drinks_note") {
                        Text(
                            text = "FOOD & DRINKS AUTOMATICALLY STOCK YOUR MINI FRIDGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RainCyan,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                    items(foodAndDrinkItems, key = { it.id }) { item ->
                        val stockCount = InventoryEngine.countOf(save.fridgeSlots, item.id) +
                            InventoryEngine.countOf(save.backpackSlots, item.id)
                        StoreConsumableCard(
                            item = item,
                            save = save,
                            stockCount = stockCount,
                            destinationLabel = "-> MINI FRIDGE",
                            destinationColor = RainCyan,
                            onBuy = { onPurchaseConsumable(item) },
                            onUse = { onUseConsumableFromInventory(item) },
                        )
                    }
                }
                StoreTab.CLEANING -> {
                    item(key = "cleaning_note") {
                        Text(
                            text = "CLEANING SUPPLIES PACK INTO KRAPPY'S BACKPACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = BodegaGreen,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                    items(cleaningItems, key = { it.id }) { item ->
                        val stockCount = InventoryEngine.countOf(save.backpackSlots, item.id)
                        StoreConsumableCard(
                            item = item,
                            save = save,
                            stockCount = stockCount,
                            destinationLabel = "-> BACKPACK",
                            destinationColor = BodegaGreen,
                            onBuy = { onPurchaseConsumable(item) },
                            onUse = { onUseConsumableFromInventory(item) },
                        )
                    }
                }
                StoreTab.UPGRADES -> {
                    items(StorefrontEngine.PRODUCTS, key = { it.id }) { product ->
                        val isUnlocked = when (product.id) {
                            "upgrade_pro_scanner" -> save.proScannerUnlocked
                            "upgrade_auto_wash" -> save.autoWashUnlocked
                            "upgrade_unbreakable_gear" -> save.unbreakableGearUnlocked
                            "upgrade_big_cash_stash" -> save.bigCashStashUnlocked
                            "upgrade_unlimited_plays" -> save.unlimitedPlaysUnlocked
                            "pass_vip_ad_free" -> save.vipPassUnlocked
                            else -> false
                        }
                        StoreProductCard(
                            product = product,
                            isUnlocked = isUnlocked,
                            onBuy = { onPurchaseUpgrade(product.id) },
                        )
                    }
                }
                StoreTab.THEMES -> {
                    items(StorefrontEngine.APARTMENT_THEMES, key = { it.id }) { theme ->
                        val isOwned = save.unlockedApartmentThemes.contains(theme.id)
                        val isActive = save.activeApartmentTheme == theme.id
                        ThemeCard(
                            theme = theme,
                            isOwned = isOwned,
                            isActive = isActive,
                            playerCoins = save.coins,
                            onBuyOrSelect = { onPurchaseTheme(theme.id) },
                        )
                    }
                }
                StoreTab.STICKERS -> {
                    item(key = "stickers_note") {
                        Text(
                            text = "BUY COLLECTIBLE STICKERS FOR YOUR INVENTORY — APPLY ON TOP OF SPRAYED WALL TAGS!",
                            style = MaterialTheme.typography.labelSmall,
                            color = RainCyan,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                    items(GraffitiStickerCatalog.STICKERS, key = { it.id }) { sticker ->
                        val isOwned = save.ownedStickerIds.contains(sticker.id)
                        val isApplied = save.appliedStickerIds.contains(sticker.id)
                        val canAfford = save.coins >= sticker.cost
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrickDark),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, if (isApplied) BodegaGreen else if (isOwned) RainCyan else BorderPixel, RoundedCornerShape(8.dp)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(parseHexColor(sticker.primaryColorHex), RoundedCornerShape(8.dp))
                                        .border(2.dp, parseHexColor(sticker.trimHex), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = sticker.motif.take(3),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = parseHexColor(sticker.secondaryColorHex),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${sticker.name.uppercase()} • ${sticker.rarity}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChalkWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = sticker.description,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = AshGrey,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "+${sticker.streetCredBonus} CRED • +${sticker.comfortBonus} COMFORT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StreetAmber,
                                    )
                                }
                                when {
                                    isApplied -> Text("ON WALL", style = MaterialTheme.typography.labelSmall, color = BodegaGreen, fontWeight = FontWeight.ExtraBold)
                                    isOwned -> Button(
                                        onClick = { onApplySticker(sticker.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("APPLY", fontWeight = FontWeight.ExtraBold)
                                    }
                                    else -> Button(
                                        onClick = { onPurchaseSticker(sticker.id) },
                                        enabled = canAfford,
                                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("$${sticker.cost}", fontWeight = FontWeight.ExtraBold)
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

enum class StoreTab(val label: String) {
    CRATES("CRATES"),
    FOOD_DRINKS("FOOD & DRINKS"),
    CLEANING("CLEANING"),
    STICKERS("STICKERS"),
    UPGRADES("UPGRADES"),
    THEMES("THEMES"),
}

@Composable
private fun StoreConsumableCard(
    item: ShopItem,
    save: KrappySave,
    stockCount: Int,
    destinationLabel: String,
    destinationColor: androidx.compose.ui.graphics.Color,
    onBuy: () -> Unit,
    onUse: () -> Unit,
) {
    val karmaUnlocked = KarmaEngine.isItemUnlocked(save, item)
    val canAfford = save.coins >= item.price
    Card(
        colors = CardDefaults.cardColors(containerColor = BrickDark),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, if (stockCount > 0) destinationColor.copy(alpha = 0.7f) else BorderPixel, RoundedCornerShape(8.dp))
            .testTag("store_item_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelConsumableObjectIcon(
                itemId = item.id,
                primaryHex = item.primaryColorHex,
                secondaryHex = item.secondaryColorHex,
                modifier = Modifier
                    .size(48.dp)
                    .background(ConcreteSurface, RoundedCornerShape(6.dp))
                    .border(1.5.dp, destinationColor.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                    .padding(4.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.name.uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = destinationLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = destinationColor,
                        maxLines = 1,
                    )
                }
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = AshGrey,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val stats = buildList {
                    if (item.energyBonus > 0) add("+${item.energyBonus} ENERGY")
                    if (item.hungerBonus > 0) add("+${item.hungerBonus} HUNGER")
                    if (item.hygieneBonus > 0) add("+${item.hygieneBonus} HYGIENE")
                    if (item.moodBonus > 0) add("+${item.moodBonus} MOOD")
                    if (item.sleepBonus > 0) add("+${item.sleepBonus} SLEEP")
                }.joinToString(" • ")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (stats.isNotBlank()) {
                        Text(
                            text = stats,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = StreetAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (stockCount > 0) {
                        Text(
                            text = "OWNED: ${stockCount}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = BodegaGreen,
                            maxLines = 1,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Button(
                    onClick = onBuy,
                    enabled = karmaUnlocked && canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) NeonRed else AsphaltBlack,
                        contentColor = ChalkWhite,
                        disabledContainerColor = ConcreteSurface,
                        disabledContentColor = AshGrey,
                    ),
                    shape = RoundedCornerShape(5.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("store_buy_${item.id}"),
                ) {
                    Text(
                        text = "$${item.price}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (stockCount > 0) {
                    Button(
                        onClick = onUse,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BodegaGreen,
                            contentColor = AsphaltBlack,
                        ),
                        shape = RoundedCornerShape(5.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("store_use_${item.id}"),
                    ) {
                        Text(
                            text = when {
                                item.isCleaningSupply -> "USE"
                                item.isDrinkItem -> "DRINK"
                                else -> "EAT"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreProductCard(
    product: StoreProduct,
    isUnlocked: Boolean,
    onBuy: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BrickDark),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, if (isUnlocked) BodegaGreen else BorderPixel, RoundedCornerShape(8.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (product.id.contains("pro_scanner")) Icons.Default.Security else Icons.Default.Star,
                        contentDescription = null,
                        tint = if (isUnlocked) BodegaGreen else StreetAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = product.name.uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                    )
                }
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = ChalkWhite.copy(alpha = 0.8f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isUnlocked) {
                Surface(
                    color = BodegaGreen.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BodegaGreen),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BodegaGreen, modifier = Modifier.size(14.dp))
                        Text(text = "UNLOCKED", style = MaterialTheme.typography.labelSmall, color = BodegaGreen)
                    }
                }
            } else {
                Button(
                    onClick = onBuy,
                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = product.priceUsd,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: ThemeOption,
    isOwned: Boolean,
    isActive: Boolean,
    playerCoins: Long,
    onBuyOrSelect: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BrickDark),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, if (isActive) RainCyan else if (isOwned) BodegaGreen else BorderPixel, RoundedCornerShape(8.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = theme.name.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChalkWhite,
                )
                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = ChalkWhite.copy(alpha = 0.8f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            when {
                isActive -> {
                    Surface(
                        color = RainCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, RainCyan),
                    ) {
                        Text(text = "ACTIVE", style = MaterialTheme.typography.labelSmall, color = RainCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
                isOwned -> {
                    Button(
                        onClick = onBuyOrSelect,
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(text = "EQUIP", style = MaterialTheme.typography.labelSmall)
                    }
                }
                else -> {
                    Button(
                        onClick = onBuyOrSelect,
                        enabled = playerCoins >= theme.costCoins,
                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(text = "$${theme.costCoins}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
