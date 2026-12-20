package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.ProductCondition
import com.example.data.model.ProductImageKey
import com.example.data.model.ProductPhoto
import com.example.data.model.QUICK_SIZE_PRESETS
import com.example.ui.components.ProductArtwork
import com.example.ui.components.SellerAvatar
import com.example.ui.components.encodePickedImageToDataUri
import kotlinx.coroutines.launch

private val ANGLE_LABELS = listOf("Front", "Back", "Left", "Right", "Detail")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductEditorBottomSheet(
    initialProduct: Product?,
    defaultStoreName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        headline: String?,
        brand: String?,
        unitOrSize: String?,
        availableSizes: List<String>,
        condition: String?,
        highlights: String?,
        additionalDetails: String?,
        deliveryInfo: String?,
        description: String,
        category: ProductCategory,
        price: Double,
        originalPrice: Double?,
        stock: Long,
        imageKey: ProductImageKey,
        imageUrl: String?,
        galleryImages: List<ProductPhoto>,
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialProduct?.title ?: "") }
    var headline by remember { mutableStateOf(initialProduct?.headline ?: "") }
    var brand by remember { mutableStateOf(initialProduct?.brand ?: "") }
    var unitOrSize by remember { mutableStateOf(initialProduct?.unitOrSize ?: "") }
    var availableSizes by remember { mutableStateOf(initialProduct?.availableSizes ?: emptyList()) }
    var customSizeInput by remember { mutableStateOf("") }
    var condition by remember {
        mutableStateOf(ProductCondition.fromRaw(initialProduct?.condition))
    }
    var highlights by remember { mutableStateOf(initialProduct?.highlights ?: "") }
    var additionalDetails by remember { mutableStateOf(initialProduct?.additionalDetails ?: "") }
    var deliveryInfo by remember { mutableStateOf(initialProduct?.deliveryInfo ?: "Ships within 24 hrs · Free Delivery") }
    var description by remember { mutableStateOf(initialProduct?.description ?: "") }
    var category by remember {
        mutableStateOf(ProductCategory.fromRaw(initialProduct?.category))
    }
    var priceText by remember { mutableStateOf(initialProduct?.price?.toString() ?: "") }
    var originalPriceText by remember { mutableStateOf(initialProduct?.originalPrice?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initialProduct?.stock?.toString() ?: "10") }
    var imageKey by remember {
        mutableStateOf(ProductImageKey.fromRaw(initialProduct?.imageKey))
    }

    // Populate initial multi-angle slots from existing product
    val initialSlotMap = remember(initialProduct) {
        val map = mutableMapOf<String, String>()
        initialProduct?.allPhotos?.forEachIndexed { idx, photo ->
            val key = if (photo.label in ANGLE_LABELS) photo.label else ANGLE_LABELS.getOrNull(idx) ?: "Detail"
            if (photo.url.isNotBlank()) map[key] = photo.url
        }
        map.toMap()
    }

    var anglePhotos by remember { mutableStateOf(initialSlotMap) }
    var activeAngleIndex by remember { mutableIntStateOf(0) }
    var pendingTargetAngle by remember { mutableStateOf("Front") }
    var webImageUrl by remember {
        val raw = initialProduct?.imageUrl.orEmpty()
        mutableStateOf(if (raw.startsWith("data:image/") || initialSlotMap.isNotEmpty()) "" else raw)
    }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(initialProduct?.active ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val builtGallery = ANGLE_LABELS.mapNotNull { label ->
        anglePhotos[label]?.takeIf { it.isNotBlank() }?.let { url -> ProductPhoto(label = label, url = url) }
    }
    val currentPreviewAngle = ANGLE_LABELS[activeAngleIndex]
    val previewImageUrl = anglePhotos[currentPreviewAngle]
        ?: builtGallery.firstOrNull()?.url
        ?: webImageUrl.takeIf { it.isNotBlank() }

    val singleAnglePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                errorMsg = null
                val encoded = encodePickedImageToDataUri(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 380,
                    maxChars = 65_000
                )
                isProcessingPhoto = false
                encoded.onSuccess { dataUri ->
                    anglePhotos = anglePhotos.toMutableMap().apply {
                        put(pendingTargetAngle, dataUri)
                    }
                    activeAngleIndex = ANGLE_LABELS.indexOf(pendingTargetAngle).coerceAtLeast(0)
                    imageKey = ProductImageKey.URL
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Unable to process selected photo."
                }
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isProcessingPhoto = true
                errorMsg = null
                val updated = anglePhotos.toMutableMap()
                val emptySlots = ANGLE_LABELS.filter { updated[it].isNullOrBlank() }
                uris.forEachIndexed { idx, uri ->
                    val slotLabel = emptySlots.getOrNull(idx) ?: ANGLE_LABELS.getOrNull(idx) ?: return@forEachIndexed
                    encodePickedImageToDataUri(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 380,
                        maxChars = 65_000
                    ).onSuccess { dataUri ->
                        updated[slotLabel] = dataUri
                    }
                }
                isProcessingPhoto = false
                anglePhotos = updated
                val firstPopulated = ANGLE_LABELS.indexOfFirst { !updated[it].isNullOrBlank() }
                if (firstPopulated >= 0) activeAngleIndex = firstPopulated
                imageKey = ProductImageKey.URL
            }
        }
    }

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
            Text(
                text = if (initialProduct == null) "Add Product · $defaultStoreName" else "Edit Product Details",
                style = MaterialTheme.typography.headlineSmall
            )

            // 1. Multi-Angle Product Photos (Front, Back, Left, Right, Detail)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Product Photos (${builtGallery.size}/5 Sides)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Add Front, Back, Left, Right & Detail photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                ProductArtwork(
                    imageKey = imageKey.key,
                    imageUrl = previewImageUrl,
                    contentDescription = "Product $currentPreviewAngle view preview",
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (anglePhotos[currentPreviewAngle] != null) "$currentPreviewAngle View" else "Preview ($currentPreviewAngle)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (isProcessingPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // Angle Slots Carousel (Front, Back, Left, Right, Detail)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(ANGLE_LABELS) { index, angleLabel ->
                    val slotUrl = anglePhotos[angleLabel]
                    val isSelected = activeAngleIndex == index
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (slotUrl != null) {
                                MaterialTheme.colorScheme.surfaceContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        modifier = Modifier
                            .width(96.dp)
                            .clickable {
                                activeAngleIndex = index
                                pendingTargetAngle = angleLabel
                                singleAnglePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("pick_angle_${angleLabel.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(68.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slotUrl != null) {
                                    ProductArtwork(
                                        imageKey = ProductImageKey.URL.key,
                                        imageUrl = slotUrl,
                                        contentDescription = "$angleLabel photo",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = {
                                            anglePhotos = anglePhotos.toMutableMap().apply { remove(angleLabel) }
                                        },
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove $angleLabel photo",
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = "Add $angleLabel photo",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Text(
                                text = angleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (slotUrl != null) FontWeight.Bold else FontWeight.Medium,
                                color = if (slotUrl != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = {
                    multiPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isProcessingPhoto && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_multiple_photos_button")
            ) {
                Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select Multiple Side Photos at Once")
            }

            if (builtGallery.isEmpty()) {
                Text(
                    text = "Or pick a category preset / paste web image URL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ProductImageKey.entries) { key ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(key.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = webImageUrl,
                    onValueChange = { webImageUrl = it },
                    label = { Text("Image Web URL (Optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Basic Product Info
            Text("Product Details", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorMsg = null },
                label = { Text("Product Title *") },
                placeholder = { Text("e.g., Wireless Studio Headphones") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_title_input")
            )

            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it.take(120) },
                label = { Text("Product Headline / Tagline") },
                placeholder = { Text("e.g., Ultra-Light Cushioned Sole · Daily Comfort Wear") },
                singleLine = true,
                supportingText = { Text("Shown right below title (${headline.length}/120)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_headline_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand / Maker") },
                    placeholder = { Text("e.g., Craft Studio") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_brand_input")
                )
                OutlinedTextField(
                    value = unitOrSize,
                    onValueChange = { unitOrSize = it },
                    label = { Text("Pack / Net Qty") },
                    placeholder = { Text("e.g., 1 Pair, 500g") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_unit_input")
                )
            }

            // Selectable Size Options (IND/5, IND/6, Free Size, or Custom)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Select Size Options (IND/5, IND/6, Free Size…)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap quick presets or type any custom size (use slash like IND/6, IND/5, Free Size).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customSizeInput,
                            onValueChange = { customSizeInput = it.take(48) },
                            label = { Text("Type Custom Size") },
                            placeholder = { Text("e.g., IND/6, IND/5, Free Size") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_custom_size_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                val parsed = customSizeInput
                                    .split(",")
                                    .map { it.trim().take(24) }
                                    .filter { it.isNotEmpty() }
                                if (parsed.isNotEmpty()) {
                                    val updated = availableSizes.toMutableList()
                                    parsed.forEach { size ->
                                        if (updated.none { it.equals(size, ignoreCase = true) } && updated.size < 24) {
                                            updated.add(size)
                                        }
                                    }
                                    availableSizes = updated
                                    customSizeInput = ""
                                }
                            },
                            enabled = customSizeInput.isNotBlank(),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("product_add_size_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add size", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    Text(
                        text = "Quick Add Presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QUICK_SIZE_PRESETS.forEach { preset ->
                            val isSelected = availableSizes.any { it.equals(preset, ignoreCase = true) }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    availableSizes = if (isSelected) {
                                        availableSizes.filterNot { it.equals(preset, ignoreCase = true) }
                                    } else if (availableSizes.size < 24) {
                                        availableSizes + preset
                                    } else {
                                        availableSizes
                                    }
                                },
                                label = { Text(preset) },
                                modifier = Modifier.height(40.dp)
                            )
                        }
                    }

                    if (availableSizes.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Shoppers Will Choose From (${availableSizes.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableSizes.forEach { size ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        availableSizes = availableSizes.filterNot { it == size }
                                    },
                                    label = { Text(size, fontWeight = FontWeight.SemiBold) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove size $size",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }

            Text("Condition", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductCondition.entries) { cond ->
                    FilterChip(
                        selected = condition == cond,
                        onClick = { condition = cond },
                        label = { Text(cond.displayName) }
                    )
                }
            }

            // 3. Pricing & Stock
            Text("Price & Stock", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; errorMsg = null },
                    label = { Text("Selling Price (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input")
                )
                OutlinedTextField(
                    value = originalPriceText,
                    onValueChange = { originalPriceText = it; errorMsg = null },
                    label = { Text("MRP (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it; errorMsg = null },
                    label = { Text("Stock *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            val parsedPrice = priceText.toDoubleOrNull()
            val parsedMrp = originalPriceText.toDoubleOrNull()
            if (parsedPrice != null && parsedMrp != null && parsedMrp > parsedPrice && parsedPrice > 0) {
                val pct = (((parsedMrp - parsedPrice) / parsedMrp) * 100).toInt().coerceIn(1, 95)
                Text(
                    text = "Discount preview: $pct% OFF shown to shoppers",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // 4. Full Description, Highlights & Delivery
            OutlinedTextField(
                value = highlights,
                onValueChange = { highlights = it },
                label = { Text("Key Highlights / Specs (one per line)") },
                placeholder = { Text("100% Genuine Material\n7-Day Easy Return\nIncludes 1-Year Warranty") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_highlights_input")
            )

            OutlinedTextField(
                value = additionalDetails,
                onValueChange = { additionalDetails = it.take(1000) },
                label = { Text("Additional Details (Fit, Material, Care, Warranty…)") },
                placeholder = { Text("Sole Material: EVA\nWash Care: Wipe clean with dry cloth\nCountry of Origin: India") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_additional_details_input")
            )

            OutlinedTextField(
                value = deliveryInfo,
                onValueChange = { deliveryInfo = it },
                label = { Text("Delivery / Dispatch Info") },
                placeholder = { Text("e.g., Ships in 24 hrs · Cash on Delivery available") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_delivery_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorMsg = null },
                label = { Text("Full Product Description *") },
                placeholder = { Text("Describe features, material, usage, dimensions, and box contents...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_description_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Publish immediately on storefront", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = active, onCheckedChange = { active = it })
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    val orig = originalPriceText.takeIf { it.isNotBlank() }?.toDoubleOrNull()
                    val stock = stockText.toLongOrNull()
                    val primaryPhotoUrl = builtGallery.firstOrNull()?.url ?: webImageUrl.takeIf { it.isNotBlank() }
                    when {
                        title.trim().length < 2 -> errorMsg = "Title must be at least 2 characters."
                        description.trim().length < 5 -> errorMsg = "Full description must be at least 5 characters."
                        price == null || price <= 0.0 -> errorMsg = "Enter a valid selling price."
                        originalPriceText.isNotBlank() && (orig == null || orig <= 0.0) -> errorMsg = "Enter a valid MRP."
                        stock == null || stock < 0L -> errorMsg = "Enter a valid stock count."
                        else -> onSave(
                            title,
                            headline.takeIf { it.isNotBlank() },
                            brand.takeIf { it.isNotBlank() },
                            unitOrSize.takeIf { it.isNotBlank() },
                            availableSizes,
                            condition.displayName,
                            highlights.takeIf { it.isNotBlank() },
                            additionalDetails.takeIf { it.isNotBlank() },
                            deliveryInfo.takeIf { it.isNotBlank() },
                            description,
                            category,
                            price,
                            orig,
                            stock,
                            imageKey,
                            primaryPhotoUrl,
                            builtGallery,
                            active
                        )
                    }
                },
                enabled = !isBusy && !isProcessingPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(if (initialProduct == null) "Publish Product" else "Save Changes")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerProfileEditorSheet(
    initialStoreName: String,
    initialBio: String,
    initialPhotoUrl: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (storeName: String, bio: String, sellerPhotoUrl: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var storeName by remember { mutableStateOf(initialStoreName) }
    var bio by remember { mutableStateOf(initialBio) }
    var photoUrl by remember { mutableStateOf(initialPhotoUrl) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val sellerPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                errorMsg = null
                val encoded = encodePickedImageToDataUri(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 280,
                    maxChars = 90_000
                )
                isProcessingPhoto = false
                encoded.onSuccess { dataUri ->
                    photoUrl = dataUri
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Could not process selected photo."
                }
            }
        }
    }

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
            Text("Edit Seller Photo & Store Profile", style = MaterialTheme.typography.headlineSmall)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SellerAvatar(
                        photoUrl = photoUrl,
                        contentDescription = "Seller store photo",
                        modifier = Modifier.size(76.dp)
                    )
                    if (isProcessingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            sellerPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingPhoto && !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_seller_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (photoUrl.isNullOrBlank()) "Add My Photo" else "Change My Photo")
                    }
                    if (!photoUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { photoUrl = null },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Remove Custom Photo")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it; errorMsg = null },
                label = { Text("Store / Seller Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_store_name_input")
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("About Your Store (Optional)") },
                placeholder = { Text("Tell shoppers what you specialize in...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (storeName.trim().length < 2) {
                        errorMsg = "Store name must be at least 2 characters."
                    } else {
                        onSave(storeName.trim(), bio.trim(), photoUrl)
                    }
                },
                enabled = !isBusy && !isProcessingPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_seller_profile_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Save Store Profile")
                }
            }
        }
    }
}
