package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.DAY_MILLIS
import com.example.data.model.DeliveryStatus
import com.example.data.model.HelplineTicket
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.SellerStatus
import com.example.data.model.UserProfile
import com.example.ui.components.formatCurrency
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Shared royal-purple & lavender admin palette accents
private val AdminDeepIndigo = Color(0xFF280B8C)
private val AdminRoyalViolet = Color(0xFF5D22DF)
private val AdminBrightViolet = Color(0xFF7B3FF2)
private val AdminSoftLavenderPill = Color(0xFFEDE6FF)
private val AdminBlueAccent = Color(0xFF2563EB)
private val AdminBlueSoft = Color(0xFFE7F0FF)
private val AdminGreenAccent = Color(0xFF16A34A)
private val AdminGreenSoft = Color(0xFFE2F7EA)
private val AdminPinkAccent = Color(0xFFDB2777)
private val AdminPinkSoft = Color(0xFFFCE7F3)
private val AdminAmberAccent = Color(0xFFD97706)
private val AdminAmberSoft = Color(0xFFFEF3C7)
private val AdminPurpleAccent = Color(0xFF6D28D9)
private val AdminPurpleSoft = Color(0xFFF1E9FF)

@Composable
fun AdminRoyalHeader(
    currentUserEmail: String,
    notificationCount: Int,
    onMenuClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(AdminDeepIndigo, AdminRoyalViolet, AdminBrightViolet)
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
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("admin_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open Admin Settings & Policies",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF3A1A9E),
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.admin_shield_badge_1797661835192),
                        contentDescription = "NB Admin badge",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NB Admin",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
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
                            text = currentUserEmail.ifBlank { BOOTSTRAP_ADMIN_EMAIL },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier.testTag("admin_helpline_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (notificationCount > 0) {
                                Badge(
                                    containerColor = Color(0xFFEF4444),
                                    contentColor = Color.White
                                ) {
                                    Text(if (notificationCount > 99) "99+" else "$notificationCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Alerts and Customer Helpline Inbox",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.testTag("admin_settings_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier
                            .size(38.dp)
                            .border(2.dp, Color.White, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Admin profile and settings",
                                tint = AdminRoyalViolet,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminHeroRevenueCard(
    gmv: Double,
    growthPercent: Double?,
    openSellerMode: Boolean,
    approvedSellersCount: Int,
    openDeliveryMode: Boolean,
    billsCount: Int,
    onGoToBills: () -> Unit,
    onGoToUsers: () -> Unit
) {
    val formattedAmount = remember(gmv) { formatWholeRupee(gmv) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = AdminRoyalViolet.copy(alpha = 0.25f),
                spotColor = AdminRoyalViolet.copy(alpha = 0.30f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1A116B),
                        Color(0xFF5124D8),
                        Color(0xFF9F53F8)
                    )
                )
            )
    ) {
        // 3D glossy shopping cart visual blended smoothly onto the right side
        Image(
            painter = painterResource(id = R.drawable.admin_hero_cart_1797661834093),
            contentDescription = "Shopping cart revenue visual",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.56f)
                .height(178.dp)
        )

        // Smooth gradient scrim so left-side revenue text stays ultra sharp
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFF191068),
                        0.46f to Color(0xFF391BA8).copy(alpha = 0.94f),
                        0.72f to Color(0xFF5B2AE0).copy(alpha = 0.42f),
                        1.0f to Color(0xFF8B4FF5).copy(alpha = 0.08f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Marketplace Gross Revenue",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.Medium
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formattedAmount,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                if (growthPercent != null) {
                    val isPositive = growthPercent >= 0.0
                    val pillColor = if (isPositive) Color(0xFF16A34A) else Color(0xFFDC2626)
                    Surface(
                        color = pillColor.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            val sign = if (isPositive) "+" else ""
                            Text(
                                text = "$sign${"%.1f".format(Locale.US, growthPercent)}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFF16A34A).copy(alpha = 0.88f),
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

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onGoToUsers,
                    color = Color.White.copy(alpha = 0.16f),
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
                            text = if (openSellerMode) "Sellers: Open ($approvedSellersCount)" else "Sellers: $approvedSellersCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onGoToUsers,
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (openDeliveryMode) "Delivery: Open" else "Delivery: Approval",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Overlapping white pill button in bottom-right corner
        Surface(
            onClick = onGoToBills,
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .testTag("hero_auto_bills_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Auto Bills",
                    tint = AdminRoyalViolet,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Auto",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1F1633),
                        fontWeight = FontWeight.Bold,
                        lineHeight = 13.sp
                    )
                    Text(
                        text = "Bills ($billsCount)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminRoyalViolet,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AdminSummaryKpiRow(
    billsCount: Int,
    unprintedBillsCount: Int,
    ordersCount: Int,
    pipelineCount: Int,
    usersCount: Int,
    sellersCount: Int,
    driversCount: Int,
    onGoToBills: () -> Unit,
    onGoToOrders: () -> Unit,
    onGoToUsers: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CompactAdminKpiTile(
            icon = Icons.Rounded.ShoppingBag,
            iconTint = AdminBlueAccent,
            softBg = AdminBlueSoft,
            value = "$billsCount",
            title = "Auto Bills &\nLabels",
            pillText = "$unprintedBillsCount ready",
            onClick = onGoToBills,
            modifier = Modifier.weight(1f).testTag("kpi_bills_card")
        )
        CompactAdminKpiTile(
            icon = Icons.Rounded.LocalShipping,
            iconTint = AdminGreenAccent,
            softBg = AdminGreenSoft,
            value = "$ordersCount",
            title = "Total\nOrders",
            pillText = "$pipelineCount in pipeline",
            onClick = onGoToOrders,
            modifier = Modifier.weight(1f).testTag("kpi_orders_card")
        )
        CompactAdminKpiTile(
            icon = Icons.Rounded.Groups,
            iconTint = AdminPinkAccent,
            softBg = AdminPinkSoft,
            value = "$usersCount",
            title = "Verified\nNetwork",
            pillText = "$sellersCount sell · $driversCount drv",
            onClick = onGoToUsers,
            modifier = Modifier.weight(1f).testTag("kpi_users_card")
        )
    }
}

@Composable
private fun CompactAdminKpiTile(
    icon: ImageVector,
    iconTint: Color,
    softBg: Color,
    value: String,
    title: String,
    pillText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        modifier = modifier
            .border(1.dp, softBg.copy(alpha = 0.9f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(softBg.copy(alpha = 0.55f), Color.White),
                        center = Offset(30f, 30f),
                        radius = 220f
                    )
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = softBg,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1038),
                    maxLines = 1
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2B2142),
                lineHeight = 15.sp,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = softBg,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = pillText,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        color = iconTint,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = softBg,
                    shape = CircleShape,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open $title",
                            tint = iconTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class DailySalesBucket(
    val shortLabel: String,
    val tooltipDate: String,
    val revenue: Double
)

@Composable
fun AdminSalesOverviewCard(orders: List<Order>) {
    var selectedDays by remember { mutableIntStateOf(7) }
    var menuExpanded by remember { mutableStateOf(false) }

    val buckets = remember(orders, selectedDays) {
        buildDailySalesBuckets(orders, selectedDays)
    }

    var selectedIndex by remember(buckets) {
        val peakIdx = buckets.indices.maxByOrNull { buckets[it].revenue } ?: buckets.lastIndex
        mutableIntStateOf(if (peakIdx >= 0 && buckets[peakIdx].revenue > 0.0) peakIdx else buckets.lastIndex.coerceAtLeast(0))
    }

    val hasAnySales = buckets.any { it.revenue > 0.0 }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AdminSoftLavenderPill, RoundedCornerShape(24.dp))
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = AdminRoyalViolet,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Sales Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A1038)
                    )
                }

                Box {
                    Surface(
                        onClick = { menuExpanded = true },
                        color = AdminSoftLavenderPill,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sales_range_dropdown")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Last $selectedDays Days",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF2E1065),
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select date range",
                                tint = AdminRoyalViolet,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        listOf(7, 14, 30).forEach { days ->
                            DropdownMenuItem(
                                text = { Text("Last $days Days") },
                                onClick = {
                                    selectedDays = days
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (buckets.isEmpty()) {
                Text(
                    text = "Sales trend will appear once orders arrive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                val maxVal = (buckets.maxOfOrNull { it.revenue } ?: 0.0).let {
                    if (it <= 0.0) 200.0 else it * 1.25
                }
                val tickValues = remember(maxVal) {
                    val step = niceChartStep(maxVal)
                    listOf(0.0, step, step * 2, step * 3, step * 4)
                }
                val chartMax = tickValues.last().coerceAtLeast(1.0)
                val safeSelectedIndex = selectedIndex.coerceIn(0, buckets.lastIndex)
                val selectedBucket = buckets[safeSelectedIndex]

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    val density = LocalDensity.current
                    val chartLeftPaddingDp = 42.dp
                    val chartRightPaddingDp = 12.dp
                    val chartTopPaddingDp = 48.dp
                    val chartBottomPaddingDp = 24.dp
                    val totalWidthPx = with(density) { maxWidth.toPx() }
                    val plotLeftPx = with(density) { chartLeftPaddingDp.toPx() }
                    val plotRightPx = totalWidthPx - with(density) { chartRightPaddingDp.toPx() }
                    val plotWidthPx = (plotRightPx - plotLeftPx).coerceAtLeast(1f)
                    val totalHeightPx = with(density) { 190.dp.toPx() }
                    val plotTopPx = with(density) { chartTopPaddingDp.toPx() }
                    val plotBottomPx = totalHeightPx - with(density) { chartBottomPaddingDp.toPx() }
                    val plotHeightPx = (plotBottomPx - plotTopPx).coerceAtLeast(1f)

                    val stepX = if (buckets.size > 1) plotWidthPx / (buckets.size - 1) else 0f
                    val points = buckets.mapIndexed { idx, bucket ->
                        val x = plotLeftPx + idx * stepX
                        val normY = (bucket.revenue / chartMax).coerceIn(0.0, 1.0).toFloat()
                        val y = plotBottomPx - (normY * plotHeightPx)
                        Offset(x, y)
                    }

                    // Y-axis labels
                    Column(
                        modifier = Modifier
                            .width(chartLeftPaddingDp)
                            .fillMaxHeight()
                            .padding(top = chartTopPaddingDp - 6.dp, bottom = chartBottomPaddingDp - 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        tickValues.reversed().forEach { tick ->
                            Text(
                                text = formatCompactChartTick(tick),
                                fontSize = 10.sp,
                                color = Color(0xFF6B5E85),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }

                    // Smooth Bézier area line chart
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(buckets) {
                                detectTapGestures { tapOffset ->
                                    val closestIdx = points.indices.minByOrNull { idx ->
                                        abs(points[idx].x - tapOffset.x)
                                    } ?: safeSelectedIndex
                                    selectedIndex = closestIdx
                                }
                            }
                    ) {
                        // Subtle horizontal grid lines
                        val gridCount = tickValues.size - 1
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (i in 0..gridCount) {
                            val y = plotBottomPx - (i.toFloat() / gridCount) * plotHeightPx
                            drawLine(
                                color = Color(0xFFEDE8F8),
                                start = Offset(plotLeftPx, y),
                                end = Offset(plotRightPx, y),
                                strokeWidth = 1.5f,
                                pathEffect = if (i == 0) null else dash
                            )
                        }

                        if (points.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.lastIndex) {
                                    val p0 = points[i]
                                    val p1 = points[i + 1]
                                    val ctrlX = (p0.x + p1.x) / 2f
                                    cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, plotBottomPx)
                                lineTo(points.first().x, plotBottomPx)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        AdminBrightViolet.copy(alpha = 0.34f),
                                        AdminSoftLavenderPill.copy(alpha = 0.08f)
                                    ),
                                    startY = plotTopPx,
                                    endY = plotBottomPx
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = AdminRoyalViolet,
                                style = Stroke(
                                    width = 6f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        // Data point circles
                        val drawDots = buckets.size <= 10
                        points.forEachIndexed { idx, pt ->
                            val isSelected = idx == safeSelectedIndex
                            if (isSelected) {
                                drawCircle(
                                    color = AdminRoyalViolet.copy(alpha = 0.22f),
                                    radius = 18f,
                                    center = pt
                                )
                            }
                            if (drawDots || isSelected) {
                                drawCircle(
                                    color = AdminRoyalViolet,
                                    radius = if (isSelected) 10f else 8f,
                                    center = pt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = if (isSelected) 5.5f else 4f,
                                    center = pt
                                )
                            }
                        }
                    }

                    // X-axis labels
                    val xLabelStep = when {
                        buckets.size <= 7 -> 1
                        buckets.size <= 14 -> 2
                        else -> 5
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(start = chartLeftPaddingDp, end = chartRightPaddingDp)
                    ) {
                        buckets.forEachIndexed { idx, bucket ->
                            if (idx % xLabelStep == 0 || idx == buckets.lastIndex) {
                                val xPx = (points[idx].x - plotLeftPx).roundToInt()
                                Text(
                                    text = bucket.shortLabel,
                                    fontSize = 10.sp,
                                    color = if (idx == safeSelectedIndex) AdminRoyalViolet else Color(0xFF473A63),
                                    fontWeight = if (idx == safeSelectedIndex) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.offset {
                                        IntOffset((xPx - 28).coerceIn(0, (plotWidthPx - 56).roundToInt().coerceAtLeast(0)), 0)
                                    }
                                )
                            }
                        }
                    }

                    // Floating tooltip bubble above selected data point
                    val activePt = points[safeSelectedIndex]
                    val bubbleWidthPx = with(density) { 104.dp.toPx() }
                    val bubbleHeightPx = with(density) { 42.dp.toPx() }
                    val clampedBubbleX = (activePt.x - bubbleWidthPx / 2f)
                        .coerceIn(plotLeftPx, (totalWidthPx - bubbleWidthPx - 4f).coerceAtLeast(plotLeftPx))
                    val bubbleY = (activePt.y - bubbleHeightPx - with(density) { 12.dp.toPx() })
                        .coerceAtLeast(0f)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .offset { IntOffset(clampedBubbleX.roundToInt(), bubbleY.roundToInt()) }
                            .border(1.dp, AdminSoftLavenderPill, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatWholeRupee(selectedBucket.revenue),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1038),
                                maxLines = 1
                            )
                            Text(
                                text = selectedBucket.tooltipDate,
                                fontSize = 10.sp,
                                color = Color(0xFF6B5E85),
                                maxLines = 1
                            )
                        }
                    }
                }

                if (!hasAnySales) {
                    Text(
                        text = "No non-cancelled orders in the last $selectedDays days yet. Tap any point to inspect.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class AdminActivityItem(
    val id: String,
    val title: String,
    val timestampMillis: Long,
    val timeText: String,
    val icon: ImageVector,
    val tint: Color,
    val softBg: Color
)

@Composable
fun AdminRecentActivityCard(
    orders: List<Order>,
    users: List<UserProfile>,
    helplineTickets: List<HelplineTicket>,
    onViewAll: () -> Unit
) {
    val activities = remember(orders, users, helplineTickets) {
        val list = mutableListOf<AdminActivityItem>()
        val fmt = SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.US)

        orders.forEach { order ->
            val ts = (order.updatedAt ?: order.createdAt)?.toDate()?.time ?: 0L
            val shortRef = "#${order.effectiveBillNumber.takeLast(6)}"
            val item = when (order.parsedStatus) {
                OrderStatus.DELIVERED -> AdminActivityItem(
                    id = "ord_del_${order.id}",
                    title = "Order $shortRef has been delivered",
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.CheckCircleOutline,
                    tint = AdminGreenAccent,
                    softBg = AdminGreenSoft
                )
                OrderStatus.OUT_FOR_DELIVERY, OrderStatus.SHIPPED -> AdminActivityItem(
                    id = "ord_ship_${order.id}",
                    title = if (!order.deliveryBoyName.isNullOrBlank()) {
                        "Delivery assigned (${order.deliveryBoyName}) · $shortRef"
                    } else {
                        "Order $shortRef dispatched for delivery"
                    },
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.LocalShipping,
                    tint = AdminPurpleAccent,
                    softBg = AdminPurpleSoft
                )
                OrderStatus.CANCELLED -> AdminActivityItem(
                    id = "ord_can_${order.id}",
                    title = "Order $shortRef cancelled by ${order.cancelledBy ?: "buyer"}",
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.WarningAmber,
                    tint = Color(0xFFDC2626),
                    softBg = Color(0xFFFEE2E2)
                )
                OrderStatus.RETURN_REQUESTED, OrderStatus.RETURN_APPROVED -> AdminActivityItem(
                    id = "ord_ret_${order.id}",
                    title = "Return update on order $shortRef",
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.WarningAmber,
                    tint = AdminAmberAccent,
                    softBg = AdminAmberSoft
                )
                else -> AdminActivityItem(
                    id = "ord_new_${order.id}",
                    title = "New order received $shortRef (${order.buyerName})",
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.ShoppingBag,
                    tint = AdminPinkAccent,
                    softBg = AdminPinkSoft
                )
            }
            list += item
        }

        users.filter { !it.isAdminUser && (it.parsedSellerStatus == SellerStatus.PENDING || it.parsedSellerStatus == SellerStatus.APPROVED) }
            .forEach { user ->
                val ts = (user.updatedAt ?: user.createdAt)?.toDate()?.time ?: 0L
                val storeLabel = com.example.data.model.sanitizeStoreName(
                    user.storeName?.takeIf { it.isNotBlank() } ?: user.displayName
                )
                val title = if (user.parsedSellerStatus == SellerStatus.PENDING) {
                    "Seller approval requested: $storeLabel"
                } else {
                    "Seller active: $storeLabel"
                }
                list += AdminActivityItem(
                    id = "sel_${user.userId}",
                    title = title,
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.Groups,
                    tint = AdminAmberAccent,
                    softBg = AdminAmberSoft
                )
            }

        users.filter { !it.isAdminUser && it.parsedDeliveryStatus == DeliveryStatus.PENDING }
            .forEach { user ->
                val ts = (user.updatedAt ?: user.createdAt)?.toDate()?.time ?: 0L
                list += AdminActivityItem(
                    id = "drv_${user.userId}",
                    title = "Delivery partner request: ${user.displayName}",
                    timestampMillis = ts,
                    timeText = formatActivityTime(ts, fmt),
                    icon = Icons.Rounded.LocalShipping,
                    tint = AdminBlueAccent,
                    softBg = AdminBlueSoft
                )
            }

        helplineTickets.forEach { ticket ->
            val ts = (ticket.updatedAt ?: ticket.createdAt)?.toDate()?.time ?: 0L
            list += AdminActivityItem(
                id = "help_${ticket.id}",
                title = "Helpline chat: ${ticket.subject}",
                timestampMillis = ts,
                timeText = formatActivityTime(ts, fmt),
                icon = Icons.Rounded.SupportAgent,
                tint = AdminRoyalViolet,
                softBg = AdminPurpleSoft
            )
        }

        list.sortedByDescending { it.timestampMillis }.take(5)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AdminSoftLavenderPill, RoundedCornerShape(24.dp))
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = AdminRoyalViolet,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A1038)
                    )
                }

                Surface(
                    onClick = onViewAll,
                    color = AdminSoftLavenderPill,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("recent_activity_view_all_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelMedium,
                            color = AdminRoyalViolet,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "View all activity",
                            tint = AdminRoyalViolet,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (activities.isEmpty()) {
                Text(
                    text = "New orders, seller signups, delivery assignments & helpline messages will appear live here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    activities.forEachIndexed { index, item ->
                        val isFirst = index == 0
                        val isLast = index == activities.lastIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onViewAll)
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Vertical violet timeline line + dot
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(54.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    drawLine(
                                        color = AdminRoyalViolet.copy(alpha = 0.45f),
                                        start = Offset(cx, if (isFirst) cy else 0f),
                                        end = Offset(cx, if (isLast) cy else size.height),
                                        strokeWidth = 3.5f
                                    )
                                    drawCircle(
                                        color = AdminRoyalViolet,
                                        radius = 10f,
                                        center = Offset(cx, cy)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Surface(
                                shape = CircleShape,
                                color = item.softBg,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1A1038),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.timeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF6B5E85),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminQuickActionGrid(
    onManageOrders: () -> Unit,
    onManageUsers: () -> Unit,
    onManageCatalog: () -> Unit,
    onManageOffers: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionPastelPill(
                icon = Icons.Rounded.LocalShipping,
                iconTint = AdminPurpleAccent,
                containerColor = AdminPurpleSoft,
                iconCircleBg = Color(0xFFE3D5FF),
                title = "Manage Orders",
                subtitle = "View & track orders",
                onClick = onManageOrders,
                modifier = Modifier.weight(1f).testTag("quick_manage_orders_button")
            )
            QuickActionPastelPill(
                icon = Icons.Rounded.Groups,
                iconTint = AdminPinkAccent,
                containerColor = AdminPinkSoft,
                iconCircleBg = Color(0xFFFAD1E6),
                title = "Manage Users",
                subtitle = "View all users",
                onClick = onManageUsers,
                modifier = Modifier.weight(1f).testTag("quick_manage_users_button")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionPastelPill(
                icon = Icons.Rounded.ShoppingBag,
                iconTint = AdminGreenAccent,
                containerColor = AdminGreenSoft,
                iconCircleBg = Color(0xFFC8F0D6),
                title = "Manage Catalog",
                subtitle = "Products & categories",
                onClick = onManageCatalog,
                modifier = Modifier.weight(1f).testTag("quick_manage_catalog_button")
            )
            QuickActionPastelPill(
                icon = Icons.Rounded.Percent,
                iconTint = AdminAmberAccent,
                containerColor = AdminAmberSoft,
                iconCircleBg = Color(0xFFFDE68A),
                title = "Manage Offers",
                subtitle = "Create offers & deals",
                onClick = onManageOffers,
                modifier = Modifier.weight(1f).testTag("quick_manage_offers_button")
            )
        }
    }
}

@Composable
private fun QuickActionPastelPill(
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    iconCircleBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        modifier = modifier
            .height(68.dp)
            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconCircleBg,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1038),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = Color(0xFF53476B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = title,
                tint = Color(0xFF3E305C),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun AdminRoundedBottomNavBar(
    labels: List<String>,
    selectedIcons: List<ImageVector>,
    unselectedIcons: List<ImageVector>,
    badges: List<Int>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.White,
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, AdminBrightViolet.copy(alpha = 0.25f))
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val selected = selectedIndex == index
                val badgeCount = badges.getOrElse(index) { 0 }
                Surface(
                    onClick = { onSelect(index) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) AdminSoftLavenderPill else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_nav_${label.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                    ) {
                        BadgedBox(
                            badge = {
                                if (badgeCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    ) {
                                        Text(if (badgeCount > 99) "99+" else "$badgeCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) selectedIcons[index] else unselectedIcons[index],
                                contentDescription = label,
                                tint = if (selected) AdminRoyalViolet else Color(0xFF473B66),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (selected) AdminRoyalViolet else Color(0xFF473B66),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun formatWholeRupee(amount: Double): String {
    val whole = amount.roundToInt()
    return if (amount == whole.toDouble() || amount >= 100.0) {
        val grouped = "%,d".format(Locale("en", "IN"), whole)
        "₹$grouped"
    } else {
        formatCurrency(amount)
    }
}

private fun formatCompactChartTick(value: Double): String {
    return when {
        value >= 100000.0 -> "${"%.1f".format(Locale.US, value / 100000.0)}L"
        value >= 1000.0 -> "${(value / 1000.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else "%.1f".format(Locale.US, it) }}k"
        else -> value.roundToInt().toString()
    }
}

private fun niceChartStep(maxVal: Double): Double {
    val raw = maxVal / 4.0
    return when {
        raw <= 50.0 -> 50.0
        raw <= 100.0 -> 100.0
        raw <= 250.0 -> 250.0
        raw <= 500.0 -> 500.0
        raw <= 1000.0 -> 1000.0
        raw <= 2500.0 -> 2500.0
        raw <= 5000.0 -> 5000.0
        raw <= 10000.0 -> 10000.0
        else -> kotlin.math.ceil(raw / 5000.0) * 5000.0
    }
}

private fun formatActivityTime(tsMillis: Long, formatter: SimpleDateFormat): String {
    return if (tsMillis <= 0L) "Just now" else formatter.format(Date(tsMillis))
}

private fun startOfDayMillis(timeMillis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timeMillis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun buildDailySalesBuckets(orders: List<Order>, days: Int): List<DailySalesBucket> {
    val dayFmt = if (days <= 7) {
        SimpleDateFormat("EEE", Locale.US)
    } else {
        SimpleDateFormat("dd", Locale.US)
    }
    val tooltipFmt = SimpleDateFormat("EEE, dd MMM", Locale.US)
    val todayStart = startOfDayMillis(System.currentTimeMillis())

    val totalsByDay = mutableMapOf<Long, Double>()
    orders.filter { it.parsedStatus != OrderStatus.CANCELLED }.forEach { order ->
        val ts = order.createdAt?.toDate()?.time ?: return@forEach
        val bucketKey = startOfDayMillis(ts)
        totalsByDay[bucketKey] = (totalsByDay[bucketKey] ?: 0.0) + order.totalAmount
    }

    return (days - 1 downTo 0).map { daysAgo ->
        val dayMs = todayStart - daysAgo * DAY_MILLIS
        val date = Date(dayMs)
        DailySalesBucket(
            shortLabel = dayFmt.format(date),
            tooltipDate = tooltipFmt.format(date),
            revenue = totalsByDay[dayMs] ?: 0.0
        )
    }
}

fun computeWeeklyRevenueGrowth(orders: List<Order>): Double? {
    val now = System.currentTimeMillis()
    val thisWeekStart = now - 7L * DAY_MILLIS
    val prevWeekStart = now - 14L * DAY_MILLIS
    val validOrders = orders.filter { it.parsedStatus != OrderStatus.CANCELLED }
    val currentRev = validOrders.filter {
        val t = it.createdAt?.toDate()?.time ?: return@filter false
        t >= thisWeekStart
    }.sumOf { it.totalAmount }
    val prevRev = validOrders.filter {
        val t = it.createdAt?.toDate()?.time ?: return@filter false
        t in prevWeekStart until thisWeekStart
    }.sumOf { it.totalAmount }
    if (prevRev <= 0.0) return null
    return ((currentRev - prevRev) / prevRev) * 100.0
}
