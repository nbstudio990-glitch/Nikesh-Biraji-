package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.AssignmentReturn
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderBill
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.UiState
import com.example.data.model.sanitizeStoreName
import com.example.ui.components.OrderBillAndLabelSheet
import com.example.ui.components.OrderDeliveryQrSheet
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.ProductArtwork
import com.example.ui.components.formatCurrency
import com.example.ui.components.openLocationInGoogleMaps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    orderId: String,
    ordersState: UiState<List<Order>>,
    billsState: UiState<List<OrderBill>>,
    isBusy: Boolean = false,
    onBack: () -> Unit,
    onCancelOrderWithReason: (orderId: String, reason: String) -> Unit,
    onRequestReturn: (orderId: String, reason: String, returnType: String) -> Unit,
    onCancelReturn: (orderId: String) -> Unit,
    onOpenHelplineForOrder: (Order) -> Unit
) {
    val context = LocalContext.current
    var showQrSheet by remember { mutableStateOf(false) }
    var showBillSheet by remember { mutableStateOf(false) }
    var showCancelSheet by remember { mutableStateOf(false) }
    var showReturnSheet by remember { mutableStateOf(false) }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val liveOrder = remember(orders, orderId) { orders.firstOrNull { it.id == orderId } }
    val bills = (billsState as? UiState.Success)?.data.orEmpty()
    val linkedBill = remember(liveOrder, bills) {
        liveOrder?.let { o -> o.toOrderBill(bills.firstOrNull { it.orderId == o.id }) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Track Order",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (liveOrder != null) {
                            Text(
                                text = liveOrder.effectiveBillNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tracking_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to orders"
                        )
                    }
                },
                actions = {
                    if (liveOrder != null) {
                        IconButton(
                            onClick = { onOpenHelplineForOrder(liveOrder) },
                            modifier = Modifier.testTag("tracking_topbar_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = "Order support helpline"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                ordersState is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                ordersState is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = ordersState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onBack) { Text("Back to Orders") }
                    }
                }
                liveOrder == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Order not found",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "This order may have been removed or belongs to a different account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onBack) { Text("Back to Orders") }
                    }
                }
                else -> {
                    val status = liveOrder.parsedStatus
                    val lastUpdatedMillis = liveOrder.updatedAt?.toDate()?.time
                        ?: liveOrder.createdAt?.toDate()?.time

                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize()
                            .testTag("order_tracking_screen"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Hero Live Status Banner
                        item(key = "tracking_hero") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .background(
                                        Brush.linearGradient(
                                            colors = if (status == OrderStatus.CANCELLED) {
                                                listOf(
                                                    MaterialTheme.colorScheme.error,
                                                    MaterialTheme.colorScheme.errorContainer
                                                )
                                            } else {
                                                listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        )
                                    )
                                    .padding(20.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TrackingLiveBadge(
                                            label = if (status.isInPipeline) "LIVE TRACKING" else status.label.uppercase(),
                                            isPulsing = status.isInPipeline
                                        )
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Order ID", liveOrder.effectiveBillNumber))
                                                Toast.makeText(context, "Copied ${liveOrder.effectiveBillNumber}", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.testTag("tracking_copy_id_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy order number",
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    Text(
                                        text = orderHeadlineForStatus(status),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = orderSubtitleForStatus(liveOrder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Updated: ${formatOrderTimestamp(lastUpdatedMillis)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                        Text(
                                            text = "Code: ${liveOrder.effectiveDeliveryCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Animated Journey Progress Card (hidden if cancelled)
                        if (status != OrderStatus.CANCELLED) {
                            item(key = "tracking_route") {
                                DeliveryRouteProgressCard(order = liveOrder)
                            }
                        }

                        // 3. Real-Time Delivery Partner / Driver Card
                        item(key = "tracking_driver") {
                            DriverUpdatesCard(
                                order = liveOrder,
                                onOpenHelpline = { onOpenHelplineForOrder(liveOrder) }
                            )
                        }

                        // 4. Vertical Real-Time Status Timeline
                        item(key = "tracking_timeline") {
                            VerticalTrackingTimelineCard(order = liveOrder)
                        }

                        // 5. Delivery Destination Card with Google Maps link
                        item(key = "tracking_address") {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Delivery Address",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = liveOrder.buyerName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (liveOrder.buyerPhone.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    liveOrder.buyerPhone.takeIf { it.isNotBlank() },
                                                    liveOrder.buyerSecondaryPhone?.takeIf { it.isNotBlank() }
                                                ).joinToString(" · Alt: "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    Text(
                                        text = liveOrder.shippingAddress,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (liveOrder.latitude != null && liveOrder.longitude != null) {
                                        OutlinedButton(
                                            onClick = {
                                                openLocationInGoogleMaps(
                                                    context = context,
                                                    latitude = liveOrder.latitude,
                                                    longitude = liveOrder.longitude,
                                                    addressQuery = liveOrder.shippingAddress
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("tracking_open_maps_button")
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("View Delivery Pin in Google Maps")
                                        }
                                    }
                                }
                            }
                        }

                        // 6. Order Items & Billing Summary
                        item(key = "tracking_summary") {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Items (${liveOrder.items.sumOf { it.quantity }}) · ${sanitizeStoreName(liveOrder.sellerName)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    liveOrder.items.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ProductArtwork(
                                                imageKey = item.imageKey,
                                                imageUrl = item.imageUrl,
                                                contentDescription = item.title,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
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
                                                    style = MaterialTheme.typography.bodySmall,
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PaymentMethodBadge(method = liveOrder.parsedPaymentMethod)
                                        PaymentStatusChip(status = liveOrder.parsedPaymentStatus)
                                    }
                                    if (liveOrder.parsedPaymentMethod == PaymentMethod.ONLINE &&
                                        !liveOrder.paymentReference.isNullOrBlank()
                                    ) {
                                        Text(
                                            text = "UPI Ref: ${liveOrder.paymentReference}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Total (incl. GST)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = formatCurrency(liveOrder.totalAmount),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // 7. Action Buttons (QR, Tax Invoice, 7-day Cancel/Return)
                        if (status != OrderStatus.CANCELLED) {
                            item(key = "tracking_actions") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { showQrSheet = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("tracking_qr_button")
                                        ) {
                                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Delivery QR")
                                        }
                                        FilledTonalButton(
                                            onClick = { showBillSheet = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("tracking_bill_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Tax Invoice")
                                        }
                                    }

                                    if (liveOrder.canBuyerCancelWithinWindow) {
                                        OutlinedButton(
                                            onClick = { showCancelSheet = true },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("tracking_cancel_button")
                                        ) {
                                            Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Cancel Order (${liveOrder.cancelDaysRemaining()}d left)")
                                        }
                                    }

                                    if (liveOrder.canBuyerReturnWithinWindow) {
                                        OutlinedButton(
                                            onClick = { showReturnSheet = true },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("tracking_return_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.AssignmentReturn,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Request Return / Refund (${liveOrder.returnDaysRemaining()}d left)")
                                        }
                                    }

                                    if (status == OrderStatus.RETURN_REQUESTED) {
                                        OutlinedButton(
                                            onClick = { onCancelReturn(liveOrder.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Text("Withdraw Return Request")
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "tracking_bottom_spacer") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showQrSheet && liveOrder != null) {
        OrderDeliveryQrSheet(
            order = liveOrder,
            onDismiss = { showQrSheet = false }
        )
    }

    if (showBillSheet && linkedBill != null) {
        OrderBillAndLabelSheet(
            bill = linkedBill,
            showLabelPrintedControl = false,
            onDismiss = { showBillSheet = false }
        )
    }

    if (showCancelSheet && liveOrder != null) {
        CancelOrderReasonSheet(
            order = liveOrder,
            isBusy = isBusy,
            onConfirmCancel = { reason ->
                onCancelOrderWithReason(liveOrder.id, reason)
                showCancelSheet = false
            },
            onDismiss = { showCancelSheet = false }
        )
    }

    if (showReturnSheet && liveOrder != null) {
        ReturnProductSheet(
            order = liveOrder,
            isBusy = isBusy,
            onSubmitReturn = { reason, returnType ->
                onRequestReturn(liveOrder.id, reason, returnType)
                showReturnSheet = false
            },
            onDismiss = { showReturnSheet = false }
        )
    }
}
