package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.sanitizeStoreName
import java.text.SimpleDateFormat
import java.util.Locale

internal fun formatOrderTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Pending"
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return fmt.format(millis)
}

internal fun orderTrackingProgress(status: OrderStatus): Float = when (status) {
    OrderStatus.PLACED -> 0.08f
    OrderStatus.CONFIRMED -> 0.34f
    OrderStatus.SHIPPED -> 0.64f
    OrderStatus.OUT_FOR_DELIVERY -> 0.88f
    OrderStatus.DELIVERED,
    OrderStatus.RETURN_REQUESTED,
    OrderStatus.RETURN_APPROVED,
    OrderStatus.RETURNED,
    OrderStatus.RETURN_REJECTED -> 1.0f
    OrderStatus.CANCELLED -> 0f
}

internal fun orderHeadlineForStatus(status: OrderStatus): String = when (status) {
    OrderStatus.PLACED -> "Order Received"
    OrderStatus.CONFIRMED -> "Confirmed & Packing"
    OrderStatus.SHIPPED -> "In Transit"
    OrderStatus.OUT_FOR_DELIVERY -> "Out for Delivery"
    OrderStatus.DELIVERED -> "Delivered"
    OrderStatus.CANCELLED -> "Order Cancelled"
    OrderStatus.RETURN_REQUESTED -> "Return Requested"
    OrderStatus.RETURN_APPROVED -> "Return Approved"
    OrderStatus.RETURNED -> "Returned & Refunded"
    OrderStatus.RETURN_REJECTED -> "Return Declined"
}

internal fun orderSubtitleForStatus(order: Order): String = when (order.parsedStatus) {
    OrderStatus.PLACED -> "Waiting for ${sanitizeStoreName(order.sellerName)} to confirm your order."
    OrderStatus.CONFIRMED -> "Seller has confirmed your order and is preparing your parcel."
    OrderStatus.SHIPPED -> if (!order.deliveryBoyName.isNullOrBlank()) {
        "Picked up by ${order.deliveryBoyName} and moving toward your area."
    } else {
        "Parcel is packed and ready for delivery partner assignment."
    }
    OrderStatus.OUT_FOR_DELIVERY -> if (!order.deliveryBoyName.isNullOrBlank()) {
        "${order.deliveryBoyName} is on the way to your doorstep."
    } else {
        "Your order is out for delivery. Keep your Delivery QR ready."
    }
    OrderStatus.DELIVERED -> {
        val dt = order.deliveredAt?.toDate()?.time ?: order.updatedAt?.toDate()?.time
        if (dt != null) "Delivered on ${formatOrderTimestamp(dt)}." else "Successfully delivered."
    }
    OrderStatus.CANCELLED -> order.cancelReason?.takeIf { it.isNotBlank() }
        ?: "This order was cancelled."
    OrderStatus.RETURN_REQUESTED -> "Your return/refund request is being reviewed."
    OrderStatus.RETURN_APPROVED -> "Your return has been approved. Support will coordinate next steps."
    OrderStatus.RETURNED -> "Return completed and refund processed."
    OrderStatus.RETURN_REJECTED -> order.adminNote?.takeIf { it.isNotBlank() }
        ?: "This return request was declined."
}

@Composable
internal fun TrackingLiveBadge(
    label: String,
    isPulsing: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "live_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(99.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .scale(if (isPulsing) pulseScale else 1f)
                    .clip(CircleShape)
                    .background(if (isPulsing) Color.White else Color.White.copy(alpha = 0.7f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
internal fun DeliveryRouteProgressCard(
    order: Order,
    modifier: Modifier = Modifier
) {
    val status = order.parsedStatus
    val targetFraction = orderTrackingProgress(status)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "route_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val dotCenterColor = MaterialTheme.colorScheme.surface

    val storeLabel = sanitizeStoreName(order.sellerName)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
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
                Text(
                    text = "Delivery Journey",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${(targetFraction * 100).toInt()}% complete",
                    style = MaterialTheme.typography.labelMedium,
                    color = activeColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Responsive Canvas route line drawn from DrawScope dimensions
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    val pad = 22.dp.toPx()
                    val cy = size.height / 2f
                    val startX = pad
                    val endX = (size.width - pad).coerceAtLeast(startX + 1f)
                    val totalW = endX - startX
                    val currentX = startX + totalW * animatedFraction

                    // Dashed remaining route
                    drawLine(
                        color = trackColor,
                        start = Offset(startX, cy),
                        end = Offset(endX, cy),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                    )

                    // Solid completed progress
                    if (animatedFraction > 0.01f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(activeColor, accentColor),
                                startX = startX,
                                endX = currentX.coerceAtLeast(startX + 1f)
                            ),
                            start = Offset(startX, cy),
                            end = Offset(currentX, cy),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Store start node
                    drawCircle(color = activeColor, radius = 9.dp.toPx(), center = Offset(startX, cy))
                    drawCircle(color = dotCenterColor, radius = 4.dp.toPx(), center = Offset(startX, cy))

                    // Doorstep end node
                    val reachedEnd = animatedFraction >= 0.99f
                    drawCircle(
                        color = if (reachedEnd) accentColor else trackColor,
                        radius = 9.dp.toPx(),
                        center = Offset(endX, cy)
                    )
                    drawCircle(
                        color = dotCenterColor,
                        radius = 4.dp.toPx(),
                        center = Offset(endX, cy)
                    )

                    // Moving parcel / rider indicator
                    if (!reachedEnd && animatedFraction > 0f) {
                        drawCircle(
                            color = activeColor.copy(alpha = 0.2f),
                            radius = 18.dp.toPx(),
                            center = Offset(currentX, cy)
                        )
                        drawCircle(
                            color = activeColor,
                            radius = 11.dp.toPx(),
                            center = Offset(currentX, cy)
                        )
                        drawCircle(
                            color = dotCenterColor,
                            radius = 4.dp.toPx(),
                            center = Offset(currentX, cy)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = activeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = storeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = order.buyerName.ifBlank { "Your Address" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun DriverUpdatesCard(
    order: Order,
    onOpenHelpline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val driverName = order.deliveryBoyName?.trim().orEmpty()
    val driverPhone = order.deliveryBoyPhone?.trim().orEmpty()
    val status = order.parsedStatus

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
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
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Delivery Partner & Updates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (driverName.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = CircleShape,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = "Delivery Partner",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = driverName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Verified Partner",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = when (status) {
                                    OrderStatus.OUT_FOR_DELIVERY -> "Out for delivery · Heading to you"
                                    OrderStatus.DELIVERED -> "Delivered your parcel"
                                    else -> "Assigned delivery partner"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (driverPhone.isNotEmpty()) {
                                Text(
                                    text = driverPhone,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (driverPhone.isNotEmpty()) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$driverPhone"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tracking_call_driver_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call Driver")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenHelpline,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tracking_driver_helpline_button")
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Help")
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = when (status) {
                                OrderStatus.CANCELLED -> Icons.Rounded.Cancel
                                else -> Icons.Rounded.Inventory2
                            },
                            contentDescription = null,
                            tint = if (status == OrderStatus.CANCELLED) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (status) {
                                    OrderStatus.CANCELLED -> "No delivery partner assigned"
                                    OrderStatus.SHIPPED -> "Waiting for partner pickup"
                                    OrderStatus.DELIVERED -> "Delivery completed"
                                    else -> "Delivery partner will appear here"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (status) {
                                    OrderStatus.CANCELLED -> "This order was cancelled before delivery."
                                    OrderStatus.SHIPPED -> "As soon as a driver claims this shipment, their name and call button show up live."
                                    OrderStatus.DELIVERED -> "Your parcel was marked delivered."
                                    else -> "This screen updates automatically as soon as the seller ships and a driver picks up your parcel."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onOpenHelpline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tracking_helpline_button")
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Contact NB Shop Support")
                }
            }
        }
    }
}

private data class TimelineStepData(
    val title: String,
    val detail: String,
    val timestampLabel: String?,
    val icon: ImageVector,
    val completed: Boolean,
    val active: Boolean
)

@Composable
internal fun VerticalTrackingTimelineCard(
    order: Order,
    modifier: Modifier = Modifier
) {
    val status = order.parsedStatus
    val createdMillis = order.createdAt?.toDate()?.time
    val updatedMillis = order.updatedAt?.toDate()?.time
    val deliveredMillis = order.deliveredAt?.toDate()?.time

    val steps = if (status == OrderStatus.CANCELLED) {
        listOf(
            TimelineStepData(
                title = "Order Placed",
                detail = "Order received by ${sanitizeStoreName(order.sellerName)}",
                timestampLabel = createdMillis?.let { formatOrderTimestamp(it) },
                icon = Icons.Rounded.Receipt,
                completed = true,
                active = false
            ),
            TimelineStepData(
                title = "Order Cancelled",
                detail = order.cancelReason?.takeIf { it.isNotBlank() } ?: "Cancelled before delivery.",
                timestampLabel = (order.cancelledAt?.toDate()?.time ?: updatedMillis)?.let { formatOrderTimestamp(it) },
                icon = Icons.Rounded.Cancel,
                completed = true,
                active = true
            )
        )
    } else {
        val currentStepIndex = when (status) {
            OrderStatus.PLACED -> 0
            OrderStatus.CONFIRMED -> 1
            OrderStatus.SHIPPED -> 2
            OrderStatus.OUT_FOR_DELIVERY -> 3
            OrderStatus.DELIVERED,
            OrderStatus.RETURN_REQUESTED,
            OrderStatus.RETURN_APPROVED,
            OrderStatus.RETURNED,
            OrderStatus.RETURN_REJECTED -> 4
            OrderStatus.CANCELLED -> 0
        }
        val baseSteps = mutableListOf(
            TimelineStepData(
                title = "Order Placed",
                detail = "Order received by ${sanitizeStoreName(order.sellerName)}",
                timestampLabel = createdMillis?.let { formatOrderTimestamp(it) },
                icon = Icons.Rounded.Receipt,
                completed = currentStepIndex >= 0,
                active = currentStepIndex == 0
            ),
            TimelineStepData(
                title = "Seller Confirmed & Packed",
                detail = if (order.labelPrinted) "Shipping box label printed & ready" else "Order confirmed and being prepared",
                timestampLabel = if (currentStepIndex == 1) updatedMillis?.let { formatOrderTimestamp(it) } else null,
                icon = Icons.Rounded.Inventory2,
                completed = currentStepIndex >= 1,
                active = currentStepIndex == 1
            ),
            TimelineStepData(
                title = "Shipped",
                detail = if (!order.deliveryBoyName.isNullOrBlank()) {
                    "Dispatched with ${order.deliveryBoyName}"
                } else {
                    "Handed over to delivery network"
                },
                timestampLabel = if (currentStepIndex == 2) updatedMillis?.let { formatOrderTimestamp(it) } else null,
                icon = Icons.Rounded.LocalShipping,
                completed = currentStepIndex >= 2,
                active = currentStepIndex == 2
            ),
            TimelineStepData(
                title = "Out for Delivery",
                detail = if (!order.deliveryBoyName.isNullOrBlank()) {
                    "${order.deliveryBoyName} is approaching your address"
                } else {
                    "Keep your Delivery QR code ready for handover"
                },
                timestampLabel = if (currentStepIndex == 3) updatedMillis?.let { formatOrderTimestamp(it) } else null,
                icon = Icons.Rounded.LocationOn,
                completed = currentStepIndex >= 3,
                active = currentStepIndex == 3
            ),
            TimelineStepData(
                title = "Delivered",
                detail = "Verified handover at your doorstep",
                timestampLabel = (deliveredMillis ?: if (currentStepIndex == 4) updatedMillis else null)?.let { formatOrderTimestamp(it) },
                icon = Icons.Rounded.CheckCircle,
                completed = currentStepIndex >= 4,
                active = status == OrderStatus.DELIVERED
            )
        )
        if (status.isReturnStage || status == OrderStatus.RETURNED || status == OrderStatus.RETURN_REJECTED) {
            baseSteps.add(
                TimelineStepData(
                    title = status.label,
                    detail = order.adminNote?.takeIf { it.isNotBlank() }
                        ?: order.returnReason?.takeIf { it.isNotBlank() }
                        ?: "Return request update",
                    timestampLabel = (order.returnRequestedAt?.toDate()?.time ?: updatedMillis)?.let { formatOrderTimestamp(it) },
                    icon = Icons.AutoMirrored.Rounded.AssignmentReturn,
                    completed = true,
                    active = true
                )
            )
        }
        baseSteps
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Live Status Timeline",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            steps.forEachIndexed { idx, step ->
                val isLast = idx == steps.lastIndex
                val isCancelledStep = status == OrderStatus.CANCELLED && isLast
                val dotColor = when {
                    isCancelledStep -> MaterialTheme.colorScheme.error
                    step.active -> MaterialTheme.colorScheme.primary
                    step.completed -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val iconTint = when {
                    isCancelledStep -> MaterialTheme.colorScheme.onError
                    step.completed || step.active -> Color.White
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = dotColor,
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (step.completed && !step.active && !isCancelledStep) {
                                        Icons.Rounded.Check
                                    } else {
                                        step.icon
                                    },
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .background(
                                        if (step.completed && steps[idx + 1].completed) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (step.active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (step.completed || step.active) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (!step.timestampLabel.isNullOrBlank()) {
                                Text(
                                    text = step.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
