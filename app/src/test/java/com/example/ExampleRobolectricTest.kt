package com.example

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundManager
import com.example.data.CatalogLoader
import com.example.model.DailyMission
import com.example.model.KrappySave
import com.example.model.MissionType
import com.example.model.WeatherType
import com.example.simulation.DailyMissionEngine
import com.example.simulation.DoorDashEngine
import com.example.simulation.KarmaEngine
import com.example.simulation.NeighborChoice
import com.example.simulation.NeighborVisitEngine
import com.example.simulation.PoliceChoice
import com.example.simulation.PoliceInspectionEngine
import com.example.simulation.RagdollPhysics
import com.example.simulation.SurvivalEngine
import com.example.ui.ragdoll.EmotionCueType
import com.example.ui.ragdoll.RagdollEmotionSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Krappy Life", appName)
    }

    @Test
    fun `catalog json loads shirts pants shoes hats accessories and furniture`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = CatalogLoader.loadCatalog(context)
        assertTrue(catalog.size >= 25)
        assertTrue(catalog.any { it.id == "shirt_camo_hoodie" })
        assertTrue(catalog.any { it.id == "pants_cargos" })
        assertTrue(catalog.any { it.id == "furn_broken_chair" })
    }

    @Test
    fun `low needs pull down happiness and energy over time`() {
        val starving = KrappySave(
            hunger = 5.0,
            sleep = 10.0,
            hygiene = 10.0,
            happiness = 80.0,
            energy = 80.0,
            weather = WeatherType.STORM.name,
        )
        val after = SurvivalEngine.tickSurvival(
            save = starving,
            dtSeconds = 10.0,
            isSleeping = false,
            isSittingOnChair = false,
            nowEpochMs = 10_000L,
        )
        assertTrue(after.happiness < starving.happiness)
        assertTrue(after.energy < starving.energy)
    }

    @Test
    fun `purchasing furniture updates comfort rating and deducts coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = CatalogLoader.loadCatalog(context)
        val lamp = catalog.first { it.id == "furn_crate_lamp" }
        val start = KrappySave(coins = 100L, comfortRating = 10L)
        val purchased = SurvivalEngine.applyPurchase(start, lamp, catalog)
        assertNotNull(purchased)
        assertEquals(60L, purchased!!.coins)
        assertEquals(25L, purchased.comfortRating)
        assertTrue(purchased.ownedFurnitureIds.contains("furn_crate_lamp"))
    }

    @Test
    fun `storm and smog increase energy depletion rate compared to clear and comfort mitigates it`() {
        val clearRates = SurvivalEngine.computeRates(
            KrappySave(weather = WeatherType.CLEAR.name, comfortRating = 10L),
            isSleeping = false,
            isSittingOnChair = false,
        )
        val stormRates = SurvivalEngine.computeRates(
            KrappySave(weather = WeatherType.STORM.name, comfortRating = 10L),
            isSleeping = false,
            isSittingOnChair = false,
        )
        val smogRates = SurvivalEngine.computeRates(
            KrappySave(weather = WeatherType.SMOG.name, comfortRating = 10L),
            isSleeping = false,
            isSittingOnChair = false,
        )
        val highComfortStormRates = SurvivalEngine.computeRates(
            KrappySave(weather = WeatherType.STORM.name, comfortRating = 90L),
            isSleeping = false,
            isSittingOnChair = false,
        )

        assertTrue(stormRates.energyPerSec < clearRates.energyPerSec)
        assertTrue(smogRates.energyPerSec < clearRates.energyPerSec)
        assertTrue(highComfortStormRates.energyPerSec > stormRates.energyPerSec)
    }

    @Test
    fun `sound manager handles mute toggle and playback triggers safely`() {
        val soundManager = SoundManager()
        assertFalse(soundManager.isMuted.value)
        soundManager.playPoke()
        soundManager.playShopOpen()
        soundManager.playWeatherShift(WeatherType.STORM)

        soundManager.toggleMute()
        assertTrue(soundManager.isMuted.value)
        soundManager.playThrow()
        soundManager.playCoinCatch()

        soundManager.toggleMute()
        assertFalse(soundManager.isMuted.value)
        soundManager.release()
    }

    @Test
    fun `daily missions generate 3 random tasks, track progress, and award bonus currency`() {
        val day1Ms = 1_764_316_800_000L // 2025-11-28 UTC approx
        val initial = DailyMissionEngine.ensureDailyMissions(
            save = KrappySave(coins = 50L),
            nowEpochMs = day1Ms,
            random = Random(42),
        )
        assertEquals(3, initial.dailyMissions.size)
        assertEquals(3, initial.dailyMissions.map { it.id }.distinct().size)

        // Force deterministic set containing sleep & collect to verify progression + all-clear bonus
        val custom = initial.copy(
            dailyMissions = listOf(
                DailyMission(
                    id = "m_sleep_8h",
                    type = MissionType.SLEEP_HOURS.name,
                    title = "Sleep for 8 hours",
                    target = 8L,
                    progress = 0L,
                    rewardCoins = 35L,
                ),
                DailyMission(
                    id = "m_collect_5",
                    type = MissionType.COLLECT_ITEMS.name,
                    title = "Collect 5 items",
                    target = 5L,
                    progress = 0L,
                    rewardCoins = 40L,
                ),
                DailyMission(
                    id = "m_feed_3",
                    type = MissionType.FEED_TIMES.name,
                    title = "Bodega Run",
                    target = 3L,
                    progress = 3L,
                    rewardCoins = 25L,
                ),
            ),
        )

        // Cannot claim incomplete mission
        assertNull(DailyMissionEngine.claimMission(custom, "m_sleep_8h"))

        // Advance Sleep & Collect up to targets
        val slept = DailyMissionEngine.advanceProgress(custom, MissionType.SLEEP_HOURS, 10L)
        assertEquals(8L, slept.dailyMissions.first { it.id == "m_sleep_8h" }.progress)
        val collected = DailyMissionEngine.advanceProgress(slept, MissionType.COLLECT_ITEMS, 5L)
        assertEquals(5L, collected.dailyMissions.first { it.id == "m_collect_5" }.progress)

        // Claim 1st mission -> +35 coins, streak becomes 1
        val c1 = DailyMissionEngine.claimMission(collected, "m_sleep_8h")!!
        assertEquals(35L, c1.coinsAwarded)
        assertEquals(85L, c1.updatedSave.coins)
        assertEquals(1L, c1.updatedSave.dailyStreak)
        assertFalse(c1.allClearBonusTriggered)

        // Claim 2nd mission -> +40 coins, streak stays 1 same day
        val c2 = DailyMissionEngine.claimMission(c1.updatedSave, "m_collect_5")!!
        assertEquals(40L, c2.coinsAwarded)
        assertEquals(125L, c2.updatedSave.coins)
        assertEquals(1L, c2.updatedSave.dailyStreak)

        // Claim 3rd mission -> +25 + 25 all-clear bonus = +50 coins
        val c3 = DailyMissionEngine.claimMission(c2.updatedSave, "m_feed_3")!!
        assertEquals(50L, c3.coinsAwarded)
        assertTrue(c3.allClearBonusTriggered)
        assertEquals(175L, c3.updatedSave.coins)
        assertTrue(c3.updatedSave.dailyAllClearBonusClaimed)

        // Next calendar day preserves streak and generates fresh tasks
        val day2Ms = day1Ms + 24L * 60L * 60L * 1000L
        val nextDay = DailyMissionEngine.ensureDailyMissions(
            save = c3.updatedSave,
            nowEpochMs = day2Ms,
            random = Random(99),
        )
        assertEquals(1L, nextDay.dailyStreak)
        assertFalse(nextDay.dailyAllClearBonusClaimed)
        assertEquals(3, nextDay.dailyMissions.size)
        assertTrue(nextDay.dailyMissions.all { it.progress == 0L && !it.claimed })
    }

    @Test
    fun `ragdoll emotion system spawns angry and sad particles when thrown at low mood`() {
        val system = RagdollEmotionSystem(Random(7))
        system.spawnThrowBurst(
            origin = Offset(200f, 300f),
            happiness = 20.0,
            energy = 50.0,
            highSpeed = true,
        )
        assertTrue(system.particles.any { it.type == EmotionCueType.ANGRY_VEIN || it.type == EmotionCueType.ANGRY_BANG })
        assertTrue(system.particles.any { it.type == EmotionCueType.SAD_TEAR })
        assertTrue(system.particles.any { it.type == EmotionCueType.SAD_CLOUD })

        // Step past max lifetime -> particles clean up
        repeat(40) { system.step(0.05f) }
        assertTrue(system.particles.isEmpty())

        // High mood poke spawns happy sparks instead
        system.spawnPokeBurst(Offset(200f, 300f), happiness = 85.0, energy = 85.0)
        assertTrue(system.particles.all { it.type == EmotionCueType.HAPPY_SPARK })
    }

    @Test
    fun `karma system tracks log, gates street cred shop items, and mission claims award karma`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = CatalogLoader.loadCatalog(context)
        val streetCredItems = catalog.filter { it.requiredKarma > 0 }
        assertEquals(5, streetCredItems.size)

        val lowKarmaSave = KrappySave(coins = 500L, karma = 5L)
        val bomber = catalog.first { it.id == "shirt_graffiti_bomber" } // requires 25 karma
        assertFalse(KarmaEngine.isItemUnlocked(lowKarmaSave, bomber))
        assertNull(SurvivalEngine.applyPurchase(lowKarmaSave, bomber, catalog))

        var repSave = lowKarmaSave
        repeat(10) { idx ->
            repSave = KarmaEngine.applyKarmaEvent(repSave, +3L, "Care #$idx")
        }
        assertEquals(35L, repSave.karma)
        assertEquals(8, repSave.karmaLog.size)
        assertEquals("BLOCK REGULAR", KarmaEngine.tierLabel(repSave.karma))
        assertTrue(KarmaEngine.isItemUnlocked(repSave, bomber))

        val purchased = SurvivalEngine.applyPurchase(repSave, bomber, catalog)
        assertNotNull(purchased)
        assertTrue(purchased!!.ownedItemIds.contains("shirt_graffiti_bomber"))

        // Daily mission claim also grants karma
        val missionSave = repSave.copy(
            dailyMissions = listOf(
                DailyMission(
                    id = "m_karma",
                    type = MissionType.FEED_TIMES.name,
                    title = "Bodega Run",
                    target = 1L,
                    progress = 1L,
                    rewardCoins = 20L,
                )
            )
        )
        val claim = DailyMissionEngine.claimMission(missionSave, "m_karma")!!
        assertTrue(claim.karmaAwarded >= DailyMissionEngine.MISSION_KARMA_REWARD)
        assertTrue(claim.updatedSave.karma > repSave.karma)
    }

    @Test
    fun `ragdoll stands upright properly and chair can be picked up, moved, and slept on`() {
        val ragdoll = RagdollPhysics()
        val floorY = 680f
        val boundsW = 800f
        ragdoll.initIfNeeded(320f, floorY)

        // Step standing idle -> head stays above pelvis and feet stay near floor
        repeat(60) {
            ragdoll.step(
                boundsW = boundsW,
                boundsH = 800f,
                floorY = floorY,
                futonRect = null,
                isSittingOnChair = false,
                isSleeping = false,
                isKnockedOut = false,
            )
        }
        val headY = ragdoll.nodes[RagdollPhysics.HEAD].y
        val pelvisY = ragdoll.nodes[RagdollPhysics.PELVIS].y
        val lFootY = ragdoll.nodes[RagdollPhysics.L_FOOT].y
        val rFootY = ragdoll.nodes[RagdollPhysics.R_FOOT].y
        assertTrue(headY < pelvisY - 90f)
        assertTrue(lFootY > floorY - 26f && rFootY > floorY - 26f)

        // Pick up chair and move it to the left side of the apartment
        val initialChair = ragdoll.currentChairSeatRect(boundsW, floorY)
        assertTrue(ragdoll.grabChairAt(initialChair.center.x, initialChair.center.y, boundsW, floorY))
        ragdoll.moveChairGrab(220f, floorY - 180f, boundsW, floorY)
        repeat(15) {
            ragdoll.step(boundsW, 800f, floorY, null, isSittingOnChair = false, isSleeping = false, isKnockedOut = false)
        }
        ragdoll.releaseChairGrab(0f, 0f)
        repeat(45) {
            ragdoll.step(boundsW, 800f, floorY, null, isSittingOnChair = false, isSleeping = true, isKnockedOut = false)
        }
        val movedChair = ragdoll.currentChairSeatRect(boundsW, floorY)
        assertTrue(movedChair.center.x < initialChair.center.x - 150f)
        // Sleeping on the chair pulls Krappy's pelvis onto the moved chair seat!
        assertTrue(kotlin.math.abs(ragdoll.nodes[RagdollPhysics.PELVIS].x - movedChair.center.x) < 25f)
    }

    @Test
    fun `police inspection resolves cooperation, clean crib, and shady bluff outcomes`() {
        val base = KrappySave(coins = 50L, karma = 10L, comfortRating = 40L, hygiene = 75.0)
        val visit = PoliceInspectionEngine.createVisit(base, 1L, Random(1))
        assertTrue(visit.officerName.isNotBlank())

        val coop = PoliceInspectionEngine.resolveChoice(base, PoliceChoice.COOPERATE, disturbanceCount = 0)
        assertFalse(coop.issuedFine)
        assertTrue(coop.updatedSave.karma > base.karma)

        val crib = PoliceInspectionEngine.resolveChoice(base, PoliceChoice.SHOW_CLEAN_CRIB, disturbanceCount = 0)
        assertFalse(crib.issuedFine)
        assertEquals(55L, crib.updatedSave.coins)
        assertEquals(18L, crib.updatedSave.karma)

        val noisyFine = PoliceInspectionEngine.resolveChoice(base, PoliceChoice.COOPERATE, disturbanceCount = 2)
        assertTrue(noisyFine.issuedFine)
        assertTrue(noisyFine.updatedSave.coins < base.coins)
        assertTrue(noisyFine.updatedSave.karma < base.karma)
    }

    @Test
    fun `hustle ragdoll runner tracks horizontal target, raises catching arms, and recoils on shoe hit`() {
        val ragdoll = RagdollPhysics()
        val floorY = 640f
        val boundsW = 800f
        ragdoll.initIfNeeded(400f, floorY)

        repeat(45) {
            ragdoll.stepHustleRunner(
                targetX = 620f,
                boundsW = boundsW,
                boundsH = 740f,
                floorY = floorY,
                isRunning = true,
            )
        }
        val pelvisX = ragdoll.nodes[RagdollPhysics.PELVIS].x
        val headY = ragdoll.nodes[RagdollPhysics.HEAD].y
        val pelvisY = ragdoll.nodes[RagdollPhysics.PELVIS].y
        val neckY = ragdoll.nodes[RagdollPhysics.NECK].y
        val lHandY = ragdoll.nodes[RagdollPhysics.L_HAND].y
        assertTrue("Pelvis moved toward targetX=620f, was $pelvisX", pelvisX > 560f)
        assertTrue("Head stayed above pelvis", headY < pelvisY - 90f)
        assertTrue("Left hand raised to catch cash", lHandY < neckY + 12f)

        ragdoll.triggerHustleHit(impactX = 600f, impactY = headY)
        assertTrue(ragdoll.isHustleHitActive())
        repeat(35) {
            ragdoll.stepHustleRunner(
                targetX = 620f,
                boundsW = boundsW,
                boundsH = 740f,
                floorY = floorY,
                isRunning = true,
            )
        }
        assertFalse(ragdoll.isHustleHitActive())
    }

    @Test
    fun `scanner dispatch voice triggers safely and ragdoll performs autonomous daily activities`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundManager = SoundManager(context)
        soundManager.speakScannerDispatch("[CH-01] DISPATCH: Unit 4-12 clearing corner, 10-4.", isPriority = false)
        soundManager.speakScannerDispatch("WARN: PATROL INBOUND IN 7s!", isPriority = true)
        soundManager.stopScannerVoice()
        soundManager.release()

        val ragdoll = RagdollPhysics()
        val floorY = 680f
        val boundsW = 800f
        ragdoll.initIfNeeded(320f, floorY)

        // Advance ~7 seconds so Krappy transitions out of initial STAND_CHILL into a real-life spot activity
        repeat(420) {
            ragdoll.step(
                boundsW = boundsW,
                boundsH = 800f,
                floorY = floorY,
                futonRect = null,
                isSittingOnChair = false,
                isSleeping = false,
                isKnockedOut = false,
                dtSec = 0.016f,
                lifeFurnitureIds = setOf("furn_boombox", "furn_arcade_tv"),
            )
        }
        assertTrue(ragdoll.nodes[RagdollPhysics.HEAD].y < ragdoll.nodes[RagdollPhysics.PELVIS].y - 85f)
        assertTrue(SurvivalEngine.WEATHER_PHASE_SECONDS >= 120)
    }

    @Test
    fun `pawn depot catalog includes clocks, fridge, electronics, chains, and new streetwear`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = CatalogLoader.loadCatalog(context)
        val ids = catalog.map { it.id }.toSet()
        val expectedNewIds = listOf(
            "furn_wall_clock",
            "furn_neon_clock",
            "furn_box_fan",
            "furn_microwave",
            "furn_mini_fridge",
            "furn_stereo_deck",
            "acc_rope_chain",
            "acc_cuban_link",
            "acc_dollar_chain",
            "hat_durag",
            "hat_fitted_gold",
            "shirt_basketball_99",
            "shirt_puffer_vest",
            "pants_baggy_ripped",
            "pants_red_track",
            "shoes_gold_highs",
        )
        expectedNewIds.forEach { expectedId ->
            assertTrue("Missing Pawn Depot catalog item $expectedId", ids.contains(expectedId))
        }
    }

    @Test
    fun `neighbor visit engine handles door state, favors, chats, turn away, and timeout`() {
        val base = KrappySave(coins = 20L, karma = 10L, hunger = 50.0, happiness = 50.0, energy = 50.0)
        val visit = NeighborVisitEngine.createVisit(visitId = 101L, random = Random(3))
        assertFalse(visit.doorOpened)
        assertTrue(visit.profile.name.isNotBlank())

        val chat = NeighborVisitEngine.resolveChoice(base, visit, NeighborChoice.CHILL_CHAT)
        assertTrue(chat.updatedSave.happiness > base.happiness)
        assertTrue(chat.updatedSave.karma > base.karma)

        val snackFavor = NeighborVisitEngine.resolveChoice(base, visit.copy(favorKind = 0), NeighborChoice.TRADE_FAVOR)
        assertTrue(snackFavor.feedBurst)
        assertTrue(snackFavor.updatedSave.hunger > base.hunger)

        val flipFavorRich = NeighborVisitEngine.resolveChoice(base, visit.copy(favorKind = 1), NeighborChoice.TRADE_FAVOR)
        assertEquals(25L, flipFavorRich.updatedSave.coins)
        assertTrue(flipFavorRich.updatedSave.karma > base.karma)

        val flipFavorBroke = NeighborVisitEngine.resolveChoice(base.copy(coins = 2L), visit.copy(favorKind = 1), NeighborChoice.TRADE_FAVOR)
        assertEquals(2L, flipFavorBroke.updatedSave.coins)

        val sodaFavor = NeighborVisitEngine.resolveChoice(base, visit.copy(favorKind = 2), NeighborChoice.TRADE_FAVOR)
        assertTrue(sodaFavor.feedBurst)
        assertTrue(sodaFavor.updatedSave.energy > base.energy)

        val turnedAway = NeighborVisitEngine.resolveChoice(base, visit, NeighborChoice.TURN_AWAY)
        assertEquals(base, turnedAway.updatedSave)

        val timedOut = NeighborVisitEngine.resolveTimeout(base, visit)
        assertEquals(base, timedOut.updatedSave)
    }

    @Test
    fun `doordash delivery defaults door closed and resolves purchase, deny, and timeout`() {
        val visit = DoorDashEngine.createDelivery(deliveryId = 77L, didKrappyOrder = false, random = Random(2))
        assertFalse(visit.doorOpened)

        val rich = KrappySave(coins = 40L, hunger = 30.0, happiness = 40.0, energy = 50.0)
        val bought = DoorDashEngine.resolvePurchase(rich, visit)
        assertNotNull(bought)
        assertTrue(bought!!.purchased)
        assertTrue(bought.updatedSave.hunger > rich.hunger)
        assertEquals(rich.coins - visit.food.price, bought.updatedSave.coins)

        val denied = DoorDashEngine.resolveDeny(rich, visit)
        assertFalse(denied.purchased)
        assertTrue(denied.updatedSave.karma > rich.karma)

        val timedOut = DoorDashEngine.resolveTimeout(rich)
        assertFalse(timedOut.purchased)
    }

    @Test
    fun `electronics and appliances improve survival rates and quick feed`() {
        val baseline = KrappySave(
            coins = 50L,
            hunger = 40.0,
            happiness = 40.0,
            weather = WeatherType.SMOG.name,
            ownedFurnitureIds = emptyList(),
        )
        val upgraded = baseline.copy(
            ownedFurnitureIds = listOf("furn_mini_fridge", "furn_microwave", "furn_box_fan", "furn_stereo_deck"),
        )

        val baseRates = SurvivalEngine.computeRates(baseline, isSleeping = false, isSittingOnChair = false)
        val upgradedRates = SurvivalEngine.computeRates(upgraded, isSleeping = false, isSittingOnChair = false)
        assertTrue("Mini-fridge should slow hunger decay", upgradedRates.hungerPerSec > baseRates.hungerPerSec)
        assertTrue("Stereo deck should improve mood rate", upgradedRates.moodPerSec > baseRates.moodPerSec)
        assertTrue("Box fan should ease smog energy drain", upgradedRates.energyPerSec > baseRates.energyPerSec)

        val fedBase = SurvivalEngine.applyQuickFeed(baseline)
        val fedUpgraded = SurvivalEngine.applyQuickFeed(upgraded)
        assertTrue(fedUpgraded.hunger > fedBase.hunger)
        assertTrue(fedUpgraded.happiness > fedBase.happiness)
    }

    @Test
    fun `sound manager plays door knock, door open, door shut, and delivery bell without error`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundManager = SoundManager(context)
        soundManager.playDoorKnock()
        soundManager.playDoorOpen()
        soundManager.playDoorShut()
        soundManager.playDeliveryBell()
        soundManager.release()
    }

    @Test
    fun `cash transaction firestore map sanitizes blank strings and out-of-range amounts`() {
        val tx = com.example.model.CashTransaction(
            id = "",
            title = "",
            amount = -500L,
            timestampEpochMs = -10L,
            category = "",
        ).toFirestoreMap()
        assertEquals("tx", tx["id"])
        assertEquals("Transaction", tx["title"])
        assertEquals(-500L, tx["amount"])
        assertEquals(0L, tx["timestampEpochMs"])
        assertEquals("PAWN", tx["category"])
    }

    @Test
    fun `downtown la 50-channel scanner spans 5 agencies, 10 dispatchers, bank filter, hold, and random inactivity`() {
        val channels = com.example.simulation.PoliceScannerEngine.CHANNELS
        assertEquals(50, channels.size)
        assertEquals(50, channels.map { it.code }.distinct().size)
        assertEquals(5, channels.map { it.agency }.distinct().size)
        assertTrue(channels.map { it.dispatcherName }.distinct().size >= 10)
        assertTrue(channels.any { it.dispatcherName == "DET. ALUOTTO" })
        assertTrue(channels.any { it.agency == com.example.simulation.ScannerAgency.FIRE && it.bandLabel.contains("LAFD") })
        assertTrue(channels.any { it.agency == com.example.simulation.ScannerAgency.AMBULANCE && it.bandLabel.contains("RA-9") })
        assertTrue(channels.any { it.bandLabel.contains("6TH") || it.bandLabel.contains("ALAMEDA") || it.bandLabel.contains("LAPD") })

        // Bank filter only steps within Fire channels
        val fireStart = com.example.simulation.PoliceScannerEngine.firstChannelInBank(
            com.example.simulation.ScannerBankFilter.FIRE,
        )
        assertEquals(com.example.simulation.ScannerAgency.FIRE, channels[fireStart].agency)
        val nextFire = com.example.simulation.PoliceScannerEngine.nextChannelIndex(
            fireStart,
            com.example.simulation.ScannerBankFilter.FIRE,
        )
        assertEquals(com.example.simulation.ScannerAgency.FIRE, channels[nextFire].agency)

        // Simulating 45 ticks exercises carrier hold, random inactivity quiet ticks, and priority overrides
        val save = KrappySave(
            ownedItemIds = listOf(com.example.simulation.PoliceScannerEngine.SCANNER_ITEM_ID),
            karma = 10L,
        )
        var state = com.example.simulation.PoliceScannerState(
            isOwned = true,
            isPowerOn = true,
            battery = 100.0,
        )
        val rng = Random(1234)
        var sawTransmission = false
        var sawQuietInactivity = false
        for (tick in 1L..45L) {
            state = com.example.simulation.PoliceScannerEngine.tickScanner(
                prev = state,
                save = save,
                isSleeping = false,
                policeVisit = null,
                policeCountdownSec = 40,
                doorDashVisit = null,
                doorDashCountdownSec = 40,
                recentDisturbanceBurst = 0,
                tickCount = tick,
                random = rng,
            )
            if (state.carrierHangTicks > 0 && state.transmissionTick == tick) {
                sawTransmission = true
            }
            if (state.quietTicksRemaining > 0) {
                sawQuietInactivity = true
            }
        }
        assertTrue("Scanner should receive dispatches across 45s", sawTransmission)
        assertTrue("Scanner should exhibit random quiet inactivity intervals", sawQuietInactivity)

        // HOLD keeps channel pinned when no threat overrides it
        val heldStart = state.copy(isHoldActive = true, carrierHangTicks = 0, quietTicksRemaining = 3)
        val heldNext = com.example.simulation.PoliceScannerEngine.tickScanner(
            prev = heldStart,
            save = save,
            isSleeping = false,
            policeVisit = null,
            policeCountdownSec = 40,
            doorDashVisit = null,
            doorDashCountdownSec = 40,
            recentDisturbanceBurst = 0,
            tickCount = 46L,
            random = rng,
        )
        assertEquals(heldStart.channelIndex, heldNext.channelIndex)

        // Fire & Ambulance audio profiles trigger cleanly
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundManager = SoundManager(context)
        soundManager.speakScannerDispatch(
            rawText = "[CH-21] LAFD COLE: Engine 9 & Truck 9 responding to E 6th St & Wall St.",
            isPriority = false,
            agency = com.example.simulation.ScannerAgency.FIRE,
            voicePitch = 0.62f,
            voiceRate = 1.05f,
        )
        soundManager.speakScannerDispatch(
            rawText = "[CH-31] MEDCOM NORA: Rescue 9 responding Code 3 to 240 E 6th St.",
            isPriority = false,
            agency = com.example.simulation.ScannerAgency.AMBULANCE,
            voicePitch = 1.30f,
            voiceRate = 1.18f,
        )
        soundManager.playWindowShatter()
        soundManager.playDoorBreach()
        soundManager.playRepairFix()
        soundManager.release()
    }

    @Test
    fun `detective aluotto, swat raid breach, brick window damage, repairs, door smash, and dtla zones work`() {
        assertTrue(PoliceInspectionEngine.OFFICER_NAMES.contains("DET. ALUOTTO"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = CatalogLoader.loadCatalog(context)
        val base = KrappySave(
            coins = 100L,
            karma = -5L,
            ownedFurnitureIds = listOf("furn_broken_chair", "furn_wall_clock"),
            furnitureCondition = mapOf("furn_broken_chair" to 100.0, "furn_wall_clock" to 100.0),
            doorCondition = 100.0,
            windowCondition = 100.0,
        )

        val swatVisit = PoliceInspectionEngine.createSwatRaid(base, visitId = 99L, random = Random(5))
        assertTrue(swatVisit.isSwatRaid)

        val breach = PoliceInspectionEngine.resolveSwatBreach(base, catalog, Random(5))
        assertTrue(breach.kickedDoorIn)
        assertTrue(breach.updatedSave.doorCondition < 100.0)
        assertTrue(breach.brokenFurnitureNames.isNotEmpty())
        assertTrue(breach.updatedSave.furnitureCondition.values.any { it < 100.0 })

        val bustedWindow = SurvivalEngine.damageWindow(breach.updatedSave, amount = 60.0)
        assertEquals(40.0, bustedWindow.windowCondition, 0.01)

        val intactRates = SurvivalEngine.computeRates(base, isSleeping = false, isSittingOnChair = false)
        val damagedRates = SurvivalEngine.computeRates(bustedWindow, isSleeping = false, isSittingOnChair = false)
        assertTrue(damagedRates.moodPerSec < intactRates.moodPerSec)
        assertTrue(damagedRates.energyPerSec < intactRates.energyPerSec)

        val fixedDoor = SurvivalEngine.repairDoor(bustedWindow)!!
        assertEquals(100.0, fixedDoor.doorCondition, 0.01)
        assertEquals(bustedWindow.coins - 20L, fixedDoor.coins)

        val fixedWindow = SurvivalEngine.repairWindow(fixedDoor)!!
        assertEquals(100.0, fixedWindow.windowCondition, 0.01)
        assertEquals(fixedDoor.coins - 20L, fixedWindow.coins)

        val dashVisit = DoorDashEngine.createDelivery(deliveryId = 12L, didKrappyOrder = false, random = Random(1))
        assertTrue(dashVisit.dasherName.startsWith("SMASHER"))
        assertTrue(dashVisit.dasherLine.contains("240 E 6TH"))

        val dtlaZones = com.example.simulation.ScavengeLocationId.entries.map { it.name }
        assertTrue(dtlaZones.contains("SIXTH_ST_ALLEY"))
        assertTrue(dtlaZones.contains("LA_VIADUCT_YARD"))
        assertTrue(dtlaZones.contains("ALAMEDA_RAILYARD"))
        assertTrue(dtlaZones.contains("LA_RIVER_WASH"))
    }
}
