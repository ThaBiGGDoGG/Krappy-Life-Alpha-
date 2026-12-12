package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.audio.LocalSoundEffectManager
import com.example.model.GameSettings
import com.example.model.VisualStyleMode
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PixelCrtGreen
import com.example.ui.theme.PixelNeonCyan
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import com.example.viewmodel.CloudSyncStatus
import com.example.viewmodel.SyncPhase

@Composable
fun OptionsMenuDialog(
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
    onDismiss: () -> Unit,
    isAdminUser: Boolean = false,
    versionName: String = BuildConfig.VERSION_NAME,
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onOpenDiscordPresence: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    syncStatus: CloudSyncStatus? = null,
    onOpenSyncStatus: () -> Unit = {},
    onTriggerMoralDilemma: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val sfx = LocalSoundEffectManager.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = BrickDark,
            border = BorderStroke(2.dp, BorderPixel),
            modifier = modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("options_menu_dialog"),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Options",
                            tint = StreetAmber,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "GAME OPTIONS & AUDIO",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = ChalkWhite,
                        )
                    }
                }

                // Display Style Option Menu Button & Quick Style Selector (Clean / Scan Lines / Retro / Pixel)
                var styleMenuExpanded by remember { mutableStateOf(false) }
                val styleAccent = when (settings.visualStyle) {
                    VisualStyleMode.CLEAN -> BodegaGreen
                    VisualStyleMode.SCAN_LINES -> RainCyan
                    VisualStyleMode.RETRO -> StreetAmber
                    VisualStyleMode.PIXEL -> PixelNeonCyan
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack, RoundedCornerShape(6.dp))
                        .border(1.5.dp, styleAccent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Display Style",
                                tint = styleAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "DISPLAY & VISUAL STYLE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChalkWhite,
                            )
                        }
                        Text(
                            text = settings.visualStyle.chipLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = styleAccent,
                        )
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                sfx?.playButtonClick()
                                styleMenuExpanded = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SteelPanel,
                                contentColor = ChalkWhite,
                            ),
                            border = BorderStroke(1.5.dp, styleAccent),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("display_style_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Choose Display Style",
                                tint = styleAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "STYLE MENU: ${settings.visualStyle.displayTitle}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Expand Style Menu",
                                tint = styleAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = styleMenuExpanded,
                            onDismissRequest = { styleMenuExpanded = false },
                            modifier = Modifier
                                .background(BrickDark)
                                .border(1.dp, styleAccent),
                        ) {
                            VisualStyleMode.entries.forEach { mode ->
                                val isSelected = settings.visualStyle == mode
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = mode.displayTitle,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSelected) styleAccent else ChalkWhite,
                                            )
                                            Text(
                                                text = mode.description,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                                color = AshGrey,
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = styleAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    },
                                    onClick = {
                                        sfx?.playButtonClick()
                                        styleMenuExpanded = false
                                        onSettingsChanged(settings.copy(visualStyle = mode))
                                    },
                                    modifier = Modifier.testTag("dropdown_style_${mode.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        VisualStyleMode.entries.forEach { mode ->
                            val selected = settings.visualStyle == mode
                            val modeColor = when (mode) {
                                VisualStyleMode.CLEAN -> BodegaGreen
                                VisualStyleMode.SCAN_LINES -> RainCyan
                                VisualStyleMode.RETRO -> StreetAmber
                                VisualStyleMode.PIXEL -> PixelCrtGreen
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (selected) modeColor.copy(alpha = 0.22f) else BrickDark,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) modeColor else BorderPixel,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        sfx?.playButtonClick()
                                        onSettingsChanged(settings.copy(visualStyle = mode))
                                    }
                                    .testTag("style_option_${mode.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = mode.chipLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        ),
                                        color = if (selected) modeColor else AshGrey,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = settings.visualStyle.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color = AshGrey,
                    )
                }

                // Master Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = BodegaGreen, modifier = Modifier.size(14.dp))
                            Text("MASTER VOLUME", style = MaterialTheme.typography.labelSmall, color = BodegaGreen)
                        }
                        Text("${(settings.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
                    }
                    Slider(
                        value = settings.masterVolume,
                        onValueChange = { onSettingsChanged(settings.copy(masterVolume = it)) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = BodegaGreen, activeTrackColor = BodegaGreen, inactiveTrackColor = SteelPanel),
                        modifier = Modifier.testTag("master_volume_slider"),
                    )
                }

                // SFX Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = RainCyan, modifier = Modifier.size(14.dp))
                            Text("SFX & MEGAPHONE VOLUME", style = MaterialTheme.typography.labelSmall, color = RainCyan)
                        }
                        Text("${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
                    }
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = { onSettingsChanged(settings.copy(sfxVolume = it)) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = RainCyan, activeTrackColor = RainCyan, inactiveTrackColor = SteelPanel),
                        modifier = Modifier.testTag("sfx_volume_slider"),
                    )
                }

                // Weather Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            Text("WEATHER & RAIN VOLUME", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8))
                        }
                        Text("${(settings.weatherVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
                    }
                    Slider(
                        value = settings.weatherVolume,
                        onValueChange = { onSettingsChanged(settings.copy(weatherVolume = it)) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF38BDF8),
                            activeTrackColor = Color(0xFF38BDF8),
                            inactiveTrackColor = SteelPanel,
                        ),
                        modifier = Modifier.testTag("weather_volume_slider"),
                    )
                }

                // Radio Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Radio, contentDescription = null, tint = StreetAmber, modifier = Modifier.size(14.dp))
                            Text("POLICE SCANNER VOLUME", style = MaterialTheme.typography.labelSmall, color = StreetAmber)
                        }
                        Text("${(settings.radioVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
                    }
                    Slider(
                        value = settings.radioVolume,
                        onValueChange = { onSettingsChanged(settings.copy(radioVolume = it)) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = StreetAmber, activeTrackColor = StreetAmber, inactiveTrackColor = SteelPanel),
                        modifier = Modifier.testTag("radio_volume_slider"),
                    )
                }

                // Mute All Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack)
                        .border(1.dp, BorderPixel)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, tint = NeonRed, modifier = Modifier.size(16.dp))
                        Column {
                            Text("MUTE ALL AUDIO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                            Text("Silences game SFX, ambience & scanner", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = AshGrey)
                        }
                    }
                    Switch(
                        checked = settings.muteAll,
                        onCheckedChange = {
                            onSettingsChanged(settings.copy(muteAll = it))
                            if (!it) sfx?.playButtonClick()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonRed, checkedTrackColor = BrickDark),
                        modifier = Modifier.testTag("mute_all_toggle"),
                    )
                }

                // Streamer / Copyright-Safe Audio Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack)
                        .border(1.dp, BorderPixel)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = RainCyan, modifier = Modifier.size(16.dp))
                        Column {
                            Text("STREAMER / SAFE AUDIO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                            Text("Copyright-safe mix & low-bass broadcast filter", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = RainCyan)
                        }
                    }
                    Switch(
                        checked = settings.streamerSafeAudio,
                        onCheckedChange = {
                            sfx?.playButtonClick()
                            onSettingsChanged(settings.copy(streamerSafeAudio = it))
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = RainCyan, checkedTrackColor = BrickDark),
                        modifier = Modifier.testTag("streamer_safe_toggle"),
                    )
                }

                // Background Police Scanner Execution + Lock-Screen Notification Status
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack)
                        .border(1.dp, if (settings.backgroundScannerEnabled) BodegaGreen else BorderPixel)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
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
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = BodegaGreen, modifier = Modifier.size(16.dp))
                            Column {
                                Text("BACKGROUND POLICE SCANNER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                                Text("Runs audio & raid alerts when screen locks", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = BodegaGreen)
                            }
                        }
                        Switch(
                            checked = settings.backgroundScannerEnabled,
                            onCheckedChange = { onSettingsChanged(settings.copy(backgroundScannerEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = BodegaGreen, checkedTrackColor = BrickDark),
                            modifier = Modifier.testTag("background_scanner_toggle"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (hasNotificationPermission) BodegaGreen else StreetAmber,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (hasNotificationPermission) {
                                    "LOCK-SCREEN CONTROLS ACTIVE (CANVAS THROTTLED IN BG)"
                                } else {
                                    "FALLBACK MODE: AUDIO RUNS IN BG • ALLOW NOTIFS FOR LOCK-SCREEN CARD"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                                color = if (hasNotificationPermission) BodegaGreen else StreetAmber,
                            )
                        }
                        if (!hasNotificationPermission) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = onRequestNotificationPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("request_notif_permission_button"),
                            ) {
                                Text("ALLOW", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // Screen Shake & Flashbang Screen Flash Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AsphaltBlack)
                        .border(1.dp, BorderPixel)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, tint = NeonRed, modifier = Modifier.size(16.dp))
                        Column {
                            Text("SCREEN SHAKE & FLASH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                            Text("SWAT Flashbangs, breaches & brick rattles", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = BodegaGreen)
                        }
                    }
                    Switch(
                        checked = settings.screenShakeAndFlashEnabled,
                        onCheckedChange = { onSettingsChanged(settings.copy(screenShakeAndFlashEnabled = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonRed, checkedTrackColor = BrickDark),
                        modifier = Modifier.testTag("screen_shake_flash_toggle"),
                    )
                }

                // Display style is configured in the top Display & Visual Style selector above.

                Button(
                    onClick = {
                        sfx?.playButtonClick()
                        onTriggerMoralDilemma()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SteelPanel,
                        contentColor = ChalkWhite,
                    ),
                    border = BorderStroke(1.5.dp, StreetAmber),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("options_trigger_dilemma_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Balance,
                        contentDescription = "Trigger Moral Dilemma",
                        tint = StreetAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TRIGGER MORAL DILEMMA (TEST)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (isAdminUser) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AsphaltBlack, RoundedCornerShape(4.dp))
                            .border(1.5.dp, NeonRed, RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "ADMIN AREA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = NeonRed,
                        )
                        Button(
                            onClick = onOpenAdminPanel,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SteelPanel,
                                contentColor = ChalkWhite,
                            ),
                            border = BorderStroke(1.5.dp, StreetAmber),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("options_admin_panel_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin Control Panel",
                                tint = NeonRed,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ADMIN CONTROL PANEL",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = StreetAmber,
                            )
                        }
                    }
                }

                val syncAccent = when (syncStatus?.phase) {
                    SyncPhase.SYNCED -> BodegaGreen
                    SyncPhase.ERROR -> NeonRed
                    SyncPhase.QUEUED_LOCAL -> StreetAmber
                    else -> RainCyan
                }
                val syncIcon = when (syncStatus?.phase) {
                    SyncPhase.SYNCED -> Icons.Default.CloudDone
                    SyncPhase.ERROR -> Icons.Default.CloudOff
                    else -> Icons.Default.CloudSync
                }
                Button(
                    onClick = {
                        onDismiss()
                        onOpenSyncStatus()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SteelPanel,
                        contentColor = syncAccent,
                    ),
                    border = BorderStroke(1.5.dp, syncAccent),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("options_cloud_sync_button"),
                ) {
                    Icon(
                        imageVector = syncIcon,
                        contentDescription = "Cloud Sync & Save Status",
                        tint = syncAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CLOUD SYNC STATUS (${syncStatus?.phase?.label ?: "LIVE"})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenAchievements()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SteelPanel,
                        contentColor = StreetAmber,
                    ),
                    border = BorderStroke(1.5.dp, StreetAmber),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("options_achievements_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Achievements and Badges",
                        tint = StreetAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ACHIEVEMENTS & BADGES",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenDiscordPresence()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.ui.graphics.Color(0xFF5865F2),
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("options_discord_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "Discord Live Info",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DISCORD LIVE INFO & SHARE",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_options_button"),
                ) {
                    Text("SAVE & CLOSE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }

                // Footer: Dynamic Game Version Readout & 18+ ESRB Mature Rating
                HorizontalDivider(thickness = 1.dp, color = BorderPixel)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = NeonRed,
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        Text(
                            text = " 18+ ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ChalkWhite,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "ESRB MATURE • Gritty Urban Survival",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = StreetAmber,
                    )
                }

                Text(
                    text = "KRAPPY Life v$versionName — ThaBiGGDoGG Games",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = AshGrey,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("options_version_footer"),
                )
            }
        }
    }
}
