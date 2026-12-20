package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.countryFlagEmoji
import com.example.data.model.resolveUserCountry
import com.example.ui.components.SellerAvatar
import com.example.ui.components.formatCurrency
import java.util.Locale

data class CountryUsageStat(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val userCount: Int,
    val percentage: Float,
    val orderCount: Int,
    val revenue: Double
)

fun computeCountryUsageStats(
    users: List<UserProfile>,
    orders: List<Order>
): List<CountryUsageStat> {
    if (users.isEmpty()) return emptyList()
    val userCountryById = users.associate { it.userId to resolveUserCountry(it) }
    val groupedUsers = users.groupBy { userCountryById[it.userId] ?: resolveUserCountry(it) }
    val totalUsers = users.size.toFloat().coerceAtLeast(1f)

    return groupedUsers.map { (country, countryUsers) ->
        val uids = countryUsers.map { it.userId }.toSet()
        val countryOrders = orders.filter { it.buyerId in uids && it.parsedStatus != OrderStatus.CANCELLED }
        CountryUsageStat(
            code = country.code,
            name = country.name,
            flagEmoji = countryFlagEmoji(country.code),
            userCount = countryUsers.size,
            percentage = (countryUsers.size.toFloat() / totalUsers) * 100f,
            orderCount = countryOrders.size,
            revenue = countryOrders.sumOf { it.totalAmount }
        )
    }.sortedWith(
        compareByDescending<CountryUsageStat> { it.code != "ZZ" }
            .thenByDescending { it.userCount }
            .thenByDescending { it.revenue }
            .thenBy { it.name }
    )
}

@Composable
fun AdminCountryAnalyticsCard(
    users: List<UserProfile>,
    orders: List<Order>,
    modifier: Modifier = Modifier
) {
    val stats = remember(users, orders) { computeCountryUsageStats(users, orders) }
    val activeCountriesCount = remember(stats) { stats.count { it.code != "ZZ" } }
    val barPalette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF5B4BDB),
        Color(0xFF00897B),
        Color(0xFFD84315)
    )

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_country_analytics_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "App Reach by Country (%)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live data from registered NB Shop accounts & orders",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "$activeCountriesCount ${if (activeCountriesCount == 1) "Country" else "Countries"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (stats.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No user data synced yet. Country percentages appear automatically as users sign in to NB Shop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Multi-segment overview bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    stats.forEachIndexed { idx, stat ->
                        val weight = stat.percentage.coerceAtLeast(1f)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                                .background(
                                    if (stat.code == "ZZ") MaterialTheme.colorScheme.outline
                                    else barPalette[idx % barPalette.size]
                                )
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.forEachIndexed { idx, stat ->
                        val barColor = if (stat.code == "ZZ") {
                            MaterialTheme.colorScheme.outline
                        } else {
                            barPalette[idx % barPalette.size]
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                                    Text(
                                        text = stat.flagEmoji,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Column {
                                        Text(
                                            text = if (stat.code != "ZZ") "${stat.name} (${stat.code})" else stat.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${stat.userCount} ${if (stat.userCount == 1) "user" else "users"} · ${stat.orderCount} ${if (stat.orderCount == 1) "order" else "orders"} (${formatCurrency(stat.revenue)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = barColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", stat.percentage),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = barColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((stat.percentage / 100f).coerceIn(0.02f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(barColor)
                                )
                            }
                        }
                        if (idx < stats.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPartnerDirectoryCard(
    title: String,
    subtitle: String,
    isDeliverySection: Boolean,
    partners: List<UserProfile>,
    orders: List<Order>,
    products: List<Product>,
    onInspectPartner: (UserProfile) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isDeliverySection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val icon = if (isDeliverySection) Icons.Rounded.LocalShipping else Icons.Rounded.Storefront

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isDeliverySection) "admin_verified_delivery_card" else "admin_verified_sellers_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text(
                            text = "$title (${partners.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onViewAll,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("View All")
                }
            }

            if (partners.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isDeliverySection) {
                            "No verified delivery boys yet. Approve applicants in the Users tab."
                        } else {
                            "No verified product sellers yet. Approve sellers in the Users tab."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                partners.take(4).forEach { partner ->
                    val country = resolveUserCountry(partner)
                    val flag = countryFlagEmoji(country.code)
                    val phoneDisplay = if (isDeliverySection) {
                        partner.deliveryPhone?.takeIf { it.isNotBlank() } ?: partner.primaryPhone ?: "Phone not set"
                    } else {
                        partner.primaryPhone?.takeIf { it.isNotBlank() } ?: partner.deliveryPhone ?: "Phone not set"
                    }

                    val statLine = if (isDeliverySection) {
                        val assigned = orders.filter { it.deliveryBoyId == partner.userId }
                        val delivered = assigned.count { it.parsedStatus == OrderStatus.DELIVERED }
                        val active = assigned.count { it.parsedStatus == OrderStatus.OUT_FOR_DELIVERY }
                        val codCollected = assigned
                            .filter { it.parsedPaymentMethod == PaymentMethod.COD && it.parsedPaymentStatus == PaymentStatus.COD_COLLECTED }
                            .sumOf { it.totalAmount }
                        val vehicle = partner.deliveryVehicle?.takeIf { it.isNotBlank() } ?: "Vehicle N/A"
                        "$vehicle · $delivered delivered · $active active · COD ${formatCurrency(codCollected)}"
                    } else {
                        val pList = products.filter { it.sellerId == partner.userId }
                        val liveCount = pList.count { it.active }
                        val sOrders = orders.filter { it.sellerId == partner.userId && it.parsedStatus != OrderStatus.CANCELLED }
                        val rev = sOrders.sumOf { it.totalAmount }
                        "$liveCount/${pList.size} live items · ${sOrders.size} orders · ${formatCurrency(rev)}"
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInspectPartner(partner) }
                            .testTag(
                                if (isDeliverySection) "overview_delivery_partner_${partner.userId}"
                                else "overview_seller_partner_${partner.userId}"
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SellerAvatar(
                                photoUrl = partner.effectivePhotoUrl,
                                contentDescription = partner.displayName,
                                modifier = Modifier.size(44.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (!isDeliverySection && !partner.storeName.isNullOrBlank()) {
                                            partner.storeName
                                        } else {
                                            partner.displayName
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Verified",
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(text = flag, style = MaterialTheme.typography.labelMedium)
                                }
                                Text(
                                    text = buildString {
                                        if (!isDeliverySection && !partner.storeName.isNullOrBlank()) {
                                            append("${partner.displayName} · ")
                                        }
                                        append(phoneDisplay)
                                        if (partner.primaryPhoneVerified) append(" (OTP✓)")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open full verified details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
