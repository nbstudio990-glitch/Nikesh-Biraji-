package com.example.data.repository

import android.util.Log
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AadhaarValidator
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.DeliveryStatus
import com.example.data.model.PhoneValidator
import com.example.data.model.SellerStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Cross-user profile observation blocked.")
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<UserProfile>(
                                { it.parsedSellerStatus != SellerStatus.PENDING },
                                { it.parsedSellerStatus != SellerStatus.APPROVED },
                                { it.displayName.lowercase() }
                            )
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

    suspend fun ensureUserProfile(
        firebaseUser: FirebaseUser,
        countryCode: String? = null,
        countryName: String? = null
    ): Result<Unit> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val email = firebaseUser.email?.trim()?.takeIf { it.length >= 3 }?.take(120)
                ?: "${uid.take(16)}@nbshop.app"
            val displayName = firebaseUser.displayName?.trim()?.takeIf { it.isNotBlank() }?.take(80)
                ?: email.substringBefore("@").ifBlank { "Shopper" }.take(80)
            val photoUrl = firebaseUser.photoUrl?.toString()?.take(500)
            val cleanCountryCode = countryCode?.trim()?.uppercase()?.takeIf { it.length in 2..3 && it.all { ch -> ch in 'A'..'Z' } }
            val cleanCountryName = countryName?.trim()?.takeIf { it.length in 2..60 }
            val isBootstrapAdmin = email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && firebaseUser.isEmailVerified

            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "role" to if (isBootstrapAdmin) UserRole.ADMIN.name else UserRole.USER.name,
                    "sellerStatus" to if (isBootstrapAdmin) SellerStatus.APPROVED.name else SellerStatus.NONE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) {
                    payload["photoUrl"] = photoUrl
                }
                if (cleanCountryCode != null) {
                    payload["countryCode"] = cleanCountryCode
                }
                if (cleanCountryName != null) {
                    payload["countryName"] = cleanCountryName
                }
                if (isBootstrapAdmin) {
                    payload["storeName"] = com.example.data.model.DEFAULT_SELLER_STORE_NAME
                }
                docRef.set(payload).await()
            } else {
                val currentDisplayName = existing.getString("displayName") ?: ""
                val currentPhotoUrl = existing.getString("photoUrl")
                val currentCountryCode = existing.getString("countryCode")
                val currentCountryName = existing.getString("countryName")
                val currentStoreName = existing.getString("storeName")
                val needsStoreMigration = com.example.data.model.isLegacyOfficialStoreName(currentStoreName)
                val needsCountryUpdate = (cleanCountryCode != null && currentCountryCode != cleanCountryCode) ||
                    (cleanCountryName != null && currentCountryName != cleanCountryName)
                if (currentDisplayName != displayName || currentPhotoUrl != photoUrl || needsCountryUpdate || needsStoreMigration) {
                    val updates = mutableMapOf<String, Any>(
                        "displayName" to displayName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!photoUrl.isNullOrBlank()) {
                        updates["photoUrl"] = photoUrl
                    }
                    if (cleanCountryCode != null) {
                        updates["countryCode"] = cleanCountryCode
                    }
                    if (cleanCountryName != null) {
                        updates["countryName"] = cleanCountryName
                    }
                    if (needsStoreMigration) {
                        updates["storeName"] = com.example.data.model.DEFAULT_SELLER_STORE_NAME
                    }
                    docRef.update(updates).await()
                }
            }

            if (isBootstrapAdmin) {
                try {
                    val adminRef = db.collection("admins").document(uid)
                    if (!adminRef.get().await().exists()) {
                        adminRef.set(
                            mapOf(
                                "userId" to uid,
                                "email" to email,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("UserRepository", "Optional admin marker sync skipped: ${e.message}")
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

    suspend fun requestSellerAccess(
        userId: String,
        storeName: String,
        legalName: String,
        contactPhone: String,
        businessAddress: String,
        aadhaarNumber: String,
        aadhaarFrontUrl: String,
        aadhaarBackUrl: String? = null,
        note: String = "",
        sellerPhotoUrl: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot submit seller request for another user." }
            val cleanStoreName = storeName.trim()
            require(cleanStoreName.length in 2..60) { "Store name must be 2 to 60 characters." }
            val cleanLegalName = legalName.trim()
            require(cleanLegalName.length in 2..80) { "Owner full name (as on Aadhaar) must be 2 to 80 characters." }
            val cleanPhone = contactPhone.trim()
            val normalizedPhone = PhoneValidator.validatePersonalMobile(cleanPhone, "Seller mobile number")
                .getOrElse { throw it }
            val cleanAddress = businessAddress.trim()
            require(cleanAddress.length in 5..240) { "Business/shop address must be 5 to 240 characters." }
            val cleanAadhaar = AadhaarValidator.normalizeDigits(aadhaarNumber)
            val aadhaarError = AadhaarValidator.validate(cleanAadhaar)
            require(aadhaarError == null) { aadhaarError ?: "Enter a valid 12-digit Aadhaar number." }
            val cleanFront = aadhaarFrontUrl.trim()
            require(cleanFront.isNotEmpty() && cleanFront.length <= 120_000) {
                "Aadhaar card front photo is required."
            }
            val cleanBack = aadhaarBackUrl?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanBack == null || cleanBack.length <= 120_000) {
                "Aadhaar card back photo is too large. Please pick another image."
            }
            val cleanNote = note.trim().take(300)
            val cleanPhoto = sellerPhotoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(120_000)

            val updates = mutableMapOf<String, Any>(
                "sellerStatus" to SellerStatus.PENDING.name,
                "storeName" to cleanStoreName,
                "sellerLegalName" to cleanLegalName,
                "sellerContactPhone" to normalizedPhone,
                "sellerBusinessAddress" to cleanAddress,
                "sellerAadhaarNumber" to cleanAadhaar,
                "sellerAadhaarFrontUrl" to cleanFront,
                "sellerNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanBack != null) {
                updates["sellerAadhaarBackUrl"] = cleanBack
            }
            if (cleanPhoto != null) {
                updates["sellerPhotoUrl"] = cleanPhoto
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSellerProfile(
        userId: String,
        storeName: String,
        bio: String,
        sellerPhotoUrl: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot update another user's seller profile." }
            val cleanStoreName = storeName.trim()
            require(cleanStoreName.length in 2..60) { "Store name must be 2 to 60 characters." }
            val cleanBio = bio.trim().take(300)
            val cleanPhoto = sellerPhotoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(120_000)

            val updates = mutableMapOf<String, Any>(
                "storeName" to cleanStoreName,
                "sellerNote" to cleanBio,
                "sellerPhotoUrl" to (cleanPhoto ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomerContactAndAddress(
        userId: String,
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
        locationLabel: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot update another user's delivery details." }
            val cleanName = fullName.trim().take(80)
            val cleanPrimary = com.example.data.model.PhoneValidator
                .validatePersonalMobile(primaryPhone, "Mobile Number")
                .getOrThrow()
                .take(25)
            val cleanSecondary = secondaryPhone.trim()
                .takeIf { it.isNotEmpty() }
                ?.let { raw ->
                    com.example.data.model.PhoneValidator
                        .validatePersonalMobile(raw, "Alternate Mobile Number")
                        .getOrThrow()
                        .take(25)
                }
            val cleanLine = addressLine.trim().take(160)
            val cleanLandmark = addressLandmark.trim().take(100)
            val cleanCity = addressCity.trim().take(60)
            val cleanState = addressState.trim().take(60)
            val cleanPincode = addressPincode.trim().take(12)
            val validCoords = latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
            val cleanLabel = locationLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(160)

            require(cleanName.isNotEmpty()) { "Please enter your full name." }
            if (cleanSecondary != null) {
                require(cleanSecondary != cleanPrimary) { "Alternate mobile number must be different from your main Mobile Number." }
            }
            val authPhone = auth.currentUser?.phoneNumber
                ?.takeIf { it.isNotBlank() }
                ?.let { com.example.data.model.PhoneValidator.normalizeToE164(it) }
            val actuallyVerified = primaryPhoneVerified &&
                !authPhone.isNullOrBlank() &&
                authPhone == cleanPrimary
            require(cleanLine.length in 3..160) { "Please enter house/flat no. and street address." }
            require(cleanCity.length in 2..60) { "Please enter city or town." }
            require(cleanState.length in 2..60) { "Please enter state." }
            require(cleanPincode.length in 4..12) { "Please enter a valid PIN code." }

            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "primaryPhone" to cleanPrimary,
                "primaryPhoneVerified" to actuallyVerified,
                "secondaryPhone" to (cleanSecondary ?: FieldValue.delete()),
                "addressLine" to cleanLine,
                "addressLandmark" to (cleanLandmark.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "addressCity" to cleanCity,
                "addressState" to cleanState,
                "addressPincode" to cleanPincode,
                "latitude" to (if (validCoords) latitude!! else FieldValue.delete()),
                "longitude" to (if (validCoords) longitude!! else FieldValue.delete()),
                "locationLabel" to (cleanLabel ?: FieldValue.delete()),
                "customerProfileCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateSellerAccess(
        targetUser: UserProfile,
        approve: Boolean,
        overrideStoreName: String? = null
    ): Result<Unit> {
        val targetId = targetUser.userId.ifBlank { targetUser.id }
        val path = "users/$targetId"
        return try {
            requireUserId()
            require(targetId.isNotBlank()) { "Target user ID cannot be blank." }
            val newRole = when {
                targetUser.isAdminUser -> UserRole.ADMIN.name
                approve -> UserRole.SELLER.name
                else -> UserRole.USER.name
            }
            val newStatus = if (approve) SellerStatus.APPROVED.name else SellerStatus.REJECTED.name
            val resolvedStoreName = overrideStoreName?.trim()?.takeIf { it.length in 2..60 }
                ?: targetUser.storeName?.trim()?.takeIf { it.length in 2..60 }
                ?: if (approve) "${targetUser.displayName.take(45)} Store".trim() else null

            val updates = mutableMapOf<String, Any>(
                "role" to newRole,
                "sellerStatus" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedStoreName != null) {
                updates["storeName"] = resolvedStoreName
            }
            db.collection("users").document(targetId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMarketplaceSettings(): Flow<com.example.data.model.MarketplaceSettings> = flow {
        val uid = requireUserId()
        val path = "settings/marketplace"
        emitAll(
            db.collection("settings").document("marketplace")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        com.example.data.model.MarketplaceSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: com.example.data.model.MarketplaceSettings(openSellerMode = false)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun setOpenSellerMode(enabled: Boolean): Result<Unit> {
        val path = "settings/marketplace"
        return try {
            requireUserId()
            val docRef = db.collection("settings").document("marketplace")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "openSellerMode" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "openSellerMode" to enabled,
                        "openDeliveryMode" to false,
                        "codEnabled" to true,
                        "onlinePaymentEnabled" to true,
                        "codExtraFee" to 0.0,
                        "codMinOrderAmount" to 0.0,
                        "codMaxOrderAmount" to 50000.0,
                        "onlinePrepaidDiscountPercent" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setOpenDeliveryMode(enabled: Boolean): Result<Unit> {
        val path = "settings/marketplace"
        return try {
            requireUserId()
            val docRef = db.collection("settings").document("marketplace")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "openDeliveryMode" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "openSellerMode" to false,
                        "openDeliveryMode" to enabled,
                        "codEnabled" to true,
                        "onlinePaymentEnabled" to true,
                        "codExtraFee" to 0.0,
                        "codMinOrderAmount" to 0.0,
                        "codMaxOrderAmount" to 50000.0,
                        "onlinePrepaidDiscountPercent" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentSettings(
        codEnabled: Boolean,
        onlinePaymentEnabled: Boolean,
        codExtraFee: Double,
        codMinOrderAmount: Double,
        codMaxOrderAmount: Double,
        onlinePrepaidDiscountPercent: Int,
        merchantUpiId: String?,
        merchantUpiName: String?,
        onlinePaymentNote: String?
    ): Result<Unit> {
        val path = "settings/marketplace"
        return try {
            requireUserId()
            require(codExtraFee in 0.0..10000.0) { "COD charge must be between ₹0 and ₹10,000." }
            require(codMinOrderAmount in 0.0..1000000.0) { "Minimum COD order limit is out of bounds." }
            require(codMaxOrderAmount in 0.0..10000000.0 && codMaxOrderAmount >= codMinOrderAmount) {
                "Maximum COD limit must be greater than or equal to Minimum COD limit."
            }
            require(onlinePrepaidDiscountPercent in 0..50) { "Online discount must be between 0% and 50%." }

            val cleanUpiId = merchantUpiId?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanUpiId != null) {
                require(cleanUpiId.length in 3..100 && cleanUpiId.contains("@")) {
                    "Enter a valid Merchant UPI ID (example: nbshop@upi)."
                }
            }
            val cleanUpiName = merchantUpiName?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanUpiName != null) {
                require(cleanUpiName.length in 2..60) { "Merchant Payee Name must be 2 to 60 characters." }
            }
            val cleanNote = onlinePaymentNote?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val docRef = db.collection("settings").document("marketplace")
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "codEnabled" to codEnabled,
                    "onlinePaymentEnabled" to onlinePaymentEnabled,
                    "codExtraFee" to codExtraFee,
                    "codMinOrderAmount" to codMinOrderAmount,
                    "codMaxOrderAmount" to codMaxOrderAmount,
                    "onlinePrepaidDiscountPercent" to onlinePrepaidDiscountPercent,
                    "merchantUpiId" to (cleanUpiId ?: FieldValue.delete()),
                    "merchantUpiName" to (cleanUpiName ?: FieldValue.delete()),
                    "onlinePaymentNote" to (cleanNote ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "openSellerMode" to false,
                    "openDeliveryMode" to false,
                    "codEnabled" to codEnabled,
                    "onlinePaymentEnabled" to onlinePaymentEnabled,
                    "codExtraFee" to codExtraFee,
                    "codMinOrderAmount" to codMinOrderAmount,
                    "codMaxOrderAmount" to codMaxOrderAmount,
                    "onlinePrepaidDiscountPercent" to onlinePrepaidDiscountPercent,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUpiId != null) payload["merchantUpiId"] = cleanUpiId
                if (cleanUpiName != null) payload["merchantUpiName"] = cleanUpiName
                if (cleanNote != null) payload["onlinePaymentNote"] = cleanNote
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

    suspend fun saveOfferSettings(
        offerEnabled: Boolean,
        offerTitle: String?,
        offerBadgeText: String?,
        offerApplyMode: String,
        globalOfferPercent: Int,
        categoryOffers: Map<String, Long>,
        productOffers: Map<String, Long>
    ): Result<Unit> {
        val path = "settings/marketplace"
        return try {
            requireUserId()
            require(globalOfferPercent in 0..80) { "Storewide offer must be between 0% and 80%." }
            val cleanMode = if (offerApplyMode.equals("EXTRA", ignoreCase = true)) "EXTRA" else "ON_MRP"
            val cleanTitle = offerTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(60)
            val cleanBadge = offerBadgeText?.trim()?.takeIf { it.isNotEmpty() }?.take(24)
            val cleanCategoryOffers = categoryOffers
                .mapValues { (_, v) -> v.coerceIn(0L, 80L) }
                .filterValues { it > 0L }
                .entries.take(16)
                .associate { it.key to it.value }
            val cleanProductOffers = productOffers
                .mapValues { (_, v) -> v.coerceIn(0L, 80L) }
                .filterValues { it > 0L }
                .entries.take(100)
                .associate { it.key to it.value }

            val docRef = db.collection("settings").document("marketplace")
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "offerEnabled" to offerEnabled,
                    "offerTitle" to (cleanTitle ?: FieldValue.delete()),
                    "offerBadgeText" to (cleanBadge ?: FieldValue.delete()),
                    "offerApplyMode" to cleanMode,
                    "globalOfferPercent" to globalOfferPercent,
                    "categoryOffers" to cleanCategoryOffers,
                    "productOffers" to cleanProductOffers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "openSellerMode" to false,
                    "openDeliveryMode" to false,
                    "codEnabled" to true,
                    "onlinePaymentEnabled" to true,
                    "codExtraFee" to 0.0,
                    "codMinOrderAmount" to 0.0,
                    "codMaxOrderAmount" to 50000.0,
                    "onlinePrepaidDiscountPercent" to 0,
                    "offerEnabled" to offerEnabled,
                    "offerApplyMode" to cleanMode,
                    "globalOfferPercent" to globalOfferPercent,
                    "categoryOffers" to cleanCategoryOffers,
                    "productOffers" to cleanProductOffers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanTitle != null) payload["offerTitle"] = cleanTitle
                if (cleanBadge != null) payload["offerBadgeText"] = cleanBadge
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

    suspend fun requestDeliveryAccess(
        userId: String,
        vehicleInfo: String,
        phone: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot submit delivery request for another user." }
            val cleanVehicle = vehicleInfo.trim().take(80)
            val cleanPhone = phone.trim().take(25)
            require(cleanVehicle.length >= 2) { "Please enter your vehicle or transport details." }
            require(cleanPhone.length in 6..25) { "Please enter a valid contact phone number." }

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "deliveryStatus" to DeliveryStatus.PENDING.name,
                        "deliveryVehicle" to cleanVehicle,
                        "deliveryPhone" to cleanPhone,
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

    suspend fun adminUpdateDeliveryAccess(
        targetUser: UserProfile,
        approve: Boolean
    ): Result<Unit> {
        val targetId = targetUser.userId.ifBlank { targetUser.id }
        val path = "users/$targetId"
        return try {
            requireUserId()
            require(targetId.isNotBlank()) { "Target user ID cannot be blank." }
            val newStatus = if (approve) DeliveryStatus.APPROVED.name else DeliveryStatus.REJECTED.name
            db.collection("users").document(targetId)
                .update(
                    mapOf(
                        "deliveryStatus" to newStatus,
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
}
