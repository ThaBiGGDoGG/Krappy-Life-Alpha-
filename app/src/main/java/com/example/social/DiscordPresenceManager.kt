package com.example.social

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.example.model.KrappySave
import com.example.model.ShopItem
import com.example.model.WeatherType
import com.example.simulation.SurvivalEngine
import com.example.viewmodel.KrappySessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

enum class DiscordOnlineStatus(val label: String, val colorHex: Long) {
    ONLINE("Online", 0xFF23A55A),
    IDLE("Idle", 0xFFF0B232),
    DND("Do Not Disturb", 0xFFF23F43),
}

data class DiscordActivityPrefs(
    val isConnected: Boolean = false,
    val username: String = "",
    val customStatusNote: String = "",
    val onlineStatus: DiscordOnlineStatus = DiscordOnlineStatus.ONLINE,
    val showPlayingGame: Boolean = true,
    val webhookUrl: String = "",
    val autoSync: Boolean = false,
)

data class DiscordPresencePayload(
    val gameTitle: String,
    val detailsLine: String,
    val stateLine: String,
    val healthPct: Int,
    val hungerPct: Int,
    val moodPct: Int,
    val sleepPct: Int,
    val hygienePct: Int,
    val cashDollars: Long,
    val dayNumber: Long,
    val karma: Long,
    val weatherLabel: String,
    val currentItemOrGear: String,
    val statusTag: String,
    val embedColorRgb: Int,
    val activeGameMode: String = "DTLA Apartment",
    val customStatusNote: String = "",
    val onlineStatus: DiscordOnlineStatus = DiscordOnlineStatus.ONLINE,
    val showPlayingGame: Boolean = true,
    val playerHandle: String = "",
) {
    val playingHeader: String
        get() = if (showPlayingGame) {
            "Playing Krappy Life — $activeGameMode"
        } else {
            "Krappy Life Status"
        }

    val compactDiscordStatus: String
        get() {
            val customSuffix = customStatusNote.takeIf { it.isNotBlank() }?.let { " • \"$it\"" }.orEmpty()
            return "$playingHeader$customSuffix • ❤️$healthPct% Health • 🍔$hungerPct% Hunger • $currentItemOrGear • $$cashDollars (Day $dayNumber) $SHARE_HASHTAGS"
        }

    val fullShareMessage: String
        get() = buildString {
            val playerTag = playerHandle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            appendLine("🎮 **$playingHeader**$playerTag — $statusTag")
            if (customStatusNote.isNotBlank()) {
                appendLine("💬 Status: $customStatusNote")
            }
            appendLine("📍 240 E 6th St, DTLA • Day $dayNumber ($weatherLabel)")
            appendLine("❤️ Health/Energy: $healthPct%  |  🍔 Hunger: $hungerPct%  |  😄 Mood: $moodPct%")
            appendLine("😴 Sleep: $sleepPct%  |  🧼 Hygiene: $hygienePct%  |  💵 Cash: $$cashDollars  |  ⭐ Karma: $karma")
            appendLine("🎒 Item / Loadout: $currentItemOrGear")
            append(SHARE_HASHTAGS)
        }.trim()

    companion object {
        const val SHARE_HASHTAGS = "#ThaBiGGDoGG #Games #KrappyLife #GhettoSim #LoLz"
    }
}

object DiscordPresenceManager {

    private const val PREFS_NAME = "krappy_discord_prefs"
    private const val KEY_WEBHOOK_URL = "webhook_url"
    private const val KEY_AUTO_SYNC = "auto_sync"
    private const val KEY_CONNECTED = "discord_activity_connected"
    private const val KEY_USERNAME = "discord_username"
    private const val KEY_CUSTOM_STATUS = "discord_custom_status"
    private const val KEY_ONLINE_STATUS = "discord_online_status"
    private const val KEY_SHOW_PLAYING_GAME = "discord_show_playing_game"
    private const val KEY_LAST_MESSAGE_PREFIX = "last_msg_id_"
    const val DISCORD_PACKAGE = "com.discord"

    fun loadPrefs(context: Context): Pair<String, Boolean> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val url = prefs.getString(KEY_WEBHOOK_URL, "").orEmpty()
        val auto = prefs.getBoolean(KEY_AUTO_SYNC, false)
        return url to auto
    }

    fun savePrefs(context: Context, webhookUrl: String, autoSync: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEBHOOK_URL, webhookUrl.trim())
            .putBoolean(KEY_AUTO_SYNC, autoSync)
            .apply()
    }

    fun loadActivityPrefs(context: Context): DiscordActivityPrefs {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val url = prefs.getString(KEY_WEBHOOK_URL, "").orEmpty()
        val auto = prefs.getBoolean(KEY_AUTO_SYNC, false)
        val username = prefs.getString(KEY_USERNAME, "").orEmpty()
        val customNote = prefs.getString(KEY_CUSTOM_STATUS, "").orEmpty()
        val statusName = prefs.getString(KEY_ONLINE_STATUS, DiscordOnlineStatus.ONLINE.name)
        val onlineStatus = DiscordOnlineStatus.entries.firstOrNull { it.name == statusName }
            ?: DiscordOnlineStatus.ONLINE
        val showPlaying = prefs.getBoolean(KEY_SHOW_PLAYING_GAME, true)
        val connected = prefs.getBoolean(KEY_CONNECTED, false) ||
            username.isNotBlank() ||
            isValidDiscordWebhook(url)
        return DiscordActivityPrefs(
            isConnected = connected,
            username = username,
            customStatusNote = customNote,
            onlineStatus = onlineStatus,
            showPlayingGame = showPlaying,
            webhookUrl = url,
            autoSync = auto,
        )
    }

    fun saveActivityPrefs(context: Context, activityPrefs: DiscordActivityPrefs) {
        val cleanUser = activityPrefs.username.trim()
        val cleanUrl = activityPrefs.webhookUrl.trim()
        val isNowConnected = activityPrefs.isConnected ||
            cleanUser.isNotBlank() ||
            isValidDiscordWebhook(cleanUrl)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONNECTED, isNowConnected)
            .putString(KEY_USERNAME, cleanUser)
            .putString(KEY_CUSTOM_STATUS, activityPrefs.customStatusNote.trim().take(128))
            .putString(KEY_ONLINE_STATUS, activityPrefs.onlineStatus.name)
            .putBoolean(KEY_SHOW_PLAYING_GAME, activityPrefs.showPlayingGame)
            .putString(KEY_WEBHOOK_URL, cleanUrl)
            .putBoolean(KEY_AUTO_SYNC, activityPrefs.autoSync)
            .apply()

        if (isNowConnected) {
            SocialConnectionsManager.saveConnection(
                context = context,
                platform = SocialPlatform.DISCORD,
                connected = true,
                handle = cleanUser.ifBlank { "Discord Activity" },
            )
        } else {
            SocialConnectionsManager.saveConnection(
                context = context,
                platform = SocialPlatform.DISCORD,
                connected = false,
                handle = "",
            )
        }
    }

    fun disconnectActivity(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONNECTED, false)
            .putString(KEY_USERNAME, "")
            .putBoolean(KEY_AUTO_SYNC, false)
            .apply()
        SocialConnectionsManager.saveConnection(
            context = context,
            platform = SocialPlatform.DISCORD,
            connected = false,
            handle = "",
        )
    }

    fun isDiscordAppInstalled(context: Context): Boolean {
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(DISCORD_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun openDiscordApp(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(DISCORD_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null) {
            return runCatching { context.startActivity(launchIntent) }.isSuccess
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.com/app")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(webIntent) }.isSuccess
    }

    private fun messageKeyFor(webhookUrl: String): String =
        KEY_LAST_MESSAGE_PREFIX + webhookUrl.trim().hashCode().toString()

    private fun loadLastMessageId(context: Context?, webhookUrl: String): String? {
        if (context == null) return null
        val id = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(messageKeyFor(webhookUrl), null)
        return id?.takeIf { it.isNotBlank() }
    }

    private fun saveLastMessageId(context: Context?, webhookUrl: String, messageId: String?) {
        if (context == null) return
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val key = messageKeyFor(webhookUrl)
        if (messageId.isNullOrBlank()) {
            editor.remove(key)
        } else {
            editor.putString(key, messageId)
        }
        editor.apply()
    }

    fun buildPayload(
        save: KrappySave,
        session: KrappySessionState,
        catalog: List<ShopItem>,
        lastItemUsedName: String?,
        activeGameMode: String = "DTLA Apartment",
        activityPrefs: DiscordActivityPrefs? = null,
    ): DiscordPresencePayload {
        val healthPct = save.energy.roundToInt().coerceIn(0, 100)
        val hungerPct = save.hunger.roundToInt().coerceIn(0, 100)
        val moodPct = save.happiness.roundToInt().coerceIn(0, 100)
        val sleepPct = save.sleep.roundToInt().coerceIn(0, 100)
        val hygienePct = save.hygiene.roundToInt().coerceIn(0, 100)
        val weatherLabel = WeatherType.fromRaw(save.weather).label

        val itemMap = catalog.associateBy { it.id }
        val activeEatingName = session.eatingItemId?.let { itemMap[it]?.name }
        val gearName = itemMap[save.equippedAccessoryId]?.name
            ?: itemMap[save.equippedHatId]?.name
            ?: "Classic Hoodie"
        val currentItem = when {
            activeEatingName != null -> "Eating $activeEatingName"
            !lastItemUsedName.isNullOrBlank() -> "$lastItemUsedName • $gearName"
            else -> gearName
        }

        val statusTag = when {
            SurvivalEngine.isKnockedOut(save) -> "Knocked Out on E 6th St"
            session.policeVisit?.isSwatRaid == true -> "LAPD SWAT Raid at Door!"
            session.policeVisit != null -> "Wanted • ${session.policeVisit.officerName}"
            session.isSleeping -> "Catching Z's in Apt"
            healthPct < 30 || hungerPct < 25 -> "Low Health • Looking for Grub"
            else -> "Hustling on E 6th St"
        }

        val colorRgb = when {
            SurvivalEngine.isKnockedOut(save) || session.policeVisit?.isSwatRaid == true -> 0xE53935
            healthPct < 40 || hungerPct < 35 || session.policeVisit != null -> 0xFFB300
            else -> 0x4ADE80
        }

        val showPlaying = activityPrefs?.showPlayingGame ?: true
        val customNote = activityPrefs?.customStatusNote.orEmpty().trim()
        val onlineStatus = activityPrefs?.onlineStatus ?: DiscordOnlineStatus.ONLINE
        val playerHandle = activityPrefs?.username.orEmpty().trim()

        val details = buildString {
            if (showPlaying) {
                append(activeGameMode)
                append(" • ")
            }
            append(statusTag)
            append(" • Day ${save.dayCount}")
        }

        return DiscordPresencePayload(
            gameTitle = "Krappy Life",
            detailsLine = details,
            stateLine = "❤️ $healthPct% Health • 🍔 $hungerPct% Hunger • 💵 $${save.coins}",
            healthPct = healthPct,
            hungerPct = hungerPct,
            moodPct = moodPct,
            sleepPct = sleepPct,
            hygienePct = hygienePct,
            cashDollars = save.coins,
            dayNumber = save.dayCount,
            karma = save.karma,
            weatherLabel = weatherLabel,
            currentItemOrGear = currentItem,
            statusTag = statusTag,
            embedColorRgb = colorRgb,
            activeGameMode = activeGameMode,
            customStatusNote = customNote,
            onlineStatus = onlineStatus,
            showPlayingGame = showPlaying,
            playerHandle = playerHandle,
        )
    }

    fun isValidDiscordWebhook(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://discord.com/api/webhooks/") ||
            trimmed.startsWith("https://discordapp.com/api/webhooks/")
    }

    private fun jsonQuote(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private fun jsonField(name: String, value: String, inline: Boolean = true): String =
        """{"name":${jsonQuote(name)},"value":${jsonQuote(value)},"inline":$inline}"""

    fun buildWebhookJson(payload: DiscordPresencePayload): String {
        val fieldsList = mutableListOf(
            jsonField("🎮 Now Playing", if (payload.showPlayingGame) "Krappy Life (${payload.activeGameMode})" else "Krappy Life"),
            jsonField("🟢 Status", "${payload.onlineStatus.label} • ${payload.statusTag}"),
            jsonField("❤️ Health / Hunger", "${payload.healthPct}% HP • ${payload.hungerPct}% Food"),
            jsonField("💵 Cash & Karma", "$${payload.cashDollars} • ${payload.karma}★"),
            jsonField("🎒 Item / Gear", payload.currentItemOrGear),
            jsonField("🌆 Day & Weather", "Day ${payload.dayNumber} • ${payload.weatherLabel}"),
        )
        val fieldsJson = fieldsList.joinToString(",")
        val handleSuffix = payload.playerHandle.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        val title = "🎮 ${payload.playingHeader}$handleSuffix"
        val statusNoteLine = payload.customStatusNote.takeIf { it.isNotBlank() }?.let { "💬 **\"$it\"**\n" }.orEmpty()
        val description =
            "${statusNoteLine}Live player activity from **240 E 6th St, DTLA**!\n${DiscordPresencePayload.SHARE_HASHTAGS}"
        return buildString {
            append("""{"username":${jsonQuote("Krappy Life Activity")},"embeds":[{""")
            append(""""title":${jsonQuote(title)},""")
            append(""""description":${jsonQuote(description)},""")
            append(""""color":${payload.embedColorRgb},""")
            append(""""fields":[$fieldsJson],""")
            append(""""footer":{"text":${jsonQuote("Krappy Life • Live Discord Activity • ${DiscordPresencePayload.SHARE_HASHTAGS}")}}""")
            append("}]}")
        }
    }

    fun shareToDiscord(context: Context, payload: DiscordPresencePayload): Boolean {
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Playing Krappy Life — Day ${payload.dayNumber}")
            putExtra(Intent.EXTRA_TEXT, payload.fullShareMessage)
        }
        val discordDirect = Intent(baseIntent).apply {
            setPackage("com.discord")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(discordDirect)
            true
        } catch (_: ActivityNotFoundException) {
            val chooser = Intent.createChooser(baseIntent, "Share Krappy Life Status to Discord").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }.isSuccess
        }
    }

    fun copyStatusToClipboard(context: Context, statusText: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Krappy Life Discord Status", statusText))
    }

    private fun extractDiscordMessageId(responseBody: String): String? {
        val match = Regex(""""id"\s*:\s*"(\d+)"""").find(responseBody)
        return match?.groupValues?.getOrNull(1)
    }

    private fun deleteDiscordMessageBestEffort(cleanWebhookUrl: String, messageId: String) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("$cleanWebhookUrl/messages/$messageId")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 3500
                readTimeout = 3500
            }
            conn.responseCode
        } catch (_: Throwable) {
            // Ignore cleanup failure
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun pushWebhook(
        webhookUrl: String,
        payload: DiscordPresencePayload,
        context: Context? = null,
    ): Result<Unit> {
        val cleanUrl = webhookUrl.trim().trimEnd('/')
        if (!isValidDiscordWebhook(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Enter a valid https://discord.com/api/webhooks/... URL"))
        }
        val bodyJson = buildWebhookJson(payload)
        return withContext(Dispatchers.IO) {
            val existingMsgId = loadLastMessageId(context, cleanUrl)
            if (existingMsgId != null) {
                val patchRes = executeJsonRequest(
                    targetUrl = "$cleanUrl/messages/$existingMsgId",
                    method = "PATCH",
                    bodyJson = bodyJson,
                )
                if (patchRes.isSuccess) {
                    return@withContext Result.success(Unit)
                }
                // If previous message was deleted on Discord (or PATCH rejected), delete & post fresh
                deleteDiscordMessageBestEffort(cleanUrl, existingMsgId)
                saveLastMessageId(context, cleanUrl, null)
            }

            val postRes = executeJsonRequest(
                targetUrl = "$cleanUrl?wait=true",
                method = "POST",
                bodyJson = bodyJson,
            )
            postRes.fold(
                onSuccess = { responseBody ->
                    extractDiscordMessageId(responseBody)?.let { newId ->
                        saveLastMessageId(context, cleanUrl, newId)
                    }
                    Result.success(Unit)
                },
                onFailure = { Result.failure(it) },
            )
        }
    }

    private fun executeJsonRequest(
        targetUrl: String,
        method: String,
        bodyJson: String,
    ): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(targetUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                doOutput = true
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(bodyJson)
                writer.flush()
            }
            val code = conn.responseCode
            val body = runCatching {
                (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
            }.getOrDefault("")
            if (code in 200..299) {
                Result.success(body)
            } else {
                Result.failure(IllegalStateException("Discord returned HTTP $code"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun pushWebhookWithMedia(
        webhookUrl: String,
        payload: DiscordPresencePayload,
        mediaFile: File,
        mimeType: String,
        captionText: String,
        context: Context? = null,
    ): Result<Unit> {
        val cleanUrl = webhookUrl.trim().trimEnd('/')
        if (!isValidDiscordWebhook(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Connect a valid Discord Webhook URL first"))
        }
        if (!mediaFile.exists()) {
            return Result.failure(IllegalStateException("Captured media file not found"))
        }

        val finalCaption = if (captionText.contains("#KrappyLife")) {
            captionText
        } else {
            "$captionText\n${DiscordPresencePayload.SHARE_HASHTAGS}"
        }

        return withContext(Dispatchers.IO) {
            val existingMsgId = loadLastMessageId(context, cleanUrl)
            if (existingMsgId != null) {
                val patchRes = executeMultipartRequest(
                    targetUrl = "$cleanUrl/messages/$existingMsgId",
                    method = "PATCH",
                    payload = payload,
                    mediaFile = mediaFile,
                    mimeType = mimeType,
                    captionText = finalCaption,
                    clearAttachments = true,
                )
                if (patchRes.isSuccess) {
                    return@withContext Result.success(Unit)
                }
                // Fallback: remove old message and post replacement cleanly
                deleteDiscordMessageBestEffort(cleanUrl, existingMsgId)
                saveLastMessageId(context, cleanUrl, null)
            }

            val postRes = executeMultipartRequest(
                targetUrl = "$cleanUrl?wait=true",
                method = "POST",
                payload = payload,
                mediaFile = mediaFile,
                mimeType = mimeType,
                captionText = finalCaption,
                clearAttachments = false,
            )
            postRes.fold(
                onSuccess = { responseBody ->
                    extractDiscordMessageId(responseBody)?.let { newId ->
                        saveLastMessageId(context, cleanUrl, newId)
                    }
                    Result.success(Unit)
                },
                onFailure = { Result.failure(it) },
            )
        }
    }

    private fun executeMultipartRequest(
        targetUrl: String,
        method: String,
        payload: DiscordPresencePayload,
        mediaFile: File,
        mimeType: String,
        captionText: String,
        clearAttachments: Boolean,
    ): Result<String> {
        val boundary = "----KrappyLifeBoundary${System.currentTimeMillis()}"
        val payloadJson = buildString {
            append("""{"username":${jsonQuote("Krappy Life Clips")},"content":${jsonQuote(captionText)},""")
            if (clearAttachments) {
                append(""""attachments":[],""")
            }
            append(""""embeds":[{""")
            append(""""title":${jsonQuote("🎮 Krappy Life — ${payload.statusTag}")},""")
            append(""""color":${payload.embedColorRgb},""")
            if (mimeType.startsWith("image/")) {
                append(""""image":{"url":${jsonQuote("attachment://${mediaFile.name}")}},""")
            }
            append(""""footer":{"text":${jsonQuote("Day ${payload.dayNumber} • ${payload.weatherLabel} • $${payload.cashDollars} • ${DiscordPresencePayload.SHARE_HASHTAGS}")}}""")
            append("}]}")
        }

        var conn: HttpURLConnection? = null
        return try {
            val url = URL(targetUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                doOutput = true
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { out ->
                val crlf = "\r\n"
                val part1 = buildString {
                    append("--$boundary$crlf")
                    append("Content-Disposition: form-data; name=\"payload_json\"$crlf")
                    append("Content-Type: application/json; charset=UTF-8$crlf$crlf")
                    append(payloadJson)
                    append(crlf)
                    append("--$boundary$crlf")
                    append("Content-Disposition: form-data; name=\"files[0]\"; filename=\"${mediaFile.name}\"$crlf")
                    append("Content-Type: $mimeType$crlf$crlf")
                }
                out.write(part1.toByteArray(Charsets.UTF_8))
                mediaFile.inputStream().use { fileIn ->
                    fileIn.copyTo(out)
                }
                out.write("$crlf--$boundary--$crlf".toByteArray(Charsets.UTF_8))
                out.flush()
            }
            val code = conn.responseCode
            val body = runCatching {
                (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
            }.getOrDefault("")
            if (code in 200..299) {
                Result.success(body)
            } else {
                Result.failure(IllegalStateException("Discord returned HTTP $code"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
