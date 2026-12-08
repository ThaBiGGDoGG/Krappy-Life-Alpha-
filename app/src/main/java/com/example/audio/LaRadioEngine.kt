package com.example.audio

enum class LaRadioStation(
    val callSign: String,
    val frequency: String,
    val genre: String,
    val bpm: Int,
    val bassNotesHz: FloatArray,
    val leadNotesHz: FloatArray,
    val djDropLines: List<String>,
    val accentColorHex: String,
) {
    POWER_106(
        callSign = "KPWR POWER 106",
        frequency = "105.9 FM",
        genre = "LA HIP-HOP",
        bpm = 96,
        bassNotesHz = floatArrayOf(55.0f, 55.0f, 65.41f, 49.0f, 55.0f, 55.0f, 73.42f, 65.41f),
        leadNotesHz = floatArrayOf(220.0f, 0f, 261.63f, 246.94f, 220.0f, 0f, 293.66f, 261.63f),
        djDropLines = listOf(
            "Power one oh six, Los Angeles! Where hip hop lives from Hollywood to East Sixth Street!",
            "Big Boy's neighborhood on Power one oh six! Keep them apartment windows locked!",
            "L A party mix live on K P W R one oh five point nine!",
        ),
        accentColorHex = "#FF1744",
    ),
    KDAY_935(
        callSign = "93.5 KDAY",
        frequency = "93.5 FM",
        genre = "WEST COAST G-FUNK",
        bpm = 92,
        bassNotesHz = floatArrayOf(49.0f, 49.0f, 58.27f, 65.41f, 49.0f, 49.0f, 73.42f, 65.41f),
        leadNotesHz = floatArrayOf(587.33f, 659.25f, 783.99f, 659.25f, 587.33f, 523.25f, 587.33f, 0f),
        djDropLines = listOf(
            "Ninety three five K DAY, L A's throwback hip hop and pure West Coast G Funk!",
            "Rolling through Downtown L A with ninety three five K DAY, back in the day!",
            "K DAY ninety three point five, Skid Row to Compton, keep that boombox bumpin'!",
        ),
        accentColorHex = "#FFB300",
    ),
    KROQ_1067(
        callSign = "KROQ 106.7",
        frequency = "106.7 FM",
        genre = "SOCAL ALT-ROCK",
        bpm = 132,
        bassNotesHz = floatArrayOf(82.41f, 82.41f, 98.0f, 110.0f, 82.41f, 82.41f, 123.47f, 110.0f),
        leadNotesHz = floatArrayOf(329.63f, 392.0f, 440.0f, 392.0f, 329.63f, 293.66f, 329.63f, 440.0f),
        djDropLines = listOf(
            "The world famous K ROCK, one oh six point seven, Los Angeles!",
            "K ROCK Pasadena to Downtown L A, turning up the So Cal punk and alt rock!",
            "You're locked into K R O Q one oh six seven!",
        ),
        accentColorHex = "#00E5FF",
    ),
    KJLH_1023(
        callSign = "KJLH 102.3",
        frequency = "102.3 FM",
        genre = "LA R&B & SOUL",
        bpm = 84,
        bassNotesHz = floatArrayOf(65.41f, 65.41f, 73.42f, 82.41f, 61.74f, 61.74f, 73.42f, 65.41f),
        leadNotesHz = floatArrayOf(261.63f, 329.63f, 392.0f, 493.88f, 440.0f, 392.0f, 329.63f, 293.66f),
        djDropLines = listOf(
            "Radio Free K J L H, one oh two point three FM, Inglewood and Los Angeles!",
            "Smooth R and B grooves all night on one oh two three K J L H!",
            "Keeping the block soulful on K J L H, Los Angeles!",
        ),
        accentColorHex = "#E040FB",
    ),
    KNX_971(
        callSign = "KNX NEWS",
        frequency = "97.1 FM",
        genre = "DTLA TRAFFIC & NEWS",
        bpm = 110,
        bassNotesHz = floatArrayOf(110.0f, 0f, 110.0f, 0f, 130.81f, 0f, 110.0f, 0f),
        leadNotesHz = floatArrayOf(880.0f, 0f, 659.25f, 0f, 880.0f, 0f, 783.99f, 0f),
        djDropLines = listOf(
            "K N X ninety seven one News Radio, Los Angeles. Traffic on the fives, backed up on the ten and one ten interchange.",
            "Breaking Downtown L A alert on K N X News: heavy patrol activity reported near East Sixth and San Julian.",
            "K N X Weather watch for the L A basin: smog advisory downtown with coastal breeze tonight.",
        ),
        accentColorHex = "#76FF03",
    ),
    KXLU_889(
        callSign = "KXLU 88.9",
        frequency = "88.9 FM",
        genre = "LA UNDERGROUND",
        bpm = 116,
        bassNotesHz = floatArrayOf(61.74f, 61.74f, 92.50f, 82.41f, 55.0f, 55.0f, 82.41f, 73.42f),
        leadNotesHz = floatArrayOf(369.99f, 440.0f, 493.88f, 659.25f, 587.33f, 493.88f, 440.0f, 369.99f),
        djDropLines = listOf(
            "Eighty eight point nine K X L U, Los Angeles underground beats!",
            "Late night loft frequency on K X L U eighty eight nine FM!",
            "Independent soundwaves across the L A skyline on K X L U!",
        ),
        accentColorHex = "#29B6F6",
    );

    companion object {
        fun byIndex(idx: Int): LaRadioStation {
            val all = entries
            val safe = ((idx % all.size) + all.size) % all.size
            return all[safe]
        }

        val AUDIO_CAPABLE_ITEM_IDS = setOf(
            "furn_boombox",
            "furn_stereo_deck",
            "furn_arcade_tv",
            "furn_smart_tv",
            "furn_microwave",
            "furn_box_fan",
            "furn_wall_clock",
            "furn_neon_clock",
            "furn_mini_fridge",
            "furn_crate_lamp",
            "furn_floor_lamp",
            "furn_lava_lamp",
            "furn_neon_sign",
            "furn_trash_can",
            "furn_air_mattress",
            "furn_alarm_radio",
            "furn_turntable",
            "furn_gaming_pc",
        )
    }
}
