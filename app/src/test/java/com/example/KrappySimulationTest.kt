package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.audio.GameplaySoundEnvironment
import com.example.audio.LaRadioStation
import com.example.audio.SoundEffect
import com.example.audio.SoundEffectManager
import com.example.audio.SprayCanHaptics
import com.example.model.GameSettings
import com.example.model.InventorySlot
import com.example.model.ItemCategory
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.model.WeatherType
import com.example.social.DiscordActivityPrefs
import com.example.social.DiscordOnlineStatus
import com.example.social.DiscordPresenceManager
import com.example.ui.screens.ArcadeGameMode
import com.example.ui.screens.LocationGameType
import com.example.simulation.AchievementEngine
import com.example.simulation.ApartmentBrick
import com.example.simulation.ApartmentLiveSim
import com.example.simulation.BrickFlightState
import com.example.simulation.DayNightCycleEngine
import com.example.simulation.DayPhase
import com.example.simulation.DealCycleTier
import com.example.simulation.DealsEngine
import com.example.simulation.DoorDashFood
import com.example.simulation.DoorDashVisitState
import com.example.simulation.FireEscapeStage
import com.example.simulation.HomeObjectKind
import com.example.simulation.HomeObjectState
import com.example.simulation.IdleJunkCollectorEngine
import com.example.simulation.InventoryContainer
import com.example.simulation.InventoryEngine
import com.example.simulation.MinecraftCursorState
import com.example.simulation.NeighborProfile
import com.example.simulation.NeighborVisitState
import com.example.simulation.NpcActorActivity
import com.example.simulation.NpcActorRole
import com.example.simulation.NpcLiveActor
import com.example.simulation.PoliceEvasionMode
import com.example.simulation.PoliceEvasionState
import com.example.simulation.PoliceInspectionEngine
import com.example.simulation.PolicePursuitEngine
import com.example.simulation.PoliceScannerEngine
import com.example.simulation.PoliceVisitState
import com.example.simulation.RagdollPhysics
import com.example.simulation.RivalGang
import com.example.simulation.ScannerColorTheme
import com.example.simulation.ScannerVisualTier
import com.example.simulation.StreetArtEngine
import com.example.simulation.SurvivalEngine
import com.example.simulation.WallZoneRisk
import com.example.ui.components.activeDoorwayEventKey
import com.example.ui.ragdoll.computeApartmentWindows
import com.example.ui.ragdoll.parseWindowCrackSpots
import com.example.viewmodel.KrappySessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class KrappySimulationTest {

    @Test
    fun `la radio wraps station indices cleanly and lists boombox audio items`() {
        assertEquals(6, LaRadioStation.entries.size)
        assertEquals(LaRadioStation.POWER_106, LaRadioStation.byIndex(0))
        assertEquals(LaRadioStation.KXLU_889, LaRadioStation.byIndex(-1))
        assertEquals(LaRadioStation.POWER_106, LaRadioStation.byIndex(6))
        assertTrue("furn_boombox" in LaRadioStation.AUDIO_CAPABLE_ITEM_IDS)
        assertTrue("furn_trash_can" in LaRadioStation.AUDIO_CAPABLE_ITEM_IDS)
        assertTrue("furn_smart_tv" in LaRadioStation.AUDIO_CAPABLE_ITEM_IDS)
        assertTrue("furn_floor_lamp" in LaRadioStation.AUDIO_CAPABLE_ITEM_IDS)
    }

    @Test
    fun `activeDoorwayEventKey strictly returns null when timer reaches zero or event resolved`() {
        val activePolice = PoliceVisitState(
            visitId = 1L,
            officerName = "OFC. REYES",
            officerLine = "OPEN UP!",
            secondsRemaining = 12,
            disturbanceCount = 1,
            isSwatRaid = false,
            doorOpened = false,
            resolved = false,
        )
        assertNotNull(activeDoorwayEventKey(KrappySessionState(policeVisit = activePolice)))
        assertNull(activeDoorwayEventKey(KrappySessionState(policeVisit = activePolice.copy(secondsRemaining = 0))))
        assertNull(activeDoorwayEventKey(KrappySessionState(policeVisit = activePolice.copy(resolved = true))))

        val activeDash = DoorDashVisitState(
            deliveryId = 2L,
            dasherName = "CARLOS",
            food = DoorDashFood(
                id = "dash_taco_box",
                name = "Street Tacos",
                restaurant = "Alameda Grill",
                price = 12L,
                hungerBonus = 28.0,
                moodBonus = 8.0,
                energyBonus = 6.0,
                bagAccentHex = "#FF6D00",
            ),
            didKrappyOrder = false,
            dasherLine = "Got tacos!",
            secondsRemaining = 8,
            resolved = false,
        )
        assertNotNull(activeDoorwayEventKey(KrappySessionState(doorDashVisit = activeDash)))
        assertNull(activeDoorwayEventKey(KrappySessionState(doorDashVisit = activeDash.copy(secondsRemaining = 0))))

        val activeNeighbor = NeighborVisitState(
            visitId = 3L,
            profile = NeighborProfile("BIG TINA", "#FF5722", "#FFD54F", 2, "CAP"),
            greetingLine = "Yo!",
            favorTitle = "SHARE SNACK",
            favorKind = 0,
            secondsRemaining = 5,
            resolved = false,
        )
        assertNotNull(activeDoorwayEventKey(KrappySessionState(neighborVisit = activeNeighbor)))
        assertNull(activeDoorwayEventKey(KrappySessionState(neighborVisit = activeNeighbor.copy(secondsRemaining = 0))))
    }

    @Test
    fun `multi windows are larger at room height and crack spots parse across multiple panes`() {
        val windows = computeApartmentWindows(worldW = 1220f, floorY = 390f)
        assertEquals(3, windows.size)
        for (i in 0 until windows.size - 1) {
            assertTrue(windows[i].rect.right < windows[i + 1].rect.left)
        }
        windows.forEach { slot ->
            assertTrue("Window ${slot.index} should be wider", slot.rect.width >= 210f)
            assertTrue("Window ${slot.index} should be taller", slot.rect.height >= 215f)
            assertTrue("Window ${slot.index} lintel should be at realistic room height", slot.rect.top >= 28f)
            assertTrue("Window ${slot.index} sill should stay well above floor", slot.rect.bottom <= 390f * 0.80f)
            assertTrue("Window ${slot.index} right should stay clear of door", slot.rect.right < 1100f)
        }

        val parsed = parseWindowCrackSpots(listOf("0:0.25,0.40", "2:0.75,0.65"), windowCondition = 45.0)
        assertEquals(2, parsed.size)
        assertEquals(0, parsed[0].first)
        assertEquals(2, parsed[1].first)
    }

    @Test
    fun `foreground furniture hits take priority over background window rects`() {
        val ragdoll = RagdollPhysics()
        val worldW = 1220f
        val floorY = 390f
        val windows = computeApartmentWindows(worldW, floorY)
        val firstWin = windows[0].rect
        val owned = setOf("furn_neon_sign")
        val savedPos = mapOf("furn_neon_sign" to "${(firstWin.center.x / worldW)},${(firstWin.center.y / floorY)}")
        ragdoll.syncHomeObjects(
            boundsW = worldW,
            floorY = floorY,
            ownedFurnitureIds = owned,
            savedPositions = savedPos,
        )
        val objAtCenter = ragdoll.findObjectAt(
            firstWin.center.x,
            firstWin.center.y + 10f,
            worldW,
            floorY,
            owned,
        )
        assertEquals(HomeObjectKind.NEON_SIGN, objAtCenter)
        assertTrue(firstWin.contains(firstWin.center))
        // Points well outside windows (like floor level) never match any window
        assertFalse(windows.any { it.rect.contains(Offset(firstWin.center.x, floorY - 12f)) })
    }

    @Test
    fun `ragdoll syncs all 23 furniture kinds and excludes stored box items`() {
        val ragdoll = RagdollPhysics()
        val allIds = HomeObjectKind.entries.map { it.itemId }.toSet()
        ragdoll.syncHomeObjects(boundsW = 1220f, floorY = 390f, ownedFurnitureIds = allIds)
        assertEquals(HomeObjectKind.entries.size, ragdoll.homeObjects.size)

        val stored = setOf("furn_boombox", "furn_arcade_tv")
        ragdoll.syncHomeObjects(boundsW = 1220f, floorY = 390f, ownedFurnitureIds = allIds, storedFurnitureIds = stored)
        assertEquals(HomeObjectKind.entries.size - 2, ragdoll.homeObjects.size)
        assertFalse(ragdoll.homeObjects.keys.any { it.itemId in stored })

        // Restoring from box brings them right back to floor
        ragdoll.syncHomeObjects(boundsW = 1220f, floorY = 390f, ownedFurnitureIds = allIds, storedFurnitureIds = emptySet())
        assertEquals(HomeObjectKind.entries.size, ragdoll.homeObjects.size)

        val fgFloor = ragdoll.foregroundFloorY(boundsH = 500f, floorY = 390f)
        assertTrue("Krappy foreground lane must be in front of back wall floorY", fgFloor > 390f && fgFloor < 500f)
    }

    @Test
    fun `unboxed furniture drops into room and locked furniture cannot be grabbed`() {
        val ragdoll = RagdollPhysics()
        ragdoll.initIfNeeded(610f, 390f)
        val owned = setOf("furn_boombox", "furn_broken_chair")
        ragdoll.syncHomeObjects(boundsW = 1220f, floorY = 390f, ownedFurnitureIds = owned, storedFurnitureIds = setOf("furn_boombox"))
        assertFalse(ragdoll.homeObjects.containsKey(HomeObjectKind.BOOMBOX))

        val dropped = ragdoll.dropItemIntoApartment("furn_boombox", dropCenterX = 580f, boundsW = 1220f, floorY = 390f)
        assertEquals(HomeObjectKind.BOOMBOX, dropped)
        val initialState = ragdoll.objectState(HomeObjectKind.BOOMBOX)!!
        assertTrue("Dropped item starts elevated above floor", initialState.topY < 390f - HomeObjectKind.BOOMBOX.height - 20f)
        assertFalse("Dropped item starts unlocked", initialState.isLocked)

        repeat(45) {
            ragdoll.step(
                boundsW = 1220f,
                boundsH = 500f,
                floorY = 390f,
                futonRect = null,
                isSittingOnChair = false,
                isSleeping = false,
                isKnockedOut = false,
                ownedFurnitureIds = owned,
                storedFurnitureIds = emptySet(),
                lockedFurnitureIds = emptySet(),
            )
        }
        val landed = ragdoll.objectState(HomeObjectKind.BOOMBOX)!!
        assertEquals(390f - HomeObjectKind.BOOMBOX.height, landed.topY, 1.5f)

        // Move unlocked boombox, then lock it at new position
        val grabbed = ragdoll.grabObjectAt(landed.centerX, landed.topY + 10f, 1220f, 390f, owned)
        assertEquals(HomeObjectKind.BOOMBOX, grabbed)
        ragdoll.moveObjectGrab(720f, 390f - HomeObjectKind.BOOMBOX.height, 1220f, 390f)
        repeat(6) {
            ragdoll.step(
                boundsW = 1220f,
                boundsH = 500f,
                floorY = 390f,
                futonRect = null,
                isSittingOnChair = false,
                isSleeping = false,
                isKnockedOut = false,
                ownedFurnitureIds = owned,
                storedFurnitureIds = emptySet(),
                lockedFurnitureIds = emptySet(),
            )
        }
        ragdoll.releaseObjectGrab(0f, 0f)

        ragdoll.syncHomeObjects(
            boundsW = 1220f,
            floorY = 390f,
            ownedFurnitureIds = owned,
            storedFurnitureIds = emptySet(),
            lockedFurnitureIds = setOf("furn_boombox"),
        )
        val lockedState = ragdoll.objectState(HomeObjectKind.BOOMBOX)!!
        assertTrue(lockedState.isLocked)
        assertNull(
            "Locked item should not be grabbable until unlocked",
            ragdoll.grabObjectAt(lockedState.centerX, lockedState.topY + 10f, 1220f, 390f, owned),
        )
    }

    @Test
    fun `gentle limb drag sets relaxed ragdoll pose and emits relaxation callback`() {
        val ragdoll = RagdollPhysics()
        ragdoll.initIfNeeded(1220f, 390f)
        val handL = ragdoll.nodes[RagdollPhysics.L_HAND]
        val grabbed = ragdoll.grabNearest(handL.x, handL.y)
        assertTrue("Should grab hand node", grabbed)

        ragdoll.moveGrab(handL.x + 24f, handL.y - 36f)
        ragdoll.step(
            boundsW = 1220f,
            boundsH = 500f,
            floorY = 390f,
            futonRect = null,
            isSittingOnChair = false,
            isSleeping = false,
            isKnockedOut = false,
            dtSec = 1f / 60f,
        )
        ragdoll.releaseGrab(velX = 60f, velY = 40f)
        assertTrue(ragdoll.activePoseCount() >= 1)
        assertTrue(ragdoll.consumePoseRelaxation())
        assertFalse(ragdoll.consumePoseRelaxation())
    }

    @Test
    fun `window security bars and reinforced glass mitigate brick damage`() {
        val baseSave = KrappySave(coins = 200L, windowCondition = 100.0)
        assertEquals(1.0, SurvivalEngine.windowDamageMultiplier(baseSave), 0.001)

        val withBars = SurvivalEngine.upgradeWindowBars(baseSave, nowMs = 1000L)
        assertNotNull(withBars)
        assertTrue(withBars!!.windowBarsInstalled)
        assertEquals(0.35, SurvivalEngine.windowDamageMultiplier(withBars), 0.001)

        val withBoth = SurvivalEngine.upgradeWindowReinforced(withBars, nowMs = 2000L)
        assertNotNull(withBoth)
        assertTrue(withBoth!!.windowReinforcedGlass)
        assertEquals(0.15, SurvivalEngine.windowDamageMultiplier(withBoth), 0.001)

        val hitBase = SurvivalEngine.damageWindow(baseSave, 40.0)
        val hitArmored = SurvivalEngine.damageWindow(withBoth, 40.0)
        assertEquals(60.0, hitBase.windowCondition, 0.01)
        assertEquals(94.0, hitArmored.windowCondition, 0.01)
    }

    @Test
    fun `police visit and swat raid expose totalDurationSec for progress bar`() {
        val save = KrappySave()
        val patrol = PoliceInspectionEngine.createVisit(save = save, visitId = 10L)
        assertEquals(18, patrol.totalDurationSec)
        assertEquals(18, patrol.secondsRemaining)

        val raid = PoliceInspectionEngine.createSwatRaid(save = save, visitId = 11L)
        assertTrue(raid.isSwatRaid)
        assertEquals(14, raid.totalDurationSec)
        assertEquals(14, raid.secondsRemaining)
    }

    @Test
    fun `pawn shop computes dynamic price and persists furniture purchase`() {
        val bedItem = ShopItem(
            id = "furn_iron_frame_bed",
            name = "Loft Iron Frame Bed",
            category = ItemCategory.FURNITURE,
            price = 165,
            description = "Full steel bed",
            primaryColorHex = "#455A64",
            secondaryColorHex = "#E53935",
            moodBonus = 24,
            energyBonus = 0,
            hungerBonus = 0,
            sleepBonus = 0,
            hygieneBonus = 0,
            comfortBonus = 32,
        )
        val save = KrappySave(coins = 300L, dayCount = 2L, karma = 15L, weather = "SUNNY")
        val dynamicPrice = SurvivalEngine.computeDynamicPawnPrice(bedItem, save)
        assertTrue("Sunny + good karma + even day should give deal price", dynamicPrice < bedItem.price)

        val afterBuy = SurvivalEngine.applyPawnPurchase(save, bedItem, listOf(bedItem), nowMs = 3000L)
        assertNotNull(afterBuy)
        assertTrue(afterBuy!!.ownedFurnitureIds.contains("furn_iron_frame_bed"))
        assertEquals(300L - dynamicPrice.toLong(), afterBuy.coins)

        val afterRelax = SurvivalEngine.applyPoseRelaxation(afterBuy.copy(happiness = 50.0, energy = 50.0))
        assertTrue(afterRelax.happiness > 50.0)
        assertTrue(afterRelax.energy > 50.0)
    }

    @Test
    fun `bricks land inside room and can be disposed into trash or tossed out window`() {
        val ragdoll = RagdollPhysics()
        ragdoll.initIfNeeded(1220f, 390f)
        val bricks = mutableListOf(
            ApartmentBrick(
                id = 1L,
                x = 260f,
                y = 140f,
                vx = 40f,
                vy = 60f,
                state = BrickFlightState.FLYING_IN,
            ),
        )
        repeat(90) {
            ApartmentLiveSim.stepBricks(
                bricks = bricks,
                ragdoll = ragdoll,
                worldW = 1220f,
                floorY = 430f,
                winCenterX = 240f,
                winCenterY = 120f,
                trashCenterX = 1040f,
                dtSec = 1f / 30f,
                grabbedBrickId = null,
                grabBrickTarget = null,
            )
        }
        assertEquals(1, bricks.size)
        assertEquals(BrickFlightState.ON_FLOOR, bricks[0].state)

        // Now toss into trash
        bricks[0].state = BrickFlightState.TOSSING_OUT
        bricks[0].disposeToTrash = true
        bricks[0].x = 1040f
        bricks[0].y = 400f
        bricks[0].vx = 0f
        bricks[0].vy = 200f
        val trashEvents = ApartmentLiveSim.stepBricks(
            bricks = bricks,
            ragdoll = ragdoll,
            worldW = 1220f,
            floorY = 430f,
            winCenterX = 240f,
            winCenterY = 120f,
            trashCenterX = 1040f,
            dtSec = 1f / 30f,
            grabbedBrickId = null,
            grabBrickTarget = Offset.Zero,
        )
        assertTrue(trashEvents.brickTrashed)
        assertTrue(bricks.isEmpty())
    }

    @Test
    fun `live npc actor walks cleanly into room`() {
        val ragdoll = RagdollPhysics()
        ragdoll.syncHomeObjects(1220f, 390f, setOf("furn_boombox", "furn_broken_chair"))
        val actor = NpcLiveActor(
            actorKey = "npc_test",
            role = NpcActorRole.NEIGHBOR,
            displayName = "BIG TINA",
            primaryHex = "#FF5722",
            accentHex = "#FFD54F",
            skinToneIdx = 2,
            hatStyle = "CAP",
            x = 1120f,
            targetX = 480f,
            activity = NpcActorActivity.ENTERING,
        )
        repeat(40) {
            ApartmentLiveSim.stepNpcActor(
                actor = actor,
                ragdoll = ragdoll,
                worldW = 1220f,
                floorY = 390f,
                doorX = 1120f,
                ownedFurnitureIds = setOf("furn_boombox"),
                dtSec = 1f / 20f,
                random = Random(7),
            )
        }
        assertTrue(actor.x < 1050f)
    }

    @Test
    fun `energy depletes faster when hungry and restores via store consumables`() {
        val wellFedSave = KrappySave(hunger = 95.0, sleep = 85.0, hygiene = 85.0, energy = 85.0)
        val hungrySave = KrappySave(hunger = 15.0, sleep = 85.0, hygiene = 85.0, energy = 50.0)

        val fedRates = SurvivalEngine.computeRates(wellFedSave, isSleeping = false, isSittingOnChair = false)
        val hungryRates = SurvivalEngine.computeRates(hungrySave, isSleeping = false, isSittingOnChair = false)

        assertTrue("Awake energy must deplete over time", fedRates.energyPerSec < 0.0)
        assertTrue("Hungry state must drain energy much faster", hungryRates.energyPerSec < fedRates.energyPerSec - 0.30)

        val ticked = SurvivalEngine.tickSurvival(
            save = hungrySave,
            dtSeconds = 20.0,
            isSleeping = false,
            isSittingOnChair = false,
            nowEpochMs = 5000L,
        )
        assertTrue(ticked.energy < hungrySave.energy)

        val burger = ShopItem(
            id = "food_chopped_cheese",
            name = "Chopped Cheese Hero",
            category = ItemCategory.CONSUMABLE,
            price = 22,
            description = "Hot bodega hero",
            primaryColorHex = "#FBC02D",
            secondaryColorHex = "#8D6E63",
            moodBonus = 18,
            energyBonus = 46,
            hungerBonus = 65,
        )
        val restored = SurvivalEngine.applyConsumeItem(ticked, burger)
        assertTrue(restored.energy > ticked.energy + 40.0)
        assertTrue(restored.hunger > ticked.hunger + 60.0)
    }

    @Test
    fun `store food fills fridge and cleaning supplies pack into backpack`() {
        val pizza = ShopItem(
            id = "food_dollar_slice",
            name = "Dollar Pizza Slice",
            category = ItemCategory.CONSUMABLE,
            price = 10,
            description = "Slice",
            primaryColorHex = "#FF9800",
            secondaryColorHex = "#D32F2F",
            energyBonus = 28,
            hungerBonus = 32,
        )
        val bleach = ShopItem(
            id = "clean_bleach_spray",
            name = "Bleach Trigger Spray",
            category = ItemCategory.CONSUMABLE,
            price = 14,
            description = "Spray",
            primaryColorHex = "#ECEFF1",
            secondaryColorHex = "#29B6F6",
            moodBonus = 10,
            hygieneBonus = 56,
        )
        val start = KrappySave(
            coins = 100L,
            fridgeSlots = List(InventoryEngine.FRIDGE_CAPACITY) { InventorySlot() },
            backpackSlots = List(InventoryEngine.BACKPACK_CAPACITY) { InventorySlot() },
        )
        val afterFood = SurvivalEngine.applyPurchase(start, pizza, listOf(pizza, bleach))
        assertNotNull(afterFood)
        assertEquals(1, InventoryEngine.countOf(afterFood!!.fridgeSlots, "food_dollar_slice"))
        assertEquals(0, InventoryEngine.countOf(afterFood.backpackSlots, "food_dollar_slice"))

        val afterClean = SurvivalEngine.applyPurchase(afterFood, bleach, listOf(pizza, bleach))
        assertNotNull(afterClean)
        assertEquals(1, InventoryEngine.countOf(afterClean!!.backpackSlots, "clean_bleach_spray"))
        assertEquals(0, InventoryEngine.countOf(afterClean.fridgeSlots, "clean_bleach_spray"))

        // If fridge is completely full (18 stacks of 64), food overflows cleanly into backpack
        val fullFridge = List(InventoryEngine.FRIDGE_CAPACITY) { InventorySlot("drink_energy_can", 64) }
        val overflowPurchase = SurvivalEngine.applyPurchase(
            start.copy(fridgeSlots = fullFridge),
            pizza,
            listOf(pizza),
        )
        assertNotNull(overflowPurchase)
        assertEquals(1, InventoryEngine.countOf(overflowPurchase!!.backpackSlots, "food_dollar_slice"))
    }

    @Test
    fun `minecraft inventory engine supports split, single-place, merge, swap, and shift transfer`() {
        var fridge = InventoryEngine.addItem(emptyList(), InventoryEngine.FRIDGE_CAPACITY, "food_dollar_slice", 10).slots
        var bag = InventoryEngine.normalizeSlots(emptyList(), InventoryEngine.BACKPACK_CAPACITY)

        // Half-split pickup from slot 0 (10 -> 5 left, 5 on cursor)
        val splitRes = InventoryEngine.clickSlot(
            slots = fridge,
            capacity = InventoryEngine.FRIDGE_CAPACITY,
            index = 0,
            cursor = MinecraftCursorState(),
            container = InventoryContainer.FRIDGE,
            halfSplit = true,
        )
        fridge = splitRes.slots
        var cursor = splitRes.cursor
        assertEquals(5, fridge[0].count)
        assertEquals(5, cursor.slot.count)

        // Single-place 1 item into slot 2
        val placeOneRes = InventoryEngine.clickSlot(
            slots = fridge,
            capacity = InventoryEngine.FRIDGE_CAPACITY,
            index = 2,
            cursor = cursor,
            container = InventoryContainer.FRIDGE,
            singlePlace = true,
        )
        fridge = placeOneRes.slots
        cursor = placeOneRes.cursor
        assertEquals(1, fridge[2].count)
        assertEquals(4, cursor.slot.count)

        // Merge remaining 4 back onto slot 0 (5 + 4 = 9)
        val mergeRes = InventoryEngine.clickSlot(
            slots = fridge,
            capacity = InventoryEngine.FRIDGE_CAPACITY,
            index = 0,
            cursor = cursor,
            container = InventoryContainer.FRIDGE,
        )
        fridge = mergeRes.slots
        cursor = mergeRes.cursor
        assertEquals(9, fridge[0].count)
        assertTrue(cursor.isEmpty)

        // Shift-transfer slot 2 from fridge to backpack
        val (nextFridge, nextBag) = InventoryEngine.shiftTransfer(
            source = fridge,
            sourceCapacity = InventoryEngine.FRIDGE_CAPACITY,
            target = bag,
            targetCapacity = InventoryEngine.BACKPACK_CAPACITY,
            index = 2,
        )
        fridge = nextFridge
        bag = nextBag
        assertTrue(fridge[2].isEmpty)
        assertEquals("food_dollar_slice", bag[0].itemId)
        assertEquals(1, bag[0].count)
    }

    @Test
    fun `krappy walks to fridge, signals arrival, and plays eat animation`() {
        val ragdoll = RagdollPhysics()
        ragdoll.initIfNeeded(1220f, 390f)
        val owned = setOf("furn_mini_fridge")
        ragdoll.syncHomeObjects(
            boundsW = 1220f,
            floorY = 390f,
            ownedFurnitureIds = owned,
            savedPositions = mapOf("furn_mini_fridge" to "0.72,0.85"),
        )
        // Ensure Krappy starts well to the left of the fridge so walking is required
        val startOffset = 220f - ragdoll.nodes[RagdollPhysics.PELVIS].x
        ragdoll.nodes.forEach { n ->
            n.x += startOffset
            n.oldX += startOffset
        }

        assertTrue(ragdoll.commandKrappyWalkToFridge())
        var arrived = false
        repeat(240) {
            ragdoll.step(
                boundsW = 1220f,
                boundsH = 500f,
                floorY = 390f,
                futonRect = null,
                isSittingOnChair = false,
                isSleeping = false,
                isKnockedOut = false,
                ownedFurnitureIds = owned,
                dtSec = 1f / 30f,
            )
            if (ragdoll.consumeFridgeArrival()) {
                arrived = true
            }
        }
        assertTrue("Krappy should arrive at the mini-fridge", arrived)

        ragdoll.triggerEatAnimation(durationSec = 2.2f)
        assertTrue(ragdoll.isEatingAnimationActive())
        assertEquals(RagdollPhysics.LifeActivity.EAT_FOOD, ragdoll.currentLifeActivity)
        ragdoll.step(
            boundsW = 1220f,
            boundsH = 500f,
            floorY = 390f,
            futonRect = null,
            isSittingOnChair = false,
            isSleeping = false,
            isKnockedOut = false,
            ownedFurnitureIds = owned,
            dtSec = 0.25f,
        )
        assertTrue(ragdoll.eatAnimationPhase() > 0f)
    }

    @Test
    fun `npc actor initializes and steps a full 15-node ragdoll rig`() {
        val krappy = RagdollPhysics()
        krappy.initIfNeeded(1220f, 390f)
        krappy.syncHomeObjects(1220f, 390f, setOf("furn_boombox"))

        val npc = NpcLiveActor(
            actorKey = "npc_ragdoll_test",
            role = NpcActorRole.POLICE,
            displayName = "OFC. REYES",
            primaryHex = "#1A237E",
            accentHex = "#FFD54F",
            skinToneIdx = 1,
            hatStyle = "POLICE",
            x = 1040f,
            targetX = 520f,
            activity = NpcActorActivity.ENTERING,
        )

        repeat(25) {
            ApartmentLiveSim.stepNpcActor(
                actor = npc,
                ragdoll = krappy,
                worldW = 1220f,
                floorY = 390f,
                doorX = 1120f,
                ownedFurnitureIds = setOf("furn_boombox"),
                dtSec = 1f / 20f,
                random = Random(42),
                boundsH = 500f,
            )
        }

        assertEquals(15, npc.ragdoll.nodes.size)
        val pelvisX = npc.ragdoll.nodes[RagdollPhysics.PELVIS].x
        val headY = npc.ragdoll.nodes[RagdollPhysics.HEAD].y
        val pelvisY = npc.ragdoll.nodes[RagdollPhysics.PELVIS].y
        assertTrue("NPC ragdoll head ($headY) should be above pelvis ($pelvisY)", headY < pelvisY)
        assertTrue("NPC ragdoll pelvis ($pelvisX) should track actor.x (${npc.x})", kotlin.math.abs(pelvisX - npc.x) < 120f)
    }

    @Test
    fun `discord presence builds Krappy Life status with health, item, cash, and webhook validation`() {
        val burger = ShopItem(
            id = "food_chopped_cheese",
            name = "Chopped Cheese Hero",
            category = ItemCategory.CONSUMABLE,
            price = 22,
            description = "Hot bodega hero",
            primaryColorHex = "#FBC02D",
            secondaryColorHex = "#8D6E63",
            energyBonus = 40,
            hungerBonus = 60,
        )
        val save = KrappySave(
            coins = 420L,
            dayCount = 7L,
            karma = 35L,
            energy = 82.4,
            hunger = 76.0,
            happiness = 91.0,
        )
        val session = KrappySessionState(lastConsumedItemName = "Chopped Cheese Hero")

        val payload = DiscordPresenceManager.buildPayload(
            save = save,
            session = session,
            catalog = listOf(burger),
            lastItemUsedName = session.lastConsumedItemName,
        )
        assertEquals("Krappy Life", payload.gameTitle)
        assertEquals(82, payload.healthPct)
        assertEquals(76, payload.hungerPct)
        assertTrue(payload.compactDiscordStatus.contains("Playing Krappy Life"))
        assertTrue(payload.compactDiscordStatus.contains("82% Health"))
        assertTrue(payload.compactDiscordStatus.contains("Chopped Cheese Hero"))
        assertTrue(payload.fullShareMessage.contains("Krappy Life"))
        assertTrue(payload.fullShareMessage.contains("Health/Energy: 82%"))
        assertTrue(payload.fullShareMessage.contains("$420"))
        assertTrue(payload.fullShareMessage.contains("#ThaBiGGDoGG"))
        assertTrue(payload.fullShareMessage.contains("#KrappyLife"))
        assertFalse(payload.fullShareMessage.contains("Jump in"))

        val json = DiscordPresenceManager.buildWebhookJson(payload)
        assertTrue(json.contains("Playing Krappy Life"))
        assertTrue(json.contains("Chopped Cheese Hero"))
        assertTrue(json.contains("82%"))
        assertTrue(json.contains("#ThaBiGGDoGG"))
        assertFalse(json.contains("Jump in"))

        assertTrue(DiscordPresenceManager.isValidDiscordWebhook("https://discord.com/api/webhooks/123456/token"))
        assertTrue(DiscordPresenceManager.isValidDiscordWebhook("https://discordapp.com/api/webhooks/123456/token"))
        assertFalse(DiscordPresenceManager.isValidDiscordWebhook("https://example.com/hook"))
        assertFalse(DiscordPresenceManager.isValidDiscordWebhook(""))
    }

    @Test
    fun `gameplay environments and trash sort arcade metadata are properly configured`() {
        assertEquals(8, GameplaySoundEnvironment.entries.size)
        assertEquals("TRASH SORT", ArcadeGameMode.SCRAP.title)
        assertEquals(LocationGameType.SCRAP_SORTING, ArcadeGameMode.SCRAP.locationGameType)
        assertEquals("TRASH & RECYCLE SORT", LocationGameType.SCRAP_SORTING.title)
    }

    @Test
    fun `achievement badges unlock Survived 7 Days and Collected 1000 Scraps and award claimable rewards`() {
        val freshSave = KrappySave(dayCount = 1L, scrapsCollected = 0L, coins = 50L, karma = 0L)
        val initialProgress = AchievementEngine.evaluateAll(freshSave)
        val sevenDaysInit = initialProgress.first { it.badge.id == "ach_survive_7_days" }
        val scraps1kInit = initialProgress.first { it.badge.id == "ach_scraps_1000" }
        assertEquals("Survived 7 Days", sevenDaysInit.badge.title)
        assertEquals("Collected 1000 Scraps", scraps1kInit.badge.title)
        assertFalse(sevenDaysInit.isUnlocked)
        assertFalse(scraps1kInit.isUnlocked)
        assertNull(AchievementEngine.claimBadgeReward(freshSave, "ach_survive_7_days"))

        val withScraps = AchievementEngine.addScraps(
            freshSave.copy(dayCount = 7L),
            1000L,
        )
        val updatedProgress = AchievementEngine.evaluateAll(withScraps)
        val sevenDaysUnlocked = updatedProgress.first { it.badge.id == "ach_survive_7_days" }
        val scraps1kUnlocked = updatedProgress.first { it.badge.id == "ach_scraps_1000" }
        assertTrue(sevenDaysUnlocked.isUnlocked)
        assertTrue(scraps1kUnlocked.isUnlocked)

        val claim7d = AchievementEngine.claimBadgeReward(withScraps, "ach_survive_7_days")!!
        assertEquals(75L, claim7d.coinsAwarded)
        assertEquals(125L, claim7d.updatedSave.coins)
        assertTrue(claim7d.updatedSave.karma >= 15L)
        assertNull(AchievementEngine.claimBadgeReward(claim7d.updatedSave, "ach_survive_7_days"))
    }

    @Test
    fun `discord activity connection payload reflects playing game mode, custom status, and online state`() {
        val prefs = DiscordActivityPrefs(
            isConnected = true,
            username = "@ThaBiGGDoGG",
            customStatusNote = "Road to 1000 Scraps!",
            onlineStatus = DiscordOnlineStatus.IDLE,
            showPlayingGame = true,
            webhookUrl = "https://discord.com/api/webhooks/123456/token",
            autoSync = true,
        )
        val payload = DiscordPresenceManager.buildPayload(
            save = KrappySave(dayCount = 7L, coins = 300L),
            session = KrappySessionState(),
            catalog = emptyList(),
            lastItemUsedName = null,
            activeGameMode = "Arcade: HOT DOGS",
            activityPrefs = prefs,
        )

        assertTrue(payload.playingHeader.contains("Playing Krappy Life — Arcade: HOT DOGS"))
        assertTrue(payload.compactDiscordStatus.contains("Arcade: HOT DOGS"))
        assertTrue(payload.compactDiscordStatus.contains("Road to 1000 Scraps!"))
        assertTrue(payload.fullShareMessage.contains("@ThaBiGGDoGG"))
        val json = DiscordPresenceManager.buildWebhookJson(payload)
        assertTrue(json.contains("Arcade: HOT DOGS"))
        assertTrue(json.contains("Idle"))
        assertTrue(json.contains("Road to 1000 Scraps!"))
    }

    @Test
    fun `deals engine rotates limited daily weekly and monthly discounts and claims offer`() {
        val sampleCatalog = listOf(
            ShopItem(id = "food_chopped_cheese", name = "Chopped Cheese", description = "Hot sub", category = ItemCategory.CONSUMABLE, price = 14, primaryColorHex = "#FFB300", secondaryColorHex = "#D32F2F", hungerBonus = 30),
            ShopItem(id = "care_soap_bar", name = "Mint Soap", description = "Wash up", category = ItemCategory.CONSUMABLE, price = 12, primaryColorHex = "#26C6DA", secondaryColorHex = "#4ADE80", hygieneBonus = 25),
            ShopItem(id = "hat_beanie", name = "6th St Beanie", description = "Warm knit hat", category = ItemCategory.HAT, price = 40, primaryColorHex = "#FF3B30", secondaryColorHex = "#1A1D24", moodBonus = 8),
            ShopItem(id = "shirt_hoodie", name = "Midnight Hoodie", description = "Heavy fleece", category = ItemCategory.SHIRT, price = 65, primaryColorHex = "#1E293B", secondaryColorHex = "#38BDF8", moodBonus = 12),
            ShopItem(id = "furn_boombox", name = "Boombox", description = "LA Radio", category = ItemCategory.FURNITURE, price = 110, primaryColorHex = "#334155", secondaryColorHex = "#FFB74D", comfortBonus = 18),
        )
        val save = KrappySave(coins = 500L, karma = 20L)
        val t0 = 1_760_000_000_000L
        val deals = DealsEngine.getActiveDeals(save, sampleCatalog, nowMs = t0)
        assertTrue(deals.any { it.tier == DealCycleTier.LIMITED_TIME })
        assertTrue(deals.any { it.tier == DealCycleTier.DAILY })
        assertTrue(deals.any { it.tier == DealCycleTier.WEEKLY })
        assertTrue(deals.any { it.tier == DealCycleTier.MONTHLY })

        val flashDeal = deals.first { it.tier == DealCycleTier.LIMITED_TIME }
        assertTrue(flashDeal.discountedPrice < flashDeal.originalPrice)

        val outcome = DealsEngine.applyDealPurchase(save, flashDeal, sampleCatalog, nowMs = t0)
        assertNotNull(outcome)
        assertEquals(save.coins - flashDeal.discountedPrice, outcome!!.updatedSave.coins)
        assertTrue(outcome.updatedSave.claimedDealIds.contains(flashDeal.claimToken))

        // After claiming, active deals reflect claimed state and reject duplicate claim in same cycle
        val refreshed = DealsEngine.getActiveDeals(outcome.updatedSave, sampleCatalog, nowMs = t0)
        val refreshedFlash = refreshed.first { it.offerId == flashDeal.offerId }
        assertTrue(refreshedFlash.isClaimedInCycle)
        assertNull(DealsEngine.applyDealPurchase(outcome.updatedSave, refreshedFlash, sampleCatalog, nowMs = t0))
    }

    @Test
    fun `police scanner visual upgrade tier advances with survival progression and pro unlock`() {
        val base = KrappySave(dayCount = 1L, karma = 0L, totalEarned = 45L, proScannerUnlocked = false)
        assertEquals(ScannerVisualTier.TIER_1_BASIC, PoliceScannerEngine.resolveVisualTier(base))

        assertEquals(ScannerVisualTier.TIER_2_ENHANCED, PoliceScannerEngine.resolveVisualTier(base.copy(dayCount = 3L)))
        assertEquals(ScannerVisualTier.TIER_2_ENHANCED, PoliceScannerEngine.resolveVisualTier(base.copy(karma = 25L)))
        assertEquals(ScannerVisualTier.TIER_2_ENHANCED, PoliceScannerEngine.resolveVisualTier(base.copy(totalEarned = 250L)))

        assertEquals(ScannerVisualTier.TIER_3_PRO, PoliceScannerEngine.resolveVisualTier(base.copy(dayCount = 7L)))
        assertEquals(ScannerVisualTier.TIER_3_PRO, PoliceScannerEngine.resolveVisualTier(base.copy(karma = 65L)))
        assertEquals(ScannerVisualTier.TIER_3_PRO, PoliceScannerEngine.resolveVisualTier(base.copy(totalEarned = 700L)))

        assertEquals(ScannerVisualTier.TIER_4_APEX, PoliceScannerEngine.resolveVisualTier(base.copy(dayCount = 14L)))
        assertEquals(ScannerVisualTier.TIER_4_APEX, PoliceScannerEngine.resolveVisualTier(base.copy(karma = 120L)))
        assertEquals(ScannerVisualTier.TIER_4_APEX, PoliceScannerEngine.resolveVisualTier(base.copy(proScannerUnlocked = true)))
    }

    @Test
    fun `sound effect manager normalizes volume levels and dispatches distinct menu button and scrap cues`() {
        var fakeClockMs = 1000L
        val sfx = SoundEffectManager(soundManager = null, clockMs = { fakeClockMs })
        val settings = GameSettings(masterVolume = 1.0f, sfxVolume = 0.85f, radioVolume = 0.90f, muteAll = false)
        sfx.updateSettings(settings)

        val cues = listOf(
            SoundEffect.MENU_OPEN,
            SoundEffect.MENU_CLOSE,
            SoundEffect.TAB_SWITCH,
            SoundEffect.BUTTON_CLICK,
            SoundEffect.SCRAP_COLLECT,
            SoundEffect.SCRAP_SORT_RECYCLE,
            SoundEffect.SCRAP_SORT_TRASH,
        )

        // Verify normalized RMS consistency across all cues and no clipping
        val rmsValues = cues.map { effect ->
            val pcm = sfx.getOrBuildNormalizedPcm(effect)
            assertTrue("PCM for $effect must be non-empty", pcm.isNotEmpty())
            var sumSq = 0.0
            var peak = 0
            for (s in pcm) {
                val absVal = kotlin.math.abs(s.toInt())
                if (absVal > peak) peak = absVal
                val norm = s.toDouble() / Short.MAX_VALUE
                sumSq += norm * norm
            }
            assertTrue("Normalized peak for $effect should not clip", peak <= (Short.MAX_VALUE * 0.75f).toInt())
            kotlin.math.sqrt(sumSq / pcm.size)
        }
        val minRms = rmsValues.minOrNull()!!
        val maxRms = rmsValues.maxOrNull()!!
        assertTrue("Normalized RMS should stay consistent across cues (min=$minRms, max=$maxRms)", maxRms - minRms < 0.08)

        // Distinct waveforms between menu open, button click, and scrap collection
        val menuOpenPcm = sfx.getOrBuildNormalizedPcm(SoundEffect.MENU_OPEN)
        val menuClosePcm = sfx.getOrBuildNormalizedPcm(SoundEffect.MENU_CLOSE)
        val clickPcm = sfx.getOrBuildNormalizedPcm(SoundEffect.BUTTON_CLICK)
        val scrapPcm = sfx.getOrBuildNormalizedPcm(SoundEffect.SCRAP_COLLECT)
        assertFalse(menuOpenPcm.contentEquals(menuClosePcm))
        assertFalse(clickPcm.contentEquals(scrapPcm))

        // Dispatch triggers and cooldown protection
        assertTrue(sfx.playMenuTransition(opening = true))
        assertEquals(SoundEffect.MENU_OPEN, sfx.lastTriggeredEffect.value)
        assertFalse("Rapid repeat within cooldown should be suppressed", sfx.playMenuTransition(opening = true))

        fakeClockMs += 100L
        assertTrue(sfx.playButtonClick())
        assertEquals(SoundEffect.BUTTON_CLICK, sfx.lastTriggeredEffect.value)

        fakeClockMs += 100L
        assertTrue(sfx.playScrapCollect(null))
        assertEquals(SoundEffect.SCRAP_COLLECT, sfx.lastTriggeredEffect.value)

        // Mute state blocks all cues cleanly
        sfx.updateSettings(settings.copy(muteAll = true))
        fakeClockMs += 500L
        assertFalse(sfx.playScrapCollect(isRecycle = true))
        assertEquals(0f, SoundEffectManager.computeEffectiveGain(SoundEffect.BUTTON_CLICK, settings.copy(muteAll = true)), 0.0001f)
    }

    @Test
    fun `day night cycle updates global lighting properties from sunrise to deep city night`() {
        // Starts at sunrise and advances cleanly through a 24h cycle with wraparound
        assertEquals(DayPhase.SUNRISE, DayNightCycleEngine.resolvePhase(DayNightCycleEngine.INITIAL_DAY_PROGRESS))
        val wrapped = DayNightCycleEngine.advanceCycle(
            currentProgress = 0.99f,
            dtSeconds = 18.0,
            cycleDurationSec = 180.0,
        )
        assertEquals(0.09f, wrapped, 0.001f)
        assertEquals(DayPhase.DEEP_NIGHT, DayNightCycleEngine.resolvePhase(wrapped))

        val sunrise = DayNightCycleEngine.computeLightProperties(0.24f, WeatherType.CLEAR)
        val midday = DayNightCycleEngine.computeLightProperties(0.52f, WeatherType.CLEAR)
        val sunset = DayNightCycleEngine.computeLightProperties(0.75f, WeatherType.CLEAR)
        val deepNight = DayNightCycleEngine.computeLightProperties(0.96f, WeatherType.CLEAR)

        assertEquals(DayPhase.SUNRISE, sunrise.phase)
        assertEquals(DayPhase.MIDDAY, midday.phase)
        assertEquals(DayPhase.SUNSET, sunset.phase)
        assertEquals(DayPhase.DEEP_NIGHT, deepNight.phase)

        // Sunrise: golden sun visible, warm shafts pouring in, minimal night shadow
        assertTrue(sunrise.sunAlpha > 0.8f)
        assertTrue(sunrise.windowShaftAlpha > 0.2f)
        assertTrue(sunrise.starAlpha < 0.1f)
        assertTrue(sunrise.darknessOverlayAlpha < 0.15f)

        // Midday: peak daylight, zero night overlay, minimal indoor lamp glow
        assertEquals(0.0f, midday.darknessOverlayAlpha, 0.01f)
        assertTrue(midday.indoorLampBoost < sunrise.indoorLampBoost)
        assertTrue(midday.sunElevation > 0.9f)

        // Deep city night: sun gone, moon & stars active, skyline/streetlamps glowing, deep ambient shadows & high indoor lamp boost
        assertEquals(0.0f, deepNight.sunAlpha, 0.01f)
        assertTrue(deepNight.moonAlpha > 0.85f)
        assertTrue(deepNight.starAlpha > 0.85f)
        assertTrue(deepNight.cityWindowGlowAlpha > 0.85f)
        assertTrue(deepNight.streetLampGlowAlpha > 0.90f)
        assertTrue(deepNight.darknessOverlayAlpha > 0.35f)
        assertTrue(deepNight.indoorLampBoost > 0.90f)

        // Global wall/sky/ambient colors visibly shift between sunrise, midday, and deep city night
        assertTrue(sunrise.skyTopArgb != midday.skyTopArgb)
        assertTrue(sunrise.wallTopArgb != deepNight.wallTopArgb)
        assertTrue(midday.floorTopArgb != deepNight.floorTopArgb)
        assertTrue(sunrise.ambientTintArgb != deepNight.ambientTintArgb)

        // Weather modulation: Storm deepens midday shadows & suppresses sun/stars
        val stormMidday = DayNightCycleEngine.computeLightProperties(0.52f, WeatherType.STORM)
        assertTrue(stormMidday.darknessOverlayAlpha > midday.darknessOverlayAlpha)
        assertTrue(stormMidday.sunAlpha < midday.sunAlpha * 0.25f)

        // Manual preset phase stepper cycles cleanly across all phases and wraps back to sunrise
        var cursor = DayNightCycleEngine.INITIAL_DAY_PROGRESS
        val visited = mutableListOf(DayNightCycleEngine.resolvePhase(cursor))
        repeat(DayNightCycleEngine.PRESET_PHASE_PROGRESS.size) {
            cursor = DayNightCycleEngine.nextPresetProgress(cursor)
            visited += DayNightCycleEngine.resolvePhase(cursor)
        }
        assertTrue(DayPhase.SUNRISE in visited)
        assertTrue(DayPhase.MIDDAY in visited)
        assertTrue(DayPhase.SUNSET in visited)
        assertTrue(DayPhase.DEEP_NIGHT in visited)
    }

    @Test
    fun `stealth object cover blocks officer sight from afar and spots krappy when officer approaches`() {
        val floorY = 390f
        val krappyX = 480f
        val crouchedPelvisY = floorY - 56f

        // Exposed in the open -> seen from 300px away when officer faces Krappy
        assertTrue(
            PolicePursuitEngine.canOfficerSeeKrappy(
                officerX = krappyX + 300f,
                officerFacing = -1f,
                krappyX = krappyX,
                krappyPelvisY = crouchedPelvisY,
                floorY = floorY,
                hiddenBehind = null,
            ),
        )

        // Hidden behind large object (MINI_FRIDGE) -> NOT seen from 150px away
        assertFalse(
            PolicePursuitEngine.canOfficerSeeKrappy(
                officerX = krappyX + 150f,
                officerFacing = -1f,
                krappyX = krappyX,
                krappyPelvisY = crouchedPelvisY,
                floorY = floorY,
                hiddenBehind = HomeObjectKind.MINI_FRIDGE,
            ),
        )

        // Hidden behind IRON_FRAME_BED -> SPOTTED once officer walks close (65px away)
        assertTrue(
            PolicePursuitEngine.canOfficerSeeKrappy(
                officerX = krappyX + 65f,
                officerFacing = -1f,
                krappyX = krappyX,
                krappyPelvisY = crouchedPelvisY,
                floorY = floorY,
                hiddenBehind = HomeObjectKind.IRON_FRAME_BED,
            ),
        )

        val fridge = HomeObjectState(
            kind = HomeObjectKind.MINI_FRIDGE,
            centerX = krappyX,
            topY = floorY - HomeObjectKind.MINI_FRIDGE.height,
        )
        assertNotNull(
            PolicePursuitEngine.findCoveringObject(
                krappyX = krappyX + 10f,
                krappyPelvisY = crouchedPelvisY,
                floorY = floorY,
                homeObjects = listOf(fridge),
            ),
        )
    }

    @Test
    fun `left fire escape sits clear of windows and outside street chase progresses to door or capture`() {
        val windows = computeApartmentWindows(worldW = 1220f, floorY = 390f)
        val fireRect = PolicePursuitEngine.fireEscapeRect(floorY = 390f)
        assertTrue("Fire escape should be on left side clear of window 1", fireRect.right < windows[0].rect.left)

        var state = PoliceEvasionState(
            mode = PoliceEvasionMode.FLEEING_FIRE_ESCAPE,
            visitId = 99L,
            fireEscapeStage = FireEscapeStage.EXITING_APT,
        )
        // Reach fire escape on left wall -> transitions to DESCENDING_ESCAPE
        state = PolicePursuitEngine.stepFireEscapePursuit(state, krappyX = 60f, dtSec = 0.04f, krappyEnergy = 70.0)
        assertEquals(FireEscapeStage.DESCENDING_ESCAPE, state.fireEscapeStage)

        // Advance descent -> transitions to RUNNING_OUTSIDE_STREET
        repeat(35) {
            state = PolicePursuitEngine.stepFireEscapePursuit(state, krappyX = 60f, dtSec = 0.04f, krappyEnergy = 70.0)
        }
        assertEquals(FireEscapeStage.RUNNING_OUTSIDE_STREET, state.fireEscapeStage)

        // Run outside past windows all the way back to apartment door
        repeat(220) {
            if (state.fireEscapeStage == FireEscapeStage.RUNNING_OUTSIDE_STREET) {
                state = PolicePursuitEngine.stepFireEscapePursuit(state, krappyX = 60f, dtSec = 0.04f, krappyEnergy = 85.0)
            }
        }
        assertEquals(FireEscapeStage.RETURNING_INSIDE_DOOR, state.fireEscapeStage)

        // Chaser catching right behind runner triggers CAUGHT_OUTSIDE
        val nearlyCaught = PoliceEvasionState(
            mode = PoliceEvasionMode.FLEEING_FIRE_ESCAPE,
            visitId = 100L,
            fireEscapeStage = FireEscapeStage.RUNNING_OUTSIDE_STREET,
            outsideRunnerXNorm = 0.42f,
            outsideChaserXNorm = 0.415f,
        )
        val caughtState = PolicePursuitEngine.stepFireEscapePursuit(nearlyCaught, krappyX = 60f, dtSec = 0.04f, krappyEnergy = 10.0)
        assertEquals(FireEscapeStage.CAUGHT_OUTSIDE, caughtState.fireEscapeStage)
    }

    @Test
    fun `stealth and fire escape police resolutions update karma coins and flags properly`() {
        val base = KrappySave(coins = 60L, karma = 10L, energy = 75.0, happiness = 60.0)
        val stealthOk = PoliceInspectionEngine.resolveStealthSuccess(base, isSwatRaid = false)
        assertFalse(stealthOk.issuedFine)
        assertTrue(stealthOk.updatedSave.karma > base.karma)

        val stealthCaught = PoliceInspectionEngine.resolveStealthSpotted(base, isSwatRaid = false, officerName = "OFC. CHEN")
        assertTrue(stealthCaught.issuedFine)
        assertTrue(stealthCaught.updatedSave.coins < base.coins)

        val escapeOk = PoliceInspectionEngine.resolveFireEscapeComplete(base, escaped = true, isSwatRaid = false)
        assertFalse(escapeOk.issuedFine)
        assertTrue(escapeOk.updatedSave.karma > base.karma)

        val escapeBust = PoliceInspectionEngine.resolveFireEscapeComplete(base, escaped = false, isSwatRaid = false)
        assertTrue(escapeBust.issuedFine)
        assertTrue(escapeBust.updatedSave.coins < base.coins)
    }

    @Test
    fun `procedural street art generates varied styles clear of windows and awards street cred when tagged`() {
        val windows = computeApartmentWindows(worldW = 1220f, floorY = 390f)
        val batch = StreetArtEngine.generateWallArtBatch(batchSeed = 4242L, includeCount = 6)
        assertEquals(6, batch.size)
        batch.forEach { piece ->
            assertTrue("Piece ${piece.id} must have procedural elements", piece.elements.isNotEmpty())
            assertTrue(piece.streetCredReward > 0L)
            val center = Offset(1220f * piece.xFrac, 390f * piece.yFrac)
            assertFalse("Piece ${piece.spotKey} must not be hidden inside a window", windows.any { it.rect.contains(center) })
        }

        val target = batch.first()
        var currentList = batch
        var risk = 0f
        var earnedTotal = 0L
        var done = false
        repeat(6) {
            val out = StreetArtEngine.applySprayStroke(
                pieces = currentList,
                spotId = target.id,
                progressDelta = 0.22f,
                currentVandalismRisk = risk,
                policeAlreadyActive = true,
            )
            if (out != null) {
                currentList = out.updatedPieces
                risk = out.updatedVandalismRisk
                earnedTotal += out.credEarned
                if (out.completedNow) done = true
            }
        }
        assertTrue("Multiple strokes should finish tagging the wall piece", done)
        assertEquals(target.streetCredReward, earnedTotal)
    }

    @Test
    fun `vandalism risk spikes faster in busy areas and triggers police encounter when high`() {
        val batch = StreetArtEngine.generateWallArtBatch(batchSeed = 1337L, includeCount = 6)
        val lowRiskSpot = batch.first { !it.riskZone.isBusyArea }
        val busyRiskSpot = batch.first { it.riskZone.isBusyArea }

        val lowStroke = StreetArtEngine.applySprayStroke(
            pieces = batch,
            spotId = lowRiskSpot.id,
            progressDelta = 0.14f,
            currentVandalismRisk = 0f,
            policeAlreadyActive = false,
            random = Random(1),
        )!!
        val busyStroke = StreetArtEngine.applySprayStroke(
            pieces = batch,
            spotId = busyRiskSpot.id,
            progressDelta = 0.14f,
            currentVandalismRisk = 0f,
            policeAlreadyActive = false,
            random = Random(1),
        )!!
        assertTrue(
            "Busy area strokes must generate strictly higher vandalism risk than quiet corner",
            busyStroke.updatedVandalismRisk > lowStroke.updatedVandalismRisk,
        )

        val encounterStroke = StreetArtEngine.applySprayStroke(
            pieces = batch,
            spotId = busyRiskSpot.id,
            progressDelta = 0.25f,
            currentVandalismRisk = 92f,
            policeAlreadyActive = false,
            random = Random(0),
        )!!
        assertTrue("Reaching max vandalism risk in busy zone triggers police encounter", encounterStroke.triggeredPoliceEncounter)

        // Stalling while tagging in busy zone increases risk; idle cools down
        val stalledRisk = StreetArtEngine.tickVandalismRisk(
            currentRisk = 30f,
            isActivelyTagging = true,
            activePiece = busyRiskSpot,
            dtSeconds = 2.0,
        )
        assertTrue(stalledRisk > 30f)
        val cooledRisk = StreetArtEngine.tickVandalismRisk(
            currentRisk = stalledRisk,
            isActivelyTagging = false,
            activePiece = null,
            dtSeconds = 2.0,
        )
        assertTrue(cooledRisk < stalledRisk)
    }

    @Test
    fun `sound effect manager synthesizes spray paint hiss and rhythmic clack cues with cooldown`() {
        var fakeClockMs = 1000L
        val sfx = SoundEffectManager(soundManager = null, clockMs = { fakeClockMs })

        val hissPcm = sfx.getOrBuildNormalizedPcm(SoundEffect.SPRAY_PAINT_HISS)
        val clackPcm = sfx.getOrBuildNormalizedPcm(SoundEffect.SPRAY_CAN_CLACK)
        assertTrue("Spray hiss PCM must be non-empty", hissPcm.isNotEmpty())
        assertTrue("Spray clack PCM must be non-empty", clackPcm.isNotEmpty())
        assertTrue("Spray hiss must have audible energy", hissPcm.any { it != 0.toShort() })
        assertTrue("Spray clack must have audible energy", clackPcm.any { it != 0.toShort() })

        assertTrue(sfx.playSprayHiss())
        assertFalse("Immediate duplicate hiss should be cooldown-throttled", sfx.playSprayHiss())
        assertTrue("Clack uses independent cooldown from hiss", sfx.playSprayCanClack())

        fakeClockMs += 200L
        assertTrue("Hiss should retrigger smoothly after cooldown", sfx.playSprayHiss())
        assertTrue("Clack should retrigger rhythmically after cooldown", sfx.playSprayCanClack())
    }

    @Test
    fun `spray can haptics enforces nozzle waveform shape and independent press cooldowns`() {
        assertEquals(
            SprayCanHaptics.NOZZLE_TIMINGS_MS.size,
            SprayCanHaptics.NOZZLE_AMPLITUDES.size,
        )
        assertTrue(SprayCanHaptics.NOZZLE_AMPLITUDES.all { it in 0..255 })
        assertTrue(SprayCanHaptics.NOZZLE_AMPLITUDES.any { it > 0 })

        // Safe no-op when no Android Vibrator or View is attached in JVM tests
        val headlessHaptics = SprayCanHaptics(context = null, hostView = null, clockMs = { 500L })
        assertFalse(headlessHaptics.triggerNozzlePulse())
        assertFalse(headlessHaptics.triggerCanClackPulse())
        headlessHaptics.stop()

        // Deterministic cooldown verification with dispatcher hook
        var fakeClockMs = 1000L
        val fired = mutableListOf<Boolean>() // false = nozzle buzz, true = mechanical clack
        val haptics = SprayCanHaptics(
            clockMs = { fakeClockMs },
            dispatchHaptic = { isClack ->
                fired += isClack
                true
            },
        )

        assertTrue(haptics.triggerCanClackPulse())
        assertTrue(haptics.triggerNozzlePulse())
        assertFalse("Rapid nozzle buzz should wait for cooldown", haptics.triggerNozzlePulse())
        assertFalse("Rapid clack impulse should wait for cooldown", haptics.triggerCanClackPulse())

        fakeClockMs += SprayCanHaptics.NOZZLE_COOLDOWN_MS
        assertTrue("Nozzle vibration resumes continuously while held past cooldown", haptics.triggerNozzlePulse())
        assertFalse("Clack has longer 130ms mechanical interval", haptics.triggerCanClackPulse())

        fakeClockMs += SprayCanHaptics.CLACK_COOLDOWN_MS
        assertTrue("Clack retriggers rhythmically after clack cooldown", haptics.triggerCanClackPulse())
        assertEquals(listOf(true, false, false, true), fired)
    }

    @Test
    fun `tagged walls decay over time, allow touch-up refresh, and face rival gang overpaints`() {
        val batch = StreetArtEngine.generateWallArtBatch(batchSeed = 9001L, includeCount = 5)
        val first = batch[0]
        val second = batch[1]

        // Claim first and second wall spots
        val claimedFirst = first.copy(
            isTagged = true,
            completionProgress = 1f,
            paintFreshness = 0.55f,
            taggedAtMs = 1_000L,
        )
        val stormDecayed = StreetArtEngine.tickTerritoryDecay(
            pieces = listOf(claimedFirst),
            dtSeconds = 5.0,
            weather = WeatherType.STORM,
            nowMs = 5_000L, // inside 10s rival grace window -> fades without instant rival swipe
            random = Random(2),
        )
        assertTrue("Stormy weather must decay paint freshness", stormDecayed.updatedPieces[0].paintFreshness < 0.55f)
        assertTrue("Fading below threshold marks spot as fading & spray-interactive", stormDecayed.updatedPieces[0].isFading)
        assertTrue(stormDecayed.updatedPieces[0].isInteractiveForSpray)

        // Touching up a fading wall refreshes paint to 100% and awards upkeep cred
        var touchUpList = stormDecayed.updatedPieces
        var upkeepCred = 0L
        var refreshed = false
        repeat(4) {
            val out = StreetArtEngine.applySprayStroke(
                pieces = touchUpList,
                spotId = claimedFirst.id,
                progressDelta = 0.25f,
                currentVandalismRisk = 0f,
                policeAlreadyActive = true,
                nowMs = 20_000L,
            )
            if (out != null) {
                touchUpList = out.updatedPieces
                upkeepCred += out.credEarned
                if (out.refreshedUpkeep) refreshed = true
            }
        }
        assertTrue("Touch-up spray strokes must refresh a fading tag back to full health", refreshed)
        assertTrue(upkeepCred > 0L)
        assertEquals(1f, touchUpList[0].paintFreshness, 0.001f)

        // When freshness hits rock-bottom past grace period, territory slips & docks street cred
        val depletedWall = second.copy(
            isTagged = true,
            completionProgress = 1f,
            paintFreshness = 0.02f,
            taggedAtMs = 1_000L,
        )
        val decayLoss = StreetArtEngine.tickTerritoryDecay(
            pieces = listOf(depletedWall),
            dtSeconds = 2.0,
            weather = WeatherType.CLEAR,
            nowMs = 30_000L,
            random = Random(3),
        )
        assertTrue("Losing a claimed wall must dock street cred", decayLoss.credPenalty > 0L)
        assertFalse("Lost wall is no longer owned", decayLoss.updatedPieces[0].isTagged)

        // Reclaiming a wall painted over by a rival gang grants +35% bonus street cred
        val rivalWall = second.copy(
            isTagged = false,
            completionProgress = 0f,
            paintFreshness = 1f,
            rivalGang = RivalGang.SIXTH_ST_VIPERS,
        )
        var reclaimList = listOf(rivalWall)
        var reclaimCred = 0L
        var reclaimedGang: RivalGang? = null
        repeat(5) {
            val out = StreetArtEngine.applySprayStroke(
                pieces = reclaimList,
                spotId = rivalWall.id,
                progressDelta = 0.25f,
                currentVandalismRisk = 0f,
                policeAlreadyActive = true,
                nowMs = 40_000L,
            )
            if (out != null) {
                reclaimList = out.updatedPieces
                reclaimCred += out.credEarned
                if (out.reclaimedFromRival != null) reclaimedGang = out.reclaimedFromRival
            }
        }
        assertEquals(RivalGang.SIXTH_ST_VIPERS, reclaimedGang)
        assertNull("Reclaiming clears rival gang emblem", reclaimList[0].rivalGang)
        assertTrue("Reclaiming rival turf pays higher cred than base reward", reclaimCred > rivalWall.streetCredReward)
    }

    @Test
    fun `scanner color themes resolve cleanly with spectrum fallback`() {
        assertEquals(ScannerColorTheme.SPECTRUM, ScannerColorTheme.fromId(null))
        assertEquals(ScannerColorTheme.SPECTRUM, ScannerColorTheme.fromId("UNKNOWN"))
        assertEquals(ScannerColorTheme.AMBER, ScannerColorTheme.fromId("AMBER"))
        assertEquals(ScannerColorTheme.PURPLE, ScannerColorTheme.fromId("PURPLE"))
        assertTrue(ScannerColorTheme.entries.all { it.glowHexStops.size >= 4 })
    }

    @Test
    fun `each furniture item wears at its own rate and fridge outlasts weak items`() {
        val baseSave = KrappySave(
            ownedFurnitureIds = listOf(
                "furn_broken_chair",
                "furn_air_mattress",
                "furn_boombox",
                "furn_mini_fridge",
                "furn_iron_frame_bed",
            ),
            furnitureCondition = mapOf(
                "furn_broken_chair" to 100.0,
                "furn_air_mattress" to 100.0,
                "furn_boombox" to 100.0,
                "furn_mini_fridge" to 100.0,
                "furn_iron_frame_bed" to 100.0,
            ),
        )
        val afterWear = SurvivalEngine.tickFurnitureWear(baseSave, dtSeconds = 1200.0)
        val chairCond = afterWear.furnitureCondition.getValue("furn_broken_chair")
        val mattressCond = afterWear.furnitureCondition.getValue("furn_air_mattress")
        val boomboxCond = afterWear.furnitureCondition.getValue("furn_boombox")
        val fridgeCond = afterWear.furnitureCondition.getValue("furn_mini_fridge")
        val bedCond = afterWear.furnitureCondition.getValue("furn_iron_frame_bed")

        assertTrue("Fragile chair must wear significantly faster than boombox", chairCond < boomboxCond)
        assertTrue("Boombox must wear faster than heavy-duty fridge", boomboxCond < fridgeCond)
        assertTrue("Air mattress must wear noticeably faster than iron frame bed", mattressCond < bedCond)
        assertTrue("Mini fridge should still retain >95% durability while chair needs repair earlier", fridgeCond > 95.0 && chairCond < 90.0)

        // Packed / stored items wear much slower than placed items
        val storedSave = baseSave.copy(storedFurnitureIds = listOf("furn_broken_chair"))
        val afterStoredWear = SurvivalEngine.tickFurnitureWear(storedSave, dtSeconds = 1200.0)
        assertTrue(
            "Stored furniture wears much slower than active floor furniture",
            afterStoredWear.furnitureCondition.getValue("furn_broken_chair") > chairCond,
        )

        // Unbreakable upgrade stops passive wear
        val immortalSave = baseSave.copy(unbreakableGearUnlocked = true)
        val afterImmortal = SurvivalEngine.tickFurnitureWear(immortalSave, dtSeconds = 1200.0)
        assertEquals(100.0, afterImmortal.furnitureCondition.getValue("furn_broken_chair"), 0.001)

        // Proportional repair costs differ by item and wear severity
        val smallChairFix = SurvivalEngine.repairCostForFurniture("furn_broken_chair", 75.0)
        val heavyFridgeFix = SurvivalEngine.repairCostForFurniture("furn_mini_fridge", 20.0)
        assertTrue("Small touch-up fix on cheap chair costs less than heavy fridge overhaul", smallChairFix < heavyFridgeFix)
        assertEquals(0L, SurvivalEngine.repairCostForFurniture("furn_mini_fridge", 99.5))
    }

    @Test
    fun `balanced survival rates let HP Food Hygiene and Mood last over a 2-minute stretch`() {
        val healthySave = KrappySave(
            hunger = 90.0,
            sleep = 90.0,
            hygiene = 90.0,
            happiness = 90.0,
            energy = 90.0,
            weather = WeatherType.RAIN.name,
        )
        val afterTwoMin = SurvivalEngine.tickSurvival(
            save = healthySave,
            dtSeconds = 120.0,
            isSleeping = false,
            isSittingOnChair = false,
            nowEpochMs = 120_000L,
        )
        assertTrue("HP (energy) should stay well above 75% after 2 mins", afterTwoMin.energy > 75.0)
        assertTrue("Food (hunger) should stay well above 80% after 2 mins", afterTwoMin.hunger > 80.0)
        assertTrue("Hygiene should stay well above 80% after 2 mins", afterTwoMin.hygiene > 80.0)
        assertTrue("Mood (happiness) should stay well above 78% even in rain after 2 mins", afterTwoMin.happiness > 78.0)
    }

    @Test
    fun `idle junk crew generates passive cash over time, respects cap, and supports hiring upgrades`() {
        val baseSave = KrappySave(
            coins = 500L,
            bumCollectorsCount = 1,
            raccoonCollectorsCount = 1,
            junkCartUpgradeLevel = 1,
            pendingJunkCash = 0L,
            pendingJunkCount = 0L,
        )
        val ratesLvl1 = IdleJunkCollectorEngine.computeRates(baseSave)
        assertTrue("Passive crew must generate positive coins per minute", ratesLvl1.coinsPerMinute > 0.0)

        val tick = IdleJunkCollectorEngine.tickIdleCollectors(
            save = baseSave,
            elapsedSec = 90.0,
            progressCarry = 0.0,
            nowEpochMs = 100_000L,
            random = Random(42),
        )
        assertTrue("Crew must collect scrap items over 90s", tick.itemsAdded > 0L)
        assertTrue("Crew must earn pending cash over 90s", tick.coinsAdded > 0L)
        assertTrue(tick.updatedSave.pendingJunkCash <= ratesLvl1.maxStashCoins)

        // Collecting stash pays out to wallet & resets pending stash
        val collected = IdleJunkCollectorEngine.collectStash(tick.updatedSave, nowEpochMs = 105_000L)
        assertNotNull(collected)
        assertEquals(tick.updatedSave.pendingJunkCash, collected!!.collectedCoins)
        assertEquals(baseSave.coins + collected.collectedCoins, collected.updatedSave.coins)
        assertEquals(0L, collected.updatedSave.pendingJunkCash)
        assertEquals(0L, collected.updatedSave.pendingJunkCount)

        // Hire Urban Bum, Adopt Stray Raccoon, Upgrade Cart -> boosts rate and stash capacity
        val withBum = IdleJunkCollectorEngine.hireUrbanBum(collected.updatedSave, nowEpochMs = 110_000L)
        assertNotNull(withBum)
        assertEquals(2, withBum!!.bumCollectorsCount)

        val withRaccoon = IdleJunkCollectorEngine.adoptStrayRaccoon(withBum, nowEpochMs = 115_000L)
        assertNotNull(withRaccoon)
        assertEquals(2, withRaccoon!!.raccoonCollectorsCount)

        val withCart = IdleJunkCollectorEngine.upgradeJunkCart(withRaccoon, nowEpochMs = 120_000L)
        assertNotNull(withCart)
        assertEquals(2, withCart!!.junkCartUpgradeLevel)

        val ratesUpgraded = IdleJunkCollectorEngine.computeRates(withCart)
        assertTrue(ratesUpgraded.coinsPerMinute > ratesLvl1.coinsPerMinute * 1.5)
        assertTrue(ratesUpgraded.maxStashCoins > ratesLvl1.maxStashCoins)

        // Exceeding long offline duration clamps at stash cap
        val longTick = IdleJunkCollectorEngine.tickIdleCollectors(
            save = withCart,
            elapsedSec = 3600.0,
            random = Random(7),
        )
        assertEquals(ratesUpgraded.maxStashCoins, longTick.updatedSave.pendingJunkCash)
        assertTrue(longTick.stashFull)
    }

    @Test
    fun `ragdoll sandbox blasts, shake quakes, and obstacle steps launch and bound all nodes`() {
        val ragdoll = RagdollPhysics()
        val w = 720f
        val h = 640f
        val floorY = h * 0.87f
        ragdoll.initIfNeeded(w * 0.5f, floorY, h)

        val pelvisBefore = ragdoll.pelvisCenter()
        val blasted = ragdoll.applyRadialExplosion(
            originX = pelvisBefore.x - 18f,
            originY = pelvisBefore.y + 12f,
            radius = 400f,
            strength = 28f,
        )
        assertTrue("Radial explosion near torso must hit ragdoll", blasted)

        val obstacle = Rect(left = 20f, top = floorY - 82f, right = 132f, bottom = floorY)
        var maxSpeedObserved = 0f
        repeat(15) {
            val imp = ragdoll.stepSandboxRagdoll(
                boundsW = w,
                boundsH = h,
                floorY = floorY,
                gravityScale = 1f,
                obstacles = listOf(obstacle),
            )
            maxSpeedObserved = maxOf(maxSpeedObserved, imp, ragdoll.currentSpeed())
            ragdoll.nodes.forEach { n ->
                assertTrue("X must stay inside arena bounds", n.x >= n.radius + 9.5f && n.x <= w - n.radius - 9.5f)
                assertTrue("Y must stay inside arena bounds", n.y >= n.radius + 9.5f && n.y <= floorY - n.radius + 0.5f)
            }
        }
        assertTrue("Blast must induce noticeable ragdoll speed", maxSpeedObserved > 5f)

        ragdoll.applyShakeQuake(dirX = 1.0f, dirY = -0.9f, intensity = 25f)
        assertTrue("Shake quake must impart upward/lateral velocity", ragdoll.currentSpeed() > 6f)
    }
}



