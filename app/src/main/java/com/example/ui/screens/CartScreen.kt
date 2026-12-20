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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.MarketplaceSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.OrderCheckoutSheet
import com.example.ui.components.ProductArtwork
import com.example.ui.components.formatCurrency

@Composable
fun CartScreen(
    cartState: UiState<List<CartItem>>,
    userProfile: UserProfile?,
    defaultBuyerName: String,
    marketplaceSettings: MarketplaceSettings = MarketplaceSettings(),
    isBusy: Boolean,
    onUpdateQuantity: (String, Long) -> Unit,
    onRemoveItem: (String) -> Unit,
    onPlaceOrder: (
        name: String,
        primaryPhone: String,
        secondaryPhone: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        items: List<CartItem>,
        paymentMethod: PaymentMethod,
        paymentReference: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onBrowseShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCheckoutSheet by remember { mutableStateOf(false) }

    when (cartState) {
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
                    text = cartState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        is UiState.Success -> {
            val items = cartState.data
            if (items.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraLarge,
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Text(
                            text = "Your cart is empty",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Discover curated essentials from verified NB Shop sellers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onBrowseShop,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Explore Storefront")
                        }
                    }
                }
            } else {
                val subtotal = items.sumOf { it.price * it.quantity }
                val totalCount = items.sumOf { it.quantity }

                Column(modifier = modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items, key = { it.id.ifBlank { it.productId } }) { item ->
                            CartItemCard(
                                item = item,
                                onDecrement = {
                                    onUpdateQuantity(item.productId, item.quantity - 1L)
                                },
                                onIncrement = {
                                    onUpdateQuantity(item.productId, item.quantity + 1L)
                                },
                                onRemove = { onRemoveItem(item.productId) }
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Subtotal ($totalCount items)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatCurrency(subtotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val paymentCaption = buildString {
                                append("Free standard delivery · ")
                                when {
                                    marketplaceSettings.codEnabled && marketplaceSettings.onlinePaymentEnabled ->
                                        append("COD & Online UPI available")
                                    marketplaceSettings.codEnabled -> append("Cash on Delivery available")
                                    marketplaceSettings.onlinePaymentEnabled -> append("Online UPI payment available")
                                    else -> append("Checkout paused by Admin")
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = paymentCaption,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Button(
                                onClick = { showCheckoutSheet = true },
                                enabled = !isBusy && (marketplaceSettings.codEnabled || marketplaceSettings.onlinePaymentEnabled),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("proceed_checkout_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCartCheckout,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Checkout · ${formatCurrency(subtotal)}")
                            }
                        }
                    }
                }

                if (showCheckoutSheet) {
                    val sellerParcelTotals = items
                        .groupBy { it.sellerId }
                        .values
                        .map { sellerGroup -> sellerGroup.sumOf { it.price * it.quantity } }
                    OrderCheckoutSheet(
                        title = "Delivery & Order Checkout",
                        userProfile = userProfile,
                        defaultBuyerName = defaultBuyerName,
                        marketplaceSettings = marketplaceSettings,
                        cartSubtotal = subtotal,
                        cartItemCount = totalCount,
                        sellerParcelTotals = sellerParcelTotals,
                        isBusy = isBusy,
                        onDismiss = { showCheckoutSheet = false },
                        onConfirmOrder = { name, primaryPhone, secondaryPhone, address, lat, lon, _, paymentMethod, paymentReference ->
                            onPlaceOrder(
                                name,
                                primaryPhone,
                                secondaryPhone,
                                address,
                                lat,
                                lon,
                                items,
                                paymentMethod,
                                paymentReference
                            ) {
                                showCheckoutSheet = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItem,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductArtwork(
                imageKey = item.imageKey,
                imageUrl = item.imageUrl,
                contentDescription = item.title,
                modifier = Modifier
                    .size(76.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = com.example.data.model.sanitizeStoreName(item.sellerName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.selectedSize.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Size: ${item.selectedSize}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = formatCurrency(item.price * item.quantity),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove ${item.title}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = onDecrement) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = item.quantity.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    FilledTonalIconButton(onClick = onIncrement) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                    }
                }
            }
        }
    }
}
