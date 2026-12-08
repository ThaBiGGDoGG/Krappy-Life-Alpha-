package com.example.simulation

import com.example.model.KrappySave
import com.example.model.ShopItem
import kotlin.random.Random

enum class PoliceChoice {
    COOPERATE,
    SHOW_CLEAN_CRIB,
    ACT_SHADY,
    BARRICADE,
    HIDE_CLOSET,
    EVADE_FIRE_ESCAPE,
}

data class PoliceVisitState(
    val visitId: Long,
    val officerName: String,
    val officerLine: String,
    val secondsRemaining: Int,
    val totalDurationSec: Int = 18,
    val disturbanceCount: Int = 0,
    val doorOpened: Boolean = false,
    val resolved: Boolean = false,
    val isSwatRaid: Boolean = false,
    val kickedDoorIn: Boolean = false,
)

data class PoliceOutcome(
    val updatedSave: KrappySave,
    val officerReply: String,
    val krappyReply: String,
    val statusBanner: String,
    val issuedFine: Boolean,
    val kickedDoorIn: Boolean = false,
    val brokenFurnitureNames: List<String> = emptyList(),
)

object PoliceInspectionEngine {

    val OFFICER_NAMES = listOf(
        "DET. ALUOTTO",
        "OFC. RAMIREZ",
        "SGT. DIAZ",
        "OFC. CHEN",
        "OFC. WASHINGTON",
        "DET. KOWALSKI",
    )

    private val SWAT_TEAM_NAMES = listOf(
        "LAPD METRO SWAT-1",
        "LAPD SWAT TAC-4",
        "LAPD K9 SWAT-2",
    )

    fun createVisit(
        save: KrappySave,
        visitId: Long,
        random: Random = Random.Default,
    ): PoliceVisitState {
        val officer = OFFICER_NAMES[random.nextInt(OFFICER_NAMES.size)]
        val line = when {
            officer == "DET. ALUOTTO" && save.karma < 0L ->
                "DET. ALUOTTO, LAPD (#4294). 240 E 6TH DISTURBANCE CALL!"
            officer == "DET. ALUOTTO" ->
                "DET. ALUOTTO, LAPD (#4294). CHECKIN' IN ON 240 E 6TH ST."
            save.karma < 0L -> "LAPD CENTRAL! REPORTS AT 240 E 6TH. EVERYTHING LEGAL?"
            save.hygiene < 30.0 -> "LAPD WELLNESS CHECK! SMELLS ROUGH IN THIS 6TH ST UNIT."
            save.karma >= 40L -> "LAPD FOOT PATROL, KRAPPY. JUST CHECKIN' THE BLOCK."
            else -> "LAPD CENTRAL DOOR CHECK. KEEP 240 E 6TH LAWFUL?"
        }
        return PoliceVisitState(
            visitId = visitId,
            officerName = officer,
            officerLine = line,
            secondsRemaining = 18,
            totalDurationSec = 18,
            isSwatRaid = false,
        )
    }

    fun createVandalismVisit(
        visitId: Long,
        zoneLabel: String,
        random: Random = Random.Default,
    ): PoliceVisitState {
        val officer = OFFICER_NAMES[random.nextInt(OFFICER_NAMES.size)]
        return PoliceVisitState(
            visitId = visitId,
            officerName = officer,
            officerLine = "LAPD CENTRAL! 415 VANDALISM REPORT NEAR $zoneLabel — PUT THE SPRAY CAN DOWN!",
            secondsRemaining = 16,
            totalDurationSec = 16,
            disturbanceCount = 1,
            isSwatRaid = false,
        )
    }

    fun createSwatRaid(
        save: KrappySave,
        visitId: Long,
        random: Random = Random.Default,
    ): PoliceVisitState {
        val officerName = "DET. PATRICK ALUOTTO (LAPD SWAT)"
        val line = "LAPD SWAT! DETECTIVE PATRICK ALUOTTO COMMANDING! OPEN UP OR WE'RE BREACHING!"
        return PoliceVisitState(
            visitId = visitId,
            officerName = officerName,
            officerLine = line,
            secondsRemaining = 14,
            totalDurationSec = 14,
            isSwatRaid = true,
            doorOpened = false,
        )
    }

    fun resolveSwatBreach(
        save: KrappySave,
        catalog: List<ShopItem> = emptyList(),
        random: Random = Random.Default,
    ): PoliceOutcome {
        val afterDoor = SurvivalEngine.damageDoor(save, amount = 78.0)
        val broken = if (save.unbreakableGearUnlocked) {
            SurvivalEngine.FurnitureBreakResult(afterDoor, emptyList())
        } else {
            SurvivalEngine.damageRandomFurniture(
                save = afterDoor,
                minCount = 1,
                maxCount = 2,
                damageAmount = 62.0,
                catalog = catalog,
                random = random,
            )
        }
        val fine = minOf(broken.updatedSave.coins, 18L)
        val nextSave = KarmaEngine.applyKarmaEvent(
            save = broken.updatedSave.copy(
                coins = (broken.updatedSave.coins - fine).coerceAtLeast(0L),
                happiness = (broken.updatedSave.happiness - 16.0).coerceIn(0.0, 100.0),
                energy = (broken.updatedSave.energy - 8.0).coerceIn(0.0, 100.0),
            ),
            delta = -8L,
            reason = "LAPD SWAT raid breach",
        )
        val brokenLabel = if (broken.brokenNames.isNotEmpty()) {
            broken.brokenNames.joinToString(", ").uppercase()
        } else {
            "DOOR FRAME"
        }
        return PoliceOutcome(
            updatedSave = nextSave,
            officerReply = "ALUOTTO: BREACH! WINDOW & DOOR DOWN! SECURED $brokenLabel!",
            krappyReply = "YO!! ALUOTTO'S SWAT SQUAD CRASHED THE WINDOW & SMASHED MY STUFF!!",
            statusBanner = "SWAT BREACH: DOOR & $brokenLabel BUSTED (-$$fine)! REPAIR NEEDED",
            issuedFine = true,
            kickedDoorIn = true,
            brokenFurnitureNames = broken.brokenNames,
        )
    }

    fun resolveChoice(
        save: KrappySave,
        choice: PoliceChoice,
        disturbanceCount: Int,
        random: Random = Random.Default,
        visit: PoliceVisitState? = null,
        catalog: List<ShopItem> = emptyList(),
    ): PoliceOutcome {
        if (visit?.isSwatRaid == true) {
            when (choice) {
                PoliceChoice.BARRICADE -> {
                    val energyCost = 12.0
                    val nextSave = save.copy(
                        energy = (save.energy - energyCost).coerceAtLeast(0.0),
                        doorCondition = (save.doorCondition + 30.0).coerceAtMost(100.0),
                    )
                    return PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "ALUOTTO: SUSPECT BARRICADED THE 6TH ST DOOR! STAND BY WITH RAM!",
                        krappyReply = "HELD 'EM OFF WITH FURNITURE! DOOR REINFORCED!",
                        statusBanner = "BARRICADE HELD! (+30% DOOR STRENGTH, -12 ENERGY)",
                        issuedFine = false,
                    )
                }
                PoliceChoice.HIDE_CLOSET, PoliceChoice.EVADE_FIRE_ESCAPE -> {
                    val evSuccess = if (choice == PoliceChoice.HIDE_CLOSET) 0.65f else 0.55f
                    if (random.nextFloat() < evSuccess) {
                        val nextSave = KarmaEngine.applyKarmaEvent(
                            save = save.copy(happiness = (save.happiness + 15.0).coerceIn(0.0, 100.0)),
                            delta = +25L,
                            reason = "Evaded Det. Aluotto SWAT Sweep",
                        )
                        return PoliceOutcome(
                            updatedSave = nextSave,
                            officerReply = "ALUOTTO: SWEEP CLEAR! TARGET EVADED PERIMETER! SECURE 6TH ST!",
                            krappyReply = "AH! WHEW!! EVADED ALUOTTO'S SWAT RAID!!",
                            statusBanner = "SWAT RAID EVADED! (+25 CRED / KARMA)",
                            issuedFine = false,
                        )
                    } else {
                        return resolveSwatBreach(save, catalog, random)
                    }
                }
                PoliceChoice.ACT_SHADY -> {
                    return resolveSwatBreach(save, catalog, random)
                }
                PoliceChoice.COOPERATE, PoliceChoice.SHOW_CLEAN_CRIB -> {
                    val fine = minOf(save.coins, 15L)
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save.copy(
                            coins = (save.coins - fine).coerceAtLeast(0L),
                            happiness = (save.happiness + 2.0).coerceIn(0.0, 100.0),
                        ),
                        delta = +5L,
                        reason = "Cooperated w/ Det. Patrick Aluotto",
                    )
                    return PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "ALUOTTO: HANDS VISIBLE. PERIMETER SECURED. CITED -$$fine. STAND DOWN.",
                        krappyReply = "WHEW... THOUGHT YOU WERE BREACHING WITH THE RAM!",
                        statusBanner = "SWAT CHECK RESOLVED: -$$fine (+5 KARMA)",
                        issuedFine = fine > 0,
                    )
                }
            }
        }

        return when (choice) {
            PoliceChoice.COOPERATE -> {
                if (disturbanceCount > 0 || save.karma < -15L || save.hygiene < 15.0) {
                    val fine = minOf(save.coins, 10L)
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save.copy(
                            coins = (save.coins - fine).coerceAtLeast(0L),
                            happiness = (save.happiness - 8.0).coerceIn(0.0, 100.0),
                        ),
                        delta = -3L,
                        reason = "LAPD municipal citation",
                    )
                    PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "DISTURBANCE CITED ON 6TH: -$$fine. KEEP IT QUIET!",
                        krappyReply = "AW MAN... NOT THE LAPD TICKET.",
                        statusBanner = "LAPD CITATION: -$$fine & -3 KARMA",
                        issuedFine = true,
                    )
                } else {
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save.copy(
                            happiness = (save.happiness + 4.0).coerceIn(0.0, 100.0),
                        ),
                        delta = +6L,
                        reason = "Cleared LAPD check",
                    )
                    PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = if (visit?.officerName == "DET. ALUOTTO") {
                            "ALL CLEAN & SOLID, KRAPPY. DET. ALUOTTO OUT."
                        } else {
                            "ALL CLEAN & LAWFUL. STAY SAFE ON E 6TH, KRAPPY."
                        },
                        krappyReply = "ALWAYS LEGIT, OFFICER.",
                        statusBanner = "LAPD CHECK PASSED: +6 KARMA",
                        issuedFine = false,
                    )
                }
            }

            PoliceChoice.SHOW_CLEAN_CRIB -> {
                if (save.comfortRating >= 25L && save.hygiene >= 45.0 && disturbanceCount == 0 && save.doorCondition >= 50.0 && save.windowCondition >= 50.0) {
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save.copy(
                            coins = save.coins + 5L,
                            happiness = (save.happiness + 8.0).coerceIn(0.0, 100.0),
                        ),
                        delta = +8L,
                        reason = "Clean crib honor",
                    )
                    PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "240 E 6TH LOOKS SHARP! HERE'S A $5 GOOD-NEIGHBOR PASS.",
                        krappyReply = "TOLD YA I KEEP THE SPOT RIGHT!",
                        statusBanner = "IMPRESSED LAPD: +$5 & +8 KARMA",
                        issuedFine = false,
                    )
                } else {
                    val delta = if (disturbanceCount > 0) -2L else 1L
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save,
                        delta = delta,
                        reason = if (delta > 0) "Spoke to LAPD patrol" else "Messy inspection",
                    )
                    PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "FIX UP THAT SPOT & GLASS FIRST, PAL.",
                        krappyReply = "YEAH YEAH, WORKIN' ON IT...",
                        statusBanner = "LAPD NOTE: ${if (delta > 0) "+$delta" else "$delta"} KARMA",
                        issuedFine = false,
                    )
                }
            }

            PoliceChoice.ACT_SHADY -> {
                val smoothTalk = save.karma >= 25L && disturbanceCount == 0 && random.nextFloat() < 0.65f
                if (smoothTalk) {
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save,
                        delta = +2L,
                        reason = "Talked past LAPD check",
                    )
                    PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "WATCH YOURSELF ON 6TH. DON'T MAKE ME COME BACK.",
                        krappyReply = "WHEW... SMOOTH OPERATOR.",
                        statusBanner = "AVOIDED LAPD TICKET (+2 KARMA)",
                        issuedFine = false,
                    )
                } else if (disturbanceCount > 0 || save.karma < 0L) {
                    // Escalates to forced entry / broken door & item!
                    resolveSwatBreach(save, catalog, random)
                } else {
                    val fine = minOf(save.coins, 15L)
                    val nextSave = KarmaEngine.applyKarmaEvent(
                        save = save.copy(
                            coins = (save.coins - fine).coerceAtLeast(0L),
                            happiness = (save.happiness - 12.0).coerceIn(0.0, 100.0),
                        ),
                        delta = -6L,
                        reason = "Disorderly LAPD fine",
                    )
                    PoliceOutcome(
                        updatedSave = nextSave,
                        officerReply = "DISORDERLY ATTITUDE! -$$fine CITATION.",
                        krappyReply = "MAN, CAN'T EVEN CHILL ON 6TH ST IN PEACE!",
                        statusBanner = "LAPD SHADY CITATION: -$$fine & -6 KARMA",
                        issuedFine = true,
                    )
                }
            }

            PoliceChoice.BARRICADE, PoliceChoice.HIDE_CLOSET, PoliceChoice.EVADE_FIRE_ESCAPE -> {
                PoliceOutcome(
                    updatedSave = save,
                    officerReply = "EVERYTHING CHECKED OUT ON 240 E 6TH ST. STAY SAFE.",
                    krappyReply = "WHEW, CHILLIN' NOW.",
                    statusBanner = "PATROL CLEAR",
                    issuedFine = false,
                )
            }
        }
    }

    fun resolveStealthSuccess(
        save: KrappySave,
        isSwatRaid: Boolean,
    ): PoliceOutcome {
        val karmaGain = if (isSwatRaid) 25L else 16L
        val happyGain = if (isSwatRaid) 15.0 else 10.0
        val nextSave = KarmaEngine.applyKarmaEvent(
            save = save.copy(happiness = (save.happiness + happyGain).coerceIn(0.0, 100.0)),
            delta = karmaGain,
            reason = if (isSwatRaid) "Hid from LAPD SWAT search" else "Hid from LAPD patrol check",
        )
        return PoliceOutcome(
            updatedSave = nextSave,
            officerReply = if (isSwatRaid) {
                "ALUOTTO: CLEAR EVERY CORNER—WAIT, NOBODY HERE! PULL BACK TO 6TH!"
            } else {
                "GUESS HE STEPPED OUT. UNIT CLEAR AT 240 E 6TH."
            },
            krappyReply = "HEH... THEY WALKED RIGHT PAST MY SPOT!",
            statusBanner = "STEALTH EVADED! (+$karmaGain KARMA)",
            issuedFine = false,
        )
    }

    fun resolveStealthSpotted(
        save: KrappySave,
        isSwatRaid: Boolean,
        officerName: String,
        catalog: List<ShopItem> = emptyList(),
        random: Random = Random.Default,
    ): PoliceOutcome {
        if (isSwatRaid) {
            return resolveSwatBreach(save, catalog, random).copy(
                officerReply = "ALUOTTO: RIGHT THERE BEHIND COVER! EYES ON KRAPPY! HANDS UP!",
                krappyReply = "AW MAN!! THEY GOT TOO CLOSE TO MY HIDING SPOT!!",
                statusBanner = "SPOTTED BY SWAT! BREACH CITATION!",
            )
        }
        val fine = minOf(save.coins, 12L)
        val nextSave = KarmaEngine.applyKarmaEvent(
            save = save.copy(
                coins = (save.coins - fine).coerceAtLeast(0L),
                happiness = (save.happiness - 10.0).coerceIn(0.0, 100.0),
            ),
            delta = -5L,
            reason = "Spotted hiding from LAPD",
        )
        return PoliceOutcome(
            updatedSave = nextSave,
            officerReply = "$officerName: FOUND YOU HIDIN' BACK THERE! -$$fine EVASION TICKET!",
            krappyReply = "YO, HOW DID YOU EVEN SEE ME?!",
            statusBanner = "SPOTTED BEHIND COVER! -$$fine & -5 KARMA",
            issuedFine = fine > 0,
        )
    }

    fun resolveFireEscapeComplete(
        save: KrappySave,
        escaped: Boolean,
        isSwatRaid: Boolean,
        catalog: List<ShopItem> = emptyList(),
        random: Random = Random.Default,
    ): PoliceOutcome {
        if (!escaped) {
            return if (isSwatRaid) {
                resolveSwatBreach(save, catalog, random).copy(
                    officerReply = "ALUOTTO: CAUGHT HIM ON 6TH ST SIDEWALK! CUFF 'EM!",
                    krappyReply = "MAN... MY LEGS GAVE OUT OUTSIDE WINDOW 3!!",
                    statusBanner = "CAUGHT ON 6TH ST! SWAT BUST!",
                )
            } else {
                val fine = minOf(save.coins, 14L)
                val nextSave = KarmaEngine.applyKarmaEvent(
                    save = save.copy(
                        coins = (save.coins - fine).coerceAtLeast(0L),
                        energy = (save.energy - 6.0).coerceIn(0.0, 100.0),
                        happiness = (save.happiness - 10.0).coerceIn(0.0, 100.0),
                    ),
                    delta = -6L,
                    reason = "Caught outside during fire escape chase",
                )
                PoliceOutcome(
                    updatedSave = nextSave,
                    officerReply = "STOP RESISTIN'! CAUGHT YOU ON 6TH ST! -$$fine FINE!",
                    krappyReply = "SO CLOSE TO THE FRONT DOOR...",
                    statusBanner = "CAUGHT OUTSIDE! -$$fine & -6 KARMA",
                    issuedFine = fine > 0,
                )
            }
        }
        val karmaGain = if (isSwatRaid) 25L else 18L
        val nextSave = KarmaEngine.applyKarmaEvent(
            save = save.copy(
                energy = (save.energy - 8.0).coerceIn(0.0, 100.0),
                happiness = (save.happiness + 14.0).coerceIn(0.0, 100.0),
            ),
            delta = karmaGain,
            reason = "Escaped via fire escape & looped back to door",
        )
        return PoliceOutcome(
            updatedSave = nextSave,
            officerReply = if (isSwatRaid) {
                "ALUOTTO: HE SLIPPED BACK INSIDE AND BOLTED THE DOOR! SECURE THE STREET!"
            } else {
                "HE JUST RAN PAST THE WINDOWS AND LOCKED US OUT! DISPATCH, CHECK 6TH!"
            },
            krappyReply = "MADE IT ROUND THE BLOCK AND BACK THROUGH MY OWN DOOR!!",
            statusBanner = "FIRE ESCAPE GETAWAY! (+$karmaGain KARMA)",
            issuedFine = false,
        )
    }

    fun resolveTimeout(
        save: KrappySave,
        disturbanceCount: Int,
        isSwatRaid: Boolean = false,
        catalog: List<ShopItem> = emptyList(),
        random: Random = Random.Default,
    ): PoliceOutcome {
        if (isSwatRaid) {
            return resolveSwatBreach(save, catalog, random)
        }
        return if (disturbanceCount >= 2 || save.karma < -20L) {
            resolveSwatBreach(save, catalog, random)
        } else {
            val nextSave = KarmaEngine.applyKarmaEvent(
                save = save,
                delta = +2L,
                reason = "Quiet LAPD patrol check",
            )
            PoliceOutcome(
                updatedSave = nextSave,
                officerReply = "ALL LOOKS QUIET ON 6TH. CARRY ON, KRAPPY.",
                krappyReply = "PEACE OUT.",
                statusBanner = "LAPD PATROL CLEARED: +2 KARMA",
                issuedFine = false,
            )
        }
    }
}


