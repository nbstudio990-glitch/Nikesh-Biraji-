package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.SellerAvatar
import com.example.ui.components.formatCurrency
import java.util.Locale
import kotlin.math.roundToInt

private val SellerDeepIndigo = Color(0xFF280B8C)
private val SellerRoyalViolet = Color(0xFF5D22DF)
private val SellerBrightViolet = Color(0xFF7B3FF2)
private val SellerPurpleSoft = Color(0xFFF3EEFF)
private val SellerPurpleAccent = Color(0xFF6D28D9)
private val SellerGreenSoft = Color(0xFFE4F8ED)
private val SellerGreenAccent = Color(0xFF15803D)
private val SellerAmberSoft = Color(0xFFFFF4E3)
private val SellerAmberAccent = Color(0xFFD97706)
private val SellerBlueSoft = Color(0xFFE8F1FF)
private val SellerBlueAccent = Color(0xFF2563EB)
private val SellerPinkSoft = Color(0xFFFCE8F3)
private val SellerPinkAccent = Color(0xFFDB2777)

@Composable
fun SellerRoyalHeader(
    storeName: String,
    sellerPhotoUrl: String?,
    activeAlertsCount: Int,
    onBack: () -> Unit,
    onAlertsClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(SellerDeepIndigo, SellerRoyalViolet, SellerBrightViolet)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("seller_header_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to NB Shop",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF3A1A9E),
                    modifier = Modifier
                        .size(42.dp)
                        .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.admin_shield_badge_1797661835192),
                        contentDescription = "Seller Hub badge",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = storeName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Text(
                            text = "Seller Hub",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onAlertsClick,
                    modifier = Modifier.testTag("seller_header_alerts_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (activeAlertsCount > 0) {
                                Badge(
                                    containerColor = Color(0xFFEF4444),
                                    contentColor = Color.White
                                ) {
                                    Text(if (activeAlertsCount > 99) "99+" else "$activeAlertsCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Pending orders alerts",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onAvatarClick,
                    modifier = Modifier.testTag("seller_header_profile_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                    ) {
                        SellerAvatar(
                            photoUrl = sellerPhotoUrl,
                            contentDescription = storeName,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SellerHeroStoreCard(
    revenue: Double,
    growthPercent: Double?,
    ordersCount: Int,
    customersCount: Int,
    onViewReports: () -> Unit,
    onOpenOrders: () -> Unit
) {
    val formattedRevenue = remember(revenue) {
        val whole = revenue.roundToInt()
        if (revenue == whole.toDouble() || revenue >= 100.0) {
            "₹${"%,d".format(Locale("en", "IN"), whole)}"
        } else {
            formatCurrency(revenue)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = SellerRoyalViolet.copy(alpha = 0.25f),
                spotColor = SellerRoyalViolet.copy(alpha = 0.30f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF201372),
                        Color(0xFF5623DA),
                        Color(0xFFA84EFF)
                    )
                )
            )
    ) {
        // 3D storefront smartphone with awning, cart & rising chart
        Image(
            painter = painterResource(id = R.drawable.seller_hero_store_1797662106728),
            contentDescription = "Seller storefront growth graphic",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.56f)
                .height(192.dp)
        )

        // Smooth scrim for crisp left-side text contrast
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFF1D126D),
                        0.48f to Color(0xFF3E1BB0).copy(alpha = 0.94f),
                        0.74f to Color(0xFF5F2AE0).copy(alpha = 0.36f),
                        1.0f to Color(0xFF8C4CF2).copy(alpha = 0.06f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Welcome Back!",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Grow Your Business Together",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formattedRevenue,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                if (growthPercent != null) {
                    val isPos = growthPercent >= 0.0
                    Surface(
                        color = if (isPos) Color(0xFF16A34A) else Color(0xFFDC2626),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isPos) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${if (isPos) "+" else ""}${"%.1f".format(Locale.US, growthPercent)}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFF16A34A).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenOrders,
                    color = Color.White.copy(alpha = 0.17f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$ordersCount Orders",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenOrders,
                    color = Color.White.copy(alpha = 0.17f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$customersCount Customers",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Overlapping bottom-right white View Reports pill button
        Surface(
            onClick = onViewReports,
            shape = RoundedCornerShape(50.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .testTag("seller_view_reports_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "View Reports",
                    style = MaterialTheme.typography.labelMedium,
                    color = SellerRoyalViolet,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "View Bills and Reports",
                    tint = SellerRoyalViolet,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun SellerKpiGrid2x2(
    totalOrders: Int,
    activeOrders: Int,
    totalCustomers: Int,
    productsSold: Long,
    listedProductsCount: Int,
    revenue: Double,
    readyLabelsCount: Int,
    onOpenOrders: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenBills: () -> Unit
) {
    val revenueLabel = remember(revenue) {
        val whole = revenue.roundToInt()
        if (revenue == whole.toDouble() || revenue >= 100.0) {
            "₹${"%,d".format(Locale("en", "IN"), whole)}"
        } else {
            formatCurrency(revenue)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SellerPastelKpiCard(
                icon = Icons.Rounded.ShoppingCart,
                iconTint = SellerPurpleAccent,
                iconCircleBg = Color(0xFFE7DAFF),
                cardBg = SellerPurpleSoft,
                label = "Total Orders",
                value = "$totalOrders",
                subLabel = "$activeOrders active",
                onClick = onOpenOrders,
                modifier = Modifier.weight(1f).testTag("seller_kpi_orders")
            )
            SellerPastelKpiCard(
                icon = Icons.Rounded.Groups,
                iconTint = SellerGreenAccent,
                iconCircleBg = Color(0xFFC5F2D6),
                cardBg = SellerGreenSoft,
                label = "Total Customers",
                value = "$totalCustomers",
                subLabel = if (totalCustomers > 0) "Verified buyers" else "No buyers yet",
                onClick = onOpenOrders,
                modifier = Modifier.weight(1f).testTag("seller_kpi_customers")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SellerPastelKpiCard(
                icon = Icons.Rounded.Inventory2,
                iconTint = SellerAmberAccent,
                iconCircleBg = Color(0xFFFDE2B5),
                cardBg = SellerAmberSoft,
                label = "Products Sold",
                value = "$productsSold",
                subLabel = "$listedProductsCount listed",
                onClick = onOpenProducts,
                modifier = Modifier.weight(1f).testTag("seller_kpi_sold")
            )
            SellerPastelKpiCard(
                icon = Icons.Rounded.AccountBalanceWallet,
                iconTint = SellerBlueAccent,
                iconCircleBg = Color(0xFFCFE2FF),
                cardBg = SellerBlueSoft,
                label = "Total Revenue",
                value = revenueLabel,
                subLabel = "$readyLabelsCount labels ready",
                onClick = onOpenBills,
                modifier = Modifier.weight(1f).testTag("seller_kpi_revenue")
            )
        }
    }
}

@Composable
private fun SellerPastelKpiCard(
    icon: ImageVector,
    iconTint: Color,
    iconCircleBg: Color,
    cardBg: Color,
    label: String,
    value: String,
    subLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        shadowElevation = 2.dp,
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconCircleBg,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF42365E),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1038),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = SellerGreenAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = subLabel,
                        fontSize = 11.sp,
                        color = SellerGreenAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $label",
                tint = Color(0xFF3E305C),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SellerQuickActionsRow(
    activeOrdersCount: Int,
    onAddProduct: () -> Unit,
    onManageOrders: () -> Unit,
    onOpenBills: () -> Unit,
    onEditStore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFEDE6FF), RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = SellerRoyalViolet,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A1038)
                    )
                }
                Surface(
                    onClick = onOpenBills,
                    color = Color.Transparent,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "See All",
                            style = MaterialTheme.typography.labelLarge,
                            color = SellerRoyalViolet,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "See all actions",
                            tint = SellerRoyalViolet,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionSquareTile(
                    icon = Icons.Rounded.Inventory2,
                    iconTint = SellerPurpleAccent,
                    circleBg = Color(0xFFE7DAFF),
                    cardBg = SellerPurpleSoft,
                    label = "Add\nProduct",
                    badgeCount = 0,
                    onClick = onAddProduct,
                    modifier = Modifier.weight(1f).testTag("seller_quick_add_product")
                )
                QuickActionSquareTile(
                    icon = Icons.Rounded.LocalOffer,
                    iconTint = SellerPinkAccent,
                    circleBg = Color(0xFFFAD1E6),
                    cardBg = SellerPinkSoft,
                    label = "Manage\nOrders",
                    badgeCount = activeOrdersCount,
                    onClick = onManageOrders,
                    modifier = Modifier.weight(1f).testTag("seller_quick_orders")
                )
                QuickActionSquareTile(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    iconTint = SellerGreenAccent,
                    circleBg = Color(0xFFC5F2D6),
                    cardBg = SellerGreenSoft,
                    label = "Auto Bills\n& Labels",
                    badgeCount = 0,
                    onClick = onOpenBills,
                    modifier = Modifier.weight(1f).testTag("seller_quick_bills")
                )
                QuickActionSquareTile(
                    icon = Icons.Rounded.Campaign,
                    iconTint = SellerAmberAccent,
                    circleBg = Color(0xFFFDE2B5),
                    cardBg = SellerAmberSoft,
                    label = "Store\nProfile",
                    badgeCount = 0,
                    onClick = onEditStore,
                    modifier = Modifier.weight(1f).testTag("seller_quick_profile")
                )
            }
        }
    }
}

@Composable
private fun QuickActionSquareTile(
    icon: ImageVector,
    iconTint: Color,
    circleBg: Color,
    cardBg: Color,
    label: String,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        modifier = modifier
            .height(104.dp)
            .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = circleBg,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    lineHeight = 13.5.sp,
                    color = Color(0xFF1A1038),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
            if (badgeCount > 0) {
                Surface(
                    color = Color(0xFFDC2626),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 9) "9+" else "$badgeCount",
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SellerStatusRocketBanner(
    liveProductsCount: Int,
    pendingOrdersCount: Int,
    onActionClick: () -> Unit
) {
    Surface(
        onClick = onActionClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .border(1.dp, Color(0xFFEDE6FF), RoundedCornerShape(22.dp))
            .testTag("seller_status_rocket_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.seller_status_rocket_1797662106834),
                contentDescription = "Store performance rocket",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.55f)
                    .fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.White,
                            0.56f to Color.White.copy(alpha = 0.94f),
                            0.80f to Color(0xFFF3EEFF).copy(alpha = 0.35f),
                            1.0f to Color.Transparent
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SellerGreenSoft,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                    Text(
                        text = if (pendingOrdersCount > 0) {
                            "$pendingOrdersCount Active Orders Ready"
                        } else {
                            "All Systems Running Smoothly!"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A1038),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pendingOrdersCount > 0) {
                            "Tap to pack & print parcel box labels"
                        } else {
                            "Your store is performing well · $liveProductsCount live items"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6B5E85),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
