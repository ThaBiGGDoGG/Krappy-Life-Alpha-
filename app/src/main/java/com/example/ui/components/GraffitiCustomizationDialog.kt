package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomGraffitiDesign
import com.example.model.CustomGraffitiPalette
import com.example.model.CustomGraffitiStore
import com.example.model.CustomGraffitiTemplates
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
    onSprayCustomTag: (CustomGraffitiDesign) -> Unit = { design -> onSprayTag(design.id) },
    onRemoveTag: (String) -> Unit = {},
    onClearWall: () -> Unit = {},
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CustomGraffitiStore.init(context)
    }

    // 0 = Classic Spray Tags, 1 = Custom Pixel Art Studio, 2 = Collectible Stickers
    var activeTab by remember { mutableIntStateOf(0) }
    var showStudioDialog by remember { mutableStateOf(false) }
    var editingDesign by remember { mutableStateOf<CustomGraffitiDesign?>(null) }

    val sprayedTags = save.sprayedTagOnlyIds
    val ownedStickers = save.ownedStickerIds
    val appliedStickers = save.appliedStickerIds
    val allCustomDesigns = remember(showStudioDialog) {
        CustomGraffitiStore.getAllDesigns()
    }

    if (showStudioDialog) {
        CustomGraffitiStudioDialog(
            save = save,
            initialDesign = editingDesign,
            onDismiss = {
                showStudioDialog = false
                editingDesign = null
            },
            onSprayCustomTag = { design ->
                showStudioDialog = false
                editingDesign = null
                onSprayCustomTag(design)
            },
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
            .border(2.dp, BorderPixel, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = AshGrey,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (activeTab) {
                            1 -> Icons.Default.Palette
                            2 -> Icons.Default.Layers
                            else -> Icons.Default.FormatPaint
                        },
                        contentDescription = "Graffiti Wall & Studio",
                        tint = StreetAmber,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (activeTab) {
                            1 -> "PIXEL GRAFFITI STUDIO"
                            2 -> "STICKER INVENTORY"
                            else -> "APARTMENT GRAFFITI WALL"
                        },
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

            // 3 Mode Tabs: Classic Tags | Custom Pixel Art | Stickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Tab 0: Classic Tags
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeTab == 0) StreetAmber else Color(0xFF181B24))
                        .border(1.dp, if (activeTab == 0) ChalkWhite else BorderPixel, RoundedCornerShape(8.dp))
                        .clickable { activeTab = 0 }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("tab_graffiti_tags"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "TAGS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (activeTab == 0) AsphaltBlack else ChalkWhite,
                    )
                }

                // Tab 1: Custom Pixel Art Studio
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeTab == 1) BodegaGreen else Color(0xFF181B24))
                        .border(1.dp, if (activeTab == 1) ChalkWhite else BorderPixel, RoundedCornerShape(8.dp))
                        .clickable { activeTab = 1 }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("tab_custom_graffiti"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            tint = if (activeTab == 1) AsphaltBlack else RainCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "CUSTOM PIXEL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (activeTab == 1) AsphaltBlack else ChalkWhite,
                        )
                    }
                }

                // Tab 2: Stickers
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeTab == 2) RainCyan else Color(0xFF181B24))
                        .border(1.dp, if (activeTab == 2) ChalkWhite else BorderPixel, RoundedCornerShape(8.dp))
                        .clickable { activeTab = 2 }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("tab_graffiti_stickers"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "STICKERS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (activeTab == 2) AsphaltBlack else ChalkWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (activeTab) {
                    1 -> "Draw custom 12x12 pixel art with aerosol spray paint on your apartment brick wall!"
                    2 -> "Collectible Vinyl Stickers slap permanently ON TOP of sprayed tags for a layered street-art aesthetic!"
                    else -> "Spray iconic DTLA underground graffiti tags on studio brick walls (+Cred & +Mood)!"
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
                    text = when (activeTab) {
                        2 -> "Owned: ${ownedStickers.size} • On Wall: ${appliedStickers.size}"
                        1 -> "Designs: ${allCustomDesigns.size} • Cash: $${save.coins}"
                        else -> "Cash: $${save.coins} • Wall Tags: ${sprayedTags.size}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = BodegaGreen,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action banners for Custom Studio
            if (activeTab == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            editingDesign = null
                            showStudioDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_pixel_studio"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "OPEN PIXEL STUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }

                    if (sprayedTags.isNotEmpty()) {
                        Button(
                            onClick = onClearWall,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2E1717),
                                contentColor = Color(0xFFFF5252),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("btn_buff_all_wall"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "BUFF WALL",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else if (activeTab == 0) {
                // Quick launch studio banner
                Button(
                    onClick = {
                        editingDesign = null
                        showStudioDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E2433),
                        contentColor = ChalkWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .border(1.dp, BorderPixel, RoundedCornerShape(8.dp))
                        .testTag("btn_quick_open_studio"),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = BodegaGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DRAW CUSTOM PIXEL ART DESIGN IN STUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (activeTab) {
                    0 -> {
                        items(GraffitiCatalog.TAGS, key = { it.id }) { tag ->
                            val isSprayed = sprayedTags.contains(tag.id)
                            val canAfford = save.coins >= tag.cost

                            GraffitiTagRow(
                                tag = tag,
                                isSprayed = isSprayed,
                                canAfford = canAfford,
                                onSpray = { onSprayTag(tag.id) },
                                onRemove = { onRemoveTag(tag.id) },
                            )
                        }
                    }
                    1 -> {
                        items(allCustomDesigns, key = { it.id }) { design ->
                            val isSprayed = sprayedTags.contains(design.id)
                            val canAfford = save.coins >= design.cost

                            CustomGraffitiRow(
                                design = design,
                                isSprayed = isSprayed,
                                canAfford = canAfford,
                                onSpray = { onSprayCustomTag(design) },
                                onEdit = {
                                    editingDesign = design
                                    showStudioDialog = true
                                },
                                onRemove = { onRemoveTag(design.id) },
                            )
                        }
                    }
                    else -> {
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
}

@Composable
private fun CustomGraffitiRow(
    design: CustomGraffitiDesign,
    isSprayed: Boolean,
    canAfford: Boolean,
    onSpray: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isSprayed) BodegaGreen else BorderPixel, RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF161924),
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
                // 12x12 Mini pixel art preview on simulated dark brick backing
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF231610))
                        .border(1.dp, BorderPixel, RoundedCornerShape(6.dp)),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val pxSize = size.width / 12f
                        for (y in 0 until 12) {
                            for (x in 0 until 12) {
                                val cIdx = design.getPixel(x, y)
                                if (cIdx > 0) {
                                    drawRect(
                                        color = CustomGraffitiPalette.getColor(cIdx),
                                        topLeft = Offset(x * pxSize, y * pxSize),
                                        size = Size(pxSize, pxSize),
                                    )
                                }
                            }
                        }
                    }
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = design.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "PIXEL",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                            color = RainCyan,
                        )
                    }
                    Text(
                        text = "+${design.streetCredBonus} CRED • +15 MOOD",
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Edit in Studio
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("edit_custom_tag_${design.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit in Studio",
                        tint = RainCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }

                if (isSprayed) {
                    Button(
                        onClick = onRemove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2A1515),
                            contentColor = Color(0xFFFF5252),
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("buff_tag_${design.id}"),
                    ) {
                        Text(
                            text = "BUFF OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                } else {
                    Button(
                        onClick = onSpray,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StreetAmber,
                            disabledContainerColor = AshGrey,
                            contentColor = AsphaltBlack,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("spray_custom_tag_${design.id}"),
                    ) {
                        Text(
                            text = "SPRAY ($${design.cost})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
    onRemove: () -> Unit = {},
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Sprayed",
                        tint = BodegaGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "ON WALL",
                        style = MaterialTheme.typography.labelMedium,
                        color = BodegaGreen,
                        fontWeight = FontWeight.Bold,
                    )
                    Button(
                        onClick = onRemove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2A1515),
                            contentColor = Color(0xFFFF5252),
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("buff_classic_tag_${tag.id}"),
                    ) {
                        Text(
                            text = "BUFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            } else {
                Button(
                    onClick = onSpray,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StreetAmber,
                        disabledContainerColor = AshGrey,
                        contentColor = AsphaltBlack,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("spray_tag_${tag.id}"),
                ) {
                    Text(
                        text = "SPRAY ($${tag.cost})",
                        style = MaterialTheme.typography.labelMedium,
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("apply_sticker_${sticker.id}"),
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("buy_sticker_${sticker.id}"),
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
