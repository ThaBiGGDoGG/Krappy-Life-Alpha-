package com.example.simulation

import com.example.model.InventorySlot
import com.example.model.ShopItem
import kotlin.math.ceil

enum class InventoryContainer {
    FRIDGE,
    BACKPACK,
}

data class MinecraftCursorState(
    val slot: InventorySlot = InventorySlot(),
    val sourceContainer: InventoryContainer? = null,
) {
    val isEmpty: Boolean get() = slot.isEmpty
}

data class AddItemResult(
    val slots: List<InventorySlot>,
    val added: Int,
    val overflow: Int,
)

data class SlotClickResult(
    val slots: List<InventorySlot>,
    val cursor: MinecraftCursorState,
)

object InventoryEngine {
    const val FRIDGE_CAPACITY = 18
    const val BACKPACK_CAPACITY = 18
    const val MAX_STACK = 64

    fun normalizeSlots(slots: List<InventorySlot>, capacity: Int): List<InventorySlot> {
        return List(capacity) { idx ->
            val s = slots.getOrNull(idx)
            if (s == null || s.isEmpty) {
                InventorySlot()
            } else {
                InventorySlot(s.itemId, s.count.coerceIn(1, MAX_STACK))
            }
        }
    }

    fun addItem(
        slots: List<InventorySlot>,
        capacity: Int,
        itemId: String,
        amount: Int = 1,
    ): AddItemResult {
        if (itemId.isBlank() || amount <= 0) {
            return AddItemResult(normalizeSlots(slots, capacity), 0, amount.coerceAtLeast(0))
        }
        val list = normalizeSlots(slots, capacity).toMutableList()
        var remaining = amount

        // Pass 1: stack onto existing partial stacks (Minecraft mechanism)
        for (i in list.indices) {
            if (remaining <= 0) break
            val cur = list[i]
            if (!cur.isEmpty && cur.itemId == itemId && cur.count < MAX_STACK) {
                val space = MAX_STACK - cur.count
                val put = minOf(remaining, space)
                list[i] = cur.copy(count = cur.count + put)
                remaining -= put
            }
        }

        // Pass 2: fill empty slots left-to-right
        for (i in list.indices) {
            if (remaining <= 0) break
            if (list[i].isEmpty) {
                val put = minOf(remaining, MAX_STACK)
                list[i] = InventorySlot(itemId = itemId, count = put)
                remaining -= put
            }
        }

        return AddItemResult(
            slots = list,
            added = amount - remaining,
            overflow = remaining,
        )
    }

    fun removeAt(
        slots: List<InventorySlot>,
        capacity: Int,
        index: Int,
        amount: Int = 1,
    ): List<InventorySlot> {
        val list = normalizeSlots(slots, capacity).toMutableList()
        if (index !in list.indices || amount <= 0) return list
        val cur = list[index]
        if (cur.isEmpty) return list
        val next = cur.count - amount
        list[index] = if (next <= 0) InventorySlot() else cur.copy(count = next)
        return list
    }

    /**
     * Minecraft-style slot interaction supporting full-stack pickup, half-stack split,
     * single-item drop, merging into matching stacks up to 64, and swapping stacks.
     */
    fun clickSlot(
        slots: List<InventorySlot>,
        capacity: Int,
        index: Int,
        cursor: MinecraftCursorState,
        container: InventoryContainer,
        halfSplit: Boolean = false,
        singlePlace: Boolean = false,
        canPlaceItem: (String) -> Boolean = { true },
    ): SlotClickResult {
        val list = normalizeSlots(slots, capacity).toMutableList()
        if (index !in list.indices) return SlotClickResult(list, cursor)
        val target = list[index]

        if (cursor.isEmpty) {
            if (target.isEmpty) return SlotClickResult(list, cursor)
            return if (halfSplit && target.count > 1) {
                val take = ceil(target.count / 2.0).toInt()
                val left = target.count - take
                list[index] = if (left <= 0) InventorySlot() else target.copy(count = left)
                SlotClickResult(
                    slots = list,
                    cursor = MinecraftCursorState(InventorySlot(target.itemId, take), container),
                )
            } else {
                list[index] = InventorySlot()
                SlotClickResult(
                    slots = list,
                    cursor = MinecraftCursorState(target, container),
                )
            }
        }

        val held = cursor.slot
        if (!canPlaceItem(held.itemId)) {
            return SlotClickResult(list, cursor)
        }

        if (target.isEmpty) {
            return if (singlePlace && held.count > 1) {
                list[index] = InventorySlot(held.itemId, 1)
                SlotClickResult(
                    slots = list,
                    cursor = cursor.copy(slot = held.copy(count = held.count - 1)),
                )
            } else {
                list[index] = held
                SlotClickResult(list, MinecraftCursorState())
            }
        }

        if (target.itemId == held.itemId) {
            val space = MAX_STACK - target.count
            if (space <= 0) return SlotClickResult(list, cursor)
            val moveAmt = if (singlePlace) 1 else minOf(held.count, space)
            val actual = minOf(moveAmt, space)
            list[index] = target.copy(count = target.count + actual)
            val rem = held.count - actual
            val nextCursor = if (rem <= 0) MinecraftCursorState() else cursor.copy(slot = held.copy(count = rem))
            return SlotClickResult(list, nextCursor)
        }

        // Different items -> swap stacks
        list[index] = held
        return SlotClickResult(
            slots = list,
            cursor = MinecraftCursorState(target, cursor.sourceContainer ?: container),
        )
    }

    /**
     * Minecraft shift-click: moves a stack from source[index] directly into target container.
     */
    fun shiftTransfer(
        source: List<InventorySlot>,
        sourceCapacity: Int,
        target: List<InventorySlot>,
        targetCapacity: Int,
        index: Int,
        canPlaceInTarget: (String) -> Boolean = { true },
    ): Pair<List<InventorySlot>, List<InventorySlot>> {
        val normSrc = normalizeSlots(source, sourceCapacity).toMutableList()
        val normDst = normalizeSlots(target, targetCapacity)
        if (index !in normSrc.indices) return normSrc to normDst
        val item = normSrc[index]
        if (item.isEmpty || !canPlaceInTarget(item.itemId)) return normSrc to normDst

        val addRes = addItem(normDst, targetCapacity, item.itemId, item.count)
        if (addRes.added == 0) return normSrc to normDst
        normSrc[index] = if (addRes.overflow <= 0) InventorySlot() else item.copy(count = addRes.overflow)
        return normSrc to addRes.slots
    }

    fun countOf(slots: List<InventorySlot>, itemId: String): Int =
        slots.sumOf { if (!it.isEmpty && it.itemId == itemId) it.count else 0 }

    fun totalItemCount(slots: List<InventorySlot>): Int =
        slots.sumOf { if (it.isEmpty) 0 else it.count }

    fun findBestFoodIndex(
        slots: List<InventorySlot>,
        catalog: List<ShopItem>,
    ): Int? {
        val byId = catalog.associateBy { it.id }
        var bestIdx: Int? = null
        var bestScore = Int.MIN_VALUE
        slots.forEachIndexed { idx, slot ->
            if (!slot.isEmpty) {
                val item = byId[slot.itemId]
                if (item != null && item.isFoodOrDrink) {
                    val score = item.energyBonus * 2 + item.hungerBonus + item.moodBonus
                    if (score > bestScore) {
                        bestScore = score
                        bestIdx = idx
                    }
                }
            }
        }
        return bestIdx
    }

    fun findFirstCleaningIndex(
        slots: List<InventorySlot>,
        catalog: List<ShopItem>,
    ): Int? {
        val byId = catalog.associateBy { it.id }
        var bestIdx: Int? = null
        var bestScore = Int.MIN_VALUE
        slots.forEachIndexed { idx, slot ->
            if (!slot.isEmpty) {
                val item = byId[slot.itemId]
                if (item != null && item.isCleaningSupply) {
                    val score = item.hygieneBonus + item.moodBonus
                    if (score > bestScore) {
                        bestScore = score
                        bestIdx = idx
                    }
                }
            }
        }
        return bestIdx
    }
}
