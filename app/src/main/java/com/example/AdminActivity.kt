package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.UiState
import com.example.data.model.detectDeviceCountry
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.theme.BazaarTheme
import com.example.ui.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BazaarTheme {
                AdminAppContent()
            }
        }
    }
}

@Composable
private fun AdminAppContent() {
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            onAuthSuccess = { /* AuthStateFlow updates automatically */ },
            isAdminPortal = true
        )
    } else {
        key(signedInUser.uid) {
            StandaloneAdminSession(firebaseUser = signedInUser)
        }
    }
}

@Composable
private fun StandaloneAdminSession(firebaseUser: FirebaseUser) {
    val uid = firebaseUser.uid
    val email = firebaseUser.email.orEmpty()
    val emailVerified = firebaseUser.isEmailVerified

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MarketplaceViewModel = viewModel(
        key = "admin_$uid",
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

    LaunchedEffect(uid) {
        val detectedCountry = detectDeviceCountry(context)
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
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminProductsState by viewModel.adminProductsState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminBillsState by viewModel.adminBillsState.collectAsStateWithLifecycle()
    val adminHelplineTicketsState by viewModel.adminHelplineTicketsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.marketplaceSettingsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val isAdmin = viewModel.isBootstrapAdmin || (userProfile?.isAdminUser == true)

    AdminDashboardScreen(
        isAdmin = isAdmin,
        currentUserEmail = email,
        usersState = adminUsersState,
        productsState = adminProductsState,
        ordersState = adminOrdersState,
        billsState = adminBillsState,
        helplineTicketsState = adminHelplineTicketsState,
        settingsState = settingsState,
        snackbarHostState = snackbarHostState,
        isBusy = isBusy,
        onSignOut = {
            signOutUser(credentialManager = credentialManager, scope = scope)
        },
        onToggleOpenSellerMode = viewModel::setOpenSellerMode,
        onToggleOpenDeliveryMode = viewModel::setOpenDeliveryMode,
        onSavePaymentSettings = { codEnabled, onlineEnabled, codFee, codMin, codMax, onlineDiscount, upiId, upiName, note, onDone ->
            viewModel.savePaymentSettings(
                codEnabled = codEnabled,
                onlinePaymentEnabled = onlineEnabled,
                codExtraFee = codFee,
                codMinOrderAmount = codMin,
                codMaxOrderAmount = codMax,
                onlinePrepaidDiscountPercent = onlineDiscount,
                merchantUpiId = upiId,
                merchantUpiName = upiName,
                onlinePaymentNote = note,
                onSaved = onDone
            )
        },
        onSaveOfferSettings = { offerEnabled, offerTitle, offerBadgeText, offerApplyMode, globalOfferPercent, categoryOffers, productOffers, onDone ->
            viewModel.saveOfferSettings(
                offerEnabled = offerEnabled,
                offerTitle = offerTitle,
                offerBadgeText = offerBadgeText,
                offerApplyMode = offerApplyMode,
                globalOfferPercent = globalOfferPercent,
                categoryOffers = categoryOffers,
                productOffers = productOffers,
                onSaved = onDone
            )
        },
        onApproveSeller = { target ->
            viewModel.adminSetSellerApproval(target, approve = true)
        },
        onRevokeSeller = { target ->
            viewModel.adminSetSellerApproval(target, approve = false)
        },
        onApproveDelivery = { target ->
            viewModel.adminSetDeliveryApproval(target, approve = true)
        },
        onRevokeDelivery = { target ->
            viewModel.adminSetDeliveryApproval(target, approve = false)
        },
        onToggleProductActive = viewModel::toggleProductActive,
        onDeleteProduct = viewModel::deleteProduct,
        onSeedCatalog = {
            viewModel.seedStarterCatalog("NB Selling")
        },
        onUpdateOrderStatus = viewModel::updateOrderStatus,
        onUpdateOrderPaymentStatus = { orderId, paymentStatus, note ->
            viewModel.updateOrderPaymentStatus(
                orderId = orderId,
                newPaymentStatus = paymentStatus,
                adminNote = note
            )
        },
        onMarkBillLabelPrinted = { bill, printed ->
            viewModel.markBillLabelPrinted(bill, "NB Admin", printed)
        },
        observeHelplineMessages = { ticketId ->
            viewModel.observeHelplineMessages(ticketId, asAdmin = true)
        },
        onSendHelplineReply = { ticket, message, onSent ->
            viewModel.sendHelplineMessage(
                ticket = ticket,
                senderName = "NB Admin",
                senderRole = "ADMIN",
                message = message,
                onSent = onSent
            )
        },
        onUpdateHelplineStatus = viewModel::updateHelplineTicketStatus,
        onMarkHelplineRead = { ticketId ->
            viewModel.markHelplineTicketRead(ticketId, byAdmin = true)
        }
    )
}
