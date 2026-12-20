package com.example.ui.auth

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.model.PhoneValidator
import com.example.data.model.UserProfile
import com.example.ui.components.MapLocationPickerSheet
import com.example.ui.components.autoDetectCurrentLocation
import com.example.ui.components.hasLocationPermission
import com.example.ui.components.openLocationInGoogleMaps
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.concurrent.TimeUnit

internal tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

fun normalizePhoneForVerification(raw: String): String = PhoneValidator.normalizeToE164(raw)

fun hasValidPhoneDigits(raw: String): Boolean = PhoneValidator.isValidRealMobile(raw)

private fun isPhoneSignInDisabledError(e: FirebaseException): Boolean {
    if (e is FirebaseAuthException) {
        val code = e.errorCode
        return code.equals("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            e.message?.contains("operation-not-allowed", ignoreCase = true) == true ||
            e.message?.contains("SMS unable to be sent", ignoreCase = true) == true
    }
    return false
}

private fun mapPhoneVerificationError(e: FirebaseException): String {
    if (e is FirebaseAuthInvalidCredentialsException) {
        return "Invalid or unreachable mobile number rejected. Apna real personal mobile number country code ke saath dalein (e.g. +919835XXXXXX)."
    }
    if (e is FirebaseTooManyRequestsException) {
        return "Bahut zyada OTP requests bheji gayi hain. Kuch minutes baad retry karein."
    }
    if (e is FirebaseNetworkException) {
        return "Real SMS OTP bhejne ke liye internet connection zaroori hai."
    }
    if (isPhoneSignInDisabledError(e)) {
        return "SMS OTP abhi off hai, par aapka Gmail direct sign-in pehle se verified hai. Aap seedha 'Save & Continue to Shop' dabakar app use kar sakte hain."
    }
    return "Real SMS OTP nahi bheja ja saka: ${e.localizedMessage ?: "Verification failed."}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerSetupGateScreen(
    userProfile: UserProfile?,
    currentUserEmail: String,
    defaultDisplayName: String,
    snackbarHostState: SnackbarHostState,
    isBusy: Boolean,
    onSaveDetails: (
        fullName: String,
        primaryPhone: String,
        primaryPhoneVerified: Boolean,
        secondaryPhone: String,
        addressLine: String,
        addressLandmark: String,
        addressCity: String,
        addressState: String,
        addressPincode: String,
        latitude: Double?,
        longitude: Double?,
        locationLabel: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NB Shop", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = currentUserEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { signOutUser(credentialManager = credentialManager, scope = scope) },
                        modifier = Modifier.testTag("setup_sign_out_button")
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
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "DIRECT GMAIL SIGN-IN · AUTO GPS",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Gmail Verified & Quick Setup",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Aapka Gmail account direct sign-in se verify ho chuka hai. Bas apna real contact number aur Auto GPS delivery address save karke shop kholein.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                CustomerAddressPhoneForm(
                    userProfile = userProfile,
                    defaultDisplayName = defaultDisplayName,
                    isBusy = isBusy,
                    submitLabel = "Save & Continue to Shop",
                    onSwitchAccount = {
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    },
                    onSave = { name, phone1, verified, phone2, line, landmark, city, state, pin, lat, lon, label ->
                        onSaveDetails(name, phone1, verified, phone2, line, landmark, city, state, pin, lat, lon, label)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileEditorSheet(
    userProfile: UserProfile?,
    defaultDisplayName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveDetails: (
        fullName: String,
        primaryPhone: String,
        primaryPhoneVerified: Boolean,
        secondaryPhone: String,
        addressLine: String,
        addressLandmark: String,
        addressCity: String,
        addressState: String,
        addressPincode: String,
        latitude: Double?,
        longitude: Double?,
        locationLabel: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Text(
                text = "Delivery Address & Mobile Number",
                style = MaterialTheme.typography.headlineSmall
            )
            CustomerAddressPhoneForm(
                userProfile = userProfile,
                defaultDisplayName = defaultDisplayName,
                isBusy = isBusy,
                submitLabel = "Update Address & Mobile",
                onCancel = onDismiss,
                onSave = onSaveDetails
            )
        }
    }
}

@Composable
fun CustomerAddressPhoneForm(
    userProfile: UserProfile?,
    defaultDisplayName: String,
    isBusy: Boolean,
    submitLabel: String,
    onCancel: (() -> Unit)? = null,
    onSwitchAccount: (() -> Unit)? = null,
    onSave: (
        fullName: String,
        primaryPhone: String,
        primaryPhoneVerified: Boolean,
        secondaryPhone: String,
        addressLine: String,
        addressLandmark: String,
        addressCity: String,
        addressState: String,
        addressPincode: String,
        latitude: Double?,
        longitude: Double?,
        locationLabel: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentAuthUser = Firebase.auth.currentUser
    val authVerifiedPhone = remember(currentAuthUser?.phoneNumber) {
        currentAuthUser?.phoneNumber
            ?.takeIf { it.isNotBlank() }
            ?.let { normalizePhoneForVerification(it) }
    }

    var fullName by remember(userProfile?.displayName, defaultDisplayName) {
        mutableStateOf(
            userProfile?.displayName?.takeIf { it.isNotBlank() } ?: defaultDisplayName
        )
    }
    var primaryPhone by remember(userProfile?.primaryPhone, authVerifiedPhone) {
        mutableStateOf(
            userProfile?.primaryPhone?.takeIf { it.isNotBlank() }
                ?: authVerifiedPhone.orEmpty()
        )
    }
    var primaryVerified by remember(userProfile?.primaryPhoneVerified, userProfile?.primaryPhone, authVerifiedPhone) {
        val storedNormalized = userProfile?.primaryPhone?.takeIf { it.isNotBlank() }?.let { normalizePhoneForVerification(it) }
        mutableStateOf(
            !authVerifiedPhone.isNullOrBlank() &&
                !storedNormalized.isNullOrBlank() &&
                authVerifiedPhone == storedNormalized &&
                PhoneValidator.isValidRealMobile(storedNormalized)
        )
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

    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldownSeconds by remember { mutableIntStateOf(0) }
    var otpCode by remember { mutableStateOf("") }
    var isVerifyingPhone by remember { mutableStateOf(false) }
    var verificationInfo by remember { mutableStateOf<String?>(null) }
    var otpError by remember { mutableStateOf<String?>(null) }
    var otpDisabledNotice by remember { mutableStateOf<String?>(null) }
    var isPhoneAuthOff by remember { mutableStateOf(false) }
    var lastAutoOtpPhone by remember { mutableStateOf<String?>(null) }

    val currentUserEmail = currentAuthUser?.email.orEmpty()
    var isEmailVerified by remember(currentAuthUser?.uid, currentAuthUser?.isEmailVerified) {
        mutableStateOf(currentAuthUser?.isEmailVerified == true)
    }
    var isSendingEmailVerification by remember { mutableStateOf(false) }
    var isRefreshingEmailStatus by remember { mutableStateOf(false) }
    var emailVerificationMessage by remember { mutableStateOf<String?>(null) }
    var emailVerificationError by remember { mutableStateOf<String?>(null) }

    var showOptionalSmsSection by remember { mutableStateOf(false) }
    var isDetectingLocation by remember { mutableStateOf(false) }
    var locationStatusMessage by remember { mutableStateOf<String?>(null) }
    var locationErrorMessage by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var showMapPicker by remember { mutableStateOf(false) }

    LaunchedEffect(resendCooldownSeconds) {
        if (resendCooldownSeconds > 0) {
            delay(1000L)
            resendCooldownSeconds -= 1
        }
    }

    fun detectCurrentLocation() {
        scope.launch {
            isDetectingLocation = true
            locationErrorMessage = null
            locationStatusMessage = "Detecting your current GPS location…"
            val detected = autoDetectCurrentLocation(context)
            isDetectingLocation = false
            if (detected != null) {
                latitude = detected.latitude
                longitude = detected.longitude
                locationLabel = detected.label
                if (detected.addressLine.isNotBlank()) addressLine = detected.addressLine
                if (detected.landmark.isNotBlank()) addressLandmark = detected.landmark
                if (detected.city.isNotBlank()) addressCity = detected.city
                if (detected.state.isNotBlank()) addressState = detected.state
                if (detected.pincode.isNotBlank()) addressPincode = detected.pincode
                locationStatusMessage = "Location auto-detected: ${detected.label}"
                formError = null
            } else {
                locationStatusMessage = null
                locationErrorMessage = "GPS location abhi nahi mil payi. Phone ka GPS ON karein ya \"Search & Pin on Map\" use karein."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectCurrentLocation()
        } else {
            locationStatusMessage = null
            locationErrorMessage = "Location permission denied. GPS auto-detect ke liye permission Allow karein ya Map se search karein."
        }
    }

    // Automatically detect current location once on first-time setup if permission is already granted and no pin is saved.
    LaunchedEffect(Unit) {
        if (latitude == null && longitude == null && addressLine.isBlank() && hasLocationPermission(context)) {
            detectCurrentLocation()
        }
    }

    fun startPrimaryPhoneVerification(isResend: Boolean = false) {
        formError = null
        otpError = null
        otpDisabledNotice = null
        isPhoneAuthOff = false

        val validation = PhoneValidator.validatePersonalMobile(primaryPhone, "Mobile Number")
        val normalized = validation.getOrElse { err ->
            primaryVerified = false
            verificationId = null
            verificationInfo = null
            otpCode = ""
            formError = err.message ?: "Enter a valid real personal Mobile Number."
            return
        }
        primaryPhone = normalized

        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            formError = "Please sign in with Google first before verifying your mobile number."
            return
        }
        val alreadyLinked = currentUser.phoneNumber?.takeIf { it.isNotBlank() }?.let { normalizePhoneForVerification(it) }
        if (alreadyLinked == normalized) {
            primaryVerified = true
            verificationId = null
            verificationInfo = null
            otpError = null
            return
        }

        val activity = context.findHostActivity()
        if (activity == null) {
            formError = "Unable to start SMS OTP verification from this window."
            return
        }

        isVerifyingPhone = true
        if (!isResend) {
            verificationId = null
            otpCode = ""
        }
        verificationInfo = "Sending real SMS OTP to $normalized…"

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                scope.launch {
                    try {
                        currentUser.updatePhoneNumber(credential).await()
                        currentUser.reload().await()
                        isVerifyingPhone = false
                        primaryVerified = true
                        verificationId = null
                        resendToken = null
                        otpError = null
                        verificationInfo = "Mobile number verified automatically via real SMS OTP!"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: FirebaseAuthUserCollisionException) {
                        isVerifyingPhone = false
                        primaryVerified = false
                        verificationId = null
                        verificationInfo = null
                        otpError = "Yeh mobile number pehle se kisi dusre account par verified hai. Apna khud ka number dalein."
                    } catch (_: FirebaseAuthRecentLoginRequiredException) {
                        isVerifyingPhone = false
                        primaryVerified = false
                        verificationId = null
                        verificationInfo = null
                        otpError = "Security check expired: upar Sign out karke Google se dobara login karein aur OTP verify karein."
                    } catch (e: Exception) {
                        isVerifyingPhone = false
                        primaryVerified = false
                        verificationId = null
                        verificationInfo = null
                        otpError = e.localizedMessage ?: "SMS verification failed. Dobara try karein."
                    }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isVerifyingPhone = false
                primaryVerified = false
                verificationId = null
                otpCode = ""
                verificationInfo = null
                if (isPhoneSignInDisabledError(e)) {
                    otpError = null
                    isPhoneAuthOff = true
                    otpDisabledNotice = mapPhoneVerificationError(e)
                } else {
                    otpDisabledNotice = null
                    isPhoneAuthOff = false
                    otpError = mapPhoneVerificationError(e)
                }
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                isVerifyingPhone = false
                verificationId = id
                resendToken = token
                resendCooldownSeconds = 60
                otpCode = ""
                otpError = null
                verificationInfo = "Real 6-digit SMS OTP $normalized par bhej diya gaya hai. SMS inbox check karke niche code dalein."
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(normalized)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        val activeResendToken = resendToken
        if (isResend && activeResendToken != null) {
            optionsBuilder.setForceResendingToken(activeResendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    }

    fun submitOtpCode(codeToVerify: String, activeVerificationId: String) {
        if (codeToVerify.length < 6) {
            otpError = "Enter all 6 SMS OTP digits."
            return
        }
        scope.launch {
            isVerifyingPhone = true
            try {
                val user = Firebase.auth.currentUser
                    ?: throw IllegalStateException("Please sign in with Google first.")
                val cred = PhoneAuthProvider.getCredential(activeVerificationId, codeToVerify)
                user.updatePhoneNumber(cred).await()
                user.reload().await()
                primaryVerified = true
                verificationId = null
                resendToken = null
                verificationInfo = null
                otpError = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                primaryVerified = false
                otpError = "Galat ya expired OTP! Dobara check karein."
            } catch (_: FirebaseAuthUserCollisionException) {
                primaryVerified = false
                otpError = "Yeh number kisi aur account par verified hai."
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                primaryVerified = false
                otpError = "Session expire: Sign out karke Google se dobara login karein."
            } catch (e: Exception) {
                primaryVerified = false
                otpError = e.localizedMessage ?: "OTP verification rejected."
            } finally {
                isVerifyingPhone = false
            }
        }
    }

    val phoneValidationResult = remember(primaryPhone) {
        if (primaryPhone.isBlank()) null
        else PhoneValidator.validatePersonalMobile(primaryPhone, "Mobile Number")
    }
    val phoneDigitsCount = remember(primaryPhone) { primaryPhone.filter { it.isDigit() }.length }
    val showLivePhoneError = phoneValidationResult?.isFailure == true && phoneDigitsCount >= 10
    val isPhoneValid = phoneValidationResult?.isSuccess == true
    val normalizedValidPhone = phoneValidationResult?.getOrNull()

    fun sendGmailVerificationLink() {
        val user = Firebase.auth.currentUser
        if (user == null) {
            emailVerificationError = "Pehle Gmail se sign in karein."
            return
        }
        scope.launch {
            isSendingEmailVerification = true
            emailVerificationError = null
            emailVerificationMessage = null
            try {
                user.sendEmailVerification().await()
                emailVerificationMessage = "Verification link ${user.email.orEmpty()} par bhej diya gaya hai. Gmail inbox check karke link open karein, phir 'Refresh Status' dabayein."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emailVerificationError = e.localizedMessage ?: "Verification email nahi bheja ja saka. Dobara try karein."
            } finally {
                isSendingEmailVerification = false
            }
        }
    }

    fun refreshGmailVerificationStatus() {
        val user = Firebase.auth.currentUser ?: return
        scope.launch {
            isRefreshingEmailStatus = true
            emailVerificationError = null
            try {
                user.reload().await()
                val verifiedNow = Firebase.auth.currentUser?.isEmailVerified == true
                isEmailVerified = verifiedNow
                emailVerificationMessage = if (verifiedNow) {
                    "Gmail verified! Direct sign-in ready hai."
                } else {
                    "Abhi verify nahi hua. Gmail inbox (ya Spam folder) me link par click karke dobara check karein."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emailVerificationError = e.localizedMessage ?: "Status refresh nahi ho paya."
            } finally {
                isRefreshingEmailStatus = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card 0: Direct Gmail Verification & Account Status
        if (currentUserEmail.isNotBlank()) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (isEmailVerified) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = if (isEmailVerified) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isEmailVerified) {
                                        Icons.Rounded.MarkEmailRead
                                    } else {
                                        Icons.Rounded.Email
                                    },
                                    contentDescription = if (isEmailVerified) "Gmail Verified" else "Gmail Verification",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isEmailVerified) {
                                        "Gmail Verified · Direct Sign-In"
                                    } else {
                                        "Verify Your Gmail Account"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEmailVerified) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (isEmailVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Verified",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = currentUserEmail,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (isEmailVerified) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (isEmailVerified) {
                                    "SMS OTP ki zaroorat nahi — aapka Gmail direct sign-in se verified hai."
                                } else {
                                    "Gmail par verification link bhejkar apna account verify karein."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEmailVerified) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    if (!isEmailVerified) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { sendGmailVerificationLink() },
                                enabled = !isSendingEmailVerification,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("send_gmail_verification_button")
                            ) {
                                if (isSendingEmailVerification) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Send Gmail Link")
                                }
                            }

                            OutlinedButton(
                                onClick = { refreshGmailVerificationStatus() },
                                enabled = !isRefreshingEmailStatus,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("refresh_gmail_verification_button")
                            ) {
                                if (isRefreshingEmailStatus) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh verification status",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Refresh")
                                }
                            }
                        }
                    }

                    if (!emailVerificationMessage.isNullOrBlank()) {
                        Text(
                            text = emailVerificationMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (!emailVerificationError.isNullOrBlank()) {
                        Text(
                            text = emailVerificationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (onSwitchAccount != null) {
                        OutlinedButton(
                            onClick = onSwitchAccount,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("switch_gmail_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Switch Gmail Account")
                        }
                    }
                }
            }
        }

        // Card 1: Name & Single Real Mobile Number (Optional SMS OTP)
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Contact Details (Delivery Call Number)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; formError = null },
                    label = { Text("Full Name (Recipient)") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )

                OutlinedTextField(
                    value = primaryPhone,
                    onValueChange = { newVal ->
                        val filtered = newVal.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(16)
                        val normalizedInput = normalizePhoneForVerification(filtered)
                        val linkedPhone = Firebase.auth.currentUser?.phoneNumber
                            ?.takeIf { it.isNotBlank() }
                            ?.let { normalizePhoneForVerification(it) }
                        if (filtered != primaryPhone) {
                            primaryVerified = !linkedPhone.isNullOrBlank() &&
                                normalizedInput == linkedPhone &&
                                PhoneValidator.isValidRealMobile(normalizedInput)
                            verificationId = null
                            resendToken = null
                            resendCooldownSeconds = 0
                            verificationInfo = null
                            otpError = null
                            otpDisabledNotice = null
                            isPhoneAuthOff = false
                            otpCode = ""
                            if (normalizedInput != lastAutoOtpPhone) {
                                lastAutoOtpPhone = null
                            }
                        }
                        primaryPhone = filtered
                        formError = null
                    },
                    label = { Text("Real Mobile Number") },
                    placeholder = { Text("+91 9835XXXXXX") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    trailingIcon = {
                        when {
                            primaryVerified || isPhoneValid -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (primaryVerified) "OTP Verified" else "Valid real number",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            showLivePhoneError -> Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Invalid or fake number",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    isError = showLivePhoneError,
                    supportingText = {
                        when {
                            primaryVerified -> Text(
                                text = "SMS OTP verified · sirf aapke real SIM par verified",
                                color = MaterialTheme.colorScheme.secondary
                            )
                            showLivePhoneError -> Text(
                                text = phoneValidationResult?.exceptionOrNull()?.message
                                    ?: "Fake number allowed nahi hai.",
                                color = MaterialTheme.colorScheme.error
                            )
                            else -> Text("Delivery call ke liye apna real 10-digit number dalein (SMS OTP optional hai).")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_primary_phone_input")
                )

                if (!primaryVerified) {
                    OutlinedButton(
                        onClick = { showOptionalSmsSection = !showOptionalSmsSection },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("toggle_optional_sms_otp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showOptionalSmsSection) {
                                "Hide Optional SMS OTP"
                            } else {
                                "Optional: Verify Mobile via SMS OTP"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showOptionalSmsSection) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = showOptionalSmsSection) {
                        FilledTonalButton(
                            onClick = { startPrimaryPhoneVerification(isResend = false) },
                            enabled = !isVerifyingPhone && !primaryVerified,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_primary_phone_button")
                        ) {
                            if (isVerifyingPhone) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sending SMS OTP…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (isPhoneAuthOff) "Retry SMS OTP" else "Send SMS OTP to Mobile"
                                )
                            }
                        }
                    }
                }

                if (primaryVerified) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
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
                                text = "Mobile ($primaryPhone) verified via real SMS OTP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showOptionalSmsSection && otpDisabledNotice != null && verificationId == null && !primaryVerified) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = otpDisabledNotice.orEmpty(),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            OutlinedButton(
                                onClick = { startPrimaryPhoneVerification(isResend = false) },
                                enabled = !isVerifyingPhone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("retry_otp_after_enable_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Try SMS OTP Again")
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = otpError != null && verificationId == null && !primaryVerified) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = otpError.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = verificationInfo != null && !primaryVerified) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = verificationInfo.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val activeVerificationId = verificationId
                            if (activeVerificationId != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = otpCode,
                                        onValueChange = {
                                            val digitsOnly = it.filter { ch -> ch.isDigit() }.take(6)
                                            otpCode = digitsOnly
                                            otpError = null
                                            formError = null
                                            if (digitsOnly.length == 6 && !isVerifyingPhone) {
                                                submitOtpCode(digitsOnly, activeVerificationId)
                                            }
                                        },
                                        label = { Text("Enter 6-Digit SMS OTP") },
                                        leadingIcon = { Icon(Icons.Rounded.Sms, contentDescription = null) },
                                        isError = otpError != null,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("otp_code_input")
                                    )
                                    Button(
                                        onClick = { submitOtpCode(otpCode, activeVerificationId) },
                                        enabled = !isVerifyingPhone,
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("confirm_otp_button")
                                    ) {
                                        Text("Confirm")
                                    }
                                }

                                if (otpError != null) {
                                    Text(
                                        text = otpError.orEmpty(),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                OutlinedButton(
                                    onClick = { startPrimaryPhoneVerification(isResend = true) },
                                    enabled = !isVerifyingPhone && resendCooldownSeconds == 0,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("resend_otp_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (resendCooldownSeconds > 0) {
                                            "Resend SMS OTP in ${resendCooldownSeconds}s"
                                        } else {
                                            "Resend Real SMS OTP"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Automatic GPS Location Finder + Map Pin Picker + Full Address
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Auto GPS Location & Delivery Address",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = if (latitude != null && longitude != null) {
                                    "Live Location Pin Locked"
                                } else {
                                    "Find My Current Location (Automatic GPS)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val coordText = if (latitude != null && longitude != null) {
                                locationLabel?.takeIf { it.isNotBlank() } ?: String.format(
                                    Locale.US,
                                    "%.4f, %.4f",
                                    latitude,
                                    longitude
                                )
                            } else {
                                "Jahan se order kar rahe hain wahan ka exact GPS address automatic fill karein"
                            }
                            Text(
                                text = coordText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }

                        Button(
                            onClick = {
                                if (hasLocationPermission(context)) {
                                    detectCurrentLocation()
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            enabled = !isDetectingLocation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("find_my_location_button")
                        ) {
                            if (isDetectingLocation) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Detecting GPS Location…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (latitude != null) "Refresh My Current Location" else "Find My Location (Auto)")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showMapPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_map_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (latitude != null) "Adjust Map Pin" else "Search & Pin on Map")
                            }

                            if (latitude != null && longitude != null) {
                                OutlinedButton(
                                    onClick = {
                                        openLocationInGoogleMaps(
                                            context = context,
                                            latitude = latitude,
                                            longitude = longitude,
                                            addressQuery = locationLabel ?: addressCity
                                        )
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = "Open in Google Maps",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (!locationStatusMessage.isNullOrBlank()) {
                            Text(
                                text = locationStatusMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!locationErrorMessage.isNullOrBlank()) {
                            Text(
                                text = locationErrorMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = addressLine,
                    onValueChange = { addressLine = it; formError = null },
                    label = { Text("House / Flat / Building & Street Area") },
                    leadingIcon = { Icon(Icons.Rounded.HomeWork, contentDescription = null) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_address_line_input")
                )

                OutlinedTextField(
                    value = addressLandmark,
                    onValueChange = { addressLandmark = it; formError = null },
                    label = { Text("Nearby Landmark (Optional)") },
                    placeholder = { Text("e.g., Near Central Market / Temple") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_address_landmark_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = addressCity,
                        onValueChange = { addressCity = it; formError = null },
                        label = { Text("City / Town") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_address_city_input")
                    )
                    OutlinedTextField(
                        value = addressState,
                        onValueChange = { addressState = it; formError = null },
                        label = { Text("State") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_address_state_input")
                    )
                }

                OutlinedTextField(
                    value = addressPincode,
                    onValueChange = { addressPincode = it.filter { ch -> ch.isDigit() || ch == '-' }.take(12); formError = null },
                    label = { Text("PIN / Postal Code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_address_pincode_input")
                )
            }
        }

        if (formError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onCancel != null) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Cancel")
                }
            }

            Button(
                onClick = {
                    val primaryResult = PhoneValidator.validatePersonalMobile(primaryPhone, "Mobile Number")
                    val cleanPhone1 = primaryResult.getOrNull()
                    when {
                        fullName.trim().isBlank() -> formError = "Please enter your full name."
                        primaryResult.isFailure -> formError = primaryResult.exceptionOrNull()?.message
                        addressLine.trim().length < 3 -> formError = "Enter complete house/street delivery address (or tap Find My Location)."
                        addressCity.trim().length < 2 -> formError = "Enter your city or town."
                        addressState.trim().length < 2 -> formError = "Enter your state."
                        addressPincode.trim().length < 4 -> formError = "Enter your valid PIN code."
                        cleanPhone1 != null -> {
                            val isAuthVerified = primaryVerified && !authVerifiedPhone.isNullOrBlank() && authVerifiedPhone == cleanPhone1
                            onSave(
                                fullName.trim(),
                                cleanPhone1,
                                isAuthVerified,
                                "",
                                addressLine.trim(),
                                addressLandmark.trim(),
                                addressCity.trim(),
                                addressState.trim(),
                                addressPincode.trim(),
                                latitude,
                                longitude,
                                locationLabel
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(if (onCancel != null) 1.5f else 1f)
                    .height(52.dp)
                    .testTag("save_customer_setup_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(submitLabel)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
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
                locationStatusMessage = "Map pin locked: ${picked.label}"
                locationErrorMessage = null
                formError = null
                showMapPicker = false
            }
        )
    }
}
