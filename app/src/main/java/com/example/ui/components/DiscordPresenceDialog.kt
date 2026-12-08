package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.social.DiscordActivityPrefs
import com.example.social.DiscordOnlineStatus
import com.example.social.DiscordPresenceManager
import com.example.social.DiscordPresencePayload
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import kotlinx.coroutines.launch

private val DiscordDarkBg = Color(0xFF1E1F22)
private val DiscordCardBg = Color(0xFF2B2D31)
private val DiscordBlurple = Color(0xFF5865F2)
private val DiscordOnlineGreen = Color(0xFF23A55A)
private val DiscordMutedText = Color(0xFFB5BAC1)

@Composable
fun DiscordPresenceDialog(
    payload: DiscordPresencePayload,
    activityPrefs: DiscordActivityPrefs,
    onActivityPrefsChanged: (DiscordActivityPrefs) -> Unit,
    onShareScreenOrVideo: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var draftPrefs by remember(activityPrefs) { mutableStateOf(activityPrefs) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isSyncing by remember { mutableStateOf(false) }
    val discordInstalled = remember { DiscordPresenceManager.isDiscordAppInstalled(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = DiscordDarkBg,
            border = BorderStroke(2.dp, if (draftPrefs.isConnected) DiscordOnlineGreen else DiscordBlurple),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .testTag("discord_presence_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(DiscordBlurple),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = "Discord Activity Connection",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "DISCORD ACTIVITY CONNECTION",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChalkWhite,
                            )
                            Text(
                                text = if (draftPrefs.isConnected) {
                                    "Connected${draftPrefs.username.takeIf { it.isNotBlank() }?.let { " as $it" }.orEmpty()} • Showing Playing Game"
                                } else {
                                    "Connect Discord to broadcast your live game & status"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (draftPrefs.isConnected) DiscordOnlineGreen else DiscordMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("discord_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Discord Activity",
                            tint = ChalkWhite,
                        )
                    }
                }

                // Live Discord Rich Activity Card ("PLAYING A GAME")
                val statusDotColor = Color(draftPrefs.onlineStatus.colorHex)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DiscordCardBg, RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color(payload.embedColorRgb), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor),
                            )
                            Text(
                                text = if (draftPrefs.showPlayingGame) "PLAYING A GAME" else "CUSTOM DISCORD STATUS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = DiscordMutedText,
                            )
                        }
                        if (draftPrefs.username.isNotBlank()) {
                            Text(
                                text = draftPrefs.username,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RainCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = if (draftPrefs.showPlayingGame) {
                            "${payload.gameTitle} • ${payload.activeGameMode}"
                        } else {
                            payload.gameTitle
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )

                    if (draftPrefs.customStatusNote.isNotBlank()) {
                        Text(
                            text = "\"${draftPrefs.customStatusNote}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ChalkWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = payload.detailsLine,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StreetAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Item: ${payload.currentItemOrGear}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = RainCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Compact Health / Hunger / Mood / Cash chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DiscordStatChip(
                            label = "HP ${payload.healthPct}%",
                            accent = if (payload.healthPct < 35) NeonRed else BodegaGreen,
                            modifier = Modifier.weight(1f),
                        )
                        DiscordStatChip(
                            label = "FOOD ${payload.hungerPct}%",
                            accent = if (payload.hungerPct < 35) NeonRed else StreetAmber,
                            modifier = Modifier.weight(1f),
                        )
                        DiscordStatChip(
                            label = "MOOD ${payload.moodPct}%",
                            accent = RainCyan,
                            modifier = Modifier.weight(1f),
                        )
                        DiscordStatChip(
                            label = "$${payload.cashDollars}",
                            accent = BodegaGreen,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = DiscordPresencePayload.SHARE_HASHTAGS,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = DiscordMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Discord Activity Connection & Status Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DiscordCardBg, RoundedCornerShape(8.dp))
                        .border(1.dp, SteelPanel, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "DISCORD PROFILE & ACTIVITY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite,
                        )
                        Text(
                            text = if (discordInstalled) "Discord App Ready" else "Discord Web / Share",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (discordInstalled) DiscordOnlineGreen else DiscordMutedText,
                        )
                    }

                    OutlinedTextField(
                        value = draftPrefs.username,
                        onValueChange = { value ->
                            val updated = draftPrefs.copy(username = value)
                            draftPrefs = updated
                        },
                        label = { Text("Discord Username (e.g. @ThaBiGGDoGG)", fontSize = 11.sp) },
                        placeholder = { Text("@your_discord_handle", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ChalkWhite,
                            unfocusedTextColor = ChalkWhite,
                            focusedBorderColor = DiscordBlurple,
                            unfocusedBorderColor = SteelPanel,
                            focusedLabelColor = RainCyan,
                            unfocusedLabelColor = DiscordMutedText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discord_username_input"),
                    )

                    OutlinedTextField(
                        value = draftPrefs.customStatusNote,
                        onValueChange = { value ->
                            val updated = draftPrefs.copy(customStatusNote = value.take(128))
                            draftPrefs = updated
                            onActivityPrefsChanged(updated)
                        },
                        label = { Text("Custom Discord Status Note", fontSize = 11.sp) },
                        placeholder = { Text("Grinding for 1,000 scraps on E 6th St!", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ChalkWhite,
                            unfocusedTextColor = ChalkWhite,
                            focusedBorderColor = DiscordBlurple,
                            unfocusedBorderColor = SteelPanel,
                            focusedLabelColor = RainCyan,
                            unfocusedLabelColor = DiscordMutedText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discord_custom_status_input"),
                    )

                    // Online Status Selector: Online / Idle / DND
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DiscordOnlineStatus.entries.forEach { st ->
                            val selected = draftPrefs.onlineStatus == st
                            val stColor = Color(st.colorHex)
                            Button(
                                onClick = {
                                    val updated = draftPrefs.copy(onlineStatus = st)
                                    draftPrefs = updated
                                    onActivityPrefsChanged(updated)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) stColor.copy(alpha = 0.28f) else DiscordDarkBg,
                                    contentColor = if (selected) ChalkWhite else DiscordMutedText,
                                ),
                                border = BorderStroke(1.dp, if (selected) stColor else SteelPanel),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("discord_status_chip_${st.name.lowercase()}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(stColor),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (st == DiscordOnlineStatus.DND) "DND" else st.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Show Playing Game Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SHOW PLAYING GAME ACTIVITY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChalkWhite,
                            )
                            Text(
                                text = "Broadcasts \"Playing Krappy Life — ${payload.activeGameMode}\"",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = DiscordMutedText,
                            )
                        }
                        Switch(
                            checked = draftPrefs.showPlayingGame,
                            onCheckedChange = { checked ->
                                val updated = draftPrefs.copy(showPlayingGame = checked)
                                draftPrefs = updated
                                onActivityPrefsChanged(updated)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DiscordOnlineGreen,
                                checkedTrackColor = AsphaltBlack,
                            ),
                            modifier = Modifier.testTag("discord_show_playing_switch"),
                        )
                    }

                    // Webhook URL for automated live status overwriting
                    OutlinedTextField(
                        value = draftPrefs.webhookUrl,
                        onValueChange = { url ->
                            val updated = draftPrefs.copy(webhookUrl = url)
                            draftPrefs = updated
                            onActivityPrefsChanged(updated)
                        },
                        label = {
                            Text("Discord Activity Webhook URL (Optional Live Feed)", fontSize = 11.sp)
                        },
                        placeholder = {
                            Text("https://discord.com/api/webhooks/...", fontSize = 11.sp)
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ChalkWhite,
                            unfocusedTextColor = ChalkWhite,
                            focusedBorderColor = DiscordBlurple,
                            unfocusedBorderColor = SteelPanel,
                            focusedLabelColor = RainCyan,
                            unfocusedLabelColor = DiscordMutedText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discord_webhook_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AUTO-UPDATE DISCORD STATUS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChalkWhite,
                            )
                            Text(
                                text = "Overwrites your live activity card as you switch games & stats",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = DiscordMutedText,
                            )
                        }
                        Switch(
                            checked = draftPrefs.autoSync,
                            onCheckedChange = { checked ->
                                val updated = draftPrefs.copy(autoSync = checked)
                                draftPrefs = updated
                                onActivityPrefsChanged(updated)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DiscordOnlineGreen,
                                checkedTrackColor = AsphaltBlack,
                            ),
                            modifier = Modifier.testTag("discord_auto_sync_switch"),
                        )
                    }

                    // Connect / Disconnect + Open Discord App Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (draftPrefs.isConnected) {
                                    val disconnected = draftPrefs.copy(
                                        isConnected = false,
                                        username = "",
                                        autoSync = false,
                                    )
                                    draftPrefs = disconnected
                                    DiscordPresenceManager.disconnectActivity(context)
                                    onActivityPrefsChanged(disconnected)
                                    feedbackMessage = "Disconnected Discord Activity link."
                                } else {
                                    val connected = draftPrefs.copy(isConnected = true)
                                    draftPrefs = connected
                                    DiscordPresenceManager.saveActivityPrefs(context, connected)
                                    onActivityPrefsChanged(connected)
                                    feedbackMessage = if (DiscordPresenceManager.isValidDiscordWebhook(connected.webhookUrl)) {
                                        "Discord Activity connected & live webhook linked!"
                                    } else {
                                        "Discord Activity connected! Tap Update Status or Open Discord."
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (draftPrefs.isConnected) SteelPanel else DiscordBlurple,
                                contentColor = Color.White,
                            ),
                            border = if (draftPrefs.isConnected) BorderStroke(1.dp, NeonRed) else null,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("discord_connect_button"),
                        ) {
                            Icon(
                                imageVector = if (draftPrefs.isConnected) Icons.Default.LinkOff else Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (draftPrefs.isConnected) "DISCONNECT" else "CONNECT DISCORD",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                DiscordPresenceManager.copyStatusToClipboard(context, payload.compactDiscordStatus)
                                val opened = DiscordPresenceManager.openDiscordApp(context)
                                feedbackMessage = if (opened) {
                                    "Status copied & opening Discord!"
                                } else {
                                    "Status copied to clipboard — paste in Discord!"
                                }
                            },
                            border = BorderStroke(1.dp, DiscordBlurple),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("discord_open_app_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open Discord App",
                                tint = RainCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "OPEN DISCORD",
                                color = ChalkWhite,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }

                    // Primary Update Discord Status Button
                    Button(
                        onClick = {
                            val active = draftPrefs.copy(isConnected = true)
                            draftPrefs = active
                            onActivityPrefsChanged(active)
                            DiscordPresenceManager.copyStatusToClipboard(context, payload.compactDiscordStatus)

                            if (DiscordPresenceManager.isValidDiscordWebhook(active.webhookUrl)) {
                                isSyncing = true
                                feedbackMessage = "Updating live Playing Krappy Life status on Discord..."
                                scope.launch {
                                    val result = DiscordPresenceManager.pushWebhook(
                                        webhookUrl = active.webhookUrl,
                                        payload = payload,
                                        context = context,
                                    )
                                    isSyncing = false
                                    feedbackMessage = result.fold(
                                        onSuccess = { "Updated live Discord Activity & copied status line!" },
                                        onFailure = { err -> "Copied status line (Webhook error: ${err.message})" },
                                    )
                                }
                            } else {
                                val shared = DiscordPresenceManager.shareToDiscord(context, payload)
                                feedbackMessage = if (shared) {
                                    "Copied Discord status & launched Discord activity share!"
                                } else {
                                    "Updated & copied Discord playing status to clipboard!"
                                }
                            }
                        },
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DiscordOnlineGreen,
                            contentColor = AsphaltBlack,
                            disabledContainerColor = SteelPanel,
                            disabledContentColor = AshGrey,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("discord_sync_now_button"),
                    ) {
                        Icon(
                            imageVector = if (draftPrefs.isConnected) Icons.Default.Sync else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSyncing) {
                                "UPDATING DISCORD STATUS..."
                            } else if (DiscordPresenceManager.isValidDiscordWebhook(draftPrefs.webhookUrl)) {
                                "UPDATE DISCORD STATUS & SHOW GAME"
                            } else {
                                "POST / UPDATE PLAYING STATUS"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }

                // One-Tap Share (Screen Pic / Video) & Copy Status Actions (48dp+)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onShareScreenOrVideo()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DiscordBlurple,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("discord_post_button"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SHARE PIC / VIDEO",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = {
                            DiscordPresenceManager.copyStatusToClipboard(context, payload.compactDiscordStatus)
                            feedbackMessage = "Copied \"${payload.playingHeader}\" status to clipboard!"
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SteelPanel,
                            contentColor = ChalkWhite,
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("discord_copy_button"),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "COPY STATUS",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            maxLines = 1,
                        )
                    }
                }

                if (!feedbackMessage.isNullOrBlank()) {
                    HorizontalDivider(color = SteelPanel)
                    Text(
                        text = feedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = BodegaGreen,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscordStatChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(DiscordDarkBg, RoundedCornerShape(4.dp))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
