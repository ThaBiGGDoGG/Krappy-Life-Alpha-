package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.LaRadioStation
import com.example.data.CloudSaveOutcome
import com.example.data.CloudSaveSnapshot
import com.example.data.KrappyRepository
import com.example.data.LocalSaveBackupStore
import com.example.model.InventorySlot
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.MissionType
import com.example.model.ShopItem
import com.example.model.UiState
import com.example.model.WeatherType
import com.example.simulation.AchievementEngine
import com.example.simulation.BillboardData
import com.example.simulation.BillboardsEngine
import com.example.simulation.CrateEngine
import com.example.simulation.CrateOpenOutcome
import com.example.simulation.CrateTier
import com.example.simulation.DailyMissionEngine
import com.example.simulation.DayNightCycleEngine
import com.example.simulation.DealRewardPayload
import com.example.simulation.DealsEngine
import com.example.simulation.DiscountDealOffer
import com.example.simulation.DoorDashEngine
import com.example.simulation.DoorDashOutcome
import com.example.simulation.DoorDashVisitState
import com.example.simulation.FireEscapeStage
import com.example.simulation.IdleJunkCollectorEngine
import com.example.simulation.InventoryContainer
import com.example.simulation.InventoryEngine
import com.example.simulation.KarmaEngine
import com.example.simulation.NeighborChoice
import com.example.simulation.NeighborOutcome
import com.example.simulation.NeighborVisitEngine
import com.example.simulation.NeighborVisitState
import com.example.simulation.MoralDilemmaEngine
import com.example.simulation.MoralDilemmaOutcome
import com.example.simulation.MoralDilemmaState
import com.example.simulation.UrbanEncounterChoice
import com.example.simulation.UrbanEncounterEngine
import com.example.simulation.UrbanEncounterOutcome
import com.example.simulation.UrbanEncounterState
import com.example.simulation.PoliceChoice
import com.example.simulation.PoliceEvasionMode
import com.example.simulation.PoliceEvasionState
import com.example.simulation.PoliceInspectionEngine
import com.example.simulation.PoliceOutcome
import com.example.simulation.PolicePursuitEngine
import com.example.simulation.PoliceScannerEngine
import com.example.simulation.PoliceScannerState
import com.example.simulation.PoliceVisitState
import com.example.simulation.ProceduralStreetArtPiece
import com.example.simulation.ScavengedItem
import com.example.simulation.ScavengerEngine
import com.example.simulation.StorefrontEngine
import com.example.simulation.StreetArtEngine
import com.example.simulation.SurvivalEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SyncPhase(val label: String) {
    INITIALIZING("CONNECTING"),
    SYNCED("SYNCED"),
    SYNCING("SYNCING"),
    QUEUED_LOCAL("LOCAL QUEUE"),
    ERROR("SYNC ERROR"),
}

data class SyncEventEntry(
    val timestampEpochMs: Long,
    val message: String,
    val isError: Boolean = false,
)

data class CloudSyncStatus(
    val phase: SyncPhase = SyncPhase.INITIALIZING,
    val isCloudConnected: Boolean = false,
    val isRealtimeListenerActive: Boolean = false,
    val hasPendingLocalChanges: Boolean = false,
    val hasUnconfirmedServerWrites: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
    val lastAttemptEpochMs: Long? = null,
    val lastLocalBackupEpochMs: Long? = null,
    val localDayCount: Long = 0L,
    val cloudDayCount: Long = 0L,
    val localCoins: Long = 0L,
    val cloudCoins: Long = 0L,
    val localKarma: Long = 0L,
    val cloudKarma: Long = 0L,
    val lastLocalTickEpochMs: Long = 0L,
    val lastCloudTickEpochMs: Long = 0L,
    val totalSyncsThisSession: Int = 0,
    val retryCount: Int = 0,
    val lastErrorMessage: String? = null,
    val databaseId: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val rollbackGuardTriggered: Boolean = false,
    val recentEvents: List<SyncEventEntry> = emptyList(),
)

data class KrappySessionState(
    val isSleeping: Boolean = false,
    val isSittingOnChair: Boolean = false,
    val speechText: String = "YO. KEEP THE RENT PAID.",
    val speechExpiresAtMs: Long = 0L,
    val washBurstUntilMs: Long = 0L,
    val feedBurstUntilMs: Long = 0L,
    val statusBanner: String? = null,
    val weatherSecondsRemaining: Int = SurvivalEngine.WEATHER_PHASE_SECONDS,
    val dayCycleProgress: Float = DayNightCycleEngine.INITIAL_DAY_PROGRESS,
    val policeVisit: PoliceVisitState? = null,
    val policeEvasion: PoliceEvasionState = PoliceEvasionState(),
    val policeSpottedSeq: Long = 0L,
    val fireEscapeExitSeq: Long = 0L,
    val policeDepartedMessageUntilMs: Long = 0L,
    val doorDashVisit: DoorDashVisitState? = null,
    val neighborVisit: NeighborVisitState? = null,
    val urbanEncounter: UrbanEncounterState? = null,
    val activeMoralDilemma: MoralDilemmaState? = null,
    val doorKnockSeq: Long = 0L,
    val doorOpenSeq: Long = 0L,
    val doorShutSeq: Long = 0L,
    val doorKnockUntilMs: Long = 0L,
    val manualDoorOpen: Boolean = false,
    val windowHitSeq: Long = 0L,
    val windowHitAtMs: Long = 0L,
    val windowCrackSpots: List<String> = emptyList(),
    val windowPromptSeq: Long = 0L,
    val doorBreachSeq: Long = 0L,
    val doorBreachAtMs: Long = 0L,
    val doorPromptSeq: Long = 0L,
    val scannerState: PoliceScannerState = PoliceScannerState(),
    val boomboxPlaying: Boolean = false,
    val boomboxStationIndex: Int = 0,
    val looseBricksCount: Int = 0,
    val globalTvPlatform: String = "YouTube",
    val globalTvUrl: String = "https://www.youtube.com/embed/jfKfPfyJRdk",
    val billboards: List<BillboardData> = BillboardsEngine.BILLBOARDS,
    val serverAnnouncementTicker: String? = null,
    val furnitureDropSeq: Long = 0L,
    val lastDroppedFurnitureId: String? = null,
    val fridgeWalkRequestSeq: Long = 0L,
    val droppedFoodSeq: Long = 0L,
    val droppedFoodItemId: String? = null,
    val eatingItemSeq: Long = 0L,
    val eatingItemId: String? = null,
    val lastConsumedItemName: String? = null,
    val wallArtSpots: List<ProceduralStreetArtPiece> = StreetArtEngine.generateWallArtBatch(batchSeed = 2406L, includeCount = 5),
    val isTagModeActive: Boolean = false,
    val activeTaggingSpotId: String? = null,
    val vandalismRisk: Float = 0f,
    val lastTagStrokeAtMs: Long = 0L,
    val vandalismAlertSeq: Long = 0L,
    val territoryLossAlertSeq: Long = 0L,
    val lastCrateOutcome: CrateOpenOutcome? = null,
    val recentJunkFinds: List<String> = emptyList(),
    val lastJunkFoundAtMs: Long = 0L,
)

class KrappyViewModel(
    private val repository: KrappyRepository,
    private val currentUserId: String,
    val catalog: List<ShopItem>,
    private val backupStore: LocalSaveBackupStore? = null,
    val userEmail: String = "",
) : ViewModel() {

    private val _localSave = MutableStateFlow<KrappySave?>(null)
    val localSave: StateFlow<KrappySave?> = _localSave.asStateFlow()

    private val _session = MutableStateFlow(KrappySessionState())
    val session: StateFlow<KrappySessionState> = _session.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)

    private val cachedSyncMeta = backupStore?.loadSyncMetadata(currentUserId)
    private val _syncStatus = MutableStateFlow(
        CloudSyncStatus(
            phase = if (cachedSyncMeta?.pendingCloudSync == true) SyncPhase.QUEUED_LOCAL else SyncPhase.INITIALIZING,
            hasPendingLocalChanges = cachedSyncMeta?.pendingCloudSync ?: false,
            lastSyncedEpochMs = cachedSyncMeta?.lastSyncedEpochMs,
            cloudDayCount = cachedSyncMeta?.lastCloudDayCount ?: 0L,
            lastErrorMessage = cachedSyncMeta?.lastSyncError,
            databaseId = repository.databaseId,
            userId = currentUserId,
            userEmail = userEmail,
        )
    )
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    val saveStreamState: StateFlow<UiState<KrappySave>> = combine(
        _localSave,
        _initError,
    ) { local, initErr ->
        when {
            local != null -> UiState.Success(local)
            initErr != null -> UiState.Error(initErr)
            else -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    private val syncMutex = Mutex()
    private val syncSignal = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    @Volatile
    private var hasDirtyLocalChanges = cachedSyncMeta?.pendingCloudSync ?: false
    @Volatile
    private var sessionScannerSeeded = false
    @Volatile
    private var hasObservedRemoteSnapshot = false

    private var cloudObserveJob: Job? = null
    private var syncWorkerJob: Job? = null
    private var retrySyncJob: Job? = null
    private var simJob: Job? = null
    private var ticksSinceSync = 0
    private var weatherCycleIndex = 0
    private var sleepSecondAccum = 0
    private var policeVisitCountdownSec = 55
    private var policeVisitCounter = 0L
    private var doorDashCountdownSec = 32
    private var doorDashCounter = 0L
    private var neighborCountdownSec = 44
    private var neighborCounter = 0L
    private var urbanEncounterCountdownSec = 50
    private var urbanEncounterCounter = 0L
    private var moralDilemmaCountdownSec = 65
    private var moralDilemmaCounter = 0L
    private var simTickCount = 0L
    private var recentDisturbanceBurst = 0
    private var lifeThoughtCountdownSec = 12
    private var autonomousChairRestSec = 0
    private var brickThrowCountdownSec = 38
    private var lastPoseRelaxAtMs = 0L
    private var autoFridgeWalkCooldownSec = 10
    private var explicitFridgeWalkPending = false
    private var idleJunkProgressCarry = 0.0

    init {
        hydrateFromLocalBackupIfAvailable()
        startSyncWorker()
        observeCloudSave()
        retryCloudInit()
        startSimulationLoop()
    }

    private fun hydrateFromLocalBackupIfAvailable() {
        val localBackup = backupStore?.loadBackup(currentUserId) ?: return
        val hydrated = applyOfflineElapsed(localBackup.save)
        hasDirtyLocalChanges = true
        applyHydratedSaveToSessionAndState(hydrated)
        _syncStatus.update {
            it.copy(
                lastLocalBackupEpochMs = localBackup.savedAtEpochMs,
                localDayCount = hydrated.dayCount,
                localCoins = hydrated.coins,
                localKarma = hydrated.karma,
                lastLocalTickEpochMs = hydrated.lastTickEpochMs,
                hasPendingLocalChanges = true,
                recentEvents = prependSyncEvent(
                    it.recentEvents,
                    SyncEventEntry(
                        timestampEpochMs = System.currentTimeMillis(),
                        message = "Loaded local checkpoint (Day ${hydrated.dayCount}); verifying with cloud...",
                    ),
                ),
            )
        }
        syncSignal.tryEmit(Unit)
    }

    private fun applyHydratedSaveToSessionAndState(hydrated: KrappySave) {
        _initError.value = null
        val matchedWeatherIdx = WEATHER_ROTATION.indexOf(WeatherType.fromRaw(hydrated.weather))
        if (matchedWeatherIdx >= 0) {
            weatherCycleIndex = matchedWeatherIdx
        }
        if (!sessionScannerSeeded) {
            sessionScannerSeeded = true
            _session.update { sess ->
                val owned = PoliceScannerEngine.isOwned(hydrated) || hydrated.proScannerUnlocked
                val manualOff = hydrated.scannerManualPowerOff
                sess.copy(
                    scannerState = sess.scannerState.copy(
                        isOwned = owned,
                        isPowerOn = if (hydrated.proScannerUnlocked) !manualOff else (owned && !manualOff),
                        manualPowerOff = manualOff,
                        battery = if (hydrated.proScannerUnlocked) 100.0 else sess.scannerState.battery,
                    ),
                )
            }
        }
        _localSave.value = hydrated
    }

    private fun observeCloudSave() {
        cloudObserveJob?.cancel()
        cloudObserveJob = viewModelScope.launch {
            var backoffMs = 2000L
            while (true) {
                try {
                    repository.observeSaveWithMetadata(currentUserId).collect { snapshot ->
                        backoffMs = 2000L
                        handleCloudSnapshot(snapshot)
                    }
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (error: Exception) {
                    val firestoreError = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    val rootError = firestoreError ?: error
                    val msg = rootError.localizedMessage ?: "Failed to observe Cloud Firestore"
                    Log.w(TAG, "Cloud snapshot listener interrupted", rootError)
                    if (_localSave.value == null) {
                        _initError.value = msg
                    }
                    _syncStatus.update {
                        it.copy(
                            phase = SyncPhase.ERROR,
                            isCloudConnected = false,
                            isRealtimeListenerActive = false,
                            lastErrorMessage = msg,
                            recentEvents = prependSyncEvent(
                                it.recentEvents,
                                SyncEventEntry(System.currentTimeMillis(), "Listener error: $msg", isError = true),
                            ),
                        )
                    }
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2L).coerceAtMost(20_000L)
                }
            }
        }
    }

    private fun handleCloudSnapshot(snapshot: CloudSaveSnapshot) {
        val now = snapshot.observedAtEpochMs
        val remote = snapshot.save
        val currentLocal = _localSave.value

        if (remote == null) {
            _syncStatus.update {
                it.copy(
                    isRealtimeListenerActive = true,
                    isCloudConnected = !snapshot.isFromCache,
                    hasUnconfirmedServerWrites = snapshot.hasPendingWrites,
                )
            }
            if (currentLocal != null) {
                // Local checkpoint exists while cloud doc is missing — push local immediately.
                hasDirtyLocalChanges = true
                syncSignal.tryEmit(Unit)
            }
            return
        }

        val initialRemoteObservation = !hasObservedRemoteSnapshot
        hasObservedRemoteSnapshot = true
        _initError.value = null

        var adoptedSave = currentLocal
        var triggeredRollbackGuard = false
        var guardEventMsg: String? = null

        if (currentLocal == null) {
            val hydrated = applyOfflineElapsed(remote)
            applyHydratedSaveToSessionAndState(hydrated)
            backupStore?.saveBackup(currentUserId, hydrated, pendingSync = false, commitImmediately = false)
            adoptedSave = hydrated
            guardEventMsg = if (snapshot.isFromCache) {
                "Loaded Day ${hydrated.dayCount} from offline Firestore cache"
            } else {
                "Synced Day ${hydrated.dayCount} from Cloud Firestore"
            }
        } else if (initialRemoteObservation) {
            val localAhead = isProgressStrictlyAhead(currentLocal, remote)
            val remoteAhead = isProgressStrictlyAhead(remote, currentLocal)
            if (localAhead && !remoteAhead) {
                // Keep newer local save (e.g. Day 106 vs stale cloud Day 104) and push to cloud immediately.
                triggeredRollbackGuard = true
                hasDirtyLocalChanges = true
                backupStore?.saveBackup(currentUserId, currentLocal, pendingSync = true, commitImmediately = true)
                syncSignal.tryEmit(Unit)
                guardEventMsg =
                    "Rollback prevented: kept local Day ${currentLocal.dayCount} over cloud Day ${remote.dayCount}; syncing up"
            } else if (remoteAhead && !hasDirtyLocalChanges) {
                val hydrated = applyOfflineElapsed(remote)
                applyHydratedSaveToSessionAndState(hydrated)
                backupStore?.saveBackup(currentUserId, hydrated, pendingSync = false, commitImmediately = false)
                adoptedSave = hydrated
                guardEventMsg = "Updated to newer cloud save (Day ${hydrated.dayCount})"
            }
        } else {
            // Live session update: accept remote only if another session pushed strictly newer day progress.
            val remoteSignificantlyAhead = remote.dayCount > currentLocal.dayCount ||
                (remote.dayCount == currentLocal.dayCount &&
                    !hasDirtyLocalChanges &&
                    remote.lastTickEpochMs > currentLocal.lastTickEpochMs + 30_000L &&
                    remote.totalEarned >= currentLocal.totalEarned)
            if (remoteSignificantlyAhead) {
                val hydrated = applyOfflineElapsed(remote)
                applyHydratedSaveToSessionAndState(hydrated)
                adoptedSave = hydrated
                guardEventMsg = "Applied newer cloud snapshot (Day ${hydrated.dayCount})"
            } else if (currentLocal.dayCount > remote.dayCount && !snapshot.isFromCache && !snapshot.hasPendingWrites) {
                triggeredRollbackGuard = true
                hasDirtyLocalChanges = true
                syncSignal.tryEmit(Unit)
            }
        }

        val serverConfirmedClean = !snapshot.isFromCache &&
            !snapshot.hasPendingWrites &&
            !hasDirtyLocalChanges &&
            !triggeredRollbackGuard &&
            remote.dayCount >= (adoptedSave?.dayCount ?: 0L)

        if (serverConfirmedClean) {
            backupStore?.markCloudSynced(
                userId = currentUserId,
                syncedEpochMs = now,
                cloudDayCount = remote.dayCount,
                commitImmediately = false,
            )
        }

        _syncStatus.update { status ->
            val nextEvents = if (guardEventMsg != null) {
                prependSyncEvent(status.recentEvents, SyncEventEntry(now, guardEventMsg))
            } else {
                status.recentEvents
            }
            val effectiveSyncedMs = if (serverConfirmedClean) now else status.lastSyncedEpochMs
            val nextPhase = when {
                triggeredRollbackGuard || hasDirtyLocalChanges || snapshot.hasPendingWrites -> {
                    if (status.phase == SyncPhase.SYNCING) SyncPhase.SYNCING else SyncPhase.QUEUED_LOCAL
                }
                serverConfirmedClean -> SyncPhase.SYNCED
                status.phase == SyncPhase.INITIALIZING -> SyncPhase.SYNCED
                else -> status.phase
            }
            status.copy(
                phase = nextPhase,
                isRealtimeListenerActive = true,
                isCloudConnected = !snapshot.isFromCache,
                hasPendingLocalChanges = hasDirtyLocalChanges || triggeredRollbackGuard,
                hasUnconfirmedServerWrites = snapshot.hasPendingWrites,
                lastSyncedEpochMs = effectiveSyncedMs,
                localDayCount = adoptedSave?.dayCount ?: status.localDayCount,
                cloudDayCount = remote.dayCount,
                localCoins = adoptedSave?.coins ?: status.localCoins,
                cloudCoins = remote.coins,
                localKarma = adoptedSave?.karma ?: status.localKarma,
                cloudKarma = remote.karma,
                lastLocalTickEpochMs = adoptedSave?.lastTickEpochMs ?: status.lastLocalTickEpochMs,
                lastCloudTickEpochMs = remote.lastTickEpochMs,
                lastErrorMessage = if (serverConfirmedClean) null else status.lastErrorMessage,
                rollbackGuardTriggered = status.rollbackGuardTriggered || triggeredRollbackGuard,
                recentEvents = nextEvents,
            )
        }
    }

    private fun isProgressStrictlyAhead(candidate: KrappySave, baseline: KrappySave): Boolean {
        if (candidate.dayCount != baseline.dayCount) {
            return candidate.dayCount > baseline.dayCount
        }
        if (candidate.totalEarned != baseline.totalEarned) {
            return candidate.totalEarned > baseline.totalEarned
        }
        if (candidate.highScore != baseline.highScore) {
            return candidate.highScore > baseline.highScore
        }
        return candidate.lastTickEpochMs > baseline.lastTickEpochMs + 2_000L
    }

    fun retryCloudInit() {
        _initError.value = null
        viewModelScope.launch {
            val initResult = repository.ensureInitialSave(currentUserId)
            initResult.onSuccess {
                if (_localSave.value != null && hasDirtyLocalChanges) {
                    syncSignal.tryEmit(Unit)
                }
            }.onFailure { e ->
                val msg = e.localizedMessage ?: "Failed to initialize cloud save"
                if (_localSave.value == null) {
                    _initError.value = msg
                }
                _syncStatus.update {
                    it.copy(
                        phase = SyncPhase.ERROR,
                        lastErrorMessage = msg,
                        recentEvents = prependSyncEvent(
                            it.recentEvents,
                            SyncEventEntry(System.currentTimeMillis(), "Cloud init failed: $msg", isError = true),
                        ),
                    )
                }
                _session.update { it.copy(statusBanner = "Cloud sync error: $msg") }
            }
        }
    }

    private fun applyOfflineElapsed(remote: KrappySave): KrappySave {
        val now = System.currentTimeMillis()
        val withMissions = DailyMissionEngine.ensureDailyMissions(remote, now)
        val withScanner = if (!withMissions.ownedItemIds.contains(PoliceScannerEngine.SCANNER_ITEM_ID)) {
            withMissions.copy(ownedItemIds = withMissions.ownedItemIds + PoliceScannerEngine.SCANNER_ITEM_ID)
        } else {
            withMissions
        }
        val isLegacyNoFridge = !withScanner.ownedFurnitureIds.contains("furn_mini_fridge") &&
            withScanner.fridgeSlots.isEmpty()
        val migratedFurniture = if (!withScanner.ownedFurnitureIds.contains("furn_mini_fridge")) {
            withScanner.ownedFurnitureIds + "furn_mini_fridge"
        } else {
            withScanner.ownedFurnitureIds
        }
        val migratedConds = if (!withScanner.furnitureCondition.containsKey("furn_mini_fridge")) {
            withScanner.furnitureCondition + ("furn_mini_fridge" to 100.0)
        } else {
            withScanner.furnitureCondition
        }
        val migratedFridge = if (isLegacyNoFridge) {
            KrappySave.DEFAULT_FRIDGE_SLOTS
        } else {
            InventoryEngine.normalizeSlots(withScanner.fridgeSlots, InventoryEngine.FRIDGE_CAPACITY)
        }
        val migratedBackpack = if (isLegacyNoFridge && withScanner.backpackSlots.isEmpty()) {
            KrappySave.DEFAULT_BACKPACK_SLOTS
        } else {
            InventoryEngine.normalizeSlots(withScanner.backpackSlots, InventoryEngine.BACKPACK_CAPACITY)
        }
        val activePlacedIds = (listOf("furn_broken_chair") + migratedFurniture)
            .distinct()
            .filterNot { withScanner.storedFurnitureIds.contains(it) }
        val locked = (withScanner.lockedFurnitureIds + activePlacedIds).distinct()

        val normalized = withScanner.copy(
            ownedFurnitureIds = migratedFurniture,
            furnitureCondition = migratedConds,
            fridgeSlots = migratedFridge,
            backpackSlots = migratedBackpack,
            lockedFurnitureIds = locked,
        )
        if (normalized.lastTickEpochMs <= 0L) return normalized.copy(lastTickEpochMs = now)
        val elapsedSec = ((now - normalized.lastTickEpochMs) / 1000.0).coerceIn(0.0, 600.0)
        val tickedSurvival = SurvivalEngine.tickSurvival(
            save = normalized,
            dtSeconds = elapsedSec,
            isSleeping = false,
            isSittingOnChair = false,
            nowEpochMs = now,
        )
        val offlineJunkSec = ((now - normalized.lastTickEpochMs) / 1000.0).coerceIn(0.0, 3600.0)
        val junkTick = IdleJunkCollectorEngine.tickIdleCollectors(
            save = tickedSurvival,
            elapsedSec = offlineJunkSec,
            progressCarry = 0.0,
            nowEpochMs = now,
        )
        if (junkTick.finds.isNotEmpty()) {
            _session.update { s ->
                val newLines = junkTick.finds.map { it.formatLine() }
                s.copy(
                    recentJunkFinds = (newLines + s.recentJunkFinds).take(10),
                    lastJunkFoundAtMs = now,
                )
            }
        }
        val initBlocks = com.example.simulation.TerritoryEngine.ensureInitialized(junkTick.updatedSave.territoryBlocks)
        val offlineTerritoryTick = com.example.simulation.TerritoryEngine.tickTerritoryIncome(
            blocks = initBlocks,
            lastTickEpochMs = if (junkTick.updatedSave.lastTerritoryTickEpochMs > 0L) junkTick.updatedSave.lastTerritoryTickEpochMs else normalized.lastTickEpochMs,
            nowEpochMs = now,
        )
        return junkTick.updatedSave.copy(
            territoryBlocks = offlineTerritoryTick.updatedBlocks,
            lastTerritoryTickEpochMs = now,
        )
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            var lastLoopEpochMs = System.currentTimeMillis()
            while (true) {
                delay(1000L)
                val current = _localSave.value ?: continue
                val now = System.currentTimeMillis()
                val dtLoopSec = ((now - lastLoopEpochMs) / 1000L).toInt().coerceIn(1, 30)
                lastLoopEpochMs = now
                val sess = _session.value

                // Interactive Moral Survival Dilemma pauses idle progress until the dilemma is resolved!
                if (sess.activeMoralDilemma != null && !sess.activeMoralDilemma.isResolved) {
                    lastLoopEpochMs = now
                    continue
                }

                // Advance weather every 120 seconds (2 min per phase -> 10 min per full 5-phase day)
                var nextWeather = current.weather
                var nextDay = current.dayCount
                var nextWeatherSec = sess.weatherSecondsRemaining - 1
                var bannerMsg: String? = sess.statusBanner
                var speechMsg = sess.speechText
                var speechExp = sess.speechExpiresAtMs

                if (nextWeatherSec <= 0) {
                    nextWeatherSec = SurvivalEngine.WEATHER_PHASE_SECONDS
                    weatherCycleIndex = (weatherCycleIndex + 1) % WEATHER_ROTATION.size
                    val newWeather = WEATHER_ROTATION[weatherCycleIndex]
                    nextWeather = newWeather.name
                    if (weatherCycleIndex == 0) {
                        nextDay += 1L
                    }
                    speechMsg = when (newWeather) {
                        WeatherType.RAIN -> "UGHH, LA RAIN AGAIN..."
                        WeatherType.STORM -> "THUNDER RATTLIN' THE 6TH ST GLASS!"
                        WeatherType.SMOG -> "DTLA SMOG FEELS THICK OUT THERE."
                        WeatherType.SUNNY -> "SOCAL SUNLIGHT! NOT BAD TODAY."
                        WeatherType.CLEAR -> "CHILL NIGHT ON E 6TH ST."
                    }
                    speechExp = now + 7000L
                    bannerMsg = "WEATHER: ${newWeather.label} (${newWeather.effectSummary})"
                }

                var ticked = SurvivalEngine.tickSurvival(
                    save = DailyMissionEngine.ensureDailyMissions(
                        current.copy(weather = nextWeather, dayCount = nextDay),
                        nowEpochMs = now,
                    ),
                    dtSeconds = 1.0,
                    isSleeping = sess.isSleeping,
                    isSittingOnChair = sess.isSittingOnChair,
                    nowEpochMs = now,
                    catalog = catalog,
                )

                // Passive urban bum & stray raccoon idle junk collection tick
                val junkTickOutcome = IdleJunkCollectorEngine.tickIdleCollectors(
                    save = ticked,
                    elapsedSec = dtLoopSec.toDouble(),
                    progressCarry = idleJunkProgressCarry,
                    nowEpochMs = now,
                )
                idleJunkProgressCarry = junkTickOutcome.nextProgressCarry
                ticked = junkTickOutcome.updatedSave
                val nextRecentJunkFinds = if (junkTickOutcome.finds.isNotEmpty()) {
                    (junkTickOutcome.finds.map { it.formatLine() } + sess.recentJunkFinds).take(10)
                } else {
                    sess.recentJunkFinds
                }
                val nextJunkFoundAtMs = if (junkTickOutcome.finds.isNotEmpty()) now else sess.lastJunkFoundAtMs

                // Gang Territory passive income tick
                val initializedBlocks = com.example.simulation.TerritoryEngine.ensureInitialized(ticked.territoryBlocks)
                val territoryTick = com.example.simulation.TerritoryEngine.tickTerritoryIncome(
                    blocks = initializedBlocks,
                    lastTickEpochMs = if (ticked.lastTerritoryTickEpochMs > 0L) ticked.lastTerritoryTickEpochMs else now - (dtLoopSec * 1000L).toLong(),
                    nowEpochMs = now,
                )
                ticked = ticked.copy(
                    territoryBlocks = territoryTick.updatedBlocks,
                    lastTerritoryTickEpochMs = now,
                )

                // Track time-based daily missions
                if (sess.isSleeping) {
                    sleepSecondAccum += 1
                    if (sleepSecondAccum >= DailyMissionEngine.SLEEP_SECONDS_PER_HOUR) {
                        sleepSecondAccum = 0
                        ticked = DailyMissionEngine.advanceProgress(ticked, MissionType.SLEEP_HOURS, 1L)
                    }
                }
                if (sess.isSittingOnChair) {
                    ticked = DailyMissionEngine.advanceProgress(ticked, MissionType.CHAIR_REST, 1L)
                }
                if (ticked.happiness >= 70.0) {
                    ticked = DailyMissionEngine.advanceProgress(ticked, MissionType.KEEP_MOOD_UP, 1L)
                }

                // Wake up automatically once Sleep reaches 100
                val stillSleeping = if (sess.isSleeping && ticked.sleep >= 99.5) {
                    speechMsg = "AIGHT, BACK UP ON MY FEET."
                    speechExp = now + 7000L
                    false
                } else {
                    sess.isSleeping
                }

                // Natural autonomous living breaks & slice-of-life thoughts
                var nextSittingOnChair = sess.isSittingOnChair
                var nextFridgeWalkSeq = sess.fridgeWalkRequestSeq
                if (autoFridgeWalkCooldownSec > 0) autoFridgeWalkCooldownSec -= dtLoopSec
                val fridgePlaced = "furn_mini_fridge" in ticked.ownedFurnitureIds &&
                    "furn_mini_fridge" !in ticked.storedFurnitureIds
                val hasFridgeFood = InventoryEngine.findBestFoodIndex(ticked.fridgeSlots, catalog) != null

                if (now > speechExp && !stillSleeping && !SurvivalEngine.isKnockedOut(ticked)) {
                    val urgentAlert = when {
                        ticked.energy < 25.0 -> "RUNNING ON EMPTY... NEED FOOD OR A DRINK!"
                        ticked.hunger < 22.0 -> "MY STOMACH IS GROWLING!"
                        ticked.sleep < 22.0 -> "EYES... SO HEAVY..."
                        ticked.hygiene < 22.0 -> "NEED A SCRUB BADLY..."
                        else -> null
                    }
                    if (urgentAlert != null) {
                        speechMsg = urgentAlert
                        speechExp = now + 7000L
                    }
                }

                if (!stillSleeping &&
                    !SurvivalEngine.isKnockedOut(ticked) &&
                    !nextSittingOnChair &&
                    autoFridgeWalkCooldownSec <= 0 &&
                    fridgePlaced &&
                    hasFridgeFood &&
                    (ticked.hunger < 42.0 || ticked.energy < 35.0)
                ) {
                    nextFridgeWalkSeq += 1L
                    autoFridgeWalkCooldownSec = 60
                    explicitFridgeWalkPending = true
                    speechMsg = "HEADIN' TO THE FRIDGE FOR A BITE!"
                    speechExp = now + 5000L
                } else if (now > speechExp && !stillSleeping && !SurvivalEngine.isKnockedOut(ticked)) {
                    if (nextSittingOnChair && autonomousChairRestSec > 0) {
                        autonomousChairRestSec--
                        if (autonomousChairRestSec <= 0 && ticked.energy >= 40.0) {
                            nextSittingOnChair = false
                            speechMsg = "AIGHT, STRETCHIN' THE LEGS."
                            speechExp = now + 7000L
                        }
                    } else if (!nextSittingOnChair &&
                        sess.policeVisit == null &&
                        sess.doorDashVisit == null &&
                        sess.neighborVisit == null
                    ) {
                        lifeThoughtCountdownSec--
                        if (lifeThoughtCountdownSec <= 0) {
                            lifeThoughtCountdownSec = 14 + (simTickCount % 9).toInt()
                            if ((ticked.energy < 42.0 || ticked.sleep < 42.0) && simTickCount % 3L == 0L) {
                                nextSittingOnChair = true
                                autonomousChairRestSec = 18
                                speechMsg = "FEET HURT... TAKIN' FIVE IN THE CHAIR."
                                speechExp = now + 7000L
                            } else {
                                speechMsg = pickSliceOfLifeThought(
                                    save = ticked,
                                    scannerOn = sess.scannerState.isPowerOn,
                                    tickCount = simTickCount,
                                )
                                speechExp = now + 7000L
                            }
                        }
                    }
                } else if (now > speechExp && SurvivalEngine.isKnockedOut(ticked)) {
                    speechMsg = "MAN... I'M WIPED OUT..."
                    speechExp = now + 7000L
                }

                // Police Inspection / SWAT Raids, Door Smash & Neighborhood Stoop Visits (mutually exclusive at doorway)
                var nextVisit = sess.policeVisit
                var nextDash = sess.doorDashVisit
                var nextNeighbor = sess.neighborVisit
                var nextEncounter = sess.urbanEncounter
                var nextMoralDilemma = sess.activeMoralDilemma
                var nextKnockSeq = sess.doorKnockSeq
                var nextOpenSeq = sess.doorOpenSeq
                var nextShutSeq = sess.doorShutSeq
                var nextKnockUntil = sess.doorKnockUntilMs
                var nextManualDoorOpen = sess.manualDoorOpen
                var nextWindowHitSeq = sess.windowHitSeq
                var nextWindowHitAtMs = sess.windowHitAtMs
                var nextCrackSpots = sess.windowCrackSpots
                var nextWindowPromptSeq = sess.windowPromptSeq
                var nextDoorBreachSeq = sess.doorBreachSeq
                var nextDoorBreachAtMs = sess.doorBreachAtMs
                var nextDoorPromptSeq = sess.doorPromptSeq

                if (ticked.windowCondition < 85.0 && nextCrackSpots.isEmpty()) {
                    nextCrackSpots = seedWindowSpotsForCondition(ticked.windowCondition)
                } else if (ticked.windowCondition >= 99.0 && nextCrackSpots.isNotEmpty()) {
                    nextCrackSpots = emptyList()
                }

                if (!SurvivalEngine.isKnockedOut(ticked) && !stillSleeping) {
                    brickThrowCountdownSec -= dtLoopSec
                    if (brickThrowCountdownSec <= 0) {
                        val beforeCond = ticked.windowCondition
                        ticked = SurvivalEngine.damageWindow(ticked, amount = 34.0)
                        val dmgTaken = (beforeCond - ticked.windowCondition).toInt()
                        nextWindowHitSeq += 1L
                        nextWindowHitAtMs = now
                        val winIdx = ((now + simTickCount * 7L) % 3L).toInt()
                        val nx = (0.18 + ((now % 63L) / 100.0)).coerceIn(0.18, 0.82)
                        val ny = (0.20 + (((now / 7L) % 58L) / 100.0)).coerceIn(0.20, 0.78)
                        val spot = String.format(java.util.Locale.US, "%d:%.2f,%.2f", winIdx, nx, ny)
                        nextCrackSpots = (nextCrackSpots + spot).takeLast(14)
                        val upgraded = ticked.windowBarsInstalled || ticked.windowReinforcedGlass
                        speechMsg = if (upgraded) {
                            "CLANG! WINDOW UPGRADES BLOCKED MOST OF THAT BRICK!"
                        } else {
                            "YO! SOMEBODY JUST CHUCKED A BRICK THROUGH WINDOW ${winIdx + 1}!"
                        }
                        speechExp = now + 7000L
                        bannerMsg = if (upgraded) {
                            "BRICK DEFLECTED BY SECURITY AT WINDOW #${winIdx + 1} (-$dmgTaken%, ${ticked.windowCondition.toInt()}%)"
                        } else {
                            "STREET BRICK HIT WINDOW #${winIdx + 1}! (${ticked.windowCondition.toInt()}% INTACT)"
                        }
                        brickThrowCountdownSec = 36 + (simTickCount % 21).toInt()
                    }
                }

                // Always tick active doorway visit timers so alert windows strictly close when timer ends
                var nextEvasion = sess.policeEvasion
                if (nextVisit != null) {
                    val rem = nextVisit.secondsRemaining - dtLoopSec
                    if (!nextVisit.resolved && nextEvasion.mode == PoliceEvasionMode.FLEEING_FIRE_ESCAPE) {
                        // Keep visit active until the fire escape street chase reaches door or bust
                        nextVisit = nextVisit.copy(secondsRemaining = rem.coerceAtLeast(1))
                    } else if (rem <= 0) {
                        if (!nextVisit.resolved) {
                            val outcome = if (nextEvasion.mode == PoliceEvasionMode.HIDING_IN_APT) {
                                PoliceInspectionEngine.resolveStealthSuccess(
                                    save = ticked,
                                    isSwatRaid = nextVisit.isSwatRaid,
                                )
                            } else {
                                PoliceInspectionEngine.resolveTimeout(
                                    save = ticked,
                                    disturbanceCount = nextVisit.disturbanceCount,
                                    isSwatRaid = nextVisit.isSwatRaid,
                                    catalog = catalog,
                                )
                            }
                            ticked = outcome.updatedSave.copy(lastTickEpochMs = now)
                            speechMsg = outcome.krappyReply
                            speechExp = now + 7000L
                            bannerMsg = outcome.statusBanner
                            if (!nextVisit.doorOpened) nextOpenSeq += 1L
                            if (outcome.kickedDoorIn) {
                                nextDoorBreachSeq += 1L
                                nextDoorBreachAtMs = now
                                nextDoorPromptSeq += 1L
                            }
                            nextEvasion = PoliceEvasionState()
                            nextVisit = nextVisit.copy(
                                officerLine = outcome.officerReply,
                                secondsRemaining = if (outcome.kickedDoorIn) 10 else 5,
                                doorOpened = true,
                                resolved = true,
                                kickedDoorIn = outcome.kickedDoorIn,
                            )
                        } else {
                            nextVisit = null
                            nextEvasion = PoliceEvasionState()
                            nextShutSeq += 1L
                            policeVisitCountdownSec = if (ticked.karma < 0L) 75 else 105
                        }
                    } else {
                        nextVisit = nextVisit.copy(secondsRemaining = rem)
                    }
                } else if (nextDash != null) {
                    val rem = nextDash.secondsRemaining - dtLoopSec
                    if (rem <= 0) {
                        if (!nextDash.resolved) {
                            val outcome = DoorDashEngine.resolveTimeout(ticked)
                            speechMsg = outcome.krappyReply
                            speechExp = now + 7000L
                            bannerMsg = outcome.statusBanner
                            if (!nextDash.doorOpened) nextOpenSeq += 1L
                            nextDash = nextDash.copy(
                                dasherLine = outcome.dasherReply,
                                secondsRemaining = 3,
                                doorOpened = true,
                                resolved = true,
                            )
                        } else {
                            nextDash = null
                            nextShutSeq += 1L
                            doorDashCountdownSec = 76
                        }
                    } else {
                        nextDash = nextDash.copy(secondsRemaining = rem)
                    }
                } else if (nextNeighbor != null) {
                    val rem = nextNeighbor.secondsRemaining - dtLoopSec
                    if (rem <= 0) {
                        if (!nextNeighbor.resolved) {
                            val outcome = NeighborVisitEngine.resolveTimeout(ticked, nextNeighbor)
                            speechMsg = outcome.krappyReply
                            speechExp = now + 7000L
                            bannerMsg = outcome.statusBanner
                            if (!nextNeighbor.doorOpened) nextOpenSeq += 1L
                            nextNeighbor = nextNeighbor.copy(
                                greetingLine = outcome.neighborReply,
                                secondsRemaining = 3,
                                doorOpened = true,
                                resolved = true,
                            )
                        } else {
                            nextNeighbor = null
                            nextShutSeq += 1L
                            neighborCountdownSec = 68
                        }
                    } else {
                        nextNeighbor = nextNeighbor.copy(secondsRemaining = rem)
                    }
                } else {
                    if (nextEncounter != null) {
                        val rem = nextEncounter.secondsRemaining - dtLoopSec
                        if (rem <= 0) {
                            if (!nextEncounter.resolved) {
                                val outcome = UrbanEncounterEngine.resolveTimeout(ticked)
                                speechMsg = outcome.krappyReply
                                speechExp = now + 7000L
                                bannerMsg = outcome.statusBanner
                                nextEncounter = nextEncounter.copy(
                                    secondsRemaining = 3,
                                    resolved = true,
                                )
                            } else {
                                nextEncounter = null
                                urbanEncounterCountdownSec = 75
                            }
                        } else {
                            nextEncounter = nextEncounter.copy(secondsRemaining = rem)
                        }
                    } else if (!SurvivalEngine.isKnockedOut(ticked) && !stillSleeping) {
                        policeVisitCountdownSec -= dtLoopSec
                        doorDashCountdownSec -= dtLoopSec
                        neighborCountdownSec -= dtLoopSec
                        urbanEncounterCountdownSec -= dtLoopSec
                        moralDilemmaCountdownSec -= dtLoopSec
                        if (doorDashCountdownSec <= 0) {
                            doorDashCounter += 1L
                            nextDash = DoorDashEngine.createDelivery(
                                deliveryId = doorDashCounter,
                                didKrappyOrder = false,
                            )
                            nextManualDoorOpen = false
                            nextKnockSeq += 1L
                            nextKnockUntil = now + 2400L
                            bannerMsg = "DOOR SMASH: ${nextDash.dasherName} WITH ${nextDash.food.name.uppercase()}!"
                            speechMsg = "WHO'S KNOCKIN'? MIGHT BE DOOR SMASH!"
                            speechExp = now + 7000L
                            doorDashCountdownSec = 78
                            if (policeVisitCountdownSec < 18) policeVisitCountdownSec = 18
                            if (neighborCountdownSec < 18) neighborCountdownSec = 18
                            if (urbanEncounterCountdownSec < 18) urbanEncounterCountdownSec = 18
                            if (moralDilemmaCountdownSec < 18) moralDilemmaCountdownSec = 18
                        } else if (neighborCountdownSec <= 0) {
                            neighborCounter += 1L
                            nextNeighbor = NeighborVisitEngine.createVisit(neighborCounter)
                            nextManualDoorOpen = false
                            nextKnockSeq += 1L
                            nextKnockUntil = now + 2400L
                            bannerMsg = "KNOCK KNOCK: ${nextNeighbor.profile.name} AT THE DOOR!"
                            speechMsg = "SOMEBODY FROM 6TH ST AT THE DOOR..."
                            speechExp = now + 7000L
                            neighborCountdownSec = 68
                            if (policeVisitCountdownSec < 18) policeVisitCountdownSec = 18
                            if (doorDashCountdownSec < 18) doorDashCountdownSec = 18
                            if (urbanEncounterCountdownSec < 18) urbanEncounterCountdownSec = 18
                            if (moralDilemmaCountdownSec < 18) moralDilemmaCountdownSec = 18
                        } else if (policeVisitCountdownSec <= 0) {
                            policeVisitCounter += 1L
                            val swatChancePct = if (ticked.karma < 0L || recentDisturbanceBurst > 0) 45 else 28
                            val isSwat = ((now + simTickCount * 17L) % 100L) < swatChancePct
                            nextVisit = if (isSwat) {
                                PoliceInspectionEngine.createSwatRaid(ticked, policeVisitCounter)
                            } else {
                                PoliceInspectionEngine.createVisit(ticked, policeVisitCounter)
                            }
                            nextManualDoorOpen = false
                            nextKnockSeq += 1L
                            nextKnockUntil = now + 2400L
                            if (isSwat) {
                                bannerMsg = "SWAT RAID OUTSIDE 240 E 6TH: ${nextVisit.officerName}!"
                                speechMsg = "YO!! LAPD SWAT OUT ON 6TH ST?!"
                                speechExp = now + 7000L
                            } else {
                                bannerMsg = "KNOCK KNOCK: ${nextVisit.officerName} AT THE DOOR!"
                            }
                            policeVisitCountdownSec = if (ticked.karma < 0L) 78 else 105
                            if (doorDashCountdownSec < 18) doorDashCountdownSec = 18
                            if (neighborCountdownSec < 18) neighborCountdownSec = 18
                            if (urbanEncounterCountdownSec < 18) urbanEncounterCountdownSec = 18
                            if (moralDilemmaCountdownSec < 18) moralDilemmaCountdownSec = 18
                        } else if (urbanEncounterCountdownSec <= 0) {
                            urbanEncounterCounter += 1L
                            nextEncounter = UrbanEncounterEngine.createEncounter(urbanEncounterCounter)
                            bannerMsg = "URBAN ENCOUNTER: ${nextEncounter.scenario.title}!"
                            speechMsg = "SOMEONE OUTSIDE ON THE BLOCK..."
                            speechExp = now + 7000L
                            urbanEncounterCountdownSec = 85
                            if (policeVisitCountdownSec < 18) policeVisitCountdownSec = 18
                            if (doorDashCountdownSec < 18) doorDashCountdownSec = 18
                            if (neighborCountdownSec < 18) neighborCountdownSec = 18
                            if (moralDilemmaCountdownSec < 18) moralDilemmaCountdownSec = 18
                        } else if (moralDilemmaCountdownSec <= 0 && nextMoralDilemma == null) {
                            moralDilemmaCounter += 1L
                            nextMoralDilemma = MoralDilemmaEngine.createDilemma(moralDilemmaCounter)
                            bannerMsg = "MORAL DILEMMA: ${nextMoralDilemma.dilemma.title} [IDLE TIME PAUSED]"
                            speechMsg = "WAIT... WHAT'S HAPPENING OUT THERE?!"
                            speechExp = now + 7000L
                            moralDilemmaCountdownSec = 110 + (simTickCount % 35).toInt()
                            if (policeVisitCountdownSec < 20) policeVisitCountdownSec = 20
                            if (doorDashCountdownSec < 20) doorDashCountdownSec = 20
                            if (neighborCountdownSec < 20) neighborCountdownSec = 20
                            if (urbanEncounterCountdownSec < 20) urbanEncounterCountdownSec = 20
                        }
                    }
                }

                simTickCount += 1L
                if (recentDisturbanceBurst > 0) recentDisturbanceBurst -= 1

                val nextScanner = PoliceScannerEngine.tickScanner(
                    prev = sess.scannerState,
                    save = ticked,
                    isSleeping = stillSleeping,
                    policeVisit = nextVisit,
                    policeCountdownSec = policeVisitCountdownSec,
                    doorDashVisit = nextDash,
                    doorDashCountdownSec = doorDashCountdownSec,
                    recentDisturbanceBurst = recentDisturbanceBurst,
                    tickCount = simTickCount,
                )

                val nextDayCycle = DayNightCycleEngine.advanceCycle(
                    currentProgress = sess.dayCycleProgress,
                    dtSeconds = dtLoopSec.toDouble(),
                )

                if (nextVisit == null && nextEvasion.mode != PoliceEvasionMode.NONE) {
                    nextEvasion = PoliceEvasionState()
                }
                val isActivelyTagging = sess.isTagModeActive &&
                    sess.activeTaggingSpotId != null &&
                    (now - sess.lastTagStrokeAtMs) < 3500L
                val activeTagPiece = sess.wallArtSpots.firstOrNull { it.id == sess.activeTaggingSpotId }
                var nextVandalismRisk = StreetArtEngine.tickVandalismRisk(
                    currentRisk = sess.vandalismRisk,
                    isActivelyTagging = isActivelyTagging,
                    activePiece = activeTagPiece,
                    dtSeconds = dtLoopSec.toDouble(),
                )
                var nextVandalismAlertSeq = sess.vandalismAlertSeq
                if (nextVandalismRisk >= 55f && policeVisitCountdownSec > 8 && nextVisit == null) {
                    policeVisitCountdownSec = (policeVisitCountdownSec - dtLoopSec * 2).coerceAtLeast(3)
                }
                if (nextVandalismRisk >= 98f &&
                    nextVisit == null &&
                    nextDash == null &&
                    nextNeighbor == null &&
                    !SurvivalEngine.isKnockedOut(ticked) &&
                    !stillSleeping
                ) {
                    policeVisitCounter += 1L
                    val zoneDesc = activeTagPiece?.riskZone?.shortBadge ?: "6TH ST WALL"
                    nextVisit = PoliceInspectionEngine.createVandalismVisit(
                        visitId = policeVisitCounter,
                        zoneLabel = zoneDesc,
                    )
                    nextManualDoorOpen = false
                    nextKnockSeq += 1L
                    nextKnockUntil = now + 2600L
                    nextVandalismAlertSeq += 1L
                    nextVandalismRisk = 40f
                    recentDisturbanceBurst += 2
                    bannerMsg = "VANDALISM ALERT: ${nextVisit.officerName} OUTSIDE 240 E 6TH!"
                    speechMsg = "COPS SPOTTED MY FRESH TAG NEAR $zoneDesc!!"
                    speechExp = now + 7000L
                }

                val decayOutcome = StreetArtEngine.tickTerritoryDecay(
                    pieces = sess.wallArtSpots,
                    dtSeconds = dtLoopSec.toDouble(),
                    weather = WeatherType.fromRaw(ticked.weather),
                    activeSpotId = if (isActivelyTagging) sess.activeTaggingSpotId else null,
                    nowMs = now,
                )
                var nextTerritoryLossAlertSeq = sess.territoryLossAlertSeq
                if (decayOutcome.credPenalty > 0L) {
                    val actualLoss = minOf(ticked.streetCred, decayOutcome.credPenalty)
                    ticked = ticked.copy(
                        streetCred = (ticked.streetCred - actualLoss).coerceAtLeast(0L),
                        happiness = if (decayOutcome.rivalGang != null) {
                            (ticked.happiness - 2.5).coerceIn(0.0, 100.0)
                        } else {
                            ticked.happiness
                        },
                    )
                    val rival = decayOutcome.rivalGang
                    if (rival != null && decayOutcome.rivalTakeoverSpotTitle != null) {
                        nextTerritoryLossAlertSeq += 1L
                        bannerMsg = "${rival.gangName} PAINTED OVER ${decayOutcome.rivalTakeoverSpotTitle}! (-${actualLoss} CRED)"
                        speechMsg = "${rival.gangName} TOOK MY WALL!! GOTTA RE-TAG TURF!"
                        speechExp = now + 6000L
                    } else if (decayOutcome.fadedSpotTitle != null) {
                        nextTerritoryLossAlertSeq += 1L
                        bannerMsg = "${decayOutcome.fadedSpotTitle} FADED OUT! (-${actualLoss} CRED) RE-TAG WALL!"
                        speechMsg = "MY TAG FADED OFF THE BRICKS... NEED A RE-TAG!"
                        speechExp = now + 5500L
                    }
                }

                val dayAdvanced = ticked.dayCount > current.dayCount
                _localSave.value = ticked
                hasDirtyLocalChanges = true
                _syncStatus.update {
                    it.copy(
                        localDayCount = ticked.dayCount,
                        localCoins = ticked.coins,
                        localKarma = ticked.karma,
                        lastLocalTickEpochMs = ticked.lastTickEpochMs,
                        hasPendingLocalChanges = true,
                    )
                }
                _session.update { currentSess ->
                    currentSess.copy(
                        isSleeping = stillSleeping,
                        isSittingOnChair = nextSittingOnChair,
                        speechText = speechMsg,
                        speechExpiresAtMs = speechExp,
                        weatherSecondsRemaining = nextWeatherSec,
                        dayCycleProgress = nextDayCycle,
                        statusBanner = bannerMsg,
                        policeVisit = nextVisit,
                        policeEvasion = nextEvasion,
                        doorDashVisit = nextDash,
                        neighborVisit = nextNeighbor,
                        urbanEncounter = nextEncounter,
                        activeMoralDilemma = nextMoralDilemma,
                        doorKnockSeq = nextKnockSeq,
                        doorOpenSeq = nextOpenSeq,
                        doorShutSeq = nextShutSeq,
                        doorKnockUntilMs = nextKnockUntil,
                        manualDoorOpen = nextManualDoorOpen,
                        windowHitSeq = nextWindowHitSeq,
                        windowHitAtMs = nextWindowHitAtMs,
                        windowCrackSpots = nextCrackSpots,
                        windowPromptSeq = nextWindowPromptSeq,
                        doorBreachSeq = nextDoorBreachSeq,
                        doorBreachAtMs = nextDoorBreachAtMs,
                        doorPromptSeq = nextDoorPromptSeq,
                        scannerState = nextScanner,
                        fridgeWalkRequestSeq = nextFridgeWalkSeq,
                        wallArtSpots = decayOutcome.updatedPieces,
                        vandalismRisk = nextVandalismRisk,
                        vandalismAlertSeq = nextVandalismAlertSeq,
                        territoryLossAlertSeq = nextTerritoryLossAlertSeq,
                        activeTaggingSpotId = if (isActivelyTagging) currentSess.activeTaggingSpotId else null,
                        recentJunkFinds = nextRecentJunkFinds,
                        lastJunkFoundAtMs = nextJunkFoundAtMs,
                    )
                }

                ticksSinceSync++
                if (dayAdvanced || ticksSinceSync >= 5) {
                    ticksSinceSync = 0
                    backupStore?.saveBackup(
                        userId = currentUserId,
                        save = ticked,
                        pendingSync = true,
                        commitImmediately = dayAdvanced,
                    )
                    _syncStatus.update { it.copy(lastLocalBackupEpochMs = now) }
                    syncSignal.tryEmit(Unit)
                }
            }
        }
    }

    private fun startSyncWorker() {
        syncWorkerJob?.cancel()
        syncWorkerJob = viewModelScope.launch {
            syncSignal.collect {
                executeSerializedSync(triggerLabel = "auto", verifyServer = false)
            }
        }
    }

    private suspend fun executeSerializedSync(
        triggerLabel: String,
        verifyServer: Boolean,
    ): Boolean = syncMutex.withLock {
        val snapshotToSync = _localSave.value ?: return@withLock false
        val attemptAt = System.currentTimeMillis()
        backupStore?.saveBackup(
            userId = currentUserId,
            save = snapshotToSync,
            pendingSync = true,
            commitImmediately = verifyServer,
        )
        _syncStatus.update {
            it.copy(
                phase = SyncPhase.SYNCING,
                lastAttemptEpochMs = attemptAt,
                lastLocalBackupEpochMs = attemptAt,
                localDayCount = snapshotToSync.dayCount,
                localCoins = snapshotToSync.coins,
                localKarma = snapshotToSync.karma,
                lastLocalTickEpochMs = snapshotToSync.lastTickEpochMs,
            )
        }

        val res = repository.saveProgress(
            userId = currentUserId,
            save = snapshotToSync,
            timeoutMs = if (verifyServer) 12_000L else 10_000L,
        )
        res.fold(
            onSuccess = { outcome ->
                when (outcome) {
                    is CloudSaveOutcome.ServerConfirmed -> {
                        val confirmedAt = if (verifyServer) {
                            val verified = repository.verifyServerSave(currentUserId).getOrNull()
                            System.currentTimeMillis().also { ts ->
                                if (verified != null) {
                                    _syncStatus.update { s ->
                                        s.copy(
                                            cloudDayCount = verified.dayCount,
                                            cloudCoins = verified.coins,
                                            cloudKarma = verified.karma,
                                            lastCloudTickEpochMs = verified.lastTickEpochMs,
                                        )
                                    }
                                }
                            }
                        } else {
                            outcome.syncedAtEpochMs
                        }

                        val latestNow = _localSave.value
                        val newerChangesArrived = latestNow != null && (
                            latestNow.dayCount != snapshotToSync.dayCount ||
                                latestNow.coins != snapshotToSync.coins ||
                                latestNow.karma != snapshotToSync.karma ||
                                latestNow.lastTickEpochMs > snapshotToSync.lastTickEpochMs
                            )
                        hasDirtyLocalChanges = newerChangesArrived
                        if (!newerChangesArrived) {
                            backupStore?.markCloudSynced(
                                userId = currentUserId,
                                syncedEpochMs = confirmedAt,
                                cloudDayCount = snapshotToSync.dayCount,
                                commitImmediately = verifyServer,
                            )
                        }
                        retrySyncJob?.cancel()
                        _syncStatus.update { s ->
                            s.copy(
                                phase = if (newerChangesArrived) SyncPhase.QUEUED_LOCAL else SyncPhase.SYNCED,
                                isCloudConnected = true,
                                hasPendingLocalChanges = newerChangesArrived,
                                hasUnconfirmedServerWrites = false,
                                lastSyncedEpochMs = confirmedAt,
                                cloudDayCount = maxOf(s.cloudDayCount, snapshotToSync.dayCount),
                                cloudCoins = if (verifyServer) s.cloudCoins else snapshotToSync.coins,
                                cloudKarma = if (verifyServer) s.cloudKarma else snapshotToSync.karma,
                                lastCloudTickEpochMs = maxOf(s.lastCloudTickEpochMs, snapshotToSync.lastTickEpochMs),
                                totalSyncsThisSession = s.totalSyncsThisSession + 1,
                                retryCount = 0,
                                lastErrorMessage = null,
                                recentEvents = prependSyncEvent(
                                    s.recentEvents,
                                    SyncEventEntry(
                                        timestampEpochMs = confirmedAt,
                                        message = if (verifyServer) {
                                            "Force-sync verified on Cloud Firestore (Day ${snapshotToSync.dayCount})"
                                        } else {
                                            "Cloud synced Day ${snapshotToSync.dayCount} ($triggerLabel)"
                                        },
                                    ),
                                ),
                            )
                        }
                        _session.update { sess ->
                            val b = sess.statusBanner
                            if (b != null && (b.startsWith("Save failed:") || b.startsWith("Cloud sync error:"))) {
                                sess.copy(statusBanner = null)
                            } else {
                                sess
                            }
                        }
                        if (newerChangesArrived) {
                            syncSignal.tryEmit(Unit)
                        }
                        true
                    }
                    is CloudSaveOutcome.QueuedOffline -> {
                        hasDirtyLocalChanges = true
                        _syncStatus.update { s ->
                            s.copy(
                                phase = SyncPhase.QUEUED_LOCAL,
                                isCloudConnected = false,
                                hasPendingLocalChanges = true,
                                hasUnconfirmedServerWrites = true,
                                recentEvents = prependSyncEvent(
                                    s.recentEvents,
                                    SyncEventEntry(
                                        timestampEpochMs = outcome.queuedAtEpochMs,
                                        message = "Offline / slow server — Day ${snapshotToSync.dayCount} queued in local cache",
                                    ),
                                ),
                            )
                        }
                        scheduleSyncRetry(delayMs = 5_000L)
                        false
                    }
                }
            },
            onFailure = { e ->
                val msg = e.localizedMessage ?: "Failed to save to Cloud Firestore"
                hasDirtyLocalChanges = true
                backupStore?.markSyncError(currentUserId, msg, pendingSync = true)
                val nextAttemptCount = (_syncStatus.value.retryCount + 1)
                _syncStatus.update { s ->
                    s.copy(
                        phase = SyncPhase.ERROR,
                        hasPendingLocalChanges = true,
                        retryCount = nextAttemptCount,
                        lastErrorMessage = msg,
                        recentEvents = prependSyncEvent(
                            s.recentEvents,
                            SyncEventEntry(System.currentTimeMillis(), "Save error: $msg", isError = true),
                        ),
                    )
                }
                _session.update { it.copy(statusBanner = "Save failed: $msg") }
                val delayMs = (2_000L shl (nextAttemptCount - 1).coerceAtMost(4)).coerceAtMost(30_000L)
                scheduleSyncRetry(delayMs = delayMs)
                false
            },
        )
    }

    private fun scheduleSyncRetry(delayMs: Long) {
        retrySyncJob?.cancel()
        retrySyncJob = viewModelScope.launch {
            delay(delayMs)
            if (hasDirtyLocalChanges) {
                syncSignal.tryEmit(Unit)
            }
        }
    }

    private fun prependSyncEvent(
        existing: List<SyncEventEntry>,
        entry: SyncEventEntry,
    ): List<SyncEventEntry> = (listOf(entry) + existing).take(14)

    private fun syncToCloud(save: KrappySave, commitBackupNow: Boolean = false) {
        val now = System.currentTimeMillis()
        hasDirtyLocalChanges = true
        backupStore?.saveBackup(
            userId = currentUserId,
            save = save,
            pendingSync = true,
            commitImmediately = commitBackupNow,
        )
        _syncStatus.update {
            it.copy(
                lastLocalBackupEpochMs = now,
                localDayCount = save.dayCount,
                localCoins = save.coins,
                localKarma = save.karma,
                lastLocalTickEpochMs = save.lastTickEpochMs,
                hasPendingLocalChanges = true,
            )
        }
        syncSignal.tryEmit(Unit)
    }

    fun flushToCloud() {
        val current = _localSave.value ?: return
        val stamped = current.copy(lastTickEpochMs = System.currentTimeMillis())
        _localSave.value = stamped
        ticksSinceSync = 0
        syncToCloud(stamped, commitBackupNow = true)
    }

    fun requestSyncIfDirty() {
        if (hasDirtyLocalChanges || _syncStatus.value.phase != SyncPhase.SYNCED) {
            syncSignal.tryEmit(Unit)
        }
    }

    fun forceSyncNow() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val stamped = current.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        hasDirtyLocalChanges = true
        ticksSinceSync = 0
        _syncStatus.update {
            it.copy(
                phase = SyncPhase.SYNCING,
                recentEvents = prependSyncEvent(
                    it.recentEvents,
                    SyncEventEntry(now, "Manual force-sync started (Day ${stamped.dayCount})..."),
                ),
            )
        }
        viewModelScope.launch {
            repository.ensureInitialSave(currentUserId)
            val confirmed = executeSerializedSync(triggerLabel = "manual", verifyServer = true)
            _session.update {
                it.copy(
                    statusBanner = if (confirmed) {
                        "CLOUD SAVE VERIFIED • DAY ${stamped.dayCount}"
                    } else {
                        "SAVED LOCALLY • CLOUD RETRY QUEUED"
                    }
                )
            }
        }
    }

    suspend fun flushBeforeSignOut() {
        val current = _localSave.value ?: return
        val stamped = current.copy(lastTickEpochMs = System.currentTimeMillis())
        _localSave.value = stamped
        ticksSinceSync = 0
        backupStore?.saveBackup(currentUserId, stamped, pendingSync = true, commitImmediately = true)
        withContext(NonCancellable) {
            executeSerializedSync(triggerLabel = "signout", verifyServer = false)
        }
    }

    fun requestKrappyWalkToFridge() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (SurvivalEngine.isKnockedOut(current)) return
        val fridgePlaced = "furn_mini_fridge" in current.ownedFurnitureIds &&
            "furn_mini_fridge" !in current.storedFurnitureIds
        if (!fridgePlaced) {
            _session.update {
                it.copy(
                    statusBanner = "MINI FRIDGE IS IN STORAGE BOX — UNPACK IT FIRST!",
                    speechText = "FRIDGE IS PACKED AWAY! DROP IT IN THE ROOM!",
                    speechExpiresAtMs = now + 5000L,
                )
            }
            return
        }
        if (InventoryEngine.findBestFoodIndex(current.fridgeSlots, catalog) == null) {
            _session.update {
                it.copy(
                    statusBanner = "MINI FRIDGE IS EMPTY — BUY FOOD & DRINKS IN THE STORE!",
                    speechText = "FRIDGE IS EMPTY... NEED BODEGA GROCERIES!",
                    speechExpiresAtMs = now + 5500L,
                )
            }
            return
        }
        autoFridgeWalkCooldownSec = 16
        explicitFridgeWalkPending = true
        _session.update {
            it.copy(
                isSleeping = false,
                isSittingOnChair = false,
                fridgeWalkRequestSeq = it.fridgeWalkRequestSeq + 1L,
                speechText = "WALKIN' OVER TO THE FRIDGE!",
                speechExpiresAtMs = now + 4500L,
                statusBanner = "KRAPPY HEADED TO THE MINI FRIDGE...",
            )
        }
    }

    fun onKrappyArrivedAtFridge() {
        val current = _localSave.value ?: return
        val wasExplicit = explicitFridgeWalkPending
        explicitFridgeWalkPending = false
        val needsFood = current.hunger < 92.0 || current.energy < 92.0
        if (!wasExplicit && !needsFood) return
        val bestIdx = InventoryEngine.findBestFoodIndex(current.fridgeSlots, catalog)
        if (bestIdx != null) {
            consumeInventorySlot(InventoryContainer.FRIDGE, bestIdx)
        } else if (wasExplicit) {
            val now = System.currentTimeMillis()
            _session.update {
                it.copy(
                    speechText = "FRIDGE IS EMPTY... NEED BODEGA GROCERIES!",
                    speechExpiresAtMs = now + 5000L,
                    statusBanner = "MINI FRIDGE IS EMPTY — BUY FOOD & DRINKS IN THE STORE!",
                )
            }
        }
    }

    fun feedQuickSnack() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (current.hunger >= 99.9) {
            _session.update {
                it.copy(
                    speechText = "I'M STUFFED! CAN'T EAT ANYMORE!",
                    speechExpiresAtMs = now + 5000L,
                    statusBanner = "HUNGER IS 100% • CANNOT EAT UNTIL HUNGER DROPS!",
                )
            }
            return
        }
        val fridgePlaced = "furn_mini_fridge" in current.ownedFurnitureIds &&
            "furn_mini_fridge" !in current.storedFurnitureIds
        val fridgeFoodIdx = if (fridgePlaced) {
            InventoryEngine.findBestFoodIndex(current.fridgeSlots, catalog)
        } else {
            null
        }
        if (fridgeFoodIdx != null) {
            consumeInventorySlot(InventoryContainer.FRIDGE, fridgeFoodIdx)
            return
        }
        val bagFoodIdx = InventoryEngine.findBestFoodIndex(current.backpackSlots, catalog)
        if (bagFoodIdx != null) {
            consumeInventorySlot(InventoryContainer.BACKPACK, bagFoodIdx)
            return
        }
        val withMission = DailyMissionEngine.advanceProgress(
            SurvivalEngine.applyQuickFeed(current).copy(lastTickEpochMs = now),
            MissionType.FEED_TIMES,
            1L,
        )
        val updated = KarmaEngine.applyKarmaEvent(withMission, +2L, "Emergency nibble")
        _localSave.value = updated
        _session.update {
            it.copy(
                isSleeping = false,
                speechText = "FRIDGE IS DRY... NEED FOOD FROM STORE FOR REAL ENERGY!",
                speechExpiresAtMs = now + 6000L,
                feedBurstUntilMs = now + 1800L,
                statusBanner = "QUICK CRUMB (+HUNGER) • BUY FOOD/DRINKS AT STORE FOR ENERGY!",
            )
        }
        syncToCloud(updated)
    }

    fun sprayGraffitiTag(tagId: String) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.sprayGraffiti(current, tagId)?.copy(lastTickEpochMs = now) ?: return
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "SPRAYED GRAFFITI TAG! +STREET CRED",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "SPRAYED TAG • STREET CRED INCREASED",
            )
        }
        syncToCloud(updated)
    }

    fun sprayCustomGraffiti(design: com.example.model.CustomGraffitiDesign, context: android.content.Context? = null) {
        com.example.model.CustomGraffitiStore.saveDesign(context, design)
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.sprayGraffiti(current, design.id)?.copy(lastTickEpochMs = now)
        if (updated != null) {
            _localSave.value = updated
            _session.update {
                it.copy(
                    speechText = "FRESH PIXEL BURNER ON THE BRICK! +${design.streetCredBonus} CRED",
                    speechExpiresAtMs = now + 7000L,
                    statusBanner = "CUSTOM TAG SPRAYED • ${design.name.uppercase()} ON BRICK WALL",
                )
            }
            syncToCloud(updated)
        } else {
            _session.update {
                it.copy(statusBanner = "CANNOT SPRAY TAG — NEED $${design.cost} OR ALREADY ON WALL")
            }
        }
    }

    fun removeSprayedGraffiti(tagId: String) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.removeSprayedGraffiti(current, tagId).copy(lastTickEpochMs = now)
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "BUFFED WALL • REMOVED GRAFFITI TAG",
            )
        }
        syncToCloud(updated)
    }

    fun clearAllSprayedGraffiti() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.clearAllSprayedGraffiti(current).copy(lastTickEpochMs = now)
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "BUFFED THE WHOLE WALL CLEAN!",
                speechExpiresAtMs = now + 4000L,
                statusBanner = "ALL GRAFFITI WIPED CLEAN FROM APARTMENT BRICK WALL",
            )
        }
        syncToCloud(updated)
    }

    fun buyGraffitiSticker(stickerId: String): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.buyGraffitiSticker(current, stickerId)?.copy(lastTickEpochMs = now)
        if (updated == null) {
            _session.update {
                it.copy(statusBanner = "CANNOT BUY STICKER — CHECK CASH OR ALREADY OWNED")
            }
            return false
        }
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "COPPED A COLLECTIBLE STICKER FOR THE WALL!",
                speechExpiresAtMs = now + 5000L,
                statusBanner = "STICKER ADDED TO INVENTORY! APPLY IT ON YOUR WALL!",
            )
        }
        syncToCloud(updated)
        return true
    }

    fun applyGraffitiSticker(stickerId: String): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.applyGraffitiSticker(current, stickerId)?.copy(lastTickEpochMs = now) ?: return false
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "SLAPPED A PERMANENT VINYL STICKER ON THE WALL!",
                speechExpiresAtMs = now + 6000L,
                statusBanner = "STICKER APPLIED PERMANENTLY ON WALL (+CRED & COMFORT!)",
            )
        }
        syncToCloud(updated)
        return true
    }

    fun toggleTagMode() {
        setTagMode(!_session.value.isTagModeActive)
    }

    fun setTagMode(active: Boolean) {
        val now = System.currentTimeMillis()
        _session.update { sess ->
            sess.copy(
                isTagModeActive = active,
                isSleeping = if (active) false else sess.isSleeping,
                activeTaggingSpotId = if (active) sess.activeTaggingSpotId else null,
                speechText = if (active) {
                    "SPRAY CAN READY! SWIPE OVER WALL STENCILS FAST!"
                } else {
                    "STASHED THE SPRAY CAN."
                },
                speechExpiresAtMs = now + 4500L,
                statusBanner = if (active) {
                    "TAG MODE: SWIPE WALL ART STENCILS (WATCH BUSY-AREA RISK!)"
                } else {
                    sess.statusBanner
                },
            )
        }
    }

    fun regenerateWallArt() {
        val now = System.currentTimeMillis()
        val freshSpots = StreetArtEngine.generateWallArtBatch(batchSeed = now, includeCount = 5)
        _session.update { sess ->
            sess.copy(
                wallArtSpots = freshSpots,
                activeTaggingSpotId = null,
                speechText = "FRESH STREET ART STENCILS READY ON THE BRICK WALLS!",
                speechExpiresAtMs = now + 4500L,
                statusBanner = "NEW PROCEDURAL STREET ART GENERATED (5 WALL SPOTS)",
            )
        }
    }

    fun applyWallTagStroke(spotId: String, progressDelta: Float = 0.14f) {
        val current = _localSave.value ?: return
        if (SurvivalEngine.isKnockedOut(current)) return
        val now = System.currentTimeMillis()
        val sess = _session.value
        val hasActiveDoorwayEvent = sess.policeVisit != null ||
            sess.doorDashVisit != null ||
            sess.neighborVisit != null

        val outcome = StreetArtEngine.applySprayStroke(
            pieces = sess.wallArtSpots,
            spotId = spotId,
            progressDelta = progressDelta,
            currentVandalismRisk = sess.vandalismRisk,
            policeAlreadyActive = hasActiveDoorwayEvent,
        ) ?: return

        var updatedSave = current
        var nextBanner = sess.statusBanner
        var nextSpeech = sess.speechText
        var nextSpeechExp = sess.speechExpiresAtMs
        var nextVisit = sess.policeVisit
        var nextKnockSeq = sess.doorKnockSeq
        var nextKnockUntil = sess.doorKnockUntilMs
        var nextVandalismAlertSeq = sess.vandalismAlertSeq

        if (outcome.completedNow) {
            val credGain = outcome.credEarned
            val afterCred = updatedSave.copy(
                streetCred = (updatedSave.streetCred + credGain).coerceIn(0L, 10_000_000L),
                happiness = (updatedSave.happiness + if (outcome.refreshedUpkeep) 4.0 else 10.0).coerceIn(0.0, 100.0),
                lastTickEpochMs = now,
            )
            updatedSave = KarmaEngine.applyKarmaEvent(
                save = afterCred,
                delta = when {
                    outcome.reclaimedFromRival != null -> 5L
                    outcome.refreshedUpkeep -> 1L
                    outcome.targetPiece.riskZone.isBusyArea -> 4L
                    else -> 2L
                },
                reason = when {
                    outcome.reclaimedFromRival != null -> "Reclaimed ${outcome.targetPiece.title} from ${outcome.reclaimedFromRival.gangName}"
                    outcome.refreshedUpkeep -> "Refreshed ${outcome.targetPiece.title}"
                    else -> "Tagged ${outcome.targetPiece.title}"
                },
            )
            when {
                outcome.reclaimedFromRival != null -> {
                    nextSpeech = "TOOK ${outcome.targetPiece.title} BACK FROM ${outcome.reclaimedFromRival.tagSignature}! +$credGain CRED!"
                    nextBanner = "TURF RECLAIMED (+$credGain CRED, +10 MOOD) • RISK ${outcome.updatedVandalismRisk.toInt()}%"
                }
                outcome.refreshedUpkeep -> {
                    nextSpeech = "FRESH COAT ON ${outcome.targetPiece.title}! TURF LOCKED (+$credGain CRED)!"
                    nextBanner = "TAG REFRESHED TO 100% (+$credGain UPKEEP CRED)"
                }
                else -> {
                    nextSpeech = "TAGGED ${outcome.targetPiece.title}! +$credGain CRED!"
                    nextBanner = "WALL TAGGED (+$credGain STREET CRED, +10 MOOD) • RISK ${outcome.updatedVandalismRisk.toInt()}%"
                }
            }
            nextSpeechExp = now + 5500L
            syncToCloud(updatedSave)
        } else if (outcome.targetPiece.riskZone.isBusyArea && outcome.updatedVandalismRisk >= 60f) {
            nextBanner = "HIGH VANDALISM RISK (${outcome.updatedVandalismRisk.toInt()}%) — FINISH FAST!"
        }

        if (outcome.triggeredPoliceEncounter && nextVisit == null) {
            policeVisitCounter += 1L
            val zoneDesc = outcome.targetPiece.riskZone.shortBadge
            nextVisit = PoliceInspectionEngine.createVandalismVisit(
                visitId = policeVisitCounter,
                zoneLabel = zoneDesc,
            )
            nextKnockSeq += 1L
            nextKnockUntil = now + 2600L
            nextVandalismAlertSeq += 1L
            recentDisturbanceBurst += 2
            nextSpeech = "OH SNAP! COPS SAW ME TAGGING NEAR $zoneDesc!!"
            nextSpeechExp = now + 7000L
            nextBanner = "BUSTED IN ${zoneDesc}! ${nextVisit.officerName} RESPONDING!"
            policeVisitCountdownSec = 75
        }

        _localSave.value = updatedSave
        _session.value = sess.copy(
            isSleeping = false,
            wallArtSpots = outcome.updatedPieces,
            activeTaggingSpotId = if (outcome.completedNow) null else spotId,
            vandalismRisk = outcome.updatedVandalismRisk,
            lastTagStrokeAtMs = now,
            vandalismAlertSeq = nextVandalismAlertSeq,
            policeVisit = nextVisit,
            doorKnockSeq = nextKnockSeq,
            doorKnockUntilMs = nextKnockUntil,
            manualDoorOpen = if (outcome.triggeredPoliceEncounter) false else sess.manualDoorOpen,
            speechText = nextSpeech,
            speechExpiresAtMs = nextSpeechExp,
            statusBanner = nextBanner,
        )
    }

    fun toggleSleep() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val nextSleeping = !_session.value.isSleeping
        val updated = if (nextSleeping) {
            KarmaEngine.applyKarmaEvent(current.copy(lastTickEpochMs = now), +2L, "Rested Krappy")
        } else {
            current.copy(lastTickEpochMs = now)
        }
        _localSave.value = updated
        _session.update {
            it.copy(
                isSleeping = nextSleeping,
                isSittingOnChair = if (nextSleeping) true else it.isSittingOnChair,
                speechText = if (nextSleeping) "SNOOZIN' IN THE CHAIR..." else "UP AND GRINDIN'.",
                speechExpiresAtMs = now + 7000L,
                statusBanner = if (nextSleeping) "CHAIR NAP: +SLEEP +ENERGY (+2 KARMA)" else "AWAKE",
            )
        }
        syncToCloud(updated)
    }

    fun washKrappy() {
        val current = _localSave.value ?: return
        val cleanIdx = InventoryEngine.findFirstCleaningIndex(current.backpackSlots, catalog)
        if (cleanIdx != null) {
            consumeInventorySlot(InventoryContainer.BACKPACK, cleanIdx)
            return
        }
        val now = System.currentTimeMillis()
        val withMission = DailyMissionEngine.advanceProgress(
            SurvivalEngine.applyQuickWash(current).copy(lastTickEpochMs = now),
            MissionType.WASH_TIMES,
            1L,
        )
        val updated = KarmaEngine.applyKarmaEvent(withMission, +3L, "Washed Krappy")
        _localSave.value = updated
        _session.update {
            it.copy(
                isSleeping = false,
                speechText = "CLEAN AND FRESH!",
                speechExpiresAtMs = now + 7000L,
                washBurstUntilMs = now + 2200L,
                statusBanner = "+34 HYGIENE  +9 MOOD  +3 KARMA",
            )
        }
        syncToCloud(updated)
    }

    fun updateInventories(
        newFridge: List<InventorySlot>,
        newBackpack: List<InventorySlot>,
    ) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = current.copy(
            fridgeSlots = InventoryEngine.normalizeSlots(newFridge, InventoryEngine.FRIDGE_CAPACITY),
            backpackSlots = InventoryEngine.normalizeSlots(newBackpack, InventoryEngine.BACKPACK_CAPACITY),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        syncToCloud(updated)
    }

    fun consumeInventorySlot(
        container: InventoryContainer,
        slotIndex: Int,
    ): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val normFridge = InventoryEngine.normalizeSlots(current.fridgeSlots, InventoryEngine.FRIDGE_CAPACITY)
        val normBag = InventoryEngine.normalizeSlots(current.backpackSlots, InventoryEngine.BACKPACK_CAPACITY)
        val slot = if (container == InventoryContainer.FRIDGE) {
            normFridge.getOrNull(slotIndex)
        } else {
            normBag.getOrNull(slotIndex)
        }
        if (slot == null || slot.isEmpty) return false
        val item = catalog.firstOrNull { it.id == slot.itemId } ?: return false

        if (item.isFoodOrDrink && current.hunger >= 99.9) {
            _session.update {
                it.copy(
                    speechText = "I'M STUFFED! CAN'T EAT ANYMORE!",
                    speechExpiresAtMs = now + 5000L,
                    statusBanner = "HUNGER IS 100% • CANNOT EAT UNTIL HUNGER DROPS!",
                )
            }
            return false
        }

        val nextFridge = if (container == InventoryContainer.FRIDGE) {
            InventoryEngine.removeAt(normFridge, InventoryEngine.FRIDGE_CAPACITY, slotIndex, 1)
        } else normFridge
        val nextBag = if (container == InventoryContainer.BACKPACK) {
            InventoryEngine.removeAt(normBag, InventoryEngine.BACKPACK_CAPACITY, slotIndex, 1)
        } else normBag

        var updated = SurvivalEngine.applyConsumeItem(
            current.copy(fridgeSlots = nextFridge, backpackSlots = nextBag),
            item,
        ).copy(lastTickEpochMs = now)
        if (item.isFoodOrDrink) {
            updated = DailyMissionEngine.advanceProgress(updated, MissionType.FEED_TIMES, 1L)
        }
        if (item.isCleaningSupply || item.hygieneBonus > 0) {
            updated = DailyMissionEngine.advanceProgress(updated, MissionType.WASH_TIMES, 1L)
        }
        updated = KarmaEngine.applyKarmaEvent(updated, +3L, "Used ${item.name}")
        _localSave.value = updated

        val bonusText = buildList {
            if (item.energyBonus > 0) add("+${item.energyBonus} ENERGY")
            if (item.hungerBonus > 0) add("+${item.hungerBonus} HUNGER")
            if (item.hygieneBonus > 0) add("+${item.hygieneBonus} HYGIENE")
            if (item.moodBonus > 0) add("+${item.moodBonus} MOOD")
        }.joinToString("  ")

        _session.update {
            it.copy(
                isSleeping = false,
                speechText = when {
                    item.isCleaningSupply -> "SCRUBBED DOWN WITH ${item.name.uppercase()}!"
                    item.isDrinkItem -> "AHH! ${item.name.uppercase()} HIT THE SPOT!"
                    else -> "MM! THAT ${item.name.uppercase()} CHARGED ME UP!"
                },
                speechExpiresAtMs = now + 6000L,
                feedBurstUntilMs = if (item.isFoodOrDrink) now + 2200L else it.feedBurstUntilMs,
                washBurstUntilMs = if (item.isCleaningSupply) now + 2200L else it.washBurstUntilMs,
                eatingItemSeq = if (item.isFoodOrDrink) it.eatingItemSeq + 1L else it.eatingItemSeq,
                eatingItemId = if (item.isFoodOrDrink) item.id else it.eatingItemId,
                lastConsumedItemName = item.name,
                statusBanner = "${item.name.uppercase()}: $bonusText (+3 KARMA)",
            )
        }
        syncToCloud(updated)
        return true
    }

    fun useStoreItemFromInventory(item: ShopItem): Boolean {
        val current = _localSave.value ?: return false
        val fridgeIdx = current.fridgeSlots.indexOfFirst { !it.isEmpty && it.itemId == item.id }
        if (fridgeIdx >= 0) {
            return consumeInventorySlot(InventoryContainer.FRIDGE, fridgeIdx)
        }
        val bagIdx = current.backpackSlots.indexOfFirst { !it.isEmpty && it.itemId == item.id }
        if (bagIdx >= 0) {
            return consumeInventorySlot(InventoryContainer.BACKPACK, bagIdx)
        }
        return false
    }

    fun dropFoodToApartment(
        container: InventoryContainer,
        slotIndex: Int,
    ) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val normFridge = InventoryEngine.normalizeSlots(current.fridgeSlots, InventoryEngine.FRIDGE_CAPACITY)
        val normBag = InventoryEngine.normalizeSlots(current.backpackSlots, InventoryEngine.BACKPACK_CAPACITY)
        val slot = if (container == InventoryContainer.FRIDGE) {
            normFridge.getOrNull(slotIndex)
        } else {
            normBag.getOrNull(slotIndex)
        } ?: return
        if (slot.isEmpty) return

        val nextFridge = if (container == InventoryContainer.FRIDGE) {
            InventoryEngine.removeAt(normFridge, InventoryEngine.FRIDGE_CAPACITY, slotIndex, 1)
        } else normFridge
        val nextBag = if (container == InventoryContainer.BACKPACK) {
            InventoryEngine.removeAt(normBag, InventoryEngine.BACKPACK_CAPACITY, slotIndex, 1)
        } else normBag

        val itemName = catalog.firstOrNull { it.id == slot.itemId }?.name?.uppercase() ?: slot.itemId
        val updated = current.copy(
            fridgeSlots = nextFridge,
            backpackSlots = nextBag,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                droppedFoodSeq = it.droppedFoodSeq + 1L,
                droppedFoodItemId = slot.itemId,
                speechText = "DROPPED $itemName IN THE ROOM!",
                speechExpiresAtMs = now + 4500L,
                statusBanner = "DROPPED $itemName • DRAG TO KRAPPY TO EAT OR BACK TO FRIDGE",
            )
        }
        syncToCloud(updated)
    }

    fun consumeWorldFoodObject(itemId: String) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val item = catalog.firstOrNull { it.id == itemId } ?: return
        var updated = SurvivalEngine.applyConsumeItem(current, item).copy(lastTickEpochMs = now)
        if (item.isFoodOrDrink) {
            updated = DailyMissionEngine.advanceProgress(updated, MissionType.FEED_TIMES, 1L)
        }
        updated = KarmaEngine.applyKarmaEvent(updated, +3L, "Ate ${item.name}")
        _localSave.value = updated
        val bonusText = buildList {
            if (item.energyBonus > 0) add("+${item.energyBonus} ENERGY")
            if (item.hungerBonus > 0) add("+${item.hungerBonus} HUNGER")
            if (item.moodBonus > 0) add("+${item.moodBonus} MOOD")
        }.joinToString("  ")
        _session.update {
            it.copy(
                isSleeping = false,
                speechText = if (item.isDrinkItem) "CHUGGED ${item.name.uppercase()}!" else "ATE ${item.name.uppercase()}!",
                speechExpiresAtMs = now + 5500L,
                feedBurstUntilMs = now + 2200L,
                eatingItemSeq = it.eatingItemSeq + 1L,
                eatingItemId = item.id,
                lastConsumedItemName = item.name,
                statusBanner = "${item.name.uppercase()}: $bonusText (+3 KARMA)",
            )
        }
        syncToCloud(updated)
    }

    fun storeWorldFoodObject(itemId: String) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val item = catalog.firstOrNull { it.id == itemId }
        val isCleaning = item?.isCleaningSupply == true
        var updatedFridge = current.fridgeSlots
        var updatedBag = current.backpackSlots
        val destLabel: String

        if (!isCleaning) {
            val res = InventoryEngine.addItem(
                current.fridgeSlots,
                InventoryEngine.FRIDGE_CAPACITY,
                itemId,
                1,
            )
            if (res.added > 0) {
                updatedFridge = res.slots
                destLabel = "MINI FRIDGE"
            } else {
                val bagRes = InventoryEngine.addItem(
                    current.backpackSlots,
                    InventoryEngine.BACKPACK_CAPACITY,
                    itemId,
                    1,
                )
                if (bagRes.added <= 0) return
                updatedBag = bagRes.slots
                destLabel = "BACKPACK"
            }
        } else {
            val bagRes = InventoryEngine.addItem(
                current.backpackSlots,
                InventoryEngine.BACKPACK_CAPACITY,
                itemId,
                1,
            )
            if (bagRes.added <= 0) return
            updatedBag = bagRes.slots
            destLabel = "BACKPACK"
        }

        val updated = current.copy(
            fridgeSlots = updatedFridge,
            backpackSlots = updatedBag,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        val name = item?.name?.uppercase() ?: itemId
        _session.update {
            it.copy(
                speechText = "PUT $name IN MY $destLabel.",
                speechExpiresAtMs = now + 4500L,
                statusBanner = "STORED $name IN $destLabel",
            )
        }
        syncToCloud(updated)
    }

    fun setSittingOnChair(sit: Boolean) {
        autonomousChairRestSec = 0
        val current = _localSave.value
        val wasSitting = _session.value.isSittingOnChair
        val now = System.currentTimeMillis()
        var updatedSave: KrappySave? = null
        if (sit && !wasSitting && current != null) {
            updatedSave = KarmaEngine.applyKarmaEvent(current.copy(lastTickEpochMs = now), +1L, "Chair rest")
            _localSave.value = updatedSave
        }
        _session.update {
            it.copy(
                isSittingOnChair = sit,
                isSleeping = if (!sit) false else it.isSleeping,
                speechText = if (sit) "CHAIR CREAKS BUT IT WORKS." else "BACK ON MY FEET.",
                speechExpiresAtMs = now + 7000L,
            )
        }
        if (updatedSave != null) {
            syncToCloud(updatedSave)
        }
    }

    fun onRagdollPoked() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        var updated = DailyMissionEngine.advanceProgress(
            SurvivalEngine.applyPokeReaction(current).copy(lastTickEpochMs = now),
            MissionType.RAGDOLL_PLAY,
            1L,
        )
        if (current.happiness < 35.0 || current.energy < 20.0) {
            updated = KarmaEngine.applyKarmaEvent(updated, -2L, "Poked while down")
        }
        _localSave.value = updated
        val lines = when {
            current.happiness < 30.0 -> listOf("MAN LEAVE ME ALONE!", "NOT IN THE MOOD...", "QUIT POKIN' ME!")
            current.happiness < 50.0 -> listOf("HEY! WATCH IT!", "STOP POKIN' ME!", "CHILL OUT!")
            else -> listOf("YO WHAT'S GOOD?", "HAHA ALRIGHT!", "AYY WATCH THE SHADES!")
        }
        _session.update {
            it.copy(
                isSleeping = false,
                isSittingOnChair = false,
                speechText = lines[(now % lines.size).toInt()],
                speechExpiresAtMs = now + 7000L,
            )
        }
        syncToCloud(updated)
    }

    fun onRagdollThrown(highSpeed: Boolean) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        var updated = DailyMissionEngine.advanceProgress(
            SurvivalEngine.applyThrowReaction(current, highSpeed).copy(lastTickEpochMs = now),
            MissionType.RAGDOLL_PLAY,
            1L,
        )
        if (highSpeed || current.happiness < 35.0) {
            updated = KarmaEngine.applyKarmaEvent(updated, -3L, "Rough throw")
        }
        if (highSpeed && policeVisitCountdownSec > 14) {
            policeVisitCountdownSec = 14
        }
        if (highSpeed) {
            recentDisturbanceBurst = 5
        }
        _localSave.value = updated
        val speech = when {
            current.happiness < 35.0 && highSpeed -> "UGH!! QUIT THROWIN' ME!!"
            current.happiness < 35.0 -> "MY MOOD IS TRASH... STOP!"
            highSpeed -> "WHOAA! WATCH THE J'S!!"
            else -> "EASY ON THE JOINTS!"
        }
        _session.update { sess ->
            val updatedVisit = sess.policeVisit?.let { visit ->
                if (!visit.resolved) {
                    visit.copy(
                        disturbanceCount = visit.disturbanceCount + 1,
                        officerLine = "HEY! KEEP YOUR HANDS TO YOURSELF!",
                    )
                } else visit
            }
            sess.copy(
                isSleeping = false,
                isSittingOnChair = false,
                speechText = speech,
                speechExpiresAtMs = now + 7000L,
                policeVisit = updatedVisit,
            )
        }
        syncToCloud(updated)
    }

    fun answerDoor(): Boolean {
        val now = System.currentTimeMillis()
        var openedAny = false
        _session.update { sess ->
            when {
                sess.doorDashVisit != null && !sess.doorDashVisit.doorOpened -> {
                    openedAny = true
                    sess.copy(
                        doorDashVisit = sess.doorDashVisit.copy(
                            doorOpened = true,
                            secondsRemaining = maxOf(sess.doorDashVisit.secondsRemaining, 20),
                        ),
                        doorOpenSeq = sess.doorOpenSeq + 1L,
                        manualDoorOpen = false,
                        speechText = "YO—HOLD UP, COMIN' TO THE DOOR!",
                        speechExpiresAtMs = now + 7000L,
                    )
                }
                sess.neighborVisit != null && !sess.neighborVisit.doorOpened -> {
                    openedAny = true
                    sess.copy(
                        neighborVisit = sess.neighborVisit.copy(
                            doorOpened = true,
                            secondsRemaining = maxOf(sess.neighborVisit.secondsRemaining, 20),
                        ),
                        doorOpenSeq = sess.doorOpenSeq + 1L,
                        manualDoorOpen = false,
                        speechText = "EYY WHAT'S GOOD, COME ON BY!",
                        speechExpiresAtMs = now + 7000L,
                    )
                }
                sess.policeVisit != null && !sess.policeVisit.doorOpened -> {
                    openedAny = true
                    sess.copy(
                        policeVisit = sess.policeVisit.copy(
                            doorOpened = true,
                            secondsRemaining = maxOf(sess.policeVisit.secondsRemaining, 20),
                        ),
                        doorOpenSeq = sess.doorOpenSeq + 1L,
                        manualDoorOpen = false,
                        speechText = "HOLD UP OFFICER, OPENIN' NOW...",
                        speechExpiresAtMs = now + 7000L,
                    )
                }
                else -> sess
            }
        }
        return openedAny
    }

    fun toggleDoorManual() {
        val now = System.currentTimeMillis()
        _session.update { sess ->
            if (sess.doorDashVisit != null || sess.neighborVisit != null || sess.policeVisit != null) {
                return@update sess
            }
            val nextOpen = !sess.manualDoorOpen
            sess.copy(
                manualDoorOpen = nextOpen,
                doorOpenSeq = if (nextOpen) sess.doorOpenSeq + 1L else sess.doorOpenSeq,
                doorShutSeq = if (!nextOpen) sess.doorShutSeq + 1L else sess.doorShutSeq,
                speechText = if (nextOpen) "PEEPIN' THE 6TH ST HALLWAY..." else "DEADBOLT LOCKED BACK UP.",
                speechExpiresAtMs = now + 7000L,
            )
        }
    }

    fun resolvePoliceVisit(choice: PoliceChoice): PoliceOutcome? {
        val current = _localSave.value ?: return null
        val visit = _session.value.policeVisit ?: return null
        if (visit.resolved) return null
        val now = System.currentTimeMillis()

        if (choice == PoliceChoice.HIDE_CLOSET) {
            _session.update { sess ->
                sess.copy(
                    isSleeping = false,
                    isSittingOnChair = false,
                    speechText = "SHHH! DUCKING BEHIND COVER — DON'T LET 'EM GET CLOSE!",
                    speechExpiresAtMs = now + 7000L,
                    statusBanner = "STEALTH EVASION: HIDE BEHIND AN OBJECT! STAY OUT OF COP PROXIMITY!",
                    doorOpenSeq = if (!visit.doorOpened) sess.doorOpenSeq + 1L else sess.doorOpenSeq,
                    policeVisit = visit.copy(
                        officerLine = if (visit.isSwatRaid) {
                            "ALUOTTO: FAN OUT! CHECK BEHIND EVERY PIECE OF FURNITURE!"
                        } else {
                            "${visit.officerName}: ANYBODY HOME AT 240 E 6TH? CHECKING THE ROOM..."
                        },
                        secondsRemaining = 14,
                        totalDurationSec = 14,
                        doorOpened = true,
                        resolved = false,
                    ),
                    policeEvasion = PoliceEvasionState(
                        mode = PoliceEvasionMode.HIDING_IN_APT,
                        visitId = visit.visitId,
                        isSwatPursuit = visit.isSwatRaid,
                    ),
                )
            }
            return null
        }

        if (choice == PoliceChoice.EVADE_FIRE_ESCAPE) {
            startFireEscapePursuit(visit, now)
            return null
        }

        val outcome = PoliceInspectionEngine.resolveChoice(
            save = current,
            choice = choice,
            disturbanceCount = visit.disturbanceCount,
            visit = visit,
            catalog = catalog,
        )
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update { sess ->
            sess.copy(
                speechText = outcome.krappyReply,
                speechExpiresAtMs = now + 7000L,
                statusBanner = outcome.statusBanner,
                doorOpenSeq = if (outcome.kickedDoorIn && !visit.doorOpened) sess.doorOpenSeq + 1L else sess.doorOpenSeq,
                doorBreachSeq = if (outcome.kickedDoorIn) sess.doorBreachSeq + 1L else sess.doorBreachSeq,
                doorBreachAtMs = if (outcome.kickedDoorIn) now else sess.doorBreachAtMs,
                doorPromptSeq = if (outcome.kickedDoorIn) sess.doorPromptSeq + 1L else sess.doorPromptSeq,
                policeEvasion = PoliceEvasionState(),
                policeVisit = visit.copy(
                    officerLine = outcome.officerReply,
                    secondsRemaining = if (outcome.kickedDoorIn) 10 else 5,
                    doorOpened = true,
                    resolved = true,
                    kickedDoorIn = outcome.kickedDoorIn,
                ),
            )
        }
        syncToCloud(stamped)
        return outcome
    }

    private fun startFireEscapePursuit(visit: PoliceVisitState, now: Long) {
        _session.update { sess ->
            sess.copy(
                isSleeping = false,
                isSittingOnChair = false,
                speechText = "OUT THE LEFT FIRE ESCAPE! CATCH ME OUTSIDE ON 6TH ST!!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "FLEEING DOWN LEFT FIRE ESCAPE! LOOP BACK TO APARTMENT DOOR!",
                fireEscapeExitSeq = sess.fireEscapeExitSeq + 1L,
                doorOpenSeq = if (!visit.doorOpened) sess.doorOpenSeq + 1L else sess.doorOpenSeq,
                policeVisit = visit.copy(
                    officerLine = if (visit.isSwatRaid) {
                        "ALUOTTO: HE'S ON THE LEFT FIRE ESCAPE! CHASE HIM ON 6TH ST!"
                    } else {
                        "${visit.officerName}: HEY! STOP! HE'S DROPPING DOWN THE FIRE ESCAPE!"
                    },
                    secondsRemaining = 16,
                    totalDurationSec = 16,
                    doorOpened = true,
                    resolved = false,
                ),
                policeEvasion = PoliceEvasionState(
                    mode = PoliceEvasionMode.FLEEING_FIRE_ESCAPE,
                    visitId = visit.visitId,
                    fireEscapeStage = FireEscapeStage.EXITING_APT,
                    stageProgress = 0f,
                    outsideRunnerXNorm = PolicePursuitEngine.EXTERIOR_START_X_NORM,
                    outsideChaserXNorm = -0.06f,
                    isSwatPursuit = visit.isSwatRaid,
                ),
            )
        }
    }

    fun triggerFireEscapeTapped() {
        val now = System.currentTimeMillis()
        val visit = _session.value.policeVisit
        if (visit != null && !visit.resolved) {
            if (_session.value.policeEvasion.mode != PoliceEvasionMode.FLEEING_FIRE_ESCAPE) {
                startFireEscapePursuit(visit, now)
            } else {
                triggerOutsideSprintBoost()
            }
            return
        }
        _session.update { sess ->
            sess.copy(
                speechText = "LEFT FIRE ESCAPE LADDER IS CLEAR — GOOD ESCAPE ROUTE IF COPS SHOW UP.",
                speechExpiresAtMs = now + 5000L,
                statusBanner = "FIRE ESCAPE CHECKED (USE WHEN COPS VISIT TO FLEE TO 6TH ST)",
            )
        }
    }

    fun triggerOutsideSprintBoost() {
        _session.update { sess ->
            val ev = sess.policeEvasion
            if (ev.mode != PoliceEvasionMode.FLEEING_FIRE_ESCAPE ||
                ev.fireEscapeStage != FireEscapeStage.RUNNING_OUTSIDE_STREET
            ) {
                return@update sess
            }
            sess.copy(
                policeEvasion = ev.copy(
                    sprintBoostTimerSec = 0.60f,
                    sprintBoostCount = ev.sprintBoostCount + 1,
                ),
            )
        }
    }

    fun updateStealthStatus(
        hidingObjName: String?,
        isBehindCover: Boolean,
        nearestOfficerDistPx: Float,
        spottedOfficerName: String?,
    ) {
        val sess = _session.value
        val visit = sess.policeVisit ?: return
        val ev = sess.policeEvasion
        if (visit.resolved || ev.mode != PoliceEvasionMode.HIDING_IN_APT) return
        val now = System.currentTimeMillis()

        if (spottedOfficerName != null) {
            val current = _localSave.value ?: return
            val outcome = PoliceInspectionEngine.resolveStealthSpotted(
                save = current,
                isSwatRaid = visit.isSwatRaid,
                officerName = spottedOfficerName,
                catalog = catalog,
            )
            val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
            _localSave.value = stamped
            _session.update { cur ->
                cur.copy(
                    speechText = outcome.krappyReply,
                    speechExpiresAtMs = now + 7000L,
                    statusBanner = outcome.statusBanner,
                    policeSpottedSeq = cur.policeSpottedSeq + 1L,
                    doorBreachSeq = if (outcome.kickedDoorIn) cur.doorBreachSeq + 1L else cur.doorBreachSeq,
                    doorBreachAtMs = if (outcome.kickedDoorIn) now else cur.doorBreachAtMs,
                    policeEvasion = PoliceEvasionState(),
                    policeVisit = visit.copy(
                        officerLine = outcome.officerReply,
                        secondsRemaining = 6,
                        doorOpened = true,
                        resolved = true,
                        kickedDoorIn = outcome.kickedDoorIn,
                    ),
                )
            }
            syncToCloud(stamped)
            return
        }

        _session.update { cur ->
            if (cur.policeEvasion.mode != PoliceEvasionMode.HIDING_IN_APT) return@update cur
            cur.copy(
                policeEvasion = cur.policeEvasion.copy(
                    hidingObjectLabel = hidingObjName,
                    isBehindCover = isBehindCover,
                    nearestOfficerDistPx = nearestOfficerDistPx,
                ),
            )
        }
    }

    fun syncFireEscapePursuit(nextEvasion: PoliceEvasionState) {
        val sess = _session.value
        val visit = sess.policeVisit ?: return
        if (visit.resolved || sess.policeEvasion.mode != PoliceEvasionMode.FLEEING_FIRE_ESCAPE) return
        val now = System.currentTimeMillis()

        val finishedEscaped = nextEvasion.fireEscapeStage == FireEscapeStage.RETURNING_INSIDE_DOOR &&
            nextEvasion.stageProgress >= 1f
        val caughtOutside = nextEvasion.fireEscapeStage == FireEscapeStage.CAUGHT_OUTSIDE

        if (finishedEscaped || caughtOutside) {
            val current = _localSave.value ?: return
            val outcome = PoliceInspectionEngine.resolveFireEscapeComplete(
                save = current,
                escaped = finishedEscaped,
                isSwatRaid = visit.isSwatRaid,
                catalog = catalog,
            )
            val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
            _localSave.value = stamped
            _session.update { cur ->
                cur.copy(
                    speechText = outcome.krappyReply,
                    speechExpiresAtMs = now + 7000L,
                    statusBanner = outcome.statusBanner,
                    doorShutSeq = if (finishedEscaped) cur.doorShutSeq + 1L else cur.doorShutSeq,
                    policeSpottedSeq = if (caughtOutside) cur.policeSpottedSeq + 1L else cur.policeSpottedSeq,
                    policeEvasion = PoliceEvasionState(),
                    policeVisit = visit.copy(
                        officerLine = outcome.officerReply,
                        secondsRemaining = 5,
                        doorOpened = true,
                        resolved = true,
                        kickedDoorIn = outcome.kickedDoorIn,
                    ),
                )
            }
            syncToCloud(stamped)
        } else {
            _session.update { cur ->
                if (cur.policeEvasion.mode != PoliceEvasionMode.FLEEING_FIRE_ESCAPE) return@update cur
                cur.copy(policeEvasion = nextEvasion)
            }
        }
    }

    fun resolveDoorDashPurchase(): DoorDashOutcome? {
        val current = _localSave.value ?: return null
        val visit = _session.value.doorDashVisit ?: return null
        if (visit.resolved) return null
        val now = System.currentTimeMillis()
        val outcome = DoorDashEngine.resolvePurchase(current, visit)
        if (outcome == null) {
            _session.update {
                it.copy(
                    statusBanner = "NEED $${visit.food.price - current.coins} MORE FOR ${visit.food.name.uppercase()}!",
                    speechText = "BROKE RIGHT NOW... GOTTA PLAY HUSTLE OR DENY!",
                    speechExpiresAtMs = now + 7000L,
                )
            }
            return null
        }
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update { sess ->
            sess.copy(
                speechText = outcome.krappyReply,
                speechExpiresAtMs = now + 7000L,
                feedBurstUntilMs = now + 2200L,
                statusBanner = outcome.statusBanner,
                doorDashVisit = visit.copy(
                    dasherLine = outcome.dasherReply,
                    secondsRemaining = 3,
                    doorOpened = true,
                    resolved = true,
                ),
            )
        }
        syncToCloud(stamped)
        return outcome
    }

    fun resolveDoorDashDeny(): DoorDashOutcome? {
        val current = _localSave.value ?: return null
        val visit = _session.value.doorDashVisit ?: return null
        if (visit.resolved) return null
        val now = System.currentTimeMillis()
        val outcome = DoorDashEngine.resolveDeny(current, visit)
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update { sess ->
            sess.copy(
                speechText = outcome.krappyReply,
                speechExpiresAtMs = now + 7000L,
                statusBanner = outcome.statusBanner,
                doorDashVisit = visit.copy(
                    dasherLine = outcome.dasherReply,
                    secondsRemaining = 3,
                    doorOpened = true,
                    resolved = true,
                ),
            )
        }
        syncToCloud(stamped)
        return outcome
    }

    fun resolveNeighborVisit(choice: NeighborChoice): NeighborOutcome? {
        val current = _localSave.value ?: return null
        val visit = _session.value.neighborVisit ?: return null
        if (visit.resolved) return null
        val now = System.currentTimeMillis()
        val outcome = NeighborVisitEngine.resolveChoice(current, visit, choice)
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        val invitedInside = choice != NeighborChoice.TURN_AWAY
        _session.update { sess ->
            sess.copy(
                speechText = outcome.krappyReply,
                speechExpiresAtMs = now + 7000L,
                feedBurstUntilMs = if (outcome.feedBurst) now + 2000L else sess.feedBurstUntilMs,
                statusBanner = outcome.statusBanner,
                neighborVisit = visit.copy(
                    greetingLine = outcome.neighborReply,
                    secondsRemaining = if (invitedInside) 18 else 3,
                    doorOpened = invitedInside || visit.doorOpened,
                    resolved = true,
                ),
            )
        }
        syncToCloud(stamped)
        return outcome
    }

    fun resolveUrbanEncounter(choice: UrbanEncounterChoice): UrbanEncounterOutcome? {
        val current = _localSave.value ?: return null
        val encounter = _session.value.urbanEncounter ?: return null
        if (encounter.resolved) return null
        val now = System.currentTimeMillis()
        val outcome = UrbanEncounterEngine.resolveEncounter(current, encounter, choice)
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update { sess ->
            sess.copy(
                speechText = outcome.krappyReply,
                speechExpiresAtMs = now + 7000L,
                statusBanner = outcome.statusBanner,
                urbanEncounter = encounter.copy(
                    resolved = true,
                    secondsRemaining = 3,
                ),
            )
        }
        syncToCloud(stamped)
        return outcome
    }

    fun resolveMoralDilemma(choiceId: String): MoralDilemmaOutcome? {
        val current = _localSave.value ?: return null
        val dilemmaState = _session.value.activeMoralDilemma ?: return null
        if (dilemmaState.isResolved) return null
        val now = System.currentTimeMillis()
        val outcome = MoralDilemmaEngine.resolveChoice(current, dilemmaState, choiceId)
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update { sess ->
            sess.copy(
                speechText = outcome.krappyReaction,
                speechExpiresAtMs = now + 7000L,
                statusBanner = outcome.statusBanner,
                activeMoralDilemma = dilemmaState.copy(
                    isResolved = true,
                    selectedChoiceId = choiceId,
                    resolutionNarration = outcome.krappyReaction,
                    statusBanner = outcome.statusBanner,
                ),
            )
        }
        syncToCloud(stamped)
        return outcome
    }

    fun dismissMoralDilemma() {
        val now = System.currentTimeMillis()
        _session.update { sess ->
            sess.copy(
                activeMoralDilemma = null,
                statusBanner = "IDLE LIFE RESUMED ON 6TH ST",
                speechText = "AIGHT, BACK TO THE DAILY HUSTLE.",
                speechExpiresAtMs = now + 5000L,
            )
        }
    }

    fun triggerMoralDilemmaManually() {
        moralDilemmaCounter += 1L
        val now = System.currentTimeMillis()
        val dilemma = MoralDilemmaEngine.createDilemma(moralDilemmaCounter)
        _session.update { sess ->
            sess.copy(
                activeMoralDilemma = dilemma,
                statusBanner = "MORAL DILEMMA: ${dilemma.dilemma.title} [IDLE TIME PAUSED]",
                speechText = "HOLD UP! MORAL SURVIVAL CHOICE...",
                speechExpiresAtMs = now + 7000L,
            )
        }
    }

    fun collectIdleJunkCash(): Long {
        val current = _localSave.value ?: return 0L
        val now = System.currentTimeMillis()
        val outcome = IdleJunkCollectorEngine.collectStash(current, nowEpochMs = now) ?: return 0L
        _localSave.value = outcome.updatedSave
        _session.update { sess ->
            sess.copy(
                statusBanner = "COLLECTED JUNK STASH: +$${outcome.collectedCoins} (${outcome.collectedItems} ITEMS HAULED!)",
                speechText = "MY BUMS & RACCOONS CAME THROUGH WITH +$${outcome.collectedCoins}!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(outcome.updatedSave, commitBackupNow = true)
        return outcome.collectedCoins
    }

    fun hireUrbanBum(): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val updated = IdleJunkCollectorEngine.hireUrbanBum(current, nowEpochMs = now) ?: return false
        _localSave.value = updated
        val bumName = IdleJunkCollectorEngine.URBAN_BUMS
            .getOrNull((updated.bumCollectorsCount - 1).coerceAtLeast(0))?.name ?: "STREET BUM"
        _session.update { sess ->
            sess.copy(
                statusBanner = "HIRED $bumName FOR JUNK CREW (${updated.bumCollectorsCount}/${IdleJunkCollectorEngine.MAX_BUMS} BUMS)",
                speechText = "$bumName JOINED THE 6TH ST SCRAP CREW!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun adoptStrayRaccoon(): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val updated = IdleJunkCollectorEngine.adoptStrayRaccoon(current, nowEpochMs = now) ?: return false
        _localSave.value = updated
        val raccoonName = IdleJunkCollectorEngine.STRAY_RACCOONS
            .getOrNull((updated.raccoonCollectorsCount - 1).coerceAtLeast(0))?.name ?: "RACCOON"
        _session.update { sess ->
            sess.copy(
                statusBanner = "ADOPTED $raccoonName (${updated.raccoonCollectorsCount}/${IdleJunkCollectorEngine.MAX_RACCOONS} RACCOONS)",
                speechText = "$raccoonName IS RAIDIN' DUMPSTERS FOR US NOW!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun upgradeJunkCart(): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val updated = IdleJunkCollectorEngine.upgradeJunkCart(current, nowEpochMs = now) ?: return false
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "JUNK CART RIG UPGRADED TO LV.${updated.junkCartUpgradeLevel}!",
                speechText = "REINFORCED SHOPPING CART HOLDS MORE SCRAP CASH!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun collectAllTerritoryCash(): Long {
        val current = _localSave.value ?: return 0L
        val blocks = com.example.simulation.TerritoryEngine.ensureInitialized(current.territoryBlocks)
        val (updatedBlocks, cashEarned) = com.example.simulation.TerritoryEngine.collectAllCash(blocks)
        if (cashEarned <= 0L) return 0L

        val now = System.currentTimeMillis()
        val afterTx = SurvivalEngine.recordTransaction(
            save = current,
            title = "Territory Turf Racket Payout",
            amount = cashEarned,
            category = "TERRITORY_INCOME",
        )
        val updated = afterTx.copy(
            territoryBlocks = updatedBlocks,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "COLLECTED +$$cashEarned FROM CONTROLLED CITY BLOCKS!",
                speechText = "TERRITORY PAYS OFF! COPPED $$cashEarned IN TURF CASH!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return cashEarned
    }

    fun collectBlockTerritoryCash(blockId: String): Long {
        val current = _localSave.value ?: return 0L
        val blocks = com.example.simulation.TerritoryEngine.ensureInitialized(current.territoryBlocks)
        val (updatedBlocks, cashEarned) = com.example.simulation.TerritoryEngine.collectBlockCash(blocks, blockId)
        if (cashEarned <= 0L) return 0L

        val def = com.example.model.TerritoryCatalog.getBlock(blockId)
        val blockName = def?.name ?: "City Block"
        val now = System.currentTimeMillis()
        val afterTx = SurvivalEngine.recordTransaction(
            save = current,
            title = "$blockName Turf Payout",
            amount = cashEarned,
            category = "TERRITORY_INCOME",
        )
        val updated = afterTx.copy(
            territoryBlocks = updatedBlocks,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "COLLECTED +$$cashEarned FROM $blockName!",
                speechText = "COLLECTED FROM $blockName!",
                speechExpiresAtMs = now + 4000L,
            )
        }
        syncToCloud(updated)
        return cashEarned
    }

    fun upgradeTerritoryBlock(blockId: String): Boolean {
        val current = _localSave.value ?: return false
        val blocks = com.example.simulation.TerritoryEngine.ensureInitialized(current.territoryBlocks)
        val res = com.example.simulation.TerritoryEngine.upgradeBlock(blocks, blockId, current.coins) ?: return false
        val (updatedBlocks, cost) = res

        val def = com.example.model.TerritoryCatalog.getBlock(blockId)
        val blockName = def?.name ?: "City Block"
        val now = System.currentTimeMillis()
        val afterTx = SurvivalEngine.recordTransaction(
            save = current,
            title = "Upgrade $blockName Turf",
            amount = -cost,
            category = "TERRITORY_UPGRADE",
        )
        val upgradedBlock = updatedBlocks.find { it.blockId == blockId }
        val newLevel = upgradedBlock?.level ?: 1
        val updated = afterTx.copy(
            territoryBlocks = updatedBlocks,
            streetCred = afterTx.streetCred + 25L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "$blockName UPGRADED TO LV.$newLevel! (+PASSIVE CASH RATE)",
                speechText = "UPGRADED $blockName TO LEVEL $newLevel! MORE CASH FLOW!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun hireTerritoryEnforcer(blockId: String, role: com.example.model.EnforcerRole): Boolean {
        val current = _localSave.value ?: return false
        val blocks = com.example.simulation.TerritoryEngine.ensureInitialized(current.territoryBlocks)
        val res = com.example.simulation.TerritoryEngine.hireEnforcer(blocks, blockId, role, current.coins) ?: return false
        val (updatedBlocks, cost) = res

        val def = com.example.model.TerritoryCatalog.getBlock(blockId)
        val blockName = def?.name ?: "City Block"
        val now = System.currentTimeMillis()
        val afterTx = SurvivalEngine.recordTransaction(
            save = current,
            title = "Station ${role.title} at $blockName",
            amount = -cost,
            category = "TERRITORY_ENFORCER",
        )
        val updated = afterTx.copy(
            territoryBlocks = updatedBlocks,
            streetCred = afterTx.streetCred + 15L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "STATIONED ${role.title.uppercase()} AT $blockName! (+REVENUE BOOST)",
                speechText = "${role.title} IS GUARDING OUR TURF AT $blockName!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun winTurfWar(blockId: String, scoreEarned: Int) {
        val current = _localSave.value ?: return
        val blocks = com.example.simulation.TerritoryEngine.ensureInitialized(current.territoryBlocks)
        val updatedBlocks = com.example.simulation.TerritoryEngine.captureTerritory(blocks, blockId)

        val def = com.example.model.TerritoryCatalog.getBlock(blockId)
        val blockName = def?.name ?: "City Block"
        val cashReward = 150L + scoreEarned * 2L
        val credReward = 60L

        val now = System.currentTimeMillis()
        val afterTx = SurvivalEngine.recordTransaction(
            save = current,
            title = "Turf War Victory: $blockName",
            amount = cashReward,
            category = "TURF_WAR_VICTORY",
        )
        val updated = afterTx.copy(
            territoryBlocks = updatedBlocks,
            streetCred = afterTx.streetCred + credReward,
            happiness = (afterTx.happiness + 20.0).coerceIn(0.0, 100.0),
            minigamesCompleted = afterTx.minigamesCompleted + 1L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "TURF CAPTURED! $blockName IS NOW YOURS! (+$$cashReward, +$credReward CRED)",
                speechText = "WE RUN $blockName NOW! PASSIVE CASH UNLOCKED!",
                speechExpiresAtMs = now + 7500L,
            )
        }
        syncToCloud(updated)
    }

    fun recordRagdollSandboxCash(coinsEarned: Long, chaosScore: Int, impactCount: Int) {
        if (coinsEarned <= 0L) return
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val afterTx = SurvivalEngine.recordTransaction(
            save = current,
            title = "Ragdoll Arena Chaos ($impactCount slams)",
            amount = coinsEarned,
            category = "RAGDOLL_ARENA",
            nowMs = now,
        )
        val afterMission = DailyMissionEngine.advanceProgress(afterTx, MissionType.RAGDOLL_PLAY, impactCount.toLong().coerceAtLeast(1L))
        val updated = afterMission.copy(
            highScore = maxOf(afterMission.highScore, chaosScore.toLong()),
            happiness = (afterMission.happiness + 8.0).coerceIn(0.0, 100.0),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update { sess ->
            sess.copy(
                statusBanner = "RAGDOLL ARENA PAYOUT: +$$coinsEarned ($impactCount CHAOS SLAMS)",
                speechText = "SLAMMED THE ALLEY FOR +$$coinsEarned BUCKS!",
                speechExpiresAtMs = now + 5500L,
            )
        }
        syncToCloud(updated, commitBackupNow = true)
    }

    fun announceAction(speech: String) {
        val now = System.currentTimeMillis()
        _session.update {
            it.copy(
                speechText = speech,
                speechExpiresAtMs = now + 7000L,
            )
        }
    }

    fun reviveKrappy() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = KarmaEngine.applyKarmaEvent(
            SurvivalEngine.applyRevive(current).copy(lastTickEpochMs = now),
            +5L,
            "Emergency rescue",
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                isSleeping = false,
                isSittingOnChair = false,
                speechText = "BACK FROM THE BRINK...",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "KRAPPY REVIVED! (+5 KARMA)",
            )
        }
        syncToCloud(updated)
    }

    fun purchaseOrUseItem(item: ShopItem) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.applyPurchase(current, item, catalog)
        if (updated == null) {
            _session.update {
                it.copy(
                    statusBanner = when {
                        !KarmaEngine.isItemUnlocked(current, item) ->
                            "LOCKED: NEED ${item.requiredKarma} KARMA (${item.streetCredTier})"
                        current.coins < item.price ->
                            "NEED $${item.price - current.coins} MORE! PLAY HUSTLE!"
                        else ->
                            "ALREADY OWNED!"
                    }
                )
            }
            return
        }
        var stamped = DailyMissionEngine.advanceProgress(
            updated.copy(lastTickEpochMs = now),
            MissionType.COLLECT_ITEMS,
            1L,
        )
        val karmaGain = when (item.category) {
            ItemCategory.FURNITURE -> 4L
            ItemCategory.CONSUMABLE -> 2L
            else -> 1L
        }
        stamped = KarmaEngine.applyKarmaEvent(stamped, karmaGain, "Bought ${item.name}")
        val nextScanner = if (item.id == PoliceScannerEngine.SCANNER_ITEM_ID) {
            _session.value.scannerState.copy(
                isOwned = true,
                isPowerOn = true,
                isCollapsed = false,
                currentTransmission = "SCANNER ARMED • MONITORING LAPD CTRL",
            )
        } else {
            _session.value.scannerState
        }
        val destName = when {
            item.isFoodOrDrink -> {
                if (InventoryEngine.countOf(stamped.fridgeSlots, item.id) >
                    InventoryEngine.countOf(current.fridgeSlots, item.id)
                ) "FRIDGE" else "BACKPACK"
            }
            item.isCleaningSupply -> "BACKPACK"
            else -> null
        }
        _localSave.value = stamped
        _session.update {
            it.copy(
                speechText = when (destName) {
                    "FRIDGE" -> "STOCKED ${item.name.uppercase()} IN THE FRIDGE!"
                    "BACKPACK" -> "PACKED ${item.name.uppercase()} IN MY BAG!"
                    else -> "FRESH ${item.name.uppercase()}!"
                },
                speechExpiresAtMs = now + 7000L,
                statusBanner = if (destName != null) {
                    "STOCKED ${item.name.uppercase()} IN $destName (-$${item.price}, +$karmaGain KARMA)"
                } else {
                    "BOUGHT ${item.name.uppercase()} (-$${item.price}, +$karmaGain KARMA)"
                },
                scannerState = nextScanner,
            )
        }
        syncToCloud(stamped)
    }

    fun equipItem(item: ShopItem) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = SurvivalEngine.equipOwnedItem(current, item).copy(lastTickEpochMs = now)
        val nextScanner = if (item.id == PoliceScannerEngine.SCANNER_ITEM_ID) {
            _session.value.scannerState.copy(
                isOwned = true,
                isPowerOn = true,
                isCollapsed = false,
                currentTransmission = "SCANNER ONLINE • SCANNING LAPD UHF",
            )
        } else {
            _session.value.scannerState
        }
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "ROCKIN' ${item.name.uppercase()}.",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "EQUIPPED ${item.name.uppercase()}",
                scannerState = nextScanner,
            )
        }
        syncToCloud(updated)
    }

    /**
     * Toggles the Police Scanner ON/OFF if owned, or purchases & activates it directly if affordable.
     * Returns `true` if turned ON, `false` if turned OFF, or `null` if blocked (insufficient funds / low battery).
     */
    fun acquireOrToggleScanner(): Boolean? {
        val current = _localSave.value ?: return null
        val sess = _session.value
        val now = System.currentTimeMillis()

        if (!PoliceScannerEngine.isOwned(current)) {
            val scannerItem = catalog.firstOrNull { it.id == PoliceScannerEngine.SCANNER_ITEM_ID }
            if (scannerItem == null) {
                _session.update { it.copy(statusBanner = "SCANNER NOT FOUND IN CATALOG") }
                return null
            }
            if (current.coins < scannerItem.price) {
                _session.update {
                    it.copy(
                        statusBanner = "POLICE SCANNER COSTS $${scannerItem.price} — PLAY HUSTLE!",
                        speechText = "NEED $${scannerItem.price - current.coins} MORE FOR THAT SCANNER.",
                        speechExpiresAtMs = now + 7000L,
                    )
                }
                return null
            }
            purchaseOrUseItem(scannerItem)
            return true
        }

        val currentScanner = sess.scannerState
        if (!current.proScannerUnlocked && !currentScanner.isPowerOn && currentScanner.battery < 5.0) {
            _session.update {
                it.copy(statusBanner = "SCANNER BATTERY TOO LOW (${currentScanner.battery.toInt()}%) — CHARGING!")
            }
            return null
        }

        val nextPower = !currentScanner.isPowerOn
        val nextManualOff = !nextPower
        val effectiveBattery = if (current.proScannerUnlocked) 100.0 else currentScanner.battery
        val battLabel = if (current.proScannerUnlocked) "INF" else "${effectiveBattery.toInt()}%"
        val nextScanner = currentScanner.copy(
            isOwned = true,
            isPowerOn = nextPower,
            manualPowerOff = nextManualOff,
            isTtsSpeaking = if (!nextPower) false else currentScanner.isTtsSpeaking,
            battery = effectiveBattery,
            isCollapsed = if (nextPower) false else currentScanner.isCollapsed,
            carrierHangTicks = 0,
            quietTicksRemaining = 0,
            currentTransmission = if (nextPower) {
                "SCAN ${currentScanner.bankFilter.shortTag} • ${currentScanner.activeChannel.bandLabel}"
            } else {
                "SCANNER OFF • BATT $battLabel"
            },
            squelchOpenSeq = currentScanner.squelchOpenSeq + 1L,
        )
        val updatedSave = current.copy(
            scannerManualPowerOff = nextManualOff,
            lastTickEpochMs = now,
        )
        _localSave.value = updatedSave
        _session.update {
            it.copy(
                scannerState = nextScanner,
                statusBanner = if (nextPower) {
                    "SCANNER ON (${nextScanner.activeChannel.code} ${nextScanner.activeChannel.agency.badge})"
                } else if (current.proScannerUnlocked) {
                    "SCANNER OFF (PRO BATTERY INF)"
                } else {
                    "SCANNER OFF (CHARGING)"
                },
            )
        }
        syncToCloud(updatedSave)
        return nextPower
    }

    fun setScannerPower(powerOn: Boolean): Boolean? {
        val current = _localSave.value ?: return null
        if (!PoliceScannerEngine.isOwned(current)) {
            return if (powerOn) acquireOrToggleScanner() else null
        }
        val currentPower = _session.value.scannerState.isPowerOn
        return if (currentPower == powerOn) currentPower else acquireOrToggleScanner()
    }

    fun setScannerTtsSpeaking(speaking: Boolean) {
        _session.update { sess ->
            val s = sess.scannerState
            if (s.isTtsSpeaking == speaking) {
                sess
            } else {
                sess.copy(
                    scannerState = s.copy(
                        isTtsSpeaking = speaking,
                        carrierHangTicks = if (speaking) s.carrierHangTicks.coerceAtLeast(2) else 0,
                        quietTicksRemaining = if (!speaking) 0 else s.quietTicksRemaining,
                    ),
                )
            }
        }
    }

    fun cycleScannerChannel(step: Int = 1) {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned || !s.isPowerOn) return
        val nextIdx = PoliceScannerEngine.nextChannelIndex(
            currentIndex = s.channelIndex,
            bankFilter = s.bankFilter,
            areaFilter = s.areaFilter,
            step = step,
        )
        val nextCh = PoliceScannerEngine.CHANNELS[nextIdx]
        _session.update {
            it.copy(
                scannerState = s.copy(
                    channelIndex = nextIdx,
                    carrierHangTicks = 0,
                    quietTicksRemaining = 2,
                    isLockedOnThreat = false,
                    activeServiceAlert = null,
                    currentTransmission = "TUNED ${nextCh.code} (${nextCh.area.shortTag}) • ${nextCh.bandLabel}",
                    scanTickSeq = s.scanTickSeq + 1L,
                ),
            )
        }
    }

    fun toggleScannerHold() {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned || !s.isPowerOn) return
        val nextHold = !s.isHoldActive
        val ch = s.activeChannel
        _session.update {
            it.copy(
                scannerState = s.copy(
                    isHoldActive = nextHold,
                    currentTransmission = if (nextHold) {
                        "HOLD ${ch.code} • ${ch.dispatcherName}"
                    } else {
                        "RESUMED ${s.areaFilter.shortTag} ${s.bankFilter.shortTag} SCAN"
                    },
                    scanTickSeq = s.scanTickSeq + 1L,
                ),
                statusBanner = if (nextHold) {
                    "SCANNER HOLD LOCKED ON ${ch.code} (${ch.area.shortTag})"
                } else {
                    "SCANNER SWEEPING ${s.areaFilter.displayName} • ${s.bankFilter.displayName}"
                },
            )
        }
    }

    fun cycleScannerBank() {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned || !s.isPowerOn) return
        val nextBank = s.bankFilter.next()
        val targetIdx = if (nextBank.matches(s.activeChannel.agency) && s.areaFilter.matches(s.activeChannel.area)) {
            s.channelIndex
        } else {
            PoliceScannerEngine.firstChannelInFilter(nextBank, s.areaFilter)
        }
        val nextCh = PoliceScannerEngine.CHANNELS[targetIdx]
        _session.update {
            it.copy(
                scannerState = s.copy(
                    bankFilter = nextBank,
                    channelIndex = targetIdx,
                    carrierHangTicks = 0,
                    quietTicksRemaining = 1,
                    isLockedOnThreat = false,
                    currentTransmission = "${nextCh.area.shortTag} ${nextBank.shortTag} • ${nextCh.code} ${nextCh.dispatcherName}",
                    scanTickSeq = s.scanTickSeq + 1L,
                ),
                statusBanner = "SCANNER BANK: ${s.areaFilter.displayName} • ${nextBank.displayName}",
            )
        }
    }

    fun cycleScannerArea() {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned || !s.isPowerOn) return
        val nextArea = s.areaFilter.next()
        val targetIdx = if (nextArea.matches(s.activeChannel.area) && s.bankFilter.matches(s.activeChannel.agency)) {
            s.channelIndex
        } else {
            PoliceScannerEngine.firstChannelInFilter(s.bankFilter, nextArea)
        }
        val nextCh = PoliceScannerEngine.CHANNELS[targetIdx]
        _session.update {
            it.copy(
                scannerState = s.copy(
                    areaFilter = nextArea,
                    channelIndex = targetIdx,
                    carrierHangTicks = 0,
                    quietTicksRemaining = 1,
                    isLockedOnThreat = false,
                    activeServiceAlert = null,
                    currentTransmission = "[${nextCh.code}] ${nextArea.displayName} • ${nextCh.bandLabel}",
                    scanTickSeq = s.scanTickSeq + 1L,
                ),
                statusBanner = "SCANNER ZONE: ${nextArea.displayName} (${nextCh.code} ${nextCh.bandLabel})",
            )
        }
    }

    fun toggleScannerCollapsed() {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned) return
        _session.update {
            it.copy(scannerState = s.copy(isCollapsed = !s.isCollapsed))
        }
    }

    fun selectScannerChannelIndex(targetIdx: Int) {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned || !s.isPowerOn) return
        val clamped = targetIdx.coerceIn(0, PoliceScannerEngine.CHANNELS.lastIndex)
        val nextCh = PoliceScannerEngine.CHANNELS[clamped]
        _session.update {
            it.copy(
                scannerState = s.copy(
                    channelIndex = clamped,
                    carrierHangTicks = 0,
                    quietTicksRemaining = 1,
                    isLockedOnThreat = false,
                    activeServiceAlert = null,
                    currentTransmission = "PRESET [${nextCh.code}] ${nextCh.area.shortTag} • ${nextCh.bandLabel}",
                    scanTickSeq = s.scanTickSeq + 1L,
                ),
                statusBanner = "TUNED PRESET: ${nextCh.code} ${nextCh.bandLabel} (${nextCh.frequencyMhz})",
            )
        }
    }

    fun replayScannerDispatch() {
        val sess = _session.value
        val s = sess.scannerState
        if (!s.isOwned || !s.isPowerOn) return
        val replayText = when {
            PoliceScannerEngine.shouldSpeakTransmission(s.currentTransmission) -> s.currentTransmission
            PoliceScannerEngine.shouldSpeakTransmission(s.lastDispatchTransmission) -> s.lastDispatchTransmission
            else -> ""
        }
        if (replayText.isBlank()) {
            _session.update { it.copy(statusBanner = "NO DISPATCH IN AUDIO BUFFER YET") }
            return
        }
        _session.update {
            it.copy(
                scannerState = s.copy(
                    currentTransmission = replayText,
                    replaySeq = s.replaySeq + 1L,
                    squelchOpenSeq = s.squelchOpenSeq + 1L,
                    carrierHangTicks = 4,
                    quietTicksRemaining = 0,
                ),
                statusBanner = "REPLAYING DISPATCH AUDIO BUFFER",
            )
        }
    }

    fun repairFurniture(itemId: String) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val conds = current.furnitureCondition.toMutableMap()
        val currentCond = conds[itemId] ?: 100.0
        if (currentCond >= 99.0) {
            _session.update { it.copy(statusBanner = "ITEM IS ALREADY IN GOOD CONDITION!") }
            return
        }
        val item = catalog.firstOrNull { it.id == itemId }
        val itemName = item?.name ?: itemId.removePrefix("furn_").replace('_', ' ').uppercase()
        val cost = SurvivalEngine.repairCostForFurniture(itemId, currentCond, item)
        if (current.coins < cost) {
            _session.update { it.copy(statusBanner = "NEED $$cost TO REPAIR ${itemName.uppercase()}!") }
            return
        }
        conds[itemId] = 100.0
        val afterPay = SurvivalEngine.recordTransaction(current, "Repaired $itemName", -cost, "REPAIR", now)
        val newComfort = SurvivalEngine.calculateComfort(afterPay.ownedFurnitureIds, catalog, conds)
        val updated = afterPay.copy(
            furnitureCondition = conds,
            comfortRating = newComfort,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "PATCHED UP ${itemName.uppercase()}. GOOD AS NEW.",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "REPAIRED ${itemName.uppercase()} (-$$cost, 100% DURABILITY)",
            )
        }
        syncToCloud(updated)
    }

    fun repairDoor() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (current.doorCondition >= 99.0) {
            _session.update { it.copy(statusBanner = "APARTMENT DOOR IS ALREADY INTACT!") }
            return
        }
        val repaired = SurvivalEngine.repairDoor(current, cost = 20L, nowMs = now)
        if (repaired == null) {
            _session.update {
                it.copy(
                    statusBanner = "NEED $20 COINS TO FIX THE KICKED-IN DOOR!",
                    speechText = "DOOR'S BUSTED... NEED $20 TO FIX THE HINGES!",
                    speechExpiresAtMs = now + 7000L,
                )
            }
            return
        }
        _localSave.value = repaired
        _session.update {
            it.copy(
                speechText = "BOLTED THE DOOR BACK ON THE HINGES!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "REPAIRED APARTMENT DOOR (-$20, 100% INTACT)",
            )
        }
        syncToCloud(repaired)
    }

    fun repairWindow() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (current.windowCondition >= 99.0) {
            _session.update { it.copy(statusBanner = "STREET WINDOW IS ALREADY INTACT!") }
            return
        }
        val repaired = SurvivalEngine.repairWindow(current, cost = 20L, nowMs = now)
        if (repaired == null) {
            _session.update {
                it.copy(
                    statusBanner = "NEED $20 COINS TO GLAZE THE WINDOW!",
                    speechText = "WIND BLOWIN' IN... NEED $20 FOR NEW GLASS!",
                    speechExpiresAtMs = now + 7000L,
                )
            }
            return
        }
        _localSave.value = repaired
        _session.update {
            it.copy(
                windowCrackSpots = emptyList(),
                speechText = "FRESH PANE IN! NO MORE 6TH ST BRICKS GETTIN' IN.",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "REPAIRED STREET WINDOWS (-$20, 100% INTACT)",
            )
        }
        syncToCloud(repaired)
    }

    fun upgradeWindowBars() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (current.windowBarsInstalled) {
            _session.update { it.copy(statusBanner = "SECURITY BARS ALREADY INSTALLED!") }
            return
        }
        val upgraded = SurvivalEngine.upgradeWindowBars(current, nowMs = now)
        if (upgraded == null) {
            _session.update {
                it.copy(
                    statusBanner = "NEED $${SurvivalEngine.WINDOW_BARS_COST} COINS FOR SECURITY BARS!",
                    speechText = "NEED $${SurvivalEngine.WINDOW_BARS_COST} FOR STEEL SECURITY BARS!",
                    speechExpiresAtMs = now + 6000L,
                )
            }
            return
        }
        val boosted = KarmaEngine.applyKarmaEvent(upgraded, +4L, "Installed Window Security Bars")
        _localSave.value = boosted
        _session.update {
            it.copy(
                speechText = "BOLTED STEEL BARS ACROSS THE 6TH ST WINDOWS!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "SECURITY BARS INSTALLED (-$${SurvivalEngine.WINDOW_BARS_COST}, +4 KARMA)",
            )
        }
        syncToCloud(boosted)
    }

    fun upgradeWindowReinforced() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (current.windowReinforcedGlass) {
            _session.update { it.copy(statusBanner = "REINFORCED GLASS ALREADY INSTALLED!") }
            return
        }
        val upgraded = SurvivalEngine.upgradeWindowReinforced(current, nowMs = now)
        if (upgraded == null) {
            _session.update {
                it.copy(
                    statusBanner = "NEED $${SurvivalEngine.WINDOW_REINFORCED_COST} COINS FOR REINFORCED GLASS!",
                    speechText = "NEED $${SurvivalEngine.WINDOW_REINFORCED_COST} FOR LAMINATED GLASS!",
                    speechExpiresAtMs = now + 6000L,
                )
            }
            return
        }
        val boosted = KarmaEngine.applyKarmaEvent(upgraded, +3L, "Installed Reinforced Window Glass")
        _localSave.value = boosted
        _session.update {
            it.copy(
                speechText = "LAMINATED ARMOR GLASS! LET 'EM THROW BRICKS NOW!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "REINFORCED GLASS INSTALLED (-$${SurvivalEngine.WINDOW_REINFORCED_COST}, +3 KARMA)",
            )
        }
        syncToCloud(boosted)
    }

    fun storeFurnitureItem(itemId: String) {
        val current = _localSave.value ?: return
        if (!current.ownedFurnitureIds.contains(itemId)) return
        if (current.storedFurnitureIds.contains(itemId)) return
        val now = System.currentTimeMillis()
        val itemName = catalog.firstOrNull { it.id == itemId }?.name?.uppercase()
            ?: itemId.removePrefix("furn_").replace('_', ' ').uppercase()
        val updated = current.copy(
            storedFurnitureIds = (current.storedFurnitureIds + itemId).distinct(),
            lockedFurnitureIds = current.lockedFurnitureIds.filterNot { it == itemId },
            furniturePositions = current.furniturePositions - itemId,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                isSittingOnChair = if (itemId == "furn_broken_chair") false else it.isSittingOnChair,
                speechText = "PACKED $itemName INTO THE STORAGE BOX.",
                speechExpiresAtMs = now + 5000L,
                statusBanner = "STORED $itemName IN APARTMENT BOX",
            )
        }
        syncToCloud(updated)
    }

    fun retrieveFurnitureItem(itemId: String) {
        val current = _localSave.value ?: return
        if (!current.storedFurnitureIds.contains(itemId)) return
        val now = System.currentTimeMillis()
        val itemName = catalog.firstOrNull { it.id == itemId }?.name?.uppercase()
            ?: itemId.removePrefix("furn_").replace('_', ' ').uppercase()
        val updated = current.copy(
            storedFurnitureIds = current.storedFurnitureIds.filterNot { it == itemId },
            lockedFurnitureIds = current.lockedFurnitureIds.filterNot { it == itemId },
            furniturePositions = current.furniturePositions - itemId,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                furnitureDropSeq = it.furnitureDropSeq + 1L,
                lastDroppedFurnitureId = itemId,
                speechText = "DROPPED $itemName INTO THE APARTMENT!",
                speechExpiresAtMs = now + 5000L,
                statusBanner = "DROPPED $itemName • DRAG TO MOVE & LOCK",
            )
        }
        syncToCloud(updated)
    }

    fun updateFurniturePosition(itemId: String, xFrac: Float, yFrac: Float) {
        val current = _localSave.value ?: return
        if (itemId != "furn_broken_chair" && !current.ownedFurnitureIds.contains(itemId)) return
        val now = System.currentTimeMillis()
        val encoded = String.format(
            java.util.Locale.US,
            "%.4f,%.4f",
            xFrac.coerceIn(0.01f, 0.99f),
            yFrac.coerceIn(0.02f, 0.99f),
        )
        val updated = current.copy(
            furniturePositions = current.furniturePositions + (itemId to encoded),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        syncToCloud(updated)
    }

    fun toggleFurnitureLock(itemId: String, xFrac: Float? = null, yFrac: Float? = null) {
        val current = _localSave.value ?: return
        if (itemId != "furn_broken_chair" && !current.ownedFurnitureIds.contains(itemId)) return
        val now = System.currentTimeMillis()
        val itemName = catalog.firstOrNull { it.id == itemId }?.name?.uppercase()
            ?: itemId.removePrefix("furn_").replace('_', ' ').uppercase()
        val wasLocked = current.lockedFurnitureIds.contains(itemId)
        val nextLocked = if (wasLocked) {
            current.lockedFurnitureIds.filterNot { it == itemId }
        } else {
            (current.lockedFurnitureIds + itemId).distinct()
        }
        val nextPositions = if (!wasLocked && xFrac != null && yFrac != null) {
            val encoded = String.format(
                java.util.Locale.US,
                "%.4f,%.4f",
                xFrac.coerceIn(0.01f, 0.99f),
                yFrac.coerceIn(0.02f, 0.99f),
            )
            current.furniturePositions + (itemId to encoded)
        } else {
            current.furniturePositions
        }
        val updated = current.copy(
            lockedFurnitureIds = nextLocked,
            furniturePositions = nextPositions,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = if (wasLocked) {
                    "UNLOCKED $itemName — DRAG TO REPOSITION"
                } else {
                    "LOCKED $itemName INTO POSITION"
                },
            )
        }
        syncToCloud(updated)
    }

    fun setAllFurnitureLocked(lockAll: Boolean) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val storedSet = current.storedFurnitureIds.toSet()
        val activeIds = (listOf("furn_broken_chair") + current.ownedFurnitureIds)
            .distinct()
            .filterNot { it in storedSet }
        val nextLocked = if (lockAll) activeIds else emptyList()
        val updated = current.copy(
            lockedFurnitureIds = nextLocked,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = if (lockAll) {
                    "LOCKED ALL ${nextLocked.size} APARTMENT ITEMS"
                } else {
                    "UNLOCKED ALL APARTMENT ITEMS"
                },
            )
        }
        syncToCloud(updated)
    }

    fun purchasePawnItem(item: ShopItem) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val dynamicPrice = SurvivalEngine.computeDynamicPawnPrice(item, current)
        val updated = SurvivalEngine.applyPawnPurchase(current, item, catalog, nowMs = now)
        if (updated == null) {
            _session.update {
                it.copy(
                    statusBanner = when {
                        current.ownedFurnitureIds.contains(item.id) -> "${item.name.uppercase()} ALREADY OWNED!"
                        current.coins < dynamicPrice -> "PAWN PRICE $$dynamicPrice — NEED $${dynamicPrice - current.coins} MORE!"
                        else -> "CANNOT PURCHASE RIGHT NOW"
                    }
                )
            }
            return
        }
        val withMission = DailyMissionEngine.advanceProgress(
            updated.copy(lastTickEpochMs = now),
            MissionType.COLLECT_ITEMS,
            1L,
        )
        val boosted = KarmaEngine.applyKarmaEvent(withMission, +4L, "Pawn Shop: ${item.name}")
        _localSave.value = boosted
        _session.update {
            it.copy(
                speechText = "SCORED A ${item.name.uppercase()} FROM THE PAWN SHOP!",
                speechExpiresAtMs = now + 6500L,
                statusBanner = "PAWNED ${item.name.uppercase()} FOR $$dynamicPrice! (+4 KARMA)",
            )
        }
        syncToCloud(boosted)
    }

    fun onRagdollPoseRelax() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (now - lastPoseRelaxAtMs < 4500L) return
        lastPoseRelaxAtMs = now
        val relaxed = DailyMissionEngine.advanceProgress(
            SurvivalEngine.applyPoseRelaxation(current).copy(lastTickEpochMs = now),
            MissionType.RAGDOLL_PLAY,
            1L,
        )
        _localSave.value = relaxed
        _session.update {
            it.copy(
                isSleeping = false,
                speechText = "AHH... STRETCHIN' OUT FEELS REAL RELAXING.",
                speechExpiresAtMs = now + 5000L,
                statusBanner = "POSE STRESS RELIEF (+5 MOOD, +3 ENERGY)",
            )
        }
        syncToCloud(relaxed)
    }

    fun toggleBoombox() {
        val current = _localSave.value ?: return
        if (!current.ownedFurnitureIds.contains("furn_boombox")) return
        val now = System.currentTimeMillis()
        val nextPlaying = !_session.value.boomboxPlaying
        val station = LaRadioStation.byIndex(_session.value.boomboxStationIndex)
        _session.update {
            it.copy(
                boomboxPlaying = nextPlaying,
                statusBanner = if (nextPlaying) {
                    "BOOMBOX ON: ${station.frequency} ${station.callSign}"
                } else {
                    "BOOMBOX TURNED OFF"
                },
                speechText = if (nextPlaying) {
                    "BUMPIN' ${station.callSign} ON E 6TH ST!"
                } else {
                    "GIVIN' THE EARS A BREAK."
                },
                speechExpiresAtMs = now + 5000L,
            )
        }
    }

    fun cycleBoomboxStation() {
        val current = _localSave.value ?: return
        if (!current.ownedFurnitureIds.contains("furn_boombox")) return
        val now = System.currentTimeMillis()
        val curIdx = _session.value.boomboxStationIndex
        val nextIdx = (curIdx + 1) % LaRadioStation.entries.size
        val nextPlaying = if (!_session.value.boomboxPlaying) true else nextIdx != 0
        val station = LaRadioStation.byIndex(if (_session.value.boomboxPlaying) nextIdx else curIdx)
        _session.update {
            it.copy(
                boomboxPlaying = nextPlaying,
                boomboxStationIndex = if (nextPlaying && it.boomboxPlaying) nextIdx else it.boomboxStationIndex,
                statusBanner = if (nextPlaying) {
                    "LA RADIO TUNED: ${station.frequency} ${station.callSign} (${station.genre})"
                } else {
                    "BOOMBOX POWERED OFF"
                },
                speechText = if (nextPlaying) "LOCKED INTO ${station.callSign}!" else "BOOMBOX OFF FOR NOW.",
                speechExpiresAtMs = now + 5000L,
            )
        }
    }

    fun nextBoomboxStation() {
        val current = _localSave.value ?: return
        if (!current.ownedFurnitureIds.contains("furn_boombox")) return
        val now = System.currentTimeMillis()
        val curIdx = _session.value.boomboxStationIndex
        val nextIdx = (curIdx + 1) % LaRadioStation.entries.size
        val station = LaRadioStation.byIndex(nextIdx)
        _session.update {
            it.copy(
                boomboxPlaying = true,
                boomboxStationIndex = nextIdx,
                statusBanner = "LA RADIO: ${station.frequency} ${station.callSign} (${station.genre})",
                speechText = "LOCKED INTO ${station.callSign}!",
                speechExpiresAtMs = now + 5000L,
            )
        }
    }

    fun prevBoomboxStation() {
        val current = _localSave.value ?: return
        if (!current.ownedFurnitureIds.contains("furn_boombox")) return
        val now = System.currentTimeMillis()
        val count = LaRadioStation.entries.size
        val curIdx = _session.value.boomboxStationIndex
        val prevIdx = ((curIdx - 1) % count + count) % count
        val station = LaRadioStation.byIndex(prevIdx)
        _session.update {
            it.copy(
                boomboxPlaying = true,
                boomboxStationIndex = prevIdx,
                statusBanner = "LA RADIO: ${station.frequency} ${station.callSign} (${station.genre})",
                speechText = "TUNED BACK TO ${station.callSign}!",
                speechExpiresAtMs = now + 5000L,
            )
        }
    }

    fun setBoomboxPlaying(playing: Boolean) {
        val current = _localSave.value ?: return
        if (!current.ownedFurnitureIds.contains("furn_boombox")) return
        if (_session.value.boomboxPlaying == playing) return
        toggleBoombox()
    }

    fun onWindowTapped() {
        val current = _localSave.value ?: return
        val armorNote = buildString {
            if (current.windowBarsInstalled) append(" • BARS ON")
            if (current.windowReinforcedGlass) append(" • REINFORCED")
        }
        _session.update {
            it.copy(
                windowPromptSeq = it.windowPromptSeq + 1L,
                statusBanner = "WINDOW ${current.windowCondition.toInt()}% INTACT$armorNote — FIX OR UPGRADE",
            )
        }
    }

    fun onBrickDisposed(inTrash: Boolean, byKrappy: Boolean) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val karmaGain = if (inTrash) 2L else 1L
        val afterKarma = KarmaEngine.applyKarmaEvent(current, karmaGain, if (inTrash) "Trashed street brick" else "Tossed out brick")
        val withScrap = if (inTrash) AchievementEngine.addScraps(afterKarma, 1L) else afterKarma
        val updated = withScrap.copy(
            happiness = (withScrap.happiness + 2.5).coerceAtMost(100.0),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = when {
                    inTrash && byKrappy -> "TOSSED THAT BRICK STRAIGHT IN THE CAN!"
                    byKrappy -> "CHUCKED THAT BRICK RIGHT BACK OUT!"
                    inTrash -> "GOOD LOOKS TRASHIN' THAT BRICK!"
                    else -> "OUT THE WINDOW! KEEP 6TH ST OFF MY FLOOR!"
                },
                speechExpiresAtMs = now + 5000L,
                statusBanner = if (inTrash) {
                    "BRICK TRASHED (+$karmaGain KARMA, +3 MOOD)"
                } else {
                    "BRICK TOSSED OUT WINDOW (+$karmaGain KARMA, +3 MOOD)"
                },
            )
        }
        syncToCloud(updated)
    }

    fun updateLooseBricksCount(count: Int) {
        if (_session.value.looseBricksCount != count) {
            _session.update { it.copy(looseBricksCount = count) }
        }
    }

    fun onLiveObjectInteraction(itemId: String, actorName: String?) {
        val now = System.currentTimeMillis()
        val itemName = catalog.firstOrNull { it.id == itemId }?.name?.uppercase()
            ?: itemId.removePrefix("furn_").replace('_', ' ').uppercase()
        val msg = if (!actorName.isNullOrBlank()) {
            "${actorName.uppercase()} CHECKED OUT THE $itemName"
        } else {
            "USED $itemName IN APARTMENT"
        }
        _session.update {
            it.copy(
                statusBanner = msg,
                speechText = if (actorName == null) "THAT $itemName HITS!" else it.speechText,
                speechExpiresAtMs = if (actorName == null) now + 4000L else it.speechExpiresAtMs,
            )
        }
    }

    private fun seedWindowSpotsForCondition(condition: Double): List<String> {
        val spots = mutableListOf<String>()
        if (condition < 85.0) spots += "1:0.56,0.44"
        if (condition < 60.0) spots += "0:0.30,0.68"
        if (condition < 35.0) spots += "2:0.64,0.34"
        return spots
    }

    fun recordMinigameItemCollected() {
        val current = _localSave.value ?: return
        val withMission = DailyMissionEngine.advanceProgress(current, MissionType.COLLECT_ITEMS, 1L)
        val updated = AchievementEngine.addScraps(withMission, 1L)
        if (updated !== current) {
            _localSave.value = updated
            backupStore?.saveBackup(currentUserId, updated, pendingSync = true, commitImmediately = false)
            hasDirtyLocalChanges = true
        }
    }

    fun recordMinigameResult(earnedCoins: Int, score: Int) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = DailyMissionEngine.advanceProgress(
            SurvivalEngine.applyMinigameReward(current, earnedCoins, score).copy(lastTickEpochMs = now),
            MissionType.MINIGAME_ROUND,
            1L,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "STACKED +$$earnedCoins ON E 6TH!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "HUSTLE PAYOUT: +$$earnedCoins (SCORE $score)",
            )
        }
        syncToCloud(updated, commitBackupNow = true)
    }

    fun consumeLocationMinigamePlay(): Boolean {
        val current = _localSave.value ?: return false
        val dateKey = DailyMissionEngine.dateKeyFor(System.currentTimeMillis())
        if (!SurvivalEngine.canPlayLocationMinigame(current, dateKey)) {
            return false
        }
        val updated = SurvivalEngine.consumeLocationMinigamePlay(current, dateKey)
        _localSave.value = updated
        syncToCloud(updated)
        return true
    }

    fun grantBonusLocationMinigamePlay() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val dateKey = DailyMissionEngine.dateKeyFor(now)
        val updated = SurvivalEngine.grantBonusLocationMinigamePlay(current, dateKey)
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "BONUS PLAY UNLOCKED! +1 LOCATION MINI-GAME ROUND READY",
                speechText = "GOOD LOOKS! ONE MORE ROUND ON THE BLOCK!",
                speechExpiresAtMs = now + 5000L,
            )
        }
        syncToCloud(updated)
    }

    fun recordLocationMinigameResult(
        gameTitle: String,
        earnedCoins: Int,
        score: Int,
        karmaDelta: Long,
        performedWell: Boolean,
    ) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val appliedBase = SurvivalEngine.applyLocationMinigameResult(
            save = current,
            gameTitle = gameTitle,
            earnedCoins = earnedCoins,
            score = score,
            karmaDelta = karmaDelta,
            performedWell = performedWell,
            nowMs = now,
        ).copy(lastTickEpochMs = now)
        val scrapBonus = when {
            gameTitle.contains("SORT", ignoreCase = true) ->
                (score.coerceAtLeast(0) / 5).coerceAtLeast(if (performedWell) 6 else 2).toLong()
            performedWell -> 2L
            else -> 0L
        }
        val applied = AchievementEngine.addScraps(appliedBase, scrapBonus)
        val updated = DailyMissionEngine.advanceProgress(applied, MissionType.MINIGAME_ROUND, 1L)
        _localSave.value = updated
        val needSummary = if (performedWell) "+12 MOOD +8 ENERGY" else "-8 HUNGER -8 SLEEP"
        val cashSummary = if (earnedCoins >= 0) "+$$earnedCoins" else "-$${-earnedCoins}"
        val scrapSuffix = if (scrapBonus > 0L) " | +$scrapBonus SCRAPS" else ""
        _session.update {
            it.copy(
                speechText = if (performedWell) {
                    "CRUSHED $gameTitle! $cashSummary!"
                } else {
                    "ROUGH RUN AT $gameTitle... NEED REST."
                },
                speechExpiresAtMs = now + 6500L,
                statusBanner = "$gameTitle: $cashSummary | SCORE $score | $needSummary$scrapSuffix",
            )
        }
        syncToCloud(updated)
    }

    fun useScavengedItem(item: ScavengedItem) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        var updated = ScavengerEngine.applyItemToSave(current, item).copy(lastTickEpochMs = now)
        if (item.furnitureRepairBonus > 0.0) {
            updated = updated.copy(
                comfortRating = SurvivalEngine.calculateComfort(
                    updated.ownedFurnitureIds,
                    catalog,
                    updated.furnitureCondition,
                ),
            )
        }
        if (item.scannerBatteryBonus > 0.0) {
            _session.update { sess ->
                sess.copy(
                    scannerState = sess.scannerState.copy(battery = 100.0),
                )
            }
        }
        updated = DailyMissionEngine.advanceProgress(updated, MissionType.COLLECT_ITEMS, 1L)
        _localSave.value = updated
        val banner = if (item.furnitureRepairBonus > 0.0) {
            "USED ${item.name.uppercase()}: PATCHED DOOR, WINDOW & GEAR!"
        } else {
            "USED ${item.name.uppercase()} FOR SURVIVAL"
        }
        _session.update {
            it.copy(
                speechText = "USED ${item.name.uppercase()}!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = banner,
            )
        }
        syncToCloud(updated)
    }

    fun recordScavengeHaul(
        items: List<ScavengedItem>,
        coins: Int,
        locationTitle: String,
    ) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        var updated = current
        var patchedSomething = false
        for (item in items) {
            updated = ScavengerEngine.applyItemToSave(updated, item)
            if (item.furnitureRepairBonus > 0.0) patchedSomething = true
            if (item.scannerBatteryBonus > 0.0) {
                _session.update { sess ->
                    sess.copy(
                        scannerState = sess.scannerState.copy(battery = 100.0),
                    )
                }
            }
        }
        updated = updated.copy(
            comfortRating = if (patchedSomething) {
                SurvivalEngine.calculateComfort(updated.ownedFurnitureIds, catalog, updated.furnitureCondition)
            } else {
                updated.comfortRating
            },
            lastTickEpochMs = now,
        )
        val scrapsGained = (items.size.toLong() * 5L).coerceAtLeast(3L)
        updated = AchievementEngine.addScraps(updated, scrapsGained)
        if (items.isNotEmpty()) {
            updated = DailyMissionEngine.advanceProgress(updated, MissionType.COLLECT_ITEMS, items.size.toLong())
        }
        updated = DailyMissionEngine.advanceProgress(updated, MissionType.MINIGAME_ROUND, 1L)
        _localSave.value = updated
        _session.update {
            it.copy(
                speechText = "HAULED ${items.size} ITEMS (+$scrapsGained SCRAPS) FROM ${locationTitle.uppercase()}!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "SCAVENGE HAUL: ${items.size} ITEMS • +$scrapsGained SCRAPS • +$$coins CASH" +
                    if (patchedSomething) " (+REPAIRED)" else "",
            )
        }
        syncToCloud(updated)
    }

    fun claimAchievement(badgeId: String): Long {
        val current = _localSave.value ?: return 0L
        val now = System.currentTimeMillis()
        val result = AchievementEngine.claimBadgeReward(current, badgeId, nowMs = now) ?: return 0L
        val stamped = result.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update {
            it.copy(
                speechText = "BADGE UNLOCKED: ${result.badge.title.uppercase()}! +$${result.coinsAwarded}!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "ACHIEVEMENT CLAIMED: ${result.badge.title} (+$${result.coinsAwarded}, +${result.karmaAwarded}★)",
            )
        }
        syncToCloud(stamped)
        return result.coinsAwarded
    }

    fun claimDailyMission(missionId: String): Long {
        val current = _localSave.value ?: return 0L
        val now = System.currentTimeMillis()
        val result = DailyMissionEngine.claimMission(current, missionId) ?: return 0L
        val stamped = result.updatedSave.copy(lastTickEpochMs = now)
        _localSave.value = stamped
        _session.update {
            it.copy(
                speechText = if (result.allClearBonusTriggered) {
                    "ALL MISSIONS CLEARED! +$${result.coinsAwarded}!"
                } else {
                    "MISSION DONE! +$${result.coinsAwarded}!"
                },
                speechExpiresAtMs = now + 7000L,
                statusBanner = if (result.allClearBonusTriggered) {
                    "DAILY CLEAR: +$${result.coinsAwarded} & +${result.karmaAwarded} KARMA!"
                } else {
                    "REWARD: +$${result.coinsAwarded} & +${result.karmaAwarded} KARMA!"
                },
            )
        }
        syncToCloud(stamped)
        return result.coinsAwarded
    }

    fun cycleWeatherManually() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        weatherCycleIndex = (weatherCycleIndex + 1) % WEATHER_ROTATION.size
        val next = WEATHER_ROTATION[weatherCycleIndex]
        val updated = current.copy(weather = next.name, lastTickEpochMs = now)
        _localSave.value = updated
        _session.update {
            it.copy(
                weatherSecondsRemaining = SurvivalEngine.WEATHER_PHASE_SECONDS,
                statusBanner = "WEATHER: ${next.label} (${next.effectSummary})",
            )
        }
        syncToCloud(updated)
    }

    fun cycleDayNightPhaseManually() {
        val nextProgress = DayNightCycleEngine.nextPresetProgress(_session.value.dayCycleProgress)
        val phase = DayNightCycleEngine.resolvePhase(nextProgress)
        val clock = DayNightCycleEngine.formatClock(nextProgress)
        _session.update {
            it.copy(
                dayCycleProgress = nextProgress,
                statusBanner = "TIME: $clock • ${phase.label}",
            )
        }
    }

    private fun pickSliceOfLifeThought(
        save: KrappySave,
        scannerOn: Boolean,
        tickCount: Long,
    ): String {
        val pool = mutableListOf(
            "PEEPIN' FOLKS ON 240 E 6TH ST SIDEWALK.",
            "CARS FLYIN' DOWN 6TH ST TOWARD ALAMEDA.",
            "LAPD & SWAT PATROLLIN' SAN JULIAN AGAIN.",
            "AIR-10 CHOPPER SWEEPIN' OVER 6TH & WALL...",
            "HEAR THAT METRO RAIL RUMBLIN' BELOW?",
            "LAX JET ROARIN' LOW OVER DTLA.",
        )
        if (save.windowCondition < 65.0) {
            pool += "THAT BUSTED WINDOW LETTIN' ALL THAT SMOG & WIND IN!"
        }
        if (save.doorCondition < 65.0) {
            pool += "SWAT KICKED MY DOOR HINGES CLEAN OFF..."
        }
        when (WeatherType.fromRaw(save.weather)) {
            WeatherType.RAIN -> pool += "RAIN SPLASHIN' OFF E 6TH ST CURB."
            WeatherType.STORM -> pool += "MAN THAT LIGHTNING LIT UP DTLA."
            WeatherType.SUNNY -> pool += "FOLKS HANGIN' BY THE 6TH ST LAMP TODAY."
            WeatherType.SMOG -> pool += "LA SMOG LOOKS LIKE TOASTED EXHAUST OUTSIDE."
            WeatherType.CLEAR -> pool += "CHILL NIGHT AT 240 E 6TH ST."
        }
        if (save.ownedFurnitureIds.contains("furn_boombox")) {
            pool += "THAT BOOMBOX BASS KEEPS THE ROOM ALIVE."
        }
        if (save.ownedFurnitureIds.contains("furn_arcade_tv")) {
            pool += "ARCADE CRT FLICKER HITS NOSTALGIC."
        }
        if (save.ownedFurnitureIds.contains("furn_potted_plant")) {
            pool += "PLANT'S STILL GREEN. DOIN' BETTER THAN ME."
        }
        if (save.ownedFurnitureIds.contains("furn_crate_lamp")) {
            pool += "WARM BULB ON THAT CRATE FEELS COZY."
        }
        if (save.ownedFurnitureIds.contains("furn_mini_fridge")) {
            pool += "MINI FRIDGE KEEPIN' THE DRINKS ICE COLD."
        }
        if (save.ownedFurnitureIds.contains("furn_microwave")) {
            pool += "MICROWAVE MAKES 2AM SLICES HIT DIFFERENT."
        }
        if (save.ownedFurnitureIds.contains("furn_wall_clock") ||
            save.ownedFurnitureIds.contains("furn_neon_clock")
        ) {
            pool += "AT LEAST I KNOW WHAT TIME IT IS NOW."
        }
        if (save.ownedFurnitureIds.contains("furn_box_fan")) {
            pool += "BOX FAN BLOWIN' OUT THAT ALLEY HEAT."
        }
        if (save.ownedFurnitureIds.contains("furn_stereo_deck")) {
            pool += "HI-FI STEREO GOT THE FLOORBOARDS SHAKIN'."
        }
        if (scannerOn) {
            pool += "SCANNER STATIC KEEPS ME ONE STEP AHEAD."
        }
        if (save.coins < 20L) {
            pool += "POCKETS LIGHT... NEED A 6TH ST HUSTLE."
        } else if (save.coins >= 80L) {
            pool += "GOT SOME CASH STACKED. MIGHT HIT PAWN DEPOT."
        }
        return pool[(tickCount % pool.size).toInt()]
    }

    fun purchaseStoreUpgrade(productId: String) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = StorefrontEngine.applyPurchase(current, productId, now)
        _localSave.value = updated
        _session.update { sess ->
            val nextScanner = if (productId == "upgrade_pro_scanner") {
                sess.scannerState.copy(
                    isOwned = true,
                    isPowerOn = true,
                    manualPowerOff = false,
                    battery = 100.0,
                )
            } else {
                sess.scannerState
            }
            sess.copy(
                scannerState = nextScanner,
                statusBanner = if (productId == "upgrade_pro_scanner") {
                    "PRO BATTERY INSTALLED • SCANNER INFINITE POWER ACTIVE!"
                } else {
                    "UNLOCKED UPGRADE: $productId"
                },
            )
        }
        syncToCloud(updated)
    }

    fun purchaseApartmentTheme(themeId: String) {
        val current = _localSave.value ?: return
        val updated = StorefrontEngine.applyThemePurchase(current, themeId)
        _localSave.value = updated
        _session.update { it.copy(statusBanner = "APARTMENT THEME APPLIED: $themeId") }
        syncToCloud(updated)
    }

    fun openSupplyCrate(tier: CrateTier, viaIap: Boolean): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val saleWindow = CrateEngine.currentSaleWindow(now)
        val neededCoins = saleWindow.effectiveCoins(tier)
        if (!viaIap && current.coins < neededCoins) {
            _session.update {
                it.copy(statusBanner = "NEED $${neededCoins - current.coins} MORE FOR ${tier.label.uppercase()}!")
            }
            return false
        }
        val outcome = CrateEngine.openCrate(
            save = current,
            tier = tier,
            catalog = catalog,
            viaIap = viaIap,
            nowMs = now,
        ) ?: return false
        _localSave.value = outcome.updatedSave
        val dropSummary = outcome.drops.joinToString(", ") { it.item.name }
        _session.update {
            it.copy(
                lastCrateOutcome = outcome,
                speechText = "CRACKED A ${tier.label.uppercase()}! SNAGGED ${dropSummary.uppercase()}!",
                speechExpiresAtMs = now + 7000L,
                statusBanner = "${tier.label.uppercase()} OPENED: +$${outcome.bonusCoins + outcome.duplicateTotalCoins} & ${outcome.drops.size} ITEMS!",
            )
        }
        syncToCloud(outcome.updatedSave)
        return true
    }

    fun dismissCrateOutcome() {
        _session.update { it.copy(lastCrateOutcome = null) }
    }

    fun recordTerrletWarzSpin(wagerCoins: Long, payoutCoins: Long, isJackpot: Boolean) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val safeWager = wagerCoins.coerceIn(0L, current.coins)
        val safePayout = payoutCoins.coerceAtLeast(0L)
        val netDelta = safePayout - safeWager
        var updated = current.copy(
            coins = (current.coins - safeWager + safePayout).coerceAtLeast(0L),
            totalEarned = current.totalEarned + safePayout,
            totalSpent = current.totalSpent + safeWager,
            minigamesCompleted = current.minigamesCompleted + 1L,
            highScore = maxOf(current.highScore, safePayout),
            lastTickEpochMs = now,
        )
        if (isJackpot) {
            updated = SurvivalEngine.recordTransaction(
                save = updated.copy(
                    coins = current.coins,
                    totalEarned = current.totalEarned,
                    totalSpent = current.totalSpent,
                ),
                title = "Terrlet Warz 💩💩💩 JACKPOT!",
                amount = netDelta,
                category = "ARCADE",
                nowMs = now,
            ).copy(
                minigamesCompleted = updated.minigamesCompleted,
                highScore = updated.highScore,
                lastTickEpochMs = now,
            )
            updated = KarmaEngine.applyKarmaEvent(updated, 8L, "Terrlet Warz Jackpot 💩💩💩!")
        } else if (safePayout > 0L) {
            updated = KarmaEngine.applyKarmaEvent(updated, 1L, "Terrlet Warz Slot Win")
        }
        _localSave.value = updated
        if (isJackpot) {
            _session.update {
                it.copy(
                    speechText = "💩💩💩 TRIPLE POOP JACKPOT!! +$$safePayout ON TERRLET WARZ!!",
                    speechExpiresAtMs = now + 7000L,
                    statusBanner = "TERRLET WARZ JACKPOT! WON +$$safePayout STREET BUCKS!",
                )
            }
        }
        syncToCloud(updated)
    }

    fun purchaseDiscountDeal(offer: DiscountDealOffer) {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        if (offer.isClaimedInCycle) {
            _session.update { it.copy(statusBanner = "DEAL ALREADY CLAIMED IN THIS CYCLE!") }
            return
        }
        if (offer.isAlreadyOwnedPermanent) {
            _session.update { it.copy(statusBanner = "${offer.title.uppercase()} IS ALREADY OWNED!") }
            return
        }
        if (offer.karmaRequirement > 0 && current.karma < offer.karmaRequirement) {
            _session.update {
                it.copy(statusBanner = "LOCKED: NEED ${offer.karmaRequirement} KARMA FOR ${offer.title.uppercase()}")
            }
            return
        }
        if (current.coins < offer.discountedPrice) {
            _session.update {
                it.copy(statusBanner = "NEED $${offer.discountedPrice - current.coins} MORE FOR ${offer.title.uppercase()}!")
            }
            return
        }

        val outcome = DealsEngine.applyDealPurchase(current, offer, catalog, now) ?: return
        val stamped = outcome.updatedSave.copy(lastTickEpochMs = now)
        val boughtScanner = (offer.payload as? DealRewardPayload.CatalogItem)?.item?.id ==
            PoliceScannerEngine.SCANNER_ITEM_ID
        val nextScanner = if (boughtScanner) {
            _session.value.scannerState.copy(
                isOwned = true,
                isPowerOn = true,
                isCollapsed = false,
                currentTransmission = "SCANNER ARMED • MONITORING LAPD CTRL",
            )
        } else {
            _session.value.scannerState
        }

        _localSave.value = stamped
        _session.update {
            it.copy(
                speechText = outcome.speechText,
                speechExpiresAtMs = now + 7000L,
                statusBanner = outcome.statusBanner,
                scannerState = nextScanner,
            )
        }
        syncToCloud(stamped)
    }

    fun grantAdminCash(amount: Long) {
        val current = _localSave.value ?: return
        val updated = current.copy(
            coins = current.coins + amount,
            totalEarned = current.totalEarned + amount,
        )
        _localSave.value = updated
        _session.update { it.copy(statusBanner = "ADMIN GRANTED +$$amount STREET BUCKS") }
        syncToCloud(updated)
    }

    fun unlockAllAdmin() {
        val current = _localSave.value ?: return
        val allCatalogIds = (current.ownedItemIds + catalog.filter { it.category != ItemCategory.FURNITURE }.map { it.id }).distinct()
        val allFurnitureIds = (current.ownedFurnitureIds + catalog.filter { it.category == ItemCategory.FURNITURE }.map { it.id }).distinct()
        val allConditions = current.furnitureCondition.toMutableMap().apply {
            allFurnitureIds.forEach { put(it, 100.0) }
        }
        val allThemeIds = (current.unlockedApartmentThemes + StorefrontEngine.APARTMENT_THEMES.map { it.id }).distinct()
        val updated = current.copy(
            proScannerUnlocked = true,
            autoWashUnlocked = true,
            unbreakableGearUnlocked = true,
            bigCashStashUnlocked = true,
            vipPassUnlocked = true,
            unlimitedPlaysUnlocked = true,
            ownedItemIds = allCatalogIds,
            ownedFurnitureIds = allFurnitureIds,
            furnitureCondition = allConditions,
            unlockedApartmentThemes = allThemeIds,
            storedFurnitureIds = emptyList(),
            doorCondition = 100.0,
            windowCondition = 100.0,
            windowBarsInstalled = true,
            windowReinforcedGlass = true,
        )
        _localSave.value = updated
        _session.update { it.copy(windowCrackSpots = emptyList(), statusBanner = "ADMIN UNLOCKED ALL UPGRADES, GEAR & THEMES!") }
        syncToCloud(updated)
    }

    fun adminAdjustKarma(delta: Long) {
        val current = _localSave.value ?: return
        val updated = current.copy(
            karma = (current.karma + delta).coerceIn(-1000L, 9999L),
        )
        _localSave.value = updated
        _session.update {
            it.copy(statusBanner = "ADMIN ADJUSTED STREET CRED (${if (delta >= 0) "+$delta" else "$delta"} -> ${updated.karma})")
        }
        syncToCloud(updated)
    }

    fun adminRefillAllNeeds() {
        val current = _localSave.value ?: return
        val repairedFurn = current.furnitureCondition.mapValues { 100.0 }
        val updated = current.copy(
            hunger = 100.0,
            sleep = 100.0,
            hygiene = 100.0,
            happiness = 100.0,
            energy = 100.0,
            doorCondition = 100.0,
            windowCondition = 100.0,
            furnitureCondition = repairedFurn,
        )
        _localSave.value = updated
        _session.update { it.copy(windowCrackSpots = emptyList(), statusBanner = "ADMIN MAXED ALL NEEDS & APARTMENT CONDITION (100%)") }
        syncToCloud(updated)
    }

    fun adminSetWeather(weatherType: WeatherType) {
        val current = _localSave.value ?: return
        val updated = current.copy(weather = weatherType.name)
        _localSave.value = updated
        _session.update {
            it.copy(
                weatherSecondsRemaining = SurvivalEngine.WEATHER_PHASE_SECONDS,
                statusBanner = "ADMIN SET WEATHER: ${weatherType.label}",
            )
        }
        syncToCloud(updated)
    }

    fun adminTriggerPatrolCheck() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val visit = PoliceInspectionEngine.createVisit(current, visitId = now, random = Random.Default)
        _session.update {
            it.copy(
                policeVisit = visit,
                doorKnockSeq = it.doorKnockSeq + 1L,
                doorKnockUntilMs = now + 8000L,
                statusBanner = "ADMIN TRIGGERED LAPD PATROL CHECK: ${visit.officerName}",
            )
        }
    }

    fun adminTriggerPoliceRaid() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val visit = PoliceInspectionEngine.createSwatRaid(current, visitId = now, random = Random.Default)
        _session.update {
            it.copy(
                policeVisit = visit,
                doorKnockSeq = it.doorKnockSeq + 1L,
                doorKnockUntilMs = now + 12000L,
                statusBanner = "ADMIN TRIGGERED SWAT RAID ON 240 E 6TH ST!",
            )
        }
    }

    fun adminSyncTvChannel(platform: String, url: String) {
        val cleanUrl = url.trim().ifBlank { "https://www.youtube.com/embed/jfKfPfyJRdk" }
        _session.update {
            it.copy(
                globalTvPlatform = platform,
                globalTvUrl = cleanUrl,
                statusBanner = "ADMIN SYNCED GLOBAL VIP TV -> $platform",
            )
        }
    }

    fun adminUpdateBillboard(id: String, sponsor: String, message: String) {
        val cleanSponsor = sponsor.trim().ifBlank { "THABIGGDOGG GAMES" }
        val cleanMsg = message.trim().ifBlank { "KRAPPY LIFE LIVE ON 6TH ST!" }
        _session.update { sess ->
            val updatedList = sess.billboards.map { bb ->
                if (bb.id == id) bb.copy(sponsor = cleanSponsor, message = cleanMsg) else bb
            }
            sess.copy(
                billboards = updatedList,
                statusBanner = "ADMIN UPDATED BILLBOARD [$id]: $cleanSponsor",
            )
        }
    }

    fun adminResetBillboards() {
        _session.update {
            it.copy(
                billboards = BillboardsEngine.BILLBOARDS,
                statusBanner = "ADMIN RESET ALL BILLBOARDS TO DEFAULTS",
            )
        }
    }

    fun adminBroadcastTicker(message: String?) {
        val cleaned = message?.trim()?.takeIf { it.isNotEmpty() }
        _session.update {
            it.copy(
                serverAnnouncementTicker = cleaned,
                statusBanner = if (cleaned != null) "TICKER BROADCAST: $cleaned" else "ADMIN CLEARED ANNOUNCEMENT TICKER",
            )
        }
    }

    fun buyHollywoodIntel(): Boolean {
        val current = _localSave.value ?: return false
        if (current.coins < 50L) return false
        val now = System.currentTimeMillis()
        val updated = current.copy(
            coins = current.coins - 50L,
            totalSpent = current.totalSpent + 50L,
            karma = current.karma + 8L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "BOUGHT INTEL FROM DET. RAND: HOLLYWOOD TAC 484.862 MHz CLEAR (+8 CRED)",
                speechText = "DET. RAND GAVE ME THE DISPATCH HEADS UP ON WILCOX AVE!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun payHollywoodFines(): Boolean {
        val current = _localSave.value ?: return false
        val fineAmount = minOf(current.coins, 100L)
        if (fineAmount <= 0L) return false
        val now = System.currentTimeMillis()
        val updated = current.copy(
            coins = current.coins - fineAmount,
            totalSpent = current.totalSpent + fineAmount,
            karma = current.karma + 15L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "PAID FINES AT HOLLYWOOD DIVISION: WANTED HEAT CLEARED (+15 KARMA)",
                speechText = "PAID MY STREET FINES WITH DET. RAND. CLEAN RECORD!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun turnInHollywood() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = current.copy(
            energy = 60.0,
            sleep = 70.0,
            hunger = 60.0,
            karma = current.karma + 5L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "SERVED REDUCED JAIL WORK PENALTY AT HOLLYWOOD DIVISION (HEAT WIPED)",
                speechText = "DID MY WORK CREW SHIFT FOR DET. RAND. DEBT TO SOCIETY PAID!",
                speechExpiresAtMs = now + 7000L,
            )
        }
        syncToCloud(updated)
    }

    fun orderLaPoubelleMeal(mealName: String, cost: Long, hungerRestore: Double): Boolean {
        val current = _localSave.value ?: return false
        if (current.coins < cost) return false
        val now = System.currentTimeMillis()
        val updated = current.copy(
            coins = current.coins - cost,
            totalSpent = current.totalSpent + cost,
            hunger = (current.hunger + hungerRestore).coerceAtMost(100.0),
            happiness = (current.happiness + 20.0).coerceAtMost(100.0),
            energy = (current.energy + 10.0).coerceAtMost(100.0),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "DINED AT LA POUBELLE: $mealName (+${hungerRestore.toInt()}% HUNGER, +20% MOOD)",
                speechText = "OUI OUI! THAT $mealName ON FRANKLIN AVE WAS GOURMET!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun diveLaPoubelleDumpster() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val coinsFound = Random.nextLong(5L, 25L)
        val baseUpdated = current.copy(
            coins = current.coins + coinsFound,
            totalEarned = current.totalEarned + coinsFound,
            hunger = (current.hunger + 40.0).coerceAtMost(100.0),
            hygiene = (current.hygiene - 18.0).coerceAtLeast(0.0),
            lastTickEpochMs = now,
        )
        val updated = AchievementEngine.addScraps(baseUpdated, 4L)
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "LA POUBELLE DUMPSTER DIVE: FOUND GOURMET BRIE, +4 SCRAPS & +$$coinsFound (-18% HYGIENE)",
                speechText = "ALLEY DUMPSTER DIVING ON FRANKLIN AVE PAID OFF! FREE STEAK FRITES!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
    }

    fun outsideLaPoubelleBusk(): Long {
        val current = _localSave.value ?: return 0L
        val now = System.currentTimeMillis()
        val credBonus = if (current.streetCred >= 80L) 4L else if (current.streetCred >= 30L) 2L else 0L
        val tips = Random.nextLong(4L, 12L) + credBonus
        val updated = current.copy(
            coins = current.coins + tips,
            totalEarned = current.totalEarned + tips,
            streetCred = current.streetCred + 4L,
            happiness = (current.happiness + 6.0).coerceAtMost(100.0),
            energy = (current.energy - 5.0).coerceAtLeast(0.0),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "FRANKLIN AVE BUSK OUTSIDE LA POUBELLE: +$$tips PATIO TIPS & +4 STREET CRED!",
                speechText = "PATIO CROWD AT LA POUBELLE DROPPED $$tips IN MY CASE!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return tips
    }

    fun swipeLaPoubellePatioLeftovers(): Boolean {
        val current = _localSave.value ?: return false
        val now = System.currentTimeMillis()
        val baseUpdated = current.copy(
            hunger = (current.hunger + 18.0).coerceAtMost(100.0),
            hygiene = (current.hygiene - 6.0).coerceAtLeast(0.0),
            lastTickEpochMs = now,
        )
        val updated = AchievementEngine.addScraps(baseUpdated, 2L)
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "SWIPED PATIO TABLE LEFTOVERS: TRUFFLE FRIES & SOURDOUGH (+18% HUNGER, +2 SCRAPS)",
                speechText = "WARM TRUFFLE FRIES LEFT ON PATIO TABLE #3! FREE GOURMET SNACK!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
        return true
    }

    fun chillLaPoubellePatio() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = current.copy(
            happiness = (current.happiness + 15.0).coerceAtMost(100.0),
            energy = (current.energy + 12.0).coerceAtMost(100.0),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "CHILLING OUTSIDE LA POUBELLE ON FRANKLIN AVE (+15% MOOD, +12% ENERGY)",
                speechText = "GOOD VIBES UNDER THE FAIRY LIGHTS AT 5907 FRANKLIN AVE!",
                speechExpiresAtMs = now + 5500L,
            )
        }
        syncToCloud(updated)
    }

    fun interactWillyGIntel() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = current.copy(
            karma = current.karma + 5L,
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "WILLY G INTEL: 'HOLLYWOOD CRUISERS CODE 4 ON SUNSET & VINE! ALL CLEAR!'",
                speechText = "WILLY G HOOKED ME UP WITH THE STREET PATROL STATUS!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
    }

    fun interactWillyGShoutout() {
        val current = _localSave.value ?: return
        val now = System.currentTimeMillis()
        val updated = current.copy(
            karma = current.karma + 10L,
            happiness = (current.happiness + 12.0).coerceAtMost(100.0),
            lastTickEpochMs = now,
        )
        _localSave.value = updated
        _session.update {
            it.copy(
                statusBanner = "WILLY G LIVESTREAM SHOUTOUT: +10 STREET CRED & +12% HAPPINESS!",
                speechText = "I'M ON WILLY G'S YOUTUBE & TIKTOK LIVESTREAM! 18K VIEWERS!",
                speechExpiresAtMs = now + 6000L,
            )
        }
        syncToCloud(updated)
    }

    override fun onCleared() {
        val latest = _localSave.value
        if (latest != null) {
            backupStore?.saveBackup(
                userId = currentUserId,
                save = latest.copy(lastTickEpochMs = System.currentTimeMillis()),
                pendingSync = true,
                commitImmediately = true,
            )
        }
        super.onCleared()
        simJob?.cancel()
        cloudObserveJob?.cancel()
        syncWorkerJob?.cancel()
        retrySyncJob?.cancel()
    }

    private companion object {
        const val TAG = "KrappyVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        val WEATHER_ROTATION = listOf(
            WeatherType.CLEAR,
            WeatherType.SUNNY,
            WeatherType.RAIN,
            WeatherType.STORM,
            WeatherType.SMOG,
        )
    }
}
