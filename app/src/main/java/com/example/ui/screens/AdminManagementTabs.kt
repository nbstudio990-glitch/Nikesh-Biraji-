package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryStatus
import com.example.data.model.MarketplaceSettings
import com.example.data.model.Order
import com.example.data.model.OrderBill
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.SellerStatus
import com.example.ui.components.DeleteProductConfirmDialog
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.countryFlagEmoji
import com.example.data.model.resolveOfferPricing
import com.example.data.model.resolveUserCountry
import com.example.ui.components.DeliveryStatusChip
import com.example.ui.components.OrderBillAndLabelSheet
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.ProductArtwork
import com.example.ui.components.SellerAvatar
import com.example.ui.components.SellerStatusChip
import com.example.ui.components.formatCurrency
import com.example.ui.components.openLocationInGoogleMaps
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.LocalShipping

@Composable
fun AdminSellersTab(
    usersState: UiState<List<UserProfile>>,
    orders: List<Order>,
    products: List<Product>,
    openSellerMode: Boolean,
    openDeliveryMode: Boolean,
    isBusy: Boolean,
    initialFilter: String = "All",
    onToggleOpenSellerMode: (Boolean) -> Unit,
    onToggleOpenDeliveryMode: (Boolean) -> Unit,
    onApproveSeller: (UserProfile) -> Unit,
    onRevokeSeller: (UserProfile) -> Unit,
    onApproveDelivery: (UserProfile) -> Unit,
    onRevokeDelivery: (UserProfile) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var inspectingUser by remember { mutableStateOf<UserProfile?>(null) }

    when (usersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(usersState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val nonAdminUsers = usersState.data.filter { !it.isAdminUser }
            val filterOptions = remember {
                listOf("All", "Pending", "Approved Sellers", "Pending Delivery", "Delivery Boys", "Verified Buyers")
            }
            val q = searchQuery.trim()
            val filtered = nonAdminUsers.filter { user ->
                val matchesFilter = when (selectedFilter) {
                    "Pending" -> user.parsedSellerStatus == SellerStatus.PENDING
                    "Approved Sellers" -> user.parsedSellerStatus == SellerStatus.APPROVED
                    "Pending Delivery" -> user.parsedDeliveryStatus == DeliveryStatus.PENDING
                    "Delivery Boys" -> user.parsedDeliveryStatus == DeliveryStatus.APPROVED
                    "Verified Buyers" -> user.primaryPhoneVerified && user.customerProfileCompleted
                    else -> true
                }
                val matchesSearch = q.isEmpty() ||
                    user.displayName.contains(q, ignoreCase = true) ||
                    user.email.contains(q, ignoreCase = true) ||
                    (user.storeName ?: "").contains(q, ignoreCase = true) ||
                    (user.deliveryVehicle ?: "").contains(q, ignoreCase = true) ||
                    (user.primaryPhone ?: "").contains(q, ignoreCase = true) ||
                    (user.secondaryPhone ?: "").contains(q, ignoreCase = true) ||
                    user.formattedAddress.contains(q, ignoreCase = true)
                matchesFilter && matchesSearch
            }
            val pending = filtered.filter {
                it.parsedSellerStatus == SellerStatus.PENDING || it.parsedDeliveryStatus == DeliveryStatus.PENDING
            }
            val others = filtered.filter {
                it.parsedSellerStatus != SellerStatus.PENDING && it.parsedDeliveryStatus != DeliveryStatus.PENDING
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminOpenSellerPolicyBanner(
                            openSellerMode = openSellerMode,
                            isBusy = isBusy,
                            onToggleOpenSellerMode = onToggleOpenSellerMode
                        )
                        AdminOpenDeliveryPolicyBanner(
                            openDeliveryMode = openDeliveryMode,
                            isBusy = isBusy,
                            onToggleOpenDeliveryMode = onToggleOpenDeliveryMode
                        )
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search user name, mobile, email, city, PIN or store…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear user search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filterOptions) { option ->
                                FilterChip(
                                    selected = selectedFilter == option,
                                    onClick = { selectedFilter = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                if (pending.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "Pending Seller & Delivery Requests (${pending.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(pending, key = { "pending_${it.userId}" }) { user ->
                        val uOrders = orders.filter { it.buyerId == user.userId }
                        val sOrders = orders.filter { it.sellerId == user.userId && it.parsedStatus != OrderStatus.CANCELLED }
                        val dOrders = orders.filter { it.deliveryBoyId == user.userId }
                        val uProducts = products.filter { it.sellerId == user.userId }
                        AdminUserControlCard(
                            user = user,
                            orderCount = uOrders.size,
                            totalSpend = uOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.totalAmount },
                            productCount = uProducts.size,
                            sellerOrdersCount = sOrders.size,
                            sellerRevenue = sOrders.sumOf { it.totalAmount },
                            deliveredCount = dOrders.count { it.parsedStatus == OrderStatus.DELIVERED },
                            isBusy = isBusy,
                            onInspect = { inspectingUser = user },
                            onApprove = { onApproveSeller(user) },
                            onRevoke = { onRevokeSeller(user) },
                            onApproveDelivery = { onApproveDelivery(user) },
                            onRevokeDelivery = { onRevokeDelivery(user) }
                        )
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Users, Sellers & Delivery (${filtered.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (filtered.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Text(
                                text = if (nonAdminUsers.isEmpty()) {
                                    "When shoppers sign in to NB Shop, their complete details appear here."
                                } else {
                                    "No users matched \"$searchQuery\" under $selectedFilter."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(others, key = { "user_${it.userId}" }) { user ->
                        val uOrders = orders.filter { it.buyerId == user.userId }
                        val sOrders = orders.filter { it.sellerId == user.userId && it.parsedStatus != OrderStatus.CANCELLED }
                        val dOrders = orders.filter { it.deliveryBoyId == user.userId }
                        val uProducts = products.filter { it.sellerId == user.userId }
                        AdminUserControlCard(
                            user = user,
                            orderCount = uOrders.size,
                            totalSpend = uOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.totalAmount },
                            productCount = uProducts.size,
                            sellerOrdersCount = sOrders.size,
                            sellerRevenue = sOrders.sumOf { it.totalAmount },
                            deliveredCount = dOrders.count { it.parsedStatus == OrderStatus.DELIVERED },
                            isBusy = isBusy,
                            onInspect = { inspectingUser = user },
                            onApprove = { onApproveSeller(user) },
                            onRevoke = { onRevokeSeller(user) },
                            onApproveDelivery = { onApproveDelivery(user) },
                            onRevokeDelivery = { onRevokeDelivery(user) }
                        )
                    }
                }
            }
        }
    }

    inspectingUser?.let { target ->
        AdminUserDetailSheet(
            user = target,
            userOrders = orders.filter { it.buyerId == target.userId },
            userProducts = products.filter { it.sellerId == target.userId },
            sellerOrders = orders.filter { it.sellerId == target.userId },
            deliveryOrders = orders.filter { it.deliveryBoyId == target.userId },
            isBusy = isBusy,
            onDismiss = { inspectingUser = null },
            onApproveSeller = { onApproveSeller(target) },
            onRevokeSeller = { onRevokeSeller(target) },
            onApproveDelivery = { onApproveDelivery(target) },
            onRevokeDelivery = { onRevokeDelivery(target) }
        )
    }
}

@Composable
fun AdminOpenSellerPolicyBanner(
    openSellerMode: Boolean,
    isBusy: Boolean,
    onToggleOpenSellerMode: (Boolean) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Allow Anyone to Sell",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (openSellerMode) {
                            "ON: Any signed-in user can open Seller Hub & publish products."
                        } else {
                            "OFF: Only sellers approved by you can list & sell products."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Switch(
                checked = openSellerMode,
                enabled = !isBusy,
                onCheckedChange = onToggleOpenSellerMode,
                modifier = Modifier.testTag("admin_open_seller_switch")
            )
        }
    }
}

@Composable
fun AdminOpenDeliveryPolicyBanner(
    openDeliveryMode: Boolean,
    isBusy: Boolean,
    onToggleOpenDeliveryMode: (Boolean) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Allow Anyone to Deliver",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (openDeliveryMode) {
                            "ON: Any signed-in partner in NB Delivery can pick up & QR-deliver."
                        } else {
                            "OFF: Only Admin-approved Delivery Boys can pick up & QR-deliver orders."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Switch(
                checked = openDeliveryMode,
                enabled = !isBusy,
                onCheckedChange = onToggleOpenDeliveryMode,
                modifier = Modifier.testTag("admin_open_delivery_switch")
            )
        }
    }
}

@Composable
fun AdminUserControlCard(
    user: UserProfile,
    orderCount: Int = 0,
    totalSpend: Double = 0.0,
    productCount: Int = 0,
    sellerOrdersCount: Int = 0,
    sellerRevenue: Double = 0.0,
    deliveredCount: Int = 0,
    isBusy: Boolean,
    onInspect: (() -> Unit)? = null,
    onApprove: () -> Unit,
    onRevoke: () -> Unit,
    onApproveDelivery: (() -> Unit)? = null,
    onRevokeDelivery: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val status = user.parsedSellerStatus
    val deliveryStatus = user.parsedDeliveryStatus
    val resolvedCountry = remember(user.countryCode, user.countryName, user.primaryPhone, user.deliveryPhone) {
        resolveUserCountry(user)
    }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = if (onInspect != null) {
            Modifier.clickable(onClick = onInspect)
        } else {
            Modifier
        }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SellerAvatar(
                    photoUrl = user.effectivePhotoUrl,
                    contentDescription = user.displayName,
                    modifier = Modifier.size(46.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!user.storeName.isNullOrBlank()) {
                        Text(
                            text = "Store: ${com.example.data.model.sanitizeStoreName(user.storeName)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (!user.sellerAadhaarFrontUrl.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = "Seller KYC and Aadhaar attached",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (!user.sellerAadhaarBackUrl.isNullOrBlank()) "KYC & Aadhaar (2 photos)" else "KYC & Aadhaar Attached",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
                SellerStatusChip(status = status)
            }

            // Full Contact & Address Summary
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = buildString {
                                append("M1: ${user.primaryPhone ?: "Not set"}")
                                if (!user.secondaryPhone.isNullOrBlank()) {
                                    append(" · M2: ${user.secondaryPhone}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (user.primaryPhoneVerified) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "OTP Verified",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    val addr = user.formattedAddress
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = addr.ifBlank { "Address not added yet" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = buildString {
                            append("${countryFlagEmoji(resolvedCountry.code)} ${resolvedCountry.name} · Orders: $orderCount (${formatCurrency(totalSpend)})")
                            if (status == SellerStatus.APPROVED || productCount > 0) {
                                append("\nSeller: $productCount products · $sellerOrdersCount sales (${formatCurrency(sellerRevenue)})")
                            }
                            if (deliveryStatus == DeliveryStatus.APPROVED || deliveredCount > 0) {
                                append("\nDelivery: $deliveredCount delivered")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!user.sellerNote.isNullOrBlank()) {
                Text(
                    text = "\"${user.sellerNote}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (deliveryStatus != DeliveryStatus.NONE || !user.deliveryVehicle.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        DeliveryStatusChip(status = deliveryStatus)
                        if (!user.deliveryVehicle.isNullOrBlank()) {
                            Text(
                                text = "Vehicle: ${user.deliveryVehicle}${user.deliveryPhone?.let { " · $it" } ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    if (onApproveDelivery != null && deliveryStatus != DeliveryStatus.APPROVED) {
                        OutlinedButton(
                            onClick = onApproveDelivery,
                            enabled = !isBusy,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Allow Delivery")
                        }
                    } else if (onRevokeDelivery != null && deliveryStatus == DeliveryStatus.APPROVED) {
                        OutlinedButton(
                            onClick = onRevokeDelivery,
                            enabled = !isBusy,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Revoke Delivery")
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (onInspect != null) {
                    OutlinedButton(
                        onClick = onInspect,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = "Full details", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Details")
                    }
                }
                if (user.formattedAddress.isNotBlank() || (user.latitude != null && user.longitude != null)) {
                    IconButton(
                        onClick = {
                            openLocationInGoogleMaps(
                                context = context,
                                latitude = user.latitude,
                                longitude = user.longitude,
                                addressQuery = user.locationLabel ?: user.formattedAddress
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = "View on Google Maps", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                if (status != SellerStatus.APPROVED) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_allow_seller_${user.userId}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Allow")
                    }
                }
                if (status == SellerStatus.PENDING || status == SellerStatus.APPROVED) {
                    OutlinedButton(
                        onClick = onRevoke,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_revoke_seller_${user.userId}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (status == SellerStatus.APPROVED) "Revoke" else "Reject")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCatalogTab(
    productsState: UiState<List<Product>>,
    settings: MarketplaceSettings = MarketplaceSettings(),
    isBusy: Boolean,
    onOpenOffers: () -> Unit = {},
    onToggleProductActive: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSeedCatalog: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var inspectingProduct by remember { mutableStateOf<Product?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<Product?>(null) }

    when (productsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(productsState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val categories = remember { listOf("All") + ProductCategory.entries.map { it.displayName } }
            val q = searchQuery.trim()
            val products = productsState.data.filter { product ->
                val catOk = selectedCategory == "All" || product.category.equals(selectedCategory, ignoreCase = true)
                val qOk = q.isEmpty() ||
                    product.title.contains(q, ignoreCase = true) ||
                    product.sellerName.contains(q, ignoreCase = true) ||
                    (product.brand ?: "").contains(q, ignoreCase = true)
                catOk && qOk
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenOffers,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("catalog_customize_offers_button")
                            ) {
                                Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Customize Offers")
                            }
                            OutlinedButton(
                                onClick = onSeedCatalog,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Seed Starter")
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search product title, seller, or brand…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear catalog search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                items(products, key = { it.id }) { product ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.clickable { inspectingProduct = product }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProductArtwork(
                                imageKey = product.imageKey,
                                imageUrl = product.coverImageUrl,
                                contentDescription = product.title,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val resolvedOffer = product.resolveOfferPricing(settings)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (resolvedOffer.adminOfferPercent > 0) {
                                            "${com.example.data.model.sanitizeStoreName(product.sellerName)} · ${formatCurrency(resolvedOffer.effectivePrice)}"
                                        } else {
                                            "${com.example.data.model.sanitizeStoreName(product.sellerName)} · ${formatCurrency(product.price)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (resolvedOffer.discountPercent > 0) {
                                        Surface(
                                            color = if (resolvedOffer.adminOfferPercent > 0) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "${resolvedOffer.discountPercent}% OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (resolvedOffer.adminOfferPercent > 0) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Stock: ${product.stock} · ${product.category} · ${product.allPhotos.size} photos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Switch(
                                checked = product.active,
                                onCheckedChange = { onToggleProductActive(product.id, !product.active) }
                            )
                            IconButton(onClick = { pendingDeleteProduct = product }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${product.title}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingProduct?.let { product ->
        AdminProductDetailSheet(
            product = product,
            onDismiss = { inspectingProduct = null },
            onToggleActive = { onToggleProductActive(product.id, !product.active) },
            onDelete = {
                inspectingProduct = null
                pendingDeleteProduct = product
            }
        )
    }

    pendingDeleteProduct?.let { product ->
        DeleteProductConfirmDialog(
            product = product,
            isBusy = isBusy,
            onConfirmDelete = { onDeleteProduct(product.id) },
            onToggleActiveInstead = if (product.active) {
                { onToggleProductActive(product.id, false) }
            } else {
                null
            },
            onDismiss = { pendingDeleteProduct = null }
        )
    }
}

@Composable
fun AdminOrdersTab(
    ordersState: UiState<List<Order>>,
    users: List<UserProfile>,
    billsByOrderId: Map<String, OrderBill> = emptyMap(),
    isBusy: Boolean = false,
    onUpdateOrderStatus: (String, OrderStatus, String?) -> Unit,
    onUpdateOrderPaymentStatus: (String, PaymentStatus, String?) -> Unit = { _, _, _ -> },
    onMarkBillLabelPrinted: (OrderBill, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var inspectingOrder by remember { mutableStateOf<Order?>(null) }
    var inspectingBill by remember { mutableStateOf<OrderBill?>(null) }

    when (ordersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(ordersState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val statusChips = remember {
                listOf(
                    "ALL",
                    "UPI_VERIFY",
                    "COD_ORDERS",
                    "PLACED",
                    "CONFIRMED",
                    "SHIPPED",
                    "OUT_FOR_DELIVERY",
                    "DELIVERED",
                    "RETURN_REQUESTED",
                    "RETURN_APPROVED",
                    "RETURNED",
                    "RETURN_REJECTED",
                    "CANCELLED"
                )
            }
            val q = searchQuery.trim()
            val orders = ordersState.data.filter { order ->
                val statusOk = when (selectedStatus) {
                    "ALL" -> true
                    "UPI_VERIFY" -> order.parsedPaymentStatus == PaymentStatus.ONLINE_PENDING_VERIFY
                    "COD_ORDERS" -> order.parsedPaymentMethod == PaymentMethod.COD
                    else -> order.status.equals(selectedStatus, ignoreCase = true)
                }
                val qOk = q.isEmpty() ||
                    order.buyerName.contains(q, ignoreCase = true) ||
                    order.sellerName.contains(q, ignoreCase = true) ||
                    order.buyerPhone.contains(q, ignoreCase = true) ||
                    (order.buyerSecondaryPhone ?: "").contains(q, ignoreCase = true) ||
                    order.shippingAddress.contains(q, ignoreCase = true) ||
                    order.effectiveBillNumber.contains(q, ignoreCase = true) ||
                    (order.paymentReference ?: "").contains(q, ignoreCase = true) ||
                    order.items.any { it.title.contains(q, ignoreCase = true) }
                statusOk && qOk
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 330.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search bill #, UTR ref, buyer, seller, phone…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear orders search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(statusChips) { chip ->
                                val chipLabel = when (chip) {
                                    "ALL" -> "All Orders"
                                    "UPI_VERIFY" -> "UPI Verify Pending"
                                    "COD_ORDERS" -> "COD Orders"
                                    else -> OrderStatus.fromRaw(chip).label
                                }
                                FilterChip(
                                    selected = selectedStatus == chip,
                                    onClick = { selectedStatus = chip },
                                    label = { Text(chipLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                if (orders.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Text(
                                text = "No matching orders.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        val buyerProfile = users.firstOrNull { it.userId == order.buyerId }
                        val resolvedBill = order.toOrderBill(billsByOrderId[order.id])
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.clickable { inspectingOrder = order }
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${order.buyerName} → ${com.example.data.model.sanitizeStoreName(order.sellerName)}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${resolvedBill.billNumber} · ${if (resolvedBill.labelPrinted) "Box Label Printed" else "Label Ready"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        val phones = listOfNotNull(
                                            order.buyerPhone.takeIf { it.isNotBlank() }?.let { "M1: $it" },
                                            order.buyerSecondaryPhone?.takeIf { it.isNotBlank() }?.let { "M2: $it" },
                                            buyerProfile?.email?.takeIf { it.isNotBlank() }
                                        ).joinToString(" · ")
                                        Text(
                                            text = "$phones\n${order.shippingAddress}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OrderStatusChip(status = order.parsedStatus)
                                }

                                if (order.items.isNotEmpty()) {
                                    Text(
                                        text = order.items.joinToString(", ") { "${it.quantity}× ${it.title}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PaymentMethodBadge(method = order.parsedPaymentMethod)
                                    PaymentStatusChip(status = order.parsedPaymentStatus)
                                    if (!order.paymentReference.isNullOrBlank()) {
                                        Text(
                                            text = "UTR: ${order.paymentReference}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (order.parsedStatus == OrderStatus.CANCELLED && !order.cancelReason.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Cancel Reason (${order.cancelledBy ?: "Buyer"}): ${order.cancelReason}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }

                                if (!order.returnReason.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Return (${order.returnType ?: "Refund"}): ${order.returnReason}",
                                                style = MaterialTheme.typography.labelMedium,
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

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${order.items.size} item(s) · ${formatAdminTimestamp(order.createdAt?.seconds)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatCurrency(order.totalAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    IconButton(
                                        onClick = { inspectingBill = resolvedBill }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                            contentDescription = "Open Bill & Parcel Box Label",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val lat = order.latitude ?: buyerProfile?.latitude
                                            val lon = order.longitude ?: buyerProfile?.longitude
                                            openLocationInGoogleMaps(context, lat, lon, order.shippingAddress)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = "View order location on Google Maps", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    if (order.parsedPaymentStatus == PaymentStatus.ONLINE_PENDING_VERIFY && !order.parsedStatus.isTerminal) {
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateOrderPaymentStatus(order.id, PaymentStatus.PAID, "UPI payment verified")
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("Verify Pay") }
                                    }
                                    when {
                                        order.parsedStatus == OrderStatus.RETURN_REQUESTED -> {
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.RETURN_APPROVED, "Return approved by NB Admin") },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Approve") }
                                            OutlinedButton(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.RETURN_REJECTED, "Declined by NB Admin") },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Decline") }
                                        }
                                        order.parsedStatus == OrderStatus.RETURN_APPROVED -> {
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.RETURNED, "Returned & refunded") },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Mark Returned") }
                                        }
                                        order.parsedStatus.isInPipeline -> {
                                            if (order.parsedStatus != OrderStatus.SHIPPED && order.parsedStatus != OrderStatus.OUT_FOR_DELIVERY) {
                                                OutlinedButton(
                                                    onClick = { onUpdateOrderStatus(order.id, OrderStatus.SHIPPED, null) },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text("Ship") }
                                            }
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.DELIVERED, null) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Deliver") }
                                            OutlinedButton(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.CANCELLED, "Cancelled by NB Admin") },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Cancel") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingOrder?.let { order ->
        val orderBill = order.toOrderBill(billsByOrderId[order.id])
        AdminOrderDetailSheet(
            order = order,
            buyerProfile = users.firstOrNull { it.userId == order.buyerId },
            isBusy = isBusy,
            onDismiss = { inspectingOrder = null },
            onOpenBillAndLabel = {
                inspectingOrder = null
                inspectingBill = orderBill
            },
            onUpdateStatus = { status, note -> onUpdateOrderStatus(order.id, status, note) },
            onUpdatePaymentStatus = { paymentStatus, note ->
                onUpdateOrderPaymentStatus(order.id, paymentStatus, note)
            }
        )
    }

    inspectingBill?.let { bill ->
        val latest = billsByOrderId[bill.orderId] ?: bill
        OrderBillAndLabelSheet(
            bill = latest,
            showLabelPrintedControl = true,
            isBusy = isBusy,
            onMarkLabelPrinted = { printed -> onMarkBillLabelPrinted(latest, printed) },
            onDismiss = { inspectingBill = null }
        )
    }
}
