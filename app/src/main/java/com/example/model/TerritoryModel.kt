package com.example.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

data class TerritoryBlockDefinition(
    val id: String,
    val name: String,
    val districtName: String,
    val description: String,
    val baseIncomePerSec: Long,
    val baseMaxCapacity: Long,
    val unlockCredRequirement: Long,
    val rivalGangName: String,
    val rivalBossName: String,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val accentColorHex: String,
    val racketTitle: String,
    val mapXFrac: Float,
    val mapYFrac: Float,
)

enum class EnforcerRole(
    val roleKey: String,
    val title: String,
    val cost: Long,
    val perkDescription: String,
    val multiplier: Float,
) {
    NONE(
        roleKey = "NONE",
        title = "Vacant",
        cost = 0L,
        perkDescription = "No enforcer assigned. Baseline cash flow.",
        multiplier = 1.0f,
    ),
    HUSTLER(
        roleKey = "HUSTLER",
        title = "Corner Hustler",
        cost = 80L,
        perkDescription = "+35% Passive Cash Flow from local street peddling.",
        multiplier = 1.35f,
    ),
    TAGGER(
        roleKey = "TAGGER",
        title = "Graffiti Tag Boss",
        cost = 180L,
        perkDescription = "+60% Passive Cash Flow & aerosol territory dominance.",
        multiplier = 1.60f,
    ),
    BOUNCER(
        roleKey = "BOUNCER",
        title = "Heavy Bouncer",
        cost = 320L,
        perkDescription = "+90% Passive Cash Flow & repels rival gang turf raids.",
        multiplier = 1.90f,
    ),
    PITBULL(
        roleKey = "PITBULL",
        title = "LA Pitbull Handler",
        cost = 550L,
        perkDescription = "+135% Cash Supercharger & vicious territory lockdown.",
        multiplier = 2.35f,
    );

    companion object {
        fun fromRaw(raw: String?): EnforcerRole =
            entries.firstOrNull { it.roleKey == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class TerritoryBlockState(
    val blockId: String = "",
    val level: Int = 1, // Upgrade level 1..10
    val isControlled: Boolean = false,
    val controlPercent: Int = 0, // 0..100
    val accumulatedCash: Long = 0L,
    val enforcerRole: String = EnforcerRole.NONE.roleKey,
    val lastCollectEpochMs: Long = 0L,
    val raidThreatPercent: Int = 0, // 0..100
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "blockId" to blockId.take(48),
        "level" to level.coerceIn(1, 10),
        "isControlled" to isControlled,
        "controlPercent" to controlPercent.coerceIn(0, 100),
        "accumulatedCash" to accumulatedCash.coerceIn(0L, 10_000_000L),
        "enforcerRole" to enforcerRole.take(24),
        "lastCollectEpochMs" to lastCollectEpochMs.coerceAtLeast(0L),
        "raidThreatPercent" to raidThreatPercent.coerceIn(0, 100),
    )

    fun calculateRatePerSec(def: TerritoryBlockDefinition): Long {
        if (!isControlled) return 0L
        val levelMultiplier = 1.0 + (level - 1) * 0.45
        val enforcerMult = EnforcerRole.fromRaw(enforcerRole).multiplier
        return (def.baseIncomePerSec * levelMultiplier * enforcerMult).toLong().coerceAtLeast(1L)
    }

    fun calculateMaxCapacity(def: TerritoryBlockDefinition): Long {
        val levelMultiplier = 1.0 + (level - 1) * 0.60
        return (def.baseMaxCapacity * levelMultiplier).toLong()
    }

    fun upgradeCost(): Long {
        return (60L * level * (1.0 + level * 0.35)).toLong()
    }
}

object TerritoryCatalog {
    val BLOCKS = listOf(
        TerritoryBlockDefinition(
            id = "block_skid_row",
            name = "Skid Row Alleyways",
            districtName = "6th & San Julian",
            description = "Cardboard viaduct alleyways. Corner recycling, salvaged scrap markets, and bodega shakedowns.",
            baseIncomePerSec = 2L,
            baseMaxCapacity = 600L,
            unlockCredRequirement = 0L,
            rivalGangName = "Skid Row Strays",
            rivalBossName = "Dumpster Dan",
            primaryColorHex = "#FF6D00",
            secondaryColorHex = "#212121",
            accentColorHex = "#FFD700",
            racketTitle = "Scrap & Bodega Protection",
            mapXFrac = 0.22f,
            mapYFrac = 0.68f,
        ),
        TerritoryBlockDefinition(
            id = "block_little_tokyo",
            name = "Little Tokyo Plaza",
            districtName = "1st & San Pedro",
            description = "Neon ramen plaza & arcade alleys. Gashapon royalties, claw machine cuts, and late-night noodle protection.",
            baseIncomePerSec = 5L,
            baseMaxCapacity = 1800L,
            unlockCredRequirement = 40L,
            rivalGangName = "Neon Skulls",
            rivalBossName = "Taro 'The Blade'",
            primaryColorHex = "#FF1744",
            secondaryColorHex = "#311B92",
            accentColorHex = "#00E5FF",
            racketTitle = "Arcade & Vending Syndicate",
            mapXFrac = 0.45f,
            mapYFrac = 0.52f,
        ),
        TerritoryBlockDefinition(
            id = "block_fashion_district",
            name = "Santee Fashion Alleys",
            districtName = "Santee & Olympic",
            description = "Bustling garment labyrinth. Knockoff streetwear printing, bootleg sneaker trade, and thrift smuggling.",
            baseIncomePerSec = 11L,
            baseMaxCapacity = 4500L,
            unlockCredRequirement = 110L,
            rivalGangName = "99ers Syndicate",
            rivalBossName = "Stitch Cortez",
            primaryColorHex = "#76FF03",
            secondaryColorHex = "#263238",
            accentColorHex = "#FFAB00",
            racketTitle = "Bootleg Streetwear Empire",
            mapXFrac = 0.32f,
            mapYFrac = 0.82f,
        ),
        TerritoryBlockDefinition(
            id = "block_arts_district",
            name = "Arts District Rail Yards",
            districtName = "Santa Fe & 4th",
            description = "Industrial brick warehouses. Underground graffiti galleries, secret warehouse raves, and craft distillery cuts.",
            baseIncomePerSec = 20L,
            baseMaxCapacity = 9000L,
            unlockCredRequirement = 220L,
            rivalGangName = "Viper Kings",
            rivalBossName = "Mural Mona",
            primaryColorHex = "#00E5FF",
            secondaryColorHex = "#4A148C",
            accentColorHex = "#E040FB",
            racketTitle = "Underground Warehouse Raves",
            mapXFrac = 0.72f,
            mapYFrac = 0.42f,
        ),
        TerritoryBlockDefinition(
            id = "block_jewelry_district",
            name = "Jewelry District Vaults",
            districtName = "Hill St & 7th",
            description = "Gilded row of gold buyers & diamond vaults. Pawn brokering, watch fencing, and precious metal cuts.",
            baseIncomePerSec = 38L,
            baseMaxCapacity = 20000L,
            unlockCredRequirement = 400L,
            rivalGangName = "Metro Cobras",
            rivalBossName = "Goldie Vance",
            primaryColorHex = "#FFD700",
            secondaryColorHex = "#B71C1C",
            accentColorHex = "#FFF9C4",
            racketTitle = "Gold Pawn & Luxury Fencing",
            mapXFrac = 0.58f,
            mapYFrac = 0.72f,
        ),
        TerritoryBlockDefinition(
            id = "block_bunker_hill",
            name = "Bunker Hill Monolith",
            districtName = "Grand Ave Towers",
            description = "Towering corporate penthouses. Executive security contracts, corporate espionage, and high-rise extortion.",
            baseIncomePerSec = 65L,
            baseMaxCapacity = 45000L,
            unlockCredRequirement = 650L,
            rivalGangName = "Syndicate Execs",
            rivalBossName = "Chairman Sterling",
            primaryColorHex = "#E040FB",
            secondaryColorHex = "#0D47A1",
            accentColorHex = "#76FF03",
            racketTitle = "Corporate White-Collar Extortion",
            mapXFrac = 0.65f,
            mapYFrac = 0.25f,
        ),
    )

    fun getBlock(id: String): TerritoryBlockDefinition? = BLOCKS.find { it.id == id }

    fun defaultStates(): List<TerritoryBlockState> {
        return BLOCKS.mapIndexed { index, def ->
            TerritoryBlockState(
                blockId = def.id,
                level = 1,
                // First block (Skid Row) is pre-controlled as starter territory!
                isControlled = index == 0,
                controlPercent = if (index == 0) 100 else 0,
                accumulatedCash = 0L,
                enforcerRole = if (index == 0) EnforcerRole.HUSTLER.roleKey else EnforcerRole.NONE.roleKey,
                lastCollectEpochMs = 0L,
                raidThreatPercent = 0,
            )
        }
    }
}
