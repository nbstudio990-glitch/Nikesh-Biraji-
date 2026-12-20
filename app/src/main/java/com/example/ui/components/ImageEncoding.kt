package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.example.data.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Downscales and compresses an image picked via Android Photo Picker into a compact
 * `data:image/jpeg;base64,...` string safe for real-time Firestore storage across devices.
 */
suspend fun encodePickedImageToDataUri(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int,
    maxChars: Int
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected photo.")

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        val srcW = boundsOpts.outWidth.coerceAtLeast(1)
        val srcH = boundsOpts.outHeight.coerceAtLeast(1)

        var sampleSize = 1
        while (srcW / (sampleSize * 2) >= maxDimensionPx && srcH / (sampleSize * 2) >= maxDimensionPx) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: error("Selected file is not a valid image.")

        compressBitmapToDataUri(decoded, maxDimensionPx, maxChars)
    }
}

suspend fun encodeBitmapToDataUri(
    bitmap: Bitmap,
    maxDimensionPx: Int,
    maxChars: Int
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        compressBitmapToDataUri(copy, maxDimensionPx, maxChars)
    }
}

private fun compressBitmapToDataUri(
    decoded: Bitmap,
    maxDimensionPx: Int,
    maxChars: Int
): String {
    val scale = maxDimensionPx.toFloat() / max(decoded.width, decoded.height).toFloat()
    var workingBitmap = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
            true
        ).also {
            if (it !== decoded) decoded.recycle()
        }
    } else {
        decoded
    }

    var quality = 78
    var encodedUri: String? = null
    while (quality >= 38) {
        val out = ByteArrayOutputStream()
        workingBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val candidate = "data:image/jpeg;base64,$b64"
        if (candidate.length <= maxChars) {
            encodedUri = candidate
            break
        }
        quality -= 10
    }

    if (encodedUri == null) {
        val smaller = Bitmap.createScaledBitmap(
            workingBitmap,
            (workingBitmap.width * 0.65f).roundToInt().coerceAtLeast(64),
            (workingBitmap.height * 0.65f).roundToInt().coerceAtLeast(64),
            true
        )
        if (smaller !== workingBitmap) {
            workingBitmap.recycle()
            workingBitmap = smaller
        }
        val out = ByteArrayOutputStream()
        workingBitmap.compress(Bitmap.CompressFormat.JPEG, 55, out)
        val candidate = "data:image/jpeg;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
        require(candidate.length <= maxChars) { "Photo is too large even after compression. Please pick a smaller image." }
        encodedUri = candidate
    }

    workingBitmap.recycle()
    return encodedUri
}

fun decodeDataUriImageBitmap(imageData: String?): ImageBitmap? {
    if (imageData.isNullOrBlank() || !imageData.startsWith("data:image/")) return null
    val commaIndex = imageData.indexOf(',')
    if (commaIndex == -1 || commaIndex >= imageData.lastIndex) return null
    return runCatching {
        val base64Part = imageData.substring(commaIndex + 1)
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

suspend fun shareReviewWithPhotos(
    context: Context,
    subject: String,
    shareText: String,
    photoDataUris: List<String>
) = withContext(Dispatchers.IO) {
    val shareDir = File(context.cacheDir, "share_images").apply {
        if (exists()) {
            listFiles()?.forEach { it.delete() }
        } else {
            mkdirs()
        }
    }
    val contentUris = ArrayList<Uri>()
    val authority = "${context.packageName}.fileprovider"

    photoDataUris.take(4).forEachIndexed { idx, dataUri ->
        if (dataUri.startsWith("data:image/")) {
            val comma = dataUri.indexOf(',')
            if (comma != -1 && comma < dataUri.lastIndex) {
                runCatching {
                    val bytes = Base64.decode(dataUri.substring(comma + 1), Base64.DEFAULT)
                    val outFile = File(shareDir, "nb_shop_review_${System.currentTimeMillis()}_$idx.jpg")
                    FileOutputStream(outFile).use { it.write(bytes) }
                    contentUris.add(FileProvider.getUriForFile(context, authority, outFile))
                }
            }
        }
    }

    withContext(Dispatchers.Main) {
        val sendIntent = if (contentUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, contentUris.first())
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else if (contentUris.size > 1) {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, contentUris)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share NB Shop Review"))
    }
}

suspend fun shareProductWithPhoto(
    context: Context,
    product: Product,
    @DrawableRes fallbackDrawableRes: Int,
    preferWhatsApp: Boolean = false
) = withContext(Dispatchers.IO) {
    val shareDir = File(context.cacheDir, "share_images").apply {
        if (exists()) {
            listFiles()?.forEach { it.delete() }
        } else {
            mkdirs()
        }
    }

    val coverUrl = product.coverImageUrl
    val imageBytes: ByteArray? = when {
        !coverUrl.isNullOrBlank() && coverUrl.startsWith("data:image/") -> {
            val comma = coverUrl.indexOf(',')
            if (comma != -1 && comma < coverUrl.lastIndex) {
                runCatching { Base64.decode(coverUrl.substring(comma + 1), Base64.DEFAULT) }.getOrNull()
            } else null
        }
        !coverUrl.isNullOrBlank() && (coverUrl.startsWith("https://") || coverUrl.startsWith("http://")) -> {
            runCatching {
                val conn = (URL(coverUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    instanceFollowRedirects = true
                }
                conn.inputStream.use { it.readBytes() }.also { conn.disconnect() }
            }.getOrNull()
        }
        else -> null
    } ?: runCatching {
        BitmapFactory.decodeResource(context.resources, fallbackDrawableRes)?.let { bmp ->
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
            bmp.recycle()
            out.toByteArray()
        }
    }.getOrNull()

    val photoUri: Uri? = if (imageBytes != null && imageBytes.isNotEmpty()) {
        runCatching {
            val outFile = File(shareDir, "nb_shop_product_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { it.write(imageBytes) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    } else null

    val mrpLine = if (product.originalPrice != null && product.originalPrice > product.price) {
        val savings = product.originalPrice - product.price
        "Price: ${formatCurrency(product.price)} (MRP ${formatCurrency(product.originalPrice)} · ${product.discountPercent}% OFF · Save ${formatCurrency(savings)})"
    } else {
        "Price: ${formatCurrency(product.price)}"
    }

    val specLine = listOfNotNull(
        product.brand?.takeIf { it.isNotBlank() },
        product.category.takeIf { it.isNotBlank() },
        product.unitOrSize?.takeIf { it.isNotBlank() },
        product.condition?.takeIf { it.isNotBlank() }
    ).joinToString(" · ")

    val highlightsPreview = product.highlights
        ?.split("\n", "•")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.take(3)
        ?.joinToString("\n") { "• $it" }

    val shareBody = buildString {
        appendLine("🛍️ *${product.title}*")
        if (specLine.isNotBlank()) appendLine(specLine)
        appendLine(mrpLine)
        appendLine("⭐ ${String.format(Locale.US, "%.1f", product.rating)} Rating · Seller: ${com.example.data.model.sanitizeStoreName(product.sellerName)}")
        if (!highlightsPreview.isNullOrBlank()) {
            appendLine()
            appendLine(highlightsPreview)
        }
        appendLine()
        append("Order now on *NB Shop* — Fast Delivery, 7-Day Returns & Instant GST Bill!")
    }

    withContext(Dispatchers.Main) {
        val baseIntent = if (photoUri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, photoUri)
                putExtra(Intent.EXTRA_SUBJECT, "NB Shop: ${product.title}")
                putExtra(Intent.EXTRA_TEXT, shareBody)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "NB Shop: ${product.title}")
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }
        }

        val pm = context.packageManager
        val whatsAppPackage = if (preferWhatsApp) {
            listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
            }
        } else null

        if (whatsAppPackage != null) {
            baseIntent.setPackage(whatsAppPackage)
            runCatching {
                context.startActivity(baseIntent)
            }.onFailure {
                baseIntent.setPackage(null)
                context.startActivity(Intent.createChooser(baseIntent, "Share ${product.title}"))
            }
        } else {
            if (preferWhatsApp) {
                Toast.makeText(context, "WhatsApp not found — opening share menu", Toast.LENGTH_SHORT).show()
            }
            context.startActivity(Intent.createChooser(baseIntent, "Share ${product.title} via"))
        }
    }
}


