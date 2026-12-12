package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.CashTransaction
import com.example.model.DailyMission
import com.example.model.InventorySlot
import com.example.model.KrappySave
import com.example.model.TerritoryBlockState
import com.example.model.TerritoryCatalog
import com.example.model.WeatherType
import org.json.JSONArray
import org.json.JSONObject

data class LocalBackupRecord(
    val save: KrappySave,
    val savedAtEpochMs: Long,
    val pendingCloudSync: Boolean,
)

data class SyncMetadataCache(
    val lastSyncedEpochMs: Long? = null,
    val lastCloudDayCount: Long? = null,
    val lastSyncError: String? = null,
    val pendingCloudSync: Boolean = false,
)

class LocalSaveBackupStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun saveBackup(
        userId: String,
        save: KrappySave,
        pendingSync: Boolean,
        commitImmediately: Boolean = false,
    ) {
        if (userId.isBlank()) return
        try {
            val nowMs = System.currentTimeMillis()
            val payload = serializeSave(save.copy(userId = userId)).toString()
            val editor = prefs.edit()
                .putString(keySaveJson(userId), payload)
                .putLong(keySavedAt(userId), nowMs)
                .putBoolean(keyPending(userId), pendingSync)
            if (commitImmediately) {
                editor.commit()
            } else {
                editor.apply()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist local save backup", e)
        }
    }

    fun loadBackup(userId: String): LocalBackupRecord? {
        if (userId.isBlank()) return null
        val raw = prefs.getString(keySaveJson(userId), null) ?: return null
        return try {
            val save = deserializeSave(JSONObject(raw), fallbackUid = userId)
            val savedAt = prefs.getLong(keySavedAt(userId), save.lastTickEpochMs)
            val pending = prefs.getBoolean(keyPending(userId), false)
            LocalBackupRecord(
                save = save,
                savedAtEpochMs = savedAt,
                pendingCloudSync = pending,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse local save backup", e)
            null
        }
    }

    fun markCloudSynced(
        userId: String,
        syncedEpochMs: Long,
        cloudDayCount: Long,
        commitImmediately: Boolean = false,
    ) {
        if (userId.isBlank()) return
        val editor = prefs.edit()
            .putLong(keyLastSynced(userId), syncedEpochMs)
            .putLong(keyCloudDay(userId), cloudDayCount)
            .putBoolean(keyPending(userId), false)
            .remove(keyLastError(userId))
        if (commitImmediately) editor.commit() else editor.apply()
    }

    fun markSyncError(
        userId: String,
        errorMessage: String?,
        pendingSync: Boolean = true,
    ) {
        if (userId.isBlank()) return
        val editor = prefs.edit().putBoolean(keyPending(userId), pendingSync)
        if (errorMessage.isNullOrBlank()) {
            editor.remove(keyLastError(userId))
        } else {
            editor.putString(keyLastError(userId), errorMessage.take(300))
        }
        editor.apply()
    }

    fun loadSyncMetadata(userId: String): SyncMetadataCache {
        if (userId.isBlank()) return SyncMetadataCache()
        val lastSynced = prefs.getLong(keyLastSynced(userId), -1L).takeIf { it > 0L }
        val lastCloudDay = prefs.getLong(keyCloudDay(userId), -1L).takeIf { it > 0L }
        val lastError = prefs.getString(keyLastError(userId), null)
        val pending = prefs.getBoolean(keyPending(userId), false)
        return SyncMetadataCache(
            lastSyncedEpochMs = lastSynced,
            lastCloudDayCount = lastCloudDay,
            lastSyncError = lastError,
            pendingCloudSync = pending,
        )
    }

    private fun serializeSave(save: KrappySave): JSONObject {
        return JSONObject().apply {
            put("userId", save.userId)
            put("hunger", safeFinite(save.hunger, 85.0))
            put("sleep", safeFinite(save.sleep, 85.0))
            put("hygiene", safeFinite(save.hygiene, 85.0))
            put("happiness", safeFinite(save.happiness, 80.0))
            put("energy", safeFinite(save.energy, 85.0))
            put("coins", save.coins)
            put("totalEarned", save.totalEarned)
            put("totalSpent", save.totalSpent)
            put("cashTransactions", JSONArray().apply {
                save.cashTransactions.take(30).forEach { tx ->
                    put(
                        JSONObject().apply {
                            put("id", tx.id)
                            put("title", tx.title)
                            put("amount", tx.amount)
                            put("timestampEpochMs", tx.timestampEpochMs)
                            put("category", tx.category)
                        }
                    )
                }
            })
            put("comfortRating", save.comfortRating)
            put("highScore", save.highScore)
            put("dayCount", save.dayCount)
            put("weather", WeatherType.fromRaw(save.weather).name)
            put("equippedHatId", save.equippedHatId)
            put("equippedShirtId", save.equippedShirtId)
            put("equippedPantsId", save.equippedPantsId)
            put("equippedShoesId", save.equippedShoesId)
            put("equippedAccessoryId", save.equippedAccessoryId)
            put("ownedItemIds", JSONArray(save.ownedItemIds.distinct()))
            put("ownedFurnitureIds", JSONArray(save.ownedFurnitureIds.distinct()))
            put("storedFurnitureIds", JSONArray(save.storedFurnitureIds.distinct()))
            put("lockedFurnitureIds", JSONArray(save.lockedFurnitureIds.distinct()))
            put("furniturePositions", JSONObject().apply {
                save.furniturePositions.forEach { (k, v) -> put(k, v) }
            })
            put("furnitureCondition", JSONObject().apply {
                save.furnitureCondition.forEach { (k, v) -> put(k, safeFinite(v, 100.0)) }
            })
            put("fridgeSlots", serializeSlots(save.fridgeSlots))
            put("backpackSlots", serializeSlots(save.backpackSlots))
            put("doorCondition", safeFinite(save.doorCondition, 100.0))
            put("windowCondition", safeFinite(save.windowCondition, 100.0))
            put("windowBarsInstalled", save.windowBarsInstalled)
            put("windowReinforcedGlass", save.windowReinforcedGlass)
            put("lastTickEpochMs", save.lastTickEpochMs)
            put("dailyMissionDateKey", save.dailyMissionDateKey)
            put("dailyMissions", JSONArray().apply {
                save.dailyMissions.forEach { m ->
                    put(
                        JSONObject().apply {
                            put("id", m.id)
                            put("type", m.type)
                            put("title", m.title)
                            put("description", m.description)
                            put("unitLabel", m.unitLabel)
                            put("target", m.target)
                            put("progress", m.progress)
                            put("rewardCoins", m.rewardCoins)
                            put("claimed", m.claimed)
                        }
                    )
                }
            })
            put("dailyStreak", save.dailyStreak)
            put("dailyAllClearBonusClaimed", save.dailyAllClearBonusClaimed)
            put("karma", save.karma)
            put("karmaLog", JSONArray(save.karmaLog))
            put("streetCred", save.streetCred)
            put("sprayedGraffitiIds", JSONArray(save.sprayedGraffitiIds.distinct()))
            put("proScannerUnlocked", save.proScannerUnlocked)
            put("scannerManualPowerOff", save.scannerManualPowerOff)
            put("autoWashUnlocked", save.autoWashUnlocked)
            put("unbreakableGearUnlocked", save.unbreakableGearUnlocked)
            put("bigCashStashUnlocked", save.bigCashStashUnlocked)
            put("unlimitedPlaysUnlocked", save.unlimitedPlaysUnlocked)
            put("vipPassUnlocked", save.vipPassUnlocked)
            put("activeApartmentTheme", save.activeApartmentTheme)
            put("unlockedApartmentThemes", JSONArray(save.unlockedApartmentThemes.distinct()))
            put("dailyMinigamePlaysDateKey", save.dailyMinigamePlaysDateKey)
            put("dailyMinigamePlaysUsed", save.dailyMinigamePlaysUsed)
            put("scrapsCollected", save.scrapsCollected)
            put("scrapCategoryCounts", JSONObject().apply {
                save.scrapCategoryCounts.forEach { (k, v) -> put(k, v) }
            })
            put("minigamesCompleted", save.minigamesCompleted)
            put("claimedAchievementIds", JSONArray(save.claimedAchievementIds.distinct()))
            put("claimedDealIds", JSONArray(save.claimedDealIds.distinct()))
            put("bumCollectorsCount", save.bumCollectorsCount)
            put("raccoonCollectorsCount", save.raccoonCollectorsCount)
            put("junkCartUpgradeLevel", save.junkCartUpgradeLevel)
            put("pendingJunkCash", save.pendingJunkCash)
            put("pendingJunkCount", save.pendingJunkCount)
            put("lastJunkCollectEpochMs", save.lastJunkCollectEpochMs)
            put("territoryBlocks", serializeTerritories(save.territoryBlocks))
            put("lastTerritoryTickEpochMs", save.lastTerritoryTickEpochMs)
        }
    }

    private fun serializeSlots(slots: List<InventorySlot>): JSONArray {
        return JSONArray().apply {
            slots.forEach { s ->
                put(
                    JSONObject().apply {
                        put("itemId", s.itemId)
                        put("count", s.count)
                    }
                )
            }
        }
    }

    private fun deserializeSave(json: JSONObject, fallbackUid: String): KrappySave {
        return KrappySave(
            userId = json.optString("userId", fallbackUid).ifBlank { fallbackUid },
            hunger = json.optDouble("hunger", 85.0).coerceIn(0.0, 100.0),
            sleep = json.optDouble("sleep", 85.0).coerceIn(0.0, 100.0),
            hygiene = json.optDouble("hygiene", 85.0).coerceIn(0.0, 100.0),
            happiness = json.optDouble("happiness", 80.0).coerceIn(0.0, 100.0),
            energy = json.optDouble("energy", 85.0).coerceIn(0.0, 100.0),
            coins = json.optLong("coins", 45L).coerceAtLeast(0L),
            totalEarned = json.optLong("totalEarned", 45L).coerceAtLeast(0L),
            totalSpent = json.optLong("totalSpent", 0L).coerceAtLeast(0L),
            cashTransactions = parseTransactions(json.optJSONArray("cashTransactions")),
            comfortRating = json.optLong("comfortRating", 10L).coerceIn(0L, 100L),
            highScore = json.optLong("highScore", 0L).coerceAtLeast(0L),
            dayCount = json.optLong("dayCount", 1L).coerceAtLeast(1L),
            weather = WeatherType.fromRaw(json.optString("weather", WeatherType.CLEAR.name)).name,
            equippedHatId = json.optString("equippedHatId", "hat_raiders_cap"),
            equippedShirtId = json.optString("equippedShirtId", "shirt_raiders_jersey"),
            equippedPantsId = json.optString("equippedPantsId", "pants_dark_jeans"),
            equippedShoesId = json.optString("equippedShoesId", "shoes_retro_sneakers"),
            equippedAccessoryId = json.optString("equippedAccessoryId", "acc_gold_chain"),
            ownedItemIds = parseStringList(json.optJSONArray("ownedItemIds"), KrappySave.DEFAULT_OWNED_ITEMS),
            ownedFurnitureIds = parseStringList(json.optJSONArray("ownedFurnitureIds"), KrappySave.DEFAULT_OWNED_FURNITURE),
            storedFurnitureIds = parseStringList(json.optJSONArray("storedFurnitureIds"), emptyList()),
            lockedFurnitureIds = parseStringList(json.optJSONArray("lockedFurnitureIds"), emptyList()),
            furniturePositions = parseStringMap(json.optJSONObject("furniturePositions")),
            furnitureCondition = parseDoubleMap(json.optJSONObject("furnitureCondition")),
            fridgeSlots = parseSlots(json.optJSONArray("fridgeSlots"), KrappySave.DEFAULT_FRIDGE_SLOTS),
            backpackSlots = parseSlots(json.optJSONArray("backpackSlots"), KrappySave.DEFAULT_BACKPACK_SLOTS),
            doorCondition = json.optDouble("doorCondition", 100.0).coerceIn(0.0, 100.0),
            windowCondition = json.optDouble("windowCondition", 100.0).coerceIn(0.0, 100.0),
            windowBarsInstalled = json.optBoolean("windowBarsInstalled", false),
            windowReinforcedGlass = json.optBoolean("windowReinforcedGlass", false),
            lastTickEpochMs = json.optLong("lastTickEpochMs", 0L).coerceAtLeast(0L),
            dailyMissionDateKey = json.optString("dailyMissionDateKey", ""),
            dailyMissions = parseMissions(json.optJSONArray("dailyMissions")),
            dailyStreak = json.optLong("dailyStreak", 0L).coerceAtLeast(0L),
            dailyAllClearBonusClaimed = json.optBoolean("dailyAllClearBonusClaimed", false),
            karma = json.optLong("karma", 0L),
            karmaLog = parseStringList(json.optJSONArray("karmaLog"), emptyList()),
            streetCred = json.optLong("streetCred", 0L).coerceAtLeast(0L),
            sprayedGraffitiIds = parseStringList(json.optJSONArray("sprayedGraffitiIds"), emptyList()),
            proScannerUnlocked = json.optBoolean("proScannerUnlocked", false),
            scannerManualPowerOff = json.optBoolean("scannerManualPowerOff", false),
            autoWashUnlocked = json.optBoolean("autoWashUnlocked", false),
            unbreakableGearUnlocked = json.optBoolean("unbreakableGearUnlocked", false),
            bigCashStashUnlocked = json.optBoolean("bigCashStashUnlocked", false),
            unlimitedPlaysUnlocked = json.optBoolean("unlimitedPlaysUnlocked", false),
            vipPassUnlocked = json.optBoolean("vipPassUnlocked", false),
            activeApartmentTheme = json.optString("activeApartmentTheme", "SLUM"),
            unlockedApartmentThemes = parseStringList(json.optJSONArray("unlockedApartmentThemes"), listOf("SLUM")),
            dailyMinigamePlaysDateKey = json.optString("dailyMinigamePlaysDateKey", ""),
            dailyMinigamePlaysUsed = json.optInt("dailyMinigamePlaysUsed", 0).coerceAtLeast(0),
            scrapsCollected = json.optLong("scrapsCollected", 0L).coerceAtLeast(0L),
            scrapCategoryCounts = parseLongMap(json.optJSONObject("scrapCategoryCounts")),
            minigamesCompleted = json.optLong("minigamesCompleted", 0L).coerceAtLeast(0L),
            claimedAchievementIds = parseStringList(json.optJSONArray("claimedAchievementIds"), emptyList()),
            claimedDealIds = parseStringList(json.optJSONArray("claimedDealIds"), emptyList()),
            bumCollectorsCount = json.optInt("bumCollectorsCount", 1).coerceIn(0, 10),
            raccoonCollectorsCount = json.optInt("raccoonCollectorsCount", 1).coerceIn(0, 10),
            junkCartUpgradeLevel = json.optInt("junkCartUpgradeLevel", 1).coerceIn(1, 10),
            pendingJunkCash = json.optLong("pendingJunkCash", 0L).coerceAtLeast(0L),
            pendingJunkCount = json.optLong("pendingJunkCount", 0L).coerceAtLeast(0L),
            lastJunkCollectEpochMs = json.optLong("lastJunkCollectEpochMs", 0L).coerceAtLeast(0L),
            territoryBlocks = parseTerritories(json.optJSONArray("territoryBlocks")),
            lastTerritoryTickEpochMs = json.optLong("lastTerritoryTickEpochMs", 0L).coerceAtLeast(0L),
        )
    }

    private fun serializeTerritories(blocks: List<TerritoryBlockState>): JSONArray {
        return JSONArray().apply {
            blocks.forEach { b ->
                put(
                    JSONObject().apply {
                        put("blockId", b.blockId)
                        put("level", b.level)
                        put("isControlled", b.isControlled)
                        put("controlPercent", b.controlPercent)
                        put("accumulatedCash", b.accumulatedCash)
                        put("enforcerRole", b.enforcerRole)
                        put("lastCollectEpochMs", b.lastCollectEpochMs)
                        put("raidThreatPercent", b.raidThreatPercent)
                    },
                )
            }
        }
    }

    private fun parseTerritories(arr: JSONArray?): List<TerritoryBlockState> {
        if (arr == null || arr.length() == 0) return TerritoryCatalog.defaultStates()
        val list = ArrayList<TerritoryBlockState>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list += TerritoryBlockState(
                blockId = obj.optString("blockId", ""),
                level = obj.optInt("level", 1).coerceIn(1, 10),
                isControlled = obj.optBoolean("isControlled", false),
                controlPercent = obj.optInt("controlPercent", 0).coerceIn(0, 100),
                accumulatedCash = obj.optLong("accumulatedCash", 0L).coerceAtLeast(0L),
                enforcerRole = obj.optString("enforcerRole", "NONE"),
                lastCollectEpochMs = obj.optLong("lastCollectEpochMs", 0L),
                raidThreatPercent = obj.optInt("raidThreatPercent", 0),
            )
        }
        return list
    }

    private fun parseStringList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null) return fallback
        val list = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "")
            if (s.isNotBlank()) list += s
        }
        return list
    }

    private fun parseStringMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.optString(k, "")
        }
        return map
    }

    private fun parseDoubleMap(obj: JSONObject?): Map<String, Double> {
        if (obj == null) return emptyMap()
        val map = LinkedHashMap<String, Double>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = safeFinite(obj.optDouble(k, 100.0), 100.0).coerceIn(0.0, 100.0)
        }
        return map
    }

    private fun parseLongMap(obj: JSONObject?): Map<String, Long> {
        if (obj == null) return emptyMap()
        val map = LinkedHashMap<String, Long>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.optLong(k, 0L).coerceAtLeast(0L)
        }
        return map
    }

    private fun parseSlots(arr: JSONArray?, fallback: List<InventorySlot>): List<InventorySlot> {
        if (arr == null) return fallback
        val out = ArrayList<InventorySlot>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += InventorySlot(
                itemId = o.optString("itemId", ""),
                count = o.optInt("count", 0).coerceIn(0, 64),
            )
        }
        return out
    }

    private fun parseTransactions(arr: JSONArray?): List<CashTransaction> {
        if (arr == null) return emptyList()
        val out = ArrayList<CashTransaction>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += CashTransaction(
                id = o.optString("id", "tx"),
                title = o.optString("title", "Transaction"),
                amount = o.optLong("amount", 0L),
                timestampEpochMs = o.optLong("timestampEpochMs", 0L),
                category = o.optString("category", "PAWN"),
            )
        }
        return out
    }

    private fun parseMissions(arr: JSONArray?): List<DailyMission> {
        if (arr == null) return emptyList()
        val out = ArrayList<DailyMission>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += DailyMission(
                id = o.optString("id", "m_task"),
                type = o.optString("type", "COLLECT_ITEMS"),
                title = o.optString("title", "Mission"),
                description = o.optString("description", ""),
                unitLabel = o.optString("unitLabel", ""),
                target = o.optLong("target", 1L).coerceAtLeast(1L),
                progress = o.optLong("progress", 0L).coerceAtLeast(0L),
                rewardCoins = o.optLong("rewardCoins", 25L).coerceAtLeast(1L),
                claimed = o.optBoolean("claimed", false),
            )
        }
        return out
    }

    private fun safeFinite(v: Double, fallback: Double): Double =
        if (v.isFinite()) v else fallback

    private fun keySaveJson(uid: String) = "save_json_$uid"
    private fun keySavedAt(uid: String) = "save_at_$uid"
    private fun keyPending(uid: String) = "sync_pending_$uid"
    private fun keyLastSynced(uid: String) = "last_synced_$uid"
    private fun keyCloudDay(uid: String) = "cloud_day_$uid"
    private fun keyLastError(uid: String) = "last_error_$uid"

    companion object {
        private const val TAG = "LocalSaveBackupStore"
        private const val PREFS_NAME = "krappy_save_backup_store"
    }
}
