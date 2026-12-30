package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.CustomAdEntity
import com.example.data.EconomySettingsEntity
import com.example.data.TopUpRequestEntity
import com.example.data.TopUpStatus
import com.example.ui.components.StatusPill
import com.example.ui.formatCurrencyInr
import com.example.ui.formatDateTime
import com.example.ui.formatPoints
import com.example.ui.games.LocalConfettiTrigger
import com.example.ui.games.LocalGameAudio
import com.example.ui.theme.SpinEarnTokens
import com.example.util.UpiUtils
import java.io.File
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
fun AudioPreferencesCard(
    sfxEnabled: Boolean,
    musicEnabled: Boolean,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            Text(
                text = "Sound & Music",
                style = MaterialTheme.typography.titleLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Game Sound Effects", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("Win chimes, wheel ticks & taps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = sfxEnabled,
                    onCheckedChange = { onToggleSfx() },
                    modifier = Modifier.testTag("profile_sfx_toggle")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = null,
                        tint = SpinEarnTokens.extras.plum
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Background Music", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("Soft ambient arcade lounge loop", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = musicEnabled,
                    onCheckedChange = { onToggleMusic() },
                    modifier = Modifier.testTag("profile_music_toggle")
                )
            }
        }
    }
}

@Composable
fun RewardedAdCard(
    economy: EconomySettingsEntity,
    activeAds: List<CustomAdEntity>,
    adViewsToday: Int,
    isBusy: Boolean,
    onClaimCustomAd: (adId: Long) -> Unit,
    onClaimFallbackAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
    val triggerConfetti = LocalConfettiTrigger.current
    val canWatch = adViewsToday < economy.dailyAdLimit
    var playingAd by remember { mutableStateOf<CustomAdEntity?>(null) }
    var playingFallback by remember { mutableStateOf(false) }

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
                            .background(extras.gold.copy(alpha = 0.25f)),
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
                            text = "Watch Ads & Earn",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeAds.isNotEmpty()) {
                                "${activeAds.size} sponsor clip${if (activeAds.size == 1) "" else "s"} available"
                            } else {
                                "Quick bonus clip • +${economy.adRewardPts} pts"
                            },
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

            if (activeAds.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeAds.forEach { ad ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ad.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${ad.sponsorName} • ${ad.durationSec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        audio?.playTap()
                                        playingAd = ad
                                    },
                                    enabled = canWatch && !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extras.gold,
                                        contentColor = extras.onGoldContainer
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("watch_custom_ad_${ad.adId}")
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+${ad.rewardPts}p")
                                }
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        audio?.playTap()
                        playingFallback = true
                    },
                    enabled = canWatch && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.gold,
                        contentColor = extras.onGoldContainer
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("watch_rewarded_ad_button")
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (canWatch) "Watch Clip (+${economy.adRewardPts} pts)" else "Daily Ad Limit Reached",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    playingAd?.let { ad ->
        SimulatedAdPlayerDialog(
            title = ad.title,
            sponsor = ad.sponsorName,
            description = ad.description,
            durationSec = ad.durationSec.coerceIn(2, 60),
            rewardPts = ad.rewardPts,
            onCancel = { playingAd = null },
            onComplete = {
                val targetId = ad.adId
                playingAd = null
                audio?.playAdReward()
                triggerConfetti()
                onClaimCustomAd(targetId)
            }
        )
    }

    if (playingFallback) {
        SimulatedAdPlayerDialog(
            title = "Bonus Reward Clip",
            sponsor = "SpinEarn Showcase",
            description = "Watch this short preview to unlock free bonus points for all 18 arcade games.",
            durationSec = 3,
            rewardPts = economy.adRewardPts,
            onCancel = { playingFallback = false },
            onComplete = {
                playingFallback = false
                audio?.playAdReward()
                triggerConfetti()
                onClaimFallbackAd()
            }
        )
    }
}

@Composable
private fun SimulatedAdPlayerDialog(
    title: String,
    sponsor: String,
    description: String,
    durationSec: Int,
    rewardPts: Long,
    onCancel: () -> Unit,
    onComplete: () -> Unit
) {
    var secondsLeft by remember(title, durationSec) { mutableIntStateOf(durationSec) }

    LaunchedEffect(title, durationSec) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(
                    sponsor,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(
                    progress = { (durationSec - secondsLeft).toFloat() / durationSec.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = if (secondsLeft > 0) {
                        "Reward unlocks in ${secondsLeft}s..."
                    } else {
                        "Completed! Tap Claim to collect +$rewardPts pts."
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (secondsLeft == 0) SpinEarnTokens.extras.success else MaterialTheme.colorScheme.onSurfaceVariant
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
    economy: EconomySettingsEntity,
    topUps: List<TopUpRequestEntity>,
    isBusy: Boolean,
    onRequestTopUp: (packName: String, points: Long, priceInr: Double, refId: String, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    val audio = LocalGameAudio.current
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buy Points Packs",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Pay via UPI / QR • Submit UTR for quick credit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DEMO_TOPUP_PACKS.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { pack ->
                            val isHighlight = pack.tag == "POPULAR" || pack.tag == "BEST VALUE"
                            val borderColor = if (isHighlight) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isHighlight) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isBusy) {
                                        audio?.playTap()
                                        selectedPack = pack
                                    }
                                    .testTag("topup_pack_${pack.points}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = pack.name,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        pack.tag?.let { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (tag == "BEST VALUE") extras.success else extras.plum
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${formatPoints(pack.points)} pts",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Pay ${formatCurrencyInr(pack.priceInr)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (topUps.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(top = 2.dp))
                Text(
                    text = "My Top-Up Requests (${topUps.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                topUps.take(5).forEach { req ->
                    val statusColor = when (req.status) {
                        TopUpStatus.APPROVED -> extras.success
                        TopUpStatus.REJECTED -> extras.danger
                        else -> extras.gold
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${req.packName} • +${formatPoints(req.pointsAmount)} pts",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${formatCurrencyInr(req.priceInr)} • UTR: ${req.paymentRef}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = formatDateTime(req.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(label = req.status, color = statusColor)
                            }
                            if (!req.adminNote.isNullOrBlank()) {
                                Text(
                                    text = "Note: ${req.adminNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (req.status == TopUpStatus.REJECTED) extras.danger else extras.success
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPack?.let { pack ->
        UpiTopUpPaymentDialog(
            pack = pack,
            economy = economy,
            isBusy = isBusy,
            onDismiss = { selectedPack = null },
            onSubmit = { utr ->
                onRequestTopUp(pack.name, pack.points, pack.priceInr, utr) {
                    selectedPack = null
                }
            }
        )
    }
}

@Composable
private fun UpiTopUpPaymentDialog(
    pack: TopUpPack,
    economy: EconomySettingsEntity,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (utr: String) -> Unit
) {
    val context = LocalContext.current
    val extras = SpinEarnTokens.extras
    var utrInput by remember(pack.name) { mutableStateOf("") }
    var copiedUpi by remember { mutableStateOf(false) }
    var upiLaunchError by remember { mutableStateOf(false) }

    val upiUri = remember(economy.adminUpiId, economy.adminUpiName, pack.priceInr, pack.name) {
        UpiUtils.buildUpiUri(
            upiId = economy.adminUpiId,
            payeeName = economy.adminUpiName,
            amountInr = pack.priceInr,
            transactionNote = "SpinEarn ${pack.name}"
        )
    }
    val hasCustomQr = remember(economy.adminQrPath) {
        !economy.adminQrPath.isNullOrBlank() && File(economy.adminQrPath).exists()
    }
    val autoQrBitmap = remember(upiUri, hasCustomQr) {
        if (!hasCustomQr && UpiUtils.isValidUpiId(economy.adminUpiId)) {
            UpiUtils.generateQrBitmap(upiUri, sizePx = 512)
        } else null
    }
    val isUtrValid = UpiUtils.isValidUtr(utrInput)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Gradient Pack Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(extras.heroStart, MaterialTheme.colorScheme.primary)
                            )
                        )
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = pack.name.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "+${formatPoints(pack.points)} Points",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = extras.gold
                            ) {
                                Text(
                                    text = "Pay Exactly ${formatCurrencyInr(pack.priceInr)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF2B1B00),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_topup_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close payment dialog",
                                tint = Color.White
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // STEP 1: QR CODE & UPI ID
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StepHeader(number = "1", title = "Scan QR or Pay to UPI ID")

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hasCustomQr) {
                                    AsyncImage(
                                        model = economy.adminQrPath,
                                        contentDescription = "Payment QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(188.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else if (autoQrBitmap != null) {
                                    Image(
                                        bitmap = autoQrBitmap,
                                        contentDescription = "UPI QR Code for ${formatCurrencyInr(pack.priceInr)}",
                                        modifier = Modifier
                                            .size(188.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Text(
                                        text = "Use the UPI ID below to pay.",
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                                Text(
                                    text = economy.adminUpiName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1F2937)
                                )
                            }
                        }

                        // UPI ID Copy Chip
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "UPI ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = economy.adminUpiId,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("UPI ID", economy.adminUpiId))
                                        copiedUpi = true
                                    },
                                    modifier = Modifier.testTag("copy_admin_upi_button")
                                ) {
                                    Icon(
                                        imageVector = if (copiedUpi) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy UPI ID",
                                        tint = if (copiedUpi) extras.success else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                upiLaunchError = !UpiUtils.openUpiApp(context, upiUri)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_upi_app_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Pay ${formatCurrencyInr(pack.priceInr)} via UPI App",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (upiLaunchError) {
                            Text(
                                text = "No UPI app found on this device. Please scan the QR or copy the UPI ID above.",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.danger
                            )
                        }
                    }

                    HorizontalDivider()

                    // STEP 2: ENTER UTR NUMBER
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StepHeader(number = "2", title = "Enter 12-Digit UTR / Ref Number")

                        Text(
                            text = economy.paymentNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { raw ->
                                utrInput = raw.filter { it.isLetterOrDigit() }.take(22).uppercase()
                            },
                            label = { Text("UTR / Transaction Ref No.") },
                            placeholder = { Text("e.g., 432198765432") },
                            supportingText = {
                                Text(
                                    text = if (utrInput.isNotEmpty() && !isUtrValid) {
                                        "Enter 8–22 letters/numbers (usually 12-digit UTR)"
                                    } else {
                                        "${utrInput.length}/12+ chars • Checked before points are added"
                                    }
                                )
                            },
                            isError = utrInput.isNotEmpty() && !isUtrValid,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                keyboardType = KeyboardType.Ascii
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("topup_ref_input")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = extras.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Points are added quickly once your UTR is verified.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = { onSubmit(utrInput) },
                            enabled = !isBusy && isUtrValid,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(50.dp)
                                .testTag("submit_topup_request_button")
                        ) {
                            Text(
                                "Submit & Verify",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeader(number: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
