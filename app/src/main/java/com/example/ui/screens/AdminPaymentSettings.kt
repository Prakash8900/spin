package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.EconomySettingsEntity
import com.example.ui.theme.SpinEarnTokens
import com.example.util.UpiUtils
import java.io.File

@Composable
fun AdminPaymentSettingsCard(
    economy: EconomySettingsEntity,
    isBusy: Boolean,
    onSavePaymentSettings: (
        upiId: String,
        payeeName: String,
        qrPath: String?,
        paymentNote: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extras = SpinEarnTokens.extras

    var upiId by remember(economy.adminUpiId) { mutableStateOf(economy.adminUpiId) }
    var payeeName by remember(economy.adminUpiName) { mutableStateOf(economy.adminUpiName) }
    var qrPath by remember(economy.adminQrPath) { mutableStateOf(economy.adminQrPath) }
    var paymentNote by remember(economy.paymentNote) { mutableStateOf(economy.paymentNote) }
    var qrVersion by remember { mutableStateOf(0) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = UpiUtils.copyQrImageToInternalStorage(context, uri)
            if (savedPath != null) {
                qrPath = savedPath
                qrVersion++
                // Persist immediately so Admin doesn't lose uploaded QR if they switch tabs
                onSavePaymentSettings(upiId, payeeName, savedPath, paymentNote)
            }
        }
    }

    val hasCustomQr = remember(qrPath, qrVersion) {
        !qrPath.isNullOrBlank() && File(qrPath!!).exists()
    }
    val autoQrBitmap = remember(upiId, payeeName) {
        if (UpiUtils.isValidUpiId(upiId)) {
            val uri = UpiUtils.buildUpiUri(upiId = upiId, payeeName = payeeName)
            UpiUtils.generateQrBitmap(uri, sizePx = 420)
        } else null
    }
    val upiValid = UpiUtils.isValidUpiId(upiId)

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
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UPI & QR Payment Setup",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Shown to users when buying points packs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // QR Code Preview Box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasCustomQr) {
                        AsyncImage(
                            model = "${qrPath}?v=$qrVersion",
                            contentDescription = "Custom Admin UPI QR Code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Text(
                            text = "Custom uploaded QR code active",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = extras.success
                        )
                    } else if (autoQrBitmap != null) {
                        Image(
                            bitmap = autoQrBitmap,
                            contentDescription = "Auto-generated UPI QR Code",
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Text(
                            text = "Auto-generated scannable UPI QR",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Enter a valid UPI ID or upload a QR image",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_upload_qr_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasCustomQr) "Change QR" else "Upload QR", maxLines = 1)
                        }
                        if (hasCustomQr) {
                            OutlinedButton(
                                onClick = {
                                    UpiUtils.deleteStoredQrImage(qrPath)
                                    qrPath = null
                                    qrVersion++
                                    onSavePaymentSettings(upiId, payeeName, null, paymentNote)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_remove_qr_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove custom QR",
                                    tint = extras.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.trim() },
                label = { Text("Admin UPI ID") },
                placeholder = { Text("e.g., yourname@ybl") },
                leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                isError = upiId.isNotEmpty() && !upiValid,
                supportingText = {
                    if (upiId.isNotEmpty() && !upiValid) {
                        Text("Enter valid UPI format like name@okaxis or 98xxxxxx@ybl")
                    } else {
                        Text("Auto-generated UPI QR syncs to all devices via Firebase.")
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_upi_id_input")
            )

            OutlinedTextField(
                value = payeeName,
                onValueChange = { payeeName = it },
                label = { Text("Merchant / Payee Name") },
                placeholder = { Text("e.g., SpinEarn Official") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_upi_name_input")
            )

            OutlinedTextField(
                value = paymentNote,
                onValueChange = { paymentNote = it },
                label = { Text("Payment Instructions for Users") },
                placeholder = { Text("Pay exact amount and submit 12-digit UTR number.") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_payment_note_input")
            )

            Button(
                onClick = { onSavePaymentSettings(upiId, payeeName, qrPath, paymentNote) },
                enabled = !isBusy && upiValid && payeeName.trim().length >= 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_upi_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Save Payment Settings",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
