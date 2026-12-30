package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.CustomAdEntity
import com.example.data.EconomySettingsEntity
import com.example.data.SupportTicketEntity
import com.example.data.TicketStatus
import com.example.data.TopUpRequestEntity
import com.example.data.UserEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.formatDate
import com.example.ui.formatDateTime
import com.example.ui.formatPoints
import com.example.ui.theme.SpinEarnTokens
import com.example.util.ReferralLinks

@Composable
fun ProfileScreen(
    user: UserEntity,
    tickets: List<SupportTicketEntity>,
    economy: EconomySettingsEntity,
    activeAds: List<CustomAdEntity>,
    referredUsers: List<UserEntity>,
    referralBonusEarned: Long,
    adViewsToday: Int,
    topUps: List<TopUpRequestEntity>,
    sfxEnabled: Boolean,
    musicEnabled: Boolean,
    isBusy: Boolean,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit,
    onApplyReferralCode: (code: String, onSuccess: () -> Unit) -> Unit,
    onClaimCustomAd: (adId: Long) -> Unit,
    onClaimRewardedAd: () -> Unit,
    onRequestTopUp: (packName: String, points: Long, priceInr: Double, refId: String, onSuccess: () -> Unit) -> Unit,
    onChangePassword: (current: String, newPw: String, confirm: String, onSuccess: () -> Unit) -> Unit,
    onSubmitTicket: (subject: String, message: String, onSuccess: () -> Unit) -> Unit,
    onOpenAdminPortal: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extras = SpinEarnTokens.extras
    var showChangePwDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }
    var lateRefCode by rememberSaveable { mutableStateOf("") }
    var ticketSubject by rememberSaveable { mutableStateOf("") }
    var ticketMessage by rememberSaveable { mutableStateOf("") }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapMs by remember { mutableStateOf(0L) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Card (fixed: displays real createdAt from DB!)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.username.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.username,
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Member since ${formatDate(user.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!user.referredBy.isNullOrBlank()) {
                                Text(
                                    text = "Referred by ${user.referredBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.plum
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extras.successContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = extras.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Google Account Connected • Cloud Sync Active",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = extras.success
                            )
                        }
                    }
                }
            }
        }

        // Sound & Music Preferences
        item {
            AudioPreferencesCard(
                sfxEnabled = sfxEnabled,
                musicEnabled = musicEnabled,
                onToggleSfx = onToggleSfx,
                onToggleMusic = onToggleMusic
            )
        }

        // Real DB Referral Code & Tracking Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = extras.plumContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = null,
                            tint = extras.plum,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Refer & Earn (+${economy.referralBonusPts} pts each)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Share your personal code below. Both you and your friend receive bonus points when they apply it!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Live Referral Summary Strip
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "FRIENDS INVITED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${referredUsers.size}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = extras.plum
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "REFERRAL EARNED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+${formatPoints(referralBonusEarned)} pts",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = extras.success
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "REFERRAL CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = user.referralCode,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = extras.plum
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Referral Code", user.referralCode))
                                    copiedNotice = "Referral code copied!"
                                },
                                modifier = Modifier.testTag("copy_referral_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy referral code", tint = extras.plum)
                            }
                        }
                    }

                    // Shareable Invite Link Box
                    val referralLink = remember(user.referralCode) {
                        ReferralLinks.buildShareLink(user.referralCode)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "INVITE LINK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = referralLink,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Referral Link", referralLink))
                                    copiedNotice = "Invite link copied!"
                                },
                                modifier = Modifier.testTag("copy_referral_link_button")
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy invite link",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    ReferralLinks.buildShareMessage(user.referralCode, economy.referralBonusPts)
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share invite link"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = extras.plum),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_referral_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Share Invite Link (+${economy.referralBonusPts} pts each)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    copiedNotice?.let { notice ->
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = extras.success
                        )
                    }

                    // One-time late referral code or link entry
                    if (user.referredBy.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = lateRefCode,
                                onValueChange = { lateRefCode = it },
                                label = { Text("Have a friend's code or link?") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("late_referral_input")
                            )
                            Button(
                                onClick = {
                                    onApplyReferralCode(lateRefCode) { lateRefCode = "" }
                                },
                                enabled = !isBusy && ReferralLinks.extractCode(lateRefCode).length >= 3,
                                colors = ButtonDefaults.buttonColors(containerColor = extras.plum),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("apply_late_referral_button")
                            ) {
                                Text("Apply")
                            }
                        }
                    }

                    if (referredUsers.isNotEmpty()) {
                        Text(
                            text = "Referred Friends",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        referredUsers.take(5).forEach { friend ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = friend.username,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Joined ${formatDate(friend.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Watch Rewarded Ads (Custom Sponsor Clips + Demo Fallback)
        item {
            RewardedAdCard(
                economy = economy,
                activeAds = activeAds,
                adViewsToday = adViewsToday,
                isBusy = isBusy,
                onClaimCustomAd = onClaimCustomAd,
                onClaimFallbackAd = onClaimRewardedAd
            )
        }

        // UPI QR Point Top-Up Packs (UTR Verification)
        item {
            PointTopUpPacksCard(
                economy = economy,
                topUps = topUps,
                isBusy = isBusy,
                onRequestTopUp = onRequestTopUp
            )
        }

        // Customer Support Ticket Form
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Customer Support", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Send a message directly to our support team.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = ticketSubject,
                        onValueChange = { ticketSubject = it },
                        label = { Text("Subject") },
                        placeholder = { Text("e.g., Withdrawal question") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_subject_input")
                    )
                    OutlinedTextField(
                        value = ticketMessage,
                        onValueChange = { ticketMessage = it },
                        label = { Text("Message") },
                        placeholder = { Text("Describe your issue clearly...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_message_input")
                    )
                    Button(
                        onClick = {
                            onSubmitTicket(ticketSubject, ticketMessage) {
                                ticketSubject = ""
                                ticketMessage = ""
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_support_ticket_button")
                    ) {
                        Text("Send Support Ticket")
                    }
                }
            }
        }

        // My Support Tickets
        item {
            Text(
                text = "My Tickets (${tickets.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (tickets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.SupportAgent,
                    title = "No support tickets",
                    subtitle = "Submit a message above and track support replies right here."
                )
            }
        } else {
            items(tickets, key = { it.ticketId }) { ticket ->
                val color = if (ticket.status == TicketStatus.RESOLVED) extras.success else extras.gold
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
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
                                text = ticket.subject,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(label = ticket.status, color = color)
                        }
                        Text(
                            text = ticket.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDateTime(ticket.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!ticket.adminReply.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = extras.successContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Support reply: ${ticket.adminReply}",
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

        // Logout button
        item {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(
                    containerColor = extras.dangerContainer,
                    contentColor = extras.danger
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Out", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }

            // Subtle version footer (5 quick taps open the Owner Portal)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        versionTapCount = if (now - lastVersionTapMs < 1500L) versionTapCount + 1 else 1
                        lastVersionTapMs = now
                        if (versionTapCount >= 5) {
                            versionTapCount = 0
                            onOpenAdminPortal()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SpinEarn • v1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }

    if (showChangePwDialog) {
        ChangePasswordDialog(
            isBusy = isBusy,
            onDismiss = { showChangePwDialog = false },
            onSubmit = { cur, newPw, conf ->
                onChangePassword(cur, newPw, conf) {
                    showChangePwDialog = false
                }
            }
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (current: String, newPw: String, confirm: String) -> Unit
) {
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it },
                    label = { Text("Current Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.testTag("cp_current_input")
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text("New Password (min 6)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.testTag("cp_new_input")
                )
                OutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it },
                    label = { Text("Confirm New Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.testTag("cp_confirm_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(currentPw, newPw, confirmPw) },
                enabled = !isBusy,
                modifier = Modifier.testTag("cp_save_button")
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
