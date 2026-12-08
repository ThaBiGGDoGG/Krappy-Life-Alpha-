package com.example

import com.example.model.KrappySave
import com.example.simulation.PoliceScannerEngine
import com.example.simulation.PoliceScannerState
import com.example.simulation.ScannerAlertSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PoliceScannerEngineTest {

    @Test
    fun `scanner locks onto urgent channel and emits early patrol warning within 10s`() {
        val save = KrappySave(
            ownedItemIds = KrappySave.DEFAULT_OWNED_ITEMS + PoliceScannerEngine.SCANNER_ITEM_ID,
            karma = 10L,
            hygiene = 80.0,
        )
        val initial = PoliceScannerState(
            isOwned = true,
            isPowerOn = true,
            battery = 100.0,
            channelIndex = 0,
        )
        val updated = PoliceScannerEngine.tickScanner(
            prev = initial,
            save = save,
            isSleeping = false,
            policeVisit = null,
            policeCountdownSec = 8,
            doorDashVisit = null,
            doorDashCountdownSec = 30,
            recentDisturbanceBurst = 0,
            tickCount = 2L,
            random = Random(42),
        )

        assertTrue(updated.isLockedOnThreat)
        assertEquals(13, updated.channelIndex)
        assertEquals("CH-14", updated.activeChannel.code)
        assertEquals(8, updated.patrolEtaSec)
        assertEquals(ScannerAlertSeverity.WARNING, updated.severity)
        assertTrue(updated.threatBlips.any { it.isHostile && it.label.contains("8s") })
        assertTrue(updated.quindarBeepSeq > initial.quindarBeepSeq)
        assertTrue(updated.squelchOpenSeq > initial.squelchOpenSeq)
        assertTrue(updated.battery < 100.0)
    }

    @Test
    fun `scanner recharges when off and shuts off at zero battery`() {
        val save = KrappySave(
            ownedItemIds = KrappySave.DEFAULT_OWNED_ITEMS + PoliceScannerEngine.SCANNER_ITEM_ID,
        )
        val offState = PoliceScannerState(
            isOwned = true,
            isPowerOn = false,
            battery = 50.0,
        )
        val recharged = PoliceScannerEngine.tickScanner(
            prev = offState,
            save = save,
            isSleeping = true,
            policeVisit = null,
            policeCountdownSec = 40,
            doorDashVisit = null,
            doorDashCountdownSec = 30,
            recentDisturbanceBurst = 0,
            tickCount = 1L,
        )
        assertTrue(recharged.battery > 50.0)
        assertNull(recharged.patrolEtaSec)

        val drainedState = PoliceScannerState(
            isOwned = true,
            isPowerOn = true,
            battery = 0.6,
        )
        val shutoff = PoliceScannerEngine.tickScanner(
            prev = drainedState,
            save = save,
            isSleeping = false,
            policeVisit = null,
            policeCountdownSec = 40,
            doorDashVisit = null,
            doorDashCountdownSec = 30,
            recentDisturbanceBurst = 0,
            tickCount = 2L,
        )
        assertFalse(shutoff.isPowerOn)
        assertEquals(0.0, shutoff.battery, 0.01)
    }

    @Test
    fun `heat level escalates with negative karma and disturbances`() {
        val calmSave = KrappySave(karma = 30L, hygiene = 90.0)
        val calmHeat = PoliceScannerEngine.computeHeatLevel(calmSave, null, 45, 0)
        assertEquals(0, calmHeat)

        val hotSave = KrappySave(karma = -10L, hygiene = 15.0)
        val highHeat = PoliceScannerEngine.computeHeatLevel(hotSave, null, 7, 3)
        assertNotNull(highHeat)
        assertEquals(5, highHeat)
    }
}
