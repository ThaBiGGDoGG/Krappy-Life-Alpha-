package com.example.model

data class GraffitiTagDefinition(
    val id: String,
    val name: String,
    val cost: Long,
    val streetCredBonus: Long,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val symbolType: String, // "SKULL", "CROWN", "GHOST", "ANARCHY", "KING", "METRO"
)

data class GraffitiStickerDefinition(
    val id: String, // Always prefixed with "stk_"
    val name: String,
    val description: String,
    val rarity: String, // "COMMON", "RARE", "HOLO", "LEGEND"
    val cost: Long,
    val streetCredBonus: Long,
    val comfortBonus: Long,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val trimHex: String,
    val motif: String, // "MAMBA", "DODGERS", "CROWN", "LOWRIDER", "SKULL", "BOOMBOX", "TACO", "CHOPPER"
    val tiltDeg: Float,
)

object GraffitiCatalog {
    val TAGS = listOf(
        GraffitiTagDefinition(
            id = "tag_dtla_skull",
            name = "DTLA Skull",
            cost = 20L,
            streetCredBonus = 30L,
            primaryColorHex = "#FF1744",
            secondaryColorHex = "#212121",
            symbolType = "SKULL",
        ),
        GraffitiTagDefinition(
            id = "tag_anarchy_star",
            name = "Anarchy Star",
            cost = 15L,
            streetCredBonus = 25L,
            primaryColorHex = "#76FF03",
            secondaryColorHex = "#37474F",
            symbolType = "ANARCHY",
        ),
        GraffitiTagDefinition(
            id = "tag_underground_ghost",
            name = "Ghost Tag",
            cost = 30L,
            streetCredBonus = 40L,
            primaryColorHex = "#00E5FF",
            secondaryColorHex = "#651FFF",
            symbolType = "GHOST",
        ),
        GraffitiTagDefinition(
            id = "tag_99ers_crown",
            name = "99ers Crown",
            cost = 50L,
            streetCredBonus = 65L,
            primaryColorHex = "#FFD700",
            secondaryColorHex = "#C62828",
            symbolType = "CROWN",
        ),
        GraffitiTagDefinition(
            id = "tag_metro_tagger",
            name = "Metro Tagger",
            cost = 40L,
            streetCredBonus = 45L,
            primaryColorHex = "#2979FF",
            secondaryColorHex = "#FFEA00",
            symbolType = "METRO",
        ),
        GraffitiTagDefinition(
            id = "tag_bodega_king",
            name = "Bodega King",
            cost = 75L,
            streetCredBonus = 95L,
            primaryColorHex = "#FF9100",
            secondaryColorHex = "#00C853",
            symbolType = "KING",
        ),
    )

    fun getDefinition(id: String): GraffitiTagDefinition? {
        val staticDef = TAGS.find { it.id == id }
        if (staticDef != null) return staticDef

        if (id.startsWith(CustomGraffitiDesign.ID_PREFIX)) {
            val custom = CustomGraffitiStore.getDesign(id)
            if (custom != null) {
                return GraffitiTagDefinition(
                    id = custom.id,
                    name = custom.name,
                    cost = custom.cost,
                    streetCredBonus = custom.streetCredBonus,
                    primaryColorHex = custom.primaryColorHex,
                    secondaryColorHex = custom.secondaryColorHex,
                    symbolType = "CUSTOM",
                )
            }
        }
        return null
    }

    fun isCustomTagId(id: String): Boolean = id.startsWith(CustomGraffitiDesign.ID_PREFIX)
}

object GraffitiStickerCatalog {
    const val ID_PREFIX = "stk_"

    val STICKERS = listOf(
        GraffitiStickerDefinition(
            id = "stk_la_mamba",
            name = "Mamba 8•24 Vinyl",
            description = "Purple & gold championship foil slap honoring Downtown LA hoops royalty.",
            rarity = "LEGEND",
            cost = 45L,
            streetCredBonus = 50L,
            comfortBonus = 4L,
            primaryColorHex = "#552583",
            secondaryColorHex = "#FDB927",
            trimHex = "#FFFFFF",
            motif = "MAMBA",
            tiltDeg = -9f,
        ),
        GraffitiStickerDefinition(
            id = "stk_dodger_blue",
            name = "Chavez Blue LA",
            description = "Classic Dodger Blue & crisp white die-cut interlock emblem sticker.",
            rarity = "RARE",
            cost = 35L,
            streetCredBonus = 40L,
            comfortBonus = 3L,
            primaryColorHex = "#005A9C",
            secondaryColorHex = "#EF3E42",
            trimHex = "#FFFFFF",
            motif = "DODGERS",
            tiltDeg = 7f,
        ),
        GraffitiStickerDefinition(
            id = "stk_dtla_crown",
            name = "6th St Gold Crown",
            description = "Heavy metallic chrome-gold street crown vinyl layer.",
            rarity = "RARE",
            cost = 30L,
            streetCredBonus = 35L,
            comfortBonus = 3L,
            primaryColorHex = "#FFD700",
            secondaryColorHex = "#C62828",
            trimHex = "#FFF8E1",
            motif = "CROWN",
            tiltDeg = -5f,
        ),
        GraffitiStickerDefinition(
            id = "stk_lowrider_bomb",
            name = "Lowrider Hydraulics",
            description = "Candy-apple cruiser slap with chrome spokes and hopping stance.",
            rarity = "HOLO",
            cost = 40L,
            streetCredBonus = 45L,
            comfortBonus = 3L,
            primaryColorHex = "#D50000",
            secondaryColorHex = "#00E5FF",
            trimHex = "#F5F5F5",
            motif = "LOWRIDER",
            tiltDeg = 11f,
        ),
        GraffitiStickerDefinition(
            id = "stk_prism_skull",
            name = "Holographic Skull",
            description = "Iridescent neon prism skull sticker from a Skid Row bodega counter.",
            rarity = "HOLO",
            cost = 55L,
            streetCredBonus = 60L,
            comfortBonus = 4L,
            primaryColorHex = "#E040FB",
            secondaryColorHex = "#00E5FF",
            trimHex = "#FFFFFF",
            motif = "SKULL",
            tiltDeg = -12f,
        ),
        GraffitiStickerDefinition(
            id = "stk_kday_boombox",
            name = "KDAY Tape Slap",
            description = "Retro cassette & boombox slap celebrating 93.5 LA block parties.",
            rarity = "COMMON",
            cost = 20L,
            streetCredBonus = 25L,
            comfortBonus = 2L,
            primaryColorHex = "#FF6D00",
            secondaryColorHex = "#1DE9B6",
            trimHex = "#FFFDE7",
            motif = "BOOMBOX",
            tiltDeg = 6f,
        ),
        GraffitiStickerDefinition(
            id = "stk_midnight_taco",
            name = "Midnight Taco Truck",
            description = "Sizzling late-night al pastor taco truck mascot sticker.",
            rarity = "COMMON",
            cost = 18L,
            streetCredBonus = 20L,
            comfortBonus = 2L,
            primaryColorHex = "#FFAB00",
            secondaryColorHex = "#2E7D32",
            trimHex = "#FFFFFF",
            motif = "TACO",
            tiltDeg = -6f,
        ),
        GraffitiStickerDefinition(
            id = "stk_ghetto_bird",
            name = "Air-15 Spotlight",
            description = "Glow-in-the-dark LAPD helicopter searchlight collectible slap.",
            rarity = "RARE",
            cost = 50L,
            streetCredBonus = 55L,
            comfortBonus = 4L,
            primaryColorHex = "#1E293B",
            secondaryColorHex = "#38BDF8",
            trimHex = "#E2E8F0",
            motif = "CHOPPER",
            tiltDeg = 8f,
        ),
    )

    fun getSticker(id: String): GraffitiStickerDefinition? = STICKERS.find { it.id == id }
    fun isStickerId(id: String): Boolean = id.startsWith(ID_PREFIX)
}
