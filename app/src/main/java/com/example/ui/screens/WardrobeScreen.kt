package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GraffitiCustomizationDialog
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.simulation.SurvivalEngine
import com.example.ui.components.PixelPanel
import com.example.ui.components.PixelProgressBar
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

@Composable
fun WardrobeScreen(
    save: KrappySave,
    catalog: List<ShopItem>,
    onEquip: (ShopItem) -> Unit,
    onRepair: (String) -> Unit,
    onRepairDoor: () -> Unit,
    onRepairWindow: () -> Unit,
    onSprayTag: (String) -> Unit = {},
    onBuySticker: (String) -> Unit = {},
    onApplySticker: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val itemMap = remember(catalog) { catalog.associateBy { it.id } }
    val ownedClothing = remember(save.ownedItemIds, catalog) {
        catalog.filter {
            it.category != ItemCategory.CONSUMABLE &&
                it.category != ItemCategory.FURNITURE &&
                save.ownedItemIds.contains(it.id)
        }
    }
    val ownedFurniture = remember(save.ownedFurnitureIds, catalog) {
        catalog.filter {
            it.category == ItemCategory.FURNITURE && save.ownedFurnitureIds.contains(it.id)
        }
    }

    val gearCategories = listOf(
        ItemCategory.HAT to save.equippedHatId,
        ItemCategory.SHIRT to save.equippedShirtId,
        ItemCategory.PANTS to save.equippedPantsId,
        ItemCategory.SHOES to save.equippedShoesId,
        ItemCategory.ACCESSORY to save.equippedAccessoryId,
    )

    var showGraffitiDialog by remember { mutableStateOf(false) }

    if (showGraffitiDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showGraffitiDialog = false }) {
            GraffitiCustomizationDialog(
                save = save,
                onDismiss = { showGraffitiDialog = false },
                onSprayTag = { tagId ->
                    onSprayTag(tagId)
                },
                onBuySticker = onBuySticker,
                onApplySticker = onApplySticker,
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "graffiti_wall_card") {
            PixelPanel(borderColor = StreetAmber) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "STREET CRED: ${save.streetCred} CRED",
                                style = MaterialTheme.typography.titleMedium,
                                color = StreetAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Tags: ${save.sprayedTagOnlyIds.size} • Wall Stickers: ${save.appliedStickerIds.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChalkWhite.copy(alpha = 0.8f),
                            )
                        }
                        Button(
                            onClick = { showGraffitiDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = StreetAmber),
                            modifier = Modifier.testTag("open_graffiti_wall_btn"),
                        ) {
                            Icon(Icons.Default.FormatPaint, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("GRAFFITI & STUDIO", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            PixelPanel(borderColor = StreetAmber) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Chair, contentDescription = null, tint = StreetAmber)
                        Text(
                            text = "APARTMENT COMFORT: ${save.comfortRating}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite,
                        )
                    }
                    PixelProgressBar(
                        label = "WEATHER & REST MITIGATION",
                        value = save.comfortRating.toDouble(),
                        barColor = StreetAmber,
                        icon = Icons.Default.Chair,
                        isWarningLow = false,
                    )
                    Text(
                        text = "Owned Furniture Items, Structure & Wear Repair:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AshGrey,
                    )
                }
            }
        }

        item(key = "structure_door") {
            StructureRepairCard(
                title = "APARTMENT DOOR",
                subtitle = "240 E 6TH ENTRY • SWAT BREACH DEFENSE",
                condition = save.doorCondition,
                coins = save.coins,
                cost = 20L,
                testTag = "repair_door_btn",
                onRepair = onRepairDoor,
            )
        }

        item(key = "structure_window") {
            StructureRepairCard(
                title = "STREET WINDOW",
                subtitle = "6TH ST GLASS • BLOCKS RAIN, SMOG & NOISE",
                condition = save.windowCondition,
                coins = save.coins,
                cost = 20L,
                testTag = "repair_window_btn",
                onRepair = onRepairWindow,
            )
        }

        // Furniture Wear & Repair List
        items(ownedFurniture, key = { it.id }) { furniture ->
            val condition = save.furnitureCondition[furniture.id] ?: 100.0
            val wearProfile = SurvivalEngine.furnitureWearProfile(furniture.id, furniture)
            val repairCost = SurvivalEngine.repairCostForFurniture(furniture.id, condition, furniture)
            val canAffordRepair = save.coins >= repairCost && condition < 99.0
            val condColor = when {
                condition > 70.0 -> BodegaGreen
                condition > 30.0 -> StreetAmber
                else -> NeonRed
            }

            PixelPanel(borderColor = condColor.copy(alpha = 0.7f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(parseHexColor(furniture.primaryColorHex))
                                    .border(1.5.dp, parseHexColor(furniture.secondaryColorHex)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chair,
                                    contentDescription = furniture.name,
                                    tint = ChalkWhite,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = furniture.name.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChalkWhite,
                                )
                                Text(
                                    text = "DURABILITY: ${condition.toInt()}% • ${wearProfile.tierLabel} (${wearProfile.wearSpeedLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = condColor,
                                )
                            }
                        }

                        Button(
                            onClick = { onRepair(furniture.id) },
                            enabled = canAffordRepair && condition < 99.0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (condition >= 99.0) ConcreteSurface else SteelPanel,
                                contentColor = if (condition >= 99.0) AshGrey else ChalkWhite,
                                disabledContainerColor = ConcreteSurface,
                                disabledContentColor = AshGrey,
                            ),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("repair_furniture_${furniture.id}"),
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (condition >= 99.0) "PRISTINE" else "REPAIR ($$repairCost)",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }

                    PixelProgressBar(
                        label = "CONDITION",
                        value = condition,
                        barColor = condColor,
                        icon = Icons.Default.Build,
                        isWarningLow = condition < 30.0,
                    )
                }
            }
        }

        items(gearCategories, key = { it.first.name }) { (category, equippedId) ->
            val itemsInCat = ownedClothing.filter { it.category == category }
            val equippedItem = itemMap[equippedId]

            PixelPanel {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                                imageVector = Icons.Default.Checkroom,
                                contentDescription = null,
                                tint = NeonRed,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChalkWhite,
                            )
                        }
                        Text(
                            text = equippedItem?.name ?: "None",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BodegaGreen,
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(itemsInCat, key = { it.id }) { gear ->
                            val selected = gear.id == equippedId
                            Column(
                                modifier = Modifier
                                    .width(150.dp)
                                    .background(if (selected) BodegaGreen.copy(alpha = 0.2f) else ConcreteSurface)
                                    .border(
                                        1.5.dp,
                                        if (selected) BodegaGreen else BorderPixel,
                                    )
                                    .clickable { onEquip(gear) }
                                    .padding(8.dp)
                                    .testTag("wardrobe_item_${gear.id}"),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(parseHexColor(gear.primaryColorHex))
                                            .border(1.dp, parseHexColor(gear.secondaryColorHex)),
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Equipped",
                                            tint = BodegaGreen,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = gear.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChalkWhite,
                                    maxLines = 1,
                                )
                                Text(
                                    text = buildString {
                                        if (gear.moodBonus > 0) append("+${gear.moodBonus}% MOOD ")
                                        if (gear.energyBonus > 0) append("+${gear.energyBonus}% EN")
                                        if (gear.moodBonus == 0 && gear.energyBonus == 0) append("STYLE")
                                    }.trim(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = StreetAmber,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StructureRepairCard(
    title: String,
    subtitle: String,
    condition: Double,
    coins: Long,
    cost: Long,
    testTag: String,
    onRepair: () -> Unit,
) {
    val canAffordRepair = coins >= cost && condition < 99.0
    val condColor = when {
        condition > 70.0 -> BodegaGreen
        condition > 30.0 -> StreetAmber
        else -> NeonRed
    }

    PixelPanel(borderColor = condColor.copy(alpha = 0.8f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkWhite,
                    )
                    Text(
                        text = "$subtitle • ${condition.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = condColor,
                    )
                }

                Button(
                    onClick = onRepair,
                    enabled = canAffordRepair,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (condition >= 99.0) ConcreteSurface else NeonRed,
                        contentColor = if (condition >= 99.0) AshGrey else ChalkWhite,
                        disabledContainerColor = ConcreteSurface,
                        disabledContentColor = AshGrey,
                    ),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag),
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (condition >= 99.0) "INTACT" else "REPAIR ($$cost)",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            PixelProgressBar(
                label = "INTEGRITY",
                value = condition,
                barColor = condColor,
                icon = Icons.Default.Build,
                isWarningLow = condition < 45.0,
            )
        }
    }
}
