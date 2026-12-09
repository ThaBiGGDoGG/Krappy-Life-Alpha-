package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KrappySave
import com.example.ui.components.PixelPanel
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ConcreteSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber
import com.example.viewmodel.CloudSyncStatus
import com.example.viewmodel.SyncEventEntry
import com.example.viewmodel.SyncPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncStatusScreen(
    save: KrappySave,
    syncStatus: CloudSyncStatus,
    onForceSync: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            nowEpochMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val phaseColor = when (syncStatus.phase) {
        SyncPhase.SYNCED -> BodegaGreen
        SyncPhase.SYNCING -> RainCyan
        SyncPhase.QUEUED_LOCAL -> StreetAmber
        SyncPhase.INITIALIZING -> RainCyan
        SyncPhase.ERROR -> NeonRed
    }
    val phaseIcon = when (syncStatus.phase) {
        SyncPhase.SYNCED -> Icons.Default.CloudDone
        SyncPhase.SYNCING -> Icons.Default.CloudSync
        SyncPhase.QUEUED_LOCAL -> Icons.Default.Schedule
        SyncPhase.INITIALIZING -> Icons.Default.CloudSync
        SyncPhase.ERROR -> Icons.Default.CloudOff
    }

    val isSyncing = syncStatus.phase == SyncPhase.SYNCING
    val dayInParity = syncStatus.cloudDayCount > 0L && save.dayCount <= syncStatus.cloudDayCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .testTag("sync_status_screen"),
    ) {
        // Header bar
        Surface(
            color = BrickDark,
            border = BorderStroke(1.dp, BorderPixel),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sync_status_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Apartment",
                            tint = ChalkWhite,
                        )
                    }
                    Column {
                        Text(
                            text = "CLOUD SYNC & SAVE STATUS",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Real-time Firestore + write-ahead anti-rollback protection",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = AshGrey,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = phaseColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, phaseColor),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(phaseColor),
                        )
                        Text(
                            text = syncStatus.phase.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = phaseColor,
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Sync Status & Timestamp Card
            item {
                PixelPanel(borderColor = phaseColor) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(phaseColor.copy(alpha = 0.16f))
                                    .border(1.5.dp, phaseColor, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = phaseIcon,
                                    contentDescription = syncStatus.phase.label,
                                    tint = phaseColor,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (syncStatus.phase) {
                                        SyncPhase.SYNCED -> "ALL PROGRESS SAVED TO CLOUD"
                                        SyncPhase.SYNCING -> "SYNCING PROGRESS TO CLOUD..."
                                        SyncPhase.QUEUED_LOCAL -> "SAVED LOCALLY • QUEUED FOR CLOUD"
                                        SyncPhase.INITIALIZING -> "VERIFYING CLOUD SAVE..."
                                        SyncPhase.ERROR -> "CLOUD SYNC NEEDS ATTENTION"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ChalkWhite,
                                )
                                Text(
                                    text = if (syncStatus.hasPendingLocalChanges) {
                                        "Local write-ahead backup active — waiting on server ACK"
                                    } else {
                                        "Real-time Firestore listener synchronized"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = AshGrey,
                                )
                            }
                        }

                        HorizontalDivider(color = BorderPixel, thickness = 1.dp)

                        // Last Synced Timestamp readout
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AsphaltBlack, RoundedCornerShape(6.dp))
                                .border(1.dp, BorderPixel, RoundedCornerShape(6.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LAST CLOUD SYNC TIMESTAMP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = RainCyan,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatAbsoluteTimestamp(syncStatus.lastSyncedEpochMs),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = SilkscreenFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChalkWhite,
                                    modifier = Modifier.testTag("last_synced_timestamp_text"),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = ConcreteSurface,
                                border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = formatRelativeAge(syncStatus.lastSyncedEpochMs, nowEpochMs),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = phaseColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Local Checkpoint: ${formatRelativeAge(syncStatus.lastLocalBackupEpochMs, nowEpochMs)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = AshGrey,
                            )
                            Text(
                                text = "Session Syncs: ${syncStatus.totalSyncsThisSession}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = StreetAmber,
                            )
                        }

                        // Manual Force-Sync Trigger Button
                        Button(
                            onClick = onForceSync,
                            enabled = !isSyncing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BodegaGreen,
                                contentColor = AsphaltBlack,
                                disabledContainerColor = SteelPanel,
                                disabledContentColor = ChalkWhite,
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("force_sync_button"),
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    color = RainCyan,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SYNCING & VERIFYING SERVER...",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Manual Force Sync",
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "FORCE SYNC NOW",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }
                        }
                    }
                }
            }

            // Rollback Guard Banner
            if (syncStatus.rollbackGuardTriggered || save.dayCount > syncStatus.cloudDayCount) {
                item {
                    PixelPanel(borderColor = StreetAmber) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Anti-Rollback Guard",
                                tint = StreetAmber,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ANTI-ROLLBACK GUARD ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = StreetAmber,
                                )
                                Text(
                                    text = "Preserving local Day ${save.dayCount} progress so older cloud snapshots cannot roll your survival day backward.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = ChalkWhite,
                                )
                            }
                        }
                    }
                }
            }

            // Error banner if present
            if (!syncStatus.lastErrorMessage.isNullOrBlank()) {
                item {
                    PixelPanel(borderColor = NeonRed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Sync Error",
                                tint = NeonRed,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LAST SYNC ERROR (AUTO-RETRY #${syncStatus.retryCount})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = NeonRed,
                                )
                                Text(
                                    text = syncStatus.lastErrorMessage,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = ChalkWhite,
                                )
                            }
                        }
                    }
                }
            }

            // Local vs Cloud Progress Parity Card
            item {
                PixelPanel(borderColor = if (dayInParity) BodegaGreen else StreetAmber) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = "Save Parity",
                                    tint = RainCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "PROGRESS PARITY (DEVICE VS CLOUD)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ChalkWhite,
                                )
                            }
                            if (dayInParity && !syncStatus.hasPendingLocalChanges) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "In Sync",
                                    tint = BodegaGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        ParityComparisonRow(
                            label = "DAYS SURVIVED",
                            localValue = "Day ${save.dayCount}",
                            cloudValue = if (syncStatus.cloudDayCount > 0L) "Day ${syncStatus.cloudDayCount}" else "Pending",
                            matched = syncStatus.cloudDayCount >= save.dayCount,
                        )
                        ParityComparisonRow(
                            label = "STREET CASH",
                            localValue = "$${save.coins}",
                            cloudValue = if (syncStatus.cloudDayCount > 0L) "$${syncStatus.cloudCoins}" else "Pending",
                            matched = syncStatus.cloudCoins == save.coins,
                        )
                        ParityComparisonRow(
                            label = "KARMA / CRED",
                            localValue = "${save.karma}★",
                            cloudValue = if (syncStatus.cloudDayCount > 0L) "${syncStatus.cloudKarma}★" else "Pending",
                            matched = syncStatus.cloudKarma == save.karma,
                        )
                        ParityComparisonRow(
                            label = "HIGH SCORE",
                            localValue = "${save.highScore}",
                            cloudValue = "${save.totalEarned} earned",
                            matched = !syncStatus.hasPendingLocalChanges,
                        )
                    }
                }
            }

            // Connection & Firestore Diagnostics Card
            item {
                PixelPanel(borderColor = BorderPixel) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "FIRESTORE CONNECTION DIAGNOSTICS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = StreetAmber,
                        )
                        DiagnosticRow(
                            label = "Realtime Stream",
                            value = if (syncStatus.isRealtimeListenerActive) "ACTIVE (MetadataChanges)" else "RECONNECTING",
                            valueColor = if (syncStatus.isRealtimeListenerActive) BodegaGreen else StreetAmber,
                        )
                        DiagnosticRow(
                            label = "Server Source",
                            value = if (syncStatus.isCloudConnected) "LIVE FIRESTORE SERVER" else "LOCAL SQLITE CACHE",
                            valueColor = if (syncStatus.isCloudConnected) BodegaGreen else StreetAmber,
                        )
                        DiagnosticRow(
                            label = "Pending Server Writes",
                            value = if (syncStatus.hasUnconfirmedServerWrites || syncStatus.hasPendingLocalChanges) "YES (QUEUED)" else "NONE (CONFIRMED)",
                            valueColor = if (syncStatus.hasUnconfirmedServerWrites || syncStatus.hasPendingLocalChanges) StreetAmber else BodegaGreen,
                        )
                        if (syncStatus.userEmail.isNotBlank()) {
                            DiagnosticRow(label = "Account", value = syncStatus.userEmail, valueColor = ChalkWhite)
                        }
                        DiagnosticRow(
                            label = "User UID",
                            value = syncStatus.userId.take(18) + if (syncStatus.userId.length > 18) "..." else "",
                            valueColor = AshGrey,
                        )
                        if (syncStatus.databaseId.isNotBlank()) {
                            DiagnosticRow(
                                label = "Database ID",
                                value = syncStatus.databaseId.take(24) + if (syncStatus.databaseId.length > 24) "..." else "",
                                valueColor = AshGrey,
                            )
                        }
                    }
                }
            }

            // Recent Sync Activity Log
            item {
                Text(
                    text = "RECENT SYNC ACTIVITY LOG",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = AshGrey,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (syncStatus.recentEvents.isEmpty()) {
                item {
                    Surface(
                        color = ConcreteSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BorderPixel),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Waiting for next Cloud Firestore sync event...",
                            style = MaterialTheme.typography.bodySmall,
                            color = AshGrey,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            } else {
                items(syncStatus.recentEvents) { event ->
                    SyncEventRow(event = event)
                }
            }
        }
    }
}

@Composable
private fun ParityComparisonRow(
    label: String,
    localValue: String,
    cloudValue: String,
    matched: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AsphaltBlack, RoundedCornerShape(4.dp))
            .border(1.dp, BorderPixel, RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = AshGrey,
            modifier = Modifier.weight(1.1f),
        )
        Text(
            text = "Device: $localValue",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = ChalkWhite,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "Cloud: $cloudValue",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = if (matched) BodegaGreen else StreetAmber,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = AshGrey,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SyncEventRow(event: SyncEventEntry) {
    val accent = if (event.isError) NeonRed else RainCyan
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ConcreteSurface, RoundedCornerShape(4.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatShortTime(event.timestampEpochMs),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SilkscreenFamily,
                fontSize = 9.sp,
            ),
            color = accent,
        )
        Text(
            text = event.message,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = if (event.isError) NeonRed else ChalkWhite,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun formatAbsoluteTimestamp(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "NOT SYNCED YET"
    val formatter = SimpleDateFormat("MMM d, yyyy • h:mm:ss a", Locale.getDefault())
    return formatter.format(Date(epochMs))
}

private fun formatShortTime(epochMs: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return formatter.format(Date(epochMs))
}

private fun formatRelativeAge(epochMs: Long?, nowMs: Long): String {
    if (epochMs == null || epochMs <= 0L) return "Never"
    val diffSec = ((nowMs - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 3L -> "Just now"
        diffSec < 60L -> "${diffSec}s ago"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}
