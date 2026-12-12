package com.example.model

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class AerosolColor(
    val index: Int,
    val name: String,
    val hex: String,
    val color: Color,
)

object CustomGraffitiPalette {
    val COLORS = listOf(
        AerosolColor(0, "Eraser", "#00000000", Color.Transparent),
        AerosolColor(1, "Acid Magenta", "#FF1493", Color(0xFFFF1493)),
        AerosolColor(2, "Aerosol Crimson", "#FF1744", Color(0xFFFF1744)),
        AerosolColor(3, "Sunset Orange", "#FF6D00", Color(0xFFFF6D00)),
        AerosolColor(4, "Chrome Gold", "#FFD700", Color(0xFFFFD700)),
        AerosolColor(5, "Toxic Lime", "#76FF03", Color(0xFF76FF03)),
        AerosolColor(6, "Kryptonite Green", "#00E676", Color(0xFF00E676)),
        AerosolColor(7, "Cyber Cyan", "#00E5FF", Color(0xFF00E5FF)),
        AerosolColor(8, "Chavez Blue", "#2979FF", Color(0xFF2979FF)),
        AerosolColor(9, "Skid Row Violet", "#7C4DFF", Color(0xFF7C4DFF)),
        AerosolColor(10, "Neon Lilac", "#E040FB", Color(0xFFE040FB)),
        AerosolColor(11, "Krylon White", "#FFFFFF", Color(0xFFFFFFFF)),
        AerosolColor(12, "Chrome Silver", "#B0BEC5", Color(0xFFB0BEC5)),
        AerosolColor(13, "Rust Amber", "#FFAB00", Color(0xFFFFAB00)),
        AerosolColor(14, "Asphalt Slate", "#37474F", Color(0xFF37474F)),
        AerosolColor(15, "Tar Black", "#121212", Color(0xFF121212)),
    )

    fun getColor(index: Int): Color {
        return COLORS.getOrNull(index)?.color ?: Color.Transparent
    }

    fun getHex(index: Int): String {
        return COLORS.getOrNull(index)?.hex ?: "#00000000"
    }

    fun findIndexByHex(hex: String): Int {
        val upper = hex.uppercase()
        val found = COLORS.indexOfFirst { it.hex.uppercase() == upper }
        return if (found >= 0) found else 1
    }
}

data class CustomGraffitiDesign(
    val id: String, // Prefix: "custom_"
    val name: String,
    val gridSize: Int = 12,
    val pixels: List<Int>, // 144 items (0..15)
    val hasDrips: Boolean = true,
    val aerosolMist: Boolean = true,
    val cost: Long = 25L,
    val streetCredBonus: Long = 50L,
    val primaryColorHex: String = "#FF1744",
    val secondaryColorHex: String = "#FFD700",
) {
    init {
        require(gridSize == 12) { "Custom graffiti grid size must be 12" }
        require(pixels.size == 144) { "Custom graffiti pixels must have 144 elements" }
    }

    fun getPixel(x: Int, y: Int): Int {
        if (x !in 0 until gridSize || y !in 0 until gridSize) return 0
        return pixels[y * gridSize + x]
    }

    fun encodeGridToString(): String {
        val sb = java.lang.StringBuilder(144)
        for (p in pixels) {
            val nibble = p.coerceIn(0, 15)
            sb.append(Integer.toHexString(nibble))
        }
        return sb.toString()
    }

    fun dominantColors(): Pair<String, String> {
        val counts = mutableMapOf<Int, Int>()
        for (p in pixels) {
            if (p != 0) {
                counts[p] = (counts[p] ?: 0) + 1
            }
        }
        val sorted = counts.entries.sortedByDescending { it.value }.map { it.key }
        val primIdx = sorted.getOrNull(0) ?: 2
        val secIdx = sorted.getOrNull(1) ?: (if (primIdx == 4) 2 else 4)
        return CustomGraffitiPalette.getHex(primIdx) to CustomGraffitiPalette.getHex(secIdx)
    }

    companion object {
        const val GRID_SIZE = 12
        const val TOTAL_PIXELS = 144
        const val ID_PREFIX = "custom_"

        fun decodeGridFromString(hexString: String): List<Int> {
            val list = mutableListOf<Int>()
            for (i in 0 until TOTAL_PIXELS) {
                if (i < hexString.length) {
                    val c = hexString[i]
                    val value = c.digitToIntOrNull(16) ?: 0
                    list.add(value.coerceIn(0, 15))
                } else {
                    list.add(0)
                }
            }
            return list
        }

        fun empty(id: String = "custom_draft", name: String = "My Tag"): CustomGraffitiDesign {
            return CustomGraffitiDesign(
                id = id,
                name = name,
                gridSize = GRID_SIZE,
                pixels = List(TOTAL_PIXELS) { 0 },
                hasDrips = true,
                aerosolMist = true,
                cost = 25L,
                streetCredBonus = 50L,
                primaryColorHex = "#FF1744",
                secondaryColorHex = "#FFD700",
            )
        }
    }
}

object CustomGraffitiTemplates {
    // 12x12 templates using 1-char hex digits: '0' for transparent, '1'..'F' for colors
    private val SKULL_ART = """
        000000000000
        000222222000
        002BBBBBB200
        02BB0B0BBB20
        02BB0B0BBB20
        02BBBBBBBB20
        002BBBBBB200
        000222222000
        0002B2B2B200
        0002B2B2B200
        000022220000
        000000000000
    """.trimIndent().replace("\n", "").trim()

    private val CROWN_ART = """
        000000000000
        040004000400
        044004404400
        04B404B44B40
        04BB44BB4BB4
        04BBBBBBBBB4
        004BBBBBBB40
        0044BBBBB440
        000444444400
        000424242400
        000444444400
        000000000000
    """.trimIndent().replace("\n", "").trim()

    private val GHOST_ART = """
        000077770000
        0007BBBB7000
        007BBBBBB700
        07BB0BB0BB70
        07BB0BB0BB70
        07BBBBBBBB70
        07BBBBBBBB70
        07BBBBBBBB70
        07BBBBBBBB70
        07B77B77B770
        077077077000
        000000000000
    """.trimIndent().replace("\n", "").trim()

    private val BOLT_ART = """
        000000440000
        000004440000
        000044400000
        000444000000
        004444444400
        000004440000
        000044400000
        000444000000
        004440000000
        044400000000
        044000000000
        040000000000
    """.trimIndent().replace("\n", "").trim()

    private val FIRE_ART = """
        000000300000
        000003300000
        000303430000
        003303443000
        0034334B4300
        034B444BB430
        034BB44BB430
        034BB44BB430
        0234BBBB4320
        022344443220
        002222222200
        000000000000
    """.trimIndent().replace("\n", "").trim()

    private val HEART_ART = """
        000000000000
        002220022200
        021112021112
        211BB1211112
        211B11111112
        211111111112
        021111111120
        002111111200
        000211112000
        000021120000
        000002200000
        000000000000
    """.trimIndent().replace("\n", "").trim()

    private val PEACE_ART = """
        000066660000
        006677776600
        067776677760
        067766667760
        677676676776
        676776677676
        676776677676
        677666666776
        067776677760
        067776677760
        006677776600
        000066660000
    """.trimIndent().replace("\n", "").trim()

    private val DOGG_ART = """
        000000000000
        00EE0000EE00
        0EEEE00EEEE0
        0EEBEEEEBEE0
        0EE0EEEE0EE0
        0EEEEEEEEEE0
        00EEE00EEE00
        000E3333E000
        000E3223E000
        0000EEEE0000
        000444444000
        000000000000
    """.trimIndent().replace("\n", "").trim()

    val STARTER_PRESETS: List<CustomGraffitiDesign> = listOf(
        CustomGraffitiDesign(
            id = "custom_preset_skull",
            name = "DTLA SKULL",
            pixels = CustomGraffitiDesign.decodeGridFromString(SKULL_ART),
            hasDrips = true,
            aerosolMist = true,
            cost = 25L,
            streetCredBonus = 55L,
            primaryColorHex = "#FF1744",
            secondaryColorHex = "#FFFFFF",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_crown",
            name = "STREET CROWN",
            pixels = CustomGraffitiDesign.decodeGridFromString(CROWN_ART),
            hasDrips = true,
            aerosolMist = true,
            cost = 35L,
            streetCredBonus = 70L,
            primaryColorHex = "#FFD700",
            secondaryColorHex = "#FF1744",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_ghost",
            name = "NEON GHOST",
            pixels = CustomGraffitiDesign.decodeGridFromString(GHOST_ART),
            hasDrips = false,
            aerosolMist = true,
            cost = 30L,
            streetCredBonus = 60L,
            primaryColorHex = "#00E5FF",
            secondaryColorHex = "#7C4DFF",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_bolt",
            name = "LIGHTNING BOLT",
            pixels = CustomGraffitiDesign.decodeGridFromString(BOLT_ART),
            hasDrips = false,
            aerosolMist = true,
            cost = 20L,
            streetCredBonus = 45L,
            primaryColorHex = "#FFD700",
            secondaryColorHex = "#FF6D00",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_fire",
            name = "WILD FIRE",
            pixels = CustomGraffitiDesign.decodeGridFromString(FIRE_ART),
            hasDrips = true,
            aerosolMist = true,
            cost = 40L,
            streetCredBonus = 75L,
            primaryColorHex = "#FF6D00",
            secondaryColorHex = "#FFD700",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_heart",
            name = "STREET HEART",
            pixels = CustomGraffitiDesign.decodeGridFromString(HEART_ART),
            hasDrips = true,
            aerosolMist = true,
            cost = 25L,
            streetCredBonus = 50L,
            primaryColorHex = "#FF1493",
            secondaryColorHex = "#FF1744",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_peace",
            name = "PEACE SIGN",
            pixels = CustomGraffitiDesign.decodeGridFromString(PEACE_ART),
            hasDrips = false,
            aerosolMist = true,
            cost = 30L,
            streetCredBonus = 55L,
            primaryColorHex = "#00E676",
            secondaryColorHex = "#00E5FF",
        ),
        CustomGraffitiDesign(
            id = "custom_preset_dogg",
            name = "LA DOGG",
            pixels = CustomGraffitiDesign.decodeGridFromString(DOGG_ART),
            hasDrips = true,
            aerosolMist = true,
            cost = 45L,
            streetCredBonus = 80L,
            primaryColorHex = "#37474F",
            secondaryColorHex = "#FFD700",
        ),
    )
}

object CustomGraffitiStore {
    private const val PREFS_NAME = "krappy_custom_graffiti_v1"
    private const val KEY_DESIGNS_JSON = "custom_designs_list_json"
    private const val KEY_ACTIVE_DRAFT = "active_custom_draft"

    private val designsMap = mutableMapOf<String, CustomGraffitiDesign>()
    private var initialized = false

    init {
        // Pre-populate with starter templates
        for (preset in CustomGraffitiTemplates.STARTER_PRESETS) {
            designsMap[preset.id] = preset
        }
    }

    fun init(context: Context) {
        if (initialized) return
        loadFromPrefs(context)
        initialized = true
    }

    @Synchronized
    fun getAllDesigns(): List<CustomGraffitiDesign> {
        return designsMap.values.toList()
    }

    @Synchronized
    fun getDesign(tagId: String): CustomGraffitiDesign? {
        val existing = designsMap[tagId]
        if (existing != null) return existing

        // Check if tagId embeds grid information: "custom_enc_{name}_{hasDrips}_{mist}_{144hex}"
        if (tagId.startsWith("custom_enc_")) {
            val parts = tagId.split("_")
            if (parts.size >= 5) {
                val name = parts[2].replace("-", " ")
                val hasDrips = parts[3] == "1"
                val mist = parts[4] == "1"
                val hex = parts.getOrNull(5) ?: ""
                val decoded = CustomGraffitiDesign(
                    id = tagId,
                    name = name,
                    pixels = CustomGraffitiDesign.decodeGridFromString(hex),
                    hasDrips = hasDrips,
                    aerosolMist = mist,
                )
                designsMap[tagId] = decoded
                return decoded
            }
        }

        // Fallback: check starter templates by ID or suffix
        val matchPreset = CustomGraffitiTemplates.STARTER_PRESETS.firstOrNull { it.id == tagId || tagId.endsWith(it.id.removePrefix("custom_")) }
        if (matchPreset != null) {
            designsMap[tagId] = matchPreset
            return matchPreset
        }

        return null
    }

    @Synchronized
    fun saveDesign(context: Context?, design: CustomGraffitiDesign) {
        val (prim, sec) = design.dominantColors()
        val finalized = design.copy(
            primaryColorHex = prim,
            secondaryColorHex = sec,
        )
        designsMap[finalized.id] = finalized
        if (context != null) {
            persistToPrefs(context)
        }
    }

    @Synchronized
    fun deleteDesign(context: Context?, tagId: String): Boolean {
        // Cannot delete factory starter templates
        if (CustomGraffitiTemplates.STARTER_PRESETS.any { it.id == tagId }) return false
        val removed = designsMap.remove(tagId) != null
        if (removed && context != null) {
            persistToPrefs(context)
        }
        return removed
    }

    private fun loadFromPrefs(context: Context) {
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val jsonStr = prefs.getString(KEY_DESIGNS_JSON, null) ?: return
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id")
                val name = obj.optString("name", "Custom Tag")
                val hex = obj.optString("gridHex", "")
                val hasDrips = obj.optBoolean("hasDrips", true)
                val aerosolMist = obj.optBoolean("aerosolMist", true)
                val cost = obj.optLong("cost", 25L)
                val streetCredBonus = obj.optLong("streetCredBonus", 50L)
                val primaryColorHex = obj.optString("primaryColorHex", "#FF1744")
                val secondaryColorHex = obj.optString("secondaryColorHex", "#FFD700")

                if (id.isNotBlank()) {
                    val design = CustomGraffitiDesign(
                        id = id,
                        name = name,
                        gridSize = 12,
                        pixels = CustomGraffitiDesign.decodeGridFromString(hex),
                        hasDrips = hasDrips,
                        aerosolMist = aerosolMist,
                        cost = cost,
                        streetCredBonus = streetCredBonus,
                        primaryColorHex = primaryColorHex,
                        secondaryColorHex = secondaryColorHex,
                    )
                    designsMap[id] = design
                }
            }
        } catch (_: Exception) {
            // Graceful fallback to default in-memory templates
        }
    }

    private fun persistToPrefs(context: Context) {
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = JSONArray()
            for (design in designsMap.values) {
                val obj = JSONObject().apply {
                    put("id", design.id)
                    put("name", design.name)
                    put("gridHex", design.encodeGridToString())
                    put("hasDrips", design.hasDrips)
                    put("aerosolMist", design.aerosolMist)
                    put("cost", design.cost)
                    put("streetCredBonus", design.streetCredBonus)
                    put("primaryColorHex", design.primaryColorHex)
                    put("secondaryColorHex", design.secondaryColorHex)
                }
                arr.put(obj)
            }
            prefs.edit().putString(KEY_DESIGNS_JSON, arr.toString()).apply()
        } catch (_: Exception) {
        }
    }
}
