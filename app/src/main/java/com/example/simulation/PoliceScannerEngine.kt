package com.example.simulation

import com.example.model.KrappySave
import com.example.model.WeatherType
import kotlin.random.Random

enum class ScannerAgency(val badge: String, val label: String) {
    POLICE("PD", "POLICE"),
    TACTICAL("TAC", "TAC / AIR"),
    FIRE("FIRE", "FIRE DEPT"),
    AMBULANCE("EMS", "AMBULANCE"),
    URBAN("CITY", "CITY OPS"),
}

enum class ScannerAreaFilter(val shortTag: String, val displayName: String) {
    SKID_ROW("SKID", "SKID ROW LA"),
    DTLA("DTLA", "DOWNTOWN LA"),
    HOLLYWOOD("HLYWD", "HOLLYWOOD"),
    ALL("ALL LA", "ALL LA (50 CH)");

    fun matches(channelArea: ScannerAreaFilter): Boolean =
        this == ALL || this == channelArea

    fun next(): ScannerAreaFilter {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class ScannerBankFilter(val shortTag: String, val displayName: String) {
    ALL("ALL", "ALL 50 CH"),
    PD("PD", "POLICE & TAC"),
    FIRE("FIRE", "FIRE DEPT"),
    EMS("EMS", "AMBULANCE"),
    CITY("CITY", "CITY OPS");

    fun matches(agency: ScannerAgency): Boolean = when (this) {
        ALL -> true
        PD -> agency == ScannerAgency.POLICE || agency == ScannerAgency.TACTICAL
        FIRE -> agency == ScannerAgency.FIRE
        EMS -> agency == ScannerAgency.AMBULANCE
        CITY -> agency == ScannerAgency.URBAN
    }

    fun next(): ScannerBankFilter {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class ScannerChannel(
    val code: String,
    val frequencyMhz: String,
    val bandLabel: String,
    val agency: ScannerAgency,
    val area: ScannerAreaFilter,
    val dispatcherName: String,
    val voicePitch: Float,
    val voiceRate: Float,
    val voiceType: String = "MALE_PATROL",
)

enum class ScannerAlertSeverity {
    ROUTINE,
    ADVISORY,
    WARNING,
    LOCKED,
}

enum class ScannerVisualTier(
    val level: Int,
    val codeName: String,
    val hardwareSpec: String,
    val badgeLabel: String,
    val decryptLabel: String,
    val gainLabel: String,
    val accentHex: String,
    val bezelPrimaryHex: String,
    val bezelSecondaryHex: String,
    val nextUnlockHint: String,
) {
    TIER_1_BASIC(
        level = 1,
        codeName = "MK-I FIELD",
        hardwareSpec = "MIL-STD-810H • P25 PHASE I",
        badgeLabel = "MK-I",
        decryptLabel = "P25 STD",
        gainLabel = "0 dB",
        accentHex = "#48CAE4",
        bezelPrimaryHex = "#282F3B",
        bezelSecondaryHex = "#4A5568",
        nextUnlockHint = "MK-II AT DAY 3, 25 KARMA OR $250 EARNED",
    ),
    TIER_2_ENHANCED(
        level = 2,
        codeName = "MK-II PATROL",
        hardwareSpec = "CRT PHOSPHOR HUD • HARMONIC DSP",
        badgeLabel = "MK-II",
        decryptLabel = "AES-256",
        gainLabel = "+6 dB",
        accentHex = "#4ADE80",
        bezelPrimaryHex = "#1B2E2A",
        bezelSecondaryHex = "#2DD4BF",
        nextUnlockHint = "MK-III AT DAY 7, 65 KARMA OR $700 EARNED",
    ),
    TIER_3_PRO(
        level = 3,
        codeName = "MK-III SPECTRE",
        hardwareSpec = "CYBERNETIC IQ TRACE • SWEPT VECTOR RADAR",
        badgeLabel = "MK-III",
        decryptLabel = "SPECTRE P2",
        gainLabel = "+12 dB LNA",
        accentHex = "#38BDF8",
        bezelPrimaryHex = "#13233B",
        bezelSecondaryHex = "#38BDF8",
        nextUnlockHint = "MK-IV AT DAY 14, 120 KARMA OR PRO SCANNER",
    ),
    TIER_4_APEX(
        level = 4,
        codeName = "MK-IV APEX",
        hardwareSpec = "QUANTUM BLACKOUT • ORBITAL THREAT LOCK",
        badgeLabel = "MK-IV APEX",
        decryptLabel = "QUANTUM P25",
        gainLabel = "+18 dB PRE",
        accentHex = "#FBBF24",
        bezelPrimaryHex = "#1B162D",
        bezelSecondaryHex = "#FBBF24",
        nextUnlockHint = "MAX HARDWARE TIER ACTIVE",
    );
}

enum class ScannerColorTheme(
    val id: String,
    val label: String,
    val primaryHex: String,
    val secondaryHex: String,
    val glowHexStops: List<String>,
) {
    SPECTRUM(
        id = "SPECTRUM",
        label = "PRISM RGB",
        primaryHex = "#00E5FF",
        secondaryHex = "#76FF03",
        glowHexStops = listOf("#00E5FF", "#76FF03", "#FFEA00", "#FF5252", "#D946EF"),
    ),
    CYAN(
        id = "CYAN",
        label = "CYBER CYAN",
        primaryHex = "#00E5FF",
        secondaryHex = "#38BDF8",
        glowHexStops = listOf("#00E5FF", "#E0F7FA", "#0284C7", "#083344", "#38BDF8"),
    ),
    AMBER(
        id = "AMBER",
        label = "TAC AMBER",
        primaryHex = "#FBBF24",
        secondaryHex = "#FF9100",
        glowHexStops = listOf("#FBBF24", "#FEF3C7", "#EA580C", "#431407", "#F59E0B"),
    ),
    GREEN(
        id = "GREEN",
        label = "VENOM",
        primaryHex = "#4ADE80",
        secondaryHex = "#76FF03",
        glowHexStops = listOf("#4ADE80", "#DCFCE7", "#10B981", "#052E16", "#22D3EE"),
    ),
    RED(
        id = "RED",
        label = "BOLO RED",
        primaryHex = "#FF5252",
        secondaryHex = "#FB7185",
        glowHexStops = listOf("#FF1744", "#FFE4E6", "#DC2626", "#450A0A", "#F43F5E"),
    ),
    PURPLE(
        id = "PURPLE",
        label = "ULTRAVIOLET",
        primaryHex = "#C084FC",
        secondaryHex = "#F472B6",
        glowHexStops = listOf("#C084FC", "#FAF5FF", "#9333EA", "#2E1065", "#E879F9"),
    );

    companion object {
        fun fromId(id: String?): ScannerColorTheme =
            entries.firstOrNull { it.id == id } ?: SPECTRUM
    }
}

/**
 * Directional threat or high-value blip rendered beyond normal line of sight
 * on the apartment perimeter or street hustle radar.
 *
 * @param bearingSide -1 = left/street, +1 = right/doorway, 0 = top/overhead
 */
data class ScannerThreatBlip(
    val id: String,
    val label: String,
    val bearingSide: Int,
    val distanceNorm: Float,
    val isHostile: Boolean,
)

data class PoliceScannerState(
    val isOwned: Boolean = true,
    val isPowerOn: Boolean = true,
    val manualPowerOff: Boolean = false,
    val isTtsSpeaking: Boolean = false,
    val replaySeq: Long = 0L,
    val lastDispatchTransmission: String = "",
    val isCollapsed: Boolean = false,
    val battery: Double = 100.0,
    val channelIndex: Int = 1, // CH-02 E 6TH ST BEAT (Skid Row LA)
    val bankFilter: ScannerBankFilter = ScannerBankFilter.ALL,
    val areaFilter: ScannerAreaFilter = ScannerAreaFilter.SKID_ROW,
    val isHoldActive: Boolean = false,
    val carrierHangTicks: Int = 0,
    val quietTicksRemaining: Int = 0,
    val isLockedOnThreat: Boolean = false,
    val heatLevel: Int = 0,
    val patrolEtaSec: Int? = null,
    val deliveryEtaSec: Int? = null,
    val activeServiceAlert: String? = null,
    val severity: ScannerAlertSeverity = ScannerAlertSeverity.ROUTINE,
    val currentTransmission: String = "[CH-02] SKID ROW • SCANNING 240 E 6TH ST",
    val transmissionTick: Long = 0L,
    val squelchOpenSeq: Long = 0L,
    val quindarBeepSeq: Long = 0L,
    val scanTickSeq: Long = 0L,
    val threatBlips: List<ScannerThreatBlip> = emptyList(),
) {
    val activeChannel: ScannerChannel
        get() = PoliceScannerEngine.CHANNELS[channelIndex.coerceIn(0, PoliceScannerEngine.CHANNELS.lastIndex)]

    val isReceivingCarrier: Boolean
        get() = isPowerOn && (isLockedOnThreat || carrierHangTicks > 0)
}

object PoliceScannerEngine {

    const val SCANNER_ITEM_ID = "acc_police_scanner"
    const val SCANNER_PRICE = 0
    const val TOTAL_CHANNELS = 50
    private const val POLICE_URGENT_CHANNEL_IDX = 13 // CH-14 484.712 MHz URGENT / BOLOs (Skid Row)
    private const val CURB_DELIVERY_CHANNEL_IDX = 16 // CH-17 453.525 MHz 6TH ST CURB (Skid Row)
    private const val EARLY_WARNING_WINDOW_SEC = 10
    private const val CARRIER_HANG_DURATION_TICKS = 4
    private const val BATTERY_DRAIN_PER_SEC = 0.72
    private const val BATTERY_CHARGE_PER_SEC = 2.6
    private const val BATTERY_SLEEP_CHARGE_PER_SEC = 4.8

    /**
     * 50 authentic Los Angeles UHF/VHF P25 scanner channels covering:
     * - CH-01..CH-20: SKID ROW LA (240 E 6th St, San Julian, Gladys, Wall, Towne)
     * - CH-21..CH-35: DTLA (Pershing Square, Broadway, Arts District, 6th Viaduct, Union Sta)
     * - CH-36..CH-50: HOLLYWOOD (Hollywood & Vine, Sunset Strip, Cahuenga, Runyon, Sta-27)
     */
    val CHANNELS: List<ScannerChannel> = listOf(
        // === ZONE 1: SKID ROW LA (CH-01..CH-20) ===
        // Skid Row Police (Central Division & Safer Cities)
        ScannerChannel("CH-01", "506.962 MHz", "LAPD CTRL-1", ScannerAgency.POLICE, ScannerAreaFilter.SKID_ROW, "LAPD MORALES", 0.76f, 1.14f, "MALE_PATROL"),
        ScannerChannel("CH-02", "506.987 MHz", "E 6TH ST BEAT", ScannerAgency.POLICE, ScannerAreaFilter.SKID_ROW, "LAPD MORALES", 0.76f, 1.14f, "MALE_PATROL"),
        ScannerChannel("CH-03", "507.012 MHz", "SAN JULIAN", ScannerAgency.POLICE, ScannerAreaFilter.SKID_ROW, "LAPD MORALES", 0.76f, 1.14f, "MALE_PATROL"),
        ScannerChannel("CH-04", "484.412 MHz", "SKID ROW FTC", ScannerAgency.POLICE, ScannerAreaFilter.SKID_ROW, "LAPD MORALES", 0.76f, 1.14f, "MALE_PATROL"),
        ScannerChannel("CH-05", "484.512 MHz", "DET. ALUOTTO", ScannerAgency.POLICE, ScannerAreaFilter.SKID_ROW, "DET. ALUOTTO", 0.70f, 1.08f, "MALE_SOUTHERN"),
        // Skid Row Fire (LAFD Station 9 - Santee & 7th)
        ScannerChannel("CH-06", "856.987 MHz", "LAFD STA-9", ScannerAgency.FIRE, ScannerAreaFilter.SKID_ROW, "LAFD COLE", 0.62f, 1.05f, "FIRE_BASS"),
        ScannerChannel("CH-07", "857.237 MHz", "ENGINE 9 6TH", ScannerAgency.FIRE, ScannerAreaFilter.SKID_ROW, "LAFD COLE", 0.62f, 1.05f, "FIRE_BASS"),
        ScannerChannel("CH-08", "857.737 MHz", "10-75 SANTEE", ScannerAgency.FIRE, ScannerAreaFilter.SKID_ROW, "LAFD COLE", 0.62f, 1.05f, "FIRE_BASS"),
        ScannerChannel("CH-09", "858.237 MHz", "WALL ST HAZ", ScannerAgency.FIRE, ScannerAreaFilter.SKID_ROW, "BATT-1 REYES", 0.90f, 1.22f, "FIRE_URGENT"),
        // Skid Row EMS (LAFD Rescue 9 & Rescue 809)
        ScannerChannel("CH-10", "462.950 MHz", "LAFD RESCUE", ScannerAgency.AMBULANCE, ScannerAreaFilter.SKID_ROW, "MEDCOM NORA", 1.30f, 1.18f, "FEMALE_MEDIC"),
        ScannerChannel("CH-11", "462.975 MHz", "RA-9 SKID RW", ScannerAgency.AMBULANCE, ScannerAreaFilter.SKID_ROW, "MEDCOM NORA", 1.30f, 1.18f, "FEMALE_MEDIC"),
        ScannerChannel("CH-12", "463.000 MHz", "RA-809 E 6TH", ScannerAgency.AMBULANCE, ScannerAreaFilter.SKID_ROW, "MEDCOM NORA", 1.30f, 1.18f, "FEMALE_MEDIC"),
        // Skid Row Tactical / SWAT / Urgent (CH-14 MUST stay at index 13)
        ScannerChannel("CH-13", "506.712 MHz", "LAPD SWAT-1", ScannerAgency.TACTICAL, ScannerAreaFilter.SKID_ROW, "SWAT VASQUEZ", 0.82f, 1.28f, "TACTICAL_RAPID"),
        ScannerChannel("CH-14", "484.712 MHz", "URGENT / BOLOs", ScannerAgency.TACTICAL, ScannerAreaFilter.SKID_ROW, "SWAT VASQUEZ", 0.82f, 1.30f, "TACTICAL_RAPID"),
        ScannerChannel("CH-15", "506.887 MHz", "SWAT BREACH", ScannerAgency.TACTICAL, ScannerAreaFilter.SKID_ROW, "SWAT VASQUEZ", 0.82f, 1.28f, "TACTICAL_RAPID"),
        ScannerChannel("CH-16", "123.025 MHz", "AIR-10 SKID", ScannerAgency.TACTICAL, ScannerAreaFilter.SKID_ROW, "AIR-10 LAPD", 0.94f, 1.18f, "PILOT_HELO"),
        // Skid Row City Ops & Curb (CH-17 index 16 = Door Smash curb)
        ScannerChannel("CH-17", "453.525 MHz", "6TH ST CURB", ScannerAgency.URBAN, ScannerAreaFilter.SKID_ROW, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-18", "451.175 MHz", "LADWP 6TH ST", ScannerAgency.URBAN, ScannerAreaFilter.SKID_ROW, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-19", "453.850 MHz", "SKID ROW PW", ScannerAgency.URBAN, ScannerAreaFilter.SKID_ROW, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-20", "460.550 MHz", "CENTRAL EOC", ScannerAgency.URBAN, ScannerAreaFilter.SKID_ROW, "NWS & TWR LEE", 1.02f, 1.04f, "BROADCAST_WX"),

        // === ZONE 2: DTLA / DOWNTOWN LOS ANGELES (CH-21..CH-35) ===
        ScannerChannel("CH-21", "484.612 MHz", "BROADWAY DT", ScannerAgency.POLICE, ScannerAreaFilter.DTLA, "LAPD MORALES", 0.76f, 1.14f, "MALE_PATROL"),
        ScannerChannel("CH-22", "484.662 MHz", "ARTS DIST PD", ScannerAgency.POLICE, ScannerAreaFilter.DTLA, "DET. ALUOTTO", 0.70f, 1.08f, "MALE_SOUTHERN"),
        ScannerChannel("CH-23", "482.837 MHz", "PERSHING SQ", ScannerAgency.POLICE, ScannerAreaFilter.DTLA, "DET. ALUOTTO", 0.70f, 1.08f, "MALE_SOUTHERN"),
        ScannerChannel("CH-24", "506.762 MHz", "METRO TAC-2", ScannerAgency.TACTICAL, ScannerAreaFilter.DTLA, "SWAT VASQUEZ", 0.82f, 1.28f, "TACTICAL_RAPID"),
        ScannerChannel("CH-25", "484.912 MHz", "6TH VIADUCT", ScannerAgency.TACTICAL, ScannerAreaFilter.DTLA, "AIR-10 LAPD", 0.94f, 1.18f, "PILOT_HELO"),
        ScannerChannel("CH-26", "484.787 MHz", "ALAMEDA K9", ScannerAgency.TACTICAL, ScannerAreaFilter.DTLA, "AIR-10 LAPD", 0.94f, 1.18f, "PILOT_HELO"),
        ScannerChannel("CH-27", "857.487 MHz", "TRUCK 9 DTLA", ScannerAgency.FIRE, ScannerAreaFilter.DTLA, "LAFD COLE", 0.62f, 1.05f, "FIRE_BASS"),
        ScannerChannel("CH-28", "858.737 MHz", "BATT CHIEF 1", ScannerAgency.FIRE, ScannerAreaFilter.DTLA, "BATT-1 REYES", 0.90f, 1.22f, "FIRE_URGENT"),
        ScannerChannel("CH-29", "857.987 MHz", "USAR 88 DTLA", ScannerAgency.FIRE, ScannerAreaFilter.DTLA, "BATT-1 REYES", 0.90f, 1.22f, "FIRE_URGENT"),
        ScannerChannel("CH-30", "463.025 MHz", "DTLA CODE 3", ScannerAgency.AMBULANCE, ScannerAreaFilter.DTLA, "MEDCOM NORA", 1.30f, 1.20f, "FEMALE_MEDIC"),
        ScannerChannel("CH-31", "463.075 MHz", "LAC-USC ER", ScannerAgency.AMBULANCE, ScannerAreaFilter.DTLA, "TRAUMA DIAZ", 1.14f, 1.06f, "FEMALE_TRAUMA"),
        ScannerChannel("CH-32", "463.100 MHz", "GOOD SAM ER", ScannerAgency.AMBULANCE, ScannerAreaFilter.DTLA, "TRAUMA DIAZ", 1.14f, 1.06f, "FEMALE_TRAUMA"),
        ScannerChannel("CH-33", "160.545 MHz", "METRO A/B RL", ScannerAgency.URBAN, ScannerAreaFilter.DTLA, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-34", "42.340 MHz", "I-10 / 110 CHP", ScannerAgency.URBAN, ScannerAreaFilter.DTLA, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-35", "162.550 MHz", "NWS DTLA WX", ScannerAgency.URBAN, ScannerAreaFilter.DTLA, "NWS & TWR LEE", 1.02f, 1.04f, "BROADCAST_WX"),

        // === ZONE 3: HOLLYWOOD (CH-36..CH-50) ===
        ScannerChannel("CH-36", "507.112 MHz", "LAPD HLYWD-1", ScannerAgency.POLICE, ScannerAreaFilter.HOLLYWOOD, "LAPD MORALES", 0.76f, 1.14f, "MALE_PATROL"),
        ScannerChannel("CH-37", "507.162 MHz", "HLYWD & VINE", ScannerAgency.POLICE, ScannerAreaFilter.HOLLYWOOD, "DET. ALUOTTO", 0.70f, 1.08f, "MALE_SOUTHERN"),
        ScannerChannel("CH-38", "484.462 MHz", "SUNSET STRIP", ScannerAgency.POLICE, ScannerAreaFilter.HOLLYWOOD, "DET. ALUOTTO", 0.70f, 1.08f, "MALE_SOUTHERN"),
        ScannerChannel("CH-39", "506.812 MHz", "HLYWD K9-4", ScannerAgency.TACTICAL, ScannerAreaFilter.HOLLYWOOD, "SWAT VASQUEZ", 0.82f, 1.28f, "TACTICAL_RAPID"),
        ScannerChannel("CH-40", "484.862 MHz", "US-101 FLIR", ScannerAgency.TACTICAL, ScannerAreaFilter.HOLLYWOOD, "AIR-10 LAPD", 0.94f, 1.18f, "PILOT_HELO"),
        ScannerChannel("CH-41", "154.920 MHz", "BOWL PERIMTR", ScannerAgency.TACTICAL, ScannerAreaFilter.HOLLYWOOD, "AIR-10 LAPD", 0.94f, 1.18f, "PILOT_HELO"),
        ScannerChannel("CH-42", "858.487 MHz", "LAFD STA-27", ScannerAgency.FIRE, ScannerAreaFilter.HOLLYWOOD, "LAFD COLE", 0.62f, 1.05f, "FIRE_BASS"),
        ScannerChannel("CH-43", "858.987 MHz", "ENGINE 82 HW", ScannerAgency.FIRE, ScannerAreaFilter.HOLLYWOOD, "BATT-1 REYES", 0.90f, 1.22f, "FIRE_URGENT"),
        ScannerChannel("CH-44", "859.237 MHz", "RUNYON BRUSH", ScannerAgency.FIRE, ScannerAreaFilter.HOLLYWOOD, "BATT-1 REYES", 0.90f, 1.22f, "FIRE_URGENT"),
        ScannerChannel("CH-45", "463.050 MHz", "RA-27 CAHUGA", ScannerAgency.AMBULANCE, ScannerAreaFilter.HOLLYWOOD, "MEDCOM NORA", 1.30f, 1.18f, "FEMALE_MEDIC"),
        ScannerChannel("CH-46", "463.125 MHz", "RA-82 SUNSET", ScannerAgency.AMBULANCE, ScannerAreaFilter.HOLLYWOOD, "MEDCOM NORA", 1.30f, 1.18f, "FEMALE_MEDIC"),
        ScannerChannel("CH-47", "463.150 MHz", "CEDARS TRMA", ScannerAgency.AMBULANCE, ScannerAreaFilter.HOLLYWOOD, "TRAUMA DIAZ", 1.14f, 1.06f, "FEMALE_TRAUMA"),
        ScannerChannel("CH-48", "460.150 MHz", "HLYWD B-LINE", ScannerAgency.URBAN, ScannerAreaFilter.HOLLYWOOD, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-49", "460.225 MHz", "CHP 101 HLYW", ScannerAgency.URBAN, ScannerAreaFilter.HOLLYWOOD, "LADOT OPS", 0.75f, 1.10f, "MALE_RAIL"),
        ScannerChannel("CH-50", "124.900 MHz", "BUR/HWD TWR", ScannerAgency.URBAN, ScannerAreaFilter.HOLLYWOOD, "NWS & TWR LEE", 1.02f, 1.04f, "BROADCAST_WX"),
    )

    // === SKID ROW LA CHATTER ===
    private val SKID_POLICE_LINES = listOf(
        "LAPD MORALES: 1A12 clearing 240 E 6th St & San Julian St, Code 4.",
        "E 6TH ST BEAT: Foot patrol sweeping Towne Ave to Wall St along E 6th St.",
        "DET. ALUOTTO: Serial 34682 rolling past San Julian Park toward Central Division.",
        "SKID ROW FTC: Safer Cities unit checking E 5th & Gladys Ave tents, hold traffic.",
        "CENTRAL CTRL: Disturbance check logged near Crocker St & E 6th St alley.",
        "LAPD MORALES: Code 37 vehicle pursuit, black sedan 10-80 eastbound on 6th St passing San Pedro, speeds 70 mph.",
        "LAPD MORALES: 459 PC burglary in progress at commercial warehouse on San Julian & 6th St, front glass smashed.",
        "E 6TH ST BEAT: Auditory burglar alarm ringing loudly at textile warehouse on Maple Ave & 6th.",
        "CENTRAL CTRL: Code 30 Victor video alarm tripped at wholesale jewelry store on 6th & Los Angeles St.",
        "CENTRAL CTRL: Code 6 Charles on pursuit bail, two suspects running through alleys towards Towne Ave.",
        "SKID ROW FTC: Commercial break-in reported at 5th & Wall St, rear deadbolt torched.",
    )
    private val SKID_TACTICAL_LINES = listOf(
        "SWAT VASQUEZ: Metro BearCat staged two blocks from 240 E 6th St on San Pedro.",
        "AIR-10 LAPD: Chopper orbiting 800 feet over Skid Row & 6th St, Nitesun standby.",
        "SWAT BREACH: D-Platoon ram & shield team checking warrant packet on E 6th St.",
        "LAPD SWAT-1: Keep perimeter clear between Wall St and Los Angeles St.",
        "AIR-10 LAPD: Chopper overhead pursuit, suspect vehicle blowing red at 6th & Wall, PIT maneuver authorized.",
        "SWAT VASQUEZ: Pursuit spike strips deployed at 6th & Alameda, suspect vehicle disabled on rim.",
        "SWAT VASQUEZ: Metro SWAT K9 clearing smashed storefront breach at 6th & San Julian.",
        "AIR-10 LAPD: FLIR tracking two burglary suspects climbing fire escape above 6th St alley.",
    )
    private val SKID_FIRE_LINES = listOf(
        "LAFD COLE: Engine 9 & Truck 9 responding to rubbish fire at E 6th & Wall St.",
        "10-75 SANTEE: Smoke showing in alley behind 240 E 6th St near San Julian.",
        "WALL ST HAZ: Gas line odor checked at 6th & Maple Ave, SoCalGas en route.",
        "LAFD COLE: Code 8 Adam! Commercial working structure fire at 6th & San Julian, heavy black smoke showing.",
        "LAFD COLE: Category B structure fire, two-story textile warehouse, lines stretched into rear alley.",
        "10-75 SANTEE: Greater Alarm dispatched for commercial building fire, Truck 9 setting up aerial ladder pipe.",
        "WALL ST HAZ: Commercial sprinkler waterflow alarm sounding with active fire on 2nd floor.",
        "LAFD STA-9: Engine 9 laying 4-inch supply lines to hydrant on E 6th & Wall St, building fully involved.",
    )
    private val SKID_EMS_LINES = listOf(
        "MEDCOM NORA: Rescue 9 responding Code 3 to 240 E 6th St & San Julian St.",
        "RA-809 E 6TH: Staging at 5th & Central Ave for urgent medical standby.",
        "LAFD RESCUE: Medic 9 clearing Crocker St, returning toward Santee quarters.",
        "MEDCOM NORA: Rescue 9 staging Code 2 for minor smoke inhalation at 6th St commercial fire.",
    )
    private val SKID_URBAN_LINES = listOf(
        "LADOT OPS: Skid Row traffic signal sync check at E 6th & San Pedro St.",
        "LADWP 6TH ST: Streetlight transformer tap crew working outside 240 E 6th St.",
        "SKID ROW PW: Sanitation crew clearing broken bricks off 6th St sidewalk.",
        "LADOT OPS: 6th St westbound shut down between San Julian and Wall St for emergency apparatus.",
    )

    // === DTLA CHATTER ===
    private val DTLA_POLICE_LINES = listOf(
        "LAPD MORALES: Unit 1A24 clearing Broadway & 5th outside Grand Central Market.",
        "DET. ALUOTTO: Arts District cruiser checking Mateo St & 6th St loading bays.",
        "PERSHING SQ: Central foot beat monitoring Olive St & Hill St transit plaza.",
        "LAPD MORALES: 10-80 high speed chase crossing Grand Ave into DTLA, suspect driving without headlights.",
        "DET. ALUOTTO: 459 burglary in progress, rear security gates breached at Broadway retail arcade.",
        "ARTS DIST PD: 211 Silent holdup alarm triggered at coffee roaster on Mateo St.",
        "PERSHING SQ: Commercial audible alarm triggered at jewelry district vault on Hill St.",
    )
    private val DTLA_TACTICAL_LINES = listOf(
        "SWAT VASQUEZ: Metro Platoon rolling over the 6th Street Viaduct into DTLA.",
        "AIR-10 LAPD: Tracking vehicle northbound up Alameda Corridor toward Union Station.",
        "ALAMEDA K9: K9-2 sweeping freight siding near 7th & Alameda warehouse.",
        "AIR-10 LAPD: FLIR visual on pursuit driver jumping onto 6th St Viaduct, foot chase in progress.",
        "SWAT VASQUEZ: Tactical perimeter tight around Broadway warehouse breaking and entering.",
        "ALAMEDA K9: K9 unit tracking burglary suspects hopping rooftops near 7th & Alameda.",
    )
    private val DTLA_FIRE_LINES = listOf(
        "LAFD COLE: Truck 9 raising aerial ladder at 7th & Figueroa tower alarm.",
        "BATT CHIEF 1: Primary search clear on Little Tokyo loft, overhauling.",
        "USAR 88 DTLA: Elevator rescue cleared near Bunker Hill Grand Ave plaza.",
        "LAFD COLE: Working high-rise fire at 7th & Figueroa, flames venting from 4th floor windows.",
        "BATT CHIEF 1: Greater alarm commercial structure fire on Broadway, defensive operations ordered.",
        "BATT-1 REYES: Waterflow sprinkler alarm with smoke charged in 3rd floor lofts on Broadway.",
    )
    private val DTLA_EMS_LINES = listOf(
        "TRAUMA DIAZ: LAC-USC Trauma Bay 2 ready for I-10 East MVA, ETA 4 minutes.",
        "GOOD SAM ER: Good Samaritan ER patch for DTLA Code 2 patient, vitals stable.",
        "DTLA CODE 3: Rescue 3 & Engine 3 responding to Pershing Square Metro portal.",
    )
    private val DTLA_URBAN_LINES = listOf(
        "LADOT OPS: Metro A-Line train clearing Washington Blvd & Alameda crossing.",
        "I-10 / 110 CHP: Heavy merge slowdown through Downtown Four-Level interchange.",
        "NWS DTLA WX: Downtown LA skyline visibility steady, LAX jets descending west.",
    )

    // === HOLLYWOOD CHATTER ===
    private val HWD_POLICE_LINES = listOf(
        "LAPD MORALES: 6A14 Hollywood unit clearing Hollywood Blvd & Highland crowd.",
        "DET. ALUOTTO: Hollywood Detectives rolling past 6501 Fountain Ave on follow-up.",
        "SUNSET STRIP: Patrol checking Sunset & Vine nightlife surge, units Code 4.",
        "LAPD MORALES: High speed pursuit westbound on Hollywood Blvd at 85 mph, traffic clearing.",
        "SUNSET STRIP: 459 commercial burglary alarm ringing at nightclub supply depot, 1A64 on scene.",
        "HLYWD & VINE: Smashed display window at Hollywood retail outlet, suspects fleeing west in silver coupe.",
    )
    private val HWD_TACTICAL_LINES = listOf(
        "SWAT VASQUEZ: Metro K9 unit staging off Cahuenga Blvd & Selma Ave.",
        "AIR-10 LAPD: Overhead US-101 Hollywood Freeway Nitesun orbit near Gower St.",
        "BOWL PERIMTR: Traffic & K9 sweep active outside Hollywood Bowl shell.",
        "AIR-10 LAPD: Tracking 10-80 pursuit weaving through Hollywood Hills canyons above Franklin Ave.",
        "SWAT VASQUEZ: Metro K9 deployed into commercial warehouse following rooftop break-in on Cahuenga.",
    )
    private val HWD_FIRE_LINES = listOf(
        "LAFD COLE: LAFD Station 27 Task Force rolling out on Cole Ave toward Sunset.",
        "ENGINE 82 HW: Engine 82 checking commercial alarm at Melrose Ave & La Brea.",
        "RUNYON BRUSH: Battalion 5 scouting trailhead brush haze in Runyon Canyon.",
        "LAFD STA-27: Greater alarm structure fire on Cahuenga Blvd, flames through roof of commercial strip.",
        "ENGINE 82 HW: Working fire in commercial business on Melrose Ave, Truck 82 laddering the roof.",
    )
    private val HWD_EMS_LINES = listOf(
        "MEDCOM NORA: Rescue 27 responding Code 3 to Hollywood Blvd & Vine St.",
        "RA-82 SUNSET: Rescue 82 clearing Sunset & Western, transporting Code 2.",
        "CEDARS TRMA: Cedars-Sinai Trauma standby for US-101 southbound Cahuenga MVA.",
    )
    private val HWD_URBAN_LINES = listOf(
        "LADOT OPS: Metro B-Line Red Line train arriving Hollywood & Vine underground.",
        "CHP 101 HLYW: US-101 Hollywood Freeway backed up past Barham & Highland.",
        "BUR/HWD TWR: Hollywood Hills helicopter corridor clear, ceiling unlimited.",
    )

    fun isOwned(save: KrappySave): Boolean = save.ownedItemIds.contains(SCANNER_ITEM_ID)

    fun resolveVisualTier(save: KrappySave): ScannerVisualTier = when {
        save.proScannerUnlocked ||
            save.dayCount >= 14L ||
            save.karma >= 120L ||
            save.totalEarned >= 1500L -> ScannerVisualTier.TIER_4_APEX

        save.dayCount >= 7L ||
            save.karma >= 65L ||
            save.totalEarned >= 700L -> ScannerVisualTier.TIER_3_PRO

        save.dayCount >= 3L ||
            save.karma >= 25L ||
            save.totalEarned >= 250L -> ScannerVisualTier.TIER_2_ENHANCED

        else -> ScannerVisualTier.TIER_1_BASIC
    }

    fun nextChannelIndex(
        currentIndex: Int,
        bankFilter: ScannerBankFilter,
        areaFilter: ScannerAreaFilter = ScannerAreaFilter.ALL,
        step: Int = 1,
    ): Int {
        val total = CHANNELS.size
        val start = currentIndex.coerceIn(0, total - 1)
        val dir = if (step >= 0) 1 else -1
        for (offset in 1..total) {
            val candidate = Math.floorMod(start + offset * dir, total)
            val ch = CHANNELS[candidate]
            if (bankFilter.matches(ch.agency) && areaFilter.matches(ch.area)) {
                return candidate
            }
        }
        // Fallback: relax bank filter within requested area
        for (offset in 1..total) {
            val candidate = Math.floorMod(start + offset * dir, total)
            if (areaFilter.matches(CHANNELS[candidate].area)) {
                return candidate
            }
        }
        return Math.floorMod(start + dir, total)
    }

    fun firstChannelInFilter(
        bankFilter: ScannerBankFilter,
        areaFilter: ScannerAreaFilter = ScannerAreaFilter.ALL,
    ): Int {
        val exact = CHANNELS.indexOfFirst { bankFilter.matches(it.agency) && areaFilter.matches(it.area) }
        if (exact >= 0) return exact
        val areaOnly = CHANNELS.indexOfFirst { areaFilter.matches(it.area) }
        if (areaOnly >= 0) return areaOnly
        val bankOnly = CHANNELS.indexOfFirst { bankFilter.matches(it.agency) }
        return if (bankOnly >= 0) bankOnly else 0
    }

    fun firstChannelInBank(bankFilter: ScannerBankFilter): Int =
        firstChannelInFilter(bankFilter, ScannerAreaFilter.ALL)

    fun computeHeatLevel(
        save: KrappySave,
        policeVisit: PoliceVisitState?,
        policeCountdownSec: Int,
        recentDisturbanceBurst: Int,
    ): Int {
        var score = 0
        if (save.karma < 0L) score += 2
        else if (save.karma < 15L) score += 1
        if (save.hygiene < 25.0) score += 1
        if (recentDisturbanceBurst > 0) score += 2
        if (policeVisit != null) score += 2
        else if (policeCountdownSec in 1..10) score += 2
        else if (policeCountdownSec in 11..20) score += 1
        return score.coerceIn(0, 5)
    }

    private val NON_SPEECH_PREFIXES = listOf(
        "SCAN ",
        "HOLD ",
        "TUNED ",
        "PRESET ",
        "RESUMED ",
        "SCANNER OFF",
        "SCANNER READY",
        "SCANNER ARMED",
        "SCANNER ONLINE",
        "LOW BATT",
        "LOCKED:",
        "WARN:",
        "SKID ",
        "DTLA ",
        "HWD ",
        "ALL ",
    )

    /**
     * Returns true only for real radio dispatch traffic (never quiet channels, scan banners, or power/status text).
     */
    fun shouldSpeakTransmission(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val upper = trimmed.uppercase()
        if (upper.contains("QUIET")) return false
        if (NON_SPEECH_PREFIXES.any { upper.startsWith(it) }) return false
        // Bank/zone switch lines like "SKID ALL • CH-02 ..." contain " • " without a dispatch colon
        if (trimmed.contains(" • ") && !trimmed.contains(":")) return false
        return true
    }

    /**
     * Strips channel codes ([CH-02]) and leading station/channel prefixes ("LAPD MORALES:")
     * so TTS speaks only the dispatch information itself without reading channel names.
     */
    fun formatTransmissionForSpeech(raw: String, channel: ScannerChannel? = null): String {
        var text = raw.trim()
        if (text.isEmpty()) return ""
        // Strip leading bracketed channel tags like "[CH-02] "
        text = text.replace(Regex("^\\[[^\\]]+\\]\\s*"), "")
        // Strip leading station/channel callsign before the first colon (e.g. "LAPD MORALES: ")
        val colonIdx = text.indexOf(':')
        if (colonIdx in 1..36) {
            val afterColon = text.substring(colonIdx + 1).trim()
            if (afterColon.isNotEmpty()) {
                text = afterColon
            }
        }
        // Strip explicit channel code / band label if still prefixed
        if (channel != null) {
            val prefixesToStrip = listOf(channel.code, channel.bandLabel, channel.dispatcherName)
            for (p in prefixesToStrip) {
                if (p.isNotBlank() && text.startsWith(p, ignoreCase = true)) {
                    text = text.substring(p.length).trimStart(' ', ':', '-', '•', ',')
                }
            }
        }
        return text.trim()
    }

    fun tickScanner(
        prev: PoliceScannerState,
        save: KrappySave,
        isSleeping: Boolean,
        policeVisit: PoliceVisitState?,
        policeCountdownSec: Int,
        doorDashVisit: DoorDashVisitState?,
        doorDashCountdownSec: Int,
        recentDisturbanceBurst: Int,
        tickCount: Long,
        random: Random = Random.Default,
    ): PoliceScannerState {
        val owned = isOwned(save) || save.proScannerUnlocked
        if (!owned) {
            return prev.copy(
                isOwned = false,
                isPowerOn = false,
                isLockedOnThreat = false,
                carrierHangTicks = 0,
                quietTicksRemaining = 0,
                patrolEtaSec = null,
                deliveryEtaSec = null,
                activeServiceAlert = null,
                threatBlips = emptyList(),
                currentTransmission = "SCANNER READY IN PAWN DEPOT (FREE)",
            )
        }

        val effectiveManualOff = save.scannerManualPowerOff || prev.manualPowerOff
        // Once the Pro Battery upgrade is purchased, the scanner stays powered ON permanently
        // unless the user manually toggled power OFF.
        val effectivePowerOn = if (save.proScannerUnlocked) {
            !effectiveManualOff
        } else {
            prev.isPowerOn
        }

        // Recharge or drain battery (Pro Battery upgrade grants permanent 100% infinite power)
        val nextBattery = if (save.proScannerUnlocked) {
            100.0
        } else if (effectivePowerOn) {
            (prev.battery - BATTERY_DRAIN_PER_SEC).coerceIn(0.0, 100.0)
        } else {
            val rate = if (isSleeping) BATTERY_SLEEP_CHARGE_PER_SEC else BATTERY_CHARGE_PER_SEC
            (prev.battery + rate).coerceIn(0.0, 100.0)
        }

        if (!save.proScannerUnlocked && effectivePowerOn && nextBattery <= 0.5) {
            return prev.copy(
                isOwned = true,
                isPowerOn = false,
                manualPowerOff = false,
                isTtsSpeaking = false,
                battery = 0.0,
                isLockedOnThreat = false,
                carrierHangTicks = 0,
                quietTicksRemaining = 0,
                patrolEtaSec = null,
                deliveryEtaSec = null,
                activeServiceAlert = null,
                threatBlips = emptyList(),
                severity = ScannerAlertSeverity.ADVISORY,
                currentTransmission = "LOW BATT — RECHARGING CELL...",
                squelchOpenSeq = prev.squelchOpenSeq + 1L,
            )
        }

        val heat = computeHeatLevel(save, policeVisit, policeCountdownSec, recentDisturbanceBurst)

        if (!effectivePowerOn) {
            val battLabel = if (save.proScannerUnlocked) "INF" else "${nextBattery.toInt()}%"
            return prev.copy(
                isOwned = true,
                isPowerOn = false,
                manualPowerOff = effectiveManualOff,
                isTtsSpeaking = false,
                battery = nextBattery,
                heatLevel = heat,
                isLockedOnThreat = false,
                carrierHangTicks = 0,
                quietTicksRemaining = 0,
                patrolEtaSec = null,
                deliveryEtaSec = null,
                activeServiceAlert = null,
                threatBlips = emptyList(),
                severity = ScannerAlertSeverity.ROUTINE,
                currentTransmission = "SCANNER OFF • BATT $battLabel",
            )
        }

        // Tactical threat & event detection beyond normal line of sight (around Krappy's 240 E 6th Skid Row spot)
        val patrolEta = if (policeVisit == null && !isSleeping && policeCountdownSec in 1..EARLY_WARNING_WINDOW_SEC) {
            policeCountdownSec
        } else {
            null
        }
        val deliveryEta = if (doorDashVisit == null && policeVisit == null && !isSleeping && doorDashCountdownSec in 1..8) {
            doorDashCountdownSec
        } else {
            null
        }

        val weather = WeatherType.fromRaw(save.weather)
        val shouldLock = policeVisit != null || patrolEta != null || recentDisturbanceBurst > 0
        val holdForTts = prev.isTtsSpeaking && !shouldLock

        val justDeliveryArriving = !holdForTts && deliveryEta != null && prev.deliveryEtaSec == null
        var nextHang = if (holdForTts) {
            prev.carrierHangTicks.coerceAtLeast(1)
        } else {
            (prev.carrierHangTicks - 1).coerceAtLeast(0)
        }
        var nextQuiet = if (holdForTts) {
            0
        } else {
            (prev.quietTicksRemaining - 1).coerceAtLeast(0)
        }

        val justDroppedCarrier = !shouldLock && !holdForTts && prev.carrierHangTicks == 1 && nextHang == 0
        if (justDroppedCarrier) {
            nextQuiet = random.nextInt(3, 10)
        }

        // Do NOT change channel while TTS is actively speaking!
        val nextChannelIdx = when {
            shouldLock -> POLICE_URGENT_CHANNEL_IDX
            holdForTts -> prev.channelIndex.coerceIn(0, CHANNELS.lastIndex)
            justDeliveryArriving -> CURB_DELIVERY_CHANNEL_IDX
            nextHang > 0 -> prev.channelIndex.coerceIn(0, CHANNELS.lastIndex)
            prev.isHoldActive -> prev.channelIndex.coerceIn(0, CHANNELS.lastIndex)
            else -> nextChannelIndex(prev.channelIndex, prev.bankFilter, prev.areaFilter, step = 1)
        }

        val ch = CHANNELS[nextChannelIdx]
        val scanTickBump = if (!shouldLock && !holdForTts && nextHang == 0 && !prev.isHoldActive && nextChannelIdx != prev.channelIndex) {
            1L
        } else {
            0L
        }

        val justEnteredEarlyWarning = patrolEta != null && prev.patrolEtaSec == null
        val justStartedVisit = policeVisit != null && !prev.isLockedOnThreat
        val justDetectedNoise = recentDisturbanceBurst > 0 && prev.severity != ScannerAlertSeverity.WARNING
        val activityChance = when {
            heat >= 3 -> 0.58f
            weather == WeatherType.STORM -> 0.52f
            prev.isHoldActive -> 0.34f
            else -> 0.46f
        }
        val readyForNewCarrier = !shouldLock && !holdForTts && nextHang == 0 && nextQuiet == 0 &&
            random.nextFloat() < activityChance

        var nextText = prev.currentTransmission
        var nextTxTick = prev.transmissionTick
        var nextSquelch = prev.squelchOpenSeq
        var nextQuindar = prev.quindarBeepSeq
        var nextServiceAlert = prev.activeServiceAlert

        when {
            justStartedVisit && policeVisit != null -> {
                nextText = if (policeVisit.isSwatRaid) {
                    "SHOTS-SWAT: ${policeVisit.officerName} STACKED ON 240 E 6TH ST DOOR!"
                } else {
                    "10-4, ${policeVisit.officerName} AT 240 E 6TH ST DOOR! HANDS UP."
                }
                nextTxTick = tickCount
                nextSquelch += 1L
                nextQuindar += 1L
                nextHang = CARRIER_HANG_DURATION_TICKS
                nextQuiet = 0
                nextServiceAlert = null
            }
            policeVisit != null -> {
                nextText = "LOCKED: ${policeVisit.officerName} • ${policeVisit.secondsRemaining}s WINDOW"
                nextHang = 2
                nextQuiet = 0
            }
            justEnteredEarlyWarning && patrolEta != null -> {
                nextText = "LAPD MORALES: Unit turning off San Julian onto 240 E 6th St — ETA ${patrolEta}s!"
                nextTxTick = tickCount
                nextSquelch += 1L
                nextQuindar += 1L
                nextHang = CARRIER_HANG_DURATION_TICKS
                nextQuiet = 0
                nextServiceAlert = null
            }
            patrolEta != null -> {
                nextText = "WARN: LAPD UNIT INBOUND ${patrolEta}s • E 6TH ST!"
                nextHang = 2
                nextQuiet = 0
            }
            justDetectedNoise -> {
                nextText = "911 CALL: Crash & racket reported at 240 E 6th St! LAPD ETA accelerating."
                nextTxTick = tickCount
                nextSquelch += 1L
                nextQuindar += 1L
                nextHang = CARRIER_HANG_DURATION_TICKS
                nextQuiet = 0
                nextServiceAlert = null
            }
            holdForTts -> {
                // Keep active transmission pinned until TTS finishes speaking
                nextHang = nextHang.coerceAtLeast(1)
            }
            justDeliveryArriving && deliveryEta != null -> {
                nextText = "LADOT OPS: Door Smash e-bike turning onto E 6th St, ETA ${deliveryEta}s."
                nextTxTick = tickCount
                nextSquelch += 1L
                nextHang = CARRIER_HANG_DURATION_TICKS
                nextQuiet = 0
                nextServiceAlert = "SMASHER ${deliveryEta}s"
            }
            readyForNewCarrier -> {
                nextText = pickContextChatter(save, weather, heat, ch, random)
                nextTxTick = tickCount
                nextSquelch += 1L
                nextHang = random.nextInt(3, 6)
                nextQuiet = 0
                nextServiceAlert = when (ch.agency) {
                    ScannerAgency.FIRE -> "LAFD ${ch.code}"
                    ScannerAgency.AMBULANCE -> "RESC ${ch.code}"
                    else -> null
                }
            }
            nextHang == 0 -> {
                nextServiceAlert = null
                if (justDroppedCarrier || (nextQuiet > 0 && tickCount % 3L == 0L)) {
                    nextText = if (prev.isHoldActive) {
                        "HOLD ${ch.code} (${ch.area.shortTag}) • QUIET..."
                    } else {
                        "SCAN ${prev.areaFilter.shortTag}/${prev.bankFilter.shortTag} • QUIET..."
                    }
                }
            }
        }

        val severity = when {
            policeVisit != null || (patrolEta != null && patrolEta <= 5) -> ScannerAlertSeverity.LOCKED
            patrolEta != null || recentDisturbanceBurst > 0 -> ScannerAlertSeverity.WARNING
            deliveryEta != null || weather == WeatherType.STORM ||
                ch.agency == ScannerAgency.FIRE || ch.agency == ScannerAgency.AMBULANCE -> ScannerAlertSeverity.ADVISORY
            else -> ScannerAlertSeverity.ROUTINE
        }

        val blips = buildList {
            if (policeVisit != null) {
                add(
                    ScannerThreatBlip(
                        id = "blip_cop_door",
                        label = policeVisit.officerName,
                        bearingSide = 1,
                        distanceNorm = 0.05f,
                        isHostile = true,
                    ),
                )
            } else if (patrolEta != null) {
                add(
                    ScannerThreatBlip(
                        id = "blip_cop_inbound",
                        label = "LAPD ${patrolEta}s",
                        bearingSide = 1,
                        distanceNorm = (patrolEta / EARLY_WARNING_WINDOW_SEC.toFloat()).coerceIn(0.12f, 1f),
                        isHostile = true,
                    ),
                )
            }
            if (deliveryEta != null) {
                add(
                    ScannerThreatBlip(
                        id = "blip_dash_inbound",
                        label = "SMASHER ${deliveryEta}s",
                        bearingSide = -1,
                        distanceNorm = (deliveryEta / 8f).coerceIn(0.15f, 1f),
                        isHostile = false,
                    ),
                )
            }
            if (recentDisturbanceBurst > 0) {
                add(
                    ScannerThreatBlip(
                        id = "blip_noise_alert",
                        label = "6TH ST ALERT",
                        bearingSide = 0,
                        distanceNorm = 0.3f,
                        isHostile = true,
                    ),
                )
            }
            if (nextHang > 0 && ch.agency == ScannerAgency.FIRE) {
                add(
                    ScannerThreatBlip(
                        id = "blip_fire_run",
                        label = if (ch.area == ScannerAreaFilter.HOLLYWOOD) "LAFD ENG-27" else "LAFD ENG-9",
                        bearingSide = -1,
                        distanceNorm = 0.45f,
                        isHostile = false,
                    ),
                )
            } else if (nextHang > 0 && ch.agency == ScannerAgency.AMBULANCE) {
                add(
                    ScannerThreatBlip(
                        id = "blip_ems_run",
                        label = if (ch.area == ScannerAreaFilter.HOLLYWOOD) "LAFD RA-27" else "LAFD RA-9",
                        bearingSide = -1,
                        distanceNorm = 0.50f,
                        isHostile = false,
                    ),
                )
            }
        }

        val nextLastDispatch = if (shouldSpeakTransmission(nextText)) {
            nextText
        } else {
            prev.lastDispatchTransmission
        }

        return prev.copy(
            isOwned = true,
            isPowerOn = effectivePowerOn,
            manualPowerOff = effectiveManualOff,
            battery = nextBattery,
            channelIndex = nextChannelIdx,
            carrierHangTicks = nextHang,
            quietTicksRemaining = nextQuiet,
            isLockedOnThreat = shouldLock,
            heatLevel = heat,
            patrolEtaSec = patrolEta,
            deliveryEtaSec = deliveryEta,
            activeServiceAlert = nextServiceAlert,
            severity = severity,
            currentTransmission = nextText,
            lastDispatchTransmission = nextLastDispatch,
            transmissionTick = nextTxTick,
            squelchOpenSeq = nextSquelch,
            quindarBeepSeq = nextQuindar,
            scanTickSeq = prev.scanTickSeq + scanTickBump,
            threatBlips = blips,
        )
    }

    private fun pickContextChatter(
        save: KrappySave,
        weather: WeatherType,
        heat: Int,
        ch: ScannerChannel,
        random: Random,
    ): String {
        val candidates = when (ch.area) {
            ScannerAreaFilter.SKID_ROW, ScannerAreaFilter.ALL -> when (ch.agency) {
                ScannerAgency.POLICE -> SKID_POLICE_LINES.toMutableList().apply {
                    if (heat >= 3) add("LAPD MORALES: High-priority BOLO circling 6th St & San Julian, lay low!")
                    if (save.hygiene < 30.0) add("DET. ALUOTTO: Wellness check flagged on 1st-floor unit at 240 E 6th St.")
                    if (save.windowCondition < 50.0) add("E 6TH ST BEAT: Report of shattered front glass at 240 E 6th St.")
                    if (save.doorCondition < 50.0) add("LAPD CTRL-1: Kicked-in entry door logged at 240 E 6th St.")
                }
                ScannerAgency.TACTICAL -> SKID_TACTICAL_LINES.toMutableList().apply {
                    if (heat >= 3) add("SWAT VASQUEZ: Metro SWAT team circling Wall St & E 6th St, stay dark.")
                    if (save.coins >= 100L) add("SWAT BREACH: Word on 6th St says someone's holding heavy street cash.")
                }
                ScannerAgency.FIRE -> SKID_FIRE_LINES.toMutableList().apply {
                    when (weather) {
                        WeatherType.STORM -> add("LAFD COLE: Downed LADWP line arcing on E 6th St, Engine 9 en route.")
                        WeatherType.SMOG -> add("BATT-1 REYES: Heavy Skid Row haze advisory off Alameda St, Truck 9 standby.")
                        else -> Unit
                    }
                }
                ScannerAgency.AMBULANCE -> SKID_EMS_LINES.toMutableList().apply {
                    when (weather) {
                        WeatherType.RAIN, WeatherType.STORM -> add("MEDCOM NORA: Wet road MVA at 6th & Central Ave, Rescue 9 rolling.")
                        else -> Unit
                    }
                    if (save.hunger < 20.0 || save.energy < 20.0) {
                        add("RA-9 SKID RW: Exhaustion call two blocks down San Julian near 6th St.")
                    }
                }
                ScannerAgency.URBAN -> SKID_URBAN_LINES.toMutableList().apply {
                    when (weather) {
                        WeatherType.STORM -> add("CENTRAL EOC: Flash street runoff pooling outside 240 E 6th St.")
                        WeatherType.SMOG -> add("CENTRAL EOC: Stage-1 Basin smog haze — keep 6th St windows sealed.")
                        else -> Unit
                    }
                }
            }

            ScannerAreaFilter.DTLA -> when (ch.agency) {
                ScannerAgency.POLICE -> DTLA_POLICE_LINES
                ScannerAgency.TACTICAL -> DTLA_TACTICAL_LINES
                ScannerAgency.FIRE -> DTLA_FIRE_LINES
                ScannerAgency.AMBULANCE -> DTLA_EMS_LINES
                ScannerAgency.URBAN -> DTLA_URBAN_LINES.toMutableList().apply {
                    when (weather) {
                        WeatherType.STORM -> add("NWS DTLA WX: Heavy SoCal squall crossing Downtown LA towers.")
                        WeatherType.SUNNY -> add("PERSHING SQ: Bright DTLA sun over Broadway & Grand Central Market.")
                        else -> Unit
                    }
                }
            }

            ScannerAreaFilter.HOLLYWOOD -> when (ch.agency) {
                ScannerAgency.POLICE -> HWD_POLICE_LINES
                ScannerAgency.TACTICAL -> HWD_TACTICAL_LINES
                ScannerAgency.FIRE -> HWD_FIRE_LINES.toMutableList().apply {
                    if (weather == WeatherType.SUNNY || weather == WeatherType.SMOG) {
                        add("RUNYON BRUSH: Brush patrol watching dry scrub above Hollywood Blvd.")
                    }
                }
                ScannerAgency.AMBULANCE -> HWD_EMS_LINES
                ScannerAgency.URBAN -> HWD_URBAN_LINES.toMutableList().apply {
                    if (weather == WeatherType.RAIN || weather == WeatherType.STORM) {
                        add("CHP 101 HLYW: Slick lanes through Cahuenga Pass on US-101 Southbound.")
                    }
                }
            }
        }

        val line = candidates[random.nextInt(candidates.size)]
        return if (line.startsWith(ch.code)) line else "[${ch.code}] $line"
    }
}
