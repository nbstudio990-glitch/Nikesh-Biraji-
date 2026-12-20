package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderBill
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.ui.components.OrderBillAndLabelSheet
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.DeleteProductConfirmDialog
import com.example.ui.components.ProductArtwork
import com.example.ui.components.formatCurrency

@Composable
fun SellerProductsTab(
    sellerProductsState: UiState<List<Product>>,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    var pendingDeleteProduct by remember { mutableStateOf<Product?>(null) }

    when (sellerProductsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(sellerProductsState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val products = sellerProductsState.data
            if (products.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("No products listed yet", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Add multi-side photos, price, stock, and full specifications for your storefront.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onAddProduct,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Your First Product")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(products, key = { it.id }) { product ->
                        SellerProductCard(
                            product = product,
                            onEdit = { onEditProduct(product) },
                            onToggleActive = { onToggleActive(product.id, !product.active) },
                            onDelete = { pendingDeleteProduct = product }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteProduct?.let { product ->
        DeleteProductConfirmDialog(
            product = product,
            onConfirmDelete = { onDeleteProduct(product.id) },
            onToggleActiveInstead = if (product.active) {
                { onToggleActive(product.id, false) }
            } else {
                null
            },
            onDismiss = { pendingDeleteProduct = null }
        )
    }
}

@Composable
fun SellerOrdersTab(
    sellerOrdersState: UiState<List<Order>>,
    billsByOrderId: Map<String, OrderBill> = emptyMap(),
    isBusy: Boolean = false,
    onUpdateOrderStatus: (String, OrderStatus, String?) -> Unit,
    onMarkBillLabelPrinted: (OrderBill, Boolean) -> Unit = { _, _ -> }
) {
    var inspectingBill by remember { mutableStateOf<OrderBill?>(null) }

    when (sellerOrdersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(sellerOrdersState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val orders = sellerOrdersState.data
            if (orders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Orders placed by shoppers for your products will appear here.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 330.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(orders, key = { it.id }) { order ->
                        val linkedBill = order.toOrderBill(billsByOrderId[order.id])
                        SellerOrderCard(
                            order = order,
                            bill = linkedBill,
                            onUpdateStatus = { newStatus, note -> onUpdateOrderStatus(order.id, newStatus, note) },
                            onOpenBillAndLabel = { inspectingBill = linkedBill }
                        )
                    }
                }
            }
        }
    }

    inspectingBill?.let { activeBill ->
        val latestBill = billsByOrderId[activeBill.orderId] ?: activeBill
        OrderBillAndLabelSheet(
            bill = latestBill,
            showLabelPrintedControl = true,
            isBusy = isBusy,
            onMarkLabelPrinted = { printed ->
                onMarkBillLabelPrinted(latestBill, printed)
            },
            onDismiss = { inspectingBill = null }
        )
    }
}

@Composable
private fun SellerProductCard(
    product: Product,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductArtwork(
                    imageKey = product.imageKey,
                    imageUrl = product.coverImageUrl,
                    contentDescription = product.title,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaParts = listOfNotNull(
                        formatCurrency(product.price),
                        "Stock: ${product.stock}",
                        product.unitOrSize?.takeIf { it.isNotBlank() },
                        product.category
                    )
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!product.brand.isNullOrBlank() || !product.condition.isNullOrBlank() || product.allPhotos.size > 1) {
                        val extraMeta = listOfNotNull(
                            product.brand?.takeIf { it.isNotBlank() },
                            product.condition?.takeIf { it.isNotBlank() },
                            if (product.allPhotos.size > 1) "${product.allPhotos.size} side photos" else null
                        )
                        Text(
                            text = extraMeta.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${product.title}")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${product.title}",
                        tint = MaterialTheme.colorScheme.error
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
                    text = if (product.active) "Visible on Storefront" else "Paused (Hidden)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (product.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(checked = product.active, onCheckedChange = { onToggleActive() })
            }
        }
    }
}

@Composable
fun SellerOrderCard(
    order: Order,
    bill: OrderBill? = null,
    onUpdateStatus: (OrderStatus, String?) -> Unit,
    onOpenBillAndLabel: (() -> Unit)? = null
) {
    val status = order.parsedStatus
    val billNumber = bill?.billNumber ?: order.effectiveBillNumber
    val labelPrinted = bill?.labelPrinted ?: order.labelPrinted

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(order.buyerName, style = MaterialTheme.typography.titleMedium)
                    val contactPhones = listOfNotNull(
                        order.buyerPhone.takeIf { it.isNotBlank() },
                        order.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { "Alt: $it" }
                    ).joinToString(" · ")
                    Text(
                        text = "$contactPhones\n${order.shippingAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusChip(status = status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = billNumber,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = if (labelPrinted) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = if (labelPrinted) "Box Label Printed" else "Box Label Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (labelPrinted) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            order.items.forEach { item ->
                val sizeSuffix = item.selectedSize?.takeIf { it.isNotBlank() }?.let { " [Size: $it]" }.orEmpty()
                Text(
                    text = "• ${item.title}$sizeSuffix × ${item.quantity} (${formatCurrency(item.price * item.quantity)})",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = "Order Total: ${formatCurrency(order.totalAmount)} (GST Incl.)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentMethodBadge(method = order.parsedPaymentMethod)
                PaymentStatusChip(status = order.parsedPaymentStatus)
            }
            Text(
                text = if (order.parsedPaymentMethod == PaymentMethod.COD) {
                    "COD Parcel · Delivery boy will collect ${formatCurrency(order.totalAmount)} cash"
                } else {
                    "Prepaid Online${order.paymentReference?.takeIf { it.isNotBlank() }?.let { " · UTR: $it" } ?: ""}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!order.deliveryBoyName.isNullOrBlank()) {
                Text(
                    text = "Delivery Partner: ${order.deliveryBoyName}${order.deliveryBoyPhone?.let { " ($it)" } ?: ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (status == OrderStatus.CANCELLED && !order.cancelReason.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Cancel Reason (${order.cancelledBy ?: "Buyer"}):",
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

            if (!order.returnReason.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                text = "Note: ${order.adminNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            if (onOpenBillAndLabel != null) {
                FilledTonalButton(
                    onClick = onOpenBillAndLabel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("seller_open_bill_${order.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Auto Bill & Parcel Box Sticker",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (status.isInPipeline || status.isReturnStage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (status) {
                        OrderStatus.PLACED -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.CONFIRMED, null) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Confirm") }
                            OutlinedButton(
                                onClick = { onUpdateStatus(OrderStatus.CANCELLED, "Cancelled by seller") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Cancel") }
                        }
                        OrderStatus.CONFIRMED -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.SHIPPED, null) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Mark Shipped") }
                        }
                        OrderStatus.SHIPPED -> {
                            OutlinedButton(
                                onClick = { onUpdateStatus(OrderStatus.OUT_FOR_DELIVERY, null) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Out for Delivery") }
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.DELIVERED, null) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Mark Delivered") }
                        }
                        OrderStatus.OUT_FOR_DELIVERY -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.DELIVERED, null) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Mark Delivered") }
                        }
                        OrderStatus.RETURN_REQUESTED -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.RETURN_APPROVED, "Return approved by seller") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Approve Return") }
                            OutlinedButton(
                                onClick = { onUpdateStatus(OrderStatus.RETURN_REJECTED, "Declined by seller") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Decline") }
                        }
                        OrderStatus.RETURN_APPROVED -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.RETURNED, "Returned & refunded") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Mark Returned & Refunded") }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
