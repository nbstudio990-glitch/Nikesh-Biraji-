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
import com.example.ui.auth.PortalMode
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.screens.DeliveryDashboardScreen
import com.example.ui.theme.BazaarTheme
import com.example.ui.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class DeliveryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BazaarTheme {
                DeliveryAppContent()
            }
        }
    }
}

@Composable
private fun DeliveryAppContent() {
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            onAuthSuccess = { /* AuthStateFlow updates automatically */ },
            portalMode = PortalMode.DELIVERY
        )
    } else {
        key(signedInUser.uid) {
            StandaloneDeliverySession(firebaseUser = signedInUser)
        }
    }
}

@Composable
private fun StandaloneDeliverySession(firebaseUser: FirebaseUser) {
    val uid = firebaseUser.uid
    val email = firebaseUser.email.orEmpty()
    val emailVerified = firebaseUser.isEmailVerified

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MarketplaceViewModel = viewModel(
        key = "delivery_$uid",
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
                    isEmailVerified = emailVerified,
                    includeDeliveryStreams = true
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
    val settingsState by viewModel.marketplaceSettingsState.collectAsStateWithLifecycle()
    val availableDeliveryOrdersState by viewModel.availableDeliveryOrdersState.collectAsStateWithLifecycle()
    val myDeliveryOrdersState by viewModel.myDeliveryOrdersState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val isAdmin = viewModel.isBootstrapAdmin || (userProfile?.isAdminUser == true)

    DeliveryDashboardScreen(
        userProfileState = userProfileState,
        settingsState = settingsState,
        availableOrdersState = availableDeliveryOrdersState,
        myDeliveriesState = myDeliveryOrdersState,
        currentUserId = uid,
        currentUserEmail = email,
        snackbarHostState = snackbarHostState,
        isBusy = isBusy,
        isAdmin = isAdmin,
        onRequestDeliveryAccess = { vehicle, phone ->
            viewModel.requestDeliveryAccess(vehicle, phone)
        },
        onClaimDelivery = { orderId, name, phone ->
            viewModel.claimDeliveryOrder(orderId, name, phone)
        },
        onCompleteDeliveryWithQr = { order, code, name, phone, onSuccess, onError ->
            viewModel.completeDeliveryWithQr(
                order = order,
                scannedCode = code,
                deliveryBoyName = name,
                deliveryBoyPhone = phone,
                onSuccess = onSuccess,
                onError = onError
            )
        },
        onSignOut = {
            signOutUser(credentialManager = credentialManager, scope = scope)
        }
    )
}
