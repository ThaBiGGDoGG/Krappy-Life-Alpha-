package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GraffitiCatalog
import com.example.model.GraffitiStickerCatalog
import com.example.model.GraffitiStickerDefinition
import com.example.model.GraffitiTagDefinition
import com.example.model.KrappySave
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.RainCyan
import com.example.ui.theme.StreetAmber

@Composable
fun GraffitiCustomizationDialog(
    save: KrappySave,
    onDismiss: () -> Unit,
    onSprayTag: (String) -> Unit,
    onBuySticker: (String) -> Unit = {},
    onApplySticker: (String) -> Unit = {},
) {
    // 0 = Sprayed Tags, 1 = Collectible Sticker Inventory & Wall Layering
    var activeTab by remember { mutableIntStateOf(0) }
    val sprayedTags = save.sprayedTagOnlyIds
    val ownedStickers = save.ownedStickerIds
    val appliedStickers = save.appliedStickerIds

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(2.dp, BorderPixel, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = AshGrey,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (activeTab == 0) Icons.Default.FormatPaint else Icons.Default.Layers,
                        contentDescription = "Graffiti Wall & Stickers",
                        tint = StreetAmber,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeTab == 0) "APARTMENT GRAFFITI WALL" else "STICKER INVENTORY",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_graffiti_dialog"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = ChalkWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Mode Tabs: Spray Tags vs Collectible Stickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeTab == 0) StreetAmber else Color(0xFF181B24))
                        .border(1.dp, if (activeTab == 0) ChalkWhite else BorderPixel, RoundedCornerShape(8.dp))
                        .clickable { activeTab = 0 }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("tab_graffiti_tags"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "SPRAY TAGS (${sprayedTags.size}/${GraffitiCatalog.TAGS.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (activeTab == 0) AsphaltBlack else ChalkWhite,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeTab == 1) RainCyan else Color(0xFF181B24))
                        .border(1.dp, if (activeTab == 1) ChalkWhite else BorderPixel, RoundedCornerShape(8.dp))
                        .clickable { activeTab = 1 }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("tab_graffiti_stickers"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "STICKERS (${appliedStickers.size}/${GraffitiStickerCatalog.STICKERS.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (activeTab == 1) AsphaltBlack else ChalkWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (activeTab == 0) {
                    "Spray pixel-art graffiti tags on your studio walls (+Cred & +Mood)!"
                } else {
                    "Collectible Vinyl Stickers slap permanently ON TOP of sprayed tags for a layered street-art aesthetic!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = ChalkWhite.copy(alpha = 0.85f),
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Street Cred: ${save.streetCred} CRED",
                    style = MaterialTheme.typography.labelMedium,
                    color = StreetAmber,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (activeTab == 0) {
                        "Cash: $${save.coins}"
                    } else {
                        "Owned: ${ownedStickers.size} • On Wall: ${appliedStickers.size}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = BodegaGreen,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activeTab == 0) {
                    items(GraffitiCatalog.TAGS, key = { it.id }) { tag ->
                        val isSprayed = sprayedTags.contains(tag.id)
                        val canAfford = save.coins >= tag.cost

                        GraffitiTagRow(
                            tag = tag,
                            isSprayed = isSprayed,
                            canAfford = canAfford,
                            onSpray = { onSprayTag(tag.id) },
                        )
                    }
                } else {
                    items(GraffitiStickerCatalog.STICKERS, key = { it.id }) { sticker ->
                        val isOwned = ownedStickers.contains(sticker.id)
                        val isApplied = appliedStickers.contains(sticker.id)
                        val canAfford = save.coins >= sticker.cost

                        GraffitiStickerRow(
                            sticker = sticker,
                            isOwned = isOwned,
                            isApplied = isApplied,
                            canAfford = canAfford,
                            onBuy = { onBuySticker(sticker.id) },
                            onApply = { onApplySticker(sticker.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraffitiTagRow(
    tag: GraffitiTagDefinition,
    isSprayed: Boolean,
    canAfford: Boolean,
    onSpray: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isSprayed) BodegaGreen else BorderPixel, RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF181B24),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(parseHexColor(tag.primaryColorHex), RoundedCornerShape(6.dp))
                        .border(1.dp, parseHexColor(tag.secondaryColorHex), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tag.symbolType.take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = ChalkWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column {
                    Text(
                        text = tag.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChalkWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "+${tag.streetCredBonus} CRED • +15 MOOD",
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }
            }

            if (isSprayed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Sprayed",
                        tint = BodegaGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "SPRAYED",
                        style = MaterialTheme.typography.labelMedium,
                        color = BodegaGreen,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Button(
                    onClick = onSpray,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StreetAmber,
                        disabledContainerColor = AshGrey,
                    ),
                    modifier = Modifier.testTag("spray_tag_${tag.id}"),
                ) {
                    Text(
                        text = "SPRAY ($${tag.cost})",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun GraffitiStickerRow(
    sticker: GraffitiStickerDefinition,
    isOwned: Boolean,
    isApplied: Boolean,
    canAfford: Boolean,
    onBuy: () -> Unit,
    onApply: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.5.dp,
                when {
                    isApplied -> BodegaGreen
                    isOwned -> RainCyan
                    else -> BorderPixel
                },
                RoundedCornerShape(8.dp),
            ),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF141822),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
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
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = sticker.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = sticker.rarity,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                            color = if (sticker.rarity == "LEGEND") StreetAmber else RainCyan,
                        )
                    }
                    Text(
                        text = "+${sticker.streetCredBonus} CRED • +${sticker.comfortBonus} COMFORT",
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            when {
                isApplied -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Applied on Wall",
                            tint = BodegaGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "ON WALL",
                            style = MaterialTheme.typography.labelSmall,
                            color = BodegaGreen,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                isOwned -> {
                    Button(
                        onClick = onApply,
                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("apply_sticker_${sticker.id}"),
                    ) {
                        Text(
                            text = "STICK ON WALL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onBuy,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StreetAmber,
                            disabledContainerColor = AshGrey,
                            contentColor = AsphaltBlack,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("buy_sticker_${sticker.id}"),
                    ) {
                        Text(
                            text = "BUY $${sticker.cost}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }
        }
    }
}
