package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AssignmentReturn
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.model.ProductImageKey
import com.example.data.model.ProductReview
import com.example.data.model.UiState
import com.example.ui.components.FullScreenPhotoUrlsZoomDialog
import com.example.ui.components.OrderBillAndLabelSheet
import com.example.ui.components.OrderDeliveryQrSheet
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.ProductArtwork
import com.example.ui.components.formatCurrency
import com.example.ui.components.shareReviewWithPhotos
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private enum class OrderDashboardFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DELIVERED("Delivered"),
    RETURNS("Returns"),
    CANCELLED("Cancelled")
}

@Composable
fun OrdersScreen(
    ordersState: UiState<List<Order>>,
    billsState: UiState<List<OrderBill>> = UiState.Success(emptyList()),
    reviewsState: UiState<List<ProductReview>> = UiState.Success(emptyList()),
    buyerDisplayName: String = "NB Shopper",
    isBusy: Boolean = false,
    onCancelOrderWithReason: (orderId: String, reason: String) -> Unit,
    onRequestReturn: (orderId: String, reason: String, returnType: String) -> Unit,
    onCancelReturn: (orderId: String) -> Unit,
    onSubmitReview: (
        order: Order,
        productId: String,
        productTitle: String,
        rating: Int,
        comment: String,
        photos: List<String>,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, onDone -> onDone() },
    onOpenHelplineForOrder: (Order) -> Unit,
    onTrackOrder: (Order) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var qrPassOrder by remember { mutableStateOf<Order?>(null) }
    var inspectingBill by remember { mutableStateOf<OrderBill?>(null) }
    var cancellingOrder by remember { mutableStateOf<Order?>(null) }
    var returningOrder by remember { mutableStateOf<Order?>(null) }
    var reviewingOrderAndStar by remember { mutableStateOf<Pair<Order, Int>?>(null) }
    var zoomPhotoDialogState by remember { mutableStateOf<Triple<String, List<String>, Int>?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(OrderDashboardFilter.ALL) }

    val bills = (billsState as? UiState.Success)?.data.orEmpty()
    val billsByOrderId = remember(bills) { bills.associateBy { it.orderId } }
    val allReviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val reviewsByOrderId = remember(allReviews) { allReviews.groupBy { it.orderId } }

    when (ordersState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ordersState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        is UiState.Success -> {
            val orders = ordersState.data
            if (orders.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.extraLarge,
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Text(
                            text = "No orders yet",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Your NB Shop orders, 7-day cancel/return controls, and 5★ reviews appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val activeCount = orders.count { it.parsedStatus.isInPipeline }
                val deliveredCount = orders.count { it.parsedStatus == OrderStatus.DELIVERED }
                val returnsCount = orders.count {
                    it.parsedStatus.isReturnStage ||
                        it.parsedStatus == OrderStatus.RETURNED ||
                        it.parsedStatus == OrderStatus.RETURN_REJECTED
                }
                val cancelledCount = orders.count { it.parsedStatus == OrderStatus.CANCELLED }
                val totalSpent = orders
                    .filter { it.parsedStatus != OrderStatus.CANCELLED && it.parsedStatus != OrderStatus.RETURNED }
                    .sumOf { it.totalAmount }

                val filteredOrders = remember(orders, searchQuery, selectedFilter) {
                    val q = searchQuery.trim()
                    orders.filter { order ->
                        val st = order.parsedStatus
                        val matchesTab = when (selectedFilter) {
                            OrderDashboardFilter.ALL -> true
                            OrderDashboardFilter.ACTIVE -> st.isInPipeline
                            OrderDashboardFilter.DELIVERED -> st == OrderStatus.DELIVERED
                            OrderDashboardFilter.RETURNS -> st.isReturnStage || st == OrderStatus.RETURNED || st == OrderStatus.RETURN_REJECTED
                            OrderDashboardFilter.CANCELLED -> st == OrderStatus.CANCELLED
                        }
                        val matchesQuery = q.isEmpty() ||
                            order.effectiveBillNumber.contains(q, ignoreCase = true) ||
                            order.sellerName.contains(q, ignoreCase = true) ||
                            order.effectiveDeliveryCode.contains(q, ignoreCase = true) ||
                            order.items.any { it.title.contains(q, ignoreCase = true) }
                        matchesTab && matchesQuery
                    }
                }

                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Orders Dashboard Hero Summary Card
                    item(key = "orders_dashboard_header") {
                        OrdersDashboardHeroBanner(
                            totalOrders = orders.size,
                            activeCount = activeCount,
                            deliveredCount = deliveredCount,
                            returnsCount = returnsCount,
                            totalSpent = totalSpent
                        )
                    }

                    // 2. Search Bar + Status Filter Chips
                    item(key = "orders_dashboard_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search invoice #, product, seller, or QR…") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear order search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("orders_search_input")
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(OrderDashboardFilter.entries) { filter ->
                                    val count = when (filter) {
                                        OrderDashboardFilter.ALL -> orders.size
                                        OrderDashboardFilter.ACTIVE -> activeCount
                                        OrderDashboardFilter.DELIVERED -> deliveredCount
                                        OrderDashboardFilter.RETURNS -> returnsCount
                                        OrderDashboardFilter.CANCELLED -> cancelledCount
                                    }
                                    val isSelected = selectedFilter == filter
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedFilter = filter },
                                        label = {
                                            Text(
                                                text = "${filter.label} ($count)",
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("orders_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (filteredOrders.isEmpty()) {
                        item(key = "orders_empty_filtered") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No matching orders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Try switching status tabs or clearing your search.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredOrders, key = { it.id }) { order ->
                            val linkedBill = order.toOrderBill(billsByOrderId[order.id])
                            val orderReviews = reviewsByOrderId[order.id].orEmpty()
                            BuyerOrderCard(
                                order = order,
                                bill = linkedBill,
                                orderReviews = orderReviews,
                                isBusy = isBusy,
                                onShowQrPass = { qrPassOrder = order },
                                onViewBill = { inspectingBill = linkedBill },
                                onOpenCancelSheet = { cancellingOrder = order },
                                onOpenReturnSheet = { returningOrder = order },
                                onCancelReturn = { onCancelReturn(order.id) },
                                onOpenReviewSheet = { star -> reviewingOrderAndStar = order to star },
                                onZoomReviewPhotos = { title, urls, startIdx ->
                                    zoomPhotoDialogState = Triple(title, urls, startIdx)
                                },
                                onShareReview = { review ->
                                    val starsText = "★".repeat(review.rating) + "☆".repeat((5 - review.rating).coerceAtLeast(0))
                                    val shareBody = buildString {
                                        appendLine("NB Shop Order Review · ${review.productTitle}")
                                        appendLine("$starsText (${review.rating}/5) by $buyerDisplayName")
                                        appendLine("\"${review.comment}\"")
                                        append("Invoice: ${linkedBill.billNumber} · NB Shop")
                                    }
                                    scope.launch {
                                        shareReviewWithPhotos(
                                            context = context,
                                            subject = "NB Shop Review: ${review.productTitle}",
                                            shareText = shareBody,
                                            photoDataUris = review.photos
                                        )
                                    }
                                },
                                onOpenHelpline = { onOpenHelplineForOrder(order) },
                                onTrackOrder = { onTrackOrder(order) }
                            )
                        }
                    }
                }
            }
        }
    }

    qrPassOrder?.let { targetOrder ->
        OrderDeliveryQrSheet(
            order = targetOrder,
            onDismiss = { qrPassOrder = null }
        )
    }

    inspectingBill?.let { activeBill ->
        val latestBill = billsByOrderId[activeBill.orderId] ?: activeBill
        OrderBillAndLabelSheet(
            bill = latestBill,
            showLabelPrintedControl = false,
            onDismiss = { inspectingBill = null }
        )
    }

    cancellingOrder?.let { targetOrder ->
        CancelOrderReasonSheet(
            order = targetOrder,
            isBusy = isBusy,
            onConfirmCancel = { reason ->
                onCancelOrderWithReason(targetOrder.id, reason)
                cancellingOrder = null
            },
            onDismiss = { cancellingOrder = null }
        )
    }

    returningOrder?.let { targetOrder ->
        ReturnProductSheet(
            order = targetOrder,
            isBusy = isBusy,
            onSubmitReturn = { reason, returnType ->
                onRequestReturn(targetOrder.id, reason, returnType)
                returningOrder = null
            },
            onDismiss = { returningOrder = null }
        )
    }

    reviewingOrderAndStar?.let { (targetOrder, initialStar) ->
        OrderReviewBottomSheet(
            order = targetOrder,
            existingReviews = reviewsByOrderId[targetOrder.id].orEmpty(),
            buyerDisplayName = buyerDisplayName,
            initialRating = initialStar,
            isBusy = isBusy,
            onSubmitReview = { productId, productTitle, rating, comment, photos, _ ->
                onSubmitReview(targetOrder, productId, productTitle, rating, comment, photos) {
                    reviewingOrderAndStar = null
                }
            },
            onDismiss = { reviewingOrderAndStar = null }
        )
    }

    zoomPhotoDialogState?.let { (title, urls, initialIdx) ->
        FullScreenPhotoUrlsZoomDialog(
            title = title,
            photoUrls = urls,
            initialPage = initialIdx,
            onDismiss = { zoomPhotoDialogState = null }
        )
    }
}

@Composable
private fun OrdersDashboardHeroBanner(
    totalOrders: Int,
    activeCount: Int,
    deliveredCount: Int,
    returnsCount: Int,
    totalSpent: Double
) {
    val gradientColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("orders_dashboard_banner")
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(colors = gradientColors))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NB Shop · Orders Hub",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "7-Day Cancel & Return · 5★ Photo Reviews",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = formatCurrency(totalSpent),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrderKpiTile("Orders", totalOrders.toString(), Modifier.weight(1f))
                OrderKpiTile("Active", activeCount.toString(), Modifier.weight(1f))
                OrderKpiTile("Delivered", deliveredCount.toString(), Modifier.weight(1f))
                OrderKpiTile("Returns", returnsCount.toString(), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OrderKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrderProgressTimeline(status: OrderStatus) {
    val activeStep = when (status) {
        OrderStatus.PLACED -> 0
        OrderStatus.CONFIRMED -> 1
        OrderStatus.SHIPPED -> 2
        OrderStatus.OUT_FOR_DELIVERY -> 3
        OrderStatus.DELIVERED,
        OrderStatus.RETURN_REQUESTED,
        OrderStatus.RETURN_APPROVED,
        OrderStatus.RETURNED,
        OrderStatus.RETURN_REJECTED -> 4
        OrderStatus.CANCELLED -> -1
    }
    if (activeStep < 0) return

    val steps = listOf("Placed", "Confirmed", "Shipped", "Out", "Delivered")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, stepLabel ->
            val reached = idx <= activeStep
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (idx == 0) Color.Transparent
                                else if (reached) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(18.dp)
                    ) {
                        if (reached) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (idx == steps.lastIndex) Color.Transparent
                                else if (idx < activeStep) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stepLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == activeStep) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BuyerOrderCard(
    order: Order,
    bill: OrderBill,
    orderReviews: List<ProductReview>,
    isBusy: Boolean,
    onShowQrPass: () -> Unit,
    onViewBill: () -> Unit,
    onOpenCancelSheet: () -> Unit,
    onOpenReturnSheet: () -> Unit,
    onCancelReturn: () -> Unit,
    onOpenReviewSheet: (initialStar: Int) -> Unit,
    onZoomReviewPhotos: (title: String, urls: List<String>, startIdx: Int) -> Unit,
    onShareReview: (ProductReview) -> Unit,
    onOpenHelpline: () -> Unit,
    onTrackOrder: () -> Unit = {}
) {
    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val dateText = order.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
    val status = order.parsedStatus
    val billNumber = bill.billNumber
    val canRateOrShare = status == OrderStatus.DELIVERED ||
        status == OrderStatus.RETURN_REQUESTED ||
        status == OrderStatus.RETURN_APPROVED ||
        status == OrderStatus.RETURNED ||
        status == OrderStatus.RETURN_REJECTED

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.testTag("order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = com.example.data.model.sanitizeStoreName(order.sellerName),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$dateText · $billNumber",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OrderStatusChip(status = status)
            }

            if (status != OrderStatus.CANCELLED) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onTrackOrder)
                ) {
                    OrderProgressTimeline(status = status)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            order.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val photoUrl = item.imageUrl
                    ProductArtwork(
                        imageKey = item.imageKey,
                        imageUrl = photoUrl,
                        contentDescription = item.title,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(enabled = !photoUrl.isNullOrBlank()) {
                                if (!photoUrl.isNullOrBlank()) {
                                    onZoomReviewPhotos(item.title, listOf(photoUrl), 0)
                                }
                            }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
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

            // Tax / Delivery Address + Grand Total Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Deliver to: ${order.buyerName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val phonesLine = listOfNotNull(
                        order.buyerPhone.takeIf { it.isNotBlank() },
                        order.buyerSecondaryPhone?.takeIf { it.isNotBlank() }
                    ).joinToString(" · Alt: ")
                    if (phonesLine.isNotEmpty()) {
                        Text(
                            text = phonesLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = order.shippingAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(order.totalAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Incl. GST ${formatCurrency(bill.gstAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentMethodBadge(method = order.parsedPaymentMethod)
                PaymentStatusChip(status = order.parsedPaymentStatus)
                if (order.prepaidDiscountAmount > 0.0) {
                    Text(
                        text = "Saved ${formatCurrency(order.prepaidDiscountAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (order.codFeeAmount > 0.0) {
                    Text(
                        text = "COD Fee +${formatCurrency(order.codFeeAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (order.parsedPaymentMethod == PaymentMethod.ONLINE && !order.paymentReference.isNullOrBlank()) {
                Text(
                    text = "UPI / UTR Ref: ${order.paymentReference}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!order.deliveryBoyName.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = buildString {
                                append("Delivery Partner: ${order.deliveryBoyName}")
                                if (!order.deliveryBoyPhone.isNullOrBlank()) {
                                    append(" (${order.deliveryBoyPhone})")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 7-Day Policy Banner (Pre-Ship Cancel or Post-Delivery Return countdown)
            if (status.canBuyerCancel) {
                val within7 = order.isWithinSevenDayCancelWindow()
                val daysLeft = order.cancelDaysRemaining()
                PolicyCountdownBanner(
                    withinWindow = within7,
                    text = if (within7) {
                        "7-Day Cancel Window: $daysLeft day${if (daysLeft == 1) "" else "s"} left (before shipping)"
                    } else {
                        "7-Day cancel window closed"
                    }
                )
            } else if (status == OrderStatus.SHIPPED || status == OrderStatus.OUT_FOR_DELIVERY) {
                PolicyCountdownBanner(
                    withinWindow = true,
                    text = "Order Shipped — Cancel closed (7-day easy return after delivery)"
                )
            } else if (status == OrderStatus.DELIVERED) {
                val within7 = order.isWithinSevenDayReturnWindow()
                val daysLeft = order.returnDaysRemaining()
                PolicyCountdownBanner(
                    withinWindow = within7,
                    text = if (within7) {
                        "7-Day Return Window: $daysLeft day${if (daysLeft == 1) "" else "s"} left from delivery"
                    } else {
                        "7-Day return window expired"
                    }
                )
            }

            // Cancel Reason Banner
            if (status == OrderStatus.CANCELLED && !order.cancelReason.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Cancellation Reason${order.cancelledBy?.let { " ($it)" } ?: ""}:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = order.cancelReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Return Reason & Admin Note Banner
            if (!order.returnReason.isNullOrBlank() && (status == OrderStatus.RETURN_REQUESTED ||
                    status == OrderStatus.RETURN_APPROVED ||
                    status == OrderStatus.RETURNED ||
                    status == OrderStatus.RETURN_REJECTED ||
                    !order.adminNote.isNullOrBlank())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Return Request (${order.returnType ?: "Refund"}) · ${status.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = order.returnReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (!order.adminNote.isNullOrBlank()) {
                            Text(
                                text = "NB Admin Note: ${order.adminNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 5-Star Review + Received Product Photos Section
            if (canRateOrShare) {
                val primaryReview = orderReviews.firstOrNull()
                if (primaryReview != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_submitted_review_${order.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Your 5★ Product Review",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    (1..5).forEach { s ->
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (s <= primaryReview.rating) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = primaryReview.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (primaryReview.photos.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(primaryReview.photos) { idx, photoUrl ->
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .clickable {
                                                    onZoomReviewPhotos(
                                                        "${primaryReview.productTitle} · Your Photo",
                                                        primaryReview.photos,
                                                        idx
                                                    )
                                                }
                                        ) {
                                            ProductArtwork(
                                                imageKey = ProductImageKey.URL.key,
                                                imageUrl = photoUrl,
                                                contentDescription = "Your uploaded product photo ${idx + 1}",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.45f),
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(4.dp)
                                                    .size(18.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ZoomIn,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenReviewSheet(primaryReview.rating) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("order_edit_review_button_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit / Photos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { onShareReview(primaryReview) },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .height(48.dp)
                                        .testTag("order_share_review_button_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (primaryReview.photos.isNotEmpty()) "Share + Photos" else "Share Review",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RateReview,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "How did your product arrive?",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    (1..5).forEach { star ->
                                        IconButton(
                                            onClick = { onOpenReviewSheet(star) },
                                            modifier = Modifier.testTag("quick_rate_${order.id}_$star")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.StarOutline,
                                                contentDescription = "Rate $star stars",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = { onOpenReviewSheet(5) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("order_rate_upload_button_${order.id}")
                            ) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Rate 5★, Add Photos & Share")
                            }
                        }
                    }
                }
            }

            if (status != OrderStatus.CANCELLED) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onTrackOrder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("order_track_live_button_${order.id}")
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (status.isInPipeline) "Track Live Order" else "View Tracking Details",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onShowQrPass,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .testTag("order_qr_pass_button_${order.id}")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (canRateOrShare) "QR Receipt" else "Delivery QR",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onViewBill,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .testTag("order_view_bill_button_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Bill", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (order.canBuyerCancelWithinWindow) {
                        val daysLeft = order.cancelDaysRemaining()
                        OutlinedButton(
                            onClick = onOpenCancelSheet,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("order_cancel_button_${order.id}")
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancel Order (${daysLeft}d left · 7-day policy)")
                        }
                    }

                    if (order.canBuyerReturnWithinWindow) {
                        val daysLeft = order.returnDaysRemaining()
                        OutlinedButton(
                            onClick = onOpenReturnSheet,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("order_return_button_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.AssignmentReturn,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Return / Refund (${daysLeft}d left · 7-day policy)")
                        }
                    }

                    if (status == OrderStatus.RETURN_REQUESTED) {
                        OutlinedButton(
                            onClick = onCancelReturn,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("order_cancel_return_button_${order.id}")
                        ) {
                            Text("Cancel Return Request")
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onViewBill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("order_view_bill_button_${order.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Cancelled Order Bill")
                }
            }

            TextButton(
                onClick = onOpenHelpline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("order_helpline_button_${order.id}")
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Need Help? Message NB Shop Helpline")
            }
        }
    }
}

@Composable
private fun PolicyCountdownBanner(
    withinWindow: Boolean,
    text: String
) {
    Surface(
        color = if (withinWindow) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        },
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (withinWindow) Icons.Rounded.Schedule else Icons.Rounded.Info,
                contentDescription = null,
                tint = if (withinWindow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (withinWindow) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
