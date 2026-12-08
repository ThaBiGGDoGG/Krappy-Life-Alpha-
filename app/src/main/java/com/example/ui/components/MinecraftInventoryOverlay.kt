package com.example.ui.components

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.InventorySlot
import com.example.model.ShopItem
import com.example.simulation.InventoryContainer
import com.example.simulation.InventoryEngine
import com.example.simulation.MinecraftCursorState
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

private enum class MinecraftClickAction(val label: String) {
    MOVE("MOVE"),
    SPLIT_HALF("SPLIT ½"),
    PLACE_ONE("PLACE 1"),
    QUICK_SHIFT("QUICK ⇅"),
}

private data class SelectedSlotRef(
    val container: InventoryContainer,
    val index: Int,
)

/**
 * Minecraft-inspired 18-slot Chest (Mini Fridge) & Backpack Inventory system.
 * Supports picking up stacks onto a cursor, half-splitting, single-item placement,
 * stack merging up to 64, swapping, shift-transferring between Fridge and Backpack,
 * eating/using items directly, dropping physical food/drink objects into the apartment,
 * or sending Krappy to walk to the Fridge.
 */
@Composable
fun MinecraftInventoryDialog(
    initialMode: InventoryContainer,
    fridgeSlots: List<InventorySlot>,
    backpackSlots: List<InventorySlot>,
    catalog: List<ShopItem>,
    hasMiniFridge: Boolean,
    onUpdateSlots: (newFridge: List<InventorySlot>, newBackpack: List<InventorySlot>) -> Unit,
    onConsumeItem: (container: InventoryContainer, slotIndex: Int) -> Unit,
    onDropItemInRoom: (container: InventoryContainer, slotIndex: Int) -> Unit,
    onSendKrappyToFridge: () -> Unit,
    onOpenStore: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        MinecraftInventoryContent(
            initialMode = initialMode,
            fridgeSlots = fridgeSlots,
            backpackSlots = backpackSlots,
            catalog = catalog,
            hasMiniFridge = hasMiniFridge,
            onUpdateSlots = onUpdateSlots,
            onConsumeItem = onConsumeItem,
            onDropItemInRoom = onDropItemInRoom,
            onSendKrappyToFridge = onSendKrappyToFridge,
            onOpenStore = onOpenStore,
            onClose = onDismiss,
            showHeaderClose = true,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.95f)
                .background(Color(0xFF1F222A), shape = RoundedCornerShape(8.dp))
                .border(2.dp, Color(0xFF545A68), shape = RoundedCornerShape(8.dp))
                .padding(12.dp),
        )
    }
}

@Composable
fun MinecraftInventoryContent(
    initialMode: InventoryContainer,
    fridgeSlots: List<InventorySlot>,
    backpackSlots: List<InventorySlot>,
    catalog: List<ShopItem>,
    hasMiniFridge: Boolean,
    onUpdateSlots: (newFridge: List<InventorySlot>, newBackpack: List<InventorySlot>) -> Unit,
    onConsumeItem: (container: InventoryContainer, slotIndex: Int) -> Unit,
    onDropItemInRoom: (container: InventoryContainer, slotIndex: Int) -> Unit,
    onSendKrappyToFridge: () -> Unit,
    onOpenStore: () -> Unit,
    onClose: () -> Unit,
    showHeaderClose: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val catalogById = remember(catalog) { catalog.associateBy { it.id } }

    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var localFridge by remember {
        mutableStateOf(InventoryEngine.normalizeSlots(fridgeSlots, InventoryEngine.FRIDGE_CAPACITY))
    }
    var localBackpack by remember {
        mutableStateOf(InventoryEngine.normalizeSlots(backpackSlots, InventoryEngine.BACKPACK_CAPACITY))
    }
    var cursor by remember { mutableStateOf(MinecraftCursorState()) }
    var clickAction by remember { mutableStateOf(MinecraftClickAction.MOVE) }
    var selectedRef by remember { mutableStateOf<SelectedSlotRef?>(null) }

    LaunchedEffect(fridgeSlots, backpackSlots) {
        if (cursor.isEmpty) {
            localFridge = InventoryEngine.normalizeSlots(fridgeSlots, InventoryEngine.FRIDGE_CAPACITY)
            localBackpack = InventoryEngine.normalizeSlots(backpackSlots, InventoryEngine.BACKPACK_CAPACITY)
        }
    }

    val safeClose: () -> Unit = {
        if (!cursor.isEmpty) {
            val dest = cursor.sourceContainer ?: InventoryContainer.BACKPACK
            val held = cursor.slot
            if (dest == InventoryContainer.FRIDGE) {
                val res = InventoryEngine.addItem(localFridge, InventoryEngine.FRIDGE_CAPACITY, held.itemId, held.count)
                localFridge = res.slots
                if (res.overflow > 0) {
                    val bagRes = InventoryEngine.addItem(localBackpack, InventoryEngine.BACKPACK_CAPACITY, held.itemId, res.overflow)
                    localBackpack = bagRes.slots
                }
            } else {
                val res = InventoryEngine.addItem(localBackpack, InventoryEngine.BACKPACK_CAPACITY, held.itemId, held.count)
                localBackpack = res.slots
            }
            cursor = MinecraftCursorState()
            onUpdateSlots(localFridge, localBackpack)
        }
        onClose()
    }

    val handleSlotTap: (InventoryContainer, Int) -> Unit = { container, index ->
        when (clickAction) {
            MinecraftClickAction.QUICK_SHIFT -> {
                if (container == InventoryContainer.FRIDGE) {
                    val (nextFridge, nextBag) = InventoryEngine.shiftTransfer(
                        source = localFridge,
                        sourceCapacity = InventoryEngine.FRIDGE_CAPACITY,
                        target = localBackpack,
                        targetCapacity = InventoryEngine.BACKPACK_CAPACITY,
                        index = index,
                    )
                    localFridge = nextFridge
                    localBackpack = nextBag
                } else {
                    val (nextBag, nextFridge) = InventoryEngine.shiftTransfer(
                        source = localBackpack,
                        sourceCapacity = InventoryEngine.BACKPACK_CAPACITY,
                        target = localFridge,
                        targetCapacity = InventoryEngine.FRIDGE_CAPACITY,
                        index = index,
                        canPlaceInTarget = { id ->
                            val item = catalogById[id]
                            item == null || item.isFoodOrDrink
                        },
                    )
                    localBackpack = nextBag
                    localFridge = nextFridge
                }
                selectedRef = null
                onUpdateSlots(localFridge, localBackpack)
            }

            else -> {
                val halfSplit = clickAction == MinecraftClickAction.SPLIT_HALF
                val singlePlace = clickAction == MinecraftClickAction.PLACE_ONE ||
                    (clickAction == MinecraftClickAction.SPLIT_HALF && !cursor.isEmpty)
                val prevCursorEmpty = cursor.isEmpty

                if (container == InventoryContainer.FRIDGE) {
                    val result = InventoryEngine.clickSlot(
                        slots = localFridge,
                        capacity = InventoryEngine.FRIDGE_CAPACITY,
                        index = index,
                        cursor = cursor,
                        container = InventoryContainer.FRIDGE,
                        halfSplit = halfSplit,
                        singlePlace = singlePlace,
                        canPlaceItem = { id ->
                            val item = catalogById[id]
                            item == null || item.isFoodOrDrink
                        },
                    )
                    localFridge = result.slots
                    cursor = result.cursor
                } else {
                    val result = InventoryEngine.clickSlot(
                        slots = localBackpack,
                        capacity = InventoryEngine.BACKPACK_CAPACITY,
                        index = index,
                        cursor = cursor,
                        container = InventoryContainer.BACKPACK,
                        halfSplit = halfSplit,
                        singlePlace = singlePlace,
                    )
                    localBackpack = result.slots
                    cursor = result.cursor
                }

                // Track selected slot for inspect/consume/drop actions
                val tappedNow = if (container == InventoryContainer.FRIDGE) localFridge[index] else localBackpack[index]
                selectedRef = if (!tappedNow.isEmpty) {
                    SelectedSlotRef(container, index)
                } else if (prevCursorEmpty && !cursor.isEmpty) {
                    SelectedSlotRef(container, index)
                } else {
                    null
                }

                onUpdateSlots(localFridge, localBackpack)
            }
        }
    }

    val fridgeTotal = InventoryEngine.totalItemCount(localFridge)
    val bagTotal = InventoryEngine.totalItemCount(localBackpack)

    val inspectedSlot: InventorySlot? = when {
        !cursor.isEmpty -> cursor.slot
        selectedRef != null -> {
            val ref = selectedRef!!
            val list = if (ref.container == InventoryContainer.FRIDGE) localFridge else localBackpack
            list.getOrNull(ref.index)?.takeIf { !it.isEmpty }
        }
        else -> null
    }
    val inspectedItem = inspectedSlot?.let { catalogById[it.itemId] }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("minecraft_inventory_dialog"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top bar with mode tabs (Fridge Chest vs Backpack) & Optional Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InventoryModeTabButton(
                    label = "FRIDGE ($fridgeTotal)",
                    icon = Icons.Default.Kitchen,
                    selected = activeMode == InventoryContainer.FRIDGE,
                    accent = RainCyan,
                    tag = "mc_tab_fridge",
                    onClick = { activeMode = InventoryContainer.FRIDGE },
                    modifier = Modifier.weight(1f),
                )
                InventoryModeTabButton(
                    label = "BACKPACK ($bagTotal)",
                    icon = Icons.Default.Backpack,
                    selected = activeMode == InventoryContainer.BACKPACK,
                    accent = StreetAmber,
                    tag = "mc_tab_backpack",
                    onClick = { activeMode = InventoryContainer.BACKPACK },
                    modifier = Modifier.weight(1f),
                )
            }
            if (showHeaderClose) {
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = safeClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mc_inv_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Inventory",
                        tint = ChalkWhite,
                    )
                }
            }
        }

            // Minecraft click action mode bar (Move, Split 1/2, Place 1, Shift-Transfer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MinecraftClickAction.entries.forEach { mode ->
                    val selected = clickAction == mode
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .background(
                                color = if (selected) StreetAmber else AsphaltBlack,
                                shape = RoundedCornerShape(4.dp),
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ChalkWhite else BorderPixel,
                                shape = RoundedCornerShape(4.dp),
                            )
                            .clickable { clickAction = mode }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (selected) AsphaltBlack else ChalkWhite,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Held Cursor banner (visible whenever an item stack is picked up)
            if (!cursor.isEmpty) {
                val held = cursor.slot
                val heldInfo = catalogById[held.itemId]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF171024), RoundedCornerShape(4.dp))
                        .border(2.dp, Color(0xFF7B4DFF), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("mc_cursor_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PixelConsumableObjectIcon(
                        itemId = held.itemId,
                        primaryHex = heldInfo?.primaryColorHex ?: "#FF9800",
                        secondaryHex = heldInfo?.secondaryColorHex ?: "#D32F2F",
                        modifier = Modifier.size(30.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HOLDING: ${(heldInfo?.name ?: held.itemId).uppercase()} x${held.count}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Tap any slot to place, merge, or swap",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = RainCyan,
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = {
                            val dest = cursor.sourceContainer ?: InventoryContainer.BACKPACK
                            if (dest == InventoryContainer.FRIDGE) {
                                val res = InventoryEngine.addItem(localFridge, InventoryEngine.FRIDGE_CAPACITY, held.itemId, held.count)
                                localFridge = res.slots
                                if (res.overflow > 0) {
                                    val bRes = InventoryEngine.addItem(localBackpack, InventoryEngine.BACKPACK_CAPACITY, held.itemId, res.overflow)
                                    localBackpack = bRes.slots
                                }
                            } else {
                                val res = InventoryEngine.addItem(localBackpack, InventoryEngine.BACKPACK_CAPACITY, held.itemId, held.count)
                                localBackpack = res.slots
                            }
                            cursor = MinecraftCursorState()
                            onUpdateSlots(localFridge, localBackpack)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("PUT BACK", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Chest Pane: MINI FRIDGE (shown in Fridge mode, or collapsed banner in Backpack mode)
            if (activeMode == InventoryContainer.FRIDGE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF282D38), RoundedCornerShape(4.dp))
                        .border(2.dp, RainCyan.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (hasMiniFridge) {
                                "MINI FRIDGE CHEST ($fridgeTotal ITEMS)"
                            } else {
                                "MINI FRIDGE (PACKED IN BOX)"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = RainCyan,
                        )
                        Text(
                            text = "FOOD & DRINKS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = AshGrey,
                        )
                    }
                    MinecraftSlotGrid(
                        slots = localFridge,
                        container = InventoryContainer.FRIDGE,
                        catalogById = catalogById,
                        selectedRef = selectedRef,
                        highlightHotbarRow = false,
                        onSlotTap = { idx -> handleSlotTap(InventoryContainer.FRIDGE, idx) },
                    )
                }
            }

            // Player Inventory Pane: BACKPACK (18 slots, top row = 6-slot Hotbar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B2824), RoundedCornerShape(4.dp))
                    .border(2.dp, StreetAmber.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "KRAPPY BACKPACK ($bagTotal ITEMS)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StreetAmber,
                    )
                    Text(
                        text = "ROW 1: HOTBAR • FOOD & CLEANING",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AshGrey,
                    )
                }
                MinecraftSlotGrid(
                    slots = localBackpack,
                    container = InventoryContainer.BACKPACK,
                    catalogById = catalogById,
                    selectedRef = selectedRef,
                    highlightHotbarRow = true,
                    onSlotTap = { idx -> handleSlotTap(InventoryContainer.BACKPACK, idx) },
                )
            }

            // Minecraft-style dark purple/obsidian tooltip + quick Use/Drop/Transfer actions
            if (inspectedSlot != null) {
                val itemName = inspectedItem?.name ?: inspectedSlot.itemId
                val typeTag = when {
                    inspectedItem?.isCleaningSupply == true -> "CLEANING SUPPLY"
                    inspectedItem?.isDrinkItem == true -> "COLD DRINK"
                    else -> "FOOD"
                }
                val statsLine = if (inspectedItem != null) {
                    buildList {
                        if (inspectedItem.energyBonus > 0) add("+${inspectedItem.energyBonus} ENERGY")
                        if (inspectedItem.hungerBonus > 0) add("+${inspectedItem.hungerBonus} HUNGER")
                        if (inspectedItem.hygieneBonus > 0) add("+${inspectedItem.hygieneBonus} HYGIENE")
                        if (inspectedItem.moodBonus > 0) add("+${inspectedItem.moodBonus} MOOD")
                        if (inspectedItem.sleepBonus > 0) add("+${inspectedItem.sleepBonus} SLEEP")
                    }.joinToString(" • ").ifBlank { inspectedItem.description }
                } else {
                    "Stack x${inspectedSlot.count}"
                }
                val sel = selectedRef
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF10071C), RoundedCornerShape(4.dp))
                        .border(2.dp, Color(0xFF5D28C7), RoundedCornerShape(4.dp))
                        .padding(10.dp)
                        .testTag("mc_tooltip_panel"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelConsumableObjectIcon(
                            itemId = inspectedSlot.itemId,
                            primaryHex = inspectedItem?.primaryColorHex ?: "#FF9800",
                            secondaryHex = inspectedItem?.secondaryColorHex ?: "#D32F2F",
                            modifier = Modifier.size(34.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${itemName.uppercase()} (x${inspectedSlot.count})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$typeTag • $statsLine",
                                style = MaterialTheme.typography.labelSmall,
                                color = RainCyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (cursor.isEmpty && sel != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val eatLabel = when {
                                inspectedItem?.isCleaningSupply == true -> "USE / CLEAN"
                                inspectedItem?.isDrinkItem == true -> "DRINK"
                                else -> "EAT"
                            }
                            Button(
                                onClick = {
                                    onConsumeItem(sel.container, sel.index)
                                    selectedRef = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BodegaGreen,
                                    contentColor = AsphaltBlack,
                                ),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("mc_consume_btn"),
                            ) {
                                Text(eatLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold))
                            }

                            if (inspectedItem?.isFoodOrDrink != false) {
                                Button(
                                    onClick = {
                                        onDropItemInRoom(sel.container, sel.index)
                                        selectedRef = null
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StreetAmber,
                                        contentColor = AsphaltBlack,
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("mc_drop_room_btn"),
                                ) {
                                    Text("DROP IN ROOM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }

                            val transferAllowed = sel.container == InventoryContainer.FRIDGE ||
                                (inspectedItem?.isFoodOrDrink != false)
                            if (transferAllowed) {
                                Button(
                                    onClick = {
                                        if (sel.container == InventoryContainer.FRIDGE) {
                                            val (nf, nb) = InventoryEngine.shiftTransfer(
                                                localFridge,
                                                InventoryEngine.FRIDGE_CAPACITY,
                                                localBackpack,
                                                InventoryEngine.BACKPACK_CAPACITY,
                                                sel.index,
                                            )
                                            localFridge = nf
                                            localBackpack = nb
                                        } else {
                                            val (nb, nf) = InventoryEngine.shiftTransfer(
                                                localBackpack,
                                                InventoryEngine.BACKPACK_CAPACITY,
                                                localFridge,
                                                InventoryEngine.FRIDGE_CAPACITY,
                                                sel.index,
                                            )
                                            localBackpack = nb
                                            localFridge = nf
                                        }
                                        selectedRef = null
                                        onUpdateSlots(localFridge, localBackpack)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SteelPanel,
                                        contentColor = ChalkWhite,
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("mc_transfer_btn"),
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (sel.container == InventoryContainer.FRIDGE) "TO BAG" else "TO FRIDGE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom quick action bar: Send Krappy to Fridge + Open Storefront
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasMiniFridge && fridgeTotal > 0) {
                    Button(
                        onClick = {
                            safeClose()
                            onSendKrappyToFridge()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RainCyan,
                            contentColor = AsphaltBlack,
                        ),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mc_walk_fridge_btn"),
                    ) {
                        Icon(Icons.Default.DirectionsWalk, contentDescription = "Krappy Walk to Fridge", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("KRAPPY EAT AT FRIDGE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
                    }
                }
                Button(
                    onClick = {
                        safeClose()
                        onOpenStore()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BodegaGreen,
                        contentColor = AsphaltBlack,
                    ),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mc_open_store_btn"),
                ) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = "Buy Food & Supplies", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("BUY SUPPLIES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
                }
            }
        }
}

@Composable
private fun InventoryModeTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(
                color = if (selected) accent else AsphaltBlack,
                shape = RoundedCornerShape(4.dp),
            )
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = if (selected) ChalkWhite else accent.copy(alpha = 0.65f),
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) AsphaltBlack else accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
            color = if (selected) AsphaltBlack else ChalkWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MinecraftSlotGrid(
    slots: List<InventorySlot>,
    container: InventoryContainer,
    catalogById: Map<String, ShopItem>,
    selectedRef: SelectedSlotRef?,
    highlightHotbarRow: Boolean,
    onSlotTap: (Int) -> Unit,
) {
    val rows = 3
    val cols = 6
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (c in 0 until cols) {
                    val idx = r * cols + c
                    val slot = slots.getOrNull(idx) ?: InventorySlot()
                    val isSelected = selectedRef?.container == container && selectedRef.index == idx
                    val isHotbar = highlightHotbarRow && r == 0
                    val item = if (!slot.isEmpty) catalogById[slot.itemId] else null

                    val slotBorder = when {
                        isSelected -> NeonRed
                        isHotbar && !slot.isEmpty -> StreetAmber
                        isHotbar -> Color(0xFF6B6E7A)
                        else -> Color(0xFF555966)
                    }
                    val slotFill = if (isSelected) Color(0xFF3E3548) else Color(0xFF3B3E47)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .heightIn(min = 48.dp)
                            .background(slotFill, RoundedCornerShape(3.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.5.dp,
                                color = slotBorder,
                                shape = RoundedCornerShape(3.dp),
                            )
                            .clickable { onSlotTap(idx) }
                            .padding(3.dp)
                            .testTag("mc_slot_${container.name.lowercase()}_$idx"),
                    ) {
                        if (!slot.isEmpty) {
                            PixelConsumableObjectIcon(
                                itemId = slot.itemId,
                                primaryHex = item?.primaryColorHex ?: "#FF9800",
                                secondaryHex = item?.secondaryColorHex ?: "#D32F2F",
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(30.dp),
                            )
                            // Stack count in classic bottom-right Minecraft badge
                            Text(
                                text = "${slot.count}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = ChalkWhite,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(AsphaltBlack.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
