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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.audio.LaRadioStation
import com.example.audio.LocalSoundEffectManager
import com.example.model.GraffitiStickerCatalog
import com.example.model.GraffitiStickerDefinition
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.CrateEngine
import com.example.simulation.CrateTier
import com.example.simulation.DealCycleTier
import com.example.simulation.DealRewardPayload
import com.example.simulation.DealsEngine
import com.example.simulation.DiscountDealOffer
import com.example.simulation.InventoryEngine
import com.example.simulation.KarmaEngine
import com.example.simulation.StoreProduct
import com.example.simulation.StorefrontEngine
import com.example.simulation.ThemeOption
import com.example.ui.components.PixelConsumableObjectIcon
import com.example.ui.components.PixelFurnitureIcon
import com.example.ui.components.PixelPanel
import com.example.ui.components.crateMarketplaceItems
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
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
import kotlin.math.abs

private enum class ShopFilterMode {
    ALL,
    CRATES,
    DEALS,
    FOOD_DRINKS,
    CLEANING,
    STICKERS,
    CRED,
    LEDGER,
    CATEGORY,
    UPGRADES,
    THEMES,
}

@Composable
fun ShopScreen(
    save: KrappySave,
    catalog: List<ShopItem>,
    onPurchaseOrUse: (ShopItem) -> Unit,
    onEquip: (ShopItem) -> Unit,
    onPurchaseDeal: (DiscountDealOffer) -> Unit = {},
    onPurchaseUpgrade: (String) -> Unit = {},
    onPurchaseTheme: (String) -> Unit = {},
    onPurchaseSticker: (String) -> Unit = {},
    onApplySticker: (String) -> Unit = {},
    onPurchaseCrateIap: (CrateTier) -> Unit = {},
    onPurchaseCrateCoins: (CrateTier) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var filterMode by remember { mutableStateOf(ShopFilterMode.ALL) }
    var selectedCategory by remember { mutableStateOf<ItemCategory?>(null) }

    // Live 1-second timer for dynamic limited-time, daily, weekly & monthly offer countdowns
    var dealClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000L)
            dealClockMs = System.currentTimeMillis()
        }
    }

    val rotationBucket = dealClockMs / 5000L
    val activeDeals = remember(save, catalog, rotationBucket) {
        DealsEngine.getActiveDeals(save = save, catalog = catalog, nowMs = dealClockMs)
    }
    val flashSpotlight = remember(activeDeals) {
        activeDeals.firstOrNull { it.tier == DealCycleTier.LIMITED_TIME && !it.isClaimedInCycle }
            ?: activeDeals.firstOrNull { it.tier == DealCycleTier.LIMITED_TIME }
    }

    val crateSaleWindow = remember(dealClockMs / 1000L) {
        CrateEngine.currentSaleWindow(dealClockMs)
    }

    val filteredItems = remember(catalog, filterMode, selectedCategory) {
        when (filterMode) {
            ShopFilterMode.ALL -> catalog
            ShopFilterMode.FOOD_DRINKS -> catalog.filter { it.isFoodOrDrink }
            ShopFilterMode.CLEANING -> catalog.filter { it.isCleaningSupply }
            ShopFilterMode.CRED -> catalog.filter { it.requiredKarma > 0 }
            ShopFilterMode.CATEGORY -> selectedCategory?.let { cat -> catalog.filter { it.category == cat } } ?: catalog
            ShopFilterMode.CRATES, ShopFilterMode.DEALS, ShopFilterMode.LEDGER, ShopFilterMode.UPGRADES, ShopFilterMode.THEMES, ShopFilterMode.STICKERS -> emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Category Filter Chips + Limited Offers, Food & Drinks, Cleaning, Street Cred, Upgrades, Themes & Ledger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ShopFilterChip(
                label = "ALL",
                selected = filterMode == ShopFilterMode.ALL,
                onClick = {
                    filterMode = ShopFilterMode.ALL
                    selectedCategory = null
                },
                tag = "filter_all",
            )
            ShopFilterChip(
                label = "📦 CRATES",
                selected = filterMode == ShopFilterMode.CRATES,
                accentColor = NeonRed,
                onClick = {
                    filterMode = ShopFilterMode.CRATES
                    selectedCategory = null
                },
                tag = "filter_crates",
            )
            ShopFilterChip(
                label = "🔥 OFFERS",
                selected = filterMode == ShopFilterMode.DEALS,
                accentColor = StreetAmber,
                onClick = {
                    filterMode = ShopFilterMode.DEALS
                    selectedCategory = null
                },
                tag = "filter_deals",
            )
            ShopFilterChip(
                label = "FOOD & DRINKS",
                selected = filterMode == ShopFilterMode.FOOD_DRINKS,
                onClick = {
                    filterMode = ShopFilterMode.FOOD_DRINKS
                    selectedCategory = null
                },
                tag = "filter_food_drinks",
            )
            ShopFilterChip(
                label = "CLEANING",
                selected = filterMode == ShopFilterMode.CLEANING,
                onClick = {
                    filterMode = ShopFilterMode.CLEANING
                    selectedCategory = null
                },
                tag = "filter_cleaning",
            )
            ShopFilterChip(
                label = "STICKERS",
                selected = filterMode == ShopFilterMode.STICKERS,
                accentColor = RainCyan,
                onClick = {
                    filterMode = ShopFilterMode.STICKERS
                    selectedCategory = null
                },
                tag = "filter_stickers",
            )
            ShopFilterChip(
                label = "CRED★",
                selected = filterMode == ShopFilterMode.CRED,
                onClick = {
                    filterMode = ShopFilterMode.CRED
                    selectedCategory = null
                },
                tag = "filter_street_cred",
            )
            ShopFilterChip(
                label = "LEDGER 📊",
                selected = filterMode == ShopFilterMode.LEDGER,
                onClick = {
                    filterMode = ShopFilterMode.LEDGER
                    selectedCategory = null
                },
                tag = "filter_cash_ledger",
            )
            ItemCategory.entries.forEach { cat ->
                ShopFilterChip(
                    label = cat.label,
                    selected = filterMode == ShopFilterMode.CATEGORY && selectedCategory == cat,
                    onClick = {
                        filterMode = ShopFilterMode.CATEGORY
                        selectedCategory = cat
                    },
                    tag = "filter_${cat.name.lowercase()}",
                )
            }
            ShopFilterChip(
                label = "UPGRADES",
                selected = filterMode == ShopFilterMode.UPGRADES,
                onClick = {
                    filterMode = ShopFilterMode.UPGRADES
                    selectedCategory = null
                },
                tag = "filter_upgrades",
            )
            ShopFilterChip(
                label = "THEMES",
                selected = filterMode == ShopFilterMode.THEMES,
                onClick = {
                    filterMode = ShopFilterMode.THEMES
                    selectedCategory = null
                },
                tag = "filter_themes",
            )
        }

        // Items List, Limited Time Offers, or Ledger View
        when (filterMode) {
            ShopFilterMode.LEDGER -> CashLedgerView(save = save)

            ShopFilterMode.CRATES -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    crateMarketplaceItems(
                        save = save,
                        saleWindow = crateSaleWindow,
                        onPurchaseCrateIap = onPurchaseCrateIap,
                        onPurchaseCrateCoins = onPurchaseCrateCoins,
                    )
                }
            }

            ShopFilterMode.DEALS -> {
                DealsRotationView(
                    offers = activeDeals,
                    save = save,
                    nowMs = dealClockMs,
                    onClaimOffer = onPurchaseDeal,
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Dynamic Limited Time Offer Spotlight on ALL tab
                    if (filterMode == ShopFilterMode.ALL && flashSpotlight != null) {
                        item(key = "flash_deal_spotlight") {
                            LimitedOfferSpotlightBanner(
                                offer = flashSpotlight,
                                nowMs = dealClockMs,
                                save = save,
                                onClaim = { onPurchaseDeal(flashSpotlight) },
                                onViewAllDeals = { filterMode = ShopFilterMode.DEALS },
                            )
                        }
                    }

                    items(filteredItems, key = { it.id }) { item ->
                        ShopItemCard(
                            item = item,
                            save = save,
                            onPurchaseOrUse = { onPurchaseOrUse(item) },
                            onEquip = { onEquip(item) },
                        )
                    }
                    if (filterMode == ShopFilterMode.ALL || filterMode == ShopFilterMode.STICKERS) {
                        item(key = "header_store_stickers") {
                            Text(
                                text = "COLLECTIBLE GRAFFITI STICKERS (PERMANENT WALL LAYERS)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RainCyan,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(GraffitiStickerCatalog.STICKERS, key = { "shop_stk_${it.id}" }) { sticker ->
                            val isOwned = save.ownedStickerIds.contains(sticker.id)
                            val isApplied = save.appliedStickerIds.contains(sticker.id)
                            val canAfford = save.coins >= sticker.cost
                            PixelPanel(
                                borderColor = when {
                                    isApplied -> BodegaGreen
                                    isOwned -> RainCyan
                                    else -> BorderPixel
                                },
                                modifier = Modifier.fillMaxWidth().testTag("shop_sticker_${sticker.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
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
                                            text = "${sticker.name.uppercase()} [${sticker.rarity}]",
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
                    if (filterMode == ShopFilterMode.ALL || filterMode == ShopFilterMode.UPGRADES) {
                        item(key = "header_store_upgrades") {
                            Text(
                                text = "STORE UPGRADES & PASSES",
                                style = MaterialTheme.typography.labelSmall,
                                color = StreetAmber,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(StorefrontEngine.PRODUCTS, key = { it.id }) { product ->
                            ShopUpgradeCard(
                                product = product,
                                isUnlocked = isStoreProductUnlocked(save, product.id),
                                onBuy = { onPurchaseUpgrade(product.id) },
                            )
                        }
                    }
                    if (filterMode == ShopFilterMode.ALL || filterMode == ShopFilterMode.THEMES) {
                        item(key = "header_store_themes") {
                            Text(
                                text = "APARTMENT THEMES",
                                style = MaterialTheme.typography.labelSmall,
                                color = RainCyan,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(StorefrontEngine.APARTMENT_THEMES, key = { "theme_${it.id}" }) { theme ->
                            ShopThemeCard(
                                theme = theme,
                                isOwned = save.unlockedApartmentThemes.contains(theme.id),
                                isActive = save.activeApartmentTheme == theme.id,
                                playerCoins = save.coins,
                                onBuyOrSelect = { onPurchaseTheme(theme.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitedOfferSpotlightBanner(
    offer: DiscountDealOffer,
    nowMs: Long,
    save: KrappySave,
    onClaim: () -> Unit,
    onViewAllDeals: () -> Unit,
) {
    val countdown = DealsEngine.formatCountdown(offer.expiresAtEpochMs, nowMs)
    val canAfford = save.coins >= offer.discountedPrice
    val available = !offer.isClaimedInCycle && !offer.isAlreadyOwnedPermanent &&
        (offer.karmaRequirement <= 0 || save.karma >= offer.karmaRequirement)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF331015), Color(0xFF1F1622), Color(0xFF12161E)),
                ),
            )
            .border(1.5.dp, NeonRed, RoundedCornerShape(10.dp))
            .padding(12.dp)
            .testTag("limited_offer_spotlight"),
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
                        contentDescription = "Limited Time Flash Offer",
                        tint = StreetAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "LIMITED TIME OFFER • ${offer.discountPercent}% OFF",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StreetAmber,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(NeonRed.copy(alpha = 0.24f))
                        .border(1.dp, NeonRed, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = "Offer Countdown",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = offer.title.uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = offer.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = AshGrey,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "$${offer.originalPrice}",
                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = DimSlate,
                        )
                        Text(
                            text = "$${offer.discountedPrice}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BodegaGreen,
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Button(
                        onClick = onClaim,
                        enabled = available && canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonRed,
                            contentColor = ChalkWhite,
                            disabledContainerColor = AsphaltBlack,
                            disabledContentColor = DimSlate,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("spotlight_claim_btn"),
                    ) {
                        Text(
                            text = when {
                                offer.isClaimedInCycle -> "CLAIMED"
                                offer.isAlreadyOwnedPermanent -> "OWNED"
                                else -> "GET $${offer.discountedPrice}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(AsphaltBlack.copy(alpha = 0.65f))
                    .border(1.dp, StreetAmber.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onViewAllDeals)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "VIEW DAILY, WEEKLY & FLASH ROTATIONS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = RainCyan,
                )
                Text(
                    text = "OPEN OFFERS →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = StreetAmber,
                )
            }
        }
    }
}

@Composable
private fun DealsRotationView(
    offers: List<DiscountDealOffer>,
    save: KrappySave,
    nowMs: Long,
    onClaimOffer: (DiscountDealOffer) -> Unit,
) {
    val grouped = remember(offers) {
        DealCycleTier.entries.mapNotNull { tier ->
            val tierOffers = offers.filter { it.tier == tier }
            if (tierOffers.isEmpty()) null else tier to tierOffers
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("deals_rotation_list"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "deals_hero_header") {
            PixelPanel(borderColor = StreetAmber) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = "Rotating Offers",
                            tint = StreetAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "6TH ST LIMITED TIME OFFERS",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChalkWhite,
                            )
                            Text(
                                text = "Rotating flash, daily & weekly survival & cosmetic drops",
                                style = MaterialTheme.typography.labelSmall,
                                color = AshGrey,
                            )
                        }
                    }
                    Text(
                        text = "$${save.coins}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BodegaGreen,
                    )
                }
            }
        }

        grouped.forEach { (tier, tierOffers) ->
            val accent = parseHexColor(tier.accentColorHex, StreetAmber)
            val countdown = DealsEngine.formatCountdown(tierOffers.first().expiresAtEpochMs, nowMs)
            val subtitle = when (tier) {
                DealCycleTier.LIMITED_TIME -> "15-MIN FLASH CYCLE"
                DealCycleTier.DAILY -> "DAILY SURVIVAL & GEAR ROTATION"
                DealCycleTier.WEEKLY -> "WEEKLY COSMETIC & GEAR DROP"
                DealCycleTier.MONTHLY -> "MONTHLY VAULT STEALS"
            }

            item(key = "tier_header_${tier.name}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = AshGrey,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Cycle Countdown",
                            tint = accent,
                            modifier = Modifier.size(12.dp),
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
            }

            items(tierOffers, key = { it.claimToken }) { offer ->
                DealOfferCard(
                    offer = offer,
                    save = save,
                    accent = accent,
                    onClaim = { onClaimOffer(offer) },
                )
            }
        }
    }
}

@Composable
private fun DealOfferCard(
    offer: DiscountDealOffer,
    save: KrappySave,
    accent: Color,
    onClaim: () -> Unit,
) {
    val karmaOk = offer.karmaRequirement <= 0 || save.karma >= offer.karmaRequirement
    val canAfford = save.coins >= offer.discountedPrice
    val claimedOrOwned = offer.isClaimedInCycle || offer.isAlreadyOwnedPermanent
    val border = when {
        claimedOrOwned -> BodegaGreen.copy(alpha = 0.7f)
        !karmaOk -> DimSlate
        else -> accent
    }

    val payloadCategoryLabel = when (val payload = offer.payload) {
        is DealRewardPayload.LimitedFlashBundle -> "SURVIVAL + CRED BUNDLE"
        is DealRewardPayload.CatalogItem -> when {
            payload.item.isCleaningSupply -> "SURVIVAL • HYGIENE"
            payload.item.isFoodOrDrink -> "SURVIVAL • RATIONS"
            payload.item.category == ItemCategory.FURNITURE -> "APARTMENT GEAR"
            else -> "COSMETIC • ${payload.item.category.label}"
        }
    }

    PixelPanel(
        borderColor = border,
        modifier = Modifier.testTag("deal_card_${offer.offerId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val payload = offer.payload) {
                is DealRewardPayload.LimitedFlashBundle -> {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.5.dp, accent, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = offer.title,
                            tint = accent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                is DealRewardPayload.CatalogItem -> {
                    val item = payload.item
                    if (item.category == ItemCategory.FURNITURE) {
                        PixelFurnitureIcon(
                            itemId = item.id,
                            primaryHex = item.primaryColorHex,
                            secondaryHex = item.secondaryColorHex,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ConcreteSurface)
                                .border(1.5.dp, accent, RoundedCornerShape(8.dp))
                                .padding(4.dp),
                        )
                    } else if (item.category == ItemCategory.CONSUMABLE) {
                        PixelConsumableObjectIcon(
                            itemId = item.id,
                            primaryHex = item.primaryColorHex,
                            secondaryHex = item.secondaryColorHex,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ConcreteSurface)
                                .border(1.5.dp, accent, RoundedCornerShape(8.dp))
                                .padding(4.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(parseHexColor(item.primaryColorHex))
                                .border(1.5.dp, accent, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (!karmaOk) Icons.Default.Lock else Icons.Default.Checkroom,
                                contentDescription = item.name,
                                tint = if (!karmaOk) StreetAmber else ChalkWhite,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = offer.tier.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = AsphaltBlack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                    Text(
                        text = payloadCategoryLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = RainCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = offer.title.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = AshGrey,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "WAS $${offer.originalPrice}",
                        style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                        color = DimSlate,
                    )
                    Text(
                        text = "NOW $${offer.discountedPrice}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BodegaGreen,
                    )
                    Text(
                        text = "(SAVE $${(offer.originalPrice - offer.discountedPrice).coerceAtLeast(1)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = StreetAmber,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            when {
                offer.isClaimedInCycle -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BodegaGreen.copy(alpha = 0.2f))
                            .border(1.5.dp, BodegaGreen, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "CLAIMED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BodegaGreen,
                        )
                    }
                }
                offer.isAlreadyOwnedPermanent -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SteelPanel)
                            .border(1.5.dp, StreetAmber, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "OWNED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StreetAmber,
                        )
                    }
                }
                !karmaOk -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = AsphaltBlack,
                            disabledContentColor = StreetAmber,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, DimSlate, RoundedCornerShape(6.dp))
                            .testTag("locked_deal_${offer.offerId}"),
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Karma Locked", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${offer.karmaRequirement}★", style = MaterialTheme.typography.labelSmall)
                    }
                }
                else -> {
                    Button(
                        onClick = onClaim,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) accent else AsphaltBlack,
                            contentColor = if (canAfford) AsphaltBlack else DimSlate,
                            disabledContainerColor = AsphaltBlack,
                            disabledContentColor = DimSlate,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("buy_deal_${offer.offerId}"),
                    ) {
                        Text(
                            text = "$${offer.discountedPrice}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }
        }
    }
}

internal fun isStoreProductUnlocked(save: KrappySave, productId: String): Boolean = when (productId) {
    "upgrade_pro_scanner" -> save.proScannerUnlocked
    "upgrade_auto_wash" -> save.autoWashUnlocked
    "upgrade_unbreakable_gear" -> save.unbreakableGearUnlocked
    "upgrade_big_cash_stash" -> save.bigCashStashUnlocked
    "upgrade_unlimited_plays" -> save.unlimitedPlaysUnlocked
    "pass_vip_ad_free" -> save.vipPassUnlocked
    else -> false
}

@Composable
private fun CashLedgerView(save: KrappySave) {
    val net = save.totalEarned - save.totalSpent
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelPanel(borderColor = BodegaGreen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "PAWN DEPOT CASH LEDGER",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalkWhite,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("TOTAL EARNED", style = MaterialTheme.typography.labelSmall, color = AshGrey)
                        Text("+$${save.totalEarned}", style = MaterialTheme.typography.titleMedium, color = BodegaGreen)
                    }
                    Column {
                        Text("TOTAL SPENT", style = MaterialTheme.typography.labelSmall, color = AshGrey)
                        Text("-$${save.totalSpent}", style = MaterialTheme.typography.titleMedium, color = NeonRed)
                    }
                    Column {
                        Text("NET CASH", style = MaterialTheme.typography.labelSmall, color = AshGrey)
                        Text("$${net}", style = MaterialTheme.typography.titleMedium, color = if (net >= 0) RainCyan else NeonRed)
                    }
                }
            }
        }

        Text(
            text = "RECENT TRANSACTIONS",
            style = MaterialTheme.typography.labelSmall,
            color = StreetAmber,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (save.cashTransactions.isEmpty()) {
                item {
                    PixelPanel(borderColor = DimSlate) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No cash transactions recorded yet. Complete hustles or shop!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AshGrey,
                            )
                        }
                    }
                }
            } else {
                items(save.cashTransactions, key = { it.id }) { tx ->
                    val isPositive = tx.amount >= 0
                    PixelPanel(borderColor = if (isPositive) BodegaGreen.copy(alpha = 0.6f) else NeonRed.copy(alpha = 0.6f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title.uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChalkWhite,
                                )
                                Text(
                                    text = "CATEGORY: ${tx.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AshGrey,
                                )
                            }
                            Text(
                                text = if (isPositive) "+$${tx.amount}" else "-$${abs(tx.amount)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isPositive) BodegaGreen else NeonRed,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    accentColor: Color = NeonRed,
) {
    val shape = RoundedCornerShape(8.dp)
    val sfx = LocalSoundEffectManager.current
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) accentColor else ConcreteSurface)
            .border(1.5.dp, if (selected) ChalkWhite else BorderPixel, shape)
            .clickable {
                sfx?.playTabSwitch()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected && accentColor == StreetAmber) AsphaltBlack else if (selected) ChalkWhite else AshGrey,
        )
    }
}

@Composable
private fun ShopItemCard(
    item: ShopItem,
    save: KrappySave,
    onPurchaseOrUse: () -> Unit,
    onEquip: () -> Unit,
) {
    val isOwned = when (item.category) {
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
    val canAfford = save.coins >= item.price

    val borderColor = when {
        isEquipped -> BodegaGreen
        !isOwned && !karmaUnlocked -> DimSlate
        item.requiredKarma > 0 -> RainCyan
        else -> BorderPixel
    }

    PixelPanel(
        borderColor = borderColor,
        modifier = Modifier.testTag("shop_item_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val primary = parseHexColor(item.primaryColorHex)
            val secondary = parseHexColor(item.secondaryColorHex)
            val iconShape = RoundedCornerShape(6.dp)
            if (item.category == ItemCategory.FURNITURE && (isOwned || karmaUnlocked)) {
                PixelFurnitureIcon(
                    itemId = item.id,
                    primaryHex = item.primaryColorHex,
                    secondaryHex = item.secondaryColorHex,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(iconShape)
                        .background(ConcreteSurface)
                        .border(1.5.dp, secondary, iconShape)
                        .padding(4.dp),
                )
            } else if (item.category == ItemCategory.CONSUMABLE && karmaUnlocked) {
                PixelConsumableObjectIcon(
                    itemId = item.id,
                    primaryHex = item.primaryColorHex,
                    secondaryHex = item.secondaryColorHex,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(iconShape)
                        .background(ConcreteSurface)
                        .border(1.5.dp, if (item.isCleaningSupply) BodegaGreen else RainCyan, iconShape)
                        .padding(4.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(iconShape)
                        .background(primary)
                        .border(1.5.dp, secondary, iconShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = when {
                        !isOwned && !karmaUnlocked -> Icons.Default.Lock
                        item.category == ItemCategory.FURNITURE -> Icons.Default.Chair
                        item.isCleaningSupply -> Icons.Default.CleaningServices
                        item.category == ItemCategory.CONSUMABLE -> Icons.Default.Fastfood
                        item.category == ItemCategory.ACCESSORY -> Icons.Default.Star
                        else -> Icons.Default.Checkroom
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = item.name,
                        tint = if (!isOwned && !karmaUnlocked) StreetAmber else ChalkWhite,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (!isOwned && !karmaUnlocked) AshGrey else ChalkWhite,
                )
                if (item.category == ItemCategory.CONSUMABLE) {
                    val fridgeCnt = InventoryEngine.countOf(save.fridgeSlots, item.id)
                    val bagCnt = InventoryEngine.countOf(save.backpackSlots, item.id)
                    val destLabel = if (item.isCleaningSupply) {
                        "-> BACKPACK (IN BAG: ${bagCnt}x)"
                    } else {
                        "-> FRIDGE (IN FRIDGE: ${fridgeCnt}x${if (bagCnt > 0) " • BAG: ${bagCnt}x" else ""})"
                    }
                    Text(
                        text = destLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isCleaningSupply) BodegaGreen else RainCyan,
                    )
                }
                if (item.requiredKarma > 0) {
                    val tierName = item.streetCredTier.ifBlank { "STREET CRED" }
                    Text(
                        text = "$tierName • REQ ${item.requiredKarma} KARMA",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (karmaUnlocked) RainCyan else NeonRed,
                    )
                }
                if (item.id == "furn_boombox") {
                    Text(
                        text = "♪ LA RADIO TUNER (6 STATIONS)",
                        style = MaterialTheme.typography.labelSmall,
                        color = RainCyan,
                    )
                } else if (item.id in LaRadioStation.AUDIO_CAPABLE_ITEM_IDS) {
                    Text(
                        text = "♪ INTERACTIVE AUDIO FX",
                        style = MaterialTheme.typography.labelSmall,
                        color = BodegaGreen,
                    )
                }
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGrey,
                )
                val bonuses = buildList {
                    if (item.hungerBonus > 0) add("+${item.hungerBonus} HUNGER")
                    if (item.energyBonus > 0) add("+${item.energyBonus} ENERGY")
                    if (item.hygieneBonus > 0) add("+${item.hygieneBonus} HYGIENE")
                    if (item.sleepBonus > 0) add("+${item.sleepBonus} SLEEP")
                    if (item.moodBonus > 0) add("+${item.moodBonus} MOOD")
                    if (item.comfortBonus > 0) add("+${item.comfortBonus}% COMFORT")
                }.joinToString(" • ")
                if (bonuses.isNotBlank()) {
                    Text(
                        text = bonuses,
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            when {
                isEquipped -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BodegaGreen.copy(alpha = 0.2f))
                            .border(1.5.dp, BodegaGreen, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "OWNED",
                            style = MaterialTheme.typography.labelSmall,
                            color = BodegaGreen,
                        )
                    }
                }
                isOwned && item.category == ItemCategory.FURNITURE -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SteelPanel)
                            .border(1.5.dp, StreetAmber, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "IN APT",
                            style = MaterialTheme.typography.labelSmall,
                            color = StreetAmber,
                        )
                    }
                }
                isOwned -> {
                    Button(
                        onClick = onEquip,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SteelPanel,
                            contentColor = ChalkWhite,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("equip_${item.id}"),
                    ) {
                        Text("EQUIP", style = MaterialTheme.typography.labelSmall)
                    }
                }
                !karmaUnlocked -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = AsphaltBlack,
                            disabledContentColor = StreetAmber,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, DimSlate, RoundedCornerShape(6.dp))
                            .testTag("locked_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked by Karma",
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${save.karma}/${item.requiredKarma}★",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onPurchaseOrUse,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) NeonRed else AsphaltBlack,
                            contentColor = if (canAfford) ChalkWhite else DimSlate,
                            disabledContainerColor = AsphaltBlack,
                            disabledContentColor = DimSlate,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("buy_${item.id}"),
                    ) {
                        Text(
                            text = "$${item.price}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopUpgradeCard(
    product: StoreProduct,
    isUnlocked: Boolean,
    onBuy: () -> Unit,
) {
    PixelPanel(
        borderColor = if (isUnlocked) BodegaGreen else StreetAmber,
        modifier = Modifier.testTag("shop_item_${product.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ConcreteSurface)
                    .border(1.5.dp, if (isUnlocked) BodegaGreen else StreetAmber, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (product.id.contains("pro_scanner")) Icons.Default.Security else Icons.Default.Star,
                    contentDescription = product.name,
                    tint = if (isUnlocked) BodegaGreen else StreetAmber,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = product.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalkWhite,
                )
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGrey,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            if (isUnlocked) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(BodegaGreen.copy(alpha = 0.2f))
                        .border(1.5.dp, BodegaGreen, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = BodegaGreen,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = BodegaGreen,
                        )
                    }
                }
            } else {
                Button(
                    onClick = onBuy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BodegaGreen,
                        contentColor = AsphaltBlack,
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buy_${product.id}"),
                ) {
                    Text(
                        text = product.priceUsd,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopThemeCard(
    theme: ThemeOption,
    isOwned: Boolean,
    isActive: Boolean,
    playerCoins: Long,
    onBuyOrSelect: () -> Unit,
) {
    val swatch = parseHexColor(theme.primaryHex)
    PixelPanel(
        borderColor = when {
            isActive -> RainCyan
            isOwned -> BodegaGreen
            else -> BorderPixel
        },
        modifier = Modifier.testTag("shop_item_theme_${theme.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(swatch)
                    .border(1.5.dp, if (isActive) RainCyan else StreetAmber, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = theme.name,
                    tint = ChalkWhite,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = theme.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalkWhite,
                )
                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGrey,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            when {
                isActive -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(RainCyan.copy(alpha = 0.2f))
                            .border(1.5.dp, RainCyan, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RainCyan,
                        )
                    }
                }
                isOwned -> {
                    Button(
                        onClick = onBuyOrSelect,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SteelPanel,
                            contentColor = ChalkWhite,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("equip_theme_${theme.id}"),
                    ) {
                        Text("EQUIP", style = MaterialTheme.typography.labelSmall)
                    }
                }
                else -> {
                    val canAfford = playerCoins >= theme.costCoins
                    Button(
                        onClick = onBuyOrSelect,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) StreetAmber else AsphaltBlack,
                            contentColor = if (canAfford) AsphaltBlack else DimSlate,
                            disabledContainerColor = AsphaltBlack,
                            disabledContentColor = DimSlate,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("buy_theme_${theme.id}"),
                    ) {
                        Text("$${theme.costCoins}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
