package com.example.simulation

import com.example.model.KrappySave
import kotlin.random.Random

enum class ScavengeItemCategory(val label: String) {
    FOOD("FOOD & WATER"),
    HYGIENE("HYGIENE & MEDS"),
    ENERGY("ENERGY & MORALE"),
    REPAIR("HARDWARE REPAIR"),
    VALUABLE("PAWN & SALVAGE"),
    BATTERY("SCANNER POWER"),
    BROKEN_JUNK("BROKEN JUNK & SALVAGE"),
}

data class ScavengedItem(
    val id: String,
    val name: String,
    val category: ScavengeItemCategory,
    val description: String,
    val coinValue: Int = 0,
    val karmaValue: Int = 0,
    val hungerBonus: Double = 0.0,
    val hygieneBonus: Double = 0.0,
    val energyBonus: Double = 0.0,
    val happinessBonus: Double = 0.0,
    val furnitureRepairBonus: Double = 0.0,
    val scannerBatteryBonus: Double = 0.0,
    val rarityColorHex: String = "#FFD54F",
)

enum class ScavengeLocationId(
    val title: String,
    val areaCode: String,
    val subtitle: String,
    val description: String,
    val hazardDescription: String,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val alertRiseRate: Float,
) {
    SIXTH_ST_ALLEY(
        title = "E 6th St Dumpster Run",
        areaCode = "SAN JULIAN & 6TH",
        subtitle = "Alleyway Commercial Dumpsters",
        description = "Behind corner bodegas and loading docks off 240 E 6th St. Large commercial dumpsters filled with discarded junk, snacks, and salvage.",
        hazardDescription = "30-second rapid search! Hit as many dumpsters as you can before the time expires.",
        primaryColorHex = "#E57373",
        secondaryColorHex = "#2B1D1D",
        alertRiseRate = 0.06f,
    ),
    LA_VIADUCT_YARD(
        title = "6th St Viaduct Scrapyard",
        areaCode = "E 6TH BRIDGE",
        subtitle = "Concrete Arches & Industrial Salvage",
        description = "Salvage piles and tool crates under the 6th Street Bridge. Prime hardware for repairing broken doors, windows, and furniture.",
        hazardDescription = "Moderate risk. Sharp scrap metal, concrete debris, and passing LAPD patrols.",
        primaryColorHex = "#FFB74D",
        secondaryColorHex = "#2B2418",
        alertRiseRate = 0.09f,
    ),
    ALAMEDA_RAILYARD(
        title = "Alameda Rail Yard & Siding",
        areaCode = "7TH & ALAMEDA",
        subtitle = "Active DTLA Freight Rail & Ballast",
        description = "Gravel tracks, boxcars, and abandoned freight crates. Rich in energy rations, copper coils, and electronics.",
        hazardDescription = "High risk! Active rail spotlights and LAPD Metro sweeps. Fast alert rise.",
        primaryColorHex = "#81D4FA",
        secondaryColorHex = "#18262E",
        alertRiseRate = 0.14f,
    ),
    LA_RIVER_WASH(
        title = "LA River Concrete Wash",
        areaCode = "ARTS DIST BANK",
        subtitle = "Storm Channel & Drift Debris",
        description = "Concrete channel flotsam near the Arts District. Emergency water jugs and high-value storm wash-ups.",
        hazardDescription = "Variable risk. Slick concrete banks, basin smog, and LAPD chopper sweeps.",
        primaryColorHex = "#80CBC4",
        secondaryColorHex = "#162826",
        alertRiseRate = 0.10f,
    );
}

data class ScavengeSpot(
    val id: String,
    val name: String,
    val xNorm: Float, // 0.05 to 0.95 across location width
    val iconTag: String,
    val searchTimeSec: Float = 1.0f,
    val isSearched: Boolean = false,
    val noiseLevel: Float = 0.12f,
    val lootItem: ScavengedItem? = null,
)

data class ScavengeRunState(
    val location: ScavengeLocationId = ScavengeLocationId.SIXTH_ST_ALLEY,
    val playerXNorm: Float = 0.15f,
    val alertLevel: Float = 0.0f, // 0.0 to 1.0 (1.0 = patrol sweep triggered)
    val isSearching: Boolean = false,
    val searchSpotId: String? = null,
    val searchProgress: Float = 0.0f,
    val spots: List<ScavengeSpot> = emptyList(),
    val collectedItems: List<ScavengedItem> = emptyList(),
    val totalCoinsFound: Int = 0,
    val isPatrolAlertActive: Boolean = false,
    val patrolCountdownSec: Int = 0,
    val isRunFinished: Boolean = false,
    val lastDiscoveredItem: ScavengedItem? = null,
    val notificationBanner: String = "SEARCH DUMPSTERS • 30S CLOCK TICKING!",
    val timeLeftSec: Float = 30f,
    val totalTimeLimitSec: Float = 30f,
    val dumpstersSearchedCount: Int = 0,
)

object ScavengerEngine {

    val ITEM_CANNED_BEANS = ScavengedItem(
        id = "scav_canned_beans",
        name = "Canned Baked Beans",
        category = ScavengeItemCategory.FOOD,
        description = "Sealed can found in a grocery crate. Still good! Restores hunger & morale.",
        coinValue = 8,
        hungerBonus = 35.0,
        energyBonus = 12.0,
        happinessBonus = 8.0,
        rarityColorHex = "#81C784",
    )

    val ITEM_BODEGA_POBOY = ScavengedItem(
        id = "scav_bodega_poboy",
        name = "Wrapped DTLA Burrito",
        category = ScavengeItemCategory.FOOD,
        description = "Steaming foil-wrapped carne asada burrito from San Julian St. A feast!",
        coinValue = 12,
        hungerBonus = 45.0,
        energyBonus = 18.0,
        happinessBonus = 15.0,
        rarityColorHex = "#66BB6A",
    )

    val ITEM_BOTTLED_WATER = ScavengedItem(
        id = "scav_bottled_water",
        name = "Purified Spring Water",
        category = ScavengeItemCategory.FOOD,
        description = "Clean gallon jug found near an Arts District pallet. Essential hydration.",
        coinValue = 6,
        hungerBonus = 15.0,
        energyBonus = 15.0,
        hygieneBonus = 10.0,
        rarityColorHex = "#4DD0E1",
    )

    val ITEM_CARBOLIC_SOAP = ScavengedItem(
        id = "scav_carbolic_soap",
        name = "Carbolic Bar Soap",
        category = ScavengeItemCategory.HYGIENE,
        description = "Unopened bar of heavy-duty scrubbing soap. Cuts through alley grime.",
        coinValue = 8,
        hygieneBonus = 40.0,
        happinessBonus = 10.0,
        rarityColorHex = "#90CAF9",
    )

    val ITEM_ANTISEPTIC_WIPES = ScavengedItem(
        id = "scav_antiseptic_wipes",
        name = "Antiseptic Wet Wipes",
        category = ScavengeItemCategory.HYGIENE,
        description = "Packet of hospital disinfectant wipes from a first-aid crate.",
        coinValue = 10,
        hygieneBonus = 30.0,
        happinessBonus = 6.0,
        rarityColorHex = "#64B5F6",
    )

    val ITEM_ENERGY_SHOT = ScavengedItem(
        id = "scav_energy_shot",
        name = "6th St 6-Hour Energy",
        category = ScavengeItemCategory.ENERGY,
        description = "Sealed caffeine booster shot. Shakes off exhaustion immediately.",
        coinValue = 10,
        energyBonus = 35.0,
        happinessBonus = 12.0,
        rarityColorHex = "#FFD54F",
    )

    val ITEM_CSX_THERMOS = ScavengedItem(
        id = "scav_csx_thermos",
        name = "Metro Rail Black Coffee",
        category = ScavengeItemCategory.ENERGY,
        description = "Insulated thermos left behind in an Alameda yard shack. Strong brew.",
        coinValue = 8,
        energyBonus = 28.0,
        happinessBonus = 10.0,
        rarityColorHex = "#FFCA28",
    )

    val ITEM_DUCT_TAPE_WIRE = ScavengedItem(
        id = "scav_duct_tape_wire",
        name = "Heavy Duct Tape & Bailing Wire",
        category = ScavengeItemCategory.REPAIR,
        description = "Industrial roll and galvanized wire. Perfect for patching worn furniture!",
        coinValue = 15,
        furnitureRepairBonus = 35.0,
        happinessBonus = 8.0,
        rarityColorHex = "#FFB74D",
    )

    val ITEM_TOOL_WRENCH = ScavengedItem(
        id = "scav_tool_wrench",
        name = "Scrapyard Adjustable Wrench",
        category = ScavengeItemCategory.REPAIR,
        description = "Solid steel 10-inch wrench. Tightens creaky furniture and fixes bolts.",
        coinValue = 22,
        furnitureRepairBonus = 50.0,
        happinessBonus = 12.0,
        rarityColorHex = "#FFA726",
    )

    val ITEM_HEAVY_D_BATTERY = ScavengedItem(
        id = "scav_heavy_d_battery",
        name = "High-Capacity D-Cell Battery",
        category = ScavengeItemCategory.BATTERY,
        description = "Fresh industrial cell. Completely recharges Krappy's Police Scanner!",
        coinValue = 18,
        scannerBatteryBonus = 100.0,
        happinessBonus = 10.0,
        rarityColorHex = "#CE93D8",
    )

    val ITEM_COPPER_WIRE_ROLL = ScavengedItem(
        id = "scav_copper_wire_roll",
        name = "Bright Copper Wire Coil",
        category = ScavengeItemCategory.VALUABLE,
        description = "Clean scrap copper stripped from an industrial reel. High pawn payout!",
        coinValue = 35,
        karmaValue = 4,
        happinessBonus = 15.0,
        rarityColorHex = "#FF8A65",
    )

    val ITEM_VINTAGE_WATCH = ScavengedItem(
        id = "scav_vintage_watch",
        name = "Gold-Plated Vintage Watch",
        category = ScavengeItemCategory.VALUABLE,
        description = "Scratched vintage timepiece found in a discarded drawer. Major cash value!",
        coinValue = 55,
        karmaValue = 8,
        happinessBonus = 25.0,
        rarityColorHex = "#FFD700",
    )

    val ITEM_TRANSISTOR_RADIO = ScavengedItem(
        id = "scav_transistor_radio",
        name = "Old AM/FM Transistor Radio",
        category = ScavengeItemCategory.VALUABLE,
        description = "Dusty pocket radio with antenna intact. Plays local LA street tunes.",
        coinValue = 25,
        karmaValue = 5,
        happinessBonus = 20.0,
        rarityColorHex = "#BA68C8",
    )

    val ITEM_COIN_STASH = ScavengedItem(
        id = "scav_coin_stash",
        name = "Loose Quarters & Dollar Bills",
        category = ScavengeItemCategory.VALUABLE,
        description = "Handful of change dropped near a vending machine or under pallets.",
        coinValue = 20,
        karmaValue = 2,
        happinessBonus = 10.0,
        rarityColorHex = "#FFF59D",
    )

    val ITEM_BROKEN_TOASTER = ScavengedItem(
        id = "scav_broken_toaster",
        name = "Burned Chrome Toaster",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Heating elements fried and cord frayed. Scrap dealer pays for the chrome chassis.",
        coinValue = 5,
        happinessBonus = 3.0,
        rarityColorHex = "#94A3B8",
    )

    val ITEM_SMASHED_CLOCK = ScavengedItem(
        id = "scav_smashed_clock",
        name = "Smashed Bell Alarm Clock",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Cracked glass face and loose brass gears. Pawn shop buys it for brass parts.",
        coinValue = 4,
        happinessBonus = 2.0,
        rarityColorHex = "#A1A1AA",
    )

    val ITEM_TORN_SNEAKER = ScavengedItem(
        id = "scav_torn_sneaker",
        name = "Single Torn High-Top",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Worn sole and shredded heel. Downtown flea cobbler buys old kicks for patches.",
        coinValue = 3,
        happinessBonus = 2.0,
        rarityColorHex = "#78716C",
    )

    val ITEM_BENT_FORK = ScavengedItem(
        id = "scav_bent_fork",
        name = "Bent Antique Silver Fork",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Tines twisted like corkscrews. Antique shop pays for scrap silverplate.",
        coinValue = 6,
        happinessBonus = 4.0,
        rarityColorHex = "#CBD5E1",
    )

    val ITEM_DEAD_REMOTE = ScavengedItem(
        id = "scav_dead_remote",
        name = "Battered TV Remote",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Missing battery cover and gummy buttons. Electronic scrap recycler will take it.",
        coinValue = 3,
        happinessBonus = 2.0,
        rarityColorHex = "#64748B",
    )

    val ITEM_CRUSHED_CAN = ScavengedItem(
        id = "scav_crushed_can",
        name = "Crushed Vintage Soda Can",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Vintage 90s DTLA cherry tin can. Metal recycling pays instantly.",
        coinValue = 2,
        happinessBonus = 2.0,
        rarityColorHex = "#F87171",
    )

    val ITEM_CRACKED_VINYL = ScavengedItem(
        id = "scav_cracked_vinyl",
        name = "Cracked 80s Synth Vinyl",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Deep crack through the center label. Flea market vinyl crafter buys for art.",
        coinValue = 5,
        happinessBonus = 4.0,
        rarityColorHex = "#C084FC",
    )

    val ITEM_DAMAGED_COMIC = ScavengedItem(
        id = "scav_damaged_comic",
        name = "Water-Damaged Comic Book",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Swollen warped pages from a rain puddle. Vintage junk collector will buy it.",
        coinValue = 6,
        happinessBonus = 5.0,
        rarityColorHex = "#FBBF24",
    )

    val ITEM_RUSTY_SCREWDRIVER = ScavengedItem(
        id = "scav_rusty_screwdriver",
        name = "Stripped Rusty Screwdriver",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Rounded flathead tip covered in rust. Hardware bin scrap.",
        coinValue = 3,
        happinessBonus = 2.0,
        rarityColorHex = "#D97706",
    )

    val ITEM_SPILLED_CASSETTE = ScavengedItem(
        id = "scav_spilled_cassette",
        name = "Spilled Cassette Ribbon",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Black magnetic tape unspooled and tangled. Noise music artist buys for tape loops.",
        coinValue = 3,
        happinessBonus = 2.0,
        rarityColorHex = "#475569",
    )

    val ITEM_BURNT_CANDLE = ScavengedItem(
        id = "scav_burnt_candle",
        name = "Half-Burnt Scented Candle",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Smells like synthetic cinnamon and soot. Wax melters pay small change.",
        coinValue = 2,
        happinessBonus = 2.0,
        rarityColorHex = "#F472B6",
    )

    val ITEM_SCRATCHED_CD = ScavengedItem(
        id = "scav_scratched_cd",
        name = "Scratched Mixtape CD",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Unplayable mirror scratches. Holographic craft scrap.",
        coinValue = 2,
        happinessBonus = 2.0,
        rarityColorHex = "#38BDF8",
    )

    val ITEM_STRIPPED_GEAR = ScavengedItem(
        id = "scav_stripped_gear",
        name = "Stripped Heavy Steel Cog",
        category = ScavengeItemCategory.BROKEN_JUNK,
        description = "Heavy machine gear with broken teeth. Solid steel weight for scrap cash.",
        coinValue = 7,
        happinessBonus = 4.0,
        rarityColorHex = "#9CA3AF",
    )

    val BROKEN_JUNK_POOL = listOf(
        ITEM_BROKEN_TOASTER,
        ITEM_SMASHED_CLOCK,
        ITEM_TORN_SNEAKER,
        ITEM_BENT_FORK,
        ITEM_DEAD_REMOTE,
        ITEM_CRUSHED_CAN,
        ITEM_CRACKED_VINYL,
        ITEM_DAMAGED_COMIC,
        ITEM_RUSTY_SCREWDRIVER,
        ITEM_SPILLED_CASSETTE,
        ITEM_BURNT_CANDLE,
        ITEM_SCRATCHED_CD,
        ITEM_STRIPPED_GEAR,
    )

    fun createInitialRun(
        location: ScavengeLocationId,
        random: Random = Random.Default,
    ): ScavengeRunState {
        val spots = generateSpotsForLocation(location, random)
        return ScavengeRunState(
            location = location,
            playerXNorm = 0.12f,
            alertLevel = 0.0f,
            isSearching = false,
            searchSpotId = null,
            searchProgress = 0.0f,
            spots = spots,
            collectedItems = emptyList(),
            totalCoinsFound = 0,
            isPatrolAlertActive = false,
            patrolCountdownSec = 0,
            isRunFinished = false,
            lastDiscoveredItem = null,
            notificationBanner = "SEARCH DUMPSTERS • 30S TIME LIMIT!",
            timeLeftSec = 30f,
            totalTimeLimitSec = 30f,
            dumpstersSearchedCount = 0,
        )
    }

    fun generateSpotsForLocation(
        location: ScavengeLocationId,
        random: Random = Random.Default,
    ): List<ScavengeSpot> {
        return when (location) {
            ScavengeLocationId.SIXTH_ST_ALLEY -> listOf(
                ScavengeSpot(
                    id = "spot_dumpster_green",
                    name = "Green Commercial 4-Yard Dumpster",
                    xNorm = 0.16f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.95f,
                    lootItem = listOf(ITEM_BROKEN_TOASTER, ITEM_CANNED_BEANS, ITEM_CRUSHED_CAN, ITEM_DAMAGED_COMIC).random(random),
                    noiseLevel = 0.08f,
                ),
                ScavengeSpot(
                    id = "spot_dumpster_blue",
                    name = "Blue Alley Recycling Dumpster",
                    xNorm = 0.34f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.0f,
                    lootItem = listOf(ITEM_BENT_FORK, ITEM_CARBOLIC_SOAP, ITEM_CRACKED_VINYL, ITEM_DEAD_REMOTE).random(random),
                    noiseLevel = 0.07f,
                ),
                ScavengeSpot(
                    id = "spot_dumpster_rusty",
                    name = "Weathered Rusty Alley Bin",
                    xNorm = 0.52f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.9f,
                    lootItem = listOf(ITEM_SMASHED_CLOCK, ITEM_COIN_STASH, ITEM_RUSTY_SCREWDRIVER, ITEM_TORN_SNEAKER).random(random),
                    noiseLevel = 0.11f,
                ),
                ScavengeSpot(
                    id = "spot_dumpster_yellow",
                    name = "Skid Row Industrial Dumpster",
                    xNorm = 0.70f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.05f,
                    lootItem = listOf(ITEM_SPILLED_CASSETTE, ITEM_BODEGA_POBOY, ITEM_BURNT_CANDLE, ITEM_STRIPPED_GEAR).random(random),
                    noiseLevel = 0.09f,
                ),
                ScavengeSpot(
                    id = "spot_dumpster_rolloff",
                    name = "Heavy Steel Roll-Off Dumpster",
                    xNorm = 0.88f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.1f,
                    lootItem = listOf(ITEM_SCRATCHED_CD, ITEM_VINTAGE_WATCH, ITEM_BROKEN_TOASTER, ITEM_STRIPPED_GEAR).random(random),
                    noiseLevel = 0.12f,
                ),
            )
            ScavengeLocationId.LA_VIADUCT_YARD -> listOf(
                ScavengeSpot(
                    id = "spot_skiff_hull",
                    name = "Viaduct Scrap Steel Dumpster",
                    xNorm = 0.16f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.95f,
                    lootItem = listOf(ITEM_DUCT_TAPE_WIRE, ITEM_STRIPPED_GEAR, ITEM_RUSTY_SCREWDRIVER).random(random),
                    noiseLevel = 0.10f,
                ),
                ScavengeSpot(
                    id = "spot_metal_drum",
                    name = "Industrial Roll-Off Dumpster",
                    xNorm = 0.34f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.0f,
                    lootItem = listOf(ITEM_TOOL_WRENCH, ITEM_BROKEN_TOASTER, ITEM_SMASHED_CLOCK).random(random),
                    noiseLevel = 0.14f,
                ),
                ScavengeSpot(
                    id = "spot_wire_pile",
                    name = "Bridge Salvage Dumpster",
                    xNorm = 0.52f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.95f,
                    lootItem = listOf(ITEM_COPPER_WIRE_ROLL, ITEM_BENT_FORK, ITEM_CRUSHED_CAN).random(random),
                    noiseLevel = 0.12f,
                ),
                ScavengeSpot(
                    id = "spot_cooler_bayou",
                    name = "Crew Contractor Dumpster",
                    xNorm = 0.70f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.9f,
                    lootItem = listOf(ITEM_BOTTLED_WATER, ITEM_DEAD_REMOTE, ITEM_TORN_SNEAKER).random(random),
                    noiseLevel = 0.07f,
                ),
                ScavengeSpot(
                    id = "spot_tool_shed",
                    name = "Weathered Steel Dumpster",
                    xNorm = 0.88f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.05f,
                    lootItem = listOf(ITEM_HEAVY_D_BATTERY, ITEM_STRIPPED_GEAR, ITEM_DAMAGED_COMIC).random(random),
                    noiseLevel = 0.15f,
                ),
            )
            ScavengeLocationId.ALAMEDA_RAILYARD -> listOf(
                ScavengeSpot(
                    id = "spot_boxcar_door",
                    name = "Alameda Freight Dumpster",
                    xNorm = 0.16f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.0f,
                    lootItem = listOf(ITEM_CSX_THERMOS, ITEM_BROKEN_TOASTER, ITEM_SPILLED_CASSETTE).random(random),
                    noiseLevel = 0.16f,
                ),
                ScavengeSpot(
                    id = "spot_signal_box",
                    name = "Rail Siding Scrap Dumpster",
                    xNorm = 0.34f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.95f,
                    lootItem = listOf(ITEM_COPPER_WIRE_ROLL, ITEM_DEAD_REMOTE, ITEM_SMASHED_CLOCK).random(random),
                    noiseLevel = 0.14f,
                ),
                ScavengeSpot(
                    id = "spot_gravel_tote",
                    name = "Ballast Yard Dumpster",
                    xNorm = 0.52f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.0f,
                    lootItem = listOf(ITEM_TOOL_WRENCH, ITEM_RUSTY_SCREWDRIVER, ITEM_SCRATCHED_CD).random(random),
                    noiseLevel = 0.18f,
                ),
                ScavengeSpot(
                    id = "spot_glovebox_rr",
                    name = "Depot Loading Dumpster",
                    xNorm = 0.70f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.9f,
                    lootItem = listOf(ITEM_ENERGY_SHOT, ITEM_CRACKED_VINYL, ITEM_BURNT_CANDLE).random(random),
                    noiseLevel = 0.12f,
                ),
                ScavengeSpot(
                    id = "spot_pallet_freight",
                    name = "Heavy Freight Roll-Off",
                    xNorm = 0.88f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.1f,
                    lootItem = listOf(ITEM_TRANSISTOR_RADIO, ITEM_STRIPPED_GEAR, ITEM_BENT_FORK).random(random),
                    noiseLevel = 0.15f,
                ),
            )
            ScavengeLocationId.LA_RIVER_WASH -> listOf(
                ScavengeSpot(
                    id = "spot_driftwood_pile",
                    name = "Channel Curb Dumpster",
                    xNorm = 0.16f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.9f,
                    lootItem = listOf(ITEM_BOTTLED_WATER, ITEM_TORN_SNEAKER, ITEM_CRUSHED_CAN).random(random),
                    noiseLevel = 0.08f,
                ),
                ScavengeSpot(
                    id = "spot_bait_cooler",
                    name = "Arts District Blue Dumpster",
                    xNorm = 0.34f,
                    iconTag = "dumpster",
                    searchTimeSec = 0.95f,
                    lootItem = listOf(ITEM_ANTISEPTIC_WIPES, ITEM_CRACKED_VINYL, ITEM_DAMAGED_COMIC).random(random),
                    noiseLevel = 0.09f,
                ),
                ScavengeSpot(
                    id = "spot_plastic_tote",
                    name = "Storm Drain Alley Dumpster",
                    xNorm = 0.52f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.0f,
                    lootItem = listOf(ITEM_CANNED_BEANS, ITEM_SPILLED_CASSETTE, ITEM_BURNT_CANDLE).random(random),
                    noiseLevel = 0.10f,
                ),
                ScavengeSpot(
                    id = "spot_battery_box",
                    name = "Bridge Utility Dumpster",
                    xNorm = 0.70f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.0f,
                    lootItem = listOf(ITEM_HEAVY_D_BATTERY, ITEM_SMASHED_CLOCK, ITEM_SCRATCHED_CD).random(random),
                    noiseLevel = 0.14f,
                ),
                ScavengeSpot(
                    id = "spot_storm_washup",
                    name = "River Bank Roll-Off Bin",
                    xNorm = 0.88f,
                    iconTag = "dumpster",
                    searchTimeSec = 1.05f,
                    lootItem = listOf(ITEM_VINTAGE_WATCH, ITEM_BENT_FORK, ITEM_BROKEN_TOASTER).random(random),
                    noiseLevel = 0.11f,
                ),
            )
        }
    }

    fun startSearching(state: ScavengeRunState, spotId: String): ScavengeRunState {
        if (state.isSearching || state.isRunFinished || state.isPatrolAlertActive) return state
        val spot = state.spots.firstOrNull { it.id == spotId } ?: return state
        if (spot.isSearched) return state
        return state.copy(
            isSearching = true,
            searchSpotId = spotId,
            searchProgress = 0.0f,
            notificationBanner = "RUMMAGING THROUGH ${spot.name.uppercase()}...",
        )
    }

    fun cancelSearching(state: ScavengeRunState): ScavengeRunState {
        if (!state.isSearching) return state
        return state.copy(
            isSearching = false,
            searchSpotId = null,
            searchProgress = 0.0f,
            notificationBanner = "SEARCH CANCELLED • STAY ALERT!",
        )
    }

    /**
     * Ticks the scavenging simulation: advances the 30s timer, advances search progress,
     * builds alert level if searching, awards discovered loot, respawns fresh waves if cleared
     * before time expires, and manages patrol sweep alerts.
     */
    fun tickRun(
        state: ScavengeRunState,
        dtSec: Float,
        random: Random = Random.Default,
    ): ScavengeRunState {
        if (state.isRunFinished) return state

        val nextTimeLeft = (state.timeLeftSec - dtSec).coerceAtLeast(0f)
        if (nextTimeLeft <= 0f) {
            return state.copy(
                timeLeftSec = 0f,
                isSearching = false,
                searchSpotId = null,
                searchProgress = 0.0f,
                isRunFinished = true,
                notificationBanner = "TIME'S UP! SEARCHED ${state.dumpstersSearchedCount} DUMPSTERS — CASH IN YOUR HAUL!",
            )
        }

        var alert = state.alertLevel
        var isPatrol = state.isPatrolAlertActive
        var countdown = state.patrolCountdownSec

        if (isPatrol) {
            countdown = (countdown - 1).coerceAtLeast(0)
            if (countdown <= 0) {
                isPatrol = false
                alert = 0.35f
            }
        } else {
            // Passive alert cool-down when not searching
            if (!state.isSearching && alert > 0f) {
                alert = (alert - 0.015f * dtSec).coerceAtLeast(0f)
            }
        }

        if (!state.isSearching || state.searchSpotId == null) {
            return state.copy(
                timeLeftSec = nextTimeLeft,
                alertLevel = alert,
                isPatrolAlertActive = isPatrol,
                patrolCountdownSec = countdown,
            )
        }

        val spot = state.spots.firstOrNull { it.id == state.searchSpotId }
        if (spot == null || spot.isSearched) {
            return state.copy(
                timeLeftSec = nextTimeLeft,
                isSearching = false,
                searchSpotId = null,
                searchProgress = 0f,
            )
        }

        // Advance search progress
        val progressDelta = dtSec / spot.searchTimeSec
        val newProgress = (state.searchProgress + progressDelta).coerceIn(0f, 1f)

        // Searching raises alert based on location risk and spot noise
        alert = (alert + (state.location.alertRiseRate * spot.noiseLevel * dtSec * 1.4f)).coerceIn(0f, 1f)

        if (alert >= 0.99f && !isPatrol) {
            isPatrol = true
            countdown = 4 // 4 second patrol spotlight alert window
        }

        if (newProgress < 1.0f) {
            return state.copy(
                timeLeftSec = nextTimeLeft,
                searchProgress = newProgress,
                alertLevel = alert,
                isPatrolAlertActive = isPatrol,
                patrolCountdownSec = countdown,
            )
        }

        // Spot completed! Harvest loot
        val loot = spot.lootItem
        val updatedSpots = state.spots.map { s ->
            if (s.id == spot.id) s.copy(isSearched = true) else s
        }
        val updatedCollected = if (loot != null) state.collectedItems + loot else state.collectedItems
        val updatedCoins = state.totalCoinsFound + (loot?.coinValue ?: 0)
        val nextSearchedCount = state.dumpstersSearchedCount + 1
        val allCleared = updatedSpots.all { it.isSearched }

        // If all dumpsters on this block are cleared and time remains, roll down to the next alley block!
        val finalSpots = if (allCleared && nextTimeLeft > 1.5f) {
            generateSpotsForLocation(state.location, random)
        } else {
            updatedSpots
        }

        val banner = when {
            allCleared && nextTimeLeft > 1.5f ->
                "BLOCK CLEARED ($nextSearchedCount)! NEXT ROW OF DUMPSTERS AHEAD!"
            loot != null && loot.category == ScavengeItemCategory.BROKEN_JUNK ->
                "BAGGED JUNK: ${loot.name.uppercase()} (SELL FOR $${loot.coinValue})"
            loot != null ->
                "FOUND: ${loot.name.uppercase()}! (+$${loot.coinValue})"
            else ->
                "EMPTY DUMPSTER... KEEP MOVING!"
        }

        return state.copy(
            timeLeftSec = nextTimeLeft,
            isSearching = false,
            searchSpotId = null,
            searchProgress = 0.0f,
            spots = finalSpots,
            collectedItems = updatedCollected,
            totalCoinsFound = updatedCoins,
            dumpstersSearchedCount = nextSearchedCount,
            alertLevel = alert,
            isPatrolAlertActive = isPatrol,
            patrolCountdownSec = countdown,
            lastDiscoveredItem = loot,
            isRunFinished = false,
            notificationBanner = banner,
        )
    }

    /**
     * Applies a single scavenged item's survival bonuses directly to Krappy's save state.
     */
    fun applyItemToSave(save: KrappySave, item: ScavengedItem): KrappySave {
        var updated = save.copy(
            hunger = (save.hunger + item.hungerBonus).coerceIn(0.0, 100.0),
            hygiene = (save.hygiene + item.hygieneBonus).coerceIn(0.0, 100.0),
            energy = (save.energy + item.energyBonus).coerceIn(0.0, 100.0),
            happiness = (save.happiness + item.happinessBonus).coerceIn(0.0, 100.0),
        )

        // Hardware repair bonus restores damaged furniture, door, and window
        if (item.furnitureRepairBonus > 0.0) {
            val conds = updated.furnitureCondition.toMutableMap()
            for (fId in updated.ownedFurnitureIds) {
                val cur = conds[fId] ?: 100.0
                conds[fId] = (cur + item.furnitureRepairBonus).coerceIn(0.0, 100.0)
            }
            updated = updated.copy(
                furnitureCondition = conds,
                doorCondition = (updated.doorCondition + item.furnitureRepairBonus).coerceIn(0.0, 100.0),
                windowCondition = (updated.windowCondition + item.furnitureRepairBonus).coerceIn(0.0, 100.0),
            )
        }

        // Valuable coin payout
        if (item.coinValue > 0) {
            updated = SurvivalEngine.recordTransaction(
                updated,
                "Scavenged ${item.name}",
                item.coinValue.toLong(),
                "SCAVENGE",
            )
        }

        // Karma payout
        if (item.karmaValue > 0) {
            updated = KarmaEngine.applyKarmaEvent(
                updated,
                item.karmaValue.toLong(),
                "Scavenged ${item.name}",
            )
        }

        return updated
    }
}
