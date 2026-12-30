package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogEntity
import com.example.data.EconomySettingsEntity
import com.example.data.SupportTicketWithUser
import com.example.data.TicketStatus
import com.example.data.TopUpWithUser
import com.example.data.UserEntity
import com.example.data.WithdrawalStatus
import com.example.data.WithdrawalWithUser
import com.example.ui.AdminTab
import com.example.ui.components.ActivityRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.formatDate
import com.example.ui.formatDateTime
import com.example.ui.formatInr
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens

@Composable
fun AdminOverviewScreen(
    totalUsers: Int,
    pendingWithdrawals: Int,
    pendingTopUps: Int,
    totalPoints: Long,
    openTickets: Int,
    economy: EconomySettingsEntity,
    recentPending: List<WithdrawalWithUser>,
    onGoToTab: (AdminTab) -> Unit,
    onProcessWithdrawal: (id: Long, approve: Boolean, reason: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    var rejectTarget by remember { mutableStateOf<WithdrawalWithUser?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OwnerVsUserEarningsCard(
                economy = economy,
                totalUserPoints = totalPoints
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "TOTAL USERS",
                        value = "$totalUsers",
                        icon = Icons.Rounded.Group,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onGoToTab(AdminTab.USERS) }
                    )
                    StatTile(
                        label = "PENDING PAYOUTS",
                        value = "$pendingWithdrawals",
                        subtitle = if (pendingTopUps > 0) "+$pendingTopUps top-ups" else "withdrawals",
                        icon = Icons.Rounded.PendingActions,
                        accent = extras.gold,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onGoToTab(AdminTab.PAYOUTS) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "TOTAL POINTS",
                        value = formatPoints(totalPoints),
                        icon = Icons.Rounded.MonetizationOn,
                        accent = extras.success,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onGoToTab(AdminTab.GAMES) }
                    )
                    StatTile(
                        label = "OPEN TICKETS",
                        value = "$openTickets",
                        icon = Icons.Rounded.SupportAgent,
                        accent = extras.plum,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onGoToTab(AdminTab.TICKETS) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pending Requests", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onGoToTab(AdminTab.PAYOUTS) }) {
                    Text("See All")
                }
            }
        }

        if (recentPending.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Payments,
                    title = "All caught up!",
                    subtitle = "No pending withdrawal requests right now."
                )
            }
        } else {
            items(recentPending.take(5), key = { it.withdrawalId }) { req ->
                AdminWithdrawalCard(
                    req = req,
                    onApprove = { onProcessWithdrawal(req.withdrawalId, true, "Approved by admin.") },
                    onRejectClick = { rejectTarget = req }
                )
            }
        }
    }

    rejectTarget?.let { target ->
        RejectWithdrawalDialog(
            req = target,
            onDismiss = { rejectTarget = null },
            onConfirm = { reason ->
                onProcessWithdrawal(target.withdrawalId, false, reason)
                rejectTarget = null
            }
        )
    }
}

@Composable
fun AdminPayoutsScreen(
    withdrawals: List<WithdrawalWithUser>,
    topUps: List<TopUpWithUser>,
    economy: EconomySettingsEntity,
    isBusy: Boolean,
    onProcessWithdrawal: (id: Long, approve: Boolean, reason: String) -> Unit,
    onProcessTopUp: (id: Long, approve: Boolean, note: String) -> Unit,
    onSavePaymentSettings: (upiId: String, payeeName: String, qrPath: String?, paymentNote: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by rememberSaveable { mutableStateOf("topups") }
    var statusFilter by rememberSaveable { mutableStateOf("pending") }
    var rejectTarget by remember { mutableStateOf<WithdrawalWithUser?>(null) }
    var rejectTopUpTarget by remember { mutableStateOf<TopUpWithUser?>(null) }

    val filteredWithdrawals = remember(withdrawals, statusFilter) {
        if (statusFilter == "all") withdrawals else withdrawals.filter { it.status == statusFilter }
    }
    val filteredTopUps = remember(topUps, statusFilter) {
        if (statusFilter == "all") topUps else topUps.filter { it.status == statusFilter }
    }

    val pendingW = remember(withdrawals) { withdrawals.count { it.status == WithdrawalStatus.PENDING } }
    val pendingT = remember(topUps) { topUps.count { it.status == "pending" } }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = section == "topups",
                    onClick = { section = "topups" },
                    label = { Text("Top-Ups ($pendingT)") },
                    modifier = Modifier.testTag("admin_section_topups")
                )
            }
            item {
                FilterChip(
                    selected = section == "withdrawals",
                    onClick = { section = "withdrawals" },
                    label = { Text("Withdrawals ($pendingW)") },
                    modifier = Modifier.testTag("admin_section_withdrawals")
                )
            }
            item {
                FilterChip(
                    selected = section == "upi",
                    onClick = { section = "upi" },
                    label = { Text("UPI & QR Setup") },
                    modifier = Modifier.testTag("admin_section_upi")
                )
            }
        }

        if (section != "upi") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf("pending" to "Pending", "approved" to "Approved", "rejected" to "Rejected", "all" to "All")
                ) { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_payout_filter_$key")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                "upi" -> {
                    item {
                        AdminPaymentSettingsCard(
                            economy = economy,
                            isBusy = isBusy,
                            onSavePaymentSettings = onSavePaymentSettings
                        )
                    }
                }
                "withdrawals" -> {
                    if (filteredWithdrawals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Payments,
                                title = "No $statusFilter payouts",
                                subtitle = "Withdrawal requests submitted by users will appear here."
                            )
                        }
                    } else {
                        items(filteredWithdrawals, key = { it.withdrawalId }) { req ->
                            AdminWithdrawalCard(
                                req = req,
                                onApprove = { onProcessWithdrawal(req.withdrawalId, true, "Approved by admin.") },
                                onRejectClick = { rejectTarget = req }
                            )
                        }
                    }
                }
                else -> {
                    if (filteredTopUps.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Payments,
                                title = "No $statusFilter top-ups",
                                subtitle = "User UPI payment requests with UTR numbers will appear here for verification."
                            )
                        }
                    } else {
                        items(filteredTopUps, key = { it.topUpId }) { req ->
                            AdminTopUpCard(
                                req = req,
                                onApprove = { onProcessTopUp(req.topUpId, true, "UTR verified & points credited.") },
                                onReject = { rejectTopUpTarget = req }
                            )
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        RejectWithdrawalDialog(
            req = target,
            onDismiss = { rejectTarget = null },
            onConfirm = { reason ->
                onProcessWithdrawal(target.withdrawalId, false, reason)
                rejectTarget = null
            }
        )
    }

    rejectTopUpTarget?.let { target ->
        RejectTopUpDialog(
            req = target,
            onDismiss = { rejectTopUpTarget = null },
            onConfirm = { reason ->
                onProcessTopUp(target.topUpId, false, reason)
                rejectTopUpTarget = null
            }
        )
    }
}

@Composable
private fun RejectTopUpDialog(
    req: TopUpWithUser,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    val extras = SpinEarnTokens.extras
    var reason by remember { mutableStateOf("UTR not found in payment statement") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject Top-Up #${req.topUpId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "No points will be added to ${req.username} (UTR: ${req.paymentRef}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (shown to user)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reject_topup_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = reason.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = extras.danger),
                modifier = Modifier.testTag("confirm_reject_topup_button")
            ) {
                Text("Reject")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdminWithdrawalCard(
    req: WithdrawalWithUser,
    onApprove: () -> Unit,
    onRejectClick: () -> Unit
) {
    val extras = SpinEarnTokens.extras
    val statusColor = when (req.status) {
        WithdrawalStatus.APPROVED -> extras.success
        WithdrawalStatus.REJECTED -> extras.danger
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${req.withdrawalId} • ${req.username}",
                    style = MaterialTheme.typography.titleMedium
                )
                StatusPill(label = req.status, color = statusColor)
            }
            Text(
                text = "${formatPoints(req.amountPoints)} pts (${formatInr(req.amountPoints)}) • ${req.method}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Details: ${req.details}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Requested: ${formatDateTime(req.requestTimestamp)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!req.adminNotes.isNullOrBlank()) {
                Text(
                    text = "Note: ${req.adminNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (req.status == WithdrawalStatus.PENDING) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = extras.success),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("approve_withdrawal_${req.withdrawalId}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                    OutlinedButton(
                        onClick = onRejectClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.danger),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reject_withdrawal_${req.withdrawalId}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                }
            }
        }
    }
}

@Composable
private fun RejectWithdrawalDialog(
    req: WithdrawalWithUser,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    val extras = SpinEarnTokens.extras
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject Request #${req.withdrawalId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${formatPoints(req.amountPoints)} pts will automatically be refunded to ${req.username}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (required)") },
                    placeholder = { Text("e.g., Invalid UPI ID") },
                    minLines = 2,
                    modifier = Modifier.testTag("reject_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = reason.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = extras.danger),
                modifier = Modifier.testTag("confirm_reject_button")
            ) {
                Text("Reject & Refund")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminUsersScreen(
    users: List<UserEntity>,
    inspectedActivities: List<ActivityLogEntity>,
    isBusy: Boolean,
    onInspectUser: (Long?) -> Unit,
    onAdjustUser: (userId: Long, delta: String, spins: String, tokens: String, scratch: String, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<UserEntity?>(null) }

    val filtered = remember(users, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.username.lowercase().contains(q) ||
                it.userId.toString() == q ||
                it.referralCode.lowercase().contains(q)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search by username, ID, or code") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("admin_user_search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Group,
                        title = "No users found",
                        subtitle = "Registered accounts from the User Panel will show up here."
                    )
                }
            } else {
                items(filtered, key = { it.userId }) { user ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedUser = user
                                onInspectUser(user.userId)
                            }
                            .testTag("admin_user_card_${user.userId}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${user.username} (#${user.userId})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Code: ${user.referralCode}  •  Joined ${formatDate(user.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${formatPoints(user.points)} pts  •  ${user.spinsLeft} spins  •  ${user.slotsTokens} tokens  •  ${user.scratchCardsLeft} cards",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Manage user",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    selectedUser?.let { target ->
        ManageUserDialog(
            user = target,
            recentActivities = inspectedActivities,
            isBusy = isBusy,
            onDismiss = {
                selectedUser = null
                onInspectUser(null)
            },
            onSave = { delta, spins, tokens, scratch ->
                onAdjustUser(target.userId, delta, spins, tokens, scratch) {
                    selectedUser = null
                    onInspectUser(null)
                }
            }
        )
    }
}

@Composable
private fun ManageUserDialog(
    user: UserEntity,
    recentActivities: List<ActivityLogEntity>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (delta: String, spins: String, tokens: String, scratch: String) -> Unit
) {
    var pointsDelta by remember(user.userId) { mutableStateOf("0") }
    var spinsLeft by remember(user.userId) { mutableStateOf(user.spinsLeft.toString()) }
    var slotTokens by remember(user.userId) { mutableStateOf(user.slotsTokens.toString()) }
    var scratchCards by remember(user.userId) { mutableStateOf(user.scratchCardsLeft.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage ${user.username}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Current balance: ${formatPoints(user.points)} pts",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = pointsDelta,
                    onValueChange = { pointsDelta = it },
                    label = { Text("Points +/- (e.g. 500 or -100)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("admin_points_delta_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = spinsLeft,
                        onValueChange = { spinsLeft = it.filter(Char::isDigit) },
                        label = { Text("Spins") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = slotTokens,
                        onValueChange = { slotTokens = it.filter(Char::isDigit) },
                        label = { Text("Tokens") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = scratchCards,
                        onValueChange = { scratchCards = it.filter(Char::isDigit) },
                        label = { Text("Cards") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (recentActivities.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Recent Activity", style = MaterialTheme.typography.labelMedium)
                    recentActivities.take(3).forEach { act ->
                        ActivityRow(item = act)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pointsDelta, spinsLeft, slotTokens, scratchCards) },
                enabled = !isBusy,
                modifier = Modifier.testTag("admin_save_user_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AdminTicketsScreen(
    tickets: List<SupportTicketWithUser>,
    isBusy: Boolean,
    onReplyTicket: (ticketId: Long, reply: String, markResolved: Boolean, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SpinEarnTokens.extras
    var statusFilter by rememberSaveable { mutableStateOf("open") }
    var activeTicket by remember { mutableStateOf<SupportTicketWithUser?>(null) }

    val filtered = remember(tickets, statusFilter) {
        if (statusFilter == "all") tickets else tickets.filter { it.status == statusFilter }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("open" to "Open", "resolved" to "Resolved", "all" to "All")
                .forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) }
                    )
                }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.SupportAgent,
                        title = "No $statusFilter tickets",
                        subtitle = "Support messages submitted by users will appear here."
                    )
                }
            } else {
                items(filtered, key = { it.ticketId }) { ticket ->
                    val statusColor = if (ticket.status == TicketStatus.RESOLVED) extras.success else extras.gold
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ticket.subject}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusPill(label = ticket.status, color = statusColor)
                            }
                            Text(
                                text = "From: ${ticket.username} (#${ticket.userId}) • ${formatDateTime(ticket.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = ticket.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!ticket.adminReply.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = extras.successContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Reply: ${ticket.adminReply}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = { activeTicket = ticket },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = extras.plum),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reply_ticket_${ticket.ticketId}")
                            ) {
                                Text(if (ticket.status == TicketStatus.OPEN) "Reply & Resolve" else "Update Reply")
                            }
                        }
                    }
                }
            }
        }
    }

    activeTicket?.let { ticket ->
        var replyText by remember(ticket.ticketId) { mutableStateOf(ticket.adminReply.orEmpty()) }
        AlertDialog(
            onDismissRequest = { activeTicket = null },
            title = { Text("Ticket #${ticket.ticketId}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${ticket.username}: ${ticket.subject}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Admin Reply") },
                        minLines = 3,
                        modifier = Modifier.testTag("admin_ticket_reply_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyTicket(ticket.ticketId, replyText, true) {
                            activeTicket = null
                        }
                    },
                    enabled = !isBusy && replyText.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = extras.success)
                ) {
                    Text("Resolve")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTicket = null }) { Text("Cancel") }
            }
        )
    }
}
