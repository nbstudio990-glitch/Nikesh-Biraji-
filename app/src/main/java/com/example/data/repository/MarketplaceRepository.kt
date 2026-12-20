package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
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
import com.example.data.model.DEFAULT_SELLER_STORE_NAME
import com.example.data.model.ProductReview
import com.example.data.model.isLegacyOfficialStoreName
import com.example.data.model.roundMoney
import com.example.data.model.sanitizeStoreName
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val secureRandom = SecureRandom()

    private fun generateDeliveryQrCode(): String =
        "NB-${100000 + secureRandom.nextInt(900000)}"

    private fun generateBillNumber(): String =
        "INV-NB-${100000 + secureRandom.nextInt(900000)}"

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun mapStreamErrors(
        flow: Flow<Any>,
        uid: String,
        operationType: OperationType,
        path: String
    ) = Unit // Handled inline per Flow to preserve strong generic typing

    fun observeActiveProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection("products")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSellerProducts(sellerId: String): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection("products")
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllProductsForAdmin(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProduct(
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
        active: Boolean
    ): Result<Unit> {
        val isCreate = existingProductId.isNullOrBlank()
        val path = if (isCreate) "products" else "products/$existingProductId"
        return try {
            val uid = requireUserId()
            val cleanSellerName = sellerName.trim().take(60)
            val cleanSellerPhoto = sellerPhotoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(120_000)
            val cleanTitle = title.trim()
            val cleanHeadline = headline?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            val cleanBrand = brand?.trim()?.takeIf { it.isNotBlank() }?.take(60)
            val cleanUnitOrSize = unitOrSize?.trim()?.takeIf { it.isNotBlank() }?.take(60)
            val cleanAvailableSizes = availableSizes
                .map { it.trim().take(24) }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(24)
            val cleanCondition = condition?.trim()?.takeIf { it.isNotBlank() }?.take(40)
            val cleanHighlights = highlights?.trim()?.takeIf { it.isNotBlank() }?.take(400)
            val cleanAdditionalDetails = additionalDetails?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
            val cleanDeliveryInfo = deliveryInfo?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            val cleanDesc = description.trim()
            val serializedGallery = galleryImages
                .filter { it.url.isNotBlank() }
                .take(6)
                .map { photo ->
                    mapOf(
                        "label" to photo.label.trim().ifBlank { "Photo" }.take(30),
                        "url" to photo.url.trim().take(90_000)
                    )
                }
            val cleanImageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(150_000)
                ?: serializedGallery.firstOrNull()?.get("url")

            require(cleanSellerName.length >= 2) { "Store name must be at least 2 characters." }
            require(cleanTitle.length in 2..100) { "Product title must be 2 to 100 characters." }
            require(cleanDesc.length in 5..1500) { "Description must be 5 to 1500 characters." }
            require(price > 0.0 && price <= 1000000.0) { "Price must be between 1 and 1,000,000." }
            if (originalPrice != null) {
                require(originalPrice > 0.0 && originalPrice <= 1000000.0) { "Original price is out of bounds." }
            }
            require(stock in 0L..100000L) { "Stock must be between 0 and 100,000." }

            if (isCreate) {
                val docRef = db.collection("products").document()
                val payload = mutableMapOf<String, Any>(
                    "sellerId" to uid,
                    "sellerName" to cleanSellerName,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to category.displayName,
                    "price" to price,
                    "stock" to stock,
                    "imageKey" to imageKey.key,
                    "active" to active,
                    "rating" to 4.7,
                    "reviewCount" to 12L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanSellerPhoto != null) payload["sellerPhotoUrl"] = cleanSellerPhoto
                if (cleanHeadline != null) payload["headline"] = cleanHeadline
                if (cleanBrand != null) payload["brand"] = cleanBrand
                if (cleanUnitOrSize != null) payload["unitOrSize"] = cleanUnitOrSize
                if (cleanAvailableSizes.isNotEmpty()) payload["availableSizes"] = cleanAvailableSizes
                if (cleanCondition != null) payload["condition"] = cleanCondition
                if (cleanHighlights != null) payload["highlights"] = cleanHighlights
                if (cleanAdditionalDetails != null) payload["additionalDetails"] = cleanAdditionalDetails
                if (cleanDeliveryInfo != null) payload["deliveryInfo"] = cleanDeliveryInfo
                if (originalPrice != null) payload["originalPrice"] = originalPrice
                if (cleanImageUrl != null) payload["imageUrl"] = cleanImageUrl
                if (serializedGallery.isNotEmpty()) payload["galleryImages"] = serializedGallery
                docRef.set(payload).await()
            } else {
                val docRef = db.collection("products").document(existingProductId)
                val updates = mutableMapOf<String, Any>(
                    "sellerName" to cleanSellerName,
                    "sellerPhotoUrl" to (cleanSellerPhoto ?: FieldValue.delete()),
                    "title" to cleanTitle,
                    "headline" to (cleanHeadline ?: FieldValue.delete()),
                    "brand" to (cleanBrand ?: FieldValue.delete()),
                    "unitOrSize" to (cleanUnitOrSize ?: FieldValue.delete()),
                    "availableSizes" to if (cleanAvailableSizes.isNotEmpty()) cleanAvailableSizes else FieldValue.delete(),
                    "condition" to (cleanCondition ?: FieldValue.delete()),
                    "highlights" to (cleanHighlights ?: FieldValue.delete()),
                    "additionalDetails" to (cleanAdditionalDetails ?: FieldValue.delete()),
                    "deliveryInfo" to (cleanDeliveryInfo ?: FieldValue.delete()),
                    "description" to cleanDesc,
                    "category" to category.displayName,
                    "price" to price,
                    "originalPrice" to (originalPrice ?: FieldValue.delete()),
                    "stock" to stock,
                    "imageKey" to imageKey.key,
                    "imageUrl" to (cleanImageUrl ?: FieldValue.delete()),
                    "galleryImages" to if (serializedGallery.isNotEmpty()) serializedGallery else FieldValue.delete(),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleProductActive(productId: String, active: Boolean): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            db.collection("products").document(productId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncSellerIdentityOnProducts(
        sellerName: String,
        sellerPhotoUrl: String?
    ): Result<Unit> {
        val path = "products"
        return try {
            val uid = requireUserId()
            val cleanStore = sellerName.trim().take(60)
            require(cleanStore.length >= 2) { "Store name must be at least 2 characters." }
            val cleanPhoto = sellerPhotoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(120_000)
            val snap = db.collection("products")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { doc ->
                    val updates = mutableMapOf<String, Any>(
                        "sellerName" to cleanStore,
                        "sellerPhotoUrl" to (cleanPhoto ?: FieldValue.delete()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.update(doc.reference, updates)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun migrateLegacySellerNamesOnProducts(
        newStoreName: String = DEFAULT_SELLER_STORE_NAME
    ) {
        try {
            val uid = requireUserId()
            val cleanStore = sanitizeStoreName(newStoreName)
            val snap = db.collection("products")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()
            val legacyDocs = snap.documents.filter { doc ->
                isLegacyOfficialStoreName(doc.getString("sellerName"))
            }
            if (legacyDocs.isNotEmpty()) {
                val batch = db.batch()
                legacyDocs.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "sellerName" to cleanStore,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort silent migration
        }
    }

    suspend fun seedStarterCatalog(sellerName: String): Result<Unit> {
        val path = "products"
        return try {
            val uid = requireUserId()
            val cleanStore = sanitizeStoreName(sellerName).take(60)
            val starterItems = listOf(
                mapOf(
                    "title" to "Aura Studio ANC Headphones",
                    "description" to "Plush memory-foam over-ear wireless headphones with 40-hour battery, spatial audio, and crisp studio tuning.",
                    "category" to ProductCategory.ELECTRONICS.displayName,
                    "price" to 3499.0,
                    "originalPrice" to 4999.0,
                    "stock" to 18L,
                    "imageKey" to ProductImageKey.ELECTRONICS.key,
                    "rating" to 4.8,
                    "reviewCount" to 142L
                ),
                mapOf(
                    "title" to "Chrono Minimalist Smartwatch",
                    "description" to "AMOLED always-on display with heart-rate tracking, 10-day battery life, and matte fluoroelastomer strap.",
                    "category" to ProductCategory.ELECTRONICS.displayName,
                    "price" to 2899.0,
                    "originalPrice" to 3999.0,
                    "stock" to 24L,
                    "imageKey" to ProductImageKey.ELECTRONICS.key,
                    "rating" to 4.6,
                    "reviewCount" to 89L
                ),
                mapOf(
                    "title" to "Artisan Canvas & Leather Tote",
                    "description" to "Heavyweight organic cotton canvas tote bag finished with vegetable-tanned leather straps and brass hardware.",
                    "category" to ProductCategory.FASHION.displayName,
                    "price" to 1499.0,
                    "originalPrice" to 2199.0,
                    "stock" to 30L,
                    "imageKey" to ProductImageKey.FASHION.key,
                    "rating" to 4.9,
                    "reviewCount" to 64L
                ),
                mapOf(
                    "title" to "Classic Everyday White Sneakers",
                    "description" to "Breathable full-grain vegan leather low-top court sneakers with cushioned cork insoles for all-day walking.",
                    "category" to ProductCategory.FASHION.displayName,
                    "price" to 2299.0,
                    "originalPrice" to 2999.0,
                    "stock" to 15L,
                    "imageKey" to ProductImageKey.FASHION.key,
                    "rating" to 4.7,
                    "reviewCount" to 112L
                ),
                mapOf(
                    "title" to "Speckled Ceramic Pour-Over Set",
                    "description" to "Hand-glazed stoneware coffee dripper and carafe with walnut handle for smooth café-grade mornings.",
                    "category" to ProductCategory.HOME.displayName,
                    "price" to 1299.0,
                    "originalPrice" to 1699.0,
                    "stock" to 20L,
                    "imageKey" to ProductImageKey.HOME.key,
                    "rating" to 4.9,
                    "reviewCount" to 77L
                ),
                mapOf(
                    "title" to "Brushed Brass Desk Lamp",
                    "description" to "Warm ambient Edison desk lamp in solid brushed brass finish, ideal for reading corners and workspaces.",
                    "category" to ProductCategory.HOME.displayName,
                    "price" to 1899.0,
                    "originalPrice" to 2499.0,
                    "stock" to 12L,
                    "imageKey" to ProductImageKey.HOME.key,
                    "rating" to 4.8,
                    "reviewCount" to 53L
                )
            )
            val batch = db.batch()
            batch.let { b ->
                starterItems.forEach { item ->
                    val ref = db.collection("products").document()
                    val payload = mutableMapOf<String, Any>().apply {
                        putAll(item)
                        put("sellerId", uid)
                        put("sellerName", cleanStore)
                        put("active", true)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    b.set(ref, payload)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- CART ---

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Cannot observe another user's cart.")
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addToCart(
        userId: String,
        product: Product,
        quantity: Long,
        selectedSize: String? = null
    ): Result<Unit> {
        val path = "users/$userId/cart/${product.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot write to another user's cart." }
            require(product.id.isNotBlank()) { "Product ID must not be blank." }
            require(quantity in 1L..99L) { "Quantity must be between 1 and 99." }
            val cleanSize = selectedSize?.trim()?.takeIf { it.isNotBlank() }?.take(30)

            val cartRef = db.collection("users").document(uid).collection("cart").document(product.id)
            val existing = cartRef.get().await()
            if (existing.exists()) {
                val currentQty = existing.getLong("quantity") ?: 0L
                val newQty = (currentQty + quantity).coerceIn(1L, 99L)
                val updates = mutableMapOf<String, Any>(
                    "quantity" to newQty,
                    "price" to product.price,
                    "title" to product.title.take(100),
                    "sellerName" to product.sellerName.take(60),
                    "imageKey" to product.imageKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanSize != null) {
                    updates["selectedSize"] = cleanSize
                }
                if (!product.imageUrl.isNullOrBlank()) {
                    updates["imageUrl"] = product.imageUrl.take(150_000)
                }
                cartRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "productId" to product.id,
                    "sellerId" to product.sellerId,
                    "sellerName" to product.sellerName.take(60),
                    "title" to product.title.take(100),
                    "price" to product.price,
                    "imageKey" to product.imageKey,
                    "quantity" to quantity,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanSize != null) {
                    payload["selectedSize"] = cleanSize
                }
                if (!product.imageUrl.isNullOrBlank()) {
                    payload["imageUrl"] = product.imageUrl.take(150_000)
                }
                cartRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, productId: String, quantity: Long): Result<Unit> {
        val path = "users/$userId/cart/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot modify another user's cart." }
            require(productId.isNotBlank()) { "Product ID cannot be blank." }
            val cartRef = db.collection("users").document(uid).collection("cart").document(productId)
            if (quantity <= 0L) {
                cartRef.delete().await()
            } else {
                cartRef.update(
                    mapOf(
                        "quantity" to quantity.coerceAtMost(99L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(userId: String, productId: String): Result<Unit> {
        val path = "users/$userId/cart/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot modify another user's cart." }
            db.collection("users").document(uid).collection("cart").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---

    fun observeBuyerOrders(buyerId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("buyerId", buyerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSellerOrders(sellerId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrdersFromCart(
        userId: String,
        buyerName: String,
        buyerPhone: String,
        buyerSecondaryPhone: String? = null,
        shippingAddress: String,
        latitude: Double? = null,
        longitude: Double? = null,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod = PaymentMethod.COD,
        paymentReference: String? = null,
        settings: MarketplaceSettings = MarketplaceSettings()
    ): Result<Int> {
        val path = "orders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot place order for another user." }
            val cleanName = buyerName.trim().take(80)
            val cleanPhone = buyerPhone.trim().take(25)
            val cleanSecondaryPhone = buyerSecondaryPhone?.trim()?.takeIf { it.length >= 6 }?.take(25)
            val cleanAddress = shippingAddress.trim().take(300)
            val validCoords = latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0

            require(cleanName.isNotBlank()) { "Please enter recipient name." }
            require(cleanPhone.length >= 6) { "Please enter a valid primary mobile number." }
            require(cleanAddress.length >= 5) { "Please enter a complete delivery address." }
            require(cartItems.isNotEmpty()) { "Your cart is empty." }

            val cleanPaymentRef = paymentReference?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            val groupedBySeller = cartItems.groupBy { it.sellerId }
            if (paymentMethod == PaymentMethod.COD) {
                require(settings.codEnabled) { "Cash on Delivery is currently disabled by Admin." }
                groupedBySeller.forEach { (_, sellerCartItems) ->
                    val base = roundMoney(sellerCartItems.sumOf { it.price * it.quantity })
                    require(base >= settings.codMinOrderAmount && base <= settings.codMaxOrderAmount) {
                        "Cash on Delivery is allowed between ₹${settings.codMinOrderAmount.toInt()} and ₹${settings.codMaxOrderAmount.toInt()} per seller parcel."
                    }
                }
            } else {
                require(settings.onlinePaymentEnabled) { "Online Payment is currently disabled by Admin." }
                require(cleanPaymentRef != null && cleanPaymentRef.length >= 4) {
                    "Please enter a valid UPI Transaction ID / UTR (at least 4 characters)."
                }
            }

            val paymentStatus = if (paymentMethod == PaymentMethod.COD) {
                PaymentStatus.COD_PENDING.name
            } else {
                PaymentStatus.ONLINE_PENDING_VERIFY.name
            }

            val batch = db.batch()
            groupedBySeller.entries.forEachIndexed { index, (sellerId, sellerCartItems) ->
                val sellerName = sellerCartItems.first().sellerName.take(60).ifBlank { "NB Seller" }
                val baseTotal = roundMoney(sellerCartItems.sumOf { it.price * it.quantity })
                val codFee = if (paymentMethod == PaymentMethod.COD && index == 0) {
                    roundMoney(settings.codExtraFee.coerceAtLeast(0.0))
                } else {
                    0.0
                }
                val prepaidDiscount = if (paymentMethod == PaymentMethod.ONLINE && settings.onlinePrepaidDiscountPercent > 0) {
                    roundMoney(baseTotal * settings.onlinePrepaidDiscountPercent / 100.0)
                } else {
                    0.0
                }
                val totalAmount = roundMoney((baseTotal - prepaidDiscount + codFee).coerceAtLeast(1.0))
                val taxableAmount = roundMoney(totalAmount / 1.12)
                val gstAmount = roundMoney(totalAmount - taxableAmount)
                val billNumber = generateBillNumber()
                val qrCode = generateDeliveryQrCode()

                val serializedItems = sellerCartItems.take(50).map { item ->
                    val itemMap = mutableMapOf<String, Any>(
                        "productId" to item.productId,
                        "title" to item.title.take(100),
                        "price" to item.price,
                        "quantity" to item.quantity,
                        "imageKey" to item.imageKey
                    )
                    if (!item.selectedSize.isNullOrBlank()) {
                        itemMap["selectedSize"] = item.selectedSize.trim().take(30)
                    }
                    if (!item.imageUrl.isNullOrBlank()) {
                        itemMap["imageUrl"] = item.imageUrl.take(150_000)
                    }
                    itemMap
                }
                val orderRef = db.collection("orders").document()
                val orderPayload = mutableMapOf<String, Any>(
                    "buyerId" to uid,
                    "buyerName" to cleanName,
                    "buyerPhone" to cleanPhone,
                    "shippingAddress" to cleanAddress,
                    "sellerId" to sellerId,
                    "sellerName" to sellerName,
                    "items" to serializedItems,
                    "totalAmount" to totalAmount,
                    "status" to OrderStatus.PLACED.name,
                    "billNumber" to billNumber,
                    "subtotalAmount" to taxableAmount,
                    "gstAmount" to gstAmount,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to paymentStatus,
                    "codFeeAmount" to codFee,
                    "prepaidDiscountAmount" to prepaidDiscount,
                    "labelPrinted" to false,
                    "deliveryQrCode" to qrCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (paymentMethod == PaymentMethod.ONLINE && cleanPaymentRef != null) {
                    orderPayload["paymentReference"] = cleanPaymentRef
                }
                if (cleanSecondaryPhone != null) {
                    orderPayload["buyerSecondaryPhone"] = cleanSecondaryPhone
                }
                if (validCoords) {
                    orderPayload["latitude"] = latitude!!
                    orderPayload["longitude"] = longitude!!
                }
                batch.set(orderRef, orderPayload)

                val billRef = db.collection("bills").document(orderRef.id)
                val billPayload = mutableMapOf<String, Any>(
                    "billNumber" to billNumber,
                    "orderId" to orderRef.id,
                    "buyerId" to uid,
                    "buyerName" to cleanName,
                    "buyerPhone" to cleanPhone,
                    "shippingAddress" to cleanAddress,
                    "sellerId" to sellerId,
                    "sellerName" to sellerName,
                    "items" to serializedItems,
                    "taxableAmount" to taxableAmount,
                    "gstAmount" to gstAmount,
                    "shippingFee" to 0.0,
                    "totalAmount" to totalAmount,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to paymentStatus,
                    "codFeeAmount" to codFee,
                    "prepaidDiscountAmount" to prepaidDiscount,
                    "deliveryQrCode" to qrCode,
                    "orderStatus" to OrderStatus.PLACED.name,
                    "labelPrinted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (paymentMethod == PaymentMethod.ONLINE && cleanPaymentRef != null) {
                    billPayload["paymentReference"] = cleanPaymentRef
                }
                if (cleanSecondaryPhone != null) {
                    billPayload["buyerSecondaryPhone"] = cleanSecondaryPhone
                }
                if (validCoords) {
                    billPayload["latitude"] = latitude!!
                    billPayload["longitude"] = longitude!!
                }
                batch.set(billRef, billPayload)
            }
            cartItems.forEach { item ->
                val cartDocId = item.id.ifBlank { item.productId }
                if (cartDocId.isNotBlank()) {
                    batch.delete(db.collection("users").document(uid).collection("cart").document(cartDocId))
                }
            }
            batch.commit().await()
            Result.success(groupedBySeller.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun placeDirectOrder(
        userId: String,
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
        settings: MarketplaceSettings = MarketplaceSettings()
    ): Result<Unit> {
        val path = "orders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot place order for another user." }
            val cleanName = buyerName.trim().take(80)
            val cleanPhone = buyerPhone.trim().take(25)
            val cleanSecondaryPhone = buyerSecondaryPhone?.trim()?.takeIf { it.length >= 6 }?.take(25)
            val cleanAddress = shippingAddress.trim().take(300)
            val validCoords = latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0

            require(product.id.isNotBlank()) { "Product ID cannot be blank." }
            require(product.stock >= quantity) { "Requested quantity exceeds available stock." }
            require(quantity in 1L..99L) { "Quantity must be between 1 and 99." }
            require(cleanName.isNotBlank()) { "Please enter recipient name." }
            require(cleanPhone.length >= 6) { "Please enter a valid primary mobile number." }
            require(cleanAddress.length >= 5) { "Please enter a complete delivery address." }

            val baseTotal = roundMoney(product.price * quantity)
            val cleanPaymentRef = paymentReference?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            if (paymentMethod == PaymentMethod.COD) {
                require(settings.codEnabled) { "Cash on Delivery is currently disabled by Admin." }
                require(baseTotal >= settings.codMinOrderAmount && baseTotal <= settings.codMaxOrderAmount) {
                    "Cash on Delivery is allowed between ₹${settings.codMinOrderAmount.toInt()} and ₹${settings.codMaxOrderAmount.toInt()}."
                }
            } else {
                require(settings.onlinePaymentEnabled) { "Online Payment is currently disabled by Admin." }
                require(cleanPaymentRef != null && cleanPaymentRef.length >= 4) {
                    "Please enter a valid UPI Transaction ID / UTR (at least 4 characters)."
                }
            }

            val codFee = if (paymentMethod == PaymentMethod.COD) {
                roundMoney(settings.codExtraFee.coerceAtLeast(0.0))
            } else {
                0.0
            }
            val prepaidDiscount = if (paymentMethod == PaymentMethod.ONLINE && settings.onlinePrepaidDiscountPercent > 0) {
                roundMoney(baseTotal * settings.onlinePrepaidDiscountPercent / 100.0)
            } else {
                0.0
            }
            val paymentStatus = if (paymentMethod == PaymentMethod.COD) {
                PaymentStatus.COD_PENDING.name
            } else {
                PaymentStatus.ONLINE_PENDING_VERIFY.name
            }

            val itemMap = mutableMapOf<String, Any>(
                "productId" to product.id,
                "title" to product.title.take(100),
                "price" to product.price,
                "quantity" to quantity,
                "imageKey" to product.imageKey
            )
            val cleanSelectedSize = selectedSize?.trim()?.takeIf { it.isNotBlank() }?.take(30)
            if (cleanSelectedSize != null) {
                itemMap["selectedSize"] = cleanSelectedSize
            }
            val bestImageUrl = product.coverImageUrl
            if (!bestImageUrl.isNullOrBlank()) {
                itemMap["imageUrl"] = bestImageUrl.take(150_000)
            }

            val totalAmount = roundMoney((baseTotal - prepaidDiscount + codFee).coerceAtLeast(1.0))
            val taxableAmount = roundMoney(totalAmount / 1.12)
            val gstAmount = roundMoney(totalAmount - taxableAmount)
            val billNumber = generateBillNumber()
            val qrCode = generateDeliveryQrCode()
            val sellerName = product.sellerName.take(60).ifBlank { "NB Seller" }

            val orderRef = db.collection("orders").document()
            val orderPayload = mutableMapOf<String, Any>(
                "buyerId" to uid,
                "buyerName" to cleanName,
                "buyerPhone" to cleanPhone,
                "shippingAddress" to cleanAddress,
                "sellerId" to product.sellerId,
                "sellerName" to sellerName,
                "items" to listOf(itemMap),
                "totalAmount" to totalAmount,
                "status" to OrderStatus.PLACED.name,
                "billNumber" to billNumber,
                "subtotalAmount" to taxableAmount,
                "gstAmount" to gstAmount,
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to paymentStatus,
                "codFeeAmount" to codFee,
                "prepaidDiscountAmount" to prepaidDiscount,
                "labelPrinted" to false,
                "deliveryQrCode" to qrCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paymentMethod == PaymentMethod.ONLINE && cleanPaymentRef != null) {
                orderPayload["paymentReference"] = cleanPaymentRef
            }
            if (cleanSecondaryPhone != null) {
                orderPayload["buyerSecondaryPhone"] = cleanSecondaryPhone
            }
            if (validCoords) {
                orderPayload["latitude"] = latitude!!
                orderPayload["longitude"] = longitude!!
            }

            val billRef = db.collection("bills").document(orderRef.id)
            val billPayload = mutableMapOf<String, Any>(
                "billNumber" to billNumber,
                "orderId" to orderRef.id,
                "buyerId" to uid,
                "buyerName" to cleanName,
                "buyerPhone" to cleanPhone,
                "shippingAddress" to cleanAddress,
                "sellerId" to product.sellerId,
                "sellerName" to sellerName,
                "items" to listOf(itemMap),
                "taxableAmount" to taxableAmount,
                "gstAmount" to gstAmount,
                "shippingFee" to 0.0,
                "totalAmount" to totalAmount,
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to paymentStatus,
                "codFeeAmount" to codFee,
                "prepaidDiscountAmount" to prepaidDiscount,
                "deliveryQrCode" to qrCode,
                "orderStatus" to OrderStatus.PLACED.name,
                "labelPrinted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paymentMethod == PaymentMethod.ONLINE && cleanPaymentRef != null) {
                billPayload["paymentReference"] = cleanPaymentRef
            }
            if (cleanSecondaryPhone != null) {
                billPayload["buyerSecondaryPhone"] = cleanSecondaryPhone
            }
            if (validCoords) {
                billPayload["latitude"] = latitude!!
                billPayload["longitude"] = longitude!!
            }

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            batch.set(billRef, billPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAvailableDeliveryOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereIn("status", listOf(OrderStatus.SHIPPED.name, OrderStatus.OUT_FOR_DELIVERY.name))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyDeliveryOrders(deliveryBoyId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("deliveryBoyId", deliveryBoyId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun claimDeliveryOrder(
        orderId: String,
        deliveryBoyName: String,
        deliveryBoyPhone: String?
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val cleanName = deliveryBoyName.trim().ifBlank { "NB Delivery Partner" }.take(80)
            val cleanPhone = deliveryBoyPhone?.trim()?.takeIf { it.length in 6..25 }

            val updates = mutableMapOf<String, Any>(
                "status" to OrderStatus.OUT_FOR_DELIVERY.name,
                "deliveryBoyId" to uid,
                "deliveryBoyName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhone != null) {
                updates["deliveryBoyPhone"] = cleanPhone
            }
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeDeliveryWithQr(
        order: Order,
        scannedCode: String,
        deliveryBoyName: String,
        deliveryBoyPhone: String?
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Order ID cannot be blank." }
            val normalizedScanned = scannedCode.trim().uppercase()
            val expectedCode = order.effectiveDeliveryCode.trim().uppercase()
            require(normalizedScanned == expectedCode) {
                "QR Code mismatch! Please scan the customer's delivery pass for Order #${order.id.take(8)}."
            }

            val cleanName = deliveryBoyName.trim().ifBlank { "NB Delivery Partner" }.take(80)
            val cleanPhone = deliveryBoyPhone?.trim()?.takeIf { it.length in 6..25 }

            val updates = mutableMapOf<String, Any>(
                "status" to OrderStatus.DELIVERED.name,
                "deliveryBoyId" to uid,
                "deliveryBoyName" to cleanName,
                "deliveredAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhone != null) {
                updates["deliveryBoyPhone"] = cleanPhone
            }
            val extraBillFields = mutableMapOf<String, Any>()
            if (order.parsedPaymentMethod == PaymentMethod.COD) {
                updates["paymentStatus"] = PaymentStatus.COD_COLLECTED.name
                extraBillFields["paymentStatus"] = PaymentStatus.COD_COLLECTED.name
            }
            db.collection("orders").document(order.id).update(updates).await()
            syncBillStatusIfPresent(order.id, OrderStatus.DELIVERED, extraBillFields)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        adminNote: String? = null
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val cleanNote = adminNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote != null) {
                updates["adminNote"] = cleanNote
            }
            db.collection("orders").document(orderId).update(updates).await()
            val extraBillFields = if (cleanNote != null) mapOf("adminNote" to cleanNote) else emptyMap()
            syncBillStatusIfPresent(orderId, newStatus, extraBillFields)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderPaymentStatus(
        orderId: String,
        newPaymentStatus: PaymentStatus,
        paymentReference: String? = null,
        adminNote: String? = null
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val cleanRef = paymentReference?.trim()?.takeIf { it.length >= 4 }?.take(80)
            val cleanNote = adminNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val updates = mutableMapOf<String, Any>(
                "paymentStatus" to newPaymentStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanRef != null) updates["paymentReference"] = cleanRef
            if (cleanNote != null) updates["adminNote"] = cleanNote
            db.collection("orders").document(orderId).update(updates).await()

            val billUpdates = mutableMapOf<String, Any>("paymentStatus" to newPaymentStatus.name)
            if (cleanRef != null) billUpdates["paymentReference"] = cleanRef
            if (cleanNote != null) billUpdates["adminNote"] = cleanNote
            syncBillFieldsIfPresent(orderId, billUpdates)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderWithReason(
        orderId: String,
        reason: String,
        cancelledByRole: String = "BUYER"
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val cleanReason = reason.trim().take(300)
            require(cleanReason.length >= 3) { "Please enter a brief reason (at least 3 characters)." }
            val cleanActor = cancelledByRole.trim().ifBlank { "BUYER" }.take(40)

            val snap = db.collection("orders").document(orderId).get().await()
            val existingOrder = snap.toObject(Order::class.java)
                ?: throw IllegalArgumentException("Order not found.")
            if (cleanActor.equals("BUYER", ignoreCase = true)) {
                require(existingOrder.parsedStatus.canBuyerCancel) {
                    "Order is already shipped and can no longer be cancelled."
                }
                require(existingOrder.isWithinSevenDayCancelWindow()) {
                    "Cancel window expired: orders can only be cancelled within 7 days of placing."
                }
            }

            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "cancelReason" to cleanReason,
                        "cancelledBy" to cleanActor,
                        "cancelledAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            syncBillStatusIfPresent(
                orderId = orderId,
                newStatus = OrderStatus.CANCELLED,
                extraFields = mapOf("cancelReason" to cleanReason)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestOrderReturn(
        orderId: String,
        reason: String,
        returnType: String
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val cleanReason = reason.trim().take(300)
            require(cleanReason.length >= 3) { "Please describe why you are returning this product." }
            val cleanType = if (returnType.equals("Replacement", ignoreCase = true)) "Replacement" else "Refund"

            val snap = db.collection("orders").document(orderId).get().await()
            val existingOrder = snap.toObject(Order::class.java)
                ?: throw IllegalArgumentException("Order not found.")
            require(existingOrder.parsedStatus == OrderStatus.DELIVERED) {
                "Returns can only be requested on delivered orders."
            }
            require(existingOrder.isWithinSevenDayReturnWindow()) {
                "Return window expired: products can only be returned within 7 days of delivery."
            }

            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.RETURN_REQUESTED.name,
                        "returnReason" to cleanReason,
                        "returnType" to cleanType,
                        "returnRequestedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            syncBillStatusIfPresent(
                orderId = orderId,
                newStatus = OrderStatus.RETURN_REQUESTED,
                extraFields = mapOf(
                    "returnReason" to cleanReason,
                    "returnType" to cleanType
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderReturn(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.DELIVERED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            syncBillStatusIfPresent(orderId, OrderStatus.DELIVERED)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- AUTOMATIC BILLS & PARCEL LABELS ---

    fun observeBuyerBills(buyerId: String): Flow<List<OrderBill>> = flow {
        val uid = requireUserId()
        val path = "bills"
        emitAll(
            db.collection("bills")
                .whereEqualTo("buyerId", buyerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSellerBills(sellerId: String): Flow<List<OrderBill>> = flow {
        val uid = requireUserId()
        val path = "bills"
        emitAll(
            db.collection("bills")
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllBillsForAdmin(): Flow<List<OrderBill>> = flow {
        val uid = requireUserId()
        val path = "bills"
        emitAll(
            db.collection("bills")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markBillLabelPrinted(
        bill: OrderBill,
        printedBy: String,
        printed: Boolean = true
    ): Result<Unit> {
        val orderId = bill.orderId.ifBlank { bill.id }
        val path = "bills/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Bill order ID cannot be blank." }
            val cleanPrinter = printedBy.trim().ifBlank { "Store Dispatch" }.take(80)
            val billRef = db.collection("bills").document(orderId)
            val snap = billRef.get().await()
            if (snap.exists()) {
                billRef.update(
                    mapOf(
                        "labelPrinted" to printed,
                        "printedBy" to cleanPrinter,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val serializedItems = bill.items.take(50).map { item ->
                    val map = mutableMapOf<String, Any>(
                        "productId" to item.productId,
                        "title" to item.title.take(100),
                        "price" to item.price,
                        "quantity" to item.quantity,
                        "imageKey" to item.imageKey
                    )
                    if (!item.selectedSize.isNullOrBlank()) {
                        map["selectedSize"] = item.selectedSize.trim().take(30)
                    }
                    if (!item.imageUrl.isNullOrBlank()) {
                        map["imageUrl"] = item.imageUrl.take(150_000)
                    }
                    map
                }
                val payload = mutableMapOf<String, Any>(
                    "billNumber" to bill.billNumber,
                    "orderId" to orderId,
                    "buyerId" to bill.buyerId,
                    "buyerName" to bill.buyerName.take(80),
                    "buyerPhone" to bill.buyerPhone.take(25),
                    "shippingAddress" to bill.shippingAddress.take(300),
                    "sellerId" to bill.sellerId,
                    "sellerName" to bill.sellerName.take(60),
                    "items" to serializedItems,
                    "taxableAmount" to bill.taxableAmount,
                    "gstAmount" to bill.gstAmount,
                    "shippingFee" to bill.shippingFee,
                    "totalAmount" to bill.totalAmount,
                    "paymentMethod" to bill.paymentMethod,
                    "paymentStatus" to bill.paymentStatus,
                    "codFeeAmount" to bill.codFeeAmount,
                    "prepaidDiscountAmount" to bill.prepaidDiscountAmount,
                    "deliveryQrCode" to bill.effectiveQrCode,
                    "orderStatus" to bill.orderStatus,
                    "labelPrinted" to printed,
                    "printedBy" to cleanPrinter,
                    "createdAt" to (bill.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                bill.paymentReference?.takeIf { it.length >= 4 }?.let { payload["paymentReference"] = it }
                bill.buyerSecondaryPhone?.takeIf { it.length >= 6 }?.let { payload["buyerSecondaryPhone"] = it }
                bill.latitude?.let { payload["latitude"] = it }
                bill.longitude?.let { payload["longitude"] = it }
                billRef.set(payload).await()
            }

            if (bill.parsedStatus.isInPipeline) {
                try {
                    db.collection("orders").document(orderId).update(
                        mapOf(
                            "labelPrinted" to printed,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Best-effort sync on order header
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncBillStatusIfPresent(
        orderId: String,
        newStatus: OrderStatus,
        extraFields: Map<String, Any> = emptyMap()
    ) {
        val updates = mutableMapOf<String, Any>(
            "orderStatus" to newStatus.name
        )
        updates.putAll(extraFields)
        syncBillFieldsIfPresent(orderId, updates)
    }

    private suspend fun syncBillFieldsIfPresent(
        orderId: String,
        fields: Map<String, Any>
    ) {
        try {
            val billRef = db.collection("bills").document(orderId)
            if (billRef.get().await().exists()) {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates.putAll(fields)
                billRef.update(updates).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Do not block order transition if optional bill sync fails
        }
    }

    // --- CUSTOMER HELPLINE TICKETS & LIVE MESSAGING ---

    fun observeUserHelplineTickets(userId: String): Flow<List<HelplineTicket>> = flow {
        val uid = requireUserId()
        val path = "helpline_tickets"
        emitAll(
            db.collection("helpline_tickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(HelplineTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllHelplineTicketsForAdmin(): Flow<List<HelplineTicket>> = flow {
        val uid = requireUserId()
        val path = "helpline_tickets"
        emitAll(
            db.collection("helpline_tickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(HelplineTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<HelplineTicket> { it.unreadByAdmin }
                                .thenBy { it.parsedStatus == HelplineStatus.RESOLVED }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHelplineMessages(
        ticketId: String,
        asAdmin: Boolean
    ): Flow<List<HelplineMessage>> = flow {
        val uid = requireUserId()
        val path = "helpline_tickets/$ticketId/messages"
        val messagesCol = db.collection("helpline_tickets").document(ticketId).collection("messages")
        val query = if (asAdmin) {
            messagesCol
        } else {
            messagesCol.whereEqualTo("ticketOwnerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(HelplineMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createHelplineTicket(
        userId: String,
        userName: String,
        userEmail: String,
        userPhone: String?,
        orderId: String?,
        billNumber: String?,
        subject: String,
        firstMessage: String
    ): Result<String> {
        val path = "helpline_tickets"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot open helpline ticket for another user." }
            val cleanSubject = subject.trim().take(120)
            val cleanMsg = firstMessage.trim().take(1000)
            val cleanName = userName.trim().ifBlank { "NB Shopper" }.take(80)
            val cleanEmail = userEmail.trim().takeIf { it.length >= 3 }?.take(120) ?: "${uid.take(12)}@nbshop.app"
            val cleanPhone = userPhone?.trim()?.takeIf { it.length in 6..25 }
            val cleanOrderId = orderId?.trim()?.takeIf { it.isNotBlank() && it.length <= 128 }
            val cleanBill = billNumber?.trim()?.takeIf { it.length in 4..40 }

            require(cleanSubject.length >= 3) { "Please enter a subject (at least 3 characters)." }
            require(cleanMsg.isNotEmpty()) { "Please type your message to NB Shop Helpline." }

            val ticketRef = db.collection("helpline_tickets").document()
            val msgRef = ticketRef.collection("messages").document()

            val ticketPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to cleanName,
                "userEmail" to cleanEmail,
                "subject" to cleanSubject,
                "status" to HelplineStatus.OPEN.name,
                "lastMessage" to cleanMsg.take(500),
                "lastSenderRole" to "USER",
                "unreadByAdmin" to true,
                "unreadByUser" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhone != null) ticketPayload["userPhone"] = cleanPhone
            if (cleanOrderId != null) ticketPayload["orderId"] = cleanOrderId
            if (cleanBill != null) ticketPayload["billNumber"] = cleanBill

            val messagePayload = mapOf(
                "ticketId" to ticketRef.id,
                "ticketOwnerId" to uid,
                "senderId" to uid,
                "senderName" to cleanName,
                "senderRole" to "USER",
                "message" to cleanMsg,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(ticketRef, ticketPayload)
            batch.set(msgRef, messagePayload)
            batch.commit().await()
            Result.success(ticketRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendHelplineMessage(
        ticket: HelplineTicket,
        senderName: String,
        senderRole: String,
        message: String
    ): Result<Unit> {
        val ticketId = ticket.id
        val path = "helpline_tickets/$ticketId/messages"
        return try {
            val uid = requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID cannot be blank." }
            val cleanMsg = message.trim().take(1000)
            require(cleanMsg.isNotEmpty()) { "Message cannot be empty." }
            val normalizedRole = if (senderRole.equals("ADMIN", ignoreCase = true)) "ADMIN" else "USER"
            val cleanSenderName = senderName.trim().ifBlank {
                if (normalizedRole == "ADMIN") "NB Admin" else "NB Shopper"
            }.take(80)

            val ticketRef = db.collection("helpline_tickets").document(ticketId)
            val msgRef = ticketRef.collection("messages").document()
            val messagePayload = mapOf(
                "ticketId" to ticketId,
                "ticketOwnerId" to ticket.userId,
                "senderId" to uid,
                "senderName" to cleanSenderName,
                "senderRole" to normalizedRole,
                "message" to cleanMsg,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val nextStatus = when {
                normalizedRole == "ADMIN" && ticket.parsedStatus == HelplineStatus.OPEN -> HelplineStatus.IN_PROGRESS.name
                normalizedRole == "USER" && ticket.parsedStatus == HelplineStatus.RESOLVED -> HelplineStatus.OPEN.name
                else -> ticket.parsedStatus.name
            }

            val ticketUpdates = mapOf(
                "status" to nextStatus,
                "lastMessage" to cleanMsg.take(500),
                "lastSenderRole" to normalizedRole,
                "unreadByAdmin" to (normalizedRole == "USER"),
                "unreadByUser" to (normalizedRole == "ADMIN"),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, messagePayload)
            batch.update(ticketRef, ticketUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHelplineTicketStatus(ticketId: String, status: HelplineStatus): Result<Unit> {
        val path = "helpline_tickets/$ticketId"
        return try {
            requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID cannot be blank." }
            db.collection("helpline_tickets").document(ticketId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markHelplineTicketRead(ticketId: String, byAdmin: Boolean): Result<Unit> {
        val path = "helpline_tickets/$ticketId"
        return try {
            requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID cannot be blank." }
            val updates = if (byAdmin) {
                mapOf("unreadByAdmin" to false, "updatedAt" to FieldValue.serverTimestamp())
            } else {
                mapOf("unreadByUser" to false, "updatedAt" to FieldValue.serverTimestamp())
            }
            db.collection("helpline_tickets").document(ticketId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- VERIFIED BUYER 5-STAR REVIEWS & PHOTOS ---

    fun observeAllReviews(): Flow<List<ProductReview>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection("reviews")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitOrderProductReview(
        order: Order,
        productId: String,
        productTitle: String,
        buyerName: String,
        rating: Int,
        comment: String,
        photos: List<String>
    ): Result<Unit> {
        val safeProductId = productId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "item" }
        val reviewDocId = "${order.id.trim()}_${safeProductId}".take(120)
        val path = "reviews/$reviewDocId"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Order ID cannot be blank." }
            require(order.buyerId == uid) { "Only the buyer who ordered can review this product." }
            require(
                order.parsedStatus == OrderStatus.DELIVERED ||
                    order.parsedStatus == OrderStatus.RETURN_REQUESTED ||
                    order.parsedStatus == OrderStatus.RETURN_APPROVED ||
                    order.parsedStatus == OrderStatus.RETURNED ||
                    order.parsedStatus == OrderStatus.RETURN_REJECTED
            ) { "You can submit a review after your order is delivered." }

            val cleanRating = rating.coerceIn(1, 5)
            val cleanComment = comment.trim().take(600)
            require(cleanComment.length >= 2) { "Please write at least 2 characters describing how your product arrived." }
            val cleanTitle = productTitle.trim().ifBlank { "NB Shop Product" }.take(120)
            val cleanBuyerName = buyerName.trim().ifBlank { order.buyerName.ifBlank { "NB Shopper" } }.take(80)
            val cleanPhotos = photos
                .map { it.trim() }
                .filter { it.isNotBlank() && it.length <= 100_000 }
                .take(4)

            val docRef = db.collection("reviews").document(reviewDocId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "productTitle" to cleanTitle,
                    "buyerName" to cleanBuyerName,
                    "rating" to cleanRating,
                    "comment" to cleanComment,
                    "photos" to cleanPhotos,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "orderId" to order.id,
                    "productId" to safeProductId,
                    "productTitle" to cleanTitle,
                    "sellerId" to order.sellerId,
                    "buyerId" to uid,
                    "buyerName" to cleanBuyerName,
                    "rating" to cleanRating,
                    "comment" to cleanComment,
                    "photos" to cleanPhotos,
                    "verifiedPurchase" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
