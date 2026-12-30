package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object ReferralLinks {
    const val BASE_SHARE_URL = "https://spinearn.app/join"
    const val DEEP_LINK_BASE = "spinearn://join"

    fun buildShareLink(referralCode: String): String {
        val code = referralCode.trim().uppercase(Locale.US)
        return "$BASE_SHARE_URL?ref=${Uri.encode(code)}"
    }

    fun buildDeepLink(referralCode: String): String {
        val code = referralCode.trim().uppercase(Locale.US)
        return "$DEEP_LINK_BASE?ref=${Uri.encode(code)}"
    }

    fun buildShareMessage(referralCode: String, bonusPts: Long): String {
        val code = referralCode.trim().uppercase(Locale.US)
        val link = buildShareLink(code)
        return "Join SpinEarn and play 18 exciting arcade games! Use my invite link to get +$bonusPts bonus points:\n$link\n\nReferral Code: $code"
    }

    /**
     * Accepts either a raw referral code (e.g., "RAJ123") or a full pasted URL/deep-link
     * (e.g., "https://spinearn.app/join?ref=RAJ123" or "spinearn://join?ref=RAJ123").
     */
    fun extractCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        val refParam = parsed?.getQueryParameter("ref")
            ?: Regex("[?&]ref=([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)
                .find(trimmed)
                ?.groupValues
                ?.getOrNull(1)
        return (refParam ?: trimmed)
            .replace(Regex("[^A-Za-z0-9_]"), "")
            .uppercase(Locale.US)
    }
}

object UpiUtils {
    private val UPI_REGEX = Regex("^[a-zA-Z0-9._-]{2,256}@[a-zA-Z]{2,64}$")
    private val UTR_REGEX = Regex("^[A-Za-z0-9]{8,22}$")
    private const val QR_FILENAME = "admin_upi_qr.png"

    fun isValidUpiId(upiId: String): Boolean = UPI_REGEX.matches(upiId.trim())

    fun isValidUtr(utr: String): Boolean = UTR_REGEX.matches(utr.trim())

    fun buildUpiUri(
        upiId: String,
        payeeName: String,
        amountInr: Double? = null,
        transactionNote: String? = null
    ): String {
        val builder = Uri.parse("upi://pay").buildUpon()
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", payeeName.trim().ifEmpty { "SpinEarn" })
            .appendQueryParameter("cu", "INR")
        if (amountInr != null && amountInr > 0.0) {
            builder.appendQueryParameter("am", String.format(Locale.US, "%.2f", amountInr))
        }
        if (!transactionNote.isNullOrBlank()) {
            builder.appendQueryParameter("tn", transactionNote.trim().take(50))
        }
        return builder.build().toString()
    }

    /**
     * Generates a real, scannable QR code ImageBitmap using ZXing.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }.asImageBitmap()
        }.getOrNull()
    }

    /**
     * Safely copies a user-picked QR image from Android Photo Picker into internal app storage
     * so it persists across restarts with zero storage permissions.
     */
    fun copyQrImageToInternalStorage(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val targetFile = File(context.filesDir, QR_FILENAME)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            targetFile.absolutePath
        }.getOrNull()
    }

    fun deleteStoredQrImage(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun openUpiApp(context: Context, upiUriString: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUriString))
            val chooser = Intent.createChooser(intent, "Pay via UPI app")
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
