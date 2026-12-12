package com.example.data

import android.content.Context
import com.example.R
import com.example.model.KrappySave
import com.example.model.TerritoryCatalog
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
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class CloudSaveSnapshot(
    val save: KrappySave?,
    val exists: Boolean,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean,
    val observedAtEpochMs: Long = System.currentTimeMillis(),
)

sealed interface CloudSaveOutcome {
    data class ServerConfirmed(val syncedAtEpochMs: Long) : CloudSaveOutcome
    data class QueuedOffline(val queuedAtEpochMs: Long) : CloudSaveOutcome
}

class KrappyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    val databaseId: String = "",
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        databaseId = context.applicationContext.getString(R.string.firestore_database_id),
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val authUid = auth.currentUser?.uid
        check(!authUid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Cloud Firestore."
        }
        if (!expectedUserId.isNullOrBlank() && expectedUserId != authUid) {
            throw IllegalStateException("Session user mismatch during Firestore operation.")
        }
        return authUid
    }

    fun observeSaveWithMetadata(userId: String): Flow<CloudSaveSnapshot> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val parsed = if (snapshot.exists()) {
                        snapshot.toObject(
                            KrappySave::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                    CloudSaveSnapshot(
                        save = parsed,
                        exists = snapshot.exists(),
                        isFromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        observedAtEpochMs = System.currentTimeMillis(),
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeSave(userId: String): Flow<KrappySave?> =
        observeSaveWithMetadata(userId).map { it.save }

    suspend fun ensureInitialSave(userId: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = try {
                docRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (serverErr: Exception) {
                // Only fall back to local cache if server is temporarily unreachable;
                // never synthesize a fresh Day 1 doc if neither server nor cache confirms absence.
                val firestoreErr = generateSequence<Throwable>(serverErr) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    try {
                        docRef.get(Source.CACHE).await()
                    } catch (c: CancellationException) {
                        throw c
                    } catch (_: Exception) {
                        throw serverErr
                    }
                } else {
                    throw serverErr
                }
            }
            if (!snap.exists()) {
                val payload = buildInitialPayload(uid)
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

    suspend fun saveProgress(
        userId: String,
        save: KrappySave,
        timeoutMs: Long = 10_000L,
    ): Result<CloudSaveOutcome> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = buildUpdateMap(uid, save)

            val task = try {
                docRef.update(updates)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw e
            }

            val completedInWindow = withTimeoutOrNull(timeoutMs) {
                try {
                    task.await()
                    true
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(buildInitialPayload(uid, seed = save)).await()
                        docRef.update(updates).await()
                        true
                    } else {
                        throw e
                    }
                }
            }

            if (completedInWindow == true) {
                Result.success(CloudSaveOutcome.ServerConfirmed(System.currentTimeMillis()))
            } else {
                Result.success(CloudSaveOutcome.QueuedOffline(System.currentTimeMillis()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyServerSave(userId: String): Result<KrappySave?> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get(Source.SERVER).await()
            val parsed = if (snap.exists()) {
                snap.toObject(
                    KrappySave::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            } else {
                null
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    private fun buildInitialPayload(uid: String, seed: KrappySave? = null): Map<String, Any> {
        val nowMs = System.currentTimeMillis()
        if (seed != null) {
            return buildUpdateMap(uid, seed) + mapOf(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        }
        val initialMissions = DailyMissionEngine.generateRandomMissions()
        return mapOf(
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
            "bumCollectorsCount" to 1,
            "raccoonCollectorsCount" to 1,
            "junkCartUpgradeLevel" to 1,
            "pendingJunkCash" to 0L,
            "pendingJunkCount" to 0L,
            "lastJunkCollectEpochMs" to nowMs,
            "territoryBlocks" to TerritoryCatalog.defaultStates().map { it.toFirestoreMap() },
            "lastTerritoryTickEpochMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    private fun buildUpdateMap(uid: String, save: KrappySave): Map<String, Any> {
        val validWeather = WeatherType.fromRaw(save.weather).name
        return mapOf(
            "hunger" to finiteStat(save.hunger, 85.0),
            "sleep" to finiteStat(save.sleep, 85.0),
            "hygiene" to finiteStat(save.hygiene, 85.0),
            "happiness" to finiteStat(save.happiness, 80.0),
            "energy" to finiteStat(save.energy, 85.0),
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
            "ownedItemIds" to save.ownedItemIds.distinct().take(120),
            "ownedFurnitureIds" to save.ownedFurnitureIds.distinct().take(50),
            "storedFurnitureIds" to save.storedFurnitureIds.distinct().take(50),
            "lockedFurnitureIds" to save.lockedFurnitureIds.distinct().take(50),
            "furniturePositions" to save.furniturePositions.entries
                .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                .take(50)
                .associate { it.key.take(64) to it.value.take(32) },
            "furnitureCondition" to save.furnitureCondition.entries
                .filter { it.key.isNotBlank() }
                .take(50)
                .associate { it.key.take(64) to finiteStat(it.value, 100.0) },
            "fridgeSlots" to InventoryEngine.normalizeSlots(
                save.fridgeSlots,
                InventoryEngine.FRIDGE_CAPACITY,
            ).map { it.toFirestoreMap() },
            "backpackSlots" to InventoryEngine.normalizeSlots(
                save.backpackSlots,
                InventoryEngine.BACKPACK_CAPACITY,
            ).map { it.toFirestoreMap() },
            "doorCondition" to finiteStat(save.doorCondition, 100.0),
            "windowCondition" to finiteStat(save.windowCondition, 100.0),
            "windowBarsInstalled" to save.windowBarsInstalled,
            "windowReinforcedGlass" to save.windowReinforcedGlass,
            "lastTickEpochMs" to save.lastTickEpochMs.coerceAtLeast(0L),
            "dailyMissionDateKey" to save.dailyMissionDateKey.take(32),
            "dailyMissions" to save.dailyMissions.take(6).map { it.toFirestoreMap() },
            "dailyStreak" to save.dailyStreak.coerceIn(0L, 100_000L),
            "dailyAllClearBonusClaimed" to save.dailyAllClearBonusClaimed,
            "karma" to save.karma.coerceIn(-10_000L, 10_000_000L),
            "karmaLog" to save.karmaLog.take(10).map { it.take(120) },
            "streetCred" to save.streetCred.coerceIn(0L, 10_000_000L),
            "sprayedGraffitiIds" to save.sprayedGraffitiIds.distinct().take(40),
            "scrapsCollected" to save.scrapsCollected.coerceIn(0L, 100_000_000L),
            "scrapCategoryCounts" to save.scrapCategoryCounts.entries
                .filter { it.key.isNotBlank() && it.value >= 0L }
                .take(12)
                .associate { it.key.take(24) to it.value.coerceIn(0L, 100_000_000L) },
            "minigamesCompleted" to save.minigamesCompleted.coerceIn(0L, 10_000_000L),
            "claimedAchievementIds" to save.claimedAchievementIds.distinct().take(60),
            "claimedDealIds" to save.claimedDealIds.distinct().takeLast(50),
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
            "bumCollectorsCount" to save.bumCollectorsCount.coerceIn(0, 10),
            "raccoonCollectorsCount" to save.raccoonCollectorsCount.coerceIn(0, 10),
            "junkCartUpgradeLevel" to save.junkCartUpgradeLevel.coerceIn(1, 10),
            "pendingJunkCash" to save.pendingJunkCash.coerceIn(0L, 1_000_000L),
            "pendingJunkCount" to save.pendingJunkCount.coerceIn(0L, 1_000_000L),
            "lastJunkCollectEpochMs" to save.lastJunkCollectEpochMs.coerceAtLeast(0L),
            "territoryBlocks" to save.territoryBlocks.map { it.toFirestoreMap() },
            "lastTerritoryTickEpochMs" to save.lastTerritoryTickEpochMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    private fun finiteStat(value: Double, fallback: Double): Double =
        (if (value.isFinite()) value else fallback).coerceIn(0.0, 100.0)
}
