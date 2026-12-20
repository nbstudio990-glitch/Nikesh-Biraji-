package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelplineMessage
import com.example.data.model.HelplineStatus
import com.example.data.model.HelplineTicket
import com.example.data.model.MarketplaceSettings
import com.example.data.model.Order
import com.example.data.model.OrderBill
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.SellerStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AdminHelplineInboxSheet
import com.example.ui.components.BillsAndLabelsSection
import com.example.ui.components.OrderBillAndLabelSheet
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.formatBillTimestamp
import com.example.ui.components.formatCurrency
import com.example.ui.components.printBillAndShippingLabelPdf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

private data class AdminNavSection(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    currentUserEmail: String,
    usersState: UiState<List<UserProfile>>,
    productsState: UiState<List<Product>>,
    ordersState: UiState<List<Order>>,
    billsState: UiState<List<OrderBill>>,
    helplineTicketsState: UiState<List<HelplineTicket>> = UiState.Success(emptyList()),
    settingsState: UiState<MarketplaceSettings>,
    snackbarHostState: SnackbarHostState,
    isBusy: Boolean,
    onSignOut: () -> Unit,
    onToggleOpenSellerMode: (Boolean) -> Unit,
    onToggleOpenDeliveryMode: (Boolean) -> Unit,
    onSavePaymentSettings: (
        codEnabled: Boolean,
        onlinePaymentEnabled: Boolean,
        codExtraFee: Double,
        codMinOrderAmount: Double,
        codMaxOrderAmount: Double,
        onlinePrepaidDiscountPercent: Int,
        merchantUpiId: String?,
        merchantUpiName: String?,
        onlinePaymentNote: String?,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, done -> done() },
    onSaveOfferSettings: (
        offerEnabled: Boolean,
        offerTitle: String?,
        offerBadgeText: String?,
        offerApplyMode: String,
        globalOfferPercent: Int,
        categoryOffers: Map<String, Long>,
        productOffers: Map<String, Long>,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, done -> done() },
    onApproveSeller: (UserProfile) -> Unit,
    onRevokeSeller: (UserProfile) -> Unit,
    onApproveDelivery: (UserProfile) -> Unit,
    onRevokeDelivery: (UserProfile) -> Unit,
    onToggleProductActive: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSeedCatalog: () -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, String?) -> Unit,
    onUpdateOrderPaymentStatus: (String, PaymentStatus, String?) -> Unit = { _, _, _ -> },
    onMarkBillLabelPrinted: (OrderBill, Boolean) -> Unit,
    observeHelplineMessages: (String) -> Flow<UiState<List<HelplineMessage>>> = { emptyFlow() },
    onSendHelplineReply: (HelplineTicket, String, () -> Unit) -> Unit = { _, _, _ -> },
    onUpdateHelplineStatus: (String, HelplineStatus) -> Unit = { _, _ -> },
    onMarkHelplineRead: (String) -> Unit = {}
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    var usersFilterTarget by remember { mutableStateOf("All") }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showOfferControlSheet by remember { mutableStateOf(false) }
    var showHelplineInbox by remember { mutableStateOf(false) }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val bills = (billsState as? UiState.Success)?.data.orEmpty()
    val helplineTickets = (helplineTicketsState as? UiState.Success)?.data.orEmpty()
    val unreadHelplineCount = helplineTickets.count { it.unreadByAdmin }
    val billsByOrderId = remember(bills) { bills.associateBy { it.orderId.ifBlank { it.id } } }

    val settings = (settingsState as? UiState.Success)?.data
    val openSellerMode = settings?.openSellerMode == true
    val openDeliveryMode = settings?.openDeliveryMode == true
    val pendingUsers = users.filter {
        !it.isAdminUser && (it.parsedSellerStatus == SellerStatus.PENDING || it.parsedDeliveryStatus == DeliveryStatus.PENDING)
    }
    val unprintedBillsCount = bills.count {
        !it.labelPrinted && it.parsedStatus.isInPipeline
    }

    val sections = remember {
        listOf(
            AdminNavSection("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            AdminNavSection("Bills", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
            AdminNavSection("Orders", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
            AdminNavSection("Users", Icons.Rounded.People, Icons.Outlined.People),
            AdminNavSection("Catalog", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFF3EEFC), Color(0xFFF7F4FD), Color(0xFFEDE6FA))
                )
            )
    ) {
        val useDesktopRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                AdminRoyalHeader(
                    currentUserEmail = currentUserEmail,
                    notificationCount = if (isAdmin) unreadHelplineCount + pendingUsers.size else 0,
                    onMenuClick = { if (isAdmin) showSettingsSheet = true else onSignOut() },
                    onNotificationClick = { if (isAdmin) showHelplineInbox = true },
                    onProfileClick = { if (isAdmin) showSettingsSheet = true else onSignOut() }
                )
            },
            bottomBar = {
                if (isAdmin && !useDesktopRail) {
                    AdminRoundedBottomNavBar(
                        labels = sections.map { it.title },
                        selectedIcons = sections.map { it.selectedIcon },
                        unselectedIcons = sections.map { it.unselectedIcon },
                        badges = listOf(0, unprintedBillsCount, 0, pendingUsers.size, 0),
                        selectedIndex = selectedSection,
                        onSelect = { selectedSection = it }
                    )
                }
            }
        ) { innerPadding ->
            if (!isAdmin) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(52.dp)
                        )
                        Text("Restricted Admin App", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Signed in as $currentUserEmail. Only $BOOTSTRAP_ADMIN_EMAIL is authorized to access NB Admin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignOut,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("admin_switch_account_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out & Switch Account")
                        }
                    }
                }
                return@Scaffold
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useDesktopRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        sections.forEachIndexed { index, item ->
                            val selected = selectedSection == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedSection = index },
                                icon = {
                                    val badgeCount = when (index) {
                                        1 -> unprintedBillsCount
                                        3 -> pendingUsers.size
                                        else -> 0
                                    }
                                    if (badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$badgeCount") } }) {
                                            Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.title)
                                        }
                                    } else {
                                        Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.title)
                                    }
                                },
                                label = { Text(item.title) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = showSettingsSheet,
                            onClick = { showSettingsSheet = true },
                            icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                            label = { Text("Settings") }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedSection) {
                        0 -> AdminOverviewPane(
                            users = users,
                            products = products,
                            orders = orders,
                            bills = bills,
                            helplineTickets = helplineTickets,
                            pendingUsers = pendingUsers,
                            settings = settings ?: MarketplaceSettings(),
                            openSellerMode = openSellerMode,
                            openDeliveryMode = openDeliveryMode,
                            isBusy = isBusy,
                            onApproveSeller = onApproveSeller,
                            onRevokeSeller = onRevokeSeller,
                            onApproveDelivery = onApproveDelivery,
                            onRevokeDelivery = onRevokeDelivery,
                            onGoToBills = { selectedSection = 1 },
                            onGoToOrders = { selectedSection = 2 },
                            onGoToUsers = { filter ->
                                usersFilterTarget = filter
                                selectedSection = 3
                            },
                            onGoToCatalog = { selectedSection = 4 },
                            onOpenHelplineInbox = { showHelplineInbox = true },
                            onOpenSettings = { showSettingsSheet = true },
                            onOpenOfferControls = { showOfferControlSheet = true },
                            onSeedCatalog = onSeedCatalog,
                            onMarkBillLabelPrinted = onMarkBillLabelPrinted
                        )
                        1 -> BillsAndLabelsSection(
                            billsState = billsState,
                            roleLabel = "NB Admin",
                            isAdminView = true,
                            isBusy = isBusy,
                            onMarkLabelPrinted = onMarkBillLabelPrinted
                        )
                        2 -> AdminOrdersTab(
                            ordersState = ordersState,
                            users = users,
                            billsByOrderId = billsByOrderId,
                            isBusy = isBusy,
                            onUpdateOrderStatus = onUpdateOrderStatus,
                            onUpdateOrderPaymentStatus = onUpdateOrderPaymentStatus,
                            onMarkBillLabelPrinted = onMarkBillLabelPrinted
                        )
                        3 -> AdminSellersTab(
                            usersState = usersState,
                            orders = orders,
                            products = products,
                            openSellerMode = openSellerMode,
                            openDeliveryMode = openDeliveryMode,
                            isBusy = isBusy,
                            initialFilter = usersFilterTarget,
                            onToggleOpenSellerMode = onToggleOpenSellerMode,
                            onToggleOpenDeliveryMode = onToggleOpenDeliveryMode,
                            onApproveSeller = onApproveSeller,
                            onRevokeSeller = onRevokeSeller,
                            onApproveDelivery = onApproveDelivery,
                            onRevokeDelivery = onRevokeDelivery
                        )
                        4 -> AdminCatalogTab(
                            productsState = productsState,
                            settings = settings ?: MarketplaceSettings(),
                            isBusy = isBusy,
                            onOpenOffers = { showOfferControlSheet = true },
                            onToggleProductActive = onToggleProductActive,
                            onDeleteProduct = onDeleteProduct,
                            onSeedCatalog = onSeedCatalog
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        AdminSettingsSheet(
            currentUserEmail = currentUserEmail,
            settings = settings ?: MarketplaceSettings(),
            openSellerMode = openSellerMode,
            openDeliveryMode = openDeliveryMode,
            totalProducts = products.size,
            totalSellers = users.count { it.isSellerApproved },
            totalBills = bills.size,
            isBusy = isBusy,
            onToggleOpenSellerMode = onToggleOpenSellerMode,
            onToggleOpenDeliveryMode = onToggleOpenDeliveryMode,
            onSavePaymentSettings = onSavePaymentSettings,
            onOpenOfferControls = {
                showSettingsSheet = false
                showOfferControlSheet = true
            },
            onSeedCatalog = onSeedCatalog,
            onSignOut = {
                showSettingsSheet = false
                onSignOut()
            },
            onDismiss = { showSettingsSheet = false }
        )
    }
    if (showOfferControlSheet) {
        AdminOfferControlSheet(
            settings = settings ?: MarketplaceSettings(),
            products = products,
            isBusy = isBusy,
            onSaveOfferSettings = onSaveOfferSettings,
            onDismiss = { showOfferControlSheet = false }
        )
    }
    if (showHelplineInbox) {
        AdminHelplineInboxSheet(
            ticketsState = helplineTicketsState,
            isBusy = isBusy,
            observeMessages = observeHelplineMessages,
            onMarkRead = onMarkHelplineRead,
            onSendReply = onSendHelplineReply,
            onUpdateTicketStatus = onUpdateHelplineStatus,
            onDismiss = { showHelplineInbox = false }
        )
    }
}

@Composable
private fun AdminOverviewPane(
    users: List<UserProfile>,
    products: List<Product>,
    orders: List<Order>,
    bills: List<OrderBill>,
    helplineTickets: List<HelplineTicket>,
    pendingUsers: List<UserProfile>,
    settings: MarketplaceSettings,
    openSellerMode: Boolean,
    openDeliveryMode: Boolean,
    isBusy: Boolean,
    onApproveSeller: (UserProfile) -> Unit,
    onRevokeSeller: (UserProfile) -> Unit,
    onApproveDelivery: (UserProfile) -> Unit,
    onRevokeDelivery: (UserProfile) -> Unit,
    onGoToBills: () -> Unit,
    onGoToOrders: () -> Unit,
    onGoToUsers: (String) -> Unit,
    onGoToCatalog: () -> Unit,
    onOpenHelplineInbox: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOfferControls: () -> Unit,
    onSeedCatalog: () -> Unit,
    onMarkBillLabelPrinted: (OrderBill, Boolean) -> Unit
) {
    val context = LocalContext.current
    var inspectingBill by remember { mutableStateOf<OrderBill?>(null) }
    var inspectingPartner by remember { mutableStateOf<UserProfile?>(null) }
    val verifiedDeliveryBoys = remember(users) {
        users.filter { !it.isAdminUser && it.isDeliveryApproved }
    }
    val verifiedSellers = remember(users, products) {
        val sellerIdsWithProducts = products.map { it.sellerId }.toSet()
        users.filter { it.isSellerApproved || (!it.isAdminUser && it.userId in sellerIdsWithProducts) }
    }

    val activeOrders = orders.filter { it.parsedStatus != OrderStatus.CANCELLED }
    val gmv = activeOrders.sumOf { it.totalAmount }
    val deliveredCount = orders.count { it.parsedStatus == OrderStatus.DELIVERED }
    val approvedSellers = users.count { !it.isAdminUser && it.isSellerApproved }
    val approvedDrivers = users.count { !it.isAdminUser && it.isDeliveryApproved }
    val verifiedUsers = users.count { it.primaryPhoneVerified && it.customerProfileCompleted }
    val liveProducts = products.count { it.active }
    val unprintedBills = bills.count {
        !it.labelPrinted && it.parsedStatus.isInPipeline
    }
    val unreadHelplineCount = helplineTickets.count { it.unreadByAdmin }
    val returnRequestsCount = orders.count { it.parsedStatus.isReturnStage }
    val cancelledOrdersCount = orders.count { it.parsedStatus == OrderStatus.CANCELLED }
    val pendingUpiVerifyCount = orders.count {
        it.parsedPaymentStatus == PaymentStatus.ONLINE_PENDING_VERIFY && it.parsedStatus != OrderStatus.CANCELLED
    }
    val pendingCodOrders = orders.filter {
        it.parsedPaymentMethod == PaymentMethod.COD &&
            it.parsedPaymentStatus == PaymentStatus.COD_PENDING &&
            !it.parsedStatus.isTerminal
    }
    val settledRevenue = orders.filter {
        it.parsedPaymentStatus == PaymentStatus.PAID || it.parsedPaymentStatus == PaymentStatus.COD_COLLECTED
    }.sumOf { it.totalAmount }

    val weeklyGrowth = remember(orders) { computeWeeklyRevenueGrowth(orders) }
    val pipelineCount = orders.count { it.parsedStatus.isInPipeline }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 175.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Royal-Purple Hero Revenue Banner with 3D Cart & Floating Auto Bills Pill
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminHeroRevenueCard(
                gmv = gmv,
                growthPercent = weeklyGrowth,
                openSellerMode = openSellerMode,
                approvedSellersCount = approvedSellers,
                openDeliveryMode = openDeliveryMode,
                billsCount = bills.size,
                onGoToBills = onGoToBills,
                onGoToUsers = { onGoToUsers("All") }
            )
        }

        // 2. 3-Column Pastel KPI Summary Row
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminSummaryKpiRow(
                billsCount = bills.size,
                unprintedBillsCount = unprintedBills,
                ordersCount = orders.size,
                pipelineCount = pipelineCount,
                usersCount = users.size,
                sellersCount = approvedSellers,
                driversCount = approvedDrivers,
                onGoToBills = onGoToBills,
                onGoToOrders = onGoToOrders,
                onGoToUsers = { onGoToUsers("All") }
            )
        }

        // 3. Interactive Sales Overview Smooth Area Chart (Last 7/14/30 Days)
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminSalesOverviewCard(orders = orders)
        }

        // 4. Vertical Timeline Recent Activity Feed
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminRecentActivityCard(
                orders = orders,
                users = users,
                helplineTickets = helplineTickets,
                onViewAll = onGoToOrders
            )
        }

        // 5. 2x2 Pastel Quick Action Grid
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminQuickActionGrid(
                onManageOrders = onGoToOrders,
                onManageUsers = { onGoToUsers("All") },
                onManageCatalog = onGoToCatalog,
                onManageOffers = onOpenOfferControls
            )
        }

        // 6. Storefront Catalog Snapshot & Live Fulfillment Pipeline
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Fulfillment Pipeline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "View Orders →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = onGoToOrders)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PipelineStageBox("Placed", orders.count { it.parsedStatus == OrderStatus.PLACED }, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                        PipelineStageBox("Packed", orders.count { it.parsedStatus == OrderStatus.CONFIRMED }, Color(0xFF5B4BDB), Modifier.weight(1f))
                        PipelineStageBox("Shipped", orders.count { it.parsedStatus == OrderStatus.SHIPPED }, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        PipelineStageBox("On Way", orders.count { it.parsedStatus == OrderStatus.OUT_FOR_DELIVERY }, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        PipelineStageBox("Done", deliveredCount, Color(0xFF1B8E3E), Modifier.weight(1f))
                    }
                }
            }
        }

        // 3b. Real-Time Country Reach (%) Analytics
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminCountryAnalyticsCard(
                users = users,
                orders = orders
            )
        }

        // 3c. Verified Delivery Boys Details Directory
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminPartnerDirectoryCard(
                title = "Verified Delivery Boys",
                subtitle = "Verified phone, vehicle, completed drops & COD collected",
                isDeliverySection = true,
                partners = verifiedDeliveryBoys,
                orders = orders,
                products = products,
                onInspectPartner = { inspectingPartner = it },
                onViewAll = { onGoToUsers("Delivery Boys") }
            )
        }

        // 3d. Verified Product Sellers Details Directory
        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminPartnerDirectoryCard(
                title = "Product Sellers",
                subtitle = "Store details, active listings, fulfilled orders & revenue",
                isDeliverySection = false,
                partners = verifiedSellers,
                orders = orders,
                products = products,
                onInspectPartner = { inspectingPartner = it },
                onViewAll = { onGoToUsers("Approved Sellers") }
            )
        }

        // 4. Quick Controls Row & Payment Controls Overview Card
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("overview_payment_controls_button")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Payment Controls")
                    }
                    OutlinedButton(
                        onClick = onSeedCatalog,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Seed Catalog")
                    }
                }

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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Checkout Payments Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Configure →",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(onClick = onOpenSettings)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (settings.codEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (settings.codEnabled) {
                                        "COD: ON" + if (settings.codExtraFee > 0) " (+${formatCurrency(settings.codExtraFee)})" else ""
                                    } else {
                                        "COD: OFF"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (settings.codEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = if (settings.onlinePaymentEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (settings.onlinePaymentEnabled) {
                                        "Online UPI: ON" + if (settings.onlinePrepaidDiscountPercent > 0) " (${settings.onlinePrepaidDiscountPercent}% off)" else ""
                                    } else {
                                        "Online UPI: OFF"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (settings.onlinePaymentEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                append("$pendingUpiVerifyCount UPI verify pending · ${pendingCodOrders.size} COD to collect (${formatCurrency(pendingCodOrders.sumOf { it.totalAmount })}) · Settled: ${formatCurrency(settledRevenue)}")
                                val upi = settings.effectiveUpiId()
                                if (upi != null) append("\nMerchant UPI ID: $upi (${settings.effectivePayeeName()})")
                                else if (settings.onlinePaymentEnabled) append("\nTip: Tap Configure to add your Merchant UPI ID for one-tap UPI pay.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Offers & Discounts Control Overview Card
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Offers & Discounts Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                color = if (settings.hasAnyActiveOffer()) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (settings.hasAnyActiveOffer()) {
                                        "LIVE · ${settings.maxActiveOfferPercent(products)}% MAX"
                                    } else {
                                        "OFF"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (settings.hasAnyActiveOffer()) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = if (settings.hasAnyActiveOffer()) {
                                "${settings.effectiveOfferTitle()} · ${settings.globalOfferPercent}% storewide · ${settings.categoryOffers.size} categories · ${settings.productOffers.size} product overrides (${if (settings.offerApplyMode.equals("EXTRA", ignoreCase = true)) "Extra Off" else "On MRP"})"
                            } else {
                                "Launch festive sales, customize badge text, and set storewide, category-wise, or per-product % OFF."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenOfferControls,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("overview_offer_controls_button")
                        ) {
                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Customize Offers")
                        }
                    }
                }
            }
        }

        // 4b. Customer Helpline, Returns & Cancellations Oversight Card
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(
                                text = "Customer Support, Returns & Cancellations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Text(
                        text = "$unreadHelplineCount unread helpline chats · $returnRequestsCount return requests · $cancelledOrdersCount cancelled orders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenHelplineInbox,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("overview_open_helpline_button")
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Helpline Inbox (${helplineTickets.size})")
                        }
                        OutlinedButton(
                            onClick = onGoToOrders,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Returns & Cancels")
                        }
                    }
                }
            }
        }

        // 5. Latest Auto-Generated Bills & Box Stickers
        if (bills.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Recent Auto Bills & Box Stickers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Synced automatically to sellers for parcel box dispatch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onGoToBills, modifier = Modifier.height(48.dp)) {
                        Text("All (${bills.size})")
                    }
                }
            }

            items(
                items = bills.take(3),
                span = { GridItemSpan(maxLineSpan) },
                key = { "overview_bill_${it.orderId}" }
            ) { bill ->
                Card(
                    onClick = { inspectingBill = bill },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = bill.billNumber,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (bill.labelPrinted) "• Printed" else "• Need Label",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bill.labelPrinted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${com.example.data.model.sanitizeStoreName(bill.sellerName)} → ${bill.buyerName} · ${formatCurrency(bill.totalAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatBillTimestamp(bill.createdAt?.seconds),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                printBillAndShippingLabelPdf(context, bill) {
                                    onMarkBillLabelPrinted(bill, true)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = "Print Bill & Box Label PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { inspectingBill = bill }) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "Open Bill & Parcel Sticker",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // 6. Pending Seller & Delivery Approvals
        if (pendingUsers.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pending Seller & Delivery Approvals (${pendingUsers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = { onGoToUsers("Pending") }, modifier = Modifier.height(48.dp)) {
                        Text("View All")
                    }
                }
            }
            items(
                items = pendingUsers.take(4),
                span = { GridItemSpan(maxLineSpan) },
                key = { "overview_pending_${it.userId}" }
            ) { user ->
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
                    onInspect = { inspectingPartner = user },
                    onApprove = { onApproveSeller(user) },
                    onRevoke = { onRevokeSeller(user) },
                    onApproveDelivery = { onApproveDelivery(user) },
                    onRevokeDelivery = { onRevokeDelivery(user) }
                )
            }
        }
    }

    inspectingBill?.let { bill ->
        val latest = bills.firstOrNull { it.orderId == bill.orderId } ?: bill
        OrderBillAndLabelSheet(
            bill = latest,
            showLabelPrintedControl = true,
            isBusy = isBusy,
            onMarkLabelPrinted = { printed -> onMarkBillLabelPrinted(latest, printed) },
            onDismiss = { inspectingBill = null }
        )
    }

    inspectingPartner?.let { target ->
        val latestTarget = users.firstOrNull { it.userId == target.userId } ?: target
        AdminUserDetailSheet(
            user = latestTarget,
            userOrders = orders.filter { it.buyerId == latestTarget.userId },
            userProducts = products.filter { it.sellerId == latestTarget.userId },
            sellerOrders = orders.filter { it.sellerId == latestTarget.userId },
            deliveryOrders = orders.filter { it.deliveryBoyId == latestTarget.userId },
            isBusy = isBusy,
            onDismiss = { inspectingPartner = null },
            onApproveSeller = { onApproveSeller(latestTarget) },
            onRevokeSeller = { onRevokeSeller(latestTarget) },
            onApproveDelivery = { onApproveDelivery(latestTarget) },
            onRevokeDelivery = { onRevokeDelivery(latestTarget) }
        )
    }
}

@Composable
private fun PolicyBadgePill(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AdminDashboardKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accentColor, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PipelineStageBox(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminSettingsSheet(
    currentUserEmail: String,
    settings: MarketplaceSettings,
    openSellerMode: Boolean,
    openDeliveryMode: Boolean,
    totalProducts: Int,
    totalSellers: Int,
    totalBills: Int,
    isBusy: Boolean,
    onToggleOpenSellerMode: (Boolean) -> Unit,
    onToggleOpenDeliveryMode: (Boolean) -> Unit,
    onSavePaymentSettings: (
        codEnabled: Boolean,
        onlinePaymentEnabled: Boolean,
        codExtraFee: Double,
        codMinOrderAmount: Double,
        codMaxOrderAmount: Double,
        onlinePrepaidDiscountPercent: Int,
        merchantUpiId: String?,
        merchantUpiName: String?,
        onlinePaymentNote: String?,
        onDone: () -> Unit
    ) -> Unit,
    onOpenOfferControls: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var codEnabled by remember(settings) { mutableStateOf(settings.codEnabled) }
    var onlineEnabled by remember(settings) { mutableStateOf(settings.onlinePaymentEnabled) }
    var codFeeInput by remember(settings) {
        mutableStateOf(if (settings.codExtraFee > 0) settings.codExtraFee.toInt().toString() else "0")
    }
    var codMinInput by remember(settings) {
        mutableStateOf(settings.codMinOrderAmount.toInt().toString())
    }
    var codMaxInput by remember(settings) {
        mutableStateOf(settings.codMaxOrderAmount.toInt().toString())
    }
    var onlineDiscountInput by remember(settings) {
        mutableStateOf(settings.onlinePrepaidDiscountPercent.toString())
    }
    var merchantUpiIdInput by remember(settings) { mutableStateOf(settings.merchantUpiId.orEmpty()) }
    var merchantUpiNameInput by remember(settings) {
        mutableStateOf(settings.merchantUpiName?.takeIf { it.isNotBlank() } ?: "NB Shop")
    }
    var onlinePaymentNoteInput by remember(settings) { mutableStateOf(settings.onlinePaymentNote.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Admin Policies & Payment Controls", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            // Payment & Checkout Control Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Checkout Payment Methods", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Control Cash on Delivery (COD) & Online UPI for all buyers in real time",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Cash on Delivery (COD)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (codEnabled) "Buyers can choose Cash on Delivery" else "COD is paused at checkout",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = codEnabled,
                            onCheckedChange = { codEnabled = it; validationError = null },
                            modifier = Modifier.testTag("admin_cod_enabled_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Online Payment (UPI / Prepaid)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (onlineEnabled) "Buyers can pay via UPI App & enter UTR" else "Online UPI is paused at checkout",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = onlineEnabled,
                            onCheckedChange = { onlineEnabled = it; validationError = null },
                            modifier = Modifier.testTag("admin_online_enabled_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = codFeeInput,
                            onValueChange = { codFeeInput = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                            label = { Text("COD Fee (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_cod_fee_input")
                        )
                        OutlinedTextField(
                            value = onlineDiscountInput,
                            onValueChange = { onlineDiscountInput = it.filter { ch -> ch.isDigit() }; validationError = null },
                            label = { Text("Online Off (%)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_online_discount_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = codMinInput,
                            onValueChange = { codMinInput = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                            label = { Text("Min COD Order (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_cod_min_input")
                        )
                        OutlinedTextField(
                            value = codMaxInput,
                            onValueChange = { codMaxInput = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                            label = { Text("Max COD Order (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_cod_max_input")
                        )
                    }

                    OutlinedTextField(
                        value = merchantUpiIdInput,
                        onValueChange = { merchantUpiIdInput = it; validationError = null },
                        label = { Text("Merchant UPI ID (for Online Pay)") },
                        placeholder = { Text("e.g. nbshop@upi or 98xxxxxxxx@ybl") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_upi_id_input")
                    )

                    OutlinedTextField(
                        value = merchantUpiNameInput,
                        onValueChange = { merchantUpiNameInput = it; validationError = null },
                        label = { Text("Merchant Payee Name") },
                        placeholder = { Text("NB Shop") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_upi_name_input")
                    )

                    OutlinedTextField(
                        value = onlinePaymentNoteInput,
                        onValueChange = { onlinePaymentNoteInput = it; validationError = null },
                        label = { Text("Online Payment Instruction (Optional)") },
                        placeholder = { Text("e.g. Pay via GPay/PhonePe & enter 12-digit UTR") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_payment_note_input")
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val fee = codFeeInput.trim().ifBlank { "0" }.toDoubleOrNull()
                            val min = codMinInput.trim().ifBlank { "0" }.toDoubleOrNull()
                            val max = codMaxInput.trim().ifBlank { "50000" }.toDoubleOrNull()
                            val disc = onlineDiscountInput.trim().ifBlank { "0" }.toIntOrNull()
                            val cleanUpi = merchantUpiIdInput.trim()

                            when {
                                fee == null || fee < 0.0 || fee > 10000.0 ->
                                    validationError = "Enter a valid COD charge between ₹0 and ₹10,000."
                                min == null || min < 0.0 || min > 1000000.0 ->
                                    validationError = "Enter a valid Minimum COD amount."
                                max == null || max < min || max > 10000000.0 ->
                                    validationError = "Max COD limit must be >= Min COD limit."
                                disc == null || disc !in 0..50 ->
                                    validationError = "Online prepaid discount must be 0% to 50%."
                                cleanUpi.isNotEmpty() && (!cleanUpi.contains("@") || cleanUpi.length < 3) ->
                                    validationError = "Enter a valid UPI ID containing '@' (e.g. nbshop@upi)."
                                else -> {
                                    validationError = null
                                    onSavePaymentSettings(
                                        codEnabled,
                                        onlineEnabled,
                                        fee,
                                        min,
                                        max,
                                        disc,
                                        cleanUpi.ifBlank { null },
                                        merchantUpiNameInput.trim().ifBlank { "NB Shop" },
                                        onlinePaymentNoteInput.trim().ifBlank { null }
                                    ) {
                                        onDismiss()
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_payment_settings_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Payment Controls")
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Offers & Discounts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (settings.hasAnyActiveOffer()) {
                                "${settings.effectiveOfferTitle()} · ${settings.globalOfferPercent}% storewide"
                            } else {
                                "Customize live % OFF & badges"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Button(
                        onClick = onOpenOfferControls,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_open_offers_button")
                    ) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Customize")
                    }
                }
            }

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

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Catalog & Billing Status", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$totalProducts products live · $totalSellers approved sellers · $totalBills automatic bills generated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSeedCatalog,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add 6 Curated Starter Products")
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Admin Security", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Signed in as ${currentUserEmail.ifBlank { BOOTSTRAP_ADMIN_EMAIL }}. Admin controls are strictly separated from the public NB Shop app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out of Admin")
                    }
                }
            }
        }
    }
}
