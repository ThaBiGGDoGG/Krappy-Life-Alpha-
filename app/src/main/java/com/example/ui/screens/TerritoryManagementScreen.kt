package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.window.Dialog
import com.example.model.EnforcerRole
import com.example.model.KrappySave
import com.example.model.TerritoryBlockDefinition
import com.example.model.TerritoryBlockState
import com.example.model.TerritoryCatalog
import com.example.simulation.TerritoryEngine
import com.example.ui.components.PixelPanel
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.RainCyan
import com.example.ui.theme.StreetAmber

@Composable
fun TerritoryManagementScreen(
    save: KrappySave,
    onBack: () -> Unit,
    onCollectAllCash: () -> Long,
    onCollectBlockCash: (String) -> Long,
    onUpgradeBlock: (String) -> Boolean,
    onHireEnforcer: (String, EnforcerRole) -> Boolean,
    onTurfWarVictory: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blockStates = remember(save.territoryBlocks) {
        TerritoryEngine.ensureInitialized(save.territoryBlocks)
    }

    var activeBattleDef by remember { mutableStateOf<TerritoryBlockDefinition?>(null) }
    var enforcerBlockDef by remember { mutableStateOf<TerritoryBlockDefinition?>(null) }

    val totalStash = blockStates.sumOf { it.accumulatedCash }
    val controlledCount = blockStates.count { it.isControlled }
    val totalRatePerSec = blockStates.sumOf { state ->
        val def = TerritoryCatalog.getBlock(state.blockId)
        if (def != null) state.calculateRatePerSec(def) else 0L
    }

    // Minigame Battle Dialog
    activeBattleDef?.let { battleDef ->
        TurfBattleMinigameDialog(
            blockDef = battleDef,
            onDismiss = { activeBattleDef = null },
            onVictory = { score ->
                activeBattleDef = null
                onTurfWarVictory(battleDef.id, score)
            },
        )
    }

    // Enforcer Assignment Modal
    enforcerBlockDef?.let { targetDef ->
        val currentState = blockStates.find { it.blockId == targetDef.id }
        EnforcerSelectionDialog(
            blockDef = targetDef,
            currentState = currentState,
            currentCoins = save.coins,
            onDismiss = { enforcerBlockDef = null },
            onSelectRole = { role ->
                enforcerBlockDef = null
                onHireEnforcer(targetDef.id, role)
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_back_from_territory"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ChalkWhite,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "DTLA GANG TERRITORY",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkWhite,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "$controlledCount/${TerritoryCatalog.BLOCKS.size} BLOCKS CONTROLLED • PASSIVE IDLE CASH",
                        style = MaterialTheme.typography.labelSmall,
                        color = StreetAmber,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E2433))
                    .border(1.dp, BorderPixel, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "${save.streetCred} CRED",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = StreetAmber,
                )
            }
        }

        // Global Passive Revenue Summary Panel & Collect All Button
        PixelPanel(borderColor = if (totalStash > 0L) BodegaGreen else BorderPixel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "TOTAL TURF REVENUE RATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                        Text(
                            text = "+$$totalRatePerSec / sec  ($${totalRatePerSec * 60}/min)",
                            style = MaterialTheme.typography.titleMedium,
                            color = BodegaGreen,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "UNCOLLECTED STASH",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                        Text(
                            text = "$$totalStash",
                            style = MaterialTheme.typography.titleLarge,
                            color = StreetAmber,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                Button(
                    onClick = { onCollectAllCash() },
                    enabled = totalStash > 0L,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BodegaGreen,
                        disabledContainerColor = Color(0xFF1F2530),
                        contentColor = AsphaltBlack,
                        disabledContentColor = AshGrey,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_collect_all_turf_cash"),
                ) {
                    Icon(
                        imageVector = Icons.Default.AttachMoney,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (totalStash > 0L) "COLLECT ALL TURF CASH ($$totalStash)" else "NO CASH TO COLLECT YET",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }

        // City Blocks List
        Text(
            text = "DOWNTOWN LA CITY BLOCKS:",
            style = MaterialTheme.typography.labelSmall,
            color = AshGrey,
            fontWeight = FontWeight.Bold,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(TerritoryCatalog.BLOCKS, key = { it.id }) { def ->
                val state = blockStates.find { it.blockId == def.id } ?: TerritoryBlockState(blockId = def.id)
                val canUnlock = save.streetCred >= def.unlockCredRequirement
                val upgradeCost = state.upgradeCost()
                val canAffordUpgrade = save.coins >= upgradeCost && state.level < TerritoryEngine.MAX_BLOCK_LEVEL
                val currentRate = state.calculateRatePerSec(def)
                val maxCap = state.calculateMaxCapacity(def)
                val enforcer = EnforcerRole.fromRaw(state.enforcerRole)
                val primColor = parseHexColor(def.primaryColorHex)

                TerritoryBlockCard(
                    def = def,
                    state = state,
                    canUnlock = canUnlock,
                    upgradeCost = upgradeCost,
                    canAffordUpgrade = canAffordUpgrade,
                    currentRate = currentRate,
                    maxCap = maxCap,
                    enforcer = enforcer,
                    primColor = primColor,
                    onCollect = { onCollectBlockCash(def.id) },
                    onUpgrade = { onUpgradeBlock(def.id) },
                    onManageEnforcer = { enforcerBlockDef = def },
                    onStartBattle = { activeBattleDef = def },
                )
            }
        }
    }
}

@Composable
private fun TerritoryBlockCard(
    def: TerritoryBlockDefinition,
    state: TerritoryBlockState,
    canUnlock: Boolean,
    upgradeCost: Long,
    canAffordUpgrade: Boolean,
    currentRate: Long,
    maxCap: Long,
    enforcer: EnforcerRole,
    primColor: Color,
    onCollect: () -> Unit,
    onUpgrade: () -> Unit,
    onManageEnforcer: () -> Unit,
    onStartBattle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (state.isControlled) 1.5.dp else 1.dp,
                color = if (state.isControlled) primColor else BorderPixel,
                shape = RoundedCornerShape(10.dp),
            ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141724)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Block Title & Status Tag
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(primColor.copy(alpha = if (state.isControlled) 0.9f else 0.3f))
                            .border(1.dp, if (state.isControlled) ChalkWhite else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (state.isControlled) Icons.Default.Shield else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (state.isControlled) AsphaltBlack else AshGrey,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = def.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${def.districtName} • ${def.racketTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                state.isControlled -> BodegaGreen
                                canUnlock -> StreetAmber
                                else -> Color(0xFF262A38)
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = when {
                            state.isControlled -> "CONTROLLED (LV.${state.level})"
                            canUnlock -> "RIVAL TURF"
                            else -> "NEEDS ${def.unlockCredRequirement} CRED"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                        color = when {
                            state.isControlled || canUnlock -> AsphaltBlack
                            else -> AshGrey
                        },
                    )
                }
            }

            Text(
                text = def.description,
                style = MaterialTheme.typography.bodySmall,
                color = ChalkWhite.copy(alpha = 0.8f),
            )

            if (state.isControlled) {
                // Cash Accumulation Bar
                val progress = if (maxCap > 0L) (state.accumulatedCash.toFloat() / maxCap.toFloat()).coerceIn(0f, 1f) else 0f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Stash: $$ {state.accumulatedCash} / $$maxCap",
                            style = MaterialTheme.typography.labelSmall,
                            color = StreetAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "+$$currentRate / sec",
                            style = MaterialTheme.typography.labelSmall,
                            color = BodegaGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = BodegaGreen,
                        trackColor = Color(0xFF262C3C),
                    )
                }

                // Stationed Enforcer Info
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1B2030))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = RainCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Enforcer: ${enforcer.title} (${enforcer.multiplier}x)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "CHANGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = RainCyan,
                        modifier = Modifier
                            .clickable(onClick = onManageEnforcer)
                            .padding(4.dp)
                            .testTag("btn_change_enforcer_${def.id}"),
                    )
                }

                // Action Buttons: Collect & Upgrade
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onCollect,
                        enabled = state.accumulatedCash > 0L,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StreetAmber,
                            disabledContainerColor = Color(0xFF202636),
                            contentColor = AsphaltBlack,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_collect_block_${def.id}"),
                    ) {
                        Text(
                            text = if (state.accumulatedCash > 0L) "COLLECT ($$ {state.accumulatedCash})" else "COLLECTED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    Button(
                        onClick = onUpgrade,
                        enabled = canAffordUpgrade,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF222B40),
                            disabledContainerColor = Color(0xFF181C28),
                            contentColor = RainCyan,
                            disabledContentColor = AshGrey,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .border(1.dp, if (canAffordUpgrade) RainCyan else BorderPixel, RoundedCornerShape(8.dp))
                            .testTag("btn_upgrade_block_${def.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Upgrade,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (state.level >= TerritoryEngine.MAX_BLOCK_LEVEL) "MAX LV" else "UPGRADE ($$upgradeCost)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            } else {
                // Rival Info & Attack Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF26181B))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Rival Gang: ${def.rivalGangName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonGlow,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Boss: ${def.rivalBossName} • Base: +$${def.baseIncomePerSec}/sec",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshGrey,
                        )
                    }
                }

                Button(
                    onClick = onStartBattle,
                    enabled = canUnlock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonGlow,
                        disabledContainerColor = Color(0xFF241C1E),
                        contentColor = ChalkWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_start_turf_war_${def.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsKabaddi,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canUnlock) "FIGHT FOR TURF (TURF WAR)" else "LOCKS AT ${def.unlockCredRequirement} STREET CRED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun EnforcerSelectionDialog(
    blockDef: TerritoryBlockDefinition,
    currentState: TerritoryBlockState?,
    currentCoins: Long,
    onDismiss: () -> Unit,
    onSelectRole: (EnforcerRole) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .border(2.dp, BorderPixel, RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF131722),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AddModerator,
                            contentDescription = null,
                            tint = StreetAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "STATION ENFORCER",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ChalkWhite)
                    }
                }

                Text(
                    text = "Assign street muscle to ${blockDef.name} to supercharge passive cash flow and defend from rival raids.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AshGrey,
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(EnforcerRole.entries.filter { it != EnforcerRole.NONE }) { role ->
                        val isAssigned = currentState?.enforcerRole == role.roleKey
                        val canAfford = currentCoins >= role.cost

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (isAssigned) BodegaGreen else BorderPixel,
                                    shape = RoundedCornerShape(8.dp),
                                ),
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1A1F2E),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = role.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ChalkWhite,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${role.multiplier}x CASH",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = BodegaGreen,
                                        )
                                    }
                                    Text(
                                        text = role.perkDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AshGrey,
                                    )
                                }

                                if (isAssigned) {
                                    Text(
                                        text = "STATIONED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = BodegaGreen,
                                    )
                                } else {
                                    Button(
                                        onClick = { onSelectRole(role) },
                                        enabled = canAfford,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StreetAmber,
                                            disabledContainerColor = Color(0xFF262C3C),
                                            contentColor = AsphaltBlack,
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("hire_enforcer_${role.roleKey}"),
                                    ) {
                                        Text(
                                            text = "HIRE ($${role.cost})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
