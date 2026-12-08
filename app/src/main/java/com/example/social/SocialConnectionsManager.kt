package com.example.social

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLEncoder

enum class SocialPlatform(
    val displayName: String,
    val badgeTag: String,
    val accentHex: Long,
    val packageCandidates: List<String>,
    val connectWebUrl: String,
    val handleHint: String,
) {
    DISCORD(
        displayName = "Discord",
        badgeTag = "DC",
        accentHex = 0xFF5865F2,
        packageCandidates = listOf("com.discord"),
        connectWebUrl = "https://discord.com/channels/@me",
        handleHint = "@username or #channel",
    ),
    TIKTOK(
        displayName = "TikTok",
        badgeTag = "TT",
        accentHex = 0xFF111111,
        packageCandidates = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        connectWebUrl = "https://www.tiktok.com/upload",
        handleHint = "@tiktok_handle",
    ),
    YOUTUBE(
        displayName = "YouTube",
        badgeTag = "YT",
        accentHex = 0xFFDC2626,
        packageCandidates = listOf("com.google.android.youtube", "com.google.android.apps.youtube.creator"),
        connectWebUrl = "https://studio.youtube.com/",
        handleHint = "@channel_handle",
    ),
    TWITTER(
        displayName = "X / Twitter",
        badgeTag = "X",
        accentHex = 0xFF0EA5E9,
        packageCandidates = listOf("com.twitter.android"),
        connectWebUrl = "https://x.com/login",
        handleHint = "@x_handle",
    ),
    INSTAGRAM(
        displayName = "Instagram",
        badgeTag = "IG",
        accentHex = 0xFFE1306C,
        packageCandidates = listOf("com.instagram.android"),
        connectWebUrl = "https://www.instagram.com/",
        handleHint = "@ig_handle",
    ),
    TELEGRAM(
        displayName = "Telegram",
        badgeTag = "TG",
        accentHex = 0xFF0284C7,
        packageCandidates = listOf("org.telegram.messenger", "org.telegram.messenger.web"),
        connectWebUrl = "https://web.telegram.org/",
        handleHint = "@telegram_user",
    ),
}

data class SocialConnectionState(
    val platform: SocialPlatform,
    val isConnected: Boolean,
    val linkedHandle: String,
    val installedPackage: String?,
)

data class ShareDispatchResult(
    val success: Boolean,
    val message: String,
)

object SocialConnectionsManager {

    private const val PREFS_NAME = "krappy_social_connections"

    fun loadAll(context: Context): Map<SocialPlatform, SocialConnectionState> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val (discordWebhook, _) = DiscordPresenceManager.loadPrefs(context)
        return SocialPlatform.entries.associateWith { platform ->
            val connectedKey = "connected_${platform.name}"
            val handleKey = "handle_${platform.name}"
            val savedConnected = prefs.getBoolean(connectedKey, false) ||
                (platform == SocialPlatform.DISCORD && DiscordPresenceManager.isValidDiscordWebhook(discordWebhook))
            val savedHandle = prefs.getString(handleKey, "").orEmpty()
            SocialConnectionState(
                platform = platform,
                isConnected = savedConnected,
                linkedHandle = savedHandle,
                installedPackage = findInstalledPackage(context, platform),
            )
        }
    }

    fun saveConnection(
        context: Context,
        platform: SocialPlatform,
        connected: Boolean,
        handle: String,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("connected_${platform.name}", connected)
            .putString("handle_${platform.name}", handle.trim())
            .apply()
    }

    fun findInstalledPackage(context: Context, platform: SocialPlatform): String? {
        val pm = context.packageManager
        for (pkg in platform.packageCandidates) {
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.isSuccess
            if (installed) return pkg
        }
        return null
    }

    fun openPlatformConnectSite(context: Context, platform: SocialPlatform): ShareDispatchResult {
        val installedPkg = findInstalledPackage(context, platform)
        if (installedPkg != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(installedPkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launchIntent) }.isSuccess) {
                    return ShareDispatchResult(true, "Opened ${platform.displayName} app to connect your account")
                }
            }
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(platform.connectWebUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(webIntent) }.isSuccess) {
            ShareDispatchResult(true, "Opened ${platform.displayName} site to connect")
        } else {
            ShareDispatchResult(false, "Unable to launch ${platform.displayName} browser or app")
        }
    }

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareMediaToPlatform(
        context: Context,
        platform: SocialPlatform?,
        mediaFile: File,
        mimeType: String,
        captionText: String,
    ): ShareDispatchResult {
        val uri = runCatching { getShareUri(context, mediaFile) }.getOrElse { err ->
            return ShareDispatchResult(false, "Failed to prepare media URI: ${err.message}")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Krappy Life Gameplay & Stats")
            putExtra(Intent.EXTRA_TEXT, captionText)
            clipData = ClipData.newRawUri("Krappy Life Media", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (platform != null) {
            val targetPkg = findShareCapablePackage(context, sendIntent, platform)
            if (targetPkg != null) {
                sendIntent.setPackage(targetPkg)
                try {
                    context.startActivity(sendIntent)
                    return ShareDispatchResult(true, "Sharing media to ${platform.displayName}...")
                } catch (_: ActivityNotFoundException) {
                    sendIntent.setPackage(null)
                } catch (_: SecurityException) {
                    sendIntent.setPackage(null)
                }
            }
        }

        // If a specific app is not installed on this device/emulator, either open system media chooser
        // or platform web compose fallback for web-capable sites.
        val chooserTitle = platform?.let { "Share media to ${it.displayName} (via installed apps)" }
            ?: "Share Krappy Life Media"
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val hasMediaReceivers = queryIntentActivitiesCompat(context, sendIntent).isNotEmpty()
        if (hasMediaReceivers && runCatching { context.startActivity(chooser) }.isSuccess) {
            val note = if (platform != null) {
                "${platform.displayName} app not installed — opened System Share Sheet with media attached"
            } else {
                "Opened System Share Sheet with media attached"
            }
            return ShareDispatchResult(true, note)
        }

        // Web share fallback for platforms with web upload/compose endpoints
        if (platform != null) {
            val encodedText = URLEncoder.encode(captionText, "UTF-8")
            val webShareUrl = when (platform) {
                SocialPlatform.TWITTER -> "https://x.com/intent/tweet?text=$encodedText"
                SocialPlatform.TELEGRAM -> "https://t.me/share/url?url=${URLEncoder.encode("https://t.me", "UTF-8")}&text=$encodedText"
                else -> platform.connectWebUrl
            }
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webShareUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(webIntent) }.isSuccess) {
                return ShareDispatchResult(true, "Opened ${platform.displayName} web page to post")
            }
        }

        return ShareDispatchResult(false, "No app or browser available to receive share intent")
    }

    private fun findShareCapablePackage(
        context: Context,
        sendIntent: Intent,
        platform: SocialPlatform,
    ): String? {
        val receivers = queryIntentActivitiesCompat(context, sendIntent)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
        for (candidate in platform.packageCandidates) {
            if (candidate in receivers) return candidate
        }
        return null
    }

    private fun queryIntentActivitiesCompat(context: Context, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
}
