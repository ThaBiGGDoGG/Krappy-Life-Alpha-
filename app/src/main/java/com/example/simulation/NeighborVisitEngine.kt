package com.example.simulation

import com.example.model.KrappySave
import kotlin.random.Random

enum class NeighborChoice {
    CHILL_CHAT,
    TRADE_FAVOR,
    TURN_AWAY,
}

data class NeighborProfile(
    val name: String,
    val hoodieHex: String,
    val accentHex: String,
    val skinToneIdx: Int,
    val hatStyle: String,
)

data class NeighborVisitState(
    val visitId: Long,
    val profile: NeighborProfile,
    val greetingLine: String,
    val favorTitle: String,
    val favorKind: Int,
    val secondsRemaining: Int,
    val doorOpened: Boolean = false,
    val resolved: Boolean = false,
)

data class NeighborOutcome(
    val updatedSave: KrappySave,
    val neighborReply: String,
    val krappyReply: String,
    val statusBanner: String,
    val feedBurst: Boolean = false,
)

object NeighborVisitEngine {

    private val NEIGHBORS = listOf(
        NeighborProfile("LIL POOKIE", "#C62828", "#FFD54F", 2, "CAP"),
        NeighborProfile("BIG TINA", "#6A1B9A", "#00E5FF", 3, "BEANIE"),
        NeighborProfile("UNC RAY", "#2E7D32", "#CFD8DC", 1, "BUCKET"),
        NeighborProfile("TREY FROM 2B", "#1565C0", "#FF8F00", 2, "DURAG"),
        NeighborProfile("MS. GLADYS", "#AD1457", "#FFF176", 3, "NONE"),
        NeighborProfile("D-MACK", "#37474F", "#76FF03", 0, "BEANIE"),
    )

    private val GREETINGS = listOf(
        "YO KRAPPY! SAW YOUR LIGHT ON FROM THE SIDEWALK.",
        "AIGHT BRO, JUST WALKED PAST YOUR WINDOW—GOT A SEC?",
        "EYY NEIGHBOR! BLOCK'S JUMPING OUT HERE TODAY.",
        "YO OPEN UP, IT'S CHILL—JUST STOPPIN' BY THE STOOP.",
    )

    private val FAVORS = listOf(
        Triple(0, "SHARE BODEGA SNACK", "BROUGHT EXTRA FRIES FROM THE CORNER (+18 HUNGER, +8 MOOD)"),
        Triple(1, "SPOT $6 -> $11 BACK", "NEED $6 FOR A QUICK FLIP (+$5 NET & +4 KARMA)"),
        Triple(2, "PASS A COLD DRINK", "GOT COLD SODAS ON DECK (+12 ENERGY, +10 MOOD)"),
    )

    fun createVisit(
        visitId: Long,
        random: Random = Random.Default,
    ): NeighborVisitState {
        val profile = NEIGHBORS[random.nextInt(NEIGHBORS.size)]
        val greeting = GREETINGS[random.nextInt(GREETINGS.size)]
        val favor = FAVORS[random.nextInt(FAVORS.size)]
        return NeighborVisitState(
            visitId = visitId,
            profile = profile,
            greetingLine = "$greeting ${favor.third}",
            favorTitle = favor.second,
            favorKind = favor.first,
            secondsRemaining = 20,
            doorOpened = false,
            resolved = false,
        )
    }

    fun resolveChoice(
        save: KrappySave,
        visit: NeighborVisitState,
        choice: NeighborChoice,
    ): NeighborOutcome {
        return when (choice) {
            NeighborChoice.CHILL_CHAT -> {
                val withStats = save.copy(
                    happiness = (save.happiness + 12.0).coerceIn(0.0, 100.0),
                    energy = (save.energy - 2.0).coerceIn(0.0, 100.0),
                )
                val nextSave = KarmaEngine.applyKarmaEvent(withStats, +4L, "Chilled with ${visit.profile.name}")
                NeighborOutcome(
                    updatedSave = nextSave,
                    neighborReply = "GOOD CATCHIN' UP, KRAPPY! CATCH YOU ON THE BLOCK.",
                    krappyReply = "ALWAYS GOOD VIBES. STAY UP!",
                    statusBanner = "${visit.profile.name}: +12 MOOD & +4 KARMA",
                )
            }

            NeighborChoice.TRADE_FAVOR -> {
                when (visit.favorKind) {
                    0 -> {
                        val withFood = save.copy(
                            hunger = (save.hunger + 18.0).coerceIn(0.0, 100.0),
                            happiness = (save.happiness + 8.0).coerceIn(0.0, 100.0),
                        )
                        val nextSave = KarmaEngine.applyKarmaEvent(withFood, +3L, "Shared food with neighbor")
                        NeighborOutcome(
                            updatedSave = nextSave,
                            neighborReply = "GOTCHA! ATE HALF ALREADY—REST IS YOURS!",
                            krappyReply = "YO GOOD LOOKIN' OUT! SMELLS FIRE!",
                            statusBanner = "${visit.profile.name}: +18 HUNGER & +3 KARMA",
                            feedBurst = true,
                        )
                    }
                    1 -> {
                        if (save.coins >= 6L) {
                            val afterPay = SurvivalEngine.recordTransaction(
                                save = save,
                                title = "Block flip w/ ${visit.profile.name}",
                                amount = +5L,
                                category = "HUSTLE",
                            ).copy(
                                happiness = (save.happiness + 6.0).coerceIn(0.0, 100.0),
                            )
                            val nextSave = KarmaEngine.applyKarmaEvent(afterPay, +4L, "Helped neighbor flip")
                            NeighborOutcome(
                                updatedSave = nextSave,
                                neighborReply = "BOOM! FLIPPED IT ALREADY—HERE'S YOUR $11 BACK!",
                                krappyReply = "REAL ONE!! +$5 IN THE POCKET.",
                                statusBanner = "${visit.profile.name}: +$5 PROFIT & +4 KARMA",
                            )
                        } else {
                            val nextSave = KarmaEngine.applyKarmaEvent(
                                save.copy(happiness = (save.happiness + 4.0).coerceIn(0.0, 100.0)),
                                +1L,
                                "Talked trade with neighbor",
                            )
                            NeighborOutcome(
                                updatedSave = nextSave,
                                neighborReply = "NO SWEAT IF CASH IS TIGHT, BRO. NEXT TIME!",
                                krappyReply = "POCKETS THIN RIGHT NOW, CATCH YA LATER.",
                                statusBanner = "NEEDED $6 FOR FAVOR (+1 KARMA)",
                            )
                        }
                    }
                    else -> {
                        val nextSave = KarmaEngine.applyKarmaEvent(
                            save.copy(
                                energy = (save.energy + 12.0).coerceIn(0.0, 100.0),
                                happiness = (save.happiness + 10.0).coerceIn(0.0, 100.0),
                            ),
                            delta = +3L,
                            reason = "Porch soda w/ neighbor",
                        )
                        NeighborOutcome(
                            updatedSave = nextSave,
                            neighborReply = "ICE COLD FROM THE BODEGA! STAY HYDRATED.",
                            krappyReply = "THAT HIT THE SPOT, GOOD LOOKS!",
                            statusBanner = "${visit.profile.name}: +12 ENERGY & +10 MOOD",
                            feedBurst = true,
                        )
                    }
                }
            }

            NeighborChoice.TURN_AWAY -> {
                NeighborOutcome(
                    updatedSave = save,
                    neighborReply = "ALL GOOD—I'LL CATCH YOU ROUND THE CORNER LATER.",
                    krappyReply = "MAYBE LATER, NEED MY QUIET TIME.",
                    statusBanner = "${visit.profile.name} HEADED BACK TO THE BLOCK",
                )
            }
        }
    }

    fun resolveTimeout(save: KrappySave, visit: NeighborVisitState): NeighborOutcome {
        return NeighborOutcome(
            updatedSave = save,
            neighborReply = "GUESS HE'S OUT COLD—CATCH YA NEXT TIME!",
            krappyReply = "MUST'VE MISSED THE KNOCK...",
            statusBanner = "${visit.profile.name} LEFT THE STOOP",
        )
    }
}
