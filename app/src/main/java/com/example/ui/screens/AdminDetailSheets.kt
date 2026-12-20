package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryStatus
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductImageKey
import com.example.data.model.SellerStatus
import com.example.data.model.UserProfile
import com.example.data.model.countryFlagEmoji
import com.example.data.model.resolveUserCountry
import com.example.ui.components.DeliveryStatusChip
import com.example.ui.components.FullScreenPhotoUrlsZoomDialog
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.ProductArtwork
import com.example.ui.components.SellerAvatar
import com.example.ui.components.SellerStatusChip
import com.example.ui.components.formatCurrency
import com.example.ui.components.openLocationInGoogleMaps
import java.text.SimpleDateFormat
import java.util.Locale

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

private fun dialPhone(context: Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    } catch (_: Exception) {
        copyText(context, "Phone", phone)
    }
}

internal fun formatAdminTimestamp(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Recent"
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return fmt.format(seconds * 1000L)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUserDetailSheet(
    user: UserProfile,
    userOrders: List<Order>,
    userProducts: List<Product>,
    sellerOrders: List<Order> = emptyList(),
    deliveryOrders: List<Order> = emptyList(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onApproveSeller: () -> Unit,
    onRevokeSeller: () -> Unit,
    onApproveDelivery: () -> Unit,
    onRevokeDelivery: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val status = user.parsedSellerStatus
    val deliveryStatus = user.parsedDeliveryStatus
    val totalSpend = userOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.totalAmount }
    val resolvedCountry = remember(user.countryCode, user.countryName, user.primaryPhone, user.deliveryPhone) {
        resolveUserCountry(user)
    }
    val sellerActiveOrders = sellerOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }
    val sellerRevenue = sellerActiveOrders.sumOf { it.totalAmount }
    val sellerLiveProducts = userProducts.count { it.active }
    val deliveryDeliveredCount = deliveryOrders.count { it.parsedStatus == OrderStatus.DELIVERED }
    val deliveryActiveCount = deliveryOrders.count { it.parsedStatus == OrderStatus.OUT_FOR_DELIVERY }
    val deliveryCodCollected = deliveryOrders
        .filter { it.parsedPaymentMethod == PaymentMethod.COD && it.parsedPaymentStatus == PaymentStatus.COD_COLLECTED }
        .sumOf { it.totalAmount }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SellerAvatar(
                        photoUrl = user.effectivePhotoUrl,
                        contentDescription = user.displayName,
                        modifier = Modifier.size(56.dp)
                    )
                    Column {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${countryFlagEmoji(resolvedCountry.code)} ${resolvedCountry.name} · ${user.role} · Joined ${formatAdminTimestamp(user.createdAt?.seconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SellerStatusChip(status = status)
            }

            // Activity Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailStatBox("Orders", "${userOrders.size}", Modifier.weight(1f))
                DetailStatBox("Total Spend", formatCurrency(totalSpend), Modifier.weight(1f))
                DetailStatBox("Products", "${userProducts.size}", Modifier.weight(1f))
            }

            // Account & Contact Info
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Contact & Identity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(user.email, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { copyText(context, "Email", user.email) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy email", modifier = Modifier.size(18.dp))
                        }
                    }

                    PhoneContactRow(
                        label = "Mobile 1 (Primary)",
                        phone = user.primaryPhone,
                        verified = user.primaryPhoneVerified,
                        onCall = { p -> dialPhone(context, p) },
                        onCopy = { p -> copyText(context, "Mobile 1", p) }
                    )

                    PhoneContactRow(
                        label = "Mobile 2 (Alternate)",
                        phone = user.secondaryPhone,
                        verified = false,
                        onCall = { p -> dialPhone(context, p) },
                        onCopy = { p -> copyText(context, "Mobile 2", p) }
                    )
                }
            }

            // Delivery Address & Map Location Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Full Delivery Address & Map Pin", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    val fullAddress = user.formattedAddress
                    Text(
                        text = fullAddress.ifBlank { "Address not completed yet." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!user.locationLabel.isNullOrBlank()) {
                        Text(
                            text = "Map Label: ${user.locationLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (user.latitude != null && user.longitude != null) {
                        Text(
                            text = String.format(Locale.US, "Coordinates: %.5f, %.5f", user.latitude, user.longitude),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (fullAddress.isNotBlank() || (user.latitude != null && user.longitude != null)) {
                        FilledTonalButton(
                            onClick = {
                                openLocationInGoogleMaps(
                                    context = context,
                                    latitude = user.latitude,
                                    longitude = user.longitude,
                                    addressQuery = user.locationLabel ?: fullAddress
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View User Location on Google Maps")
                        }
                    }
                }
            }

            // Verified Product Seller Profile, Revenue Stats & Catalog
            if (status != SellerStatus.NONE || !user.storeName.isNullOrBlank() || !user.sellerNote.isNullOrBlank() || userProducts.isNotEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text(
                                        text = user.storeName?.takeIf { it.isNotBlank() } ?: "Seller Store Profile",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Owner: ${user.displayName} · ${countryFlagEmoji(resolvedCountry.code)} ${resolvedCountry.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            if (status == SellerStatus.APPROVED) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = "Verified Seller",
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Verified",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (!user.sellerNote.isNullOrBlank()) {
                            Text(user.sellerNote, style = MaterialTheme.typography.bodySmall)
                        }

                        // Seller KYC Details & Aadhaar Card Photos (Admin Verification)
                        val aadhaarPhotos = user.sellerAadhaarPhotos
                        var zoomAadhaarPage by remember(user.userId) { mutableStateOf<Int?>(null) }
                        if (user.hasSellerKycSubmitted || !user.sellerAadhaarNumber.isNullOrBlank() || aadhaarPhotos.isNotEmpty() || !user.sellerLegalName.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Badge,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Seller KYC & Aadhaar Verification",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (!user.sellerLegalName.isNullOrBlank()) {
                                        Text(
                                            text = "Owner Name (Aadhaar): ${user.sellerLegalName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (!user.sellerContactPhone.isNullOrBlank()) {
                                        PhoneContactRow(
                                            label = "Seller Business Mobile",
                                            phone = user.sellerContactPhone,
                                            verified = false,
                                            onCall = { p -> dialPhone(context, p) },
                                            onCopy = { p -> copyText(context, "Seller Mobile", p) }
                                        )
                                    }
                                    if (!user.sellerBusinessAddress.isNullOrBlank()) {
                                        Text(
                                            text = "Shop Address: ${user.sellerBusinessAddress}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!user.sellerAadhaarNumber.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Aadhaar Number",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = user.sellerAadhaarNumber.chunked(4).joinToString(" "),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            IconButton(
                                                onClick = { copyText(context, "Aadhaar Number", user.sellerAadhaarNumber) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy Aadhaar number",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }

                                    if (aadhaarPhotos.isNotEmpty()) {
                                        Text(
                                            text = "Tap photo to zoom & verify clearly:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            aadhaarPhotos.forEachIndexed { index, (photoLabel, photoUrl) ->
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(104.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { zoomAadhaarPage = index }
                                                            .testTag("admin_aadhaar_photo_$index")
                                                    ) {
                                                        ProductArtwork(
                                                            imageKey = ProductImageKey.URL.key,
                                                            imageUrl = photoUrl,
                                                            contentDescription = "$photoLabel of ${user.displayName}",
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                                                            shape = RoundedCornerShape(50.dp),
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .padding(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.ZoomIn,
                                                                contentDescription = "Zoom $photoLabel",
                                                                tint = MaterialTheme.colorScheme.surface,
                                                                modifier = Modifier
                                                                    .padding(4.dp)
                                                                    .size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = photoLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        zoomAadhaarPage?.let { page ->
                            if (aadhaarPhotos.isNotEmpty()) {
                                FullScreenPhotoUrlsZoomDialog(
                                    title = "Aadhaar KYC — ${user.sellerLegalName ?: user.displayName}",
                                    photoUrls = aadhaarPhotos.map { it.second },
                                    labels = aadhaarPhotos.map { it.first },
                                    initialPage = page.coerceIn(0, aadhaarPhotos.lastIndex),
                                    onDismiss = { zoomAadhaarPage = null }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailStatBox("Live/Total", "$sellerLiveProducts/${userProducts.size}", Modifier.weight(1f))
                            DetailStatBox("Fulfilled", "${sellerActiveOrders.size}", Modifier.weight(1f))
                            DetailStatBox("Revenue", formatCurrency(sellerRevenue), Modifier.weight(1f))
                        }

                        if (userProducts.isNotEmpty()) {
                            Text(
                                text = "Products Sold by This Seller (${userProducts.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            userProducts.take(6).forEach { prod ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ProductArtwork(
                                            imageKey = prod.imageKey,
                                            imageUrl = prod.coverImageUrl,
                                            contentDescription = prod.title,
                                            modifier = Modifier.size(44.dp).clip(MaterialTheme.shapes.small)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = prod.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatCurrency(prod.price)} · Stock: ${prod.stock} · ${prod.category}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = if (prod.active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(50.dp)
                                        ) {
                                            Text(
                                                text = if (prod.active) "Live" else "Paused",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (prod.active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Orders Preview
            if (userOrders.isNotEmpty()) {
                Text("Recent Orders (${userOrders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                userOrders.take(4).forEach { order ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${order.items.size} item(s) · ${com.example.data.model.sanitizeStoreName(order.sellerName)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = formatAdminTimestamp(order.createdAt?.seconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatCurrency(order.totalAmount), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                OrderStatusChip(status = order.parsedStatus)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Verified Delivery Boy Info, Live Stats & Approval Controls
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Delivery Boy Verified Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${countryFlagEmoji(resolvedCountry.code)} ${resolvedCountry.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        DeliveryStatusChip(status = deliveryStatus)
                    }
                    if (!user.deliveryVehicle.isNullOrBlank()) {
                        Text(
                            text = "Vehicle / Transport: ${user.deliveryVehicle}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (!user.deliveryPhone.isNullOrBlank()) {
                        PhoneContactRow(
                            label = "Delivery Boy Contact Phone",
                            phone = user.deliveryPhone,
                            verified = user.primaryPhoneVerified && (user.primaryPhone == user.deliveryPhone),
                            onCall = { p -> dialPhone(context, p) },
                            onCopy = { p -> copyText(context, "Delivery Phone", p) }
                        )
                    }
                    if (deliveryStatus != DeliveryStatus.NONE || deliveryOrders.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailStatBox("Assigned", "${deliveryOrders.size}", Modifier.weight(1f))
                            DetailStatBox("Active", "$deliveryActiveCount", Modifier.weight(1f))
                            DetailStatBox("Delivered", "$deliveryDeliveredCount", Modifier.weight(1f))
                        }
                        Text(
                            text = "Total COD Collected: ${formatCurrency(deliveryCodCollected)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (deliveryStatus != DeliveryStatus.APPROVED) {
                            Button(
                                onClick = {
                                    onApproveDelivery()
                                    onDismiss()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Allow Delivery")
                            }
                        }
                        if (deliveryStatus == DeliveryStatus.PENDING || deliveryStatus == DeliveryStatus.APPROVED) {
                            OutlinedButton(
                                onClick = {
                                    onRevokeDelivery()
                                    onDismiss()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (deliveryStatus == DeliveryStatus.APPROVED) "Revoke Delivery" else "Reject")
                            }
                        }
                    }
                }
            }

            // Admin Seller Approval Controls
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (status != SellerStatus.APPROVED) {
                    Button(
                        onClick = {
                            onApproveSeller()
                            onDismiss()
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Allow Seller")
                    }
                }
                if (status == SellerStatus.PENDING || status == SellerStatus.APPROVED) {
                    OutlinedButton(
                        onClick = {
                            onRevokeSeller()
                            onDismiss()
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (status == SellerStatus.APPROVED) "Revoke Seller" else "Reject")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PhoneContactRow(
    label: String,
    phone: String?,
    verified: Boolean,
    onCall: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (verified) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "OTP Verified",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("OTP Verified", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
            Text(
                text = phone?.takeIf { it.isNotBlank() } ?: "Not provided",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
        if (!phone.isNullOrBlank()) {
            Row {
                IconButton(onClick = { onCall(phone) }) {
                    Icon(Icons.Rounded.Call, contentDescription = "Call $label", tint = MaterialTheme.colorScheme.secondary)
                }
                IconButton(onClick = { onCopy(phone) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrderDetailSheet(
    order: Order,
    buyerProfile: UserProfile?,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onOpenBillAndLabel: (() -> Unit)? = null,
    onUpdateStatus: (OrderStatus, String?) -> Unit,
    onUpdatePaymentStatus: ((PaymentStatus, String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var adminNoteDraft by remember(order.id) { mutableStateOf(order.adminNote.orEmpty()) }
    val status = order.parsedStatus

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Order Details", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${order.buyerName} → ${com.example.data.model.sanitizeStoreName(order.sellerName)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Placed ${formatAdminTimestamp(order.createdAt?.seconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusChip(status = order.parsedStatus)
            }

            // Buyer Contact & Map Location
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Buyer Contact & Address", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (buyerProfile != null) {
                        Text(
                            text = "Email: ${buyerProfile.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PhoneContactRow(
                        label = "Mobile 1",
                        phone = order.buyerPhone,
                        verified = buyerProfile?.primaryPhoneVerified == true,
                        onCall = { p -> dialPhone(context, p) },
                        onCopy = { p -> copyText(context, "Buyer Mobile 1", p) }
                    )
                    if (!order.buyerSecondaryPhone.isNullOrBlank()) {
                        PhoneContactRow(
                            label = "Mobile 2",
                            phone = order.buyerSecondaryPhone,
                            verified = false,
                            onCall = { p -> dialPhone(context, p) },
                            onCopy = { p -> copyText(context, "Buyer Mobile 2", p) }
                        )
                    }
                    Text(
                        text = "Delivery Address: ${order.shippingAddress}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val lat = order.latitude ?: buyerProfile?.latitude
                    val lon = order.longitude ?: buyerProfile?.longitude
                    FilledTonalButton(
                        onClick = {
                            openLocationInGoogleMaps(
                                context = context,
                                latitude = lat,
                                longitude = lon,
                                addressQuery = order.shippingAddress
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Delivery Location in Google Maps")
                    }
                }
            }

            // Items List
            Text("Items (${order.items.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            order.items.forEach { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProductArtwork(
                            imageKey = item.imageKey,
                            imageUrl = item.imageUrl,
                            contentDescription = item.title,
                            modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.small)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = buildString {
                                    append("${item.quantity} × ${formatCurrency(item.price)}")
                                    if (!item.selectedSize.isNullOrBlank()) {
                                        append(" · Size: ${item.selectedSize}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(formatCurrency(item.price * item.quantity), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Order Total", style = MaterialTheme.typography.titleMedium)
                Text(formatCurrency(order.totalAmount), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }

            // Payment Control & Verification Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Payment Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PaymentMethodBadge(method = order.parsedPaymentMethod)
                            PaymentStatusChip(status = order.parsedPaymentStatus)
                        }
                    }

                    if (order.codFeeAmount > 0.0) {
                        Text(
                            text = "COD Handling Charge Included: +${formatCurrency(order.codFeeAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (order.prepaidDiscountAmount > 0.0) {
                        Text(
                            text = "Online Prepaid Discount Applied: -${formatCurrency(order.prepaidDiscountAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (!order.paymentReference.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Customer UTR / Ref: ${order.paymentReference}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { copyText(context, "Payment UTR", order.paymentReference) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Payment UTR", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (onUpdatePaymentStatus != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (order.parsedPaymentStatus == PaymentStatus.ONLINE_PENDING_VERIFY) {
                                Button(
                                    onClick = {
                                        onUpdatePaymentStatus(PaymentStatus.PAID, "Online UPI payment verified by NB Admin")
                                        onDismiss()
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_verify_payment_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verify & Mark Paid")
                                }
                            }
                            if (order.parsedPaymentMethod == PaymentMethod.COD &&
                                order.parsedPaymentStatus == PaymentStatus.COD_PENDING &&
                                !status.isTerminal
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        onUpdatePaymentStatus(PaymentStatus.COD_COLLECTED, "COD cash settled by NB Admin")
                                        onDismiss()
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_mark_cod_collected_button")
                                ) {
                                    Text("Mark Cash Collected")
                                }
                            }
                            if (order.parsedPaymentStatus == PaymentStatus.PAID || order.parsedPaymentStatus == PaymentStatus.COD_COLLECTED) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdatePaymentStatus(PaymentStatus.REFUNDED, "Marked refunded by NB Admin")
                                        onDismiss()
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_mark_refunded_button")
                                ) {
                                    Text("Mark Refunded")
                                }
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Bill: ${order.effectiveBillNumber} · QR PIN: ${order.effectiveDeliveryCode}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (!order.deliveryBoyName.isNullOrBlank()) {
                            "Assigned Delivery Partner: ${order.deliveryBoyName}${order.deliveryBoyPhone?.let { " ($it)" } ?: ""}"
                        } else {
                            "No delivery partner assigned yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (status == OrderStatus.CANCELLED && !order.cancelReason.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Cancellation Reason (${order.cancelledBy ?: "Buyer"})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = order.cancelReason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (!order.returnReason.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Return Request (${order.returnType ?: "Refund"}) · ${status.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = order.returnReason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (!order.adminNote.isNullOrBlank()) {
                            Text(
                                text = "Admin Decision Note: ${order.adminNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            if (onOpenBillAndLabel != null) {
                FilledTonalButton(
                    onClick = onOpenBillAndLabel,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Auto Bill & Print Parcel Box Sticker")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (status.isReturnStage) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Return & Refund Decision",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = adminNoteDraft,
                        onValueChange = { adminNoteDraft = it },
                        label = { Text("NB Admin Note for Customer (Optional)") },
                        placeholder = { Text("e.g., Pickup scheduled or refund processed") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_return_note_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (status == OrderStatus.RETURN_REQUESTED) {
                            Button(
                                onClick = {
                                    onUpdateStatus(
                                        OrderStatus.RETURN_APPROVED,
                                        adminNoteDraft.trim().ifBlank { "Return approved by NB Admin" }
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_approve_return_button")
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = {
                                    onUpdateStatus(
                                        OrderStatus.RETURN_REJECTED,
                                        adminNoteDraft.trim().ifBlank { "Return declined by NB Admin" }
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_decline_return_button")
                            ) { Text("Decline") }
                        }
                        Button(
                            onClick = {
                                onUpdateStatus(
                                    OrderStatus.RETURNED,
                                    adminNoteDraft.trim().ifBlank { "Returned & refunded by NB Admin" }
                                )
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("admin_complete_return_button")
                        ) { Text("Mark Returned") }
                    }
                }
            } else if (status.isInPipeline) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status != OrderStatus.CONFIRMED) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.CONFIRMED, null); onDismiss() },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Confirm") }
                    }
                    if (status != OrderStatus.SHIPPED) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.SHIPPED, null); onDismiss() },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Ship") }
                    }
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.DELIVERED, null); onDismiss() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Deliver") }
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED, "Cancelled by NB Admin"); onDismiss() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductDetailSheet(
    product: Product,
    onDismiss: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    SellerAvatar(photoUrl = product.sellerPhotoUrl, contentDescription = product.sellerName, modifier = Modifier.size(38.dp))
                    Column {
                        Text(product.title, style = MaterialTheme.typography.titleLarge)
                        Text("Seller: ${com.example.data.model.sanitizeStoreName(product.sellerName)} · ${product.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Switch(checked = product.active, onCheckedChange = { onToggleActive() })
            }

            if (product.allPhotos.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(product.allPhotos) { photo ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ProductArtwork(
                                imageKey = product.imageKey,
                                imageUrl = photo.url,
                                contentDescription = "${product.title} ${photo.label}",
                                modifier = Modifier.size(110.dp).clip(MaterialTheme.shapes.medium)
                            )
                            Text(photo.label.ifBlank { "Photo" }, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            } else {
                ProductArtwork(
                    imageKey = product.imageKey,
                    imageUrl = product.coverImageUrl,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(MaterialTheme.shapes.medium)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Price: ${formatCurrency(product.price)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Stock: ${product.stock}", style = MaterialTheme.typography.titleMedium)
            }
            if (!product.brand.isNullOrBlank() || !product.unitOrSize.isNullOrBlank()) {
                Text(
                    text = listOfNotNull(product.brand, product.unitOrSize, product.condition).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!product.headline.isNullOrBlank()) {
                Text(product.headline, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
            }
            if (product.availableSizes.isNotEmpty()) {
                Text(
                    text = "Sizes: ${product.availableSizes.joinToString(", ")}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(product.description, style = MaterialTheme.typography.bodyMedium)
            if (!product.highlights.isNullOrBlank()) {
                Text("Highlights:\n${product.highlights}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!product.additionalDetails.isNullOrBlank()) {
                Text("Additional Details:\n${product.additionalDetails}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Product from Catalog", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
