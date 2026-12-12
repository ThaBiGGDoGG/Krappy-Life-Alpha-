package com.example.simulation

import com.example.model.EnforcerRole
import com.example.model.KrappySave
import com.example.model.TerritoryBlockState
import com.example.model.TerritoryCatalog

data class TerritoryTickResult(
    val updatedBlocks: List<TerritoryBlockState>,
    val totalCashGenerated: Long,
    val raidOccurred: Boolean = false,
    val raidedBlockName: String? = null,
)

object TerritoryEngine {
    const val MAX_OFFLINE_SECONDS = 28800L // 8 hours max idle accumulation
    const val MAX_BLOCK_LEVEL = 10

    fun ensureInitialized(existing: List<TerritoryBlockState>): List<TerritoryBlockState> {
        val byId = existing.associateBy { it.blockId }
        return TerritoryCatalog.BLOCKS.mapIndexed { index, def ->
            byId[def.id] ?: TerritoryBlockState(
                blockId = def.id,
                level = 1,
                isControlled = index == 0,
                controlPercent = if (index == 0) 100 else 0,
                accumulatedCash = 0L,
                enforcerRole = if (index == 0) EnforcerRole.HUSTLER.roleKey else EnforcerRole.NONE.roleKey,
                lastCollectEpochMs = 0L,
                raidThreatPercent = 0,
            )
        }
    }

    fun tickTerritoryIncome(
        blocks: List<TerritoryBlockState>,
        lastTickEpochMs: Long,
        nowEpochMs: Long,
    ): TerritoryTickResult {
        if (lastTickEpochMs <= 0L || nowEpochMs <= lastTickEpochMs) {
            return TerritoryTickResult(blocks, 0L)
        }

        val elapsedSec = ((nowEpochMs - lastTickEpochMs) / 1000L).coerceIn(1L, MAX_OFFLINE_SECONDS)
        var totalGenerated = 0L
        val updated = mutableListOf<TerritoryBlockState>()

        for (state in blocks) {
            val def = TerritoryCatalog.getBlock(state.blockId)
            if (def == null || !state.isControlled) {
                updated.add(state)
                continue
            }

            val ratePerSec = state.calculateRatePerSec(def)
            val maxCap = state.calculateMaxCapacity(def)
            val earnedThisTick = ratePerSec * elapsedSec
            val newAccum = (state.accumulatedCash + earnedThisTick).coerceAtMost(maxCap)
            val actuallyAdded = (newAccum - state.accumulatedCash).coerceAtLeast(0L)
            totalGenerated += actuallyAdded

            updated.add(
                state.copy(
                    accumulatedCash = newAccum,
                ),
            )
        }

        return TerritoryTickResult(
            updatedBlocks = updated,
            totalCashGenerated = totalGenerated,
        )
    }

    fun collectAllCash(blocks: List<TerritoryBlockState>): Pair<List<TerritoryBlockState>, Long> {
        var total = 0L
        val updated = blocks.map { b ->
            if (b.accumulatedCash > 0L) {
                total += b.accumulatedCash
                b.copy(accumulatedCash = 0L)
            } else {
                b
            }
        }
        return updated to total
    }

    fun collectBlockCash(blocks: List<TerritoryBlockState>, blockId: String): Pair<List<TerritoryBlockState>, Long> {
        var collected = 0L
        val updated = blocks.map { b ->
            if (b.blockId == blockId && b.accumulatedCash > 0L) {
                collected = b.accumulatedCash
                b.copy(accumulatedCash = 0L)
            } else {
                b
            }
        }
        return updated to collected
    }

    fun upgradeBlock(
        blocks: List<TerritoryBlockState>,
        blockId: String,
        currentCoins: Long,
    ): Pair<List<TerritoryBlockState>, Long>? {
        val target = blocks.find { it.blockId == blockId } ?: return null
        if (!target.isControlled || target.level >= MAX_BLOCK_LEVEL) return null

        val cost = target.upgradeCost()
        if (currentCoins < cost) return null

        val updated = blocks.map { b ->
            if (b.blockId == blockId) {
                b.copy(level = b.level + 1)
            } else {
                b
            }
        }
        return updated to cost
    }

    fun hireEnforcer(
        blocks: List<TerritoryBlockState>,
        blockId: String,
        role: EnforcerRole,
        currentCoins: Long,
    ): Pair<List<TerritoryBlockState>, Long>? {
        val target = blocks.find { it.blockId == blockId } ?: return null
        if (!target.isControlled) return null
        if (currentCoins < role.cost) return null

        val updated = blocks.map { b ->
            if (b.blockId == blockId) {
                b.copy(enforcerRole = role.roleKey)
            } else {
                b
            }
        }
        return updated to role.cost
    }

    fun captureTerritory(
        blocks: List<TerritoryBlockState>,
        blockId: String,
    ): List<TerritoryBlockState> {
        return blocks.map { b ->
            if (b.blockId == blockId) {
                b.copy(
                    isControlled = true,
                    controlPercent = 100,
                    raidThreatPercent = 0,
                )
            } else {
                b
            }
        }
    }
}
