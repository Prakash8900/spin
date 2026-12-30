package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogEntity
import com.example.data.ActivityType
import com.example.ui.components.ActivityRow
import com.example.ui.components.EmptyStateCard

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    WINS("Wins"),
    BONUSES("Bonuses"),
    WITHDRAWALS("Withdrawals"),
    REFERRALS("Referrals"),
    ADMIN("Admin")
}

@Composable
fun HistoryScreen(
    activities: List<ActivityLogEntity>,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }

    val filtered = remember(activities, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> activities
            HistoryFilter.WINS -> activities.filter {
                it.activityType in setOf(
                    ActivityType.SPIN_WIN,
                    ActivityType.SLOT_WIN,
                    ActivityType.SCRATCH_WIN
                )
            }
            HistoryFilter.BONUSES -> activities.filter { it.activityType == ActivityType.BONUS_CLAIM }
            HistoryFilter.WITHDRAWALS -> activities.filter {
                it.activityType in setOf(
                    ActivityType.WITHDRAWAL_REQUEST,
                    ActivityType.WITHDRAWAL_APPROVED,
                    ActivityType.WITHDRAWAL_REJECTED
                )
            }
            HistoryFilter.REFERRALS -> activities.filter { it.activityType == ActivityType.REFERRAL }
            HistoryFilter.ADMIN -> activities.filter { it.activityType == ActivityType.ADMIN_UPDATE }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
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
                        subtitle = "Play games, claim daily bonuses, or switch filters to see your full history."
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
