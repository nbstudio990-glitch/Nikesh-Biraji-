package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DeliveryStatus
import com.example.data.model.MarketplaceSettings
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.DeliveryStatusChip
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.QrScannerSheet
import com.example.ui.components.formatCurrency
import com.example.ui.components.openLocationInGoogleMaps

private data class DeliveryNavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryDashboardScreen(
    userProfileState: UiState<UserProfile?>,
    settingsState: UiState<MarketplaceSettings>,
    availableOrdersState: UiState<List<Order>>,
    myDeliveriesState: UiState<List<Order>>,
    currentUserId: String,
    currentUserEmail: String,
    snackbarHostState: SnackbarHostState,
    isBusy: Boolean,
    isAdmin: Boolean,
    onRequestDeliveryAccess: (vehicleInfo: String, phone: String) -> Unit,
    onClaimDelivery: (orderId: String, partnerName: String, partnerPhone: String?) -> Unit,
    onCompleteDeliveryWithQr: (
        order: Order,
        scannedCode: String,
        partnerName: String,
        partnerPhone: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var scanningOrder by remember { mutableStateOf<Order?>(null) }

    val userProfile = (userProfileState as? UiState.Success)?.data
    val settings = (settingsState as? UiState.Success)?.data
    val openDeliveryMode = settings?.openDeliveryMode == true
    val isDeliveryAllowed = isAdmin || openDeliveryMode || (userProfile?.isDeliveryApproved == true)

    val availableOrders = (availableOrdersState as? UiState.Success)?.data.orEmpty()
    val myOrders = (myDeliveriesState as? UiState.Success)?.data.orEmpty()

    val activeQueue = remember(availableOrders, currentUserId) {
        availableOrders.filter { order ->
            order.parsedStatus == OrderStatus.SHIPPED ||
                (order.parsedStatus == OrderStatus.OUT_FOR_DELIVERY &&
                    (order.deliveryBoyId.isNullOrBlank() || order.deliveryBoyId == currentUserId))
        }
    }
    val completedDeliveries = remember(myOrders) {
        myOrders.filter { it.parsedStatus == OrderStatus.DELIVERED }
    }

    val partnerName = userProfile?.displayName?.ifBlank { "Delivery Partner" } ?: "Delivery Partner"
    val partnerPhone = userProfile?.deliveryPhone?.takeIf { it.isNotBlank() } ?: userProfile?.primaryPhone

    val tabs = remember {
        listOf(
            DeliveryNavTab("Deliveries", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
            DeliveryNavTab("Completed", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
            DeliveryNavTab("Partner", Icons.Rounded.Person, Icons.Outlined.Person)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(MaterialTheme.shapes.small)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.delivery_logo_art_1797505378884),
                                    contentDescription = "NB Delivery logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column {
                                Text("NB Delivery", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = if (isDeliveryAllowed) {
                                        if (openDeliveryMode && userProfile?.isDeliveryApproved != true) {
                                            "Open Delivery Mode · $partnerName"
                                        } else {
                                            "Verified Partner · $partnerName"
                                        }
                                    } else {
                                        currentUserEmail
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("delivery_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (isDeliveryAllowed && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    if (index == 0 && activeQueue.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${activeQueue.size}") } }) {
                                            Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.title)
                                        }
                                    } else {
                                        Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.title)
                                    }
                                },
                                label = { Text(tab.title) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (!isDeliveryAllowed) {
                DeliveryOnboardingPane(
                    userProfile = userProfile,
                    isBusy = isBusy,
                    onRequestAccess = onRequestDeliveryAccess,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
                return@Scaffold
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    if (index == 0 && activeQueue.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${activeQueue.size}") } }) {
                                            Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.title)
                                        }
                                    } else {
                                        Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.title)
                                    }
                                },
                                label = { Text(tab.title) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> DeliveryActiveQueueTab(
                            availableOrdersState = availableOrdersState,
                            activeQueue = activeQueue,
                            completedCount = completedDeliveries.size,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onAcceptPickup = { order ->
                                onClaimDelivery(order.id, partnerName, partnerPhone)
                            },
                            onScanQrComplete = { order ->
                                scanningOrder = order
                            }
                        )
                        1 -> DeliveryCompletedTab(
                            myDeliveriesState = myDeliveriesState,
                            completedOrders = completedDeliveries
                        )
                        else -> DeliveryProfileTab(
                            userProfile = userProfile,
                            openDeliveryMode = openDeliveryMode,
                            activeCount = activeQueue.count { it.deliveryBoyId == currentUserId },
                            completedCount = completedDeliveries.size,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    scanningOrder?.let { targetOrder ->
        QrScannerSheet(
            order = targetOrder,
            isBusy = isBusy,
            onVerifyAndComplete = { scannedCode, onSuccess, onError ->
                onCompleteDeliveryWithQr(
                    targetOrder,
                    scannedCode,
                    partnerName,
                    partnerPhone,
                    onSuccess,
                    onError
                )
            },
            onDismiss = { scanningOrder = null }
        )
    }
}

@Composable
private fun DeliveryOnboardingPane(
    userProfile: UserProfile?,
    isBusy: Boolean,
    onRequestAccess: (vehicleInfo: String, phone: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val status = userProfile?.parsedDeliveryStatus ?: DeliveryStatus.NONE
    var vehicle by rememberSaveable(userProfile?.userId) {
        mutableStateOf(userProfile?.deliveryVehicle.orEmpty())
    }
    var phone by rememberSaveable(userProfile?.userId) {
        mutableStateOf(userProfile?.deliveryPhone ?: userProfile?.primaryPhone.orEmpty())
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.delivery_logo_art_1797505378884),
                            contentDescription = "NB Delivery logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = "Become an NB Delivery Partner",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Pick up shipped parcels from sellers, deliver to customer doorsteps, and scan their QR code for instant completion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Partner Status", style = MaterialTheme.typography.titleMedium)
                        DeliveryStatusChip(status = status)
                    }

                    if (status == DeliveryStatus.PENDING) {
                        Text(
                            text = "Your delivery partner request is waiting for Admin approval in NB Admin. Once approved (or when Open Delivery Mode is enabled), your pickups will appear automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!userProfile?.deliveryVehicle.isNullOrBlank()) {
                            Text(
                                text = "Submitted Vehicle: ${userProfile?.deliveryVehicle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = vehicle,
                            onValueChange = { vehicle = it },
                            label = { Text("Vehicle / Bike Details (e.g. Bike RJ-14-AB-1234)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Contact Mobile Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onRequestAccess(vehicle, phone) },
                            enabled = !isBusy && vehicle.trim().length >= 2 && phone.trim().length >= 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("apply_delivery_partner_button")
                        ) {
                            Text(if (status == DeliveryStatus.REJECTED) "Re-Apply as Delivery Partner" else "Apply as Delivery Partner")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliveryActiveQueueTab(
    availableOrdersState: UiState<List<Order>>,
    activeQueue: List<Order>,
    completedCount: Int,
    currentUserId: String,
    isBusy: Boolean,
    onAcceptPickup: (Order) -> Unit,
    onScanQrComplete: (Order) -> Unit
) {
    when (availableOrdersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Text(availableOrdersState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val myActive = activeQueue.filter { it.deliveryBoyId == currentUserId }
            val readyPickups = activeQueue.filter { it.deliveryBoyId.isNullOrBlank() }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 330.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DeliveryKpiCard("Pickups Ready", "${readyPickups.size}", Modifier.weight(1f))
                        DeliveryKpiCard("Out With You", "${myActive.size}", Modifier.weight(1f))
                        DeliveryKpiCard("QR Delivered", "$completedCount", Modifier.weight(1f))
                    }
                }

                if (activeQueue.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text("No Shipped Orders Waiting", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "When sellers mark orders as Shipped, they appear here immediately for pickup & QR delivery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(activeQueue, key = { it.id }) { order ->
                        DeliveryOrderCard(
                            order = order,
                            isAssignedToMe = order.deliveryBoyId == currentUserId,
                            isBusy = isBusy,
                            onAcceptPickup = { onAcceptPickup(order) },
                            onScanQrComplete = { onScanQrComplete(order) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliveryOrderCard(
    order: Order,
    isAssignedToMe: Boolean,
    isBusy: Boolean,
    onAcceptPickup: () -> Unit,
    onScanQrComplete: () -> Unit
) {
    val context = LocalContext.current
    val status = order.parsedStatus

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order #${order.id.take(8).uppercase()}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Pickup: ${com.example.data.model.sanitizeStoreName(order.sellerName)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                OrderStatusChip(status = status)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Customer Contact & Home Address
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Drop to: ${order.buyerName}",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = order.shippingAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            order.items.forEach { item ->
                val sizeSuffix = item.selectedSize?.takeIf { it.isNotBlank() }?.let { " [Size: $it]" }.orEmpty()
                Text(
                    text = "• ${item.title}$sizeSuffix × ${item.quantity}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentMethodBadge(method = order.parsedPaymentMethod)
                PaymentStatusChip(status = order.parsedPaymentStatus)
            }

            Surface(
                color = if (order.parsedPaymentMethod == PaymentMethod.COD) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (order.parsedPaymentMethod == PaymentMethod.COD) {
                        "COLLECT CASH (COD): ${formatCurrency(order.totalAmount)}"
                    } else {
                        "PREPAID ONLINE · No Cash Collection (₹0)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (order.parsedPaymentMethod == PaymentMethod.COD) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Order Value: ${formatCurrency(order.totalAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.buyerPhone}")))
                            } catch (_: Exception) {
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Call buyer ${order.buyerName}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = {
                            openLocationInGoogleMaps(
                                context = context,
                                latitude = order.latitude,
                                longitude = order.longitude,
                                addressQuery = order.shippingAddress
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = "Navigate with Google Maps",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status == OrderStatus.SHIPPED && !isAssignedToMe) {
                    FilledTonalButton(
                        onClick = onAcceptPickup,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("accept_pickup_button_${order.id}")
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Delivery")
                    }
                }

                Button(
                    onClick = onScanQrComplete,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("scan_qr_deliver_button_${order.id}")
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan QR & Deliver")
                }
            }
        }
    }
}

@Composable
private fun DeliveryCompletedTab(
    myDeliveriesState: UiState<List<Order>>,
    completedOrders: List<Order>
) {
    when (myDeliveriesState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Text(myDeliveriesState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            if (completedOrders.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Your QR-verified completed deliveries will appear here.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(completedOrders, key = { it.id }) { order ->
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${order.id.take(8).uppercase()} · ${order.buyerName}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    OrderStatusChip(status = order.parsedStatus)
                                }
                                Text(
                                    text = order.shippingAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PaymentMethodBadge(method = order.parsedPaymentMethod)
                                    PaymentStatusChip(status = order.parsedPaymentStatus)
                                }
                                Text(
                                    text = buildString {
                                        append("Delivered Value: ${formatCurrency(order.totalAmount)} · QR Verified")
                                        if (order.parsedPaymentStatus == PaymentStatus.COD_COLLECTED) {
                                            append(" · Cash Collected")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF1B8E3E)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliveryProfileTab(
    userProfile: UserProfile?,
    openDeliveryMode: Boolean,
    activeCount: Int,
    completedCount: Int,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(userProfile?.displayName ?: "Delivery Partner", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = userProfile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DeliveryStatusChip(status = userProfile?.parsedDeliveryStatus ?: DeliveryStatus.NONE)
                }

                if (!userProfile?.deliveryVehicle.isNullOrBlank()) {
                    Text("Vehicle: ${userProfile?.deliveryVehicle}", style = MaterialTheme.typography.bodyMedium)
                }
                if (!userProfile?.deliveryPhone.isNullOrBlank()) {
                    Text("Delivery Mobile: ${userProfile?.deliveryPhone}", style = MaterialTheme.typography.bodyMedium)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (openDeliveryMode) "Open Delivery Mode enabled by Admin" else "Admin-Approved Delivery Network",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeliveryKpiCard("Active Assigned", "$activeCount", Modifier.weight(1f))
            DeliveryKpiCard("Total Delivered", "$completedCount", Modifier.weight(1f))
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out of NB Delivery")
        }
    }
}

@Composable
private fun DeliveryKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
