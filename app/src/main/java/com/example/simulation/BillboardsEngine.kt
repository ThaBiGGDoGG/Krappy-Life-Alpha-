package com.example.simulation

object BillboardsEngine {

    val BILLBOARDS = listOf(
        BillboardData(
            id = "bb_1",
            locationId = "loc_skyscraper",
            sponsor = "THABIGGDOGG GAMES",
            message = "WELCOME TO KRAPPY LIFE • 240 E 6TH ST SKID ROW • SURVIVE OR GET SMASHED!",
            accentColorHex = "#F59E0B",
        ),
        BillboardData(
            id = "bb_2",
            locationId = "loc_street_corner",
            sponsor = "LAPD CENTRAL DIVISION",
            message = "KEEP THE SIDEWALK CLEAR & REPORT UNSLAWFUL LOITERING. 10-4.",
            accentColorHex = "#38BDF8",
        ),
        BillboardData(
            id = "bb_3",
            locationId = "loc_corner_bodega",
            sponsor = "DOOR SMASH DELIVERIES",
            message = "FAST HOT BURRITOS & E-BIKE DROPS TO YOUR APARTMENT DOOR!",
            accentColorHex = "#EF4444",
        ),
        BillboardData(
            id = "bb_4",
            locationId = "loc_pawn_shop",
            sponsor = "CENTRAL PAWN DEPOT",
            message = "TOP DOLLAR PAID FOR GOLD CHAINS, SCRAP METAL & STOLEN RADIOS.",
            accentColorHex = "#10B981",
        ),
    )
}

data class BillboardData(
    val id: String,
    val locationId: String,
    val sponsor: String,
    val message: String,
    val accentColorHex: String,
)
