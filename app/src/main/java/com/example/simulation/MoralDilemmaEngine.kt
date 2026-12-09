package com.example.simulation

import com.example.model.KrappySave
import kotlin.random.Random

enum class MoralAlignment(val badge: String, val colorHex: String) {
    BENEVOLENT("[COMPASSIONATE SHIELD]", "#00E676"),
    RUTHLESS("[RUTHLESS SURVIVOR]", "#FF3D00"),
    HUSTLE("[STREET SMARTS]", "#FFD600"),
}

data class MoralChoice(
    val id: String,
    val alignment: MoralAlignment,
    val actionLabel: String,
    val consequencePreview: String,
    val deltaCoins: Long = 0L,
    val deltaKarma: Long = 0L,
    val deltaStreetCred: Long = 0L,
    val deltaHappiness: Double = 0.0,
    val deltaHunger: Double = 0.0,
    val deltaEnergy: Double = 0.0,
    val narrativeOutcome: String,
)

data class MoralDilemma(
    val id: String,
    val title: String,
    val locationLabel: String,
    val victimOrNpc: String,
    val loreDescription: String,
    val urgentQuestion: String,
    val choices: List<MoralChoice>,
)

data class MoralDilemmaState(
    val dilemmaSeq: Long,
    val dilemma: MoralDilemma,
    val triggeredAtMs: Long,
    val isResolved: Boolean = false,
    val selectedChoiceId: String? = null,
    val resolutionNarration: String? = null,
    val statusBanner: String? = null,
)

data class MoralDilemmaOutcome(
    val updatedSave: KrappySave,
    val krappyReaction: String,
    val statusBanner: String,
    val soundCue: String = "CONFIRM",
)

object MoralDilemmaEngine {

    val DILEMMAS: List<MoralDilemma> = listOf(
        MoralDilemma(
            id = "dilemma_breadline_purse",
            title = "THE STAIRWELL CLUTCH PURSE",
            locationLabel = "240 E 6TH • 2ND FLOOR STAIRS",
            victimOrNpc = "MS. HIGGINS (AGE 78)",
            loreDescription = "You trip over a leather clutch on the dirty steps. Inside is $45 cash and a vital asthma inhaler belonging to elderly Ms. Higgins in apt 2B. Your stomach is hollow and rent is steep, but without that inhaler she won't make it through the smog.",
            urgentQuestion = "What will you do with the purse while idle time is frozen?",
            choices = listOf(
                MoralChoice(
                    id = "purse_return_all",
                    alignment = MoralAlignment.BENEVOLENT,
                    actionLabel = "RETURN PURSE INTACT",
                    consequencePreview = "+25 Karma, +15 Mood, Fresh Cornbread (+25 Hunger)",
                    deltaCoins = 0L,
                    deltaKarma = 25L,
                    deltaStreetCred = 12L,
                    deltaHappiness = 15.0,
                    deltaHunger = 25.0,
                    deltaEnergy = 10.0,
                    narrativeOutcome = "Ms. Higgins cries tears of joy and hands you warm skillet cornbread. The building honors your integrity.",
                ),
                MoralChoice(
                    id = "purse_take_cash_return_meds",
                    alignment = MoralAlignment.HUSTLE,
                    actionLabel = "TAKE $45 CASH, SLIP MEDS UNDER DOOR",
                    consequencePreview = "+$45 Cash, -6 Karma, +5 Street Cred",
                    deltaCoins = 45L,
                    deltaKarma = -6L,
                    deltaStreetCred = 5L,
                    deltaHappiness = -4.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 0.0,
                    narrativeOutcome = "She gets her medicine, and you pocket $45. Your conscience tingles, but your pockets are full.",
                ),
                MoralChoice(
                    id = "purse_keep_all",
                    alignment = MoralAlignment.RUTHLESS,
                    actionLabel = "POCKET CASH & FENCE MEDS ($85)",
                    consequencePreview = "+$85 Total Cash, -30 Karma, -15 Mood",
                    deltaCoins = 85L,
                    deltaKarma = -30L,
                    deltaStreetCred = -10L,
                    deltaHappiness = -15.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 0.0,
                    narrativeOutcome = "Shady Rick buys the inhaler for $40. You're up $85, but heavy guilt haunts your stoop.",
                ),
            ),
        ),
        MoralDilemma(
            id = "dilemma_bodega_shoplifter",
            title = "THE BODEGA RUNAWAY",
            locationLabel = "6TH & SAN JULIAN • ALLEYWAY",
            victimOrNpc = "RUNAWAY KID (LEO)",
            loreDescription = "A 12-year-old runaway kid sprints past your stoop clutching two dented cans of baked beans. Behind him, the bodega owner is charging down the alley with an iron broomstick yelling for police.",
            urgentQuestion = "How do you handle the runaway sprinting straight toward you?",
            choices = listOf(
                MoralChoice(
                    id = "shoplifter_shield",
                    alignment = MoralAlignment.BENEVOLENT,
                    actionLabel = "SHIELD & MISDIRECT OWNER",
                    consequencePreview = "+30 Karma, +15 Cred, Kid gives Stash Energy (+30 Energy)",
                    deltaCoins = 0L,
                    deltaKarma = 30L,
                    deltaStreetCred = 15L,
                    deltaHappiness = 18.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 30.0,
                    narrativeOutcome = "You send the shopkeeper down Alameda. Leo pants in relief and tosses you an energy drink from his backpack.",
                ),
                MoralChoice(
                    id = "shoplifter_trip",
                    alignment = MoralAlignment.RUTHLESS,
                    actionLabel = "TRIP THE RUNAWAY FOR BOUNTY",
                    consequencePreview = "+$20 Bodega Bounty, -25 Karma, -15 Cred",
                    deltaCoins = 20L,
                    deltaKarma = -25L,
                    deltaStreetCred = -15L,
                    deltaHappiness = -10.0,
                    deltaHunger = 8.0,
                    deltaEnergy = 0.0,
                    narrativeOutcome = "The shopkeeper claps you on the back and hands you a $20 bill and a cold hot dog. Street kids now eye you with hostility.",
                ),
                MoralChoice(
                    id = "shoplifter_pay_owner",
                    alignment = MoralAlignment.HUSTLE,
                    actionLabel = "STEP IN & PAY $6 TO CLEAR TAB",
                    consequencePreview = "-$6 Cash, +35 Karma, +25 Cred, Shared Beans (+20 Hunger)",
                    deltaCoins = -6L,
                    deltaKarma = 35L,
                    deltaStreetCred = 25L,
                    deltaHappiness = 20.0,
                    deltaHunger = 20.0,
                    deltaEnergy = 10.0,
                    narrativeOutcome = "You toss the bodega owner $6 to settle the debt. Both the block and the owner respect you as a community peacekeeper.",
                ),
            ),
        ),
        MoralDilemma(
            id = "dilemma_corrupt_patrol",
            title = "CORRUPT PATROL SHAKEDOWN",
            locationLabel = "SIDEWALK CORNER • 240 E 6TH",
            victimOrNpc = "MRS. ALVAREZ (TAMALE VENDOR)",
            loreDescription = "Officer Vance has cornered Mrs. Alvarez by her steam cart, threatening to confiscate her livelihood unless she hands over $25 in 'street inspection fees'. You're sitting on the crate with your phone in hand.",
            urgentQuestion = "Do you step in or protect yourself?",
            choices = listOf(
                MoralChoice(
                    id = "patrol_stream_record",
                    alignment = MoralAlignment.BENEVOLENT,
                    actionLabel = "STREAM LIVE & CALL OUT SHAKEDOWN",
                    consequencePreview = "+40 Street Cred, +30 Karma, Tamale Feast (+35 Hunger)",
                    deltaCoins = 0L,
                    deltaKarma = 30L,
                    deltaStreetCred = 40L,
                    deltaHappiness = 20.0,
                    deltaHunger = 35.0,
                    deltaEnergy = -5.0,
                    narrativeOutcome = "Vance curses at your camera and retreats to his squad car. Mrs. Alvarez feeds you a massive tamale plate with endless salsa.",
                ),
                MoralChoice(
                    id = "patrol_take_hush_money",
                    alignment = MoralAlignment.RUTHLESS,
                    actionLabel = "ACCEPT $15 HUSH CUT FROM OFFICER",
                    consequencePreview = "+$15 Dirty Cash, -25 Karma, -15 Street Cred",
                    deltaCoins = 15L,
                    deltaKarma = -25L,
                    deltaStreetCred = -15L,
                    deltaHappiness = -12.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 0.0,
                    narrativeOutcome = "Vance slips you $15 to walk inside and keep quiet. The block vendors notice your silence with disgust.",
                ),
                MoralChoice(
                    id = "patrol_distract_horn",
                    alignment = MoralAlignment.HUSTLE,
                    actionLabel = "SET OFF CAR ALARM AS DISTRACTION",
                    consequencePreview = "+20 Karma, +15 Cred, Free Snack (+15 Hunger)",
                    deltaCoins = 0L,
                    deltaKarma = 20L,
                    deltaStreetCred = 15L,
                    deltaHappiness = 10.0,
                    deltaHunger = 15.0,
                    deltaEnergy = 5.0,
                    narrativeOutcome = "You slam a dumpster lid, triggering car alarms down 6th St. Vance scrambles to investigate while Mrs. Alvarez packs up safely.",
                ),
            ),
        ),
        MoralDilemma(
            id = "dilemma_freezing_veteran",
            title = "FREEZING STOOP VETERAN",
            locationLabel = "WINDOW RADIATOR VENT • OUTSIDE",
            victimOrNpc = "SARGE (STREET VETERAN)",
            loreDescription = "Cold winter rain is pouring over DTLA. Sarge is shivering against your brick window vent, visibly turning blue and delirious. Your apartment radiator is pumping heat, but building rules forbid hall guests.",
            urgentQuestion = "How do you respond to the hypothermic veteran outside your glass?",
            choices = listOf(
                MoralChoice(
                    id = "vet_hot_tea_and_blanket",
                    alignment = MoralAlignment.BENEVOLENT,
                    actionLabel = "GIVE SPARE BLANKET & HOT SOUP",
                    consequencePreview = "-$5 Supplies, +40 Karma, +20 Mood, Sarge Gifts Compass",
                    deltaCoins = -5L,
                    deltaKarma = 40L,
                    deltaStreetCred = 20L,
                    deltaHappiness = 20.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 12.0,
                    narrativeOutcome = "Sarge drinks the broth and warms up in your wool blanket. In return, he gives you a heavy brass trench compass (+Cred).",
                ),
                MoralChoice(
                    id = "vet_shove_vent_shut",
                    alignment = MoralAlignment.RUTHLESS,
                    actionLabel = "LOCK SHUTTERS TO KEEP WARMTH IN",
                    consequencePreview = "+15 Energy (Warmth Retained), -35 Karma, -16 Mood",
                    deltaCoins = 0L,
                    deltaKarma = -35L,
                    deltaStreetCred = -10L,
                    deltaHappiness = -16.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 15.0,
                    narrativeOutcome = "You pull the security shutters tight. Your apartment stays toasty, but his groans through the glass haunt your sleep.",
                ),
                MoralChoice(
                    id = "vet_call_community_shelter",
                    alignment = MoralAlignment.HUSTLE,
                    actionLabel = "CALL 6TH ST MUTUAL AID VAN",
                    consequencePreview = "+25 Karma, +10 Mood, Shelter Worker Tips $8",
                    deltaCoins = 8L,
                    deltaKarma = 25L,
                    deltaStreetCred = 15L,
                    deltaHappiness = 12.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 0.0,
                    narrativeOutcome = "A mutual aid outreach van arrives within 15 minutes with dry clothes and soup, thanking you with an $8 gas stipend.",
                ),
            ),
        ),
        MoralDilemma(
            id = "dilemma_dumpster_loot_box",
            title = "THE CHOPPED CASH STASH",
            locationLabel = "BEHIND DUMPSTER • 6TH ST ALLEY",
            victimOrNpc = "UNKNOWN GANG COURIER",
            loreDescription = "A shoebox wrapped in red duct tape was dropped behind the trash bin. Inside sits $90 in crisp twenties and an encrypted two-way beeper. High-speed LAPD sirens are echoing three blocks away.",
            urgentQuestion = "Do you take the heat or walk clean?",
            choices = listOf(
                MoralChoice(
                    id = "loot_take_cash",
                    alignment = MoralAlignment.RUTHLESS,
                    actionLabel = "POCKET THE $90 DIRTY CASH",
                    consequencePreview = "+$90 Cash, -20 Karma, +25 Street Heat",
                    deltaCoins = 90L,
                    deltaKarma = -20L,
                    deltaStreetCred = 20L,
                    deltaHappiness = -5.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 0.0,
                    narrativeOutcome = "You stuff the ninety bucks into your sock. You're rich for the week, but cruisers patrol your block for hours.",
                ),
                MoralChoice(
                    id = "loot_turn_to_bodega_fund",
                    alignment = MoralAlignment.BENEVOLENT,
                    actionLabel = "HAND TO BODEGA COMMUNITY BOX",
                    consequencePreview = "+45 Karma, +20 Street Cred, Free Pantry Box (+30 Hunger)",
                    deltaCoins = 0L,
                    deltaKarma = 45L,
                    deltaStreetCred = 20L,
                    deltaHappiness = 18.0,
                    deltaHunger = 30.0,
                    deltaEnergy = 10.0,
                    narrativeOutcome = "The bodega clerk deposits it into the block relief fund and packs you an entire grocery crate of noodles and juice.",
                ),
                MoralChoice(
                    id = "loot_leave_trap",
                    alignment = MoralAlignment.HUSTLE,
                    actionLabel = "LEAVE IT UNTOUCHED (AVOID BAIT)",
                    consequencePreview = "+15 Karma, +15 Street Smarts (+12 Mood)",
                    deltaCoins = 0L,
                    deltaKarma = 15L,
                    deltaStreetCred = 10L,
                    deltaHappiness = 12.0,
                    deltaHunger = 0.0,
                    deltaEnergy = 5.0,
                    narrativeOutcome = "Within two minutes undercover sedans screech around the corner. Your street instincts kept you out of county jail.",
                ),
            ),
        ),
    )

    fun createDilemma(
        dilemmaSeq: Long,
        random: Random = Random.Default,
    ): MoralDilemmaState {
        val dilemma = DILEMMAS[random.nextInt(DILEMMAS.size)]
        return MoralDilemmaState(
            dilemmaSeq = dilemmaSeq,
            dilemma = dilemma,
            triggeredAtMs = System.currentTimeMillis(),
            isResolved = false,
        )
    }

    fun resolveChoice(
        save: KrappySave,
        state: MoralDilemmaState,
        choiceId: String,
    ): MoralDilemmaOutcome {
        val choice = state.dilemma.choices.firstOrNull { it.id == choiceId }
            ?: state.dilemma.choices.first()

        val nextCoins = (save.coins + choice.deltaCoins).coerceAtLeast(0L)
        val nextMood = (save.happiness + choice.deltaHappiness).coerceIn(0.0, 100.0)
        val nextHunger = (save.hunger + choice.deltaHunger).coerceIn(0.0, 100.0)
        val nextEnergy = (save.energy + choice.deltaEnergy).coerceIn(0.0, 100.0)
        val nextCred = (save.streetCred + choice.deltaStreetCred).coerceAtLeast(0L)

        val updatedSave = KarmaEngine.applyKarmaEvent(
            save = save.copy(
                coins = nextCoins,
                happiness = nextMood,
                hunger = nextHunger,
                energy = nextEnergy,
                streetCred = nextCred,
            ),
            delta = choice.deltaKarma,
            reason = "Dilemma: ${state.dilemma.title}",
        )

        val banner = when {
            choice.deltaCoins > 0L -> "DILEMMA RESOLVED: +$${choice.deltaCoins} CASH & ${if (choice.deltaKarma >= 0) "+${choice.deltaKarma}" else "${choice.deltaKarma}"} KARMA"
            choice.deltaCoins < 0L -> "DILEMMA RESOLVED: -$${-choice.deltaCoins} SPENT & +${choice.deltaKarma} KARMA"
            else -> "DILEMMA RESOLVED: +${choice.deltaKarma} KARMA & +${choice.deltaStreetCred} CRED"
        }

        val reaction = when (choice.alignment) {
            MoralAlignment.BENEVOLENT -> "STREET RESPECT: DID THE RIGHT THING ON 6TH ST."
            MoralAlignment.RUTHLESS -> "STREET SURVIVOR: POCKETS FULL, CONSCIENCE COLD."
            MoralAlignment.HUSTLE -> "STREET SMARTS: PLAYED IT SHREWD AND WALKED CLEAN."
        }

        val sfx = when (choice.alignment) {
            MoralAlignment.BENEVOLENT -> "TRASH_CHIME"
            MoralAlignment.RUTHLESS -> "COIN_CATCH"
            MoralAlignment.HUSTLE -> "CONFIRM"
        }

        return MoralDilemmaOutcome(
            updatedSave = updatedSave,
            krappyReaction = reaction,
            statusBanner = banner,
            soundCue = sfx,
        )
    }
}
