package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomAdEntity
import com.example.data.EconomySettingsEntity
import com.example.data.GameConfigEntity
import com.example.data.GameRules
import com.example.data.TopUpStatus
import com.example.data.TopUpWithUser
import com.example.ui.GameId
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.formatCurrencyInr
import com.example.ui.formatDateTime
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun OwnerVsUserEarningsCard(
    economy: EconomySettingsEntity,
    totalUserPoints: Long,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    val gameMarginPts = economy.totalGameWageredPts - economy.totalGamePaidPts
    val gameMarginInr = GameRules.pointsToInr(gameMarginPts).coerceAtLeast(0.0)
    val ownerTotalInr = gameMarginInr + economy.totalAdRevenueInr + economy.totalTopUpRevenueInr
    val userLiabilityInr = GameRules.pointsToInr(totalUserPoints)
    val netSpreadInr = ownerTotalInr - userLiabilityInr

    val totalPool = max(ownerTotalInr + userLiabilityInr, 0.01)
    val ownerRatio = (ownerTotalInr / totalPool).toFloat().coerceIn(0.05f, 0.95f)
    val userRatio = 1f - ownerRatio
    val ownerAhead = ownerTotalInr >= userLiabilityInr

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = if (ownerAhead) extras.success else extras.danger,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Owner vs User Earnings",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Simulated platform ledger",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    label = if (ownerAhead) "Owner Ahead" else "Watch Margin",
                    color = if (ownerAhead) extras.success else extras.danger
                )
            }

            // Side-by-side comparison figures
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.successContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "OWNER REVENUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatCurrencyInr(ownerTotalInr),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = extras.success
                        )
                        Text(
                            text = "Ads + Top-Ups + Margin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.goldContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "USER LIABILITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatCurrencyInr(userLiabilityInr),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = extras.onGoldContainer
                        )
                        Text(
                            text = "${formatPoints(totalUserPoints)} pts held",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Visual proportion bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(ownerRatio)
                            .fillMaxSize()
                            .background(extras.success)
                    )
                    Box(
                        modifier = Modifier
                            .weight(userRatio)
                            .fillMaxSize()
                            .background(extras.gold)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Owner ${(ownerRatio * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = extras.success
                    )
                    Text(
                        text = "Net Spread: ${if (netSpreadInr >= 0) "+" else ""}${formatCurrencyInr(netSpreadInr)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (netSpreadInr >= 0) extras.success else extras.danger
                    )
                    Text(
                        text = "Users ${(userRatio * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = extras.onGoldContainer
                    )
                }
            }

            HorizontalDivider()

            // Revenue breakdown chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RevenueMiniTile(
                    icon = Icons.Rounded.OndemandVideo,
                    label = "Ad Rev (${economy.totalAdViews})",
                    value = formatCurrencyInr(economy.totalAdRevenueInr),
                    accent = extras.gold,
                    modifier = Modifier.weight(1f)
                )
                RevenueMiniTile(
                    icon = Icons.Rounded.AddCard,
                    label = "Top-Ups",
                    value = formatCurrencyInr(economy.totalTopUpRevenueInr),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                RevenueMiniTile(
                    icon = Icons.Rounded.AccountBalance,
                    label = "Game Edge",
                    value = "${if (gameMarginPts >= 0) "+" else ""}${formatPoints(gameMarginPts)}p",
                    accent = extras.plum,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RevenueMiniTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdminGamesScreen(
    gameConfigs: List<GameConfigEntity>,
    customAds: List<CustomAdEntity>,
    economy: EconomySettingsEntity,
    totalUserPoints: Long,
    isBusy: Boolean,
    onUpdateGameConfig: (GameConfigEntity, () -> Unit) -> Unit,
    onUpdateEconomySettings: (EconomySettingsEntity, () -> Unit) -> Unit,
    onSaveCustomAd: (
        adId: Long,
        title: String,
        description: String,
        sponsorName: String,
        rewardPtsRaw: String,
        durationSecRaw: String,
        ownerRevenueRaw: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleCustomAd: (CustomAdEntity, Boolean) -> Unit,
    onDeleteCustomAd: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    var activeSection by rememberSaveable { mutableStateOf("games") }
    var editingGame by remember { mutableStateOf<GameConfigEntity?>(null) }
    var showEconomyDialog by remember { mutableStateOf(false) }
    var showAdDialog by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<CustomAdEntity?>(null) }

    val enabledCount = remember(gameConfigs) { gameConfigs.count { it.enabled } }
    val totalOwnerProfitPts = remember(gameConfigs) { gameConfigs.sumOf { it.ownerProfitPts } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OwnerVsUserEarningsCard(
                economy = economy,
                totalUserPoints = totalUserPoints
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeSection == "games",
                    onClick = { activeSection = "games" },
                    label = { Text("Games (${gameConfigs.size})") },
                    modifier = Modifier.testTag("admin_games_section_chip")
                )
                FilterChip(
                    selected = activeSection == "ads",
                    onClick = { activeSection = "ads" },
                    label = { Text("Ads (${customAds.count { it.isActive }} Live)") },
                    modifier = Modifier.testTag("admin_ads_section_chip")
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = extras.plumContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Economy & Referral Rules",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ref: +${economy.referralBonusPts}p • Daily: +${economy.dailyBonusPts}p • Limit: ${economy.dailyAdLimit} ads/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showEconomyDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = extras.plum),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_edit_economy_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }
        }

        if (activeSection == "ads") {
            adminAdsItems(
                ads = customAds,
                onAddClick = {
                    editingAd = null
                    showAdDialog = true
                },
                onEditClick = {
                    editingAd = it
                    showAdDialog = true
                },
                onToggleAd = onToggleCustomAd,
                onDeleteAd = onDeleteCustomAd
            )
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Manage All Games ($enabledCount/${gameConfigs.size} Active)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "House Profit: ${if (totalOwnerProfitPts >= 0) "+" else ""}${formatPoints(totalOwnerProfitPts)} pts",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (totalOwnerProfitPts >= 0) extras.success else extras.danger
                        )
                    }
                }
            }

        if (activeSection == "games" && gameConfigs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Casino,
                    title = "Initializing games",
                    subtitle = "Game controls for all 18 games are loading."
                )
            }
        } else if (activeSection == "games") {
            items(gameConfigs, key = { it.gameId }) { config ->
                val gameMeta = GameId.entries.firstOrNull { it.name == config.gameId }
                val accent = gameMeta?.let { Color(it.accentHex) } ?: MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_game_card_${config.gameId.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = if (config.enabled) 0.16f else 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = gameMeta?.icon ?: Icons.Rounded.Casino,
                                    contentDescription = config.title,
                                    tint = if (config.enabled) accent else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = config.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (config.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = "Bet ${config.minBet}–${config.maxBet} pts • Edge ${String.format(Locale.US, "%.0f", config.houseEdgePct)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.enabled,
                                onCheckedChange = { checked ->
                                    onUpdateGameConfig(config.copy(enabled = checked)) {}
                                },
                                modifier = Modifier.testTag("admin_game_toggle_${config.gameId.lowercase()}")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Plays: ${config.totalBetsCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Wagered: ${formatPoints(config.totalWagered)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Profit: ${if (config.ownerProfitPts >= 0) "+" else ""}${formatPoints(config.ownerProfitPts)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (config.ownerProfitPts >= 0) extras.success else extras.danger
                                )
                            }
                            OutlinedButton(
                                onClick = { editingGame = config },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("admin_edit_game_${config.gameId.lowercase()}")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tune")
                            }
                        }
                    }
                }
            }
        }
        }
    }

    editingGame?.let { target ->
        EditGameConfigDialog(
            config = target,
            isBusy = isBusy,
            onDismiss = { editingGame = null },
            onSave = { updated ->
                onUpdateGameConfig(updated) { editingGame = null }
            }
        )
    }

    if (showEconomyDialog) {
        EconomySettingsDialog(
            current = economy,
            isBusy = isBusy,
            onDismiss = { showEconomyDialog = false },
            onSave = { updated ->
                onUpdateEconomySettings(updated) { showEconomyDialog = false }
            }
        )
    }

    if (showAdDialog) {
        EditCustomAdDialog(
            initial = editingAd,
            isBusy = isBusy,
            onDismiss = {
                showAdDialog = false
                editingAd = null
            },
            onSave = { adId, title, desc, sponsor, rewardPts, dur, rev, active ->
                onSaveCustomAd(adId, title, desc, sponsor, rewardPts, dur, rev, active) {
                    showAdDialog = false
                    editingAd = null
                }
            }
        )
    }
}

@Composable
private fun EditGameConfigDialog(
    config: GameConfigEntity,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (GameConfigEntity) -> Unit
) {
    var minBetText by remember(config.gameId) { mutableStateOf(config.minBet.toString()) }
    var maxBetText by remember(config.gameId) { mutableStateOf(config.maxBet.toString()) }
    var edgePct by remember(config.gameId) { mutableFloatStateOf(config.houseEdgePct.toFloat()) }

    val minVal = minBetText.trim().toLongOrNull()
    val maxVal = maxBetText.trim().toLongOrNull()
    val valid = minVal != null && maxVal != null && minVal >= 1L && maxVal >= minVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tune ${config.title}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "House Edge: ${edgePct.roundToInt()}% (Payout scale ${(100 - edgePct.roundToInt())}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = edgePct,
                    onValueChange = { edgePct = it },
                    valueRange = 0f..30f,
                    steps = 29,
                    modifier = Modifier.testTag("admin_game_edge_slider")
                )
                Text(
                    text = "Higher house edge ensures long-term platform sustainability so Owner revenue stays ahead of payouts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minBetText,
                        onValueChange = { minBetText = it.filter(Char::isDigit) },
                        label = { Text("Min Bet") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_game_min_bet_input")
                    )
                    OutlinedTextField(
                        value = maxBetText,
                        onValueChange = { maxBetText = it.filter(Char::isDigit) },
                        label = { Text("Max Bet") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_game_max_bet_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (valid) {
                        onSave(
                            config.copy(
                                minBet = minVal!!,
                                maxBet = maxVal!!,
                                houseEdgePct = edgePct.roundToInt().toDouble()
                            )
                        )
                    }
                },
                enabled = valid && !isBusy,
                modifier = Modifier.testTag("admin_save_game_button")
            ) {
                Text("Save Rules")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EconomySettingsDialog(
    current: EconomySettingsEntity,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (EconomySettingsEntity) -> Unit
) {
    var refBonus by remember(current) { mutableStateOf(current.referralBonusPts.toString()) }
    var dailyBonus by remember(current) { mutableStateOf(current.dailyBonusPts.toString()) }
    var adReward by remember(current) { mutableStateOf(current.adRewardPts.toString()) }
    var adRevInr by remember(current) { mutableStateOf(String.format(Locale.US, "%.2f", current.adOwnerRevenueInr)) }
    var dailyAdLimit by remember(current) { mutableStateOf(current.dailyAdLimit.toString()) }

    val refVal = refBonus.trim().toLongOrNull()
    val dailyVal = dailyBonus.trim().toLongOrNull()
    val adRewVal = adReward.trim().toLongOrNull()
    val adRevVal = adRevInr.trim().toDoubleOrNull()
    val adLimVal = dailyAdLimit.trim().toIntOrNull()
    val valid = refVal != null && dailyVal != null && adRewVal != null && adRevVal != null && adLimVal != null &&
        refVal >= 0 && dailyVal >= 0 && adRewVal >= 0 && adRevVal >= 0.0 && adLimVal >= 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Economy & Ad Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = refBonus,
                    onValueChange = { refBonus = it.filter(Char::isDigit) },
                    label = { Text("Referral Bonus (pts each)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("econ_referral_bonus_input")
                )
                OutlinedTextField(
                    value = dailyBonus,
                    onValueChange = { dailyBonus = it.filter(Char::isDigit) },
                    label = { Text("Daily Login Bonus (pts)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adReward,
                        onValueChange = { adReward = it.filter(Char::isDigit) },
                        label = { Text("Ad Reward (pts)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dailyAdLimit,
                        onValueChange = { dailyAdLimit = it.filter(Char::isDigit) },
                        label = { Text("Ads / Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = adRevInr,
                    onValueChange = { adRevInr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Owner Ad Revenue per View (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("econ_ad_revenue_input")
                )
                Text(
                    text = "Tip: At 15 pts/ad (≈ ₹0.04 user value) and ₹0.50 owner revenue, Owner earns ~12× user payout per rewarded ad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (valid) {
                        onSave(
                            current.copy(
                                referralBonusPts = refVal!!,
                                dailyBonusPts = dailyVal!!,
                                adRewardPts = adRewVal!!,
                                adOwnerRevenueInr = adRevVal!!,
                                dailyAdLimit = adLimVal!!
                            )
                        )
                    }
                },
                enabled = valid && !isBusy,
                modifier = Modifier.testTag("econ_save_button")
            ) {
                Text("Save Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminTopUpCard(
    req: TopUpWithUser,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val extras = SpinEarnTokens.extras
    var copiedUtr by remember(req.topUpId) { mutableStateOf(false) }
    val statusColor = when (req.status) {
        TopUpStatus.APPROVED -> extras.success
        TopUpStatus.REJECTED -> extras.danger
        else -> extras.gold
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${req.topUpId} • ${req.username}",
                    style = MaterialTheme.typography.titleMedium
                )
                StatusPill(label = req.status, color = statusColor)
            }
            Text(
                text = "${req.packName}: +${formatPoints(req.pointsAmount)} pts  •  ${formatCurrencyInr(req.priceInr)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            // Prominent UTR Verification Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UTR / REFERENCE NO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = req.paymentRef,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("UTR", req.paymentRef))
                            copiedUtr = true
                        },
                        modifier = Modifier.testTag("copy_utr_${req.topUpId}")
                    ) {
                        Icon(
                            imageVector = if (copiedUtr) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy UTR number",
                            tint = if (copiedUtr) extras.success else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = "Submitted: ${formatDateTime(req.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!req.adminNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note: ${req.adminNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (req.status == TopUpStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_topup_${req.topUpId}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Verify & Add", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.danger),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_topup_${req.topUpId}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", maxLines = 1)
                    }
                }
            }
        }
    }
}
