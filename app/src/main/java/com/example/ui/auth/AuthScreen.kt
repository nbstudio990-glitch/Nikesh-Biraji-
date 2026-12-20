package com.example.ui.auth

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R

enum class PortalMode {
    SHOP,
    ADMIN,
    DELIVERY
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    isAdminPortal: Boolean = false,
    portalMode: PortalMode = if (isAdminPortal) PortalMode.ADMIN else PortalMode.SHOP
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* User stays on AuthScreen with Google Sign-In button */ },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                val heroRes = when (portalMode) {
                    PortalMode.ADMIN -> R.drawable.admin_hero_photo_1797505379593
                    PortalMode.DELIVERY -> R.drawable.delivery_hero_photo_1797505380524
                    PortalMode.SHOP -> R.drawable.img_hero_banner_1797493910924
                }
                Image(
                    painter = painterResource(id = heroRes),
                    contentDescription = when (portalMode) {
                        PortalMode.ADMIN -> "NB Admin showcase"
                        PortalMode.DELIVERY -> "NB Delivery partner showcase"
                        PortalMode.SHOP -> "NB Shop curated shopping showcase"
                    },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                val logoRes = when (portalMode) {
                    PortalMode.ADMIN -> R.drawable.admin_logo_art_1797505377849
                    PortalMode.DELIVERY -> R.drawable.delivery_logo_art_1797505378884
                    PortalMode.SHOP -> R.drawable.img_nb_shop_logo
                }
                val logoDescription = when (portalMode) {
                    PortalMode.ADMIN -> "NB Admin logo"
                    PortalMode.DELIVERY -> "NB Delivery logo"
                    PortalMode.SHOP -> "NB Shop logo"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .size(54.dp)
                ) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = logoDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (portalMode) {
                                    PortalMode.ADMIN -> Icons.Rounded.AdminPanelSettings
                                    PortalMode.DELIVERY -> Icons.Rounded.LocalShipping
                                    PortalMode.SHOP -> Icons.Rounded.ShoppingBag
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (portalMode) {
                                    PortalMode.ADMIN -> "ADMIN PORTAL"
                                    PortalMode.DELIVERY -> "DELIVERY PARTNER"
                                    PortalMode.SHOP -> "MARKETPLACE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = when (portalMode) {
                            PortalMode.ADMIN -> stringResource(R.string.admin_app_name)
                            PortalMode.DELIVERY -> stringResource(R.string.delivery_app_name)
                            PortalMode.SHOP -> stringResource(R.string.sign_in_title)
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Text(
                        text = when (portalMode) {
                            PortalMode.ADMIN -> "Authorized marketplace administration for seller approvals, catalog moderation & orders."
                            PortalMode.DELIVERY -> "Pick up shipped orders, navigate to customer homes, and scan delivery QR codes."
                            PortalMode.SHOP -> "Discover curated finds, shop effortlessly, or open your own seller storefront."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (portalMode) {
                    PortalMode.ADMIN -> {
                        RolePreviewRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = "Seller & Delivery Approvals",
                            subtitle = "Approve partners or enable open selling and delivery across NB Shop."
                        )
                        RolePreviewRow(
                            icon = Icons.Rounded.Storefront,
                            title = "Catalog & Order Oversight",
                            subtitle = "Moderate product listings and oversee all customer orders."
                        )
                    }
                    PortalMode.DELIVERY -> {
                        RolePreviewRow(
                            icon = Icons.Rounded.LocalShipping,
                            title = "Accept Shipped Pickups",
                            subtitle = "View ready-to-deliver orders with customer mobile numbers & map navigation."
                        )
                        RolePreviewRow(
                            icon = Icons.Rounded.VerifiedUser,
                            title = "Scan Customer QR at Doorstep",
                            subtitle = "Scan the buyer's delivery QR pass after handover for instant Delivery Successful confirmation."
                        )
                    }
                    PortalMode.SHOP -> {
                        RolePreviewRow(
                            icon = Icons.Rounded.ShoppingBag,
                            title = "Shop Curated Essentials",
                            subtitle = "Browse electronics, fashion, and home goods with instant cart checkout."
                        )
                        RolePreviewRow(
                            icon = Icons.Rounded.Storefront,
                            title = "Open Seller Hub Inside",
                            subtitle = "Switch to Seller Hub anytime to list products and manage store orders."
                        )
                        RolePreviewRow(
                            icon = Icons.Rounded.LocalShipping,
                            title = "Live Order Tracking & QR Pass",
                            subtitle = "Track confirmations and show your delivery QR pass upon parcel arrival."
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> errorMessage = msg }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Direct Gmail Sign-In · No SMS OTP required",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RolePreviewRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
