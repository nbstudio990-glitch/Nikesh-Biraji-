package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.MarketplaceSettings
import com.example.data.model.Order
import com.example.data.model.PaymentMethod
import com.example.data.model.UiState
import com.example.data.model.detectDeviceCountry
import com.example.data.model.roundMoney
import com.example.data.model.withAppliedOffer
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CustomerSetupGateScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.components.CustomerHelplineSheet
import com.example.ui.components.OrderCelebrationInfo
import com.example.ui.components.OrderConfirmedCoinsPopup
import com.example.ui.screens.AccountScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.ui.screens.CartScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SellerDashboardScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.i18n.LanguagePreferences
import com.example.ui.i18n.LanguageSelectorSheet
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.theme.BazaarTheme
import com.example.ui.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_SHOP = "shop"
const val ROUTE_CART = "cart"
const val ROUTE_ORDERS = "orders"
const val ROUTE_ACCOUNT = "account"
const val ROUTE_SELLER_HUB = "seller_hub"
const val ROUTE_ORDER_TRACKING = "order_tracking/{orderId}"

fun orderTrackingRoute(orderId: String): String = "order_tracking/$orderId"

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BazaarTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            onAuthSuccess = { /* AuthStateFlow updates automatically */ },
            isAdminPortal = false
        )
    } else {
        key(signedInUser.uid) {
            PublicShopAndSellerApp(firebaseUser = signedInUser)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicShopAndSellerApp(firebaseUser: FirebaseUser) {
    val uid = firebaseUser.uid
    val email = firebaseUser.email.orEmpty()
    val emailVerified = firebaseUser.isEmailVerified

    val viewModel: MarketplaceViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    userRepository = UserRepository(db),
                    marketplaceRepository = MarketplaceRepository(db),
                    currentUserId = uid,
                    currentUserEmail = email,
                    isEmailVerified = emailVerified
                )
            }
        }
    )

    val appContext = LocalContext.current
    LaunchedEffect(uid) {
        val detectedCountry = detectDeviceCountry(appContext)
        viewModel.syncSignedInProfile(
            firebaseUser = firebaseUser,
            countryCode = detectedCountry?.code,
            countryName = detectedCountry?.name
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val settingsState by viewModel.marketplaceSettingsState.collectAsStateWithLifecycle()
    val activeProductsState by viewModel.activeProductsState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val buyerOrdersState by viewModel.buyerOrdersState.collectAsStateWithLifecycle()
    val buyerBillsState by viewModel.buyerBillsState.collectAsStateWithLifecycle()
    val sellerProductsState by viewModel.sellerProductsState.collectAsStateWithLifecycle()
    val sellerOrdersState by viewModel.sellerOrdersState.collectAsStateWithLifecycle()
    val sellerBillsState by viewModel.sellerBillsState.collectAsStateWithLifecycle()
    val userHelplineTicketsState by viewModel.userHelplineTicketsState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val marketplaceSettings = (settingsState as? UiState.Success)?.data ?: MarketplaceSettings()
    val openSellerMode = marketplaceSettings.openSellerMode
    val canSellNow = (userProfile?.isSellerApproved == true) || (userProfile?.isAdminUser == true)
    val cartCount = (cartState as? UiState.Success)?.data?.sumOf { it.quantity } ?: 0L
    val unreadHelplineCount = (userHelplineTicketsState as? UiState.Success)?.data?.count { it.unreadByUser } ?: 0

    var showHelplineSheet by remember { mutableStateOf(false) }
    var helplinePrefillOrder by remember { mutableStateOf<Order?>(null) }
    var appLanguage by remember(appContext) { mutableStateOf(LanguagePreferences.load(appContext)) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var orderCelebrationInfo by remember { mutableStateOf<OrderCelebrationInfo?>(null) }

    if (userProfileState is UiState.Loading || (userProfileState is UiState.Success && userProfile == null)) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = "Setting up NB Shop…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (userProfileState is UiState.Error) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Unable to sync your NB Shop profile",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = (userProfileState as UiState.Error).message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { signOutUser(credentialManager = credentialManager, scope = scope) }
                    ) {
                        Text("Sign Out")
                    }
                    Button(
                        onClick = {
                            val detectedCountry = detectDeviceCountry(context)
                            viewModel.syncSignedInProfile(
                                firebaseUser = firebaseUser,
                                countryCode = detectedCountry?.code,
                                countryName = detectedCountry?.name
                            )
                        }
                    ) {
                        Text("Retry")
                    }
                }
            }
        }
        return
    }

    if (userProfile != null && !userProfile.hasCompleteCustomerDetails) {
        CustomerSetupGateScreen(
            userProfile = userProfile,
            currentUserEmail = email,
            defaultDisplayName = firebaseUser.displayName.orEmpty(),
            snackbarHostState = snackbarHostState,
            isBusy = isBusy,
            onSaveDetails = { fullName, primaryPhone, verified, secondaryPhone, line, landmark, city, state, pin, lat, lon, label ->
                viewModel.saveCustomerContactAndAddress(
                    fullName = fullName,
                    primaryPhone = primaryPhone,
                    primaryPhoneVerified = verified,
                    secondaryPhone = secondaryPhone,
                    addressLine = line,
                    addressLandmark = landmark,
                    addressCity = city,
                    addressState = state,
                    addressPincode = pin,
                    latitude = lat,
                    longitude = lon,
                    locationLabel = label
                )
            }
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route ?: ROUTE_SHOP
    val isOrderTrackingRoute = currentRoute.startsWith("order_tracking/")
    val showMainChrome = currentRoute != ROUTE_SELLER_HUB && !isOrderTrackingRoute

    val tabs = remember {
        listOf(
            BottomTab(ROUTE_SHOP, R.string.nav_shop, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
            BottomTab(ROUTE_CART, R.string.nav_cart, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
            BottomTab(ROUTE_ORDERS, R.string.nav_orders, Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
            BottomTab(ROUTE_ACCOUNT, R.string.nav_account, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle)
        )
    }

    fun navigateToTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showStandardTopBar = showMainChrome && currentRoute != ROUTE_SHOP

    ProvideAppLanguage(language = appLanguage) {
        val strings = LocalAppStrings.current
        fun localizedTabLabel(route: String): String = when (route) {
            ROUTE_SHOP -> strings.navShop
            ROUTE_CART -> strings.navCart
            ROUTE_ORDERS -> strings.navOrders
            ROUTE_ACCOUNT -> strings.navAccount
            else -> strings.navShop
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = if (currentRoute == ROUTE_SHOP || currentRoute == ROUTE_SELLER_HUB || isOrderTrackingRoute) WindowInsets(0) else WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (showStandardTopBar) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = when (currentRoute) {
                                        ROUTE_CART -> strings.navCart
                                        ROUTE_ORDERS -> strings.navOrders
                                        ROUTE_ACCOUNT -> strings.navAccount
                                        else -> stringResource(R.string.app_name)
                                    },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            },
                        actions = {
                            IconButton(
                                onClick = {
                                    helplinePrefillOrder = null
                                    showHelplineSheet = true
                                },
                                modifier = Modifier.testTag("topbar_helpline_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadHelplineCount > 0) {
                                            Badge { Text("$unreadHelplineCount") }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SupportAgent,
                                        contentDescription = "NB Shop Helpline"
                                    )
                                }
                            }
                            // Seller Hub opens directly from the Shopping app; ZERO Admin entry points exist here
                            AssistChip(
                                onClick = { navController.navigate(ROUTE_SELLER_HUB) },
                                label = { Text(stringResource(R.string.seller_hub)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .testTag("topbar_seller_chip")
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            },
            bottomBar = {
                if (showMainChrome && !useNavRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        shadowElevation = 10.dp,
                        tonalElevation = 1.dp
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopTab(tab.route) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        if (tab.route == ROUTE_CART && cartCount > 0L) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.secondary,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text(cartCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = localizedTabLabel(tab.route),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainChrome && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(modifier = Modifier.size(12.dp))
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    if (tab.route == ROUTE_CART && cartCount > 0L) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(cartCount.toString())
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = localizedTabLabel(tab.route),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_SHOP
                    ) {
                        composable(ROUTE_SHOP) {
                            ShopScreen(
                                productsState = activeProductsState,
                                userProfile = userProfile,
                                defaultBuyerName = firebaseUser.displayName.orEmpty(),
                                marketplaceSettings = marketplaceSettings,
                                reviewsState = reviewsState,
                                canSellNow = canSellNow,
                                isBusy = isBusy,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onAddToCart = viewModel::addToCart,
                                onPlaceDirectOrder = { name, primaryPhone, secondaryPhone, address, lat, lon, product, quantity, selectedSize, paymentMethod, paymentReference, onPlaced ->
                                    viewModel.placeDirectOrder(
                                        buyerName = name,
                                        buyerPhone = primaryPhone,
                                        buyerSecondaryPhone = secondaryPhone,
                                        shippingAddress = address,
                                        latitude = lat,
                                        longitude = lon,
                                        product = product,
                                        quantity = quantity,
                                        selectedSize = selectedSize,
                                        paymentMethod = paymentMethod,
                                        paymentReference = paymentReference
                                    ) {
                                        onPlaced()
                                        val pricedProduct = product.withAppliedOffer(marketplaceSettings)
                                        val baseTotal = roundMoney(pricedProduct.price * quantity)
                                        val codFee = if (paymentMethod == PaymentMethod.COD) {
                                            roundMoney(marketplaceSettings.codExtraFee.coerceAtLeast(0.0))
                                        } else {
                                            0.0
                                        }
                                        val prepaidDiscount = if (
                                            paymentMethod == PaymentMethod.ONLINE &&
                                            marketplaceSettings.onlinePrepaidDiscountPercent > 0
                                        ) {
                                            roundMoney(baseTotal * marketplaceSettings.onlinePrepaidDiscountPercent / 100.0)
                                        } else {
                                            0.0
                                        }
                                        val finalTotal = roundMoney((baseTotal - prepaidDiscount + codFee).coerceAtLeast(1.0))
                                        orderCelebrationInfo = OrderCelebrationInfo(
                                            summaryTitle = product.title,
                                            itemCount = quantity,
                                            orderCount = 1,
                                            totalAmount = finalTotal,
                                            paymentMethodLabel = paymentMethod.shortLabel
                                        )
                                    }
                                },
                                onSeedCatalog = {
                                    val store = com.example.data.model.sanitizeStoreName(userProfile?.storeName)
                                    viewModel.seedStarterCatalog(store)
                                },
                                cartCount = cartCount,
                                helplineUnreadCount = unreadHelplineCount,
                                onOpenCart = { navigateToTopTab(ROUTE_CART) },
                                onOpenAccount = { navigateToTopTab(ROUTE_ACCOUNT) },
                                onOpenHelpline = {
                                    helplinePrefillOrder = null
                                    showHelplineSheet = true
                                },
                                onOpenSellerHub = { navController.navigate(ROUTE_SELLER_HUB) },
                                onOpenLanguage = { showLanguageSheet = true }
                            )
                        }
                        composable(ROUTE_CART) {
                            CartScreen(
                                cartState = cartState,
                                userProfile = userProfile,
                                defaultBuyerName = userProfile?.displayName ?: firebaseUser.displayName.orEmpty(),
                                marketplaceSettings = marketplaceSettings,
                                isBusy = isBusy,
                                onUpdateQuantity = viewModel::updateCartQuantity,
                                onRemoveItem = viewModel::removeFromCart,
                                onPlaceOrder = { name, primaryPhone, secondaryPhone, address, lat, lon, items, paymentMethod, paymentReference, onPlaced ->
                                    viewModel.placeOrder(
                                        buyerName = name,
                                        buyerPhone = primaryPhone,
                                        buyerSecondaryPhone = secondaryPhone,
                                        shippingAddress = address,
                                        latitude = lat,
                                        longitude = lon,
                                        cartItems = items,
                                        paymentMethod = paymentMethod,
                                        paymentReference = paymentReference
                                    ) {
                                        onPlaced()
                                        val grouped = items.groupBy { it.sellerId }
                                        val finalTotal = roundMoney(
                                            grouped.entries.mapIndexed { index, (_, sellerItems) ->
                                                val base = roundMoney(sellerItems.sumOf { it.price * it.quantity })
                                                val codFee = if (paymentMethod == PaymentMethod.COD && index == 0) {
                                                    roundMoney(marketplaceSettings.codExtraFee.coerceAtLeast(0.0))
                                                } else {
                                                    0.0
                                                }
                                                val prepaidDiscount = if (
                                                    paymentMethod == PaymentMethod.ONLINE &&
                                                    marketplaceSettings.onlinePrepaidDiscountPercent > 0
                                                ) {
                                                    roundMoney(base * marketplaceSettings.onlinePrepaidDiscountPercent / 100.0)
                                                } else {
                                                    0.0
                                                }
                                                roundMoney((base - prepaidDiscount + codFee).coerceAtLeast(1.0))
                                            }.sum()
                                        )
                                        val summaryTitle = if (items.size <= 1) {
                                            items.firstOrNull()?.title ?: "NB Shop Order"
                                        } else {
                                            "${items.first().title} + ${items.size - 1} more"
                                        }
                                        orderCelebrationInfo = OrderCelebrationInfo(
                                            summaryTitle = summaryTitle,
                                            itemCount = items.sumOf { it.quantity },
                                            orderCount = grouped.size.coerceAtLeast(1),
                                            totalAmount = finalTotal,
                                            paymentMethodLabel = paymentMethod.shortLabel
                                        )
                                    }
                                },
                                onBrowseShop = { navigateToTopTab(ROUTE_SHOP) }
                            )
                        }
                        composable(ROUTE_ORDERS) {
                            val reviewerName = userProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                                ?: "NB Shopper"
                            OrdersScreen(
                                ordersState = buyerOrdersState,
                                billsState = buyerBillsState,
                                reviewsState = reviewsState,
                                buyerDisplayName = reviewerName,
                                isBusy = isBusy,
                                onCancelOrderWithReason = { orderId, reason ->
                                    viewModel.cancelOrderWithReason(orderId, reason, "BUYER")
                                },
                                onRequestReturn = { orderId, reason, returnType ->
                                    viewModel.requestOrderReturn(orderId, reason, returnType)
                                },
                                onCancelReturn = { orderId ->
                                    viewModel.cancelOrderReturn(orderId)
                                },
                                onSubmitReview = { order, productId, productTitle, rating, comment, photos, onDone ->
                                    viewModel.submitProductReview(
                                        order = order,
                                        productId = productId,
                                        productTitle = productTitle,
                                        buyerName = reviewerName,
                                        rating = rating,
                                        comment = comment,
                                        photos = photos,
                                        onSubmitted = onDone
                                    )
                                },
                                onOpenHelplineForOrder = { order ->
                                    helplinePrefillOrder = order
                                    showHelplineSheet = true
                                },
                                onTrackOrder = { order ->
                                    navController.navigate(orderTrackingRoute(order.id))
                                }
                            )
                        }
                        composable(
                            route = ROUTE_ORDER_TRACKING,
                            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                        ) { entry ->
                            val trackedOrderId = entry.arguments?.getString("orderId").orEmpty()
                            OrderTrackingScreen(
                                orderId = trackedOrderId,
                                ordersState = buyerOrdersState,
                                billsState = buyerBillsState,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onCancelOrderWithReason = { orderId, reason ->
                                    viewModel.cancelOrderWithReason(orderId, reason, "BUYER")
                                },
                                onRequestReturn = { orderId, reason, returnType ->
                                    viewModel.requestOrderReturn(orderId, reason, returnType)
                                },
                                onCancelReturn = { orderId ->
                                    viewModel.cancelOrderReturn(orderId)
                                },
                                onOpenHelplineForOrder = { order ->
                                    helplinePrefillOrder = order
                                    showHelplineSheet = true
                                }
                            )
                        }
                        composable(ROUTE_ACCOUNT) {
                            AccountScreen(
                                userProfileState = userProfileState,
                                currentUserEmail = email,
                                defaultDisplayName = firebaseUser.displayName.orEmpty(),
                                openSellerMode = openSellerMode,
                                isBusy = isBusy,
                                helplineUnreadCount = unreadHelplineCount,
                                onOpenHelpline = {
                                    helplinePrefillOrder = null
                                    showHelplineSheet = true
                                },
                                onOpenLanguage = { showLanguageSheet = true },
                                onOpenSellerHub = { navController.navigate(ROUTE_SELLER_HUB) },
                                onSaveCustomerDetails = { name, p1, verified, p2, line, landmark, city, state, pin, lat, lon, label, onDone ->
                                    viewModel.saveCustomerContactAndAddress(
                                        fullName = name,
                                        primaryPhone = p1,
                                        primaryPhoneVerified = verified,
                                        secondaryPhone = p2,
                                        addressLine = line,
                                        addressLandmark = landmark,
                                        addressCity = city,
                                        addressState = state,
                                        addressPincode = pin,
                                        latitude = lat,
                                        longitude = lon,
                                        locationLabel = label,
                                        onSaved = onDone
                                    )
                                }
                            )
                        }
                        composable(ROUTE_SELLER_HUB) {
                            SellerDashboardScreen(
                                userProfile = userProfile,
                                openSellerMode = openSellerMode,
                                sellerProductsState = sellerProductsState,
                                sellerOrdersState = sellerOrdersState,
                                sellerBillsState = sellerBillsState,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onRequestSellerAccess = { storeName, legalName, contactPhone, businessAddress, aadhaarNumber, aadhaarFrontUrl, aadhaarBackUrl, note, sellerPhotoUrl ->
                                    viewModel.requestSellerAccess(
                                        storeName = storeName,
                                        legalName = legalName,
                                        contactPhone = contactPhone,
                                        businessAddress = businessAddress,
                                        aadhaarNumber = aadhaarNumber,
                                        aadhaarFrontUrl = aadhaarFrontUrl,
                                        aadhaarBackUrl = aadhaarBackUrl,
                                        note = note,
                                        sellerPhotoUrl = sellerPhotoUrl
                                    )
                                },
                                onUpdateSellerProfile = { storeName, bio, sellerPhotoUrl, onDone ->
                                    viewModel.updateSellerProfile(storeName, bio, sellerPhotoUrl, onDone)
                                },
                                onSaveProduct = { existingId, sellerName, sellerPhotoUrl, title, headline, brand, unitOrSize, availableSizes, condition, highlights, additionalDetails, deliveryInfo, desc, cat, price, origPrice, stock, imgKey, imgUrl, gallery, active, onDone ->
                                    viewModel.saveProduct(
                                        existingProductId = existingId,
                                        sellerName = sellerName,
                                        sellerPhotoUrl = sellerPhotoUrl,
                                        title = title,
                                        headline = headline,
                                        brand = brand,
                                        unitOrSize = unitOrSize,
                                        availableSizes = availableSizes,
                                        condition = condition,
                                        highlights = highlights,
                                        additionalDetails = additionalDetails,
                                        deliveryInfo = deliveryInfo,
                                        description = desc,
                                        category = cat,
                                        price = price,
                                        originalPrice = origPrice,
                                        stock = stock,
                                        imageKey = imgKey,
                                        imageUrl = imgUrl,
                                        galleryImages = gallery,
                                        active = active,
                                        onSaved = onDone
                                    )
                                },
                                onToggleActive = viewModel::toggleProductActive,
                                onDeleteProduct = viewModel::deleteProduct,
                                onUpdateOrderStatus = { orderId, status, note ->
                                    viewModel.updateOrderStatus(orderId, status, note)
                                },
                                onMarkBillLabelPrinted = { bill, printed ->
                                    val actorName = userProfile?.storeName?.takeIf { it.isNotBlank() }
                                        ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                                        ?: "NB Seller"
                                    viewModel.markBillLabelPrinted(bill, actorName, printed)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHelplineSheet) {
        val displayUserName = userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
            ?: "NB Shopper"
        CustomerHelplineSheet(
            ticketsState = userHelplineTicketsState,
            userName = displayUserName,
            userPhone = userProfile?.primaryPhone,
            initialOrder = helplinePrefillOrder,
            isBusy = isBusy,
            observeMessages = { ticketId ->
                viewModel.observeHelplineMessages(ticketId, asAdmin = false)
            },
            onMarkRead = { ticketId ->
                viewModel.markHelplineTicketRead(ticketId, byAdmin = false)
            },
            onCreateTicket = { subject, message, orderId, billNumber, onCreated ->
                viewModel.createHelplineTicket(
                    userName = displayUserName,
                    userPhone = userProfile?.primaryPhone,
                    orderId = orderId,
                    billNumber = billNumber,
                    subject = subject,
                    firstMessage = message,
                    onCreated = onCreated
                )
            },
            onSendReply = { ticket, message, onSent ->
                viewModel.sendHelplineMessage(
                    ticket = ticket,
                    senderName = displayUserName,
                    senderRole = "USER",
                    message = message,
                    onSent = onSent
                )
            },
            onDismiss = {
                showHelplineSheet = false
                helplinePrefillOrder = null
            }
        )
    }

    if (showLanguageSheet) {
        LanguageSelectorSheet(
            currentLanguage = appLanguage,
            onSelectLanguage = { chosen ->
                appLanguage = chosen
                LanguagePreferences.save(appContext, chosen)
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    orderCelebrationInfo?.let { info ->
        OrderConfirmedCoinsPopup(
            info = info,
            onViewOrders = {
                orderCelebrationInfo = null
                navigateToTopTab(ROUTE_ORDERS)
            },
            onContinueShopping = {
                orderCelebrationInfo = null
                navigateToTopTab(ROUTE_SHOP)
            }
        )
    }
    }
}
