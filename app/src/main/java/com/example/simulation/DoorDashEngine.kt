package com.example.simulation

import com.example.model.KrappySave
import com.example.model.MissionType
import kotlin.random.Random

data class DoorDashFood(
    val id: String,
    val name: String,
    val restaurant: String,
    val price: Long,
    val hungerBonus: Double,
    val moodBonus: Double,
    val energyBonus: Double,
    val bagAccentHex: String,
)

data class DoorDashVisitState(
    val deliveryId: Long,
    val dasherName: String,
    val food: DoorDashFood,
    val didKrappyOrder: Boolean,
    val dasherLine: String,
    val secondsRemaining: Int,
    val doorOpened: Boolean = false,
    val resolved: Boolean = false,
)

data class DoorDashOutcome(
    val updatedSave: KrappySave,
    val dasherReply: String,
    val krappyReply: String,
    val statusBanner: String,
    val purchased: Boolean,
)

object DoorDashEngine {

    val MENU: List<DoorDashFood> = listOf(
        DoorDashFood(
            id = "dash_chopped_cheese",
            name = "Chopped Cheese & Fries",
            restaurant = "Grand Central Deli",
            price = 12L,
            hungerBonus = 34.0,
            moodBonus = 10.0,
            energyBonus = 8.0,
            bagAccentHex = "#FF3008",
        ),
        DoorDashFood(
            id = "dash_taco_box",
            name = "2AM Street Taco Box",
            restaurant = "Alameda Taco Truck",
            price = 14L,
            hungerBonus = 38.0,
            moodBonus = 12.0,
            energyBonus = 6.0,
            bagAccentHex = "#FF6D00",
        ),
        DoorDashFood(
            id = "dash_wing_combo",
            name = "Spicy Wing Combo",
            restaurant = "6th St Wings",
            price = 16L,
            hungerBonus = 42.0,
            moodBonus = 14.0,
            energyBonus = 10.0,
            bagAccentHex = "#D50000",
        ),
        DoorDashFood(
            id = "dash_pizza_trio",
            name = "Pepperoni Slice Trio",
            restaurant = "Broadway Slice Spot",
            price = 9L,
            hungerBonus = 26.0,
            moodBonus = 8.0,
            energyBonus = 5.0,
            bagAccentHex = "#E53935",
        ),
        DoorDashFood(
            id = "dash_ramen_bowl",
            name = "Loaded Ramen Bowl",
            restaurant = "Little Tokyo Noodle",
            price = 15L,
            hungerBonus = 36.0,
            moodBonus = 11.0,
            energyBonus = 12.0,
            bagAccentHex = "#FB8C00",
        ),
        DoorDashFood(
            id = "dash_smash_burger",
            name = "Double Smash Burger",
            restaurant = "San Julian Grill",
            price = 13L,
            hungerBonus = 32.0,
            moodBonus = 10.0,
            energyBonus = 9.0,
            bagAccentHex = "#F4511E",
        ),
    )

    private val DASHER_NAMES = listOf(
        "SMASHER RICO",
        "SMASHER TINA",
        "SMASHER MARCUS",
        "SMASHER ZOE",
    )

    fun createDelivery(
        deliveryId: Long,
        didKrappyOrder: Boolean = false,
        random: Random = Random.Default,
    ): DoorDashVisitState {
        val dasher = DASHER_NAMES[random.nextInt(DASHER_NAMES.size)]
        val food = MENU[random.nextInt(MENU.size)]
        val line = if (didKrappyOrder) {
            "DOOR SMASH! GOT YOUR ${food.name.uppercase()} FROM ${food.restaurant.uppercase()}."
        } else {
            "WRONG APT AT 240 E 6TH? GOT ${food.name.uppercase()} FOR $${food.price} IF YOU WANT IT!"
        }
        return DoorDashVisitState(
            deliveryId = deliveryId,
            dasherName = dasher,
            food = food,
            didKrappyOrder = didKrappyOrder,
            dasherLine = line,
            secondsRemaining = 20,
        )
    }

    fun resolvePurchase(
        save: KrappySave,
        visit: DoorDashVisitState,
    ): DoorDashOutcome? {
        val food = visit.food
        val cost = if (visit.didKrappyOrder) 0L else food.price
        if (save.coins < cost) return null

        val fedSave = save.copy(
            coins = (save.coins - cost).coerceAtLeast(0L),
            hunger = (save.hunger + food.hungerBonus).coerceIn(0.0, 100.0),
            happiness = (save.happiness + food.moodBonus).coerceIn(0.0, 100.0),
            energy = (save.energy + food.energyBonus).coerceIn(0.0, 100.0),
        )
        val withMission = DailyMissionEngine.advanceProgress(fedSave, MissionType.FEED_TIMES, 1L)
        val withKarma = KarmaEngine.applyKarmaEvent(
            save = withMission,
            delta = if (visit.didKrappyOrder) +1L else +2L,
            reason = "Tipped Door Smasher",
        )
        return DoorDashOutcome(
            updatedSave = withKarma,
            dasherReply = "ENJOY THE ${food.name.uppercase()}! STAY SAFE ON 6TH.",
            krappyReply = "YO ${food.name.uppercase()} HITS RIGHT NOW!",
            statusBanner = "DOOR SMASH: +${food.hungerBonus.toInt()} HUNGER (-$$cost, +2 KARMA)",
            purchased = true,
        )
    }

    fun resolveDeny(
        save: KrappySave,
        visit: DoorDashVisitState,
    ): DoorDashOutcome {
        val withKarma = KarmaEngine.applyKarmaEvent(
            save = save,
            delta = +1L,
            reason = "Honest Smasher handoff",
        )
        return DoorDashOutcome(
            updatedSave = withKarma,
            dasherReply = "ALL GOOD! CHECKING NEXT DOOR DOWN 6TH ST HALL.",
            krappyReply = "NAH, DIDN'T ORDER ${visit.food.name.uppercase()}.",
            statusBanner = "DENIED DOOR SMASH ORDER (+1 KARMA)",
            purchased = false,
        )
    }

    fun resolveTimeout(save: KrappySave): DoorDashOutcome {
        return DoorDashOutcome(
            updatedSave = save,
            dasherReply = "NO ANSWER—HEADIN' TO THE NEXT FLOOR!",
            krappyReply = "WAIT—WAS THAT DOOR SMASH AT MY DOOR?",
            statusBanner = "DOOR SMASH LEFT AT THE HALLWAY",
            purchased = false,
        )
    }
}
