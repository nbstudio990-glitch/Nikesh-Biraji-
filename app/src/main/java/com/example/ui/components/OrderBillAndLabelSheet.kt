package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderBill
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun decodeRoundedLogoBitmap(context: Context, sizePx: Int = 144): Bitmap? {
    return try {
        val raw = BitmapFactory.decodeResource(context.resources, R.drawable.img_nb_shop_logo) ?: return null
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(output)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.BLACK }
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.22f
        outCanvas.drawRoundRect(rect, radius, radius, bgPaint)

        val shader = BitmapShader(raw, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = Matrix()
        val scale = maxOf(sizePx.toFloat() / raw.width, sizePx.toFloat() / raw.height)
        val dx = (sizePx - raw.width * scale) * 0.5f
        val dy = (sizePx - raw.height * scale) * 0.5f
        matrix.setScale(scale, scale)
        matrix.postTranslate(dx, dy)
        shader.setLocalMatrix(matrix)

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        outCanvas.drawRoundRect(rect, radius, radius, imgPaint)
        if (raw !== output) raw.recycle()
        output
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun NbShopLogoBadge(
    size: Dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Black,
        shadowElevation = 2.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_nb_shop_logo),
            contentDescription = "NB Shop logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun generateQrRawBitmap(content: String, sizePx: Int = 360): Bitmap? {
    if (content.isBlank()) return null
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    } catch (_: Exception) {
        null
    }
}

private fun formatPdfCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = 2
    formatter.minimumFractionDigits = 0
    return formatter.format(amount)
}

fun formatBillTimestamp(seconds: Long?): String {
    val millis = if (seconds != null && seconds > 0L) seconds * 1000L else System.currentTimeMillis()
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
}

fun shareBillSummary(context: Context, bill: OrderBill) {
    val text = buildString {
        appendLine("NB SHOP · TAX INVOICE & PARCEL LABEL")
        appendLine("Bill No: ${bill.billNumber}")
        appendLine("Order ID: #${bill.orderId.take(8).uppercase()}")
        appendLine("Date: ${formatBillTimestamp(bill.createdAt?.seconds)}")
        appendLine("Status: ${bill.parsedStatus.label}")
        bill.cancelReason?.takeIf { it.isNotBlank() }?.let { appendLine("Cancel Reason: $it") }
        bill.returnReason?.takeIf { it.isNotBlank() }?.let {
            appendLine("Return (${bill.returnType ?: "Refund"}): $it")
        }
        appendLine("----------------------------------------")
        appendLine("Sold By: ${com.example.data.model.sanitizeStoreName(bill.sellerName)}")
        appendLine("Deliver To: ${bill.buyerName}")
        appendLine("Mobile 1: ${bill.buyerPhone}")
        bill.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { appendLine("Mobile 2: $it") }
        appendLine("Address: ${bill.shippingAddress}")
        appendLine("----------------------------------------")
        bill.items.forEachIndexed { idx, item ->
            val sizeSuffix = item.selectedSize?.takeIf { it.isNotBlank() }?.let { " [Size: $it]" }.orEmpty()
            appendLine("${idx + 1}. ${item.title}$sizeSuffix (${item.quantity} × ${formatPdfCurrency(item.price)}) = ${formatPdfCurrency(item.price * item.quantity)}")
        }
        appendLine("----------------------------------------")
        appendLine("Taxable Value: ${formatPdfCurrency(bill.taxableAmount)}")
        appendLine("GST (12% Incl.): ${formatPdfCurrency(bill.gstAmount)}")
        if (bill.codFeeAmount > 0.0) {
            appendLine("COD Handling Fee: +${formatPdfCurrency(bill.codFeeAmount)}")
        }
        if (bill.prepaidDiscountAmount > 0.0) {
            appendLine("Prepaid Online Discount: -${formatPdfCurrency(bill.prepaidDiscountAmount)}")
        }
        appendLine("Shipping: FREE")
        appendLine("GRAND TOTAL: ${formatPdfCurrency(bill.totalAmount)}")
        appendLine("Payment: ${bill.parsedPaymentMethod.label} (${bill.parsedPaymentStatus.label})")
        bill.paymentReference?.takeIf { it.isNotBlank() }?.let { appendLine("UPI / UTR Ref: $it") }
        appendLine(
            if (bill.parsedPaymentMethod == PaymentMethod.COD) {
                "Parcel Rule: COLLECT CASH ${formatPdfCurrency(bill.totalAmount)}"
            } else {
                "Parcel Rule: PREPAID ONLINE (₹0 CASH)"
            }
        )
        appendLine("Box Delivery QR PIN: ${bill.effectiveQrCode}")
    }
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NB Shop Bill ${bill.billNumber}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Bill & Label"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
    }
}

fun printBillAndShippingLabelPdf(
    context: Context,
    bill: OrderBill,
    onPrintStarted: () -> Unit = {}
) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (printManager == null) {
        Toast.makeText(context, "Print service unavailable on this device", Toast.LENGTH_SHORT).show()
        return
    }
    val qrBitmap = generateQrRawBitmap(bill.effectiveQrCode, 280)
    val logoBitmap = decodeRoundedLogoBitmap(context, 160)
    val jobName = "NB_Shop_Bill_${bill.billNumber}"

    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("${bill.billNumber}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdf = PdfDocument()
            try {
                // Standard A4-like portrait points (595 x 842)
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                drawBillAndParcelStickerOnCanvas(page.canvas, bill, qrBitmap, logoBitmap)
                pdf.finishPage(page)

                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdf.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                onPrintStarted()
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            } finally {
                pdf.close()
                logoBitmap?.recycle()
                qrBitmap?.recycle()
            }
        }
    }

    try {
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    } catch (e: Exception) {
        Toast.makeText(context, e.localizedMessage ?: "Print failed", Toast.LENGTH_SHORT).show()
    }
}

private fun drawBillAndParcelStickerOnCanvas(
    canvas: Canvas,
    bill: OrderBill,
    qrBitmap: Bitmap?,
    logoBitmap: Bitmap? = null
) {
    val margin = 34f
    val rightX = 595f - margin

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1E1A17")
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1E1A17")
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#333333")
        textSize = 10f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#666666")
        textSize = 9f
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#D74C23")
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#DDDDDD")
        strokeWidth = 1f
    }
    val boxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    val darkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1E1A17")
        style = Paint.Style.FILL
    }
    val whiteBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // --- TOP HALF: RETAIL TAX INVOICE ---
    var y = 44f
    val headerTextX = if (logoBitmap != null) {
        canvas.drawBitmap(
            logoBitmap,
            null,
            RectF(margin, 24f, margin + 38f, 62f),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        margin + 46f
    } else {
        margin
    }
    canvas.drawText("NB SHOP — TAX INVOICE", headerTextX, y, titlePaint)
    val billBadge = "BILL: ${bill.billNumber}"
    canvas.drawText(billBadge, rightX - subBoldPaint.measureText(billBadge), y, subBoldPaint)
    y += 16f
    canvas.drawText(
        "Order #${bill.orderId.take(8).uppercase()} · ${formatBillTimestamp(bill.createdAt?.seconds)}",
        headerTextX,
        y,
        mutedPaint
    )
    y += 14f
    canvas.drawLine(margin, y, rightX, y, linePaint)
    y += 16f

    canvas.drawText("SOLD BY: ${com.example.data.model.sanitizeStoreName(bill.sellerName)}", margin, y, subBoldPaint)
    canvas.drawText("STATUS: ${bill.parsedStatus.label}", 350f, y, subBoldPaint)
    y += 15f
    canvas.drawText("BILL & SHIP TO: ${bill.buyerName}", margin, y, subBoldPaint)
    y += 14f
    val phonesText = buildString {
        append("Mobile 1: ${bill.buyerPhone}")
        bill.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { append("  |  Mobile 2: $it") }
    }
    canvas.drawText(phonesText, margin, y, bodyPaint)
    y += 14f
    val addrLines = wrapText(bill.shippingAddress, 75)
    addrLines.take(2).forEach { line ->
        canvas.drawText(line, margin, y, bodyPaint)
        y += 13f
    }

    y += 6f
    canvas.drawLine(margin, y, rightX, y, linePaint)
    y += 14f
    canvas.drawText("#   ITEM DESCRIPTION", margin, y, subBoldPaint)
    canvas.drawText("QTY", 370f, y, subBoldPaint)
    canvas.drawText("RATE", 425f, y, subBoldPaint)
    canvas.drawText("AMOUNT", rightX - 50f, y, subBoldPaint)
    y += 6f
    canvas.drawLine(margin, y, rightX, y, linePaint)
    y += 14f

    bill.items.take(8).forEachIndexed { idx, item ->
        val titleTrimmed = item.title.take(44)
        canvas.drawText("${idx + 1}.  $titleTrimmed", margin, y, bodyPaint)
        canvas.drawText("${item.quantity}", 376f, y, bodyPaint)
        canvas.drawText(formatPdfCurrency(item.price), 425f, y, bodyPaint)
        val lineTotal = formatPdfCurrency(item.price * item.quantity)
        canvas.drawText(lineTotal, rightX - bodyPaint.measureText(lineTotal), y, subBoldPaint)
        y += 16f
    }
    if (bill.items.size > 8) {
        canvas.drawText("+ ${bill.items.size - 8} more item(s)", margin, y, mutedPaint)
        y += 14f
    }

    y += 4f
    canvas.drawLine(margin, y, rightX, y, linePaint)
    y += 14f
    val paySummary = "PAYMENT: ${bill.parsedPaymentMethod.shortLabel} · ${bill.parsedPaymentStatus.label}" +
        (bill.paymentReference?.takeIf { it.isNotBlank() }?.let { " (UTR: $it)" } ?: "")
    canvas.drawText(paySummary.take(52), margin, y, subBoldPaint)
    canvas.drawText("Taxable Subtotal:", 350f, y, bodyPaint)
    val subTxt = formatPdfCurrency(bill.taxableAmount)
    canvas.drawText(subTxt, rightX - bodyPaint.measureText(subTxt), y, bodyPaint)
    y += 14f
    canvas.drawText("GST (12% Included):", 350f, y, bodyPaint)
    val gstTxt = formatPdfCurrency(bill.gstAmount)
    canvas.drawText(gstTxt, rightX - bodyPaint.measureText(gstTxt), y, bodyPaint)
    y += 14f
    if (bill.codFeeAmount > 0.0) {
        canvas.drawText("COD Handling Fee:", 350f, y, bodyPaint)
        val codTxt = "+${formatPdfCurrency(bill.codFeeAmount)}"
        canvas.drawText(codTxt, rightX - bodyPaint.measureText(codTxt), y, bodyPaint)
        y += 14f
    }
    if (bill.prepaidDiscountAmount > 0.0) {
        canvas.drawText("Prepaid Discount:", 350f, y, bodyPaint)
        val discTxt = "-${formatPdfCurrency(bill.prepaidDiscountAmount)}"
        canvas.drawText(discTxt, rightX - bodyPaint.measureText(discTxt), y, bodyPaint)
        y += 14f
    }
    canvas.drawText("Shipping Charges:", 350f, y, bodyPaint)
    canvas.drawText("FREE", rightX - bodyPaint.measureText("FREE"), y, bodyPaint)
    y += 17f
    canvas.drawText("GRAND TOTAL:", 350f, y, subBoldPaint)
    val totalTxt = formatPdfCurrency(bill.totalAmount)
    canvas.drawText(totalTxt, rightX - accentPaint.measureText(totalTxt), y, accentPaint)

    // --- CUT LINE ---
    val cutY = 450f
    val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#888888")
        strokeWidth = 1.2f
        pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
    }
    canvas.drawLine(margin, cutY, rightX, cutY, dashPaint)
    val cutNote = "✂ CUT HERE & STICK THIS SHIPPING LABEL ON PARCEL BOX ✂"
    canvas.drawText(
        cutNote,
        (595f - mutedPaint.measureText(cutNote)) / 2f,
        cutY - 6f,
        mutedPaint
    )

    // --- BOTTOM HALF: STICK-ON PARCEL BOX SHIPPING LABEL ---
    val boxTop = 472f
    val boxBottom = 804f
    canvas.drawRect(margin, boxTop, rightX, boxBottom, boxStrokePaint)
    canvas.drawRect(margin, boxTop, rightX, boxTop + 34f, darkFillPaint)
    val labelHeaderX = if (logoBitmap != null) {
        canvas.drawBitmap(
            logoBitmap,
            null,
            RectF(margin + 8f, boxTop + 6f, margin + 30f, boxTop + 28f),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        margin + 36f
    } else {
        margin + 12f
    }
    canvas.drawText("NB SHOP EXPRESS  |  PARCEL BOX LABEL", labelHeaderX, boxTop + 22f, whiteBoldPaint)
    val stickerInv = bill.billNumber
    canvas.drawText(stickerInv, rightX - 12f - whiteBoldPaint.measureText(stickerInv), boxTop + 22f, whiteBoldPaint)

    val labelLeft = margin + 14f
    var ly = boxTop + 56f
    canvas.drawText("SHIP TO / DELIVER TO:", labelLeft, ly, mutedPaint)
    ly += 16f
    canvas.drawText(bill.buyerName.uppercase(), labelLeft, ly, titlePaint)
    ly += 16f
    wrapText(bill.shippingAddress, 42).take(3).forEach { line ->
        canvas.drawText(line, labelLeft, ly, bodyPaint)
        ly += 14f
    }
    ly += 4f
    canvas.drawText("Phone 1: ${bill.buyerPhone}", labelLeft, ly, subBoldPaint)
    ly += 14f
    bill.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let {
        canvas.drawText("Phone 2: $it", labelLeft, ly, bodyPaint)
        ly += 14f
    }

    ly += 10f
    canvas.drawLine(labelLeft, ly, 385f, ly, linePaint)
    ly += 15f
    canvas.drawText("DISPATCH FROM (SELLER): ${com.example.data.model.sanitizeStoreName(bill.sellerName)}", labelLeft, ly, subBoldPaint)
    ly += 15f
    val totalUnits = bill.items.sumOf { it.quantity }
    canvas.drawText("PARCEL CONTENTS ($totalUnits unit(s)):", labelLeft, ly, mutedPaint)
    ly += 14f
    bill.items.take(3).forEach { item ->
        val sizeSuffix = item.selectedSize?.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
        canvas.drawText("• ${item.quantity}x ${item.title.take(28)}$sizeSuffix", labelLeft, ly, bodyPaint)
        ly += 13f
    }
    ly += 6f
    val collectionTag = if (bill.parsedPaymentMethod == PaymentMethod.COD) {
        "COD · COLLECT CASH ${formatPdfCurrency(bill.totalAmount)}"
    } else {
        "PREPAID ONLINE · ₹0 CASH"
    }
    canvas.drawText(collectionTag, labelLeft, ly, accentPaint)
    ly += 15f
    canvas.drawText("ORDER #${bill.orderId.take(8).uppercase()} · VALUE ${formatPdfCurrency(bill.totalAmount)}", labelLeft, ly, subBoldPaint)

    // Right QR block inside parcel sticker
    val qrBoxLeft = 398f
    canvas.drawLine(qrBoxLeft, boxTop + 34f, qrBoxLeft, boxBottom, linePaint)
    if (qrBitmap != null) {
        val qrSize = 142
        val qrX = (qrBoxLeft + (rightX - qrBoxLeft - qrSize) / 2f).toInt()
        val qrY = (boxTop + 58f).toInt()
        canvas.drawBitmap(qrBitmap, null, Rect(qrX, qrY, qrX + qrSize, qrY + qrSize), null)
    }
    val pinTxt = "PIN: ${bill.effectiveQrCode}"
    canvas.drawText(pinTxt, qrBoxLeft + (rightX - qrBoxLeft - subBoldPaint.measureText(pinTxt)) / 2f, boxTop + 220f, subBoldPaint)
    val scanNote1 = "DELIVERY BOY SCAN"
    val scanNote2 = "ON DOORSTEP HANDOVER"
    canvas.drawText(scanNote1, qrBoxLeft + (rightX - qrBoxLeft - mutedPaint.measureText(scanNote1)) / 2f, boxTop + 240f, mutedPaint)
    canvas.drawText(scanNote2, qrBoxLeft + (rightX - qrBoxLeft - mutedPaint.measureText(scanNote2)) / 2f, boxTop + 254f, mutedPaint)
}

private fun wrapText(text: String, maxCharsPerLine: Int): List<String> {
    if (text.length <= maxCharsPerLine) return listOf(text)
    val words = text.split(" ")
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (word in words) {
        if (current.isEmpty()) {
            current.append(word)
        } else if (current.length + 1 + word.length <= maxCharsPerLine) {
            current.append(" ").append(word)
        } else {
            lines.add(current.toString())
            current = StringBuilder(word)
        }
    }
    if (current.isNotEmpty()) lines.add(current.toString())
    return lines
}

@Composable
fun BillsAndLabelsSection(
    billsState: UiState<List<OrderBill>>,
    roleLabel: String,
    isAdminView: Boolean,
    isBusy: Boolean,
    onMarkLabelPrinted: (OrderBill, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var inspectingBill by remember { mutableStateOf<OrderBill?>(null) }

    when (billsState) {
        is UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(billsState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val allBills = billsState.data
            val activeBills = allBills.filter { it.parsedStatus != OrderStatus.CANCELLED }
            val readyToPackCount = activeBills.count { !it.labelPrinted && it.parsedStatus.isInPipeline }
            val printedCount = activeBills.count { it.labelPrinted }
            val totalBilledAmount = activeBills.sumOf { it.totalAmount }

            val filters = remember { listOf("All", "To Pack & Stick", "Label Printed", "Delivered") }
            val q = searchQuery.trim()
            val filteredBills = allBills.filter { bill ->
                val filterMatch = when (selectedFilter) {
                    "To Pack & Stick" -> !bill.labelPrinted && bill.parsedStatus.isInPipeline
                    "Label Printed" -> bill.labelPrinted
                    "Delivered" -> bill.parsedStatus == OrderStatus.DELIVERED
                    else -> true
                }
                val searchMatch = q.isEmpty() ||
                    bill.billNumber.contains(q, ignoreCase = true) ||
                    bill.orderId.contains(q, ignoreCase = true) ||
                    bill.buyerName.contains(q, ignoreCase = true) ||
                    bill.sellerName.contains(q, ignoreCase = true) ||
                    bill.buyerPhone.contains(q, ignoreCase = true) ||
                    bill.shippingAddress.contains(q, ignoreCase = true) ||
                    bill.effectiveQrCode.contains(q, ignoreCase = true) ||
                    bill.items.any { it.title.contains(q, ignoreCase = true) }
                filterMatch && searchMatch
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 330.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Automatic Bills & Parcel Box Labels",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isAdminView) {
                                            "Every customer order automatically generates a GST invoice and box QR sticker synced to the seller."
                                        } else {
                                            "Bills & scannable parcel box stickers arrive automatically on every order—print and stick on your dispatch box."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                NbShopLogoBadge(
                                    size = 44.dp,
                                    cornerRadius = 11.dp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BillSummaryChip(
                                title = "Total Bills",
                                value = "${allBills.size}",
                                highlight = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            BillSummaryChip(
                                title = "Need Sticker",
                                value = "$readyToPackCount",
                                highlight = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            BillSummaryChip(
                                title = "Billed Value",
                                value = formatCurrency(totalBilledAmount),
                                highlight = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search bill #, product, buyer, phone, QR PIN…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear bill search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filters) { filter ->
                                val countSuffix = when (filter) {
                                    "To Pack & Stick" -> if (readyToPackCount > 0) " ($readyToPackCount)" else ""
                                    "Label Printed" -> if (printedCount > 0) " ($printedCount)" else ""
                                    else -> ""
                                }
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text("$filter$countSuffix") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                if (filteredBills.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text("No Bills Yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "As soon as an order is placed, its itemized GST bill and printable box label will appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredBills, key = { "bill_${it.orderId.ifBlank { it.id }}" }) { bill ->
                        BillSummaryListCard(
                            bill = bill,
                            isAdminView = isAdminView,
                            isBusy = isBusy,
                            onOpenBillAndLabel = { inspectingBill = bill },
                            onQuickPrintPdf = {
                                printBillAndShippingLabelPdf(context, bill) {
                                    onMarkLabelPrinted(bill, true)
                                }
                            },
                            onOpenMap = {
                                openLocationInGoogleMaps(
                                    context = context,
                                    latitude = bill.latitude,
                                    longitude = bill.longitude,
                                    addressQuery = bill.shippingAddress
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    inspectingBill?.let { activeBill ->
        val latestBill = (billsState as? UiState.Success)?.data?.firstOrNull {
            it.orderId == activeBill.orderId
        } ?: activeBill

        OrderBillAndLabelSheet(
            bill = latestBill,
            showLabelPrintedControl = true,
            isBusy = isBusy,
            onMarkLabelPrinted = { printed ->
                onMarkLabelPrinted(latestBill, printed)
            },
            onDismiss = { inspectingBill = null }
        )
    }
}

@Composable
private fun BillSummaryChip(
    title: String,
    value: String,
    highlight: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = highlight,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BillSummaryListCard(
    bill: OrderBill,
    isAdminView: Boolean,
    isBusy: Boolean,
    onOpenBillAndLabel: () -> Unit,
    onQuickPrintPdf: () -> Unit,
    onOpenMap: () -> Unit
) {
    Card(
        onClick = onOpenBillAndLabel,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NbShopLogoBadge(
                    size = 34.dp,
                    cornerRadius = 8.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = bill.billNumber,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = if (bill.labelPrinted) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = if (bill.labelPrinted) "Box Label Printed" else "Ready to Stick",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (bill.labelPrinted) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Order #${bill.orderId.take(8).uppercase()} · ${formatBillTimestamp(bill.createdAt?.seconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusChip(status = bill.parsedStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentMethodBadge(method = bill.parsedPaymentMethod)
                PaymentStatusChip(status = bill.parsedPaymentStatus)
                bill.paymentReference?.takeIf { it.isNotBlank() }?.let { ref ->
                    Text(
                        text = "UTR: $ref",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Buyer & Seller Route
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isAdminView) "${com.example.data.model.sanitizeStoreName(bill.sellerName)} → ${bill.buyerName}" else "Ship to: ${bill.buyerName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildString {
                        append("M1: ${bill.buyerPhone}")
                        bill.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { append(" · M2: $it") }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = bill.shippingAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Itemized Prices Summary Box
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    bill.items.take(3).forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = buildString {
                                    append("${item.quantity}× ${item.title}")
                                    if (!item.selectedSize.isNullOrBlank()) {
                                        append(" [${item.selectedSize}]")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = formatCurrency(item.price * item.quantity),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (bill.items.size > 3) {
                        Text(
                            text = "+ ${bill.items.size - 3} more item(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Base ${formatCurrency(bill.taxableAmount)} + GST ${formatCurrency(bill.gstAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Total ${formatCurrency(bill.totalAmount)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenBillAndLabel,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_bill_label_${bill.orderId}")
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bill & Box Label", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onQuickPrintPdf,
                    enabled = !isBusy,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("print_bill_pdf_${bill.orderId}")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print PDF")
                }
                IconButton(onClick = onOpenMap) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Open customer location on Google Maps",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderBillAndLabelSheet(
    bill: OrderBill,
    showLabelPrintedControl: Boolean = true,
    isBusy: Boolean = false,
    onMarkLabelPrinted: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tax Bill, 1 = Stick-On Parcel Box Label
    val qrBitmap = remember(bill.effectiveQrCode) { generateQrImageBitmap(bill.effectiveQrCode, 520) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NbShopLogoBadge(
                    size = 40.dp,
                    cornerRadius = 10.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedTab == 0) "NB Shop Tax Invoice" else "Parcel Box Shipping Label",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${bill.billNumber} · Order #${bill.orderId.take(8).uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { shareBillSummary(context, bill) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Bill Details")
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("Tax Bill")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("Box Sticker Label")
                }
            }

            if (selectedTab == 0) {
                TaxInvoiceCard(bill = bill)
            } else {
                ParcelBoxStickerCard(bill = bill, qrBitmap = qrBitmap)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        printBillAndShippingLabelPdf(context, bill) {
                            if (showLabelPrintedControl && !bill.labelPrinted) {
                                onMarkLabelPrinted(true)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("sheet_print_pdf_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Print / Save PDF")
                }

                if (showLabelPrintedControl) {
                    if (bill.labelPrinted) {
                        FilledTonalButton(
                            onClick = { onMarkLabelPrinted(false) },
                            enabled = !isBusy,
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Printed ✓")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onMarkLabelPrinted(true) },
                            enabled = !isBusy,
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Packed")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxInvoiceCard(bill: OrderBill) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NbShopLogoBadge(
                        size = 46.dp,
                        cornerRadius = 11.dp
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "NB SHOP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = "TAX INVOICE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Issued ${formatBillTimestamp(bill.createdAt?.seconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OrderStatusChip(status = bill.parsedStatus)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("SOLD BY (SELLER)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(com.example.data.model.sanitizeStoreName(bill.sellerName), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("BILLED & SHIPPED TO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(bill.buyerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = buildString {
                            append(bill.buyerPhone)
                            bill.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { append(" · Alt: $it") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = bill.shippingAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("ITEMIZED BILL SUMMARY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            bill.items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductArtwork(
                        imageKey = item.imageKey,
                        imageUrl = item.imageUrl,
                        contentDescription = item.title,
                        modifier = Modifier.size(42.dp).clip(MaterialTheme.shapes.small)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. ${item.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append("${item.quantity} × ${formatCurrency(item.price)}")
                                if (!item.selectedSize.isNullOrBlank()) {
                                    append(" · Size: ${item.selectedSize}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = formatCurrency(item.price * item.quantity),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Payment Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethodBadge(method = bill.parsedPaymentMethod)
                    PaymentStatusChip(status = bill.parsedPaymentStatus)
                }
            }
            bill.paymentReference?.takeIf { it.isNotBlank() }?.let { ref ->
                InvoiceAmountRow("UPI / UTR Reference", ref)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            InvoiceAmountRow("Taxable Subtotal", formatCurrency(bill.taxableAmount))
            InvoiceAmountRow("GST (12% Included)", formatCurrency(bill.gstAmount))
            if (bill.codFeeAmount > 0.0) {
                InvoiceAmountRow("COD Handling Charge", "+${formatCurrency(bill.codFeeAmount)}")
            }
            if (bill.prepaidDiscountAmount > 0.0) {
                InvoiceAmountRow("Online Prepaid Discount", "-${formatCurrency(bill.prepaidDiscountAmount)}")
            }
            InvoiceAmountRow("Shipping & Handling", if (bill.shippingFee <= 0.0) "FREE" else formatCurrency(bill.shippingFee))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = formatCurrency(bill.totalAmount),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun InvoiceAmountRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ParcelBoxStickerCard(
    bill: OrderBill,
    qrBitmap: androidx.compose.ui.graphics.ImageBitmap?
) {
    val dashColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }
            .padding(10.dp)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF1E1A17)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // Dark Header Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1A17))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NbShopLogoBadge(
                                size = 34.dp,
                                cornerRadius = 8.dp
                            )
                            Column {
                                Text(
                                    text = "NB SHOP EXPRESS · STICK ON BOX",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "PRIORITY PARCEL DISPATCH LABEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Surface(color = Color(0xFFD74C23), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = bill.billNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Ship To + QR side by side
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.25f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "DELIVER TO (CUSTOMER):",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6057),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bill.buyerName.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF1E1A17),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFD74C23),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = bill.shippingAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1E1A17)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = Color(0xFF2E6F5E),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(bill.buyerPhone)
                                        bill.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { append(" / $it") }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF1E1A17),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            if (qrBitmap != null) {
                                Surface(
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDAD0C5)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Image(
                                        bitmap = qrBitmap,
                                        contentDescription = "Parcel box delivery QR ${bill.effectiveQrCode}",
                                        modifier = Modifier
                                            .size(116.dp)
                                            .padding(6.dp)
                                    )
                                }
                            }
                            Text(
                                text = bill.effectiveQrCode,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A17)
                            )
                            Text(
                                text = "SCAN ON DELIVERY",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6057)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFDAD0C5))

                    // Seller & Box Contents
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = Color(0xFF2E6F5E),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "FROM: ${com.example.data.model.sanitizeStoreName(bill.sellerName)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF1E1A17),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val isCod = bill.parsedPaymentMethod == PaymentMethod.COD
                        Surface(
                            color = if (isCod) Color(0xFFFFE4D6) else Color(0xFFD9F3E7),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isCod) {
                                    if (bill.parsedPaymentStatus == PaymentStatus.COD_COLLECTED) {
                                        "COD COLLECTED ${formatCurrency(bill.totalAmount)}"
                                    } else {
                                        "COD · COLLECT ${formatCurrency(bill.totalAmount)}"
                                    }
                                } else {
                                    "PREPAID ONLINE · ₹0 CASH"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCod) Color(0xFF4A1605) else Color(0xFF0E4D2D),
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFFFBF8F4),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "BOX CONTENTS (${bill.items.sumOf { it.quantity }} UNIT(S)) · ORDER #${bill.orderId.take(8).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6057),
                                fontWeight = FontWeight.Bold
                            )
                            bill.items.forEach { item ->
                                val sizeSuffix = item.selectedSize?.takeIf { it.isNotBlank() }?.let { " [Size: $it]" }.orEmpty()
                                Text(
                                    text = "• ${item.quantity} × ${item.title}$sizeSuffix (${formatCurrency(item.price * item.quantity)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1E1A17)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
