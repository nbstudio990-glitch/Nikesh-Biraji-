package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalOffer
import com.example.data.model.MarketplaceSettings
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.UserProfile
import com.example.data.model.resolveOfferPricing
import com.example.ui.components.ProductArtwork
import com.example.ui.components.SellerAvatar
import com.example.ui.components.formatCurrency
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BazaarDeepPurple
import com.example.ui.theme.BazaarGoldStar
import com.example.ui.theme.BazaarLavenderTop
import com.example.ui.theme.BazaarMagenta
import com.example.ui.theme.BazaarOnUpiMint
import com.example.ui.theme.BazaarRatingGreen
import com.example.ui.theme.BazaarRoyalPurple
import com.example.ui.theme.BazaarSkylineSoft
import com.example.ui.theme.BazaarTruckCab
import com.example.ui.theme.BazaarTruckYellow
import com.example.ui.theme.BazaarUpiMintBg
import java.util.Locale

data class ShopFeaturedMood(
    val id: String,
    val label: String,
    @DrawableRes val imageRes: Int,
    val filterCategory: String? = null,
    val sortMode: ShopSortOption? = null
)

data class ShopCategoryTile(
    val category: String,
    val label: String,
    @DrawableRes val imageRes: Int
)

enum class ShopSortOption(val label: String) {
    FEATURED("For You"),
    TOP_SAVINGS("Best Deals"),
    PRICE_LOW("Price ↑"),
    PRICE_HIGH("Price ↓"),
    TOP_RATED("Top Rated")
}

@Composable
fun ShopLavenderHeader(
    userProfile: UserProfile?,
    defaultBuyerName: String,
    wishlistCount: Int,
    cartCount: Long,
    helplineUnreadCount: Int,
    onOpenAccount: () -> Unit,
    onOpenSellerHub: () -> Unit,
    onOpenLanguage: () -> Unit = {},
    onOpenWishlist: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenHelpline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: defaultBuyerName.takeIf { it.isNotBlank() }
        ?: "NB Shopper"
    val memberLabel = when {
        userProfile?.isSellerApproved == true -> "Verified Seller"
        userProfile?.primaryPhoneVerified == true -> "NB Member"
        else -> "NB Shopper"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpenAccount)
                .testTag("shop_header_profile")
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .border(2.dp, Color.White, CircleShape)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
            ) {
                SellerAvatar(
                    photoUrl = userProfile?.effectivePhotoUrl,
                    contentDescription = displayName,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = BazaarGoldStar,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = memberLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clickable(onClick = onOpenSellerHub)
                            .testTag("shop_header_seller_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = BazaarMagenta,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = strings.sellChip,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BazaarMagenta,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(0.8.dp, BazaarRoyalPurple.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clickable(onClick = onOpenLanguage)
                            .testTag("shop_header_language_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = strings.languageTitle,
                                tint = BazaarRoyalPurple,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = currentLang.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BazaarRoyalPurple,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            HeaderCircleIconButton(
                icon = Icons.Rounded.SupportAgent,
                contentDescription = "NB Shop Helpline",
                badgeCount = helplineUnreadCount,
                badgeColor = BazaarRoyalPurple,
                onClick = onOpenHelpline,
                testTag = "topbar_helpline_button"
            )
            HeaderCircleIconButton(
                icon = if (wishlistCount > 0) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Saved Wishlist",
                iconTint = if (wishlistCount > 0) BazaarMagenta else MaterialTheme.colorScheme.onSurface,
                badgeCount = wishlistCount,
                badgeColor = BazaarMagenta,
                onClick = onOpenWishlist,
                testTag = "shop_header_wishlist_button"
            )
            HeaderCircleIconButton(
                icon = Icons.Rounded.ShoppingCart,
                contentDescription = "Open Cart",
                badgeCount = cartCount.toInt(),
                badgeColor = BazaarMagenta,
                onClick = onOpenCart,
                testTag = "shop_header_cart_button"
            )
        }
    }
}

@Composable
private fun HeaderCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    badgeCount: Int = 0,
    badgeColor: Color = BazaarMagenta
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (badgeCount > 0) {
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-3).dp)
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ShopPillSearchBar(
    query: String,
    activeFilterCount: Int,
    onQueryChange: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(50.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = LocalAppStrings.current.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { /* live filter */ }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_search_input")
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("shop_search_clear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = onVoiceSearch,
                    modifier = Modifier.testTag("shop_voice_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenFilters,
                modifier = Modifier.testTag("shop_filter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Sort and filter products",
                        tint = if (activeFilterCount > 0) BazaarRoyalPurple else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                    if (activeFilterCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(BazaarMagenta)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShopDeliveryLocationBanner(
    userProfile: UserProfile?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val city = userProfile?.addressCity?.trim().orEmpty()
    val pin = userProfile?.addressPincode?.trim().orEmpty()
    val locationText = when {
        city.isNotEmpty() && pin.isNotEmpty() -> "${strings.deliveringTo} $city - $pin"
        city.isNotEmpty() -> "${strings.deliveringTo} $city"
        pin.isNotEmpty() -> "${strings.deliveringTo} PIN $pin"
        else -> strings.setAddressHint
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        BazaarRoyalPurple,
                        BazaarDeepPurple,
                        Color(0xFF9E6FE0)
                    )
                )
            )
            .clickable(onClick = onClick)
            .testTag("shop_delivery_location_banner")
    ) {
        // Right side soft lavender skyline wave & mini delivery truck illustration
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(158.dp)
                .height(48.dp)
        ) {
            val w = size.width
            val h = size.height

            // Soft pale lavender hillside curve
            val hillPath = Path().apply {
                moveTo(0f, h)
                cubicTo(w * 0.18f, h * 0.05f, w * 0.55f, h * 0.0f, w, h * 0.12f)
                lineTo(w, h)
                close()
            }
            drawPath(path = hillPath, color = BazaarLavenderTop.copy(alpha = 0.92f))

            // Subtle skyline silhouettes
            drawRect(color = BazaarSkylineSoft.copy(alpha = 0.7f), topLeft = Offset(w * 0.24f, h * 0.30f), size = Size(w * 0.08f, h * 0.70f))
            drawRect(color = BazaarSkylineSoft.copy(alpha = 0.55f), topLeft = Offset(w * 0.34f, h * 0.44f), size = Size(w * 0.07f, h * 0.56f))
            drawRect(color = BazaarSkylineSoft.copy(alpha = 0.72f), topLeft = Offset(w * 0.45f, h * 0.22f), size = Size(w * 0.09f, h * 0.78f))
            drawRect(color = BazaarSkylineSoft.copy(alpha = 0.55f), topLeft = Offset(w * 0.75f, h * 0.26f), size = Size(w * 0.09f, h * 0.74f))
            drawRect(color = BazaarSkylineSoft.copy(alpha = 0.65f), topLeft = Offset(w * 0.86f, h * 0.38f), size = Size(w * 0.08f, h * 0.62f))

            // Cute yellow delivery truck
            val tx = w * 0.44f
            val ty = h * 0.26f
            // Cargo box
            drawRoundRect(
                color = BazaarTruckYellow,
                topLeft = Offset(tx, ty),
                size = Size(30.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // Cab
            drawRoundRect(
                color = BazaarTruckCab,
                topLeft = Offset(tx + 28.dp.toPx(), ty + 5.dp.toPx()),
                size = Size(13.dp.toPx(), 13.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // Windshield
            drawRoundRect(
                color = Color(0xFFD6F1FF),
                topLeft = Offset(tx + 33.dp.toPx(), ty + 7.5.dp.toPx()),
                size = Size(6.dp.toPx(), 5.5.dp.toPx()),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            // Wheels
            drawCircle(color = Color(0xFF231F20), radius = 4.dp.toPx(), center = Offset(tx + 9.dp.toPx(), ty + 19.dp.toPx()))
            drawCircle(color = Color.LightGray, radius = 1.6.dp.toPx(), center = Offset(tx + 9.dp.toPx(), ty + 19.dp.toPx()))
            drawCircle(color = Color(0xFF231F20), radius = 4.dp.toPx(), center = Offset(tx + 33.dp.toPx(), ty + 19.dp.toPx()))
            drawCircle(color = Color.LightGray, radius = 1.6.dp.toPx(), center = Offset(tx + 33.dp.toPx(), ty + 19.dp.toPx()))
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp, end = 128.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = locationText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Change delivery address",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ShopLiveOfferBanner(
    settings: MarketplaceSettings,
    maxPercent: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!settings.hasAnyActiveOffer() || maxPercent <= 0) return
    val strings = LocalAppStrings.current
    val modeLabel = if (settings.offerApplyMode.equals("EXTRA", ignoreCase = true)) {
        "Extra Off"
    } else {
        strings.liveOfferLabel
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clickable(onClick = onClick)
            .testTag("shop_live_offer_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(BazaarMagenta, BazaarRoyalPurple)
                    )
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.22f),
                    shape = CircleShape,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = BazaarGoldStar,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = settings.effectiveOfferTitle(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$modeLabel · ${settings.effectiveOfferBadge()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1
                    )
                }
            }
            Surface(
                color = BazaarGoldStar,
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = String.format(Locale.US, strings.upToOffFormat, maxPercent),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF2B1200),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun ShopFeaturedMoodStrip(
    moods: List<ShopFeaturedMood>,
    selectedMoodId: String,
    onSelectMood: (ShopFeaturedMood) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(moods, key = { it.id }) { mood ->
            val selected = selectedMoodId == mood.id
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .clickable { onSelectMood(mood) }
                    .testTag("shop_mood_${mood.id}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) BazaarMagenta else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = if (selected) 3.dp else 0.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = mood.imageRes),
                                contentDescription = mood.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = mood.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 12.sp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) BazaarMagenta else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (selected) {
                    Surface(
                        color = BazaarRoyalPurple,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopQuickCategoryRow(
    tiles: List<ShopCategoryTile>,
    selectedCategory: String?,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tiles, key = { it.category }) { tile ->
            val selected = (selectedCategory ?: "All").equals(tile.category, ignoreCase = true)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onSelectCategory(tile.category) }
                    .testTag("shop_quick_cat_${tile.category.lowercase()}")
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) BazaarRoyalPurple else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = if (selected) 3.dp else 1.dp,
                    modifier = Modifier.size(62.dp)
                ) {
                    Image(
                        painter = painterResource(id = tile.imageRes),
                        contentDescription = tile.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(RoundedCornerShape(11.dp))
                    )
                }
                Text(
                    text = tile.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) BazaarRoyalPurple else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ShopMarketplaceProductCard(
    product: Product,
    marketplaceSettings: MarketplaceSettings,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onQuickZoom: () -> Unit,
    onQuickShare: () -> Unit,
    onQuickAdd: () -> Unit,
    onQuickOrder: () -> Unit
) {
    val strings = LocalAppStrings.current
    val resolved = product.resolveOfferPricing(marketplaceSettings)
    val isAdminOffer = resolved.adminOfferPercent > 0
    val isBestSeller = !isAdminOffer && (product.rating >= 4.7 || resolved.discountPercent >= 25)
    val codPrice = resolved.effectivePrice + marketplaceSettings.codExtraFee
    val showUpiPill = marketplaceSettings.onlinePaymentEnabled
    val promoTagText = when {
        isAdminOffer -> "${marketplaceSettings.effectiveOfferBadge()} · ${resolved.discountPercent}% ${strings.offSuffix}"
        resolved.discountPercent >= 20 -> "${strings.topDeal} · ${resolved.discountPercent}% ${strings.offSuffix}"
        !product.deliveryInfo.isNullOrBlank() -> product.deliveryInfo.take(20)
        else -> strings.easyReturn
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isAdminOffer) 1.3.dp else 1.dp,
            color = if (isAdminOffer) BazaarMagenta.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}")
    ) {
        Column {
            // Tall Product Photo Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            ) {
                ProductArtwork(
                    imageKey = product.imageKey,
                    imageUrl = product.coverImageUrl,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Offer % Badge (Top-Start) — always clearly visible
                if (resolved.discountPercent > 0) {
                    Surface(
                        color = if (isAdminOffer) BazaarMagenta else BazaarDeepPurple,
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (isAdminOffer) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalOffer,
                                    contentDescription = null,
                                    tint = BazaarGoldStar,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = "${resolved.discountPercent}% OFF",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Diagonal "BEST SELLER" ribbon (matching screenshot)
                if (isBestSeller) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 24.dp, y = 14.dp)
                            .rotate(42f)
                            .background(BazaarDeepPurple)
                            .padding(horizontal = 24.dp, vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = BazaarGoldStar,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = strings.bestSeller,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.4.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Floating Wishlist Heart Button (48dp touch target)
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(y = (-24).dp)
                        .testTag("quick_wishlist_${product.id}")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = CircleShape,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                                tint = if (isWishlisted) BazaarMagenta else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom-start Quick Share circle button
                IconButton(
                    onClick = onQuickShare,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .testTag("quick_share_${product.id}")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = CircleShape,
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share ${product.title} on WhatsApp or other apps",
                                tint = BazaarRoyalPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Bottom-end Zoom indicator pill
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                        .clickable(onClick = onQuickZoom)
                        .testTag("quick_zoom_${product.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom ${product.title}",
                            tint = BazaarRoyalPurple,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (product.allPhotos.size > 1) "${product.allPhotos.size} ${strings.sidesLabel}" else strings.zoomLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (product.stock <= 0L) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = strings.soldOut,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Product Meta & Price Stack (matching screenshot)
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Price + MRP + % off + soft mint UPI pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = formatCurrency(resolved.effectivePrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        val mrp = resolved.mrpPrice
                        if (mrp != null && mrp > resolved.effectivePrice) {
                            Text(
                                text = formatCurrency(mrp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDecoration = TextDecoration.LineThrough,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (resolved.discountPercent > 0) {
                            Text(
                                text = "${resolved.discountPercent}% ${strings.offSuffix}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = BazaarRatingGreen,
                                maxLines = 1
                            )
                        }
                    }

                    if (showUpiPill) {
                        Surface(
                            color = BazaarUpiMintBg,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "UPI",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = BazaarOnUpiMint,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }

                // Real COD Line from Admin settings
                Text(
                    text = if (marketplaceSettings.codEnabled) {
                        "${formatCurrency(codPrice)} ${strings.withCod}"
                    } else {
                        strings.onlineOnly
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Benefit Pill (magenta highlight for active admin offers or top deals)
                val highlightDeal = isAdminOffer || resolved.discountPercent >= 15
                Surface(
                    color = if (highlightDeal) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = if (isAdminOffer) Icons.Rounded.LocalOffer else if (highlightDeal) Icons.Rounded.Verified else Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = if (highlightDeal) BazaarMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = promoTagText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (highlightDeal) BazaarMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Solid Green Rating Pill + Review Count + Quick Cart Trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            color = BazaarRatingGreen,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", product.rating),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Text(
                            text = "(${product.reviewCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onQuickAdd,
                            enabled = product.stock > 0L,
                            modifier = Modifier.testTag("quick_add_${product.id}")
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddShoppingCart,
                                        contentDescription = "Add ${product.title} to cart",
                                        tint = BazaarRoyalPurple,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopWishlistSheet(
    wishlistedProducts: List<Product>,
    onSelectProduct: (Product) -> Unit,
    onRemoveFromWishlist: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = BazaarMagenta)
                    Text(
                        text = "${strings.wishlistTitle} (${wishlistedProducts.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (wishlistedProducts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = BazaarMagenta,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = strings.wishlistEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.wishlistEmptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(wishlistedProducts, key = { it.id }) { product ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onSelectProduct(product)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProductArtwork(
                                    imageKey = product.imageKey,
                                    imageUrl = product.coverImageUrl,
                                    contentDescription = product.title,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatCurrency(product.price),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarRoyalPurple
                                    )
                                }
                                IconButton(
                                    onClick = { onAddToCart(product) },
                                    enabled = product.stock > 0L
                                ) {
                                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = "Add to cart", tint = BazaarRoyalPurple)
                                }
                                IconButton(onClick = { onRemoveFromWishlist(product) }) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = "Remove", tint = BazaarMagenta)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopFilterSortSheet(
    selectedSort: ShopSortOption,
    selectedCategory: String?,
    inStockOnly: Boolean,
    onSelectSort: (ShopSortOption) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleInStockOnly: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categories = listOf("All") + ProductCategory.entries.map { it.displayName }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                Text(strings.filterTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onReset, modifier = Modifier.height(48.dp)) {
                    Text(strings.resetAll)
                }
            }

            Text("Sort By", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ShopSortOption.entries) { option ->
                    val selected = selectedSort == option
                    val sortText = when (option) {
                        ShopSortOption.FEATURED -> strings.sortFeatured
                        ShopSortOption.TOP_SAVINGS -> strings.sortBestDeals
                        ShopSortOption.PRICE_LOW -> strings.sortPriceLow
                        ShopSortOption.PRICE_HIGH -> strings.sortPriceHigh
                        ShopSortOption.TOP_RATED -> strings.sortTopRated
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSort(option) },
                        label = { Text(sortText) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BazaarRoyalPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    val selected = (selectedCategory ?: "All").equals(category, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BazaarMagenta,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.inStockOnly, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Hide sold out items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = inStockOnly,
                    onCheckedChange = onToggleInStockOnly,
                    modifier = Modifier.testTag("shop_in_stock_switch")
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(strings.applyFilters)
            }
        }
    }
}
