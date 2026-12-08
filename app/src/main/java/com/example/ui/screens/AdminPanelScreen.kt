package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.KrappySave
import com.example.model.WeatherType
import com.example.simulation.StorefrontEngine
import com.example.ui.components.PixelPanel
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import com.example.viewmodel.KrappySessionState

private val TV_PLATFORM_PRESETS = listOf(
    "YouTube" to "https://www.youtube.com/embed/jfKfPfyJRdk",
    "Rumble" to "https://rumble.com/embed/v3",
    "Twitch" to "https://player.twitch.tv/?channel=monstercat",
    "Kick" to "https://kick.com",
    "HLS Stream" to "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    currentUserId: String,
    save: KrappySave,
    session: KrappySessionState,
    onGrantCash: (Long) -> Unit,
    onAdjustKarma: (Long) -> Unit,
    onRefillNeeds: () -> Unit,
    onUnlockAll: () -> Unit,
    onApplyTheme: (String) -> Unit,
    onSetWeather: (WeatherType) -> Unit,
    onTriggerPatrolCheck: () -> Unit,
    onTriggerPoliceRaid: () -> Unit,
    onSyncTvChannel: (String, String) -> Unit,
    onUpdateBillboard: (String, String, String) -> Unit,
    onResetBillboards: () -> Unit,
    onBroadcastTicker: (String?) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var tvPlatform by remember(session.globalTvPlatform) { mutableStateOf(session.globalTvPlatform) }
    var tvUrl by remember(session.globalTvUrl) { mutableStateOf(session.globalTvUrl) }

    var selectedBillboardId by remember {
        mutableStateOf(session.billboards.firstOrNull()?.id ?: "bb_1")
    }
    val activeBillboard = session.billboards.firstOrNull { it.id == selectedBillboardId }
        ?: session.billboards.firstOrNull()
    var bbSponsor by remember(selectedBillboardId, activeBillboard?.sponsor) {
        mutableStateOf(activeBillboard?.sponsor.orEmpty())
    }
    var bbMessage by remember(selectedBillboardId, activeBillboard?.message) {
        mutableStateOf(activeBillboard?.message.orEmpty())
    }

    var tickerDraft by remember(session.serverAnnouncementTicker) {
        mutableStateOf(session.serverAnnouncementTicker.orEmpty())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp)
            .testTag("admin_control_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        PixelPanel(borderColor = NeonRed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonRed, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = "THABIGGDOGG ADMIN CONTROL PANEL",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                        )
                        Text(
                            text = "$currentUserId • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = StreetAmber,
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Admin Control Panel",
                            tint = ChalkWhite,
                        )
                    }
                }
            }
        }

        // Scrollable 6 Admin Sections
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. STOREFRONT & ITEM UNLOCKER
            AdminSectionCard(
                title = "1. STOREFRONT & ITEM UNLOCKER",
                icon = Icons.Default.LockOpen,
                accentColor = BodegaGreen,
            ) {
                Button(
                    onClick = onUnlockAll,
                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_unlock_all_button"),
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "UNLOCK ALL UPGRADES, GEAR & THEMES",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Text(
                    text = "APARTMENT THEME SWITCHER (${save.activeApartmentTheme})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = AshGrey,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StorefrontEngine.APARTMENT_THEMES.forEach { theme ->
                        val active = save.activeApartmentTheme == theme.id
                        Button(
                            onClick = { onApplyTheme(theme.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) StreetAmber else SteelPanel,
                                contentColor = if (active) AsphaltBlack else ChalkWhite,
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            Text(theme.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            // 2. ECONOMY & STAT EDITOR
            AdminSectionCard(
                title = "2. ECONOMY & STAT EDITOR",
                icon = Icons.Default.AttachMoney,
                accentColor = StreetAmber,
            ) {
                Text(
                    text = "CASH: $${save.coins}  •  STREET CRED: ${save.karma}  •  NEEDS AVG: ${((save.hunger + save.energy + save.happiness + save.sleep + save.hygiene) / 5.0).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = RainCyan,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = { onGrantCash(1000L) },
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("admin_cash_1000"),
                    ) {
                        Text("+$1,000", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = { onGrantCash(100L) },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = BodegaGreen),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("+$100", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = { onGrantCash(-100L) },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = NeonRed),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("-$100", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = { onAdjustKarma(25L) },
                        colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+25 CRED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = { onAdjustKarma(-25L) },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = StreetAmber),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("-25 CRED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
                Button(
                    onClick = onRefillNeeds,
                    colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("admin_max_needs_button"),
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("MAX ALL NEEDS & APARTMENT REPAIRS (100%)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // 3. LIVE WEATHER & RAID / SWAT TRIGGERS
            AdminSectionCard(
                title = "3. LIVE WEATHER & RAID / SWAT TRIGGERS",
                icon = Icons.Default.Cloud,
                accentColor = NeonRed,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WeatherType.entries.forEach { wt ->
                        val active = save.weather == wt.name
                        Button(
                            onClick = { onSetWeather(wt) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) RainCyan else SteelPanel,
                                contentColor = if (active) AsphaltBlack else ChalkWhite,
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            Text(wt.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = onTriggerPatrolCheck,
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = RainCyan),
                        border = BorderStroke(1.dp, RainCyan),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Icon(Icons.Default.LocalPolice, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PATROL CHECK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = onTriggerPoliceRaid,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = ChalkWhite),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("admin_trigger_swat_button"),
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SWAT RAID!", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // 4. GLOBAL TV CHANNEL SYNC
            AdminSectionCard(
                title = "4. GLOBAL TV CHANNEL SYNC (VIP TOWER)",
                icon = Icons.Default.LiveTv,
                accentColor = RainCyan,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TV_PLATFORM_PRESETS.forEach { (platform, presetUrl) ->
                        val active = tvPlatform == platform
                        Button(
                            onClick = {
                                tvPlatform = platform
                                tvUrl = presetUrl
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) RainCyan else SteelPanel,
                                contentColor = if (active) AsphaltBlack else ChalkWhite,
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text(platform, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
                OutlinedTextField(
                    value = tvUrl,
                    onValueChange = { tvUrl = it },
                    label = { Text("Stream / Embed URL", fontSize = 11.sp) },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSyncTvChannel(tvPlatform, tvUrl) },
                    colors = ButtonDefaults.buttonColors(containerColor = RainCyan, contentColor = AsphaltBlack),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SYNC GLOBAL TV CHANNEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // 5. BILLBOARD MANAGER
            AdminSectionCard(
                title = "5. LA NEIGHBORHOOD BILLBOARD MANAGER",
                icon = Icons.Default.Signpost,
                accentColor = StreetAmber,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    session.billboards.forEach { bb ->
                        val active = bb.id == selectedBillboardId
                        Button(
                            onClick = { selectedBillboardId = bb.id },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) StreetAmber else SteelPanel,
                                contentColor = if (active) AsphaltBlack else ChalkWhite,
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text(bb.id.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
                OutlinedTextField(
                    value = bbSponsor,
                    onValueChange = { bbSponsor = it },
                    label = { Text("Sponsor / Brand Header", fontSize = 11.sp) },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bbMessage,
                    onValueChange = { bbMessage = it },
                    label = { Text("Billboard Copy", fontSize = 11.sp) },
                    maxLines = 2,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = { onUpdateBillboard(selectedBillboardId, bbSponsor, bbMessage) },
                        colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1.4f).height(44.dp),
                    ) {
                        Text("PUBLISH BILLBOARD", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = onResetBillboards,
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = ChalkWhite),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // 6. SERVER-WIDE ANNOUNCEMENT TICKER
            AdminSectionCard(
                title = "6. SERVER-WIDE ANNOUNCEMENT TICKER",
                icon = Icons.Default.Campaign,
                accentColor = BodegaGreen,
            ) {
                OutlinedTextField(
                    value = tickerDraft,
                    onValueChange = { tickerDraft = it },
                    label = { Text("Live HUD Ticker Message", fontSize = 11.sp) },
                    placeholder = { Text("e.g., 2X STREET CRED WEEKEND LIVE ON 6TH ST!", fontSize = 11.sp) },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = { onBroadcastTicker(tickerDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1.5f).height(44.dp),
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BROADCAST TICKER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = {
                            tickerDraft = ""
                            onBroadcastTicker(null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelPanel, contentColor = NeonRed),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("CLEAR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = BrickDark,
        border = BorderStroke(1.5.dp, BorderPixel),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                )
            }
            content()
        }
    }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ChalkWhite,
    unfocusedTextColor = ChalkWhite,
    focusedBorderColor = RainCyan,
    unfocusedBorderColor = BorderPixel,
    focusedLabelColor = RainCyan,
    unfocusedLabelColor = AshGrey,
    cursorColor = StreetAmber,
)
