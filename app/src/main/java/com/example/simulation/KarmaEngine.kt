package com.example.simulation

import com.example.model.KrappySave
import com.example.model.ShopItem

object KarmaEngine {

    private const val MAX_LOG_ENTRIES = 8

    fun tierLabel(karma: Long): String = when {
        karma < 0L -> "ROUGHNECK"
        karma < 15L -> "FRESH FACE"
        karma < 40L -> "BLOCK REGULAR"
        karma < 75L -> "STREET VET"
        else -> "ALLEY LEGEND"
    }

    fun nextThreshold(karma: Long): Long? = when {
        karma < 15L -> 15L
        karma < 40L -> 40L
        karma < 75L -> 75L
        else -> null
    }

    fun isItemUnlocked(save: KrappySave, item: ShopItem): Boolean {
        return item.requiredKarma <= 0 || save.karma >= item.requiredKarma.toLong()
    }

    fun applyKarmaEvent(
        save: KrappySave,
        delta: Long,
        reason: String,
    ): KrappySave {
        if (delta == 0L) return save
        val nextKarma = (save.karma + delta).coerceIn(-1000L, 100_000L)
        val sign = if (delta > 0) "+" else ""
        val entry = "$sign$delta $reason".take(64)
        val nextLog = (listOf(entry) + save.karmaLog).take(MAX_LOG_ENTRIES)
        return save.copy(
            karma = nextKarma,
            karmaLog = nextLog,
        )
    }
}
