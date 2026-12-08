package com.example.data

import android.content.Context
import com.example.R
import com.example.model.KrappySave
import com.example.model.WeatherType
import com.example.simulation.DailyMissionEngine
import com.example.simulation.InventoryEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class KrappyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(fallback: String = "krappy_guest_user"): String {
        return auth.currentUser?.uid ?: fallback
    }

    fun observeSave(userId: String): Flow<KrappySave?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            KrappySave::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun ensureInitialSave(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = runCatching { docRef.get().await() }.getOrNull()
            if (snap == null || !snap.exists()) {
                val nowMs = System.currentTimeMillis()
                val initialMissions = DailyMissionEngine.generateRandomMissions()
                val payload = mapOf(
                    "userId" to uid,
                    "hunger" to 85.0,
                    "sleep" to 85.0,
                    "hygiene" to 85.0,
                    "happiness" to 80.0,
                    "energy" to 85.0,
                    "coins" to 45L,
                    "totalEarned" to 45L,
                    "totalSpent" to 0L,
                    "cashTransactions" to emptyList<Map<String, Any>>(),
                    "comfortRating" to 10L,
                    "highScore" to 0L,
                    "dayCount" to 1L,
                    "weather" to WeatherType.CLEAR.name,
                    "equippedHatId" to "hat_raiders_cap",
                    "equippedShirtId" to "shirt_raiders_jersey",
                    "equippedPantsId" to "pants_dark_jeans",
                    "equippedShoesId" to "shoes_retro_sneakers",
                    "equippedAccessoryId" to "acc_gold_chain",
                    "ownedItemIds" to KrappySave.DEFAULT_OWNED_ITEMS,
                    "ownedFurnitureIds" to KrappySave.DEFAULT_OWNED_FURNITURE,
                    "storedFurnitureIds" to emptyList<String>(),
                    "lockedFurnitureIds" to (listOf("furn_broken_chair") + KrappySave.DEFAULT_OWNED_FURNITURE).distinct(),
                    "furniturePositions" to emptyMap<String, String>(),
                    "furnitureCondition" to mapOf(
                        "furn_broken_chair" to 100.0,
                        "furn_mini_fridge" to 100.0,
                    ),
                    "fridgeSlots" to KrappySave.DEFAULT_FRIDGE_SLOTS.map { it.toFirestoreMap() },
                    "backpackSlots" to KrappySave.DEFAULT_BACKPACK_SLOTS.map { it.toFirestoreMap() },
                    "doorCondition" to 100.0,
                    "windowCondition" to 100.0,
                    "windowBarsInstalled" to false,
                    "windowReinforcedGlass" to false,
                    "lastTickEpochMs" to nowMs,
                    "dailyMissionDateKey" to DailyMissionEngine.dateKeyFor(nowMs),
                    "dailyMissions" to initialMissions.map { it.toFirestoreMap() },
                    "dailyStreak" to 0L,
                    "dailyAllClearBonusClaimed" to false,
                    "karma" to 0L,
                    "karmaLog" to emptyList<String>(),
                    "streetCred" to 0L,
                    "sprayedGraffitiIds" to emptyList<String>(),
                    "scrapsCollected" to 0L,
                    "scrapCategoryCounts" to emptyMap<String, Long>(),
                    "minigamesCompleted" to 0L,
                    "claimedAchievementIds" to emptyList<String>(),
                    "claimedDealIds" to emptyList<String>(),
                    "proScannerUnlocked" to false,
                    "scannerManualPowerOff" to false,
                    "autoWashUnlocked" to false,
                    "unbreakableGearUnlocked" to false,
                    "bigCashStashUnlocked" to false,
                    "unlimitedPlaysUnlocked" to false,
                    "vipPassUnlocked" to false,
                    "activeApartmentTheme" to "SLUM",
                    "unlockedApartmentThemes" to listOf("SLUM"),
                    "dailyMinigamePlaysDateKey" to "",
                    "dailyMinigamePlaysUsed" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProgress(userId: String, save: KrappySave): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val validWeather = WeatherType.fromRaw(save.weather).name
            val updates = mapOf(
                "hunger" to save.hunger.coerceIn(0.0, 100.0),
                "sleep" to save.sleep.coerceIn(0.0, 100.0),
                "hygiene" to save.hygiene.coerceIn(0.0, 100.0),
                "happiness" to save.happiness.coerceIn(0.0, 100.0),
                "energy" to save.energy.coerceIn(0.0, 100.0),
                "coins" to save.coins.coerceIn(0L, 10_000_000L),
                "totalEarned" to save.totalEarned.coerceIn(0L, 100_000_000L),
                "totalSpent" to save.totalSpent.coerceIn(0L, 100_000_000L),
                "cashTransactions" to save.cashTransactions.take(30).map { it.toFirestoreMap() },
                "comfortRating" to save.comfortRating.coerceIn(0L, 100L),
                "highScore" to save.highScore.coerceIn(0L, 10_000_000L),
                "dayCount" to save.dayCount.coerceIn(1L, 1_000_000L),
                "weather" to validWeather,
                "equippedHatId" to save.equippedHatId.take(64),
                "equippedShirtId" to save.equippedShirtId.take(64),
                "equippedPantsId" to save.equippedPantsId.take(64),
                "equippedShoesId" to save.equippedShoesId.take(64),
                "equippedAccessoryId" to save.equippedAccessoryId.take(64),
                "ownedItemIds" to save.ownedItemIds.distinct().take(60),
                "ownedFurnitureIds" to save.ownedFurnitureIds.distinct().take(30),
                "storedFurnitureIds" to save.storedFurnitureIds.distinct().take(30),
                "lockedFurnitureIds" to save.lockedFurnitureIds.distinct().take(30),
                "furniturePositions" to save.furniturePositions.entries
                    .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                    .take(30)
                    .associate { it.key.take(64) to it.value.take(32) },
                "furnitureCondition" to save.furnitureCondition.entries
                    .filter { it.key.isNotBlank() }
                    .take(30)
                    .associate { it.key.take(64) to it.value.coerceIn(0.0, 100.0) },
                "fridgeSlots" to InventoryEngine.normalizeSlots(
                    save.fridgeSlots,
                    InventoryEngine.FRIDGE_CAPACITY,
                ).map { it.toFirestoreMap() },
                "backpackSlots" to InventoryEngine.normalizeSlots(
                    save.backpackSlots,
                    InventoryEngine.BACKPACK_CAPACITY,
                ).map { it.toFirestoreMap() },
                "doorCondition" to save.doorCondition.coerceIn(0.0, 100.0),
                "windowCondition" to save.windowCondition.coerceIn(0.0, 100.0),
                "windowBarsInstalled" to save.windowBarsInstalled,
                "windowReinforcedGlass" to save.windowReinforcedGlass,
                "lastTickEpochMs" to save.lastTickEpochMs.coerceAtLeast(0L),
                "dailyMissionDateKey" to save.dailyMissionDateKey.take(32),
                "dailyMissions" to save.dailyMissions.take(6).map { it.toFirestoreMap() },
                "dailyStreak" to save.dailyStreak.coerceIn(0L, 100_000L),
                "dailyAllClearBonusClaimed" to save.dailyAllClearBonusClaimed,
                "karma" to save.karma.coerceIn(-1000L, 100_000L),
                "karmaLog" to save.karmaLog.take(10).map { it.take(120) },
                "streetCred" to save.streetCred.coerceIn(0L, 10_000_000L),
                "sprayedGraffitiIds" to save.sprayedGraffitiIds.distinct().take(20),
                "scrapsCollected" to save.scrapsCollected.coerceIn(0L, 100_000_000L),
                "scrapCategoryCounts" to save.scrapCategoryCounts.entries
                    .filter { it.key.isNotBlank() && it.value >= 0L }
                    .take(12)
                    .associate { it.key.take(24) to it.value.coerceIn(0L, 100_000_000L) },
                "minigamesCompleted" to save.minigamesCompleted.coerceIn(0L, 10_000_000L),
                "claimedAchievementIds" to save.claimedAchievementIds.distinct().take(40),
                "claimedDealIds" to save.claimedDealIds.distinct().takeLast(30),
                "proScannerUnlocked" to save.proScannerUnlocked,
                "scannerManualPowerOff" to save.scannerManualPowerOff,
                "autoWashUnlocked" to save.autoWashUnlocked,
                "unbreakableGearUnlocked" to save.unbreakableGearUnlocked,
                "bigCashStashUnlocked" to save.bigCashStashUnlocked,
                "unlimitedPlaysUnlocked" to save.unlimitedPlaysUnlocked,
                "vipPassUnlocked" to save.vipPassUnlocked,
                "activeApartmentTheme" to save.activeApartmentTheme.take(32),
                "unlockedApartmentThemes" to save.unlockedApartmentThemes.distinct().take(16),
                "dailyMinigamePlaysDateKey" to save.dailyMinigamePlaysDateKey.take(32),
                "dailyMinigamePlaysUsed" to save.dailyMinigamePlaysUsed.coerceIn(0, 10_000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
