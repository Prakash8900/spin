package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRules
import com.example.data.UserEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.formatDateTime
import com.example.ui.formatInr
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens

@Composable
fun RedeemScreen(
    user: UserEntity,
    withdrawals: List<WithdrawalEntity>,
    isBusy: Boolean,
    onSubmitWithdrawal: (amount: String, method: String, details: String, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    var amountInput by rememberSaveable { mutableStateOf("") }
    var selectedMethod by rememberSaveable { mutableStateOf(GameRules.withdrawalMethods.first()) }
    var detailsInput by rememberSaveable { mutableStateOf("") }

    val parsedAmount = amountInput.trim().toLongOrNull() ?: 0L
    val minPts = GameRules.MIN_WITHDRAWAL_POINTS
    val progressToMin = (user.points.toFloat() / minPts.toFloat()).coerceIn(0f, 1f)
    val isEligible = user.points >= minPts
    val remainingAfterRequest = (user.points - parsedAmount).coerceAtLeast(0L)
    val hasValidAmount = parsedAmount in minPts..user.points
    val methodMeta = withdrawalMethodMeta(selectedMethod)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gradient Hero Balance Card with Progress to Minimum Redemption
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    extras.heroStart,
                                    MaterialTheme.colorScheme.primary
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = "Wallet balance",
                                        tint = extras.gold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Redeemable Balance",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                    Text(
                                        text = "${formatPoints(user.points)} pts",
                                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "≈ ${formatInr(user.points)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = extras.gold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isEligible) Icons.Rounded.Verified else Icons.Rounded.CurrencyRupee,
                                        contentDescription = null,
                                        tint = if (isEligible) Color(0xFF86EFAC) else extras.gold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isEligible) {
                                            "Ready to redeem!"
                                        } else {
                                            "${formatPoints(minPts - user.points)} more pts to unlock payout"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Min ${formatPoints(minPts)} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressToMin },
                                color = if (isEligible) Color(0xFF4ADE80) else extras.gold,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }

        // Compact Simulation Notice
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extras.goldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = extras.onGoldContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.simulation_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.onGoldContainer
                    )
                }
            }
        }

        // Upgraded Redeem Form Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Redeem Points",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "100 pts = ₹0.25  •  Instant review queue",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }
                    }

                    // Step 1: Quick Amount Selector Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "1. Select Points",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val quickOptions = listOf(
                                500L to "500",
                                1000L to "1K",
                                2500L to "2.5K",
                                user.points to "MAX"
                            )
                            quickOptions.forEach { (pts, label) ->
                                val isMax = label == "MAX"
                                val usable = if (isMax) user.points >= minPts else user.points >= pts
                                val selected = parsedAmount == pts && pts > 0L
                                val chipBg by animateColorAsState(
                                    when {
                                        selected -> MaterialTheme.colorScheme.primary
                                        isMax && usable -> extras.goldContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (usable) 0.9f else 0.45f)
                                    },
                                    label = "redeem_chip_bg"
                                )
                                val chipFg = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    isMax && usable -> extras.onGoldContainer
                                    usable -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = chipBg,
                                    border = if (selected) BorderStroke(1.5.dp, extras.gold) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isBusy && pts >= minPts) {
                                            amountInput = pts.toString()
                                        }
                                        .testTag("redeem_quick_${label.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = chipFg
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Points to Redeem") },
                            placeholder = { Text("Enter at least ${formatPoints(minPts)} pts") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CurrencyRupee,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            isError = parsedAmount > 0L && !hasValidAmount,
                            supportingText = {
                                Text(
                                    when {
                                        parsedAmount == 0L -> "Minimum withdrawal is ${formatPoints(minPts)} pts"
                                        parsedAmount < minPts -> "Add at least ${formatPoints(minPts - parsedAmount)} more pts"
                                        parsedAmount > user.points -> "Exceeds available balance (${formatPoints(user.points)} pts)"
                                        else -> "Balance after request: ${formatPoints(remainingAfterRequest)} pts"
                                    }
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_amount_input")
                        )
                    }

                    // Live INR Payout Preview Box
                    if (parsedAmount > 0L) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (hasValidAmount) extras.successContainer else extras.dangerContainer,
                            border = BorderStroke(
                                1.dp,
                                (if (hasValidAmount) extras.success else extras.danger).copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (hasValidAmount) "Estimated Payout" else "Check Amount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasValidAmount) extras.success else extras.danger
                                    )
                                    Text(
                                        text = "${formatPoints(parsedAmount)} pts",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = if (hasValidAmount) extras.success else extras.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = formatInr(parsedAmount),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (hasValidAmount) extras.success else extras.danger
                                )
                            }
                        }
                    }

                    // Step 2: Visual 2x2 Payment Method Grid
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("withdraw_method_dropdown")
                    ) {
                        Text(
                            text = "2. Choose Payout Method",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val rows = GameRules.withdrawalMethods.chunked(2)
                        rows.forEach { rowMethods ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowMethods.forEach { method ->
                                    val meta = withdrawalMethodMeta(method)
                                    val isSelected = selectedMethod == method
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) meta.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.8.dp else 1.dp,
                                            color = if (isSelected) meta.accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !isBusy) {
                                                selectedMethod = method
                                            }
                                            .testTag("withdraw_method_${meta.tagKey}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(meta.accent.copy(alpha = if (isSelected) 0.22f else 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = meta.icon,
                                                    contentDescription = meta.shortLabel,
                                                    tint = meta.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = meta.shortLabel,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = meta.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowMethods.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Step 3: Dynamic Account Details Field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "3. Payout Account Details",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = detailsInput,
                            onValueChange = { detailsInput = it },
                            label = { Text(methodMeta.inputLabel) },
                            placeholder = { Text(methodMeta.inputPlaceholder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = methodMeta.icon,
                                    contentDescription = null,
                                    tint = methodMeta.accent
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = methodMeta.keyboardType),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_details_input")
                        )
                    }

                    Button(
                        onClick = {
                            onSubmitWithdrawal(amountInput, selectedMethod, detailsInput) {
                                amountInput = ""
                                detailsInput = ""
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_withdrawal_button")
                    ) {
                        Icon(
                            Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                isBusy -> "Submitting..."
                                hasValidAmount -> "Redeem ${formatPoints(parsedAmount)} pts (${formatInr(parsedAmount)})"
                                else -> "Submit Redeem Request"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // My Withdrawal Requests History
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Requests",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                if (withdrawals.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${withdrawals.size} total",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (withdrawals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Payments,
                    title = "No withdrawal requests",
                    subtitle = "Once you submit a redeem request, track its approval status right here."
                )
            }
        } else {
            items(withdrawals, key = { it.withdrawalId }) { req ->
                val statusColor = when (req.status) {
                    WithdrawalStatus.APPROVED -> extras.success
                    WithdrawalStatus.REJECTED -> extras.danger
                    else -> extras.gold
                }
                val meta = withdrawalMethodMeta(req.method)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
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
                                    .background(meta.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = meta.shortLabel,
                                    tint = meta.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${formatPoints(req.amountPoints)} pts",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Payout: ${formatInr(req.amountPoints)}  •  ${meta.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(label = req.status, color = statusColor)
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = req.details,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatDateTime(req.requestTimestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!req.adminNotes.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Note: ${req.adminNotes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MethodMeta(
    val shortLabel: String,
    val tagKey: String,
    val icon: ImageVector,
    val accent: Color,
    val inputLabel: String,
    val inputPlaceholder: String,
    val keyboardType: KeyboardType
)

private fun withdrawalMethodMeta(method: String): MethodMeta {
    val lower = method.lowercase()
    return when {
        "upi" in lower -> MethodMeta(
            shortLabel = "UPI",
            tagKey = "upi",
            icon = Icons.Rounded.QrCode2,
            accent = Color(0xFF7C3AED),
            inputLabel = "UPI ID (Demo)",
            inputPlaceholder = "e.g., yourname@upi",
            keyboardType = KeyboardType.Email
        )
        "paypal" in lower -> MethodMeta(
            shortLabel = "PayPal",
            tagKey = "paypal",
            icon = Icons.Rounded.Language,
            accent = Color(0xFF0284C7),
            inputLabel = "PayPal Email (Demo)",
            inputPlaceholder = "e.g., you@example.com",
            keyboardType = KeyboardType.Email
        )
        "bank" in lower -> MethodMeta(
            shortLabel = "Bank",
            tagKey = "bank",
            icon = Icons.Rounded.AccountBalance,
            accent = Color(0xFF0F766E),
            inputLabel = "Account No. & IFSC (Demo)",
            inputPlaceholder = "e.g., 1234567890 / SBIN0001234",
            keyboardType = KeyboardType.Text
        )
        else -> MethodMeta(
            shortLabel = "Amazon Pay",
            tagKey = "amazon",
            icon = Icons.Rounded.CardGiftcard,
            accent = Color(0xFFD97706),
            inputLabel = "Amazon Pay Email / Phone",
            inputPlaceholder = "e.g., 9876543210 or email",
            keyboardType = KeyboardType.Text
        )
    }
}
