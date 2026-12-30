package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogEntity
import com.example.data.ActivityType
import com.example.ui.components.ActivityRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    WINS("Wins"),
    BONUSES("Bonuses & Ads"),
    WITHDRAWALS("Withdrawals"),
    REFERRALS("Referrals"),
    UPDATES("Updates")
}

@Composable
fun HistoryScreen(
    activities: List<ActivityLogEntity>,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }

    val totalEarned = remember(activities) {
        activities.filter { it.pointsChange > 0L }.sumOf { it.pointsChange }
    }
    val totalSpent = remember(activities) {
        activities.filter { it.pointsChange < 0L }.sumOf { -it.pointsChange }
    }

    val filtered = remember(activities, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> activities
            HistoryFilter.WINS -> activities.filter {
                it.activityType in setOf(
                    ActivityType.SPIN_WIN,
                    ActivityType.SLOT_WIN,
                    ActivityType.SCRATCH_WIN,
                    ActivityType.CASINO_WIN
                )
            }
            HistoryFilter.BONUSES -> activities.filter {
                it.activityType in setOf(
                    ActivityType.BONUS_CLAIM,
                    ActivityType.AD_REWARD,
                    ActivityType.TOPUP_CREDIT
                )
            }
            HistoryFilter.WITHDRAWALS -> activities.filter {
                it.activityType in setOf(
                    ActivityType.WITHDRAWAL_REQUEST,
                    ActivityType.WITHDRAWAL_APPROVED,
                    ActivityType.WITHDRAWAL_REJECTED
                )
            }
            HistoryFilter.REFERRALS -> activities.filter { it.activityType == ActivityType.REFERRAL }
            HistoryFilter.UPDATES -> activities.filter { it.activityType == ActivityType.ADMIN_UPDATE }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "Full Activity Log",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${filtered.size} recorded event${if (filtered.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extras.successContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "TOTAL EARNED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+${formatPoints(totalEarned)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = extras.success
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extras.dangerContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "TOTAL USED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "-${formatPoints(totalSpent)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = extras.danger
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(HistoryFilter.entries) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                    modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "No matching entries",
                        subtitle = "Play games, watch ads, or switch filters to see your full history."
                    )
                }
            } else {
                items(filtered, key = { it.logId }) { activity ->
                    ActivityRow(item = activity)
                }
            }
        }
    }
}
