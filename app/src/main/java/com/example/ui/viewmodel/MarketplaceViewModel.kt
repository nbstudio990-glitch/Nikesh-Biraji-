package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.CartItem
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
import com.example.data.model.ProductCategory
import com.example.data.model.ProductImageKey
import com.example.data.model.ProductPhoto
import com.example.data.model.ProductReview
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.mergeBillsWithOrders
import com.example.data.model.withAppliedOffer
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceViewModel(
    private val userRepository: UserRepository,
    private val marketplaceRepository: MarketplaceRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean,
    private val includeDeliveryStreams: Boolean = false
) : ViewModel() {

    val isBootstrapAdmin: Boolean =
        isEmailVerified && currentUserEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>("All")
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        userRepository.observeUserProfile(currentUserId)
            .toUiState("observeUserProfile", "Unable to load profile")

    val marketplaceSettingsState: StateFlow<UiState<MarketplaceSettings>> =
        userRepository.observeMarketplaceSettings()
            .toUiState("observeMarketplaceSettings", "Unable to load marketplace settings")

    val activeProductsState: StateFlow<UiState<List<Product>>> =
        marketplaceRepository.observeActiveProducts()
            .toUiState("observeActiveProducts", "Unable to load storefront products")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        marketplaceRepository.observeCart(currentUserId)
            .toUiState("observeCart", "Unable to load cart")

    val buyerOrdersState: StateFlow<UiState<List<Order>>> =
        marketplaceRepository.observeBuyerOrders(currentUserId)
            .toUiState("observeBuyerOrders", "Unable to load your orders")

    val sellerProductsState: StateFlow<UiState<List<Product>>> =
        marketplaceRepository.observeSellerProducts(currentUserId)
            .toUiState("observeSellerProducts", "Unable to load your seller products")

    val sellerOrdersState: StateFlow<UiState<List<Order>>> =
        marketplaceRepository.observeSellerOrders(currentUserId)
            .toUiState("observeSellerOrders", "Unable to load store orders")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isBootstrapAdmin) {
            userRepository.observeAllUsers()
                .toUiState("observeAllUsers", "Unable to load registered users")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminProductsState: StateFlow<UiState<List<Product>>> =
        if (isBootstrapAdmin) {
            marketplaceRepository.observeAllProductsForAdmin()
                .toUiState("observeAllProductsForAdmin", "Unable to load all products")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        if (isBootstrapAdmin) {
            marketplaceRepository.observeAllOrdersForAdmin()
                .toUiState("observeAllOrdersForAdmin", "Unable to load all orders")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val buyerBillsState: StateFlow<UiState<List<OrderBill>>> =
        combine(
            marketplaceRepository.observeBuyerBills(currentUserId).catch { emit(emptyList()) },
            marketplaceRepository.observeBuyerOrders(currentUserId)
        ) { bills, orders ->
            mergeBillsWithOrders(bills, orders)
        }.toUiState("observeBuyerBills", "Unable to load order bills")

    val sellerBillsState: StateFlow<UiState<List<OrderBill>>> =
        combine(
            marketplaceRepository.observeSellerBills(currentUserId).catch { emit(emptyList()) },
            marketplaceRepository.observeSellerOrders(currentUserId)
        ) { bills, orders ->
            mergeBillsWithOrders(bills, orders)
        }.toUiState("observeSellerBills", "Unable to load seller bills")

    val adminBillsState: StateFlow<UiState<List<OrderBill>>> =
        if (isBootstrapAdmin) {
            combine(
                marketplaceRepository.observeAllBillsForAdmin().catch { emit(emptyList()) },
                marketplaceRepository.observeAllOrdersForAdmin()
            ) { bills, orders ->
                mergeBillsWithOrders(bills, orders)
            }.toUiState("observeAllBillsForAdmin", "Unable to load generated bills")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val userHelplineTicketsState: StateFlow<UiState<List<HelplineTicket>>> =
        marketplaceRepository.observeUserHelplineTickets(currentUserId)
            .toUiState("observeUserHelplineTickets", "Unable to load helpline messages")

    val adminHelplineTicketsState: StateFlow<UiState<List<HelplineTicket>>> =
        if (isBootstrapAdmin) {
            marketplaceRepository.observeAllHelplineTicketsForAdmin()
                .toUiState("observeAllHelplineTicketsForAdmin", "Unable to load helpline inbox")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val reviewsState: StateFlow<UiState<List<ProductReview>>> =
        marketplaceRepository.observeAllReviews()
            .toUiState("observeAllReviews", "Unable to load product reviews")

    fun observeHelplineMessages(ticketId: String, asAdmin: Boolean): Flow<UiState<List<HelplineMessage>>> =
        marketplaceRepository.observeHelplineMessages(ticketId = ticketId, asAdmin = asAdmin)
            .map<List<HelplineMessage>, UiState<List<HelplineMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Unable to load messages"))
            }

    private val deliveryAuthorizedFlow: Flow<Boolean> =
        combine(userProfileState, marketplaceSettingsState) { profileState, settingsState ->
            val profile = (profileState as? UiState.Success)?.data
            val settings = (settingsState as? UiState.Success)?.data
            val approved = profile?.isDeliveryApproved == true
            val openDelivery = settings?.openDeliveryMode == true
            includeDeliveryStreams && (approved || openDelivery || isBootstrapAdmin)
        }

    val availableDeliveryOrdersState: StateFlow<UiState<List<Order>>> =
        deliveryAuthorizedFlow
            .flatMapLatest { authorized ->
                if (authorized) {
                    marketplaceRepository.observeAvailableDeliveryOrders()
                } else {
                    flowOf(emptyList())
                }
            }
            .toUiState("observeAvailableDeliveryOrders", "Unable to load delivery pickups")

    val myDeliveryOrdersState: StateFlow<UiState<List<Order>>> =
        deliveryAuthorizedFlow
            .flatMapLatest { authorized ->
                if (authorized) {
                    marketplaceRepository.observeMyDeliveryOrders(currentUserId)
                } else {
                    flowOf(emptyList())
                }
            }
            .toUiState("observeMyDeliveryOrders", "Unable to load your deliveries")

    fun syncSignedInProfile(
        firebaseUser: FirebaseUser,
        countryCode: String? = null,
        countryName: String? = null
    ) {
        viewModelScope.launch {
            userRepository.ensureUserProfile(
                firebaseUser = firebaseUser,
                countryCode = countryCode,
                countryName = countryName
            ).onSuccess {
                marketplaceRepository.migrateLegacySellerNamesOnProducts()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Profile sync issue")
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun addToCart(product: Product, quantity: Long = 1L, selectedSize: String? = null) {
        if (product.stock <= 0L) {
            _snackbarEvents.tryEmit("This product is currently out of stock.")
            return
        }
        val currentSettings = (marketplaceSettingsState.value as? UiState.Success)?.data ?: MarketplaceSettings()
        val pricedProduct = product.withAppliedOffer(currentSettings)
        viewModelScope.launch {
            marketplaceRepository.addToCart(currentUserId, pricedProduct, quantity, selectedSize)
                .onSuccess {
                    val sizeSuffix = selectedSize?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    _snackbarEvents.tryEmit("Added ${pricedProduct.title}$sizeSuffix to cart")
                }
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not add item to cart")
                }
        }
    }

    fun updateCartQuantity(productId: String, newQuantity: Long) {
        viewModelScope.launch {
            marketplaceRepository.updateCartQuantity(currentUserId, productId, newQuantity)
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update quantity")
                }
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            marketplaceRepository.removeFromCart(currentUserId, productId)
                .onSuccess { _snackbarEvents.tryEmit("Removed item from cart") }
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not remove item")
                }
        }
    }

    fun saveCustomerContactAndAddress(
        fullName: String,
        primaryPhone: String,
        primaryPhoneVerified: Boolean,
        secondaryPhone: String,
        addressLine: String,
        addressLandmark: String,
        addressCity: String,
        addressState: String,
        addressPincode: String,
        latitude: Double? = null,
        longitude: Double? = null,
        locationLabel: String? = null,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.saveCustomerContactAndAddress(
                userId = currentUserId,
                fullName = fullName,
                primaryPhone = primaryPhone,
                primaryPhoneVerified = primaryPhoneVerified,
                secondaryPhone = secondaryPhone,
                addressLine = addressLine,
                addressLandmark = addressLandmark,
                addressCity = addressCity,
                addressState = addressState,
                addressPincode = addressPincode,
                latitude = latitude,
                longitude = longitude,
                locationLabel = locationLabel
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Mobile & delivery address saved!")
                onSaved()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not save delivery details")
            }
        }
    }

    fun placeOrder(
        buyerName: String,
        buyerPhone: String,
        buyerSecondaryPhone: String? = null,
        shippingAddress: String,
        latitude: Double? = null,
        longitude: Double? = null,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod = PaymentMethod.COD,
        paymentReference: String? = null,
        onPlaced: () -> Unit
    ) {
        val currentSettings = (marketplaceSettingsState.value as? UiState.Success)?.data ?: MarketplaceSettings()
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.placeOrdersFromCart(
                userId = currentUserId,
                buyerName = buyerName,
                buyerPhone = buyerPhone,
                buyerSecondaryPhone = buyerSecondaryPhone,
                shippingAddress = shippingAddress,
                latitude = latitude,
                longitude = longitude,
                cartItems = cartItems,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                settings = currentSettings
            )
            _isActionBusy.value = false
            result.onSuccess { orderCount ->
                _snackbarEvents.tryEmit(
                    if (orderCount > 1) "$orderCount seller orders placed!" else "Order placed successfully!"
                )
                onPlaced()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Failed to place order")
            }
        }
    }

    fun placeDirectOrder(
        buyerName: String,
        buyerPhone: String,
        buyerSecondaryPhone: String? = null,
        shippingAddress: String,
        latitude: Double? = null,
        longitude: Double? = null,
        product: Product,
        quantity: Long,
        selectedSize: String? = null,
        paymentMethod: PaymentMethod = PaymentMethod.COD,
        paymentReference: String? = null,
        onPlaced: () -> Unit
    ) {
        val currentSettings = (marketplaceSettingsState.value as? UiState.Success)?.data ?: MarketplaceSettings()
        val pricedProduct = product.withAppliedOffer(currentSettings)
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.placeDirectOrder(
                userId = currentUserId,
                buyerName = buyerName,
                buyerPhone = buyerPhone,
                buyerSecondaryPhone = buyerSecondaryPhone,
                shippingAddress = shippingAddress,
                latitude = latitude,
                longitude = longitude,
                product = pricedProduct,
                quantity = quantity,
                selectedSize = selectedSize,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                settings = currentSettings
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Order placed for ${product.title}!")
                onPlaced()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Failed to place order")
            }
        }
    }

    fun requestSellerAccess(
        storeName: String,
        legalName: String,
        contactPhone: String,
        businessAddress: String,
        aadhaarNumber: String,
        aadhaarFrontUrl: String,
        aadhaarBackUrl: String? = null,
        note: String = "",
        sellerPhotoUrl: String? = null,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.requestSellerAccess(
                userId = currentUserId,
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
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Seller KYC & Aadhaar request sent to Admin for approval.")
                onSubmitted()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not submit seller verification request")
            }
        }
    }

    fun updateSellerProfile(
        storeName: String,
        bio: String,
        sellerPhotoUrl: String?,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.updateSellerProfile(currentUserId, storeName, bio, sellerPhotoUrl)
            if (result.isSuccess) {
                marketplaceRepository.syncSellerIdentityOnProducts(storeName, sellerPhotoUrl)
            }
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Store photo & profile saved!")
                onUpdated()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not save store profile")
            }
        }
    }

    fun adminSetSellerApproval(targetUser: UserProfile, approve: Boolean) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.adminUpdateSellerAccess(targetUser, approve)
            _isActionBusy.value = false
            result.onSuccess {
                val actionWord = if (approve) "approved as Seller" else "revoked"
                _snackbarEvents.tryEmit("${targetUser.displayName} $actionWord")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Admin action failed")
            }
        }
    }

    fun setOpenSellerMode(enabled: Boolean) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.setOpenSellerMode(enabled)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (enabled) "Open Seller Mode ON: Any user can sell now"
                    else "Approval Mode ON: Only approved sellers can sell"
                )
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update seller policy")
            }
        }
    }

    fun requestDeliveryAccess(
        vehicleInfo: String,
        phone: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.requestDeliveryAccess(currentUserId, vehicleInfo, phone)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Delivery partner request sent to Admin!")
                onSubmitted()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not submit delivery request")
            }
        }
    }

    fun adminSetDeliveryApproval(targetUser: UserProfile, approve: Boolean) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.adminUpdateDeliveryAccess(targetUser, approve)
            _isActionBusy.value = false
            result.onSuccess {
                val actionWord = if (approve) "approved for Delivery" else "removed from Delivery"
                _snackbarEvents.tryEmit("${targetUser.displayName} $actionWord")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Delivery approval action failed")
            }
        }
    }

    fun setOpenDeliveryMode(enabled: Boolean) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.setOpenDeliveryMode(enabled)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (enabled) "Open Delivery Mode ON: Any partner can deliver"
                    else "Delivery Approval Mode ON: Only approved partners can deliver"
                )
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update delivery policy")
            }
        }
    }

    fun savePaymentSettings(
        codEnabled: Boolean,
        onlinePaymentEnabled: Boolean,
        codExtraFee: Double,
        codMinOrderAmount: Double,
        codMaxOrderAmount: Double,
        onlinePrepaidDiscountPercent: Int,
        merchantUpiId: String?,
        merchantUpiName: String?,
        onlinePaymentNote: String?,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.savePaymentSettings(
                codEnabled = codEnabled,
                onlinePaymentEnabled = onlinePaymentEnabled,
                codExtraFee = codExtraFee,
                codMinOrderAmount = codMinOrderAmount,
                codMaxOrderAmount = codMaxOrderAmount,
                onlinePrepaidDiscountPercent = onlinePrepaidDiscountPercent,
                merchantUpiId = merchantUpiId,
                merchantUpiName = merchantUpiName,
                onlinePaymentNote = onlinePaymentNote
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("NB Shop Payment Controls saved!")
                onSaved()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not save payment settings")
            }
        }
    }

    fun saveOfferSettings(
        offerEnabled: Boolean,
        offerTitle: String?,
        offerBadgeText: String?,
        offerApplyMode: String,
        globalOfferPercent: Int,
        categoryOffers: Map<String, Long>,
        productOffers: Map<String, Long>,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = userRepository.saveOfferSettings(
                offerEnabled = offerEnabled,
                offerTitle = offerTitle,
                offerBadgeText = offerBadgeText,
                offerApplyMode = offerApplyMode,
                globalOfferPercent = globalOfferPercent,
                categoryOffers = categoryOffers,
                productOffers = productOffers
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (offerEnabled) "Live Offers updated for NB Shop!"
                    else "Store Offers paused."
                )
                onSaved()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not save offer settings")
            }
        }
    }

    fun claimDeliveryOrder(
        orderId: String,
        deliveryBoyName: String,
        deliveryBoyPhone: String?
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.claimDeliveryOrder(orderId, deliveryBoyName, deliveryBoyPhone)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Pickup accepted! Status is Out for Delivery.")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not accept pickup")
            }
        }
    }

    fun completeDeliveryWithQr(
        order: Order,
        scannedCode: String,
        deliveryBoyName: String,
        deliveryBoyPhone: String?,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.completeDeliveryWithQr(
                order = order,
                scannedCode = scannedCode,
                deliveryBoyName = deliveryBoyName,
                deliveryBoyPhone = deliveryBoyPhone
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Delivery Successful! Order #${order.id.take(8)} delivered.")
                onSuccess()
            }.onFailure { error ->
                val message = error.localizedMessage ?: "QR verification failed"
                _snackbarEvents.tryEmit(message)
                onError(message)
            }
        }
    }

    fun saveProduct(
        existingProductId: String?,
        sellerName: String,
        sellerPhotoUrl: String?,
        title: String,
        headline: String? = null,
        brand: String?,
        unitOrSize: String?,
        availableSizes: List<String> = emptyList(),
        condition: String?,
        highlights: String?,
        additionalDetails: String? = null,
        deliveryInfo: String?,
        description: String,
        category: ProductCategory,
        price: Double,
        originalPrice: Double?,
        stock: Long,
        imageKey: ProductImageKey,
        imageUrl: String?,
        galleryImages: List<ProductPhoto> = emptyList(),
        active: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.saveProduct(
                existingProductId = existingProductId,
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
                description = description,
                category = category,
                price = price,
                originalPrice = originalPrice,
                stock = stock,
                imageKey = imageKey,
                imageUrl = imageUrl,
                galleryImages = galleryImages,
                active = active
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (existingProductId == null) "Product published!" else "Product updated!")
                onSaved()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not save product")
            }
        }
    }

    fun toggleProductActive(productId: String, active: Boolean) {
        viewModelScope.launch {
            marketplaceRepository.toggleProductActive(productId, active)
                .onSuccess {
                    _snackbarEvents.tryEmit(if (active) "Product is now live" else "Product paused")
                }
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update product visibility")
                }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            marketplaceRepository.deleteProduct(productId)
                .onSuccess { _snackbarEvents.tryEmit("Product deleted") }
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not delete product")
                }
        }
    }

    fun seedStarterCatalog(storeName: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.seedStarterCatalog(storeName)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Added 6 curated products to the storefront!")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not seed catalog")
            }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus, adminNote: String? = null) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.updateOrderStatus(orderId, newStatus, adminNote)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Order updated to ${newStatus.label}")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update order status")
            }
        }
    }

    fun updateOrderPaymentStatus(
        orderId: String,
        newPaymentStatus: PaymentStatus,
        paymentReference: String? = null,
        adminNote: String? = null
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.updateOrderPaymentStatus(
                orderId = orderId,
                newPaymentStatus = newPaymentStatus,
                paymentReference = paymentReference,
                adminNote = adminNote
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Payment marked: ${newPaymentStatus.label}")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update payment status")
            }
        }
    }

    fun cancelOrderWithReason(
        orderId: String,
        reason: String,
        cancelledBy: String = "BUYER",
        onCancelled: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.cancelOrderWithReason(orderId, reason, cancelledBy)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Order cancelled and reason shared with NB Admin & Seller.")
                onCancelled()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not cancel order")
            }
        }
    }

    fun requestOrderReturn(
        orderId: String,
        reason: String,
        returnType: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.requestOrderReturn(orderId, reason, returnType)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Return request sent to NB Admin & Seller.")
                onSubmitted()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not submit return request")
            }
        }
    }

    fun cancelOrderReturn(orderId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.cancelOrderReturn(orderId)
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Return request cancelled. Order stays Delivered.")
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not cancel return request")
            }
        }
    }

    fun createHelplineTicket(
        userName: String,
        userPhone: String?,
        orderId: String?,
        billNumber: String?,
        subject: String,
        firstMessage: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.createHelplineTicket(
                userId = currentUserId,
                userName = userName,
                userEmail = currentUserEmail,
                userPhone = userPhone,
                orderId = orderId,
                billNumber = billNumber,
                subject = subject,
                firstMessage = firstMessage
            )
            _isActionBusy.value = false
            result.onSuccess { ticketId ->
                _snackbarEvents.tryEmit("Message sent to NB Shop Helpline!")
                onCreated(ticketId)
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not send helpline message")
            }
        }
    }

    fun sendHelplineMessage(
        ticket: HelplineTicket,
        senderName: String,
        senderRole: String,
        message: String,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.sendHelplineMessage(
                ticket = ticket,
                senderName = senderName,
                senderRole = senderRole,
                message = message
            )
            _isActionBusy.value = false
            result.onSuccess {
                onSent()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not send reply")
            }
        }
    }

    fun updateHelplineTicketStatus(ticketId: String, status: HelplineStatus) {
        viewModelScope.launch {
            marketplaceRepository.updateHelplineTicketStatus(ticketId, status)
                .onSuccess { _snackbarEvents.tryEmit("Ticket marked ${status.label}") }
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update ticket status")
                }
        }
    }

    fun markHelplineTicketRead(ticketId: String, byAdmin: Boolean) {
        viewModelScope.launch {
            marketplaceRepository.markHelplineTicketRead(ticketId, byAdmin)
        }
    }

    fun markBillLabelPrinted(bill: OrderBill, printedBy: String, printed: Boolean = true) {
        viewModelScope.launch {
            marketplaceRepository.markBillLabelPrinted(bill, printedBy, printed)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (printed) "Parcel box label marked Ready / Printed (${bill.billNumber})"
                        else "Parcel label print status cleared"
                    )
                }
                .onFailure { error ->
                    _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not update bill label status")
                }
        }
    }

    fun submitProductReview(
        order: Order,
        productId: String,
        productTitle: String,
        buyerName: String,
        rating: Int,
        comment: String,
        photos: List<String>,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = marketplaceRepository.submitOrderProductReview(
                order = order,
                productId = productId,
                productTitle = productTitle,
                buyerName = buyerName,
                rating = rating,
                comment = comment,
                photos = photos
            )
            _isActionBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("5-Star Review & Photos published on NB Shop!")
                onSubmitted()
            }.onFailure { error ->
                _snackbarEvents.tryEmit(error.localizedMessage ?: "Could not publish review")
            }
        }
    }

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
