package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderBill
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.AadhaarValidator
import com.example.data.model.PhoneValidator
import com.example.data.model.ProductCategory
import com.example.data.model.ProductImageKey
import com.example.data.model.ProductPhoto
import com.example.data.model.SellerStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.sanitizeStoreName
import com.example.ui.components.BillsAndLabelsSection
import com.example.ui.components.FullScreenPhotoUrlsZoomDialog
import com.example.ui.components.OrderBillAndLabelSheet
import com.example.ui.components.ProductArtwork
import com.example.ui.components.SellerAvatar
import com.example.ui.components.encodePickedImageToDataUri
import com.example.ui.components.formatCurrency
import kotlinx.coroutines.launch

private data class SellerNavSection(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerDashboardScreen(
    userProfile: UserProfile?,
    openSellerMode: Boolean,
    sellerProductsState: UiState<List<Product>>,
    sellerOrdersState: UiState<List<Order>>,
    sellerBillsState: UiState<List<OrderBill>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onRequestSellerAccess: (
        storeName: String,
        legalName: String,
        contactPhone: String,
        businessAddress: String,
        aadhaarNumber: String,
        aadhaarFrontUrl: String,
        aadhaarBackUrl: String?,
        note: String,
        sellerPhotoUrl: String?
    ) -> Unit,
    onUpdateSellerProfile: (storeName: String, bio: String, sellerPhotoUrl: String?, onDone: () -> Unit) -> Unit,
    onSaveProduct: (
        existingId: String?,
        sellerName: String,
        sellerPhotoUrl: String?,
        title: String,
        headline: String?,
        brand: String?,
        unitOrSize: String?,
        availableSizes: List<String>,
        condition: String?,
        highlights: String?,
        additionalDetails: String?,
        deliveryInfo: String?,
        description: String,
        category: ProductCategory,
        price: Double,
        originalPrice: Double?,
        stock: Long,
        imageKey: ProductImageKey,
        imageUrl: String?,
        galleryImages: List<ProductPhoto>,
        active: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, String?) -> Unit,
    onMarkBillLabelPrinted: (OrderBill, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val sellerStatus = userProfile?.parsedSellerStatus ?: SellerStatus.NONE
    // Sellers must be explicitly verified and approved by Admin before Seller Hub tools unlock.
    val isAllowed = (userProfile?.isSellerApproved == true) || (userProfile?.isAdminUser == true)
    val storeName = sanitizeStoreName(
        userProfile?.storeName?.takeIf { it.isNotBlank() }
            ?: userProfile?.displayName?.takeIf { it.isNotBlank() }?.let { "$it Store" }
            ?: "NB Selling"
    )
    val sellerPhotoUrl = userProfile?.effectivePhotoUrl

    val products = (sellerProductsState as? UiState.Success)?.data.orEmpty()
    val orders = (sellerOrdersState as? UiState.Success)?.data.orEmpty()
    val bills = (sellerBillsState as? UiState.Success)?.data.orEmpty()
    val billsByOrderId = remember(bills) { bills.associateBy { it.orderId } }
    val activeOrdersCount = orders.count { it.parsedStatus.isInPipeline || it.parsedStatus.isReturnStage }
    val unprintedBillsCount = bills.count {
        !it.labelPrinted && it.parsedStatus.isInPipeline
    }

    var selectedSection by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var inspectingBill by remember { mutableStateOf<OrderBill?>(null) }

    val sections = remember {
        listOf(
            SellerNavSection("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            SellerNavSection("Products", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
            SellerNavSection("Orders", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
            SellerNavSection("Bills", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
            SellerNavSection("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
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
            topBar = {
                SellerRoyalHeader(
                    storeName = storeName,
                    sellerPhotoUrl = sellerPhotoUrl,
                    activeAlertsCount = if (isAllowed) activeOrdersCount else 0,
                    onBack = onBack,
                    onAlertsClick = { if (isAllowed) selectedSection = 2 },
                    onAvatarClick = { if (isAllowed) showProfileSheet = true }
                )
            },
            bottomBar = {
                if (isAllowed && !useDesktopRail) {
                    AdminRoundedBottomNavBar(
                        labels = sections.map { it.title },
                        selectedIcons = sections.map { it.selectedIcon },
                        unselectedIcons = sections.map { it.unselectedIcon },
                        badges = listOf(0, 0, activeOrdersCount, unprintedBillsCount, 0),
                        selectedIndex = selectedSection,
                        onSelect = { selectedSection = it }
                    )
                }
            },
            floatingActionButton = {
                if (isAllowed && selectedSection == 1) {
                    FloatingActionButton(
                        onClick = {
                            editingProduct = null
                            showEditorSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("seller_add_product_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add product")
                    }
                }
            }
        ) { innerPadding ->
            if (!isAllowed) {
                SellerOnboardingPane(
                    userProfile = userProfile,
                    sellerStatus = sellerStatus,
                    initialPhotoUrl = sellerPhotoUrl,
                    isBusy = isBusy,
                    onSubmitRequest = onRequestSellerAccess,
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
                if (useDesktopRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets(0, 0, 0, 0),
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
                                        2 -> activeOrdersCount
                                        3 -> unprintedBillsCount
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
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedSection) {
                        0 -> SellerOverviewPane(
                            products = products,
                            orders = orders,
                            bills = bills,
                            billsByOrderId = billsByOrderId,
                            onEditProfile = { showProfileSheet = true },
                            onAddProduct = {
                                editingProduct = null
                                showEditorSheet = true
                            },
                            onOpenProducts = { selectedSection = 1 },
                            onOpenOrders = { selectedSection = 2 },
                            onOpenBills = { selectedSection = 3 },
                            onUpdateOrderStatus = onUpdateOrderStatus,
                            onOpenBillAndLabel = { bill -> inspectingBill = bill }
                        )
                        1 -> SellerProductsTab(
                            sellerProductsState = sellerProductsState,
                            onAddProduct = {
                                editingProduct = null
                                showEditorSheet = true
                            },
                            onEditProduct = { product ->
                                editingProduct = product
                                showEditorSheet = true
                            },
                            onToggleActive = onToggleActive,
                            onDeleteProduct = onDeleteProduct
                        )
                        2 -> SellerOrdersTab(
                            sellerOrdersState = sellerOrdersState,
                            billsByOrderId = billsByOrderId,
                            isBusy = isBusy,
                            onUpdateOrderStatus = onUpdateOrderStatus,
                            onMarkBillLabelPrinted = onMarkBillLabelPrinted
                        )
                        3 -> BillsAndLabelsSection(
                            billsState = sellerBillsState,
                            roleLabel = storeName,
                            isAdminView = false,
                            isBusy = isBusy,
                            onMarkLabelPrinted = onMarkBillLabelPrinted
                        )
                        4 -> SellerSettingsPane(
                            storeName = storeName,
                            storeBio = userProfile?.sellerNote,
                            sellerPhotoUrl = sellerPhotoUrl,
                            liveCount = products.count { it.active },
                            pausedCount = products.count { !it.active },
                            onEditProfile = { showProfileSheet = true },
                            onBackToShop = onBack
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        ProductEditorBottomSheet(
            initialProduct = editingProduct,
            defaultStoreName = storeName,
            isBusy = isBusy,
            onDismiss = { showEditorSheet = false },
            onSave = { title, headline, brand, unitOrSize, availableSizes, condition, highlights, additionalDetails, deliveryInfo, desc, category, price, origPrice, stock, imgKey, imgUrl, gallery, active ->
                onSaveProduct(
                    editingProduct?.id,
                    storeName,
                    sellerPhotoUrl,
                    title,
                    headline,
                    brand,
                    unitOrSize,
                    availableSizes,
                    condition,
                    highlights,
                    additionalDetails,
                    deliveryInfo,
                    desc,
                    category,
                    price,
                    origPrice,
                    stock,
                    imgKey,
                    imgUrl,
                    gallery,
                    active
                ) {
                    showEditorSheet = false
                }
            }
        )
    }

    if (showProfileSheet) {
        SellerProfileEditorSheet(
            initialStoreName = storeName,
            initialBio = userProfile?.sellerNote.orEmpty(),
            initialPhotoUrl = sellerPhotoUrl,
            isBusy = isBusy,
            onDismiss = { showProfileSheet = false },
            onSave = { updatedStoreName, updatedBio, updatedPhotoUrl ->
                onUpdateSellerProfile(updatedStoreName, updatedBio, updatedPhotoUrl) {
                    showProfileSheet = false
                }
            }
        )
    }

    inspectingBill?.let { activeBill ->
        val latestBill = billsByOrderId[activeBill.orderId] ?: activeBill
        OrderBillAndLabelSheet(
            bill = latestBill,
            showLabelPrintedControl = true,
            isBusy = isBusy,
            onMarkLabelPrinted = { printed -> onMarkBillLabelPrinted(latestBill, printed) },
            onDismiss = { inspectingBill = null }
        )
    }
}

@Composable
private fun SellerOverviewPane(
    products: List<Product>,
    orders: List<Order>,
    bills: List<OrderBill>,
    billsByOrderId: Map<String, OrderBill>,
    onEditProfile: () -> Unit,
    onAddProduct: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenBills: () -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, String?) -> Unit,
    onOpenBillAndLabel: (OrderBill) -> Unit
) {
    val nonCancelledOrders = remember(orders) { orders.filter { it.parsedStatus != OrderStatus.CANCELLED } }
    val revenue = remember(nonCancelledOrders) { nonCancelledOrders.sumOf { it.totalAmount } }
    val weeklyGrowth = remember(orders) { computeWeeklyRevenueGrowth(orders) }
    val uniqueCustomers = remember(orders) { orders.map { it.buyerId }.filter { it.isNotBlank() }.distinct().size }
    val productsSold = remember(nonCancelledOrders) {
        nonCancelledOrders.sumOf { order -> order.items.sumOf { it.quantity } }
    }
    val activeOrders = remember(orders) {
        orders.filter { it.parsedStatus.isInPipeline || it.parsedStatus.isReturnStage }
    }
    val readyLabels = remember(bills) { bills.count { !it.labelPrinted && it.parsedStatus.isInPipeline } }
    val liveProductsCount = remember(products) { products.count { it.active } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 180.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            SellerHeroStoreCard(
                revenue = revenue,
                growthPercent = weeklyGrowth,
                ordersCount = orders.size,
                customersCount = uniqueCustomers,
                onViewReports = onOpenBills,
                onOpenOrders = onOpenOrders
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SellerKpiGrid2x2(
                totalOrders = orders.size,
                activeOrders = activeOrders.size,
                totalCustomers = uniqueCustomers,
                productsSold = productsSold,
                listedProductsCount = liveProductsCount,
                revenue = revenue,
                readyLabelsCount = readyLabels,
                onOpenOrders = onOpenOrders,
                onOpenProducts = onOpenProducts,
                onOpenBills = onOpenBills
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            AdminSalesOverviewCard(orders = orders)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SellerQuickActionsRow(
                activeOrdersCount = activeOrders.size,
                onAddProduct = onAddProduct,
                onManageOrders = onOpenOrders,
                onOpenBills = onOpenBills,
                onEditStore = onEditProfile
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SellerStatusRocketBanner(
                liveProductsCount = liveProductsCount,
                pendingOrdersCount = activeOrders.size,
                onActionClick = { if (activeOrders.isNotEmpty()) onOpenOrders() else onOpenProducts() }
            )
        }

        if (activeOrders.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Orders Needing Action (${activeOrders.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(
                items = activeOrders.take(4),
                span = { GridItemSpan(maxLineSpan) },
                key = { "overview_order_${it.id}" }
            ) { order ->
                val linkedBill = order.toOrderBill(billsByOrderId[order.id])
                SellerOrderCard(
                    order = order,
                    bill = linkedBill,
                    onUpdateStatus = { status, note -> onUpdateOrderStatus(order.id, status, note) },
                    onOpenBillAndLabel = { onOpenBillAndLabel(linkedBill) }
                )
            }
        }
    }
}

@Composable
private fun SellerSettingsPane(
    storeName: String,
    storeBio: String?,
    sellerPhotoUrl: String?,
    liveCount: Int,
    pausedCount: Int,
    onEditProfile: () -> Unit,
    onBackToShop: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Store Settings", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SellerAvatar(
                            photoUrl = sellerPhotoUrl,
                            contentDescription = storeName,
                            modifier = Modifier.size(60.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(storeName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = storeBio?.takeIf { it.isNotBlank() } ?: "No store description added yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = onEditProfile,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Update My Photo & Store Bio")
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Storefront Visibility", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$liveCount products currently visible to shoppers · $pausedCount paused listings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = onBackToShop,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Return to NB Shop")
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerOnboardingPane(
    userProfile: UserProfile?,
    sellerStatus: SellerStatus,
    initialPhotoUrl: String?,
    isBusy: Boolean,
    onSubmitRequest: (
        storeName: String,
        legalName: String,
        contactPhone: String,
        businessAddress: String,
        aadhaarNumber: String,
        aadhaarFrontUrl: String,
        aadhaarBackUrl: String?,
        note: String,
        sellerPhotoUrl: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var storeNameInput by remember(userProfile?.userId) { mutableStateOf(userProfile?.storeName.orEmpty()) }
    var legalNameInput by remember(userProfile?.userId) {
        mutableStateOf(userProfile?.sellerLegalName?.ifBlank { userProfile.displayName } ?: userProfile?.displayName.orEmpty())
    }
    var contactPhoneInput by remember(userProfile?.userId) {
        mutableStateOf(userProfile?.sellerContactPhone?.ifBlank { userProfile.primaryPhone.orEmpty() } ?: userProfile?.primaryPhone.orEmpty())
    }
    var businessAddressInput by remember(userProfile?.userId) {
        mutableStateOf(userProfile?.sellerBusinessAddress?.ifBlank { userProfile.formattedAddress } ?: userProfile?.formattedAddress.orEmpty())
    }
    var aadhaarNumberInput by remember(userProfile?.userId) { mutableStateOf(userProfile?.sellerAadhaarNumber.orEmpty()) }
    var noteInput by remember(userProfile?.userId) { mutableStateOf(userProfile?.sellerNote.orEmpty()) }
    var photoUrl by remember(userProfile?.userId) { mutableStateOf(initialPhotoUrl) }
    var aadhaarFrontUrl by remember(userProfile?.userId) { mutableStateOf(userProfile?.sellerAadhaarFrontUrl) }
    var aadhaarBackUrl by remember(userProfile?.userId) { mutableStateOf(userProfile?.sellerAadhaarBackUrl) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var processingLabel by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var zoomPreviewPage by remember { mutableStateOf<Int?>(null) }

    val onboardingPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                processingLabel = "Optimizing store photo…"
                validationError = null
                val encoded = encodePickedImageToDataUri(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 280,
                    maxChars = 90_000
                )
                isProcessingPhoto = false
                processingLabel = null
                encoded.onSuccess { dataUri ->
                    photoUrl = dataUri
                }.onFailure { err ->
                    validationError = err.localizedMessage ?: "Unable to load selected photo."
                }
            }
        }
    }

    val aadhaarFrontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                processingLabel = "Processing Aadhaar front photo…"
                validationError = null
                val encoded = encodePickedImageToDataUri(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 560,
                    maxChars = 95_000
                )
                isProcessingPhoto = false
                processingLabel = null
                encoded.onSuccess { dataUri ->
                    aadhaarFrontUrl = dataUri
                }.onFailure { err ->
                    validationError = err.localizedMessage ?: "Unable to load Aadhaar front photo."
                }
            }
        }
    }

    val aadhaarBackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                processingLabel = "Processing Aadhaar back photo…"
                validationError = null
                val encoded = encodePickedImageToDataUri(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 560,
                    maxChars = 95_000
                )
                isProcessingPhoto = false
                processingLabel = null
                encoded.onSuccess { dataUri ->
                    aadhaarBackUrl = dataUri
                }.onFailure { err ->
                    validationError = err.localizedMessage ?: "Unable to load Aadhaar back photo."
                }
            }
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (sellerStatus == SellerStatus.PENDING) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = "Verification pending",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(34.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Admin Verification In Progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Your seller KYC & Aadhaar documents have been submitted to Admin. You can start selling as soon as Admin approves your account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.2f))

                    Text(
                        text = "Store: ${userProfile?.storeName.orEmpty().ifBlank { "Pending" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    if (!userProfile?.sellerLegalName.isNullOrBlank()) {
                        Text(
                            text = "Owner Name: ${userProfile?.sellerLegalName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (!userProfile?.sellerContactPhone.isNullOrBlank()) {
                        Text(
                            text = "Contact Mobile: ${userProfile?.sellerContactPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (!userProfile?.sellerAadhaarNumber.isNullOrBlank()) {
                        Text(
                            text = "Aadhaar: ${userProfile?.maskedSellerAadhaar}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (!userProfile?.sellerAadhaarFrontUrl.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Aadhaar attached",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (!userProfile?.sellerAadhaarBackUrl.isNullOrBlank()) {
                                    "Aadhaar Front & Back photos attached"
                                } else {
                                    "Aadhaar Front photo attached"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        } else {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Seller Verification (KYC)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (sellerStatus == SellerStatus.REJECTED) {
                            "Your previous seller request was not approved. Please verify your details and upload clear Aadhaar card photos to reapply for Admin approval."
                        } else {
                            "To sell on NB Shop, Admin must verify and accept your account first. Submit your complete seller details and Aadhaar card photo below."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Privacy assurance banner
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Privacy protected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Your Aadhaar number and photos are strictly private — visible only to you and the NB Shop Admin for verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SellerAvatar(
                            photoUrl = photoUrl,
                            contentDescription = "Your store photo",
                            modifier = Modifier.size(64.dp)
                        )
                        FilledTonalButton(
                            onClick = {
                                onboardingPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto && !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_pick_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (photoUrl.isNullOrBlank()) "Store Photo" else "Change Photo")
                        }
                    }

                    OutlinedTextField(
                        value = storeNameInput,
                        onValueChange = { storeNameInput = it; validationError = null },
                        label = { Text("Store / Shop Name *") },
                        placeholder = { Text("e.g., Craft Studio India") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_store_name_input")
                    )

                    OutlinedTextField(
                        value = legalNameInput,
                        onValueChange = { legalNameInput = it; validationError = null },
                        label = { Text("Owner Full Name (As on Aadhaar) *") },
                        placeholder = { Text("Full legal name matching Aadhaar card") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_legal_name_input")
                    )

                    OutlinedTextField(
                        value = contactPhoneInput,
                        onValueChange = { contactPhoneInput = it.take(20); validationError = null },
                        label = { Text("Real Mobile Number *") },
                        placeholder = { Text("10-digit active mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_contact_phone_input")
                    )

                    OutlinedTextField(
                        value = businessAddressInput,
                        onValueChange = { businessAddressInput = it.take(240); validationError = null },
                        label = { Text("Full Shop / Business Address *") },
                        placeholder = { Text("House/Shop No, Street, City, State, PIN") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_business_address_input")
                    )

                    OutlinedTextField(
                        value = aadhaarNumberInput,
                        onValueChange = {
                            aadhaarNumberInput = AadhaarValidator.normalizeDigits(it)
                            validationError = null
                        },
                        label = { Text("12-Digit Aadhaar Number *") },
                        placeholder = { Text("XXXX XXXX XXXX") },
                        supportingText = { Text("${aadhaarNumberInput.length}/12 digits") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_aadhaar_number_input")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Aadhaar Card Photos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AadhaarPhotoUploadTile(
                            label = "Front Side *",
                            photoUrl = aadhaarFrontUrl,
                            enabled = !isProcessingPhoto && !isBusy,
                            testTag = "pick_aadhaar_front_button",
                            onPickClick = {
                                aadhaarFrontLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPreviewClick = { zoomPreviewPage = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        AadhaarPhotoUploadTile(
                            label = "Back Side (Optional)",
                            photoUrl = aadhaarBackUrl,
                            enabled = !isProcessingPhoto && !isBusy,
                            testTag = "pick_aadhaar_back_button",
                            onPickClick = {
                                aadhaarBackLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPreviewClick = {
                                zoomPreviewPage = if (!aadhaarFrontUrl.isNullOrBlank()) 1 else 0
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (processingLabel != null) {
                        Text(
                            text = processingLabel.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(300) },
                        label = { Text("Products you will sell (Optional)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_note_input")
                    )

                    if (validationError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanStore = storeNameInput.trim()
                            val cleanLegal = legalNameInput.trim()
                            val cleanPhone = contactPhoneInput.trim()
                            val cleanAddr = businessAddressInput.trim()
                            val cleanAadhaar = AadhaarValidator.normalizeDigits(aadhaarNumberInput)
                            val phoneErr = PhoneValidator.validatePersonalMobile(cleanPhone, "Seller mobile number")
                                .exceptionOrNull()?.message
                            val aadhaarErr = AadhaarValidator.validate(cleanAadhaar)
                            when {
                                cleanStore.length < 2 -> validationError = "Store name must be at least 2 characters."
                                cleanLegal.length < 2 -> validationError = "Please enter the owner's full name as on Aadhaar."
                                phoneErr != null -> validationError = phoneErr
                                cleanAddr.length < 5 -> validationError = "Please enter your complete shop/business address."
                                aadhaarErr != null -> validationError = aadhaarErr
                                aadhaarFrontUrl.isNullOrBlank() -> validationError = "Please upload a clear photo of the Aadhaar card front side."
                                else -> onSubmitRequest(
                                    cleanStore,
                                    cleanLegal,
                                    cleanPhone,
                                    cleanAddr,
                                    cleanAadhaar,
                                    aadhaarFrontUrl.orEmpty(),
                                    aadhaarBackUrl,
                                    noteInput.trim(),
                                    photoUrl
                                )
                            }
                        },
                        enabled = !isBusy && !isProcessingPhoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_seller_request_button")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isBusy) "Submitting…" else "Submit for Admin Verification")
                    }
                }
            }
        }
    }

    zoomPreviewPage?.let { page ->
        val urls = buildList {
            aadhaarFrontUrl?.takeIf { it.isNotBlank() }?.let { add("Aadhaar Front" to it) }
            aadhaarBackUrl?.takeIf { it.isNotBlank() }?.let { add("Aadhaar Back" to it) }
        }
        if (urls.isNotEmpty()) {
            FullScreenPhotoUrlsZoomDialog(
                title = "Uploaded Aadhaar Card",
                photoUrls = urls.map { it.second },
                labels = urls.map { it.first },
                initialPage = page.coerceIn(0, urls.lastIndex),
                onDismiss = { zoomPreviewPage = null }
            )
        }
    }
}

@Composable
private fun AadhaarPhotoUploadTile(
    label: String,
    photoUrl: String?,
    enabled: Boolean,
    testTag: String,
    onPickClick: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!photoUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPreviewClick),
                    contentAlignment = Alignment.Center
                ) {
                    ProductArtwork(
                        imageKey = ProductImageKey.URL.key,
                        imageUrl = photoUrl,
                        contentDescription = label,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom $label",
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(16.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Uploaded",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Uploaded",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = "No photo selected for $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            FilledTonalButton(
                onClick = onPickClick,
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text(if (photoUrl.isNullOrBlank()) "Upload Photo" else "Change", maxLines = 1)
            }
        }
    }
}

@Composable
private fun SellerStatTile(label: String, value: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}
