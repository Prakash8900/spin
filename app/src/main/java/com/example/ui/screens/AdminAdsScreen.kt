package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomAdEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.formatCurrencyInr
import com.example.ui.theme.SpinEarnTokens
import java.util.Locale

fun LazyListScope.adminAdsItems(
    ads: List<CustomAdEntity>,
    onAddClick: () -> Unit,
    onEditClick: (CustomAdEntity) -> Unit,
    onToggleAd: (CustomAdEntity, Boolean) -> Unit,
    onDeleteAd: (Long) -> Unit
) {
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SpinEarnTokens.extras.goldContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage Rewarded Ads (${ads.count { it.isActive }}/${ads.size} Live)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Add sponsor ads users can watch to earn points & generate owner revenue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpinEarnTokens.extras.gold,
                        contentColor = SpinEarnTokens.extras.onGoldContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_add_ad_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Ad")
                }
            }
        }
    }

    if (ads.isEmpty()) {
        item {
            EmptyStateCard(
                icon = Icons.Rounded.OndemandVideo,
                title = "No custom ads yet",
                subtitle = "Tap Add Ad above to publish a rewarded ad users can watch inside the app."
            )
        }
    } else {
        items(ads, key = { "ad_${it.adId}" }) { ad ->
            AdminCustomAdCard(
                ad = ad,
                onToggle = { onToggleAd(ad, it) },
                onEdit = { onEditClick(ad) },
                onDelete = { onDeleteAd(ad.adId) }
            )
        }
    }
}

@Composable
private fun AdminCustomAdCard(
    ad: CustomAdEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = SpinEarnTokens.extras
    val totalRev = ad.totalViews * ad.ownerRevenueInr

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_ad_card_${ad.adId}")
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
                        .background(
                            if (ad.isActive) extras.goldContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OndemandVideo,
                        contentDescription = null,
                        tint = if (ad.isActive) extras.onGoldContainer else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ad.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (ad.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "${ad.sponsorName} • ${ad.durationSec}s clip",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = ad.isActive,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("admin_ad_toggle_${ad.adId}")
                )
            }

            Text(
                text = ad.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(label = "+${ad.rewardPts} pts", color = extras.success)
                    StatusPill(label = "${formatCurrencyInr(ad.ownerRevenueInr)}/view", color = extras.plum)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("admin_edit_ad_${ad.adId}")) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit ad",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("admin_delete_ad_${ad.adId}")) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete ad",
                            tint = extras.danger
                        )
                    }
                }
            }

            Text(
                text = "Views: ${ad.totalViews}  •  Earned Revenue: ${formatCurrencyInr(totalRev)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = extras.success
            )
        }
    }
}

@Composable
fun EditCustomAdDialog(
    initial: CustomAdEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        adId: Long,
        title: String,
        description: String,
        sponsor: String,
        rewardPts: String,
        durationSec: String,
        ownerRev: String,
        isActive: Boolean
    ) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var sponsor by remember(initial) { mutableStateOf(initial?.sponsorName.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var rewardPts by remember(initial) { mutableStateOf((initial?.rewardPts ?: 20L).toString()) }
    var durationSec by remember(initial) { mutableStateOf((initial?.durationSec ?: 5).toString()) }
    var ownerRev by remember(initial) {
        mutableStateOf(String.format(Locale.US, "%.2f", initial?.ownerRevenueInr ?: 0.50))
    }
    var isActive by remember(initial) { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Publish New Ad" else "Edit Ad") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Ad Title") },
                    placeholder = { Text("e.g., Summer Mega Offer") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_title_input")
                )
                OutlinedTextField(
                    value = sponsor,
                    onValueChange = { sponsor = it },
                    label = { Text("Sponsor / Brand Name") },
                    placeholder = { Text("e.g., GearHub") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_sponsor_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Ad Message / Description") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardPts,
                        onValueChange = { rewardPts = it.filter(Char::isDigit) },
                        label = { Text("User Pts") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_ad_reward_input")
                    )
                    OutlinedTextField(
                        value = durationSec,
                        onValueChange = { durationSec = it.filter(Char::isDigit) },
                        label = { Text("Sec (2-60)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = ownerRev,
                    onValueChange = { ownerRev = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Owner Revenue per View (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_revenue_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active (visible to users)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial?.adId ?: 0L,
                        title,
                        description,
                        sponsor,
                        rewardPts,
                        durationSec,
                        ownerRev,
                        isActive
                    )
                },
                enabled = !isBusy && title.trim().length >= 3 && sponsor.trim().length >= 2,
                modifier = Modifier.testTag("admin_save_ad_button")
            ) {
                Text(if (initial == null) "Publish" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
