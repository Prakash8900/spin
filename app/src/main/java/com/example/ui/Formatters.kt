package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.OndemandVideo
import com.example.data.ActivityType
import com.example.data.GameRules
import com.example.ui.theme.SpinEarnTokens
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatCurrencyInr(amount: Double): String {
    return String.format(Locale.US, "₹%.2f", amount)
}

fun formatPoints(value: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(value)
}

fun formatInr(points: Long): String {
    return String.format(Locale.US, "₹%.2f", GameRules.pointsToInr(points))
}

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
    return sdf.format(Date(timestamp))
}

fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    return sdf.format(Date(timestamp))
}

fun formatTimeAgo(timestamp: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestamp) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        diffSec < 604800 -> "${diffSec / 86400}d ago"
        else -> formatDate(timestamp)
    }
}

fun activityIcon(type: String): ImageVector = when (type) {
    ActivityType.SPIN_WIN, ActivityType.CASINO_WIN -> Icons.Rounded.EmojiEvents
    ActivityType.SLOT_WIN -> Icons.Rounded.Casino
    ActivityType.SCRATCH_WIN -> Icons.Rounded.ConfirmationNumber
    ActivityType.BONUS_CLAIM -> Icons.Rounded.CalendarMonth
    ActivityType.REFERRAL -> Icons.Rounded.GroupAdd
    ActivityType.WITHDRAWAL_REQUEST -> Icons.Rounded.Payments
    ActivityType.WITHDRAWAL_APPROVED -> Icons.Rounded.CheckCircle
    ActivityType.WITHDRAWAL_REJECTED -> Icons.Rounded.Replay
    ActivityType.ADMIN_UPDATE -> Icons.Rounded.AdminPanelSettings
    ActivityType.AD_REWARD -> Icons.Rounded.OndemandVideo
    ActivityType.TOPUP_CREDIT -> Icons.Rounded.AddCard
    ActivityType.SLOT_LOSS, ActivityType.SCRATCH_LOSS, ActivityType.CASINO_LOSS -> Icons.Rounded.Cancel
    else -> Icons.Rounded.Info
}

@Composable
fun activityAccent(type: String): Color {
    val extras = SpinEarnTokens.extras
    return when (type) {
        ActivityType.SPIN_WIN,
        ActivityType.SLOT_WIN,
        ActivityType.SCRATCH_WIN,
        ActivityType.CASINO_WIN,
        ActivityType.WITHDRAWAL_APPROVED -> extras.success
        ActivityType.BONUS_CLAIM,
        ActivityType.TOPUP_CREDIT -> androidx.compose.material3.MaterialTheme.colorScheme.primary
        ActivityType.REFERRAL,
        ActivityType.ADMIN_UPDATE -> extras.plum
        ActivityType.WITHDRAWAL_REQUEST,
        ActivityType.AD_REWARD -> extras.gold
        ActivityType.WITHDRAWAL_REJECTED -> extras.danger
        ActivityType.SLOT_LOSS,
        ActivityType.SCRATCH_LOSS,
        ActivityType.CASINO_LOSS -> androidx.compose.material3.MaterialTheme.colorScheme.outline
        else -> androidx.compose.material3.MaterialTheme.colorScheme.primary
    }
}
