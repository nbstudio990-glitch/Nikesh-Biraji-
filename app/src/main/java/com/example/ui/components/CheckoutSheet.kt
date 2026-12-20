package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MarketplaceSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.PhoneValidator
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.roundMoney
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderCheckoutSheet(
    title: String,
    userProfile: UserProfile?,
    defaultBuyerName: String,
    marketplaceSettings: MarketplaceSettings = MarketplaceSettings(),
    directProduct: Product? = null,
    initialQuantity: Long = 1L,
    selectedSize: String? = null,
    cartSubtotal: Double = 0.0,
    cartItemCount: Long = 0L,
    sellerParcelTotals: List<Double> = emptyList(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmOrder: (
        name: String,
        primaryPhone: String,
        secondaryPhone: String,
        fullAddress: String,
        latitude: Double?,
        longitude: Double?,
        quantity: Long,
        paymentMethod: PaymentMethod,
        paymentReference: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quantity by remember(directProduct?.id, initialQuantity) {
        mutableLongStateOf(initialQuantity.coerceAtLeast(1L))
    }

    var name by remember(userProfile?.displayName, defaultBuyerName) {
        mutableStateOf(userProfile?.displayName?.takeIf { it.isNotBlank() } ?: defaultBuyerName)
    }
    var primaryPhone by remember(userProfile?.primaryPhone) {
        mutableStateOf(userProfile?.primaryPhone.orEmpty())
    }
    var addressLine by remember(userProfile?.addressLine) {
        mutableStateOf(userProfile?.addressLine.orEmpty())
    }
    var addressLandmark by remember(userProfile?.addressLandmark) {
        mutableStateOf(userProfile?.addressLandmark.orEmpty())
    }
    var addressCity by remember(userProfile?.addressCity) {
        mutableStateOf(userProfile?.addressCity.orEmpty())
    }
    var addressState by remember(userProfile?.addressState) {
        mutableStateOf(userProfile?.addressState.orEmpty())
    }
    var addressPincode by remember(userProfile?.addressPincode) {
        mutableStateOf(userProfile?.addressPincode.orEmpty())
    }
    var latitude by remember(userProfile?.latitude) {
        mutableStateOf(userProfile?.latitude)
    }
    var longitude by remember(userProfile?.longitude) {
        mutableStateOf(userProfile?.longitude)
    }
    var locationLabel by remember(userProfile?.locationLabel) {
        mutableStateOf(userProfile?.locationLabel)
    }
    var showMapPicker by remember { mutableStateOf(false) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val gpsScope = rememberCoroutineScope()

    fun detectOrderGpsLocation() {
        gpsScope.launch {
            isDetectingGps = true
            gpsError = null
            val detected = autoDetectCurrentLocation(context)
            isDetectingGps = false
            if (detected != null) {
                latitude = detected.latitude
                longitude = detected.longitude
                locationLabel = detected.label
                if (detected.addressLine.isNotBlank()) addressLine = detected.addressLine
                if (detected.landmark.isNotBlank()) addressLandmark = detected.landmark
                if (detected.city.isNotBlank()) addressCity = detected.city
                if (detected.state.isNotBlank()) addressState = detected.state
                if (detected.pincode.isNotBlank()) addressPincode = detected.pincode
                validationError = null
                Toast.makeText(context, "Current GPS location locked!", Toast.LENGTH_SHORT).show()
            } else {
                gpsError = "GPS location abhi nahi mili. Phone GPS ON karein ya Pin on Map use karein."
            }
        }
    }

    val orderLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectOrderGpsLocation()
        } else {
            gpsError = "Location permission denied. Auto-GPS ke liye permission Allow karein."
        }
    }

    val baseAmount = if (directProduct != null) {
        roundMoney(directProduct.price * quantity)
    } else {
        roundMoney(cartSubtotal)
    }
    val parcelSubtotals = if (directProduct != null) {
        listOf(baseAmount)
    } else {
        sellerParcelTotals.ifEmpty { listOf(baseAmount) }
    }
    val codEligible = marketplaceSettings.codEnabled &&
        parcelSubtotals.all { marketplaceSettings.isCodEligibleForAmount(it) }
    val onlineEligible = marketplaceSettings.onlinePaymentEnabled

    var selectedPaymentMethod by remember {
        mutableStateOf<PaymentMethod?>(
            when {
                codEligible -> PaymentMethod.COD
                onlineEligible -> PaymentMethod.ONLINE
                else -> null
            }
        )
    }
    var paymentReference by remember { mutableStateOf("") }

    LaunchedEffect(codEligible, onlineEligible) {
        selectedPaymentMethod = when {
            selectedPaymentMethod == PaymentMethod.COD && codEligible -> PaymentMethod.COD
            selectedPaymentMethod == PaymentMethod.ONLINE && onlineEligible -> PaymentMethod.ONLINE
            codEligible -> PaymentMethod.COD
            onlineEligible -> PaymentMethod.ONLINE
            else -> null
        }
    }

    val codFeeAmount = if (selectedPaymentMethod == PaymentMethod.COD && codEligible) {
        roundMoney(marketplaceSettings.codExtraFee.coerceAtLeast(0.0))
    } else {
        0.0
    }
    val prepaidDiscountAmount = if (
        selectedPaymentMethod == PaymentMethod.ONLINE &&
        onlineEligible &&
        marketplaceSettings.onlinePrepaidDiscountPercent > 0
    ) {
        roundMoney(baseAmount * marketplaceSettings.onlinePrepaidDiscountPercent / 100.0)
    } else {
        0.0
    }
    val totalAmount = roundMoney((baseAmount - prepaidDiscountAmount + codFeeAmount).coerceAtLeast(1.0))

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black,
                    shadowElevation = 2.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_nb_shop_logo),
                        contentDescription = "NB Shop logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "NB SHOP · SECURE BILLING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (directProduct != null) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductArtwork(
                            imageKey = directProduct.imageKey,
                            imageUrl = directProduct.coverImageUrl,
                            contentDescription = directProduct.title,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = com.example.data.model.sanitizeStoreName(directProduct.sellerName),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = directProduct.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!selectedSize.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Size: $selectedSize",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${formatCurrency(directProduct.price)} × $quantity",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(
                                onClick = { if (quantity > 1L) quantity -= 1L },
                                enabled = quantity > 1L
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                            }
                            Text(
                                text = quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            FilledTonalIconButton(
                                onClick = { if (quantity < directProduct.stock.coerceAtMost(99L)) quantity += 1L },
                                enabled = quantity < directProduct.stock.coerceAtMost(99L)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$cartItemCount items ready for order · Free standard delivery",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (userProfile?.primaryPhoneVerified == true) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Verified profile pre-filled. Review & confirm your delivery address.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text("Recipient Full Name") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_name_input")
            )

            val isPrimaryPhoneLocked = userProfile?.primaryPhoneVerified == true &&
                PhoneValidator.isValidRealMobile(userProfile.primaryPhone.orEmpty())
            val checkoutPhoneCheck = remember(primaryPhone) {
                if (primaryPhone.isBlank()) null
                else PhoneValidator.validatePersonalMobile(primaryPhone, "Mobile Number")
            }
            val checkoutPhoneDigits = remember(primaryPhone) { primaryPhone.filter { it.isDigit() }.length }
            val showCheckoutPhoneError = !isPrimaryPhoneLocked && checkoutPhoneCheck?.isFailure == true && checkoutPhoneDigits >= 10
            val isCheckoutPhoneValid = checkoutPhoneCheck?.isSuccess == true

            OutlinedTextField(
                value = primaryPhone,
                onValueChange = {
                    if (!isPrimaryPhoneLocked) {
                        primaryPhone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' }.take(16)
                        validationError = null
                    }
                },
                readOnly = isPrimaryPhoneLocked,
                label = {
                    Text(if (isPrimaryPhoneLocked) "Mobile Number (OTP Verified)" else "Real Mobile Number (For Delivery)")
                },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                trailingIcon = when {
                    isPrimaryPhoneLocked -> {
                        {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "OTP Verified",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    isCheckoutPhoneValid -> {
                        {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Valid real mobile number",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    showCheckoutPhoneError -> {
                        {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Invalid or fake number",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    else -> null
                },
                isError = showCheckoutPhoneError,
                supportingText = {
                    when {
                        isPrimaryPhoneLocked -> Text("Locked to your OTP-verified personal mobile (change in Account)")
                        showCheckoutPhoneError -> Text(
                            text = checkoutPhoneCheck?.exceptionOrNull()?.message
                                ?: "Fake number allowed nahi hai. Apna real number dalein.",
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> Text("Delivery team isi real number par call karegi — fake number allowed nahi.")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_phone_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Full Delivery Address",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (hasLocationPermission(context)) {
                            detectOrderGpsLocation()
                        } else {
                            orderLocationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isDetectingGps,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("checkout_find_my_location_button")
                ) {
                    if (isDetectingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isDetectingGps) "Finding…" else "Find My Location")
                }

                FilledTonalButton(
                    onClick = { showMapPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("checkout_map_picker_button")
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (latitude != null) "Adjust Pin" else "Pin on Map")
                }
            }

            if (!gpsError.isNullOrBlank()) {
                Text(
                    text = gpsError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (latitude != null && longitude != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pinned Map Location: ${locationLabel?.takeIf { it.isNotBlank() } ?: String.format(Locale.US, "%.4f, %.4f", latitude, longitude)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = addressLine,
                onValueChange = { addressLine = it; validationError = null },
                label = { Text("House / Flat / Street Area") },
                leadingIcon = { Icon(Icons.Rounded.HomeWork, contentDescription = null) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_address_input")
            )

            OutlinedTextField(
                value = addressLandmark,
                onValueChange = { addressLandmark = it; validationError = null },
                label = { Text("Landmark (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = addressCity,
                    onValueChange = { addressCity = it; validationError = null },
                    label = { Text("City / Town") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = addressState,
                    onValueChange = { addressState = it; validationError = null },
                    label = { Text("State") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = addressPincode,
                onValueChange = { addressPincode = it.filter { ch -> ch.isDigit() || ch == '-' }.take(12); validationError = null },
                label = { Text("PIN Code") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Payment Method Selection (Controlled dynamically by Admin settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (codEligible && onlineEligible) "COD & Online Active" else "Admin Controlled",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!codEligible && !onlineEligible) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (!marketplaceSettings.codEnabled && !marketplaceSettings.onlinePaymentEnabled) {
                                "Checkout is temporarily paused: Admin has disabled both COD and Online payments."
                            } else {
                                "COD is limited to ₹${marketplaceSettings.codMinOrderAmount.toInt()}–₹${marketplaceSettings.codMaxOrderAmount.toInt()} per seller parcel and Online Payment is disabled."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            } else {
                // Option 1: Cash on Delivery (COD)
                val codSelected = selectedPaymentMethod == PaymentMethod.COD
                val codReason = when {
                    !marketplaceSettings.codEnabled -> "Temporarily disabled by NB Shop Admin"
                    !codEligible -> "Valid only for orders ₹${marketplaceSettings.codMinOrderAmount.toInt()}–₹${marketplaceSettings.codMaxOrderAmount.toInt()}"
                    else -> null
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        !codEligible -> MaterialTheme.colorScheme.surfaceContainerLowest
                        codSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (codSelected) 1.6.dp else 1.dp,
                        color = if (codSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = codEligible && !isBusy) {
                            selectedPaymentMethod = PaymentMethod.COD
                            validationError = null
                        }
                        .testTag("payment_option_cod")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = codSelected,
                            onClick = if (codEligible && !isBusy) {
                                {
                                    selectedPaymentMethod = PaymentMethod.COD
                                    validationError = null
                                }
                            } else null,
                            enabled = codEligible && !isBusy
                        )
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = if (codEligible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cash on Delivery (COD)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (codEligible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = codReason ?: "Pay cash at your doorstep when parcel arrives",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (codReason != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (codEligible) {
                            Surface(
                                color = if (marketplaceSettings.codExtraFee > 0.0) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (marketplaceSettings.codExtraFee > 0.0) {
                                        "+${formatCurrency(marketplaceSettings.codExtraFee)}"
                                    } else {
                                        "Free COD"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (marketplaceSettings.codExtraFee > 0.0) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Option 2: Online Payment (UPI / Prepaid)
                val onlineSelected = selectedPaymentMethod == PaymentMethod.ONLINE
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        !onlineEligible -> MaterialTheme.colorScheme.surfaceContainerLowest
                        onlineSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (onlineSelected) 1.6.dp else 1.dp,
                        color = if (onlineSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = onlineEligible && !isBusy) {
                            selectedPaymentMethod = PaymentMethod.ONLINE
                            validationError = null
                        }
                        .testTag("payment_option_online")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = onlineSelected,
                            onClick = if (onlineEligible && !isBusy) {
                                {
                                    selectedPaymentMethod = PaymentMethod.ONLINE
                                    validationError = null
                                }
                            } else null,
                            enabled = onlineEligible && !isBusy
                        )
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = if (onlineEligible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Online Payment (UPI / Prepaid)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (onlineEligible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (onlineEligible) {
                                    "Pay via GPay, PhonePe, Paytm or BHIM & enter UTR"
                                } else {
                                    "Temporarily disabled by NB Shop Admin"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (onlineEligible) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                            )
                        }
                        if (onlineEligible && marketplaceSettings.onlinePrepaidDiscountPercent > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "-${marketplaceSettings.onlinePrepaidDiscountPercent}% Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Online UPI Details + Pay App Intent + UTR Input
                if (selectedPaymentMethod == PaymentMethod.ONLINE && onlineEligible) {
                    val upiId = marketplaceSettings.effectiveUpiId()
                    val payeeName = marketplaceSettings.effectivePayeeName()
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (upiId != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pay to $payeeName",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "UPI ID: $upiId",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("NB Shop UPI ID", upiId))
                                            Toast.makeText(context, "UPI ID copied: $upiId", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("checkout_copy_upi_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy UPI ID"
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = {
                                        val upiUri = Uri.Builder()
                                            .scheme("upi")
                                            .authority("pay")
                                            .appendQueryParameter("pa", upiId)
                                            .appendQueryParameter("pn", payeeName)
                                            .appendQueryParameter("tn", "NB Shop Order")
                                            .appendQueryParameter("am", String.format(Locale.US, "%.2f", totalAmount))
                                            .appendQueryParameter("cu", "INR")
                                            .build()
                                        val payIntent = Intent(Intent.ACTION_VIEW, upiUri)
                                        try {
                                            context.startActivity(payIntent)
                                        } catch (_: Exception) {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("NB Shop UPI ID", upiId))
                                            Toast.makeText(
                                                context,
                                                "No UPI app found — UPI ID copied ($upiId). Pay & enter UTR below.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("checkout_upi_pay_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Pay ${formatCurrency(totalAmount)} via UPI App")
                                }
                            } else {
                                Text(
                                    text = "Transfer ${formatCurrency(totalAmount)} to $payeeName via UPI and enter your Transaction / UTR Reference below for instant verification.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            marketplaceSettings.onlinePaymentNote?.takeIf { it.isNotBlank() }?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            OutlinedTextField(
                                value = paymentReference,
                                onValueChange = {
                                    paymentReference = it.take(80)
                                    validationError = null
                                },
                                label = { Text("UPI Transaction ID / UTR Ref *") },
                                placeholder = { Text("e.g. 421809561234") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Receipt, contentDescription = null)
                                },
                                supportingText = {
                                    Text("Enter 6+ character UTR/reference after paying online")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_payment_ref_input")
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Price Breakdown
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Items Subtotal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatCurrency(baseAmount),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (codFeeAmount > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "COD Handling Charge",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "+${formatCurrency(codFeeAmount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                if (prepaidDiscountAmount > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Online Prepaid Discount (${marketplaceSettings.onlinePrepaidDiscountPercent}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "-${formatCurrency(prepaidDiscountAmount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Payable Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = formatCurrency(totalAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val primaryCheck = PhoneValidator.validatePersonalMobile(primaryPhone, "Mobile Number")
                        val cleanPhone1 = primaryCheck.getOrNull()
                        val chosenMethod = selectedPaymentMethod
                        val cleanPaymentRef = paymentReference.trim()
                        when {
                            name.trim().isBlank() -> validationError = "Enter recipient name."
                            primaryCheck.isFailure -> validationError = primaryCheck.exceptionOrNull()?.message
                            addressLine.trim().length < 3 -> validationError = "Enter complete house/street address."
                            addressCity.trim().length < 2 -> validationError = "Enter city or town."
                            addressState.trim().length < 2 -> validationError = "Enter state."
                            addressPincode.trim().length < 4 -> validationError = "Enter PIN code."
                            chosenMethod == null -> validationError = "Checkout payment methods are currently disabled by Admin."
                            chosenMethod == PaymentMethod.COD && !codEligible -> validationError = "Cash on Delivery is unavailable for this order."
                            chosenMethod == PaymentMethod.ONLINE && !onlineEligible -> validationError = "Online Payment is currently disabled by Admin."
                            chosenMethod == PaymentMethod.ONLINE && cleanPaymentRef.length < 6 ->
                                validationError = "Enter your 6+ character UPI Transaction ID / UTR reference."
                            cleanPhone1 != null -> {
                                val combinedAddress = listOfNotNull(
                                    addressLine.trim(),
                                    addressLandmark.trim().takeIf { it.isNotEmpty() }?.let { "Near $it" },
                                    "${addressCity.trim()}, ${addressState.trim()}",
                                    "PIN ${addressPincode.trim()}"
                                ).joinToString(", ").take(300)
                                onConfirmOrder(
                                    name.trim(),
                                    cleanPhone1,
                                    "",
                                    combinedAddress,
                                    latitude,
                                    longitude,
                                    quantity,
                                    chosenMethod,
                                    if (chosenMethod == PaymentMethod.ONLINE) cleanPaymentRef else null
                                )
                            }
                        }
                    },
                    enabled = !isBusy && selectedPaymentMethod != null,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("confirm_place_order_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (selectedPaymentMethod == PaymentMethod.ONLINE) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.FlashOn
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedPaymentMethod == PaymentMethod.ONLINE) "Confirm Paid Order" else "Place COD Order",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showMapPicker) {
        val searchSeed = listOfNotNull(
            addressLine.trim().takeIf { it.isNotEmpty() },
            addressCity.trim().takeIf { it.isNotEmpty() },
            addressPincode.trim().takeIf { it.isNotEmpty() }
        ).joinToString(", ")
        MapLocationPickerSheet(
            initialLatitude = latitude,
            initialLongitude = longitude,
            initialQuery = searchSeed,
            onDismiss = { showMapPicker = false },
            onConfirmLocation = { picked ->
                latitude = picked.latitude
                longitude = picked.longitude
                locationLabel = picked.label
                if (picked.addressLine.isNotBlank()) addressLine = picked.addressLine
                if (picked.landmark.isNotBlank() && addressLandmark.isBlank()) addressLandmark = picked.landmark
                if (picked.city.isNotBlank()) addressCity = picked.city
                if (picked.state.isNotBlank()) addressState = picked.state
                if (picked.pincode.isNotBlank()) addressPincode = picked.pincode
                validationError = null
                showMapPicker = false
            }
        )
    }
}
