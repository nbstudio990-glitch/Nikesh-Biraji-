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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.ProductImageKey
import com.example.data.model.ProductReview
import com.example.ui.components.FullScreenPhotoUrlsZoomDialog
import com.example.ui.components.ProductArtwork
import com.example.ui.components.encodeBitmapToDataUri
import com.example.ui.components.encodePickedImageToDataUri
import com.example.ui.components.shareReviewWithPhotos
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrderReviewBottomSheet(
    order: Order,
    existingReviews: List<ProductReview>,
    buyerDisplayName: String,
    initialRating: Int = 5,
    isBusy: Boolean,
    onSubmitReview: (
        productId: String,
        productTitle: String,
        rating: Int,
        comment: String,
        photos: List<String>,
        shareAfterSave: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val orderItems = remember(order.id, order.items) { order.items.ifEmpty { emptyList() } }
    var selectedItemIdx by remember(order.id) { mutableIntStateOf(0) }
    val activeItem = orderItems.getOrNull(selectedItemIdx) ?: orderItems.firstOrNull()
    val activeProductId = activeItem?.productId?.ifBlank { "item_$selectedItemIdx" } ?: "order_${order.id}"
    val activeProductTitle = activeItem?.title?.ifBlank { "NB Shop Order" } ?: "NB Shop Order"

    val existingForItem = remember(existingReviews, activeProductId) {
        existingReviews.firstOrNull { it.productId == activeProductId } ?: existingReviews.firstOrNull()
    }

    var rating by remember(activeProductId, existingForItem) {
        mutableIntStateOf((existingForItem?.rating ?: initialRating).coerceIn(1, 5))
    }
    var comment by remember(activeProductId, existingForItem) {
        mutableStateOf(existingForItem?.comment ?: "")
    }
    var photos by remember(activeProductId, existingForItem) {
        mutableStateOf(existingForItem?.photos ?: emptyList())
    }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var previewPhotoIdx by remember { mutableStateOf<Int?>(null) }

    val quickComments = remember {
        listOf(
            "Product quality is superb & original!",
            "Safe packaging, arrived in perfect condition.",
            "Looks exact same as photo, value for money.",
            "Fast delivery from NB Shop, 5 stars!"
        )
    }

    val galleryMultiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isProcessingPhoto = true
                errorMsg = null
                val updated = photos.toMutableList()
                for (uri in uris) {
                    if (updated.size >= 4) break
                    encodePickedImageToDataUri(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 420,
                        maxChars = 85_000
                    ).onSuccess { dataUri ->
                        updated.add(dataUri)
                    }.onFailure { err ->
                        errorMsg = err.localizedMessage ?: "Could not process selected photo."
                    }
                }
                photos = updated.take(4)
                isProcessingPhoto = false
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                isProcessingPhoto = true
                errorMsg = null
                encodeBitmapToDataUri(
                    bitmap = bitmap,
                    maxDimensionPx = 420,
                    maxChars = 85_000
                ).onSuccess { dataUri ->
                    photos = (photos + dataUri).take(4)
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Could not process captured camera photo."
                }
                isProcessingPhoto = false
            }
        }
    }

    val ratingLabel = when (rating) {
        1 -> "1★ Needs Improvement"
        2 -> "2★ Fair"
        3 -> "3★ Good"
        4 -> "4★ Very Good"
        else -> "5★ Excellent!"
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
                .imePadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingForItem == null) "Rate & Review Order" else "Update Your 5★ Review",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$activeProductTitle · ${order.effectiveBillNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (orderItems.size > 1) {
                Text("Select Product to Review", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(orderItems) { idx, item ->
                        FilterChip(
                            selected = selectedItemIdx == idx,
                            onClick = { selectedItemIdx = idx },
                            label = {
                                Text(
                                    text = item.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            // Interactive 5-Star Picker
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tap Stars to Rate",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (1..5).forEach { star ->
                            IconButton(
                                onClick = { rating = star },
                                modifier = Modifier.testTag("review_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star star rating",
                                    tint = if (star <= rating) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = ratingLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Quick Review Chips
            Text("Quick Review Tags", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickComments) { chip ->
                    FilterChip(
                        selected = comment == chip,
                        onClick = {
                            comment = chip
                            errorMsg = null
                        },
                        label = { Text(chip, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it; errorMsg = null },
                label = { Text("How did the product arrive? *") },
                placeholder = { Text("Write about packaging, build quality, delivery experience…") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_comment_input")
            )

            // Upload Received Product Photos (Up to 4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Product Photos (${photos.size}/4)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (isProcessingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
                Text(
                    text = "Add real photos of the delivered item to share with friends & shoppers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            galleryMultiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingPhoto && !isBusy && photos.size < 4,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_pick_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { cameraPreviewLauncher.launch(null) },
                        enabled = !isProcessingPhoto && !isBusy && photos.size < 4,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_take_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera", maxLines = 1)
                    }
                }

                if (photos.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        itemsIndexed(photos) { idx, photoUrl ->
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { previewPhotoIdx = idx }
                            ) {
                                ProductArtwork(
                                    imageKey = ProductImageKey.URL.key,
                                    imageUrl = photoUrl,
                                    contentDescription = "Received product photo ${idx + 1}",
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = {
                                        photos = photos.toMutableList().apply { removeAt(idx) }
                                    },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                        shape = CircleShape,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove photo ${idx + 1}",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmed = comment.trim()
                    if (trimmed.length < 2) {
                        errorMsg = "Please write a short review (at least 2 characters)."
                    } else {
                        onSubmitReview(activeProductId, activeProductTitle, rating, trimmed, photos, false)
                    }
                },
                enabled = !isBusy && !isProcessingPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_review_button")
            ) {
                Text(if (isBusy) "Publishing…" else "Publish ${rating}★ Review")
            }

            FilledTonalButton(
                onClick = {
                    val trimmed = comment.trim()
                    if (trimmed.length < 2) {
                        errorMsg = "Please write a short review before sharing."
                    } else {
                        val starsText = "★".repeat(rating) + "☆".repeat((5 - rating).coerceAtLeast(0))
                        val shareBody = buildString {
                            appendLine("NB Shop Order Review · $activeProductTitle")
                            appendLine("$starsText ($rating/5) by $buyerDisplayName")
                            appendLine("\"$trimmed\"")
                            append("Order Bill: ${order.effectiveBillNumber} · NB Shop")
                        }
                        onSubmitReview(activeProductId, activeProductTitle, rating, trimmed, photos, true)
                        scope.launch {
                            shareReviewWithPhotos(
                                context = context,
                                subject = "NB Shop Review: $activeProductTitle",
                                shareText = shareBody,
                                photoDataUris = photos
                            )
                        }
                    }
                },
                enabled = !isBusy && !isProcessingPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_and_share_review_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (photos.isNotEmpty()) "Publish & Share Photos" else "Publish & Share Review")
            }
        }
    }

    previewPhotoIdx?.let { page ->
        FullScreenPhotoUrlsZoomDialog(
            title = "$activeProductTitle · Your Photos",
            photoUrls = photos,
            initialPage = page,
            onDismiss = { previewPhotoIdx = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CancelOrderReasonSheet(
    order: Order,
    isBusy: Boolean,
    onConfirmCancel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetReasons = remember {
        listOf(
            "Ordered by mistake",
            "Wrong item or size selected",
            "Delivery taking too long",
            "Found better price elsewhere",
            "Need to change delivery address"
        )
    }
    var selectedPreset by remember { mutableStateOf("") }
    var detailsInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val daysLeft = remember(order.id, order.createdAt) { order.cancelDaysRemaining() }
    val withinSevenDays = remember(order.id, order.createdAt) { order.isWithinSevenDayCancelWindow() }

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
                .imePadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Cancel Order ${order.effectiveBillNumber}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                color = if (withinSevenDays) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (withinSevenDays) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (withinSevenDays) {
                            "7-Day Cancel Policy: $daysLeft day${if (daysLeft == 1) "" else "s"} left (before shipping)."
                        } else {
                            "7-Day cancel window has expired for this order."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (withinSevenDays) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Text(
                text = "Orders can only be cancelled within 7 days and before they are shipped. Your reason is shared with NB Admin & ${com.example.data.model.sanitizeStoreName(order.sellerName)}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Select a reason", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presetReasons) { reason ->
                    FilterChip(
                        selected = selectedPreset == reason,
                        onClick = {
                            selectedPreset = reason
                            if (detailsInput.isBlank() || detailsInput in presetReasons) {
                                detailsInput = reason
                            }
                            validationError = null
                        },
                        label = { Text(reason) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = detailsInput,
                onValueChange = { detailsInput = it; validationError = null },
                label = { Text("Cancellation Reason") },
                placeholder = { Text("Explain why you are cancelling this order…") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cancel_reason_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmed = detailsInput.trim()
                    when {
                        !withinSevenDays -> validationError = "Cancel window closed after 7 days."
                        trimmed.length < 3 -> validationError = "Please provide a reason (at least 3 characters)."
                        else -> onConfirmCancel(trimmed)
                    }
                },
                enabled = !isBusy && withinSevenDays,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_cancel_order_button")
            ) {
                Text(if (isBusy) "Cancelling…" else "Confirm Cancellation")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReturnProductSheet(
    order: Order,
    isBusy: Boolean,
    onSubmitReturn: (reason: String, returnType: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetReasons = remember {
        listOf(
            "Damaged or defective product",
            "Wrong item delivered",
            "Quality not as expected",
            "Size or fit issue",
            "Missing parts or accessories"
        )
    }
    var returnType by remember { mutableStateOf("Refund") }
    var selectedPreset by remember { mutableStateOf("") }
    var detailsInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val daysLeft = remember(order.id, order.deliveredAt, order.updatedAt) { order.returnDaysRemaining() }
    val withinSevenDays = remember(order.id, order.deliveredAt, order.updatedAt) { order.isWithinSevenDayReturnWindow() }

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
                .imePadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "7-Day Return · ${order.effectiveBillNumber}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                color = if (withinSevenDays) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (withinSevenDays) Icons.Rounded.Schedule else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = if (withinSevenDays) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (withinSevenDays) {
                            "7-Day Return Policy: $daysLeft day${if (daysLeft == 1) "" else "s"} left from delivery."
                        } else {
                            "7-Day return window has expired."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (withinSevenDays) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Text(
                text = "Choose Refund or Replacement within 7 days of delivery. You can cancel a pending return request any time before pickup.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Refund", "Replacement").forEachIndexed { idx, option ->
                    SegmentedButton(
                        selected = returnType == option,
                        onClick = { returnType = option },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                    ) {
                        Text(option)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presetReasons) { reason ->
                    FilterChip(
                        selected = selectedPreset == reason,
                        onClick = {
                            selectedPreset = reason
                            if (detailsInput.isBlank() || detailsInput in presetReasons) {
                                detailsInput = reason
                            }
                            validationError = null
                        },
                        label = { Text(reason) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = detailsInput,
                onValueChange = { detailsInput = it; validationError = null },
                label = { Text("Return Reason Details") },
                placeholder = { Text("Describe the issue with the delivered product…") },
                minLines = 3,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("return_reason_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmed = detailsInput.trim()
                    when {
                        !withinSevenDays -> validationError = "Returns are only accepted within 7 days of delivery."
                        trimmed.length < 3 -> validationError = "Please describe your return reason (at least 3 characters)."
                        else -> onSubmitReturn(trimmed, returnType)
                    }
                },
                enabled = !isBusy && withinSevenDays,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_return_request_button")
            ) {
                Text(if (isBusy) "Submitting…" else "Submit $returnType Return Request")
            }
        }
    }
}
