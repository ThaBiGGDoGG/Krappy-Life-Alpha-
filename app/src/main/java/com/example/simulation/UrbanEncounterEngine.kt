package com.example.simulation

import com.example.model.KrappySave
import kotlin.random.Random

enum class UrbanEncounterChoice {
    OPTION_A,
    OPTION_B,
    DISMISS,
}

data class UrbanEncounterScenario(
    val encounterId: String,
    val title: String,
    val npcName: String,
    val accentHex: String,
    val description: String,
    val promptQuestion: String,
    val optionATitle: String,
    val optionBTitle: String,
    val secondsRemaining: Int = 25,
)

data class UrbanEncounterState(
    val encounterSeq: Long,
    val scenario: UrbanEncounterScenario,
    val secondsRemaining: Int,
    val resolved: Boolean = false,
)

data class UrbanEncounterOutcome(
    val updatedSave: KrappySave,
    val npcReply: String,
    val krappyReply: String,
    val statusBanner: String,
)

object UrbanEncounterEngine {

    private val SCENARIOS = listOf(
        UrbanEncounterScenario(
            encounterId = "enc_alley_dealer",
            title = "STREET CORNER • SHADY RICK",
            npcName = "SHADY RICK",
            accentHex = "#FF8F00",
            description = "Rick is slangin' specialized street mods and retro gear out of his hoodie pocket.",
            promptQuestion = "Buy custom spray can mod and stash snack for $8?",
            optionATitle = "BUY MOD ($8 • +15 MOOD & +1 SPRAY)",
            optionBTitle = "WALK AWAY",
            secondsRemaining = 25,
        ),
        UrbanEncounterScenario(
            encounterId = "enc_stray_cat",
            title = "DOORWAY STOOP • ALLEY CAT",
            npcName = "SCRAPS THE CAT",
            accentHex = "#00E5FF",
            description = "A scruffy three-legged alley cat is purr-rubbing against your apartment door.",
            promptQuestion = "Share a corner bodega snack or pet the feline?",
            optionATitle = "SHARE SNACK (-$3 • +10 KARMA & +12 MOOD)",
            optionBTitle = "GENTLY PET (+5 MOOD)",
            secondsRemaining = 25,
        ),
        UrbanEncounterScenario(
            encounterId = "enc_street_cypher",
            title = "6TH ST SIDEWALK • CYPHER",
            npcName = "MC DRIFT",
            accentHex = "#C62828",
            description = "Local block cypher is throwing down verses and needs another mic check.",
            promptQuestion = "Join the freestyle cypher or spectate?",
            optionATitle = "FREESTYLE (+10 MOOD, +5 COINS, +3 KARMA)",
            optionBTitle = "WATCH QUIETLY (+6 MOOD)",
            secondsRemaining = 25,
        ),
        UrbanEncounterScenario(
            encounterId = "enc_sanitation_notice",
            title = "APARTMENT HALL • INSPECTOR",
            npcName = "INSPECTOR BRASS",
            accentHex = "#AD1457",
            description = "City sanitation inspection is writing up hallway citations for graffiti spray and trash.",
            promptQuestion = "Pay $10 compliance fee or argue your case?",
            optionATitle = "PAY $10 FEE (+5 KARMA & CLEAN RECORD)",
            optionBTitle = "ARGUE BACK (-10 MOOD, -2 KARMA)",
            secondsRemaining = 25,
        ),
        UrbanEncounterScenario(
            encounterId = "enc_lost_wallet",
            title = "SIDEWALK STASH • LOST WALLET",
            npcName = "DROPPED WALLET",
            accentHex = "#2E7D32",
            description = "You spotted a leather wallet dropped near the 6th St bodega entrance with cash inside.",
            promptQuestion = "Pocket the cash or hand it in to the bodega cashier?",
            optionATitle = "POCKET CASH (+$18 COINS, -5 KARMA)",
            optionBTitle = "TURN INTO BODEGA (+$6 REWARD, +10 KARMA)",
            secondsRemaining = 25,
        ),
    )

    fun createEncounter(
        encounterSeq: Long,
        random: Random = Random.Default,
    ): UrbanEncounterState {
        val scenario = SCENARIOS[random.nextInt(SCENARIOS.size)]
        return UrbanEncounterState(
            encounterSeq = encounterSeq,
            scenario = scenario,
            secondsRemaining = scenario.secondsRemaining,
            resolved = false,
        )
    }

    fun resolveEncounter(
        save: KrappySave,
        state: UrbanEncounterState,
        choice: UrbanEncounterChoice,
    ): UrbanEncounterOutcome {
        val sc = state.scenario
        return when (choice) {
            UrbanEncounterChoice.OPTION_A -> {
                when (sc.encounterId) {
                    "enc_alley_dealer" -> {
                        if (save.coins >= 8L) {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(
                                    coins = save.coins - 8L,
                                    happiness = (save.happiness + 15.0).coerceIn(0.0, 100.0),
                                    energy = (save.energy + 10.0).coerceIn(0.0, 100.0),
                                ),
                                +2L,
                                "Dealt w/ Shady Rick",
                            )
                            UrbanEncounterOutcome(
                                updatedSave = nextSave,
                                npcReply = "PLEASURE DOING BUSINESS, KRAPPY. STAY UP ON THE BLOCK!",
                                krappyReply = "RICK ALWAYS COMES THROUGH WITH THE GOODS.",
                                statusBanner = "ALLEY DEAL: +15 MOOD & +2 KARMA (-$8)",
                            )
                        } else {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(happiness = (save.happiness + 3.0).coerceIn(0.0, 100.0)),
                                +1L,
                                "Browsed rick's stash",
                            )
                            UrbanEncounterOutcome(
                                updatedSave = nextSave,
                                npcReply = "POCKETS TOO LIGHT TODAY, BRO. COME BACK WHEN U UP!",
                                krappyReply = "NEXT TIME, RICK.",
                                statusBanner = "NEEDED $8 FOR DEAL (+1 KARMA)",
                            )
                        }
                    }
                    "enc_stray_cat" -> {
                        if (save.coins >= 3L) {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(
                                    coins = save.coins - 3L,
                                    happiness = (save.happiness + 14.0).coerceIn(0.0, 100.0),
                                    hunger = (save.hunger + 6.0).coerceIn(0.0, 100.0),
                                ),
                                +10L,
                                "Fed alley cat Scraps",
                            )
                            UrbanEncounterOutcome(
                                updatedSave = nextSave,
                                npcReply = "MEOW! SCRAPS PURRS AND RUBS AGAINST YOUR KICKS.",
                                krappyReply = "GOOD LOOKS LIL BUDDY, EAT UP.",
                                statusBanner = "SCRAPS THE CAT: +10 KARMA & +14 MOOD (-$3)",
                            )
                        } else {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(happiness = (save.happiness + 8.0).coerceIn(0.0, 100.0)),
                                +8L,
                                "Pet alley cat",
                            )
                            UrbanEncounterOutcome(
                                updatedSave = nextSave,
                                npcReply = "PURRR... SCRAPS LIKES YOUR VIBE.",
                                krappyReply = "TOO BROKE FOR SNACKS BUT PETS ARE FREE.",
                                statusBanner = "SCRAPS THE CAT: +8 MOOD & +8 KARMA",
                            )
                        }
                    }
                    "enc_street_cypher" -> {
                        val nextSave = KarmaEngine.applyKarmaEvent(
                            save.copy(
                                coins = save.coins + 5L,
                                happiness = (save.happiness + 12.0).coerceIn(0.0, 100.0),
                                energy = (save.energy - 4.0).coerceIn(0.0, 100.0),
                            ),
                            +3L,
                            "Freestyle cypher",
                        )
                        UrbanEncounterOutcome(
                            updatedSave = nextSave,
                            npcReply = "YO KRAPPY SPIT FIRE ON THE MIC! RESPECT!",
                            krappyReply = "BLOCK NEVER SLEEPS, WE DROP BARS!",
                            statusBanner = "CYPHER: +$5 COINS, +12 MOOD & +3 KARMA",
                        )
                    }
                    "enc_sanitation_notice" -> {
                        if (save.coins >= 10L) {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(
                                    coins = save.coins - 10L,
                                    happiness = (save.happiness + 5.0).coerceIn(0.0, 100.0),
                                ),
                                +5L,
                                "Paid sanitation fine",
                            )
                            UrbanEncounterOutcome(
                                updatedSave = nextSave,
                                npcReply = "COMPLIANCE RECORD CLEAR. KEEP THE STOOP TIDY.",
                                krappyReply = "PAID IN FULL, OFFICER.",
                                statusBanner = "SANITATION: +5 KARMA & CLEAR RECORD (-$10)",
                            )
                        } else {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(happiness = (save.happiness - 8.0).coerceIn(0.0, 100.0)),
                                -2L,
                                "Sanitation warning citation",
                            )
                            UrbanEncounterOutcome(
                                updatedSave = nextSave,
                                npcReply = "WARNING LOGGED ON YOUR DOOR. CLEAN IT UP SOON!",
                                krappyReply = "POCKETS EMPTY RIGHT NOW...",
                                statusBanner = "SANITATION WARNING: -8 MOOD & -2 KARMA",
                            )
                        }
                    }
                    else -> { // enc_lost_wallet
                        val nextSave = KarmaEngine.applyKarmaEvent(
                            save.copy(
                                coins = save.coins + 18L,
                            ),
                            -5L,
                            "Pocketed lost wallet",
                        )
                        UrbanEncounterOutcome(
                            updatedSave = nextSave,
                            npcReply = "FINDERS KEEPERS, BUT SOMEONE'S LOOKING FOR THAT...",
                            krappyReply = "FREE 18 BUCKS ON 6TH ST!",
                            statusBanner = "LOST WALLET: +$18 COINS & -5 KARMA",
                        )
                    }
                }
            }
            UrbanEncounterChoice.OPTION_B -> {
                when (sc.encounterId) {
                    "enc_alley_dealer" -> {
                        UrbanEncounterOutcome(
                            updatedSave = save,
                            npcReply = "SUITS U, KRAPPY. CATCH U LATER.",
                            krappyReply = "KEEP WALKING RICK.",
                            statusBanner = "PASSED ON ALLEY DEAL",
                        )
                    }
                    "enc_stray_cat" -> {
                        val nextSave = save.copy(happiness = (save.happiness + 5.0).coerceIn(0.0, 100.0))
                        UrbanEncounterOutcome(
                            updatedSave = nextSave,
                            npcReply = "MEOW... SCRAPS TROT OFF DOWN THE ALLEY.",
                            krappyReply = "SEE YA AROUND KITTY.",
                            statusBanner = "SCRAPS THE CAT: +5 MOOD",
                        )
                    }
                    "enc_street_cypher" -> {
                        val nextSave = save.copy(happiness = (save.happiness + 6.0).coerceIn(0.0, 100.0))
                        UrbanEncounterOutcome(
                            updatedSave = nextSave,
                            npcReply = "PEACE OUT KRAPPY, KEEP IT LOCKED!",
                            krappyReply = "JUST WATCHIN' FROM THE STOOP.",
                            statusBanner = "SPECTATED CYPHER: +6 MOOD",
                        )
                    }
                    "enc_sanitation_notice" -> {
                        val nextSave = KarmaEngine.applyKarmaEvent(
                            save.copy(
                                happiness = (save.happiness - 10.0).coerceIn(0.0, 100.0),
                                energy = (save.energy - 3.0).coerceIn(0.0, 100.0),
                            ),
                            -2L,
                            "Argued with sanitation",
                        )
                        UrbanEncounterOutcome(
                            updatedSave = nextSave,
                            npcReply = "WATCH YOUR TONE OR WE TOW THE BIKE!",
                            krappyReply = "LEAVE ME ALONE!",
                            statusBanner = "SANITATION ARGUMENT: -10 MOOD & -2 KARMA",
                        )
                    }
                    else -> { // enc_lost_wallet
                        val nextSave = KarmaEngine.applyKarmaEvent(
                            save.copy(
                                coins = save.coins + 6L,
                                happiness = (save.happiness + 8.0).coerceIn(0.0, 100.0),
                            ),
                            +10L,
                            "Returned lost wallet to bodega",
                        )
                        UrbanEncounterOutcome(
                            updatedSave = nextSave,
                            npcReply = "OWNER CAME BACK LOOKING FOR IT! HERE'S A $6 REWARD.",
                            krappyReply = "HONESTY PAYS OFF ON 6TH ST.",
                            statusBanner = "RETURNED WALLET: +$6 REWARD & +10 KARMA",
                        )
                    }
                }
            }
            UrbanEncounterChoice.DISMISS -> {
                UrbanEncounterOutcome(
                    updatedSave = save,
                    npcReply = "WHATEVER YOU SAY, KRAPPY.",
                    krappyReply = "NOT RIGHT NOW.",
                    statusBanner = "DISMISSED URBAN ENCOUNTER",
                )
            }
        }
    }

    fun resolveTimeout(save: KrappySave): UrbanEncounterOutcome {
        return UrbanEncounterOutcome(
            updatedSave = save,
            npcReply = "GUESS NO ONE'S HOME...",
            krappyReply = "MISSED THAT MOMENT.",
            statusBanner = "URBAN ENCOUNTER EXPIRED",
        )
    }
}
