package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EconomySettingsEntity
import com.example.data.TopUpRequestEntity
import com.example.data.TopUpStatus
import com.example.ui.components.StatusPill
import com.example.ui.formatCurrencyInr
import com.example.ui.formatDateTime
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import kotlinx.coroutines.delay

data class TopUpPack(
    val name: String,
    val points: Long,
    val priceInr: Double,
    val tag: String? = null
)

val DEMO_TOPUP_PACKS = listOf(
    TopUpPack("Starter Pack", 500L, 10.0),
    TopUpPack("Value Pack", 1_200L, 20.0, "+20%"),
    TopUpPack("Pro Pack", 3_500L, 50.0, "POPULAR"),
    TopUpPack("Mega Pack", 10_000L, 100.0, "BEST VALUE")
)

@Composable
fun RewardedAdCard(
    economy: EconomySettingsEntity,
    adViewsToday: Int,
    isBusy: Boolean,
    onClaimRewardedAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    val canWatch = adViewsToday < economy.dailyAdLimit
    var showAdDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.goldContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(extras.gold.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OndemandVideo,
                            contentDescription = null,
                            tint = extras.onGoldContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Watch Ad & Earn",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Demo Rewarded Ad • +${economy.adRewardPts} pts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    label = "$adViewsToday/${economy.dailyAdLimit}",
                    color = if (canWatch) extras.success else extras.danger
                )
            }

            Text(
                text = "Simulated ad preview for testing Owner vs User earnings. No external ad SDK is connected in this demo.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { showAdDialog = true },
                enabled = canWatch && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = extras.gold, contentColor = extras.onGoldContainer),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("watch_rewarded_ad_button")
            ) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (canWatch) "Watch Demo Ad (+${economy.adRewardPts} pts)" else "Daily Ad Limit Reached",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showAdDialog) {
        SimulatedAdPlayerDialog(
            rewardPts = economy.adRewardPts,
            onCancel = { showAdDialog = false },
            onComplete = {
                showAdDialog = false
                onClaimRewardedAd()
            }
        )
    }
}

@Composable
private fun SimulatedAdPlayerDialog(
    rewardPts: Long,
    onCancel: () -> Unit,
    onComplete: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(3) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Simulated Rewarded Ad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (secondsLeft > 0) {
                        "Playing demo sponsor clip... Reward unlocks in ${secondsLeft}s."
                    } else {
                        "Demo ad finished! Claim your +$rewardPts pts reward."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { (3 - secondsLeft) / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = "This preview simulates ad completion and credits bonus points immediately.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onComplete,
                enabled = secondsLeft == 0,
                modifier = Modifier.testTag("claim_demo_ad_reward_button")
            ) {
                Text("Claim +$rewardPts pts")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Close") }
        }
    )
}

@Composable
fun PointTopUpPacksCard(
    topUps: List<TopUpRequestEntity>,
    isBusy: Boolean,
    onRequestTopUp: (packName: String, points: Long, priceInr: Double, refId: String, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    var selectedPack by remember { mutableStateOf<TopUpPack?>(null) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AddCard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Add Points Packs (Demo)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Simulated top-up • No real money charged",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DEMO_TOPUP_PACKS.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { pack ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isBusy) { selectedPack = pack }
                                    .testTag("topup_pack_${pack.points}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = pack.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        pack.tag?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = extras.plum
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${formatPoints(pack.points)} pts",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatCurrencyInr(pack.priceInr),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (topUps.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Recent Top-Up Requests (${topUps.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                topUps.take(3).forEach { req ->
                    val statusColor = when (req.status) {
                        TopUpStatus.APPROVED -> extras.success
                        TopUpStatus.REJECTED -> extras.danger
                        else -> extras.gold
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${req.packName} (+${formatPoints(req.pointsAmount)} pts)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "${formatCurrencyInr(req.priceInr)} • Ref ${req.paymentRef} • ${formatDateTime(req.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(label = req.status, color = statusColor)
                        }
                    }
                }
            }
        }
    }

    selectedPack?.let { pack ->
        var refInput by remember(pack.name) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { selectedPack = null },
            title = { Text("Request ${pack.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${formatPoints(pack.points)} pts for ${formatCurrencyInr(pack.priceInr)} (Simulated demo request — points are credited after review).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { refInput = it },
                        label = { Text("Demo Reference ID") },
                        placeholder = { Text("e.g., DEMO1234") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topup_ref_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestTopUp(pack.name, pack.points, pack.priceInr, refInput) {
                            selectedPack = null
                        }
                    },
                    enabled = !isBusy && refInput.trim().length >= 3,
                    modifier = Modifier.testTag("submit_topup_request_button")
                ) {
                    Text("Submit Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPack = null }) { Text("Cancel") }
            }
        )
    }
}
