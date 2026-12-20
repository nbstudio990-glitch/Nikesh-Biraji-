package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "nbstudio990@gmail.com"
const val DEFAULT_SELLER_STORE_NAME = "NB Selling"
const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
const val SEVEN_DAYS_MILLIS: Long = 7L * DAY_MILLIS

fun isLegacyOfficialStoreName(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty()) return false
    val lower = clean.lowercase()
    return lower.contains("bazaar") ||
        lower.contains("bajar") ||
        lower.contains("bazar") ||
        lower.contains("बाज़ार") ||
        lower.contains("बाजार") ||
        lower == "nb official" ||
        lower == "nb studio official"
}

fun sanitizeStoreName(raw: String?, fallback: String = DEFAULT_SELLER_STORE_NAME): String {
    val clean = raw?.trim().orEmpty()
    return if (clean.isEmpty() || isLegacyOfficialStoreName(clean)) fallback else clean
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole {
    USER, SELLER, ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: USER
    }
}

enum class SellerStatus(val label: String) {
    NONE("Shopper Account"),
    PENDING("Pending Admin Approval"),
    APPROVED("Approved Seller"),
    REJECTED("Not Approved");

    companion object {
        fun fromRaw(raw: String?): SellerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class DeliveryStatus(val label: String) {
    NONE("Not a Delivery Partner"),
    PENDING("Pending Admin Approval"),
    APPROVED("Approved Delivery Boy"),
    REJECTED("Not Approved");

    companion object {
        fun fromRaw(raw: String?): DeliveryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class ProductCategory(val displayName: String) {
    ELECTRONICS("Electronics"),
    FASHION("Fashion"),
    HOME("Home"),
    BEAUTY("Beauty"),
    SPORTS("Sports"),
    GROCERIES("Groceries"),
    BOOKS("Books"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.displayName.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ProductImageKey(val key: String, val label: String) {
    HERO("hero", "Curated Collection"),
    ELECTRONICS("electronics", "Tech & Audio"),
    FASHION("fashion", "Fashion & Lifestyle"),
    HOME("home", "Home & Living"),
    URL("url", "Custom Image URL");

    companion object {
        fun fromRaw(raw: String?): ProductImageKey =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: HERO
    }
}

enum class ProductCondition(val displayName: String) {
    NEW("Brand New"),
    HANDMADE("Handmade"),
    ORGANIC("Fresh / Organic"),
    REFURBISHED("Refurbished");

    companion object {
        fun fromRaw(raw: String?): ProductCondition =
            entries.firstOrNull {
                it.displayName.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: NEW
    }
}

enum class OrderStatus(val label: String) {
    PLACED("Order Placed"),
    CONFIRMED("Confirmed"),
    SHIPPED("Shipped"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled"),
    RETURN_REQUESTED("Return Requested"),
    RETURN_APPROVED("Return Approved"),
    RETURNED("Returned & Refunded"),
    RETURN_REJECTED("Return Declined");

    val isInPipeline: Boolean
        get() = this == PLACED || this == CONFIRMED || this == SHIPPED || this == OUT_FOR_DELIVERY

    val isReturnStage: Boolean
        get() = this == RETURN_REQUESTED || this == RETURN_APPROVED

    val canBuyerCancel: Boolean
        get() = this == PLACED || this == CONFIRMED

    val isTerminal: Boolean
        get() = this == CANCELLED || this == RETURNED || this == RETURN_REJECTED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

enum class PaymentMethod(val label: String, val shortLabel: String) {
    COD("Cash on Delivery", "COD"),
    ONLINE("Online Payment (UPI)", "Online / UPI");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COD
    }
}

enum class PaymentStatus(val label: String) {
    COD_PENDING("Cash on Delivery"),
    COD_COLLECTED("Cash Collected"),
    ONLINE_PENDING_VERIFY("UPI Verify Pending"),
    PAID("Paid Online"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COD_PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val sellerPhotoUrl: String? = null,
    val role: String = UserRole.USER.name,
    val sellerStatus: String = SellerStatus.NONE.name,
    val deliveryStatus: String = DeliveryStatus.NONE.name,
    val deliveryVehicle: String? = null,
    val deliveryPhone: String? = null,
    val storeName: String? = null,
    val sellerNote: String? = null,
    val sellerLegalName: String? = null,
    val sellerContactPhone: String? = null,
    val sellerBusinessAddress: String? = null,
    val sellerAadhaarNumber: String? = null,
    val sellerAadhaarFrontUrl: String? = null,
    val sellerAadhaarBackUrl: String? = null,
    val primaryPhone: String? = null,
    val primaryPhoneVerified: Boolean = false,
    val secondaryPhone: String? = null,
    val addressLine: String? = null,
    val addressLandmark: String? = null,
    val addressCity: String? = null,
    val addressState: String? = null,
    val addressPincode: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationLabel: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val customerProfileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedSellerStatus: SellerStatus get() = SellerStatus.fromRaw(sellerStatus)
    val parsedDeliveryStatus: DeliveryStatus get() = DeliveryStatus.fromRaw(deliveryStatus)
    val isAdminUser: Boolean
        get() = parsedRole == UserRole.ADMIN || email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    val isSellerApproved: Boolean
        get() = parsedSellerStatus == SellerStatus.APPROVED
    val isDeliveryApproved: Boolean
        get() = parsedDeliveryStatus == DeliveryStatus.APPROVED
    val effectivePhotoUrl: String?
        get() = sellerPhotoUrl?.takeIf { it.isNotBlank() } ?: photoUrl?.takeIf { it.isNotBlank() }

    val formattedAddress: String
        get() = listOfNotNull(
            addressLine?.trim()?.takeIf { it.isNotEmpty() },
            addressLandmark?.trim()?.takeIf { it.isNotEmpty() }?.let { "Near $it" },
            listOfNotNull(
                addressCity?.trim()?.takeIf { it.isNotEmpty() },
                addressState?.trim()?.takeIf { it.isNotEmpty() }
            ).joinToString(", ").takeIf { it.isNotEmpty() },
            addressPincode?.trim()?.takeIf { it.isNotEmpty() }?.let { "PIN $it" }
        ).joinToString(", ")

    val hasSellerKycSubmitted: Boolean
        get() = !sellerLegalName.isNullOrBlank() &&
            !sellerAadhaarNumber.isNullOrBlank() &&
            !sellerAadhaarFrontUrl.isNullOrBlank()

    val maskedSellerAadhaar: String
        get() {
            val digits = sellerAadhaarNumber.orEmpty().filter { it.isDigit() }
            return if (digits.length == 12) "XXXX XXXX ${digits.takeLast(4)}" else "Not provided"
        }

    val sellerAadhaarPhotos: List<Pair<String, String>>
        get() = buildList {
            sellerAadhaarFrontUrl?.takeIf { it.isNotBlank() }?.let { add("Aadhaar Front" to it) }
            sellerAadhaarBackUrl?.takeIf { it.isNotBlank() }?.let { add("Aadhaar Back" to it) }
        }

    val hasCompleteCustomerDetails: Boolean
        get() = customerProfileCompleted &&
            PhoneValidator.isValidRealMobile(primaryPhone.orEmpty()) &&
            !addressLine.isNullOrBlank() &&
            !addressCity.isNullOrBlank() &&
            !addressState.isNullOrBlank() &&
            !addressPincode.isNullOrBlank()
}

object AadhaarValidator {
    private val blockedSequences = setOf(
        "234567890123",
        "987654321098",
        "222222222222",
        "333333333333",
        "444444444444",
        "555555555555",
        "666666666666",
        "777777777777",
        "888888888888",
        "999999999999"
    )

    fun normalizeDigits(raw: String): String = raw.filter { it.isDigit() }.take(12)

    fun validate(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != 12) {
            return "Please enter a valid 12-digit Aadhaar number."
        }
        if (digits.first() !in '2'..'9') {
            return "A valid Aadhaar number starts with digits 2 to 9."
        }
        if (digits in blockedSequences || digits.toSet().size <= 2) {
            return "Please enter your real Aadhaar number (dummy patterns are not accepted)."
        }
        return null
    }
}

@Keep
@IgnoreExtraProperties
data class ProductPhoto(
    val label: String = "",
    val url: String = ""
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerPhotoUrl: String? = null,
    val title: String = "",
    val headline: String? = null,
    val brand: String? = null,
    val unitOrSize: String? = null,
    val availableSizes: List<String> = emptyList(),
    val condition: String? = null,
    val highlights: String? = null,
    val additionalDetails: String? = null,
    val deliveryInfo: String? = null,
    val description: String = "",
    val category: String = ProductCategory.OTHER.displayName,
    val price: Double = 0.0,
    val originalPrice: Double? = null,
    val stock: Long = 0L,
    val imageKey: String = ProductImageKey.HERO.key,
    val imageUrl: String? = null,
    val galleryImages: List<ProductPhoto> = emptyList(),
    val active: Boolean = true,
    val rating: Double = 4.6,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() {
            val mrp = originalPrice ?: return 0
            if (mrp <= price || mrp <= 0.0) return 0
            return (((mrp - price) / mrp) * 100).toInt().coerceIn(1, 95)
        }

    val allPhotos: List<ProductPhoto>
        get() {
            val cleanGallery = galleryImages.filter { it.url.isNotBlank() }
            if (cleanGallery.isNotEmpty()) return cleanGallery
            val primary = imageUrl?.takeIf { it.isNotBlank() }
            return if (primary != null) listOf(ProductPhoto(label = "Front", url = primary)) else emptyList()
        }

    val coverImageUrl: String?
        get() = imageUrl?.takeIf { it.isNotBlank() } ?: galleryImages.firstOrNull { it.url.isNotBlank() }?.url
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val imageKey: String = ProductImageKey.HERO.key,
    val imageUrl: String? = null,
    val quantity: Long = 1L,
    val selectedSize: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val quantity: Long = 1L,
    val selectedSize: String? = null,
    val imageKey: String = ProductImageKey.HERO.key,
    val imageUrl: String? = null
)

val QUICK_SIZE_PRESETS: List<String> = listOf(
    "Free Size",
    "IND/4",
    "IND/5",
    "IND/6",
    "IND/7",
    "IND/8",
    "IND/9",
    "IND/10",
    "IND/11",
    "S",
    "M",
    "L",
    "XL",
    "XXL"
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",
    val buyerSecondaryPhone: String? = null,
    val shippingAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sellerId: String = "",
    val sellerName: String = "",
    val items: List<OrderItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val status: String = OrderStatus.PLACED.name,
    val billNumber: String? = null,
    val subtotalAmount: Double? = null,
    val gstAmount: Double? = null,
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.COD_PENDING.name,
    val paymentReference: String? = null,
    val codFeeAmount: Double = 0.0,
    val prepaidDiscountAmount: Double = 0.0,
    val labelPrinted: Boolean = false,
    val deliveryQrCode: String? = null,
    val deliveryBoyId: String? = null,
    val deliveryBoyName: String? = null,
    val deliveryBoyPhone: String? = null,
    val deliveredAt: Timestamp? = null,
    val cancelReason: String? = null,
    val cancelledBy: String? = null,
    val cancelledAt: Timestamp? = null,
    val returnReason: String? = null,
    val returnType: String? = null,
    val returnRequestedAt: Timestamp? = null,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedPaymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val parsedPaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    val isCashToCollectOnDelivery: Boolean
        get() = parsedPaymentMethod == PaymentMethod.COD &&
            parsedPaymentStatus == PaymentStatus.COD_PENDING &&
            !parsedStatus.isTerminal &&
            parsedStatus != OrderStatus.DELIVERED

    val effectiveDeliveryCode: String
        get() = deliveryQrCode?.takeIf { it.isNotBlank() } ?: "NB-${id.take(6).uppercase()}"

    val effectiveBillNumber: String
        get() = billNumber?.takeIf { it.isNotBlank() } ?: "INV-NB-${id.take(6).uppercase()}"

    val effectiveGstAmount: Double
        get() = gstAmount ?: roundMoney(totalAmount - (totalAmount / 1.12))

    val effectiveSubtotalAmount: Double
        get() = subtotalAmount ?: roundMoney(totalAmount - effectiveGstAmount)

    fun cancelDeadlineMillis(): Long? =
        createdAt?.toDate()?.time?.plus(SEVEN_DAYS_MILLIS)

    fun returnAnchorMillis(): Long? =
        (deliveredAt ?: updatedAt ?: createdAt)?.toDate()?.time

    fun returnDeadlineMillis(): Long? =
        returnAnchorMillis()?.plus(SEVEN_DAYS_MILLIS)

    fun isWithinSevenDayCancelWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val deadline = cancelDeadlineMillis() ?: return true
        return nowMillis <= deadline
    }

    fun isWithinSevenDayReturnWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val deadline = returnDeadlineMillis() ?: return true
        return nowMillis <= deadline
    }

    fun cancelDaysRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        val deadline = cancelDeadlineMillis() ?: return 7
        val diff = deadline - nowMillis
        if (diff <= 0L) return 0
        return kotlin.math.ceil(diff.toDouble() / DAY_MILLIS.toDouble()).toInt().coerceIn(1, 7)
    }

    fun returnDaysRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        val deadline = returnDeadlineMillis() ?: return 7
        val diff = deadline - nowMillis
        if (diff <= 0L) return 0
        return kotlin.math.ceil(diff.toDouble() / DAY_MILLIS.toDouble()).toInt().coerceIn(1, 7)
    }

    val canBuyerCancelWithinWindow: Boolean
        get() = parsedStatus.canBuyerCancel && isWithinSevenDayCancelWindow()

    val canBuyerReturnWithinWindow: Boolean
        get() = parsedStatus == OrderStatus.DELIVERED && isWithinSevenDayReturnWindow()

    fun toOrderBill(persisted: OrderBill? = null): OrderBill {
        if (persisted != null) {
            return persisted.copy(
                orderStatus = status,
                paymentMethod = paymentMethod,
                paymentStatus = paymentStatus,
                paymentReference = paymentReference ?: persisted.paymentReference,
                codFeeAmount = codFeeAmount,
                prepaidDiscountAmount = prepaidDiscountAmount,
                cancelReason = cancelReason ?: persisted.cancelReason,
                returnReason = returnReason ?: persisted.returnReason,
                returnType = returnType ?: persisted.returnType,
                adminNote = adminNote ?: persisted.adminNote
            )
        }
        return OrderBill(
            id = id,
            billNumber = effectiveBillNumber,
            orderId = id,
            buyerId = buyerId,
            buyerName = buyerName,
            buyerPhone = buyerPhone,
            buyerSecondaryPhone = buyerSecondaryPhone,
            shippingAddress = shippingAddress,
            latitude = latitude,
            longitude = longitude,
            sellerId = sellerId,
            sellerName = sellerName,
            items = items,
            taxableAmount = effectiveSubtotalAmount,
            gstAmount = effectiveGstAmount,
            shippingFee = 0.0,
            totalAmount = totalAmount,
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            paymentReference = paymentReference,
            codFeeAmount = codFeeAmount,
            prepaidDiscountAmount = prepaidDiscountAmount,
            deliveryQrCode = effectiveDeliveryCode,
            orderStatus = status,
            labelPrinted = labelPrinted,
            cancelReason = cancelReason,
            returnReason = returnReason,
            returnType = returnType,
            adminNote = adminNote,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}

@Keep
@IgnoreExtraProperties
data class OrderBill(
    @DocumentId val id: String = "",
    val billNumber: String = "",
    val orderId: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",
    val buyerSecondaryPhone: String? = null,
    val shippingAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sellerId: String = "",
    val sellerName: String = "",
    val items: List<OrderItem> = emptyList(),
    val taxableAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val shippingFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.COD_PENDING.name,
    val paymentReference: String? = null,
    val codFeeAmount: Double = 0.0,
    val prepaidDiscountAmount: Double = 0.0,
    val deliveryQrCode: String = "",
    val orderStatus: String = OrderStatus.PLACED.name,
    val labelPrinted: Boolean = false,
    val printedBy: String? = null,
    val cancelReason: String? = null,
    val returnReason: String? = null,
    val returnType: String? = null,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(orderStatus)
    val parsedPaymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val parsedPaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    val effectiveQrCode: String
        get() = deliveryQrCode.takeIf { it.isNotBlank() } ?: "NB-${orderId.take(6).uppercase()}"
}

enum class HelplineStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): HelplineStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class HelplineTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userPhone: String? = null,
    val orderId: String? = null,
    val billNumber: String? = null,
    val subject: String = "",
    val status: String = HelplineStatus.OPEN.name,
    val lastMessage: String = "",
    val lastSenderRole: String = "USER",
    val unreadByAdmin: Boolean = true,
    val unreadByUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: HelplineStatus get() = HelplineStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class HelplineMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val ticketOwnerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "USER",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceSettings(
    val openSellerMode: Boolean = false,
    val openDeliveryMode: Boolean = false,
    val codEnabled: Boolean = true,
    val onlinePaymentEnabled: Boolean = true,
    val codExtraFee: Double = 0.0,
    val codMinOrderAmount: Double = 0.0,
    val codMaxOrderAmount: Double = 50000.0,
    val onlinePrepaidDiscountPercent: Int = 0,
    val merchantUpiId: String? = null,
    val merchantUpiName: String? = "NB Shop",
    val onlinePaymentNote: String? = null,
    val offerEnabled: Boolean = false,
    val offerTitle: String? = null,
    val offerBadgeText: String? = null,
    val offerApplyMode: String = "ON_MRP",
    val globalOfferPercent: Int = 0,
    val categoryOffers: Map<String, Long> = emptyMap(),
    val productOffers: Map<String, Long> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCodEligibleForAmount(baseAmount: Double): Boolean =
        codEnabled && baseAmount >= codMinOrderAmount && baseAmount <= codMaxOrderAmount

    fun effectivePayeeName(): String =
        merchantUpiName?.trim()?.takeIf { it.isNotBlank() } ?: "NB Shop"

    fun effectiveUpiId(): String? =
        merchantUpiId?.trim()?.takeIf { it.contains("@") && it.length >= 5 }

    fun effectiveOfferTitle(): String =
        offerTitle?.trim()?.takeIf { it.isNotBlank() } ?: "Mega Offer"

    fun effectiveOfferBadge(): String =
        offerBadgeText?.trim()?.takeIf { it.isNotBlank() } ?: "OFFER"

    fun adminOfferPercentFor(product: Product): Pair<Int, String?> {
        if (!offerEnabled) return 0 to null
        val pOffer = productOffers[product.id]?.toInt()?.coerceIn(0, 80) ?: 0
        if (pOffer > 0) return pOffer to "PRODUCT"
        val cOffer = categoryOffers.entries.firstOrNull {
            it.key.equals(product.category, ignoreCase = true)
        }?.value?.toInt()?.coerceIn(0, 80) ?: 0
        if (cOffer > 0) return cOffer to "CATEGORY"
        val gOffer = globalOfferPercent.coerceIn(0, 80)
        if (gOffer > 0) return gOffer to "STORE"
        return 0 to null
    }

    fun maxActiveOfferPercent(products: List<Product> = emptyList()): Int {
        if (!offerEnabled) return 0
        val maxConfigured = maxOf(
            globalOfferPercent.coerceIn(0, 80),
            categoryOffers.values.maxOrNull()?.toInt()?.coerceIn(0, 80) ?: 0,
            productOffers.values.maxOrNull()?.toInt()?.coerceIn(0, 80) ?: 0
        )
        val maxResolved = products.maxOfOrNull { it.resolveOfferPricing(this).discountPercent } ?: 0
        return maxOf(maxConfigured, maxResolved)
    }

    fun hasAnyActiveOffer(): Boolean =
        offerEnabled && (
            globalOfferPercent > 0 ||
                categoryOffers.values.any { it > 0L } ||
                productOffers.values.any { it > 0L }
            )
}

data class ResolvedOfferPricing(
    val effectivePrice: Double,
    val mrpPrice: Double?,
    val discountPercent: Int,
    val adminOfferPercent: Int,
    val offerSource: String?
)

fun Product.resolveOfferPricing(settings: MarketplaceSettings): ResolvedOfferPricing {
    val (adminPct, source) = settings.adminOfferPercentFor(this)
    val baseMrp = maxOf(originalPrice ?: price, price)
    if (adminPct <= 0 || source == null) {
        return ResolvedOfferPricing(
            effectivePrice = price,
            mrpPrice = originalPrice,
            discountPercent = discountPercent,
            adminOfferPercent = 0,
            offerSource = null
        )
    }
    return if (settings.offerApplyMode.equals("EXTRA", ignoreCase = true)) {
        val finalPrice = roundMoney(maxOf(1.0, price * (100 - adminPct) / 100.0))
        val effectivePct = if (baseMrp > finalPrice && baseMrp > 0.0) {
            (((baseMrp - finalPrice) / baseMrp) * 100.0).toInt().coerceIn(1, 95)
        } else {
            adminPct.coerceIn(1, 95)
        }
        ResolvedOfferPricing(
            effectivePrice = finalPrice,
            mrpPrice = baseMrp,
            discountPercent = effectivePct,
            adminOfferPercent = adminPct,
            offerSource = source
        )
    } else {
        val finalPrice = roundMoney(maxOf(1.0, baseMrp * (100 - adminPct) / 100.0))
        ResolvedOfferPricing(
            effectivePrice = finalPrice,
            mrpPrice = baseMrp,
            discountPercent = adminPct.coerceIn(1, 80),
            adminOfferPercent = adminPct,
            offerSource = source
        )
    }
}

fun Product.withAppliedOffer(settings: MarketplaceSettings): Product {
    val resolved = resolveOfferPricing(settings)
    return if (resolved.adminOfferPercent > 0) {
        copy(
            price = resolved.effectivePrice,
            originalPrice = resolved.mrpPrice
        )
    } else {
        this
    }
}

fun roundMoney(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

fun mergeBillsWithOrders(bills: List<OrderBill>, orders: List<Order>): List<OrderBill> {
    val byOrderId = bills.associateBy { it.orderId.ifBlank { it.id } }
    val mergedFromOrders = orders.map { order ->
        order.toOrderBill(byOrderId[order.id])
    }
    val orderIds = orders.map { it.id }.toSet()
    val extraBills = bills.filter { it.orderId !in orderIds }
    return (mergedFromOrders + extraBills)
        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
}

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val sellerId: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val photos: List<String> = emptyList(),
    val verifiedPurchase: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)


