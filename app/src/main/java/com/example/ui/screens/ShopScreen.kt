package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MarketplaceSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.resolveOfferPricing
import com.example.data.model.withAppliedOffer
import com.example.ui.components.FullScreenProductImageZoomDialog
import com.example.ui.components.OrderCheckoutSheet
import com.example.ui.components.ProductDetailSheet
import com.example.ui.components.drawableForImageKey
import com.example.ui.components.shareProductWithPhoto
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BazaarLavenderTop
import com.example.ui.theme.BazaarMagenta
import com.example.ui.theme.BazaarRoyalPurple
import kotlinx.coroutines.launch

@Composable
fun ShopScreen(
    productsState: UiState<List<Product>>,
    userProfile: UserProfile?,
    defaultBuyerName: String,
    marketplaceSettings: MarketplaceSettings = MarketplaceSettings(),
    reviewsState: UiState<List<ProductReview>> = UiState.Success(emptyList()),
    canSellNow: Boolean,
    isBusy: Boolean,
    searchQuery: String,
    selectedCategory: String?,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onAddToCart: (Product, Long, String?) -> Unit,
    onPlaceDirectOrder: (
        name: String,
        primaryPhone: String,
        secondaryPhone: String,
        shippingAddress: String,
        latitude: Double?,
        longitude: Double?,
        product: Product,
        quantity: Long,
        selectedSize: String?,
        paymentMethod: PaymentMethod,
        paymentReference: String?,
        onPlaced: () -> Unit
    ) -> Unit,
    onSeedCatalog: () -> Unit,
    cartCount: Long = 0L,
    helplineUnreadCount: Int = 0,
    onOpenCart: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenHelpline: () -> Unit = {},
    onOpenSellerHub: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("nb_shop_prefs", Context.MODE_PRIVATE)
    }
    val wishlistKey = remember(userProfile?.userId) {
        "wishlist_${userProfile?.userId ?: "guest"}"
    }

    var wishlistIds by remember(wishlistKey) {
        mutableStateOf(prefs.getStringSet(wishlistKey, emptySet())?.toSet().orEmpty())
    }
    fun toggleWishlist(productId: String) {
        val next = wishlistIds.toMutableSet()
        if (!next.add(productId)) next.remove(productId)
        wishlistIds = next
        prefs.edit().putStringSet(wishlistKey, next).apply()
    }

    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var zoomProduct by remember { mutableStateOf<Product?>(null) }
    var directOrderProduct by remember { mutableStateOf<Product?>(null) }
    var directOrderQty by remember { mutableLongStateOf(1L) }
    var directOrderSelectedSize by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf(ShopSortOption.FEATURED) }
    var selectedMoodId by remember { mutableStateOf("for_you") }
    var inStockOnly by remember { mutableStateOf(false) }
    var showWishlistSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) onSearchChange(spoken)
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search NB Shop")
        }
        runCatching { voiceSearchLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, "Voice search unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    val moods = remember(strings) {
        listOf(
            ShopFeaturedMood("for_you", strings.moodForYou, R.drawable.img_cat_for_you_bag_1797645473660, "All", ShopSortOption.FEATURED),
            ShopFeaturedMood("electronics", strings.moodTech, R.drawable.img_cat_electronics_1797493913038, "Electronics"),
            ShopFeaturedMood("fashion", strings.moodFashion, R.drawable.img_cat_fashion_1797493910511, "Fashion"),
            ShopFeaturedMood("home", strings.moodHome, R.drawable.img_cat_home_1797493913030, "Home"),
            ShopFeaturedMood("trend", strings.moodTrend, R.drawable.img_cat_trend_flame_1797645472796, "All", ShopSortOption.TOP_RATED)
        )
    }
    val categoryTiles = remember(strings) {
        listOf(
            ShopCategoryTile("All", strings.catAll, R.drawable.img_hero_banner_1797493910924),
            ShopCategoryTile("Groceries", strings.catGroceries, R.drawable.img_cat_groceries_fresh_1797645473866),
            ShopCategoryTile("Beauty", strings.catBeauty, R.drawable.img_cat_beauty_care_1797645473673),
            ShopCategoryTile("Sports", strings.catSports, R.drawable.img_cat_sports_gear_1797645474425),
            ShopCategoryTile("Electronics", strings.catElectronics, R.drawable.img_cat_electronics_1797493913038),
            ShopCategoryTile("Fashion", strings.catFashion, R.drawable.img_cat_fashion_1797493910511),
            ShopCategoryTile("Home", strings.catHome, R.drawable.img_cat_home_1797493913030),
            ShopCategoryTile("Books", strings.catBooks, R.drawable.img_cat_for_you_bag_1797645473660)
        )
    }

    val allReviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val reviewsByProductId = remember(allReviews) { allReviews.groupBy { it.productId } }
    val allLiveProducts = (productsState as? UiState.Success)?.data.orEmpty()
    val activeFilterCount = listOf(
        selectedSort != ShopSortOption.FEATURED,
        inStockOnly,
        !selectedCategory.isNullOrBlank() && !selectedCategory.equals("All", ignoreCase = true)
    ).count { it }

    val topTint = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        BazaarLavenderTop
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                topTint,
                                topTint.copy(alpha = 0.42f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .statusBarsPadding()
            ) {
                ShopLavenderHeader(
                    userProfile = userProfile,
                    defaultBuyerName = defaultBuyerName,
                    wishlistCount = wishlistIds.size,
                    cartCount = cartCount,
                    helplineUnreadCount = helplineUnreadCount,
                    onOpenAccount = onOpenAccount,
                    onOpenSellerHub = onOpenSellerHub,
                    onOpenLanguage = onOpenLanguage,
                    onOpenWishlist = { showWishlistSheet = true },
                    onOpenCart = onOpenCart,
                    onOpenHelpline = onOpenHelpline
                )
                Spacer(modifier = Modifier.height(2.dp))
                ShopPillSearchBar(
                    query = searchQuery,
                    activeFilterCount = activeFilterCount,
                    onQueryChange = onSearchChange,
                    onVoiceSearch = ::launchVoiceSearch,
                    onOpenFilters = { showFilterSheet = true }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ShopDeliveryLocationBanner(
                    userProfile = userProfile,
                    onClick = onOpenAccount
                )
                val maxOfferPct = remember(marketplaceSettings, allLiveProducts) {
                    marketplaceSettings.maxActiveOfferPercent(allLiveProducts)
                }
                if (marketplaceSettings.hasAnyActiveOffer() && maxOfferPct > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ShopLiveOfferBanner(
                        settings = marketplaceSettings,
                        maxPercent = maxOfferPct,
                        onClick = {
                            selectedSort = ShopSortOption.TOP_SAVINGS
                            selectedMoodId = "for_you"
                        }
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShopFeaturedMoodStrip(
                    moods = moods,
                    selectedMoodId = selectedMoodId,
                    onSelectMood = { mood ->
                        selectedMoodId = mood.id
                        mood.filterCategory?.let(onSelectCategory)
                        mood.sortMode?.let { selectedSort = it }
                    }
                )
                ShopQuickCategoryRow(
                    tiles = categoryTiles,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { cat ->
                        onSelectCategory(cat)
                        selectedMoodId = moods.firstOrNull {
                            it.filterCategory.equals(cat, ignoreCase = true)
                        }?.id ?: "for_you"
                    }
                )
            }
        }

        when (productsState) {
            is UiState.Loading -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BazaarRoyalPurple)
                    }
                }
            }

            is UiState.Error -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = productsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val filtered = productsState.data.filter { product ->
                    val matchesCategory = selectedCategory.isNullOrBlank() ||
                        selectedCategory.equals("All", ignoreCase = true) ||
                        product.category.equals(selectedCategory, ignoreCase = true)
                    val q = searchQuery.trim()
                    val matchesSearch = q.isEmpty() ||
                        product.id.contains(q, ignoreCase = true) ||
                        product.title.contains(q, ignoreCase = true) ||
                        product.sellerName.contains(q, ignoreCase = true) ||
                        product.category.contains(q, ignoreCase = true) ||
                        (product.brand?.contains(q, ignoreCase = true) == true) ||
                        product.description.contains(q, ignoreCase = true)
                    val matchesStock = !inStockOnly || product.stock > 0L
                    matchesCategory && matchesSearch && matchesStock
                }

                val sortedProducts = when (selectedSort) {
                    ShopSortOption.FEATURED -> filtered
                    ShopSortOption.TOP_SAVINGS -> filtered.sortedByDescending { it.resolveOfferPricing(marketplaceSettings).discountPercent }
                    ShopSortOption.PRICE_LOW -> filtered.sortedBy { it.resolveOfferPricing(marketplaceSettings).effectivePrice }
                    ShopSortOption.PRICE_HIGH -> filtered.sortedByDescending { it.resolveOfferPricing(marketplaceSettings).effectivePrice }
                    ShopSortOption.TOP_RATED -> filtered.sortedByDescending { it.rating }
                }

                if (searchQuery.isNotBlank() || activeFilterCount > 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = "${sortedProducts.size} ${strings.foundSuffix}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarMagenta,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = selectedSort.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    onSearchChange("")
                                    onSelectCategory("All")
                                    selectedSort = ShopSortOption.FEATURED
                                    selectedMoodId = "for_you"
                                    inStockOnly = false
                                }
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.clearLabel)
                            }
                        }
                    }
                }

                if (sortedProducts.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = BazaarRoyalPurple,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (productsState.data.isEmpty()) "Storefront Ready" else strings.noProductsFound,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (productsState.data.isEmpty()) {
                                        "Approved seller items will show up here live."
                                    } else {
                                        strings.noProductsHint
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (productsState.data.isEmpty() && canSellNow) {
                                    Button(
                                        onClick = onSeedCatalog,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("seed_catalog_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Stock 6 Curated Products")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(sortedProducts, key = { _, product -> product.id }) { index, product ->
                        val pReviews = reviewsByProductId[product.id].orEmpty()
                        val effectiveRating = if (pReviews.isNotEmpty()) {
                            pReviews.map { it.rating.toDouble() }.average()
                        } else {
                            product.rating
                        }
                        val resolvedProduct = product.copy(
                            rating = effectiveRating,
                            reviewCount = if (pReviews.isNotEmpty()) pReviews.size.toLong() else product.reviewCount
                        )
                        val offeredProduct = resolvedProduct.withAppliedOffer(marketplaceSettings)
                        val startPad = if (index % 2 == 0) 10.dp else 0.dp
                        val endPad = if (index % 2 == 1) 10.dp else 0.dp
                        Box(modifier = Modifier.padding(start = startPad, end = endPad)) {
                            ShopMarketplaceProductCard(
                                product = resolvedProduct,
                                marketplaceSettings = marketplaceSettings,
                                isWishlisted = product.id in wishlistIds,
                                onClick = { selectedProduct = resolvedProduct },
                                onToggleWishlist = { toggleWishlist(product.id) },
                                onQuickZoom = { zoomProduct = offeredProduct },
                                onQuickShare = {
                                    scope.launch {
                                        shareProductWithPhoto(
                                            context = context,
                                            product = offeredProduct,
                                            fallbackDrawableRes = drawableForImageKey(offeredProduct.imageKey),
                                            preferWhatsApp = false
                                        )
                                    }
                                },
                                onQuickAdd = {
                                    if (product.availableSizes.size > 1) {
                                        selectedProduct = product
                                    } else {
                                        onAddToCart(product, 1L, product.availableSizes.firstOrNull())
                                    }
                                },
                                onQuickOrder = {
                                    if (product.availableSizes.size > 1) {
                                        selectedProduct = product
                                    } else {
                                        directOrderProduct = product
                                        directOrderQty = 1L
                                        directOrderSelectedSize = product.availableSizes.firstOrNull()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWishlistSheet) {
        ShopWishlistSheet(
            wishlistedProducts = allLiveProducts.filter { it.id in wishlistIds }.map { it.withAppliedOffer(marketplaceSettings) },
            onSelectProduct = { selected ->
                val base = allLiveProducts.firstOrNull { it.id == selected.id } ?: selected
                selectedProduct = base
            },
            onRemoveFromWishlist = { toggleWishlist(it.id) },
            onAddToCart = { selected ->
                val base = allLiveProducts.firstOrNull { it.id == selected.id } ?: selected
                if (base.availableSizes.size > 1) {
                    showWishlistSheet = false
                    selectedProduct = base
                } else {
                    onAddToCart(base, 1L, base.availableSizes.firstOrNull())
                }
            },
            onDismiss = { showWishlistSheet = false }
        )
    }

    if (showFilterSheet) {
        ShopFilterSortSheet(
            selectedSort = selectedSort,
            selectedCategory = selectedCategory,
            inStockOnly = inStockOnly,
            onSelectSort = { selectedSort = it },
            onSelectCategory = onSelectCategory,
            onToggleInStockOnly = { inStockOnly = it },
            onReset = {
                selectedSort = ShopSortOption.FEATURED
                onSelectCategory("All")
                selectedMoodId = "for_you"
                inStockOnly = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    selectedProduct?.let { baseProduct ->
        val displayProduct = baseProduct.withAppliedOffer(marketplaceSettings)
        val isOfferBoosted = baseProduct.resolveOfferPricing(marketplaceSettings).adminOfferPercent > 0
        ProductDetailSheet(
            product = displayProduct,
            reviews = reviewsByProductId[baseProduct.id].orEmpty(),
            offerBadgeLabel = if (isOfferBoosted) marketplaceSettings.effectiveOfferTitle() else null,
            onDismiss = { selectedProduct = null },
            onAddToCart = { qty, size -> onAddToCart(baseProduct, qty, size) },
            onOrderNow = { qty, size ->
                directOrderProduct = baseProduct
                directOrderQty = qty
                directOrderSelectedSize = size
            }
        )
    }

    zoomProduct?.let { product ->
        FullScreenProductImageZoomDialog(
            product = product,
            initialPage = 0,
            onDismiss = { zoomProduct = null }
        )
    }

    directOrderProduct?.let { baseProduct ->
        OrderCheckoutSheet(
            title = "Order Product",
            userProfile = userProfile,
            defaultBuyerName = defaultBuyerName,
            marketplaceSettings = marketplaceSettings,
            directProduct = baseProduct.withAppliedOffer(marketplaceSettings),
            initialQuantity = directOrderQty,
            selectedSize = directOrderSelectedSize,
            isBusy = isBusy,
            onDismiss = {
                directOrderProduct = null
                directOrderSelectedSize = null
            },
            onConfirmOrder = { name, primaryPhone, secondaryPhone, address, lat, lon, qty, paymentMethod, paymentReference ->
                onPlaceDirectOrder(
                    name,
                    primaryPhone,
                    secondaryPhone,
                    address,
                    lat,
                    lon,
                    baseProduct,
                    qty,
                    directOrderSelectedSize,
                    paymentMethod,
                    paymentReference
                ) {
                    directOrderProduct = null
                    directOrderSelectedSize = null
                }
            }
        )
    }
}
