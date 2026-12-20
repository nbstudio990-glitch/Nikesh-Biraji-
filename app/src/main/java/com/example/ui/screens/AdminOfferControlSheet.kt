package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MarketplaceSettings
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.resolveOfferPricing
import com.example.ui.components.ProductArtwork
import com.example.ui.components.formatCurrency
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOfferControlSheet(
    settings: MarketplaceSettings,
    products: List<Product>,
    isBusy: Boolean,
    onSaveOfferSettings: (
        offerEnabled: Boolean,
        offerTitle: String?,
        offerBadgeText: String?,
        offerApplyMode: String,
        globalOfferPercent: Int,
        categoryOffers: Map<String, Long>,
        productOffers: Map<String, Long>,
        onDone: () -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var offerEnabled by remember(settings) { mutableStateOf(settings.offerEnabled) }
    var offerTitleInput by remember(settings) {
        mutableStateOf(settings.offerTitle.orEmpty())
    }
    var offerBadgeInput by remember(settings) {
        mutableStateOf(settings.offerBadgeText.orEmpty())
    }
    var offerApplyMode by remember(settings) {
        mutableStateOf(if (settings.offerApplyMode.equals("EXTRA", ignoreCase = true)) "EXTRA" else "ON_MRP")
    }
    var globalOfferInput by remember(settings) {
        mutableStateOf(settings.globalOfferPercent.coerceIn(0, 80).toString())
    }
    val categoryInputs = remember(settings) {
        mutableStateMapOf<String, String>().apply {
            ProductCategory.entries.forEach { cat ->
                val v = settings.categoryOffers.entries
                    .firstOrNull { it.key.equals(cat.displayName, ignoreCase = true) }
                    ?.value?.toInt()?.coerceIn(0, 80) ?: 0
                put(cat.displayName, if (v > 0) v.toString() else "")
            }
        }
    }
    val productInputs = remember(settings) {
        mutableStateMapOf<String, String>().apply {
            settings.productOffers.forEach { (id, v) ->
                val clamped = v.toInt().coerceIn(0, 80)
                if (clamped > 0) put(id, clamped.toString())
            }
        }
    }
    var productSearchQuery by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedGlobalPct = globalOfferInput.trim().toIntOrNull()?.coerceIn(0, 80) ?: 0
    val previewSettings = remember(
        offerEnabled,
        offerTitleInput,
        offerBadgeInput,
        offerApplyMode,
        parsedGlobalPct,
        categoryInputs.toMap(),
        productInputs.toMap()
    ) {
        MarketplaceSettings(
            offerEnabled = offerEnabled,
            offerTitle = offerTitleInput.trim().ifBlank { null },
            offerBadgeText = offerBadgeInput.trim().ifBlank { null },
            offerApplyMode = offerApplyMode,
            globalOfferPercent = parsedGlobalPct,
            categoryOffers = categoryInputs.entries.mapNotNull { (k, raw) ->
                val pct = raw.trim().toLongOrNull() ?: 0L
                if (pct > 0L) k to pct.coerceIn(0L, 80L) else null
            }.toMap(),
            productOffers = productInputs.entries.mapNotNull { (k, raw) ->
                val pct = raw.trim().toLongOrNull() ?: 0L
                if (pct > 0L) k to pct.coerceIn(0L, 80L) else null
            }.toMap()
        )
    }

    val filteredProducts = remember(products, productSearchQuery) {
        val q = productSearchQuery.trim()
        if (q.isEmpty()) products
        else products.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true) ||
                it.sellerName.contains(q, ignoreCase = true)
        }
    }

    val quickPercents = remember { listOf(0, 5, 10, 15, 20, 30, 50) }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = "Offers and Discounts",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offers & Discounts Control",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Customize live % OFF across NB Shop without changing seller base prices",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Master Live Offer Toggle
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (offerEnabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (offerEnabled) "Live Store Offers: ON" else "Live Store Offers: OFF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (offerEnabled) {
                                "Shoppers see live offer banner, % OFF badge & discounted checkout totals."
                            } else {
                                "Turn ON to launch storewide, category-wise or product-wise discounts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = offerEnabled,
                        onCheckedChange = { offerEnabled = it; validationError = null },
                        modifier = Modifier.testTag("admin_offer_enabled_switch")
                    )
                }
            }

            // Live Banner Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF9C168E), Color(0xFF5A1FB5))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = previewSettings.effectiveOfferTitle(),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sampleBasePrice = 800.0
                        val sampleMrp = 1000.0
                        val sampleFinal = if (!offerEnabled || parsedGlobalPct == 0) {
                            sampleBasePrice
                        } else if (offerApplyMode == "EXTRA") {
                            (sampleBasePrice * (100 - parsedGlobalPct) / 100.0).coerceAtLeast(1.0)
                        } else {
                            (sampleMrp * (100 - parsedGlobalPct) / 100.0).coerceAtLeast(1.0)
                        }
                        val samplePct = if (sampleMrp > sampleFinal) {
                            (((sampleMrp - sampleFinal) / sampleMrp) * 100.0).roundToInt()
                        } else 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Preview: ${formatCurrency(sampleFinal)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = formatCurrency(sampleMrp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                textDecoration = TextDecoration.LineThrough
                            )
                            if (samplePct > 0) {
                                Text(
                                    text = "$samplePct% OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFE082),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Surface(
                        color = Color(0xFFFFD54F),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = previewSettings.effectiveOfferBadge(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF3E2723),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Title & Badge Text
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = offerTitleInput,
                    onValueChange = { offerTitleInput = it.take(60); validationError = null },
                    label = { Text("Offer Title") },
                    placeholder = { Text("Festive Mega Sale") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("admin_offer_title_input")
                )
                OutlinedTextField(
                    value = offerBadgeInput,
                    onValueChange = { offerBadgeInput = it.take(24); validationError = null },
                    label = { Text("Badge") },
                    placeholder = { Text("HOT OFFER") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_offer_badge_input")
                )
            }

            // Offer Calculation Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Offer Calculation Mode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = offerApplyMode == "ON_MRP",
                        onClick = { offerApplyMode = "ON_MRP"; validationError = null },
                        label = { Text("On MRP (%)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("admin_offer_mode_mrp")
                    )
                    FilterChip(
                        selected = offerApplyMode == "EXTRA",
                        onClick = { offerApplyMode = "EXTRA"; validationError = null },
                        label = { Text("Extra Off (%)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("admin_offer_mode_extra")
                    )
                }
                Text(
                    text = if (offerApplyMode == "EXTRA") {
                        "Extra Off applies the % on top of the seller's current selling price."
                    } else {
                        "On MRP applies the % directly against the product's MRP (original price)."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Storewide Global Offer %
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Storewide Offer (%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Default % OFF for all products (0% to 80%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = globalOfferInput,
                            onValueChange = {
                                globalOfferInput = it.filter { ch -> ch.isDigit() }.take(2)
                                validationError = null
                            },
                            suffix = { Text("%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(104.dp)
                                .testTag("admin_global_offer_input")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPercents.forEach { pct ->
                            FilterChip(
                                selected = parsedGlobalPct == pct,
                                onClick = {
                                    globalOfferInput = pct.toString()
                                    validationError = null
                                },
                                label = { Text(if (pct == 0) "0% Off" else "$pct%") }
                            )
                        }
                    }
                }
            }

            // Category-Wise Overrides
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Category-Wise Offer (%)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Leave blank or 0 to use Storewide Offer (%).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ProductCategory.entries.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = categoryInputs[cat.displayName].orEmpty(),
                                onValueChange = { raw ->
                                    val digits = raw.filter { ch -> ch.isDigit() }.take(2)
                                    categoryInputs[cat.displayName] = digits
                                    validationError = null
                                },
                                placeholder = {
                                    Text(if (parsedGlobalPct > 0) "$parsedGlobalPct" else "0")
                                },
                                suffix = { Text("%") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .width(104.dp)
                                    .testTag("admin_cat_offer_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Product-Specific Overrides
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Product-Specific Offer (%) · ${products.size} items",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Override offer % for individual products. Blank or 0 inherits Category/Store offer.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (products.isNotEmpty()) {
                        OutlinedTextField(
                            value = productSearchQuery,
                            onValueChange = { productSearchQuery = it },
                            placeholder = { Text("Search product to set custom %…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (productSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { productSearchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear product search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (filteredProducts.isEmpty()) {
                        Text(
                            text = if (products.isEmpty()) "No products in catalog yet." else "No matching products.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filteredProducts.take(40).forEachIndexed { idx, product ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            val resolved = product.resolveOfferPricing(previewSettings)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProductArtwork(
                                    imageKey = product.imageKey,
                                    imageUrl = product.coverImageUrl,
                                    contentDescription = product.title,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append("${product.category} · ${formatCurrency(product.price)}")
                                            if (resolved.adminOfferPercent > 0) {
                                                append(" → ${formatCurrency(resolved.effectivePrice)} (${resolved.discountPercent}% OFF)")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (resolved.adminOfferPercent > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedTextField(
                                    value = productInputs[product.id].orEmpty(),
                                    onValueChange = { raw ->
                                        val digits = raw.filter { ch -> ch.isDigit() }.take(2)
                                        if (digits.isEmpty()) productInputs.remove(product.id)
                                        else productInputs[product.id] = digits
                                        validationError = null
                                    },
                                    placeholder = { Text("Auto") },
                                    suffix = { Text("%") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .testTag("admin_prod_offer_${product.id}")
                                )
                            }
                        }
                        if (filteredProducts.size > 40) {
                            Text(
                                text = "Showing first 40 of ${filteredProducts.size}. Use search to find more products.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val globalPct = globalOfferInput.trim().ifBlank { "0" }.toIntOrNull()
                    val badCat = categoryInputs.entries.firstOrNull { (_, raw) ->
                        val v = raw.trim().ifBlank { "0" }.toIntOrNull()
                        v == null || v !in 0..80
                    }
                    val badProd = productInputs.entries.firstOrNull { (_, raw) ->
                        val v = raw.trim().ifBlank { "0" }.toIntOrNull()
                        v == null || v !in 0..80
                    }
                    when {
                        globalPct == null || globalPct !in 0..80 ->
                            validationError = "Storewide offer must be between 0% and 80%."
                        badCat != null ->
                            validationError = "Offer for ${badCat.key} must be between 0% and 80%."
                        badProd != null ->
                            validationError = "Product offer override must be between 0% and 80%."
                        else -> {
                            validationError = null
                            val cleanCats = categoryInputs.entries
                                .mapNotNull { (k, raw) ->
                                    val v = raw.trim().toLongOrNull() ?: 0L
                                    if (v > 0L) k to v.coerceIn(0L, 80L) else null
                                }.toMap()
                            val cleanProds = productInputs.entries
                                .mapNotNull { (k, raw) ->
                                    val v = raw.trim().toLongOrNull() ?: 0L
                                    if (v > 0L) k to v.coerceIn(0L, 80L) else null
                                }.toMap()
                            onSaveOfferSettings(
                                offerEnabled,
                                offerTitleInput.trim().ifBlank { null },
                                offerBadgeInput.trim().ifBlank { null },
                                offerApplyMode,
                                globalPct,
                                cleanCats,
                                cleanProds
                            ) {
                                onDismiss()
                            }
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_offer_settings_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Offer Controls")
            }
        }
    }
}
