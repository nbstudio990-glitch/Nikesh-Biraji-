package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class PickedMapLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val addressLine: String = "",
    val landmark: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = ""
)

private val mapHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
}

private const val OSM_USER_AGENT = "NBShop-Android/1.0"

fun openLocationInGoogleMaps(
    context: Context,
    latitude: Double?,
    longitude: Double?,
    addressQuery: String
) {
    val webUrl = if (latitude != null && longitude != null) {
        "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
    } else {
        val encoded = URLEncoder.encode(addressQuery.ifBlank { "India" }, "UTF-8")
        "https://www.google.com/maps/search/?api=1&query=$encoded"
    }
    val geoUri = if (latitude != null && longitude != null) {
        val label = Uri.encode(addressQuery.ifBlank { "Delivery Location" })
        Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($label)")
    } else {
        Uri.parse("geo:0,0?q=${Uri.encode(addressQuery.ifBlank { "India" })}")
    }
    try {
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
        context.startActivity(mapIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
        } catch (_: Exception) {
            Toast.makeText(context, "No map or browser app available.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun latLonToTileFraction(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val n = 2.0.pow(zoom)
    val x = ((lon + 180.0) / 360.0) * n
    val latRad = Math.toRadians(clampedLat)
    val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0) * n
    return x to y
}

private fun tileFractionToLatLon(xTile: Double, yTile: Double, zoom: Int): Pair<Double, Double> {
    val n = 2.0.pow(zoom)
    val lon = (xTile / n) * 360.0 - 180.0
    val latRad = atan(sinh(PI * (1.0 - 2.0 * yTile / n)))
    val lat = Math.toDegrees(latRad).coerceIn(-85.0511, 85.0511)
    return lat to ((lon + 540.0) % 360.0 - 180.0)
}

private suspend fun searchPlacesOnline(context: Context, query: String): List<PickedMapLocation> =
    withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<PickedMapLocation>()

        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=5&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", OSM_USER_AGENT)
                .build()
            mapHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val array = JSONArray(body)
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                        val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                        val display = obj.optString("display_name")
                        val addr = obj.optJSONObject("address")
                        results += parseNominatimAddress(lat, lon, display, addr)
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to platform Geocoder
        }

        if (results.isEmpty() && Geocoder.isPresent()) {
            try {
                @Suppress("DEPRECATION")
                val list = Geocoder(context, Locale.getDefault()).getFromLocationName(clean, 5).orEmpty()
                list.forEach { addr ->
                    val line = listOfNotNull(addr.featureName, addr.thoroughfare, addr.subLocality)
                        .distinct().joinToString(", ")
                    val city = addr.locality ?: addr.subAdminArea ?: ""
                    val state = addr.adminArea ?: ""
                    val pin = addr.postalCode ?: ""
                    val label = listOfNotNull(
                        line.takeIf { it.isNotBlank() },
                        city.takeIf { it.isNotBlank() },
                        state.takeIf { it.isNotBlank() }
                    ).joinToString(", ").ifBlank { addr.getAddressLine(0).orEmpty() }
                    results += PickedMapLocation(
                        latitude = addr.latitude,
                        longitude = addr.longitude,
                        label = label,
                        addressLine = line.ifBlank { label },
                        landmark = addr.subLocality.orEmpty(),
                        city = city,
                        state = state,
                        pincode = pin
                    )
                }
            } catch (_: Exception) {
                // Ignore
            }
        }
        results
    }

private suspend fun reverseGeocodeCoordinates(
    context: Context,
    lat: Double,
    lon: Double
): PickedMapLocation = withContext(Dispatchers.IO) {
    try {
        val url = "https://nominatim.openstreetmap.org/reverse?format=json&addressdetails=1&lat=$lat&lon=$lon"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", OSM_USER_AGENT)
            .build()
        mapHttpClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) {
                val body = response.body?.string().orEmpty()
                val obj = JSONObject(body)
                val display = obj.optString("display_name")
                val addr = obj.optJSONObject("address")
                if (display.isNotBlank() || addr != null) {
                    return@withContext parseNominatimAddress(lat, lon, display, addr)
                }
            }
        }
    } catch (_: Exception) {
        // Fallback to Android Geocoder
    }

    if (Geocoder.isPresent()) {
        try {
            @Suppress("DEPRECATION")
            val list = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1).orEmpty()
            val addr = list.firstOrNull()
            if (addr != null) {
                val line = listOfNotNull(addr.featureName, addr.thoroughfare, addr.subLocality)
                    .distinct().joinToString(", ")
                val city = addr.locality ?: addr.subAdminArea ?: ""
                val state = addr.adminArea ?: ""
                val pin = addr.postalCode ?: ""
                val label = listOfNotNull(
                    line.takeIf { it.isNotBlank() },
                    city.takeIf { it.isNotBlank() },
                    state.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank { addr.getAddressLine(0).orEmpty() }
                return@withContext PickedMapLocation(
                    latitude = lat,
                    longitude = lon,
                    label = label.ifBlank { formatCoordLabel(lat, lon) },
                    addressLine = line.ifBlank { label },
                    landmark = addr.subLocality.orEmpty(),
                    city = city,
                    state = state,
                    pincode = pin
                )
            }
        } catch (_: Exception) {
            // Fallback below
        }
    }

    PickedMapLocation(
        latitude = lat,
        longitude = lon,
        label = formatCoordLabel(lat, lon)
    )
}

private fun parseNominatimAddress(
    lat: Double,
    lon: Double,
    displayName: String,
    addr: JSONObject?
): PickedMapLocation {
    if (addr == null) {
        return PickedMapLocation(
            latitude = lat,
            longitude = lon,
            label = displayName.ifBlank { formatCoordLabel(lat, lon) }
        )
    }
    val house = addr.optString("house_number")
    val road = addr.optString("road").ifBlank { addr.optString("pedestrian") }
    val suburb = addr.optString("suburb")
        .ifBlank { addr.optString("neighbourhood") }
        .ifBlank { addr.optString("residential") }
    val amenity = addr.optString("amenity").ifBlank { addr.optString("shop") }
    val city = addr.optString("city")
        .ifBlank { addr.optString("town") }
        .ifBlank { addr.optString("village") }
        .ifBlank { addr.optString("county") }
        .ifBlank { addr.optString("state_district") }
    val state = addr.optString("state")
    val pincode = addr.optString("postcode")

    val streetPart = listOfNotNull(
        house.takeIf { it.isNotBlank() },
        road.takeIf { it.isNotBlank() },
        suburb.takeIf { it.isNotBlank() }
    ).distinct().joinToString(", ")

    val shortLabel = listOfNotNull(
        streetPart.takeIf { it.isNotBlank() } ?: amenity.takeIf { it.isNotBlank() },
        city.takeIf { it.isNotBlank() },
        state.takeIf { it.isNotBlank() }
    ).joinToString(", ").ifBlank { displayName.take(120) }.ifBlank { formatCoordLabel(lat, lon) }

    return PickedMapLocation(
        latitude = lat,
        longitude = lon,
        label = shortLabel.take(160),
        addressLine = streetPart.ifBlank { shortLabel }.take(160),
        landmark = amenity.ifBlank { suburb }.take(100),
        city = city.take(60),
        state = state.take(60),
        pincode = pincode.filter { it.isDigit() || it == '-' }.take(12)
    )
}

private fun formatCoordLabel(lat: Double, lon: Double): String =
    String.format(Locale.US, "%.5f, %.5f", lat, lon)

fun hasLocationPermission(context: Context): Boolean {
    val hasFine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return hasFine || hasCoarse
}

suspend fun autoDetectCurrentLocation(context: Context): PickedMapLocation? {
    val coords = fetchCurrentDeviceCoordinates(context) ?: return null
    return reverseGeocodeCoordinates(context, coords.first, coords.second)
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentDeviceCoordinates(context: Context): Pair<Double, Double>? {
    val hasFine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return null

    val client = LocationServices.getFusedLocationProviderClient(context)
    return try {
        val tokenSource = CancellationTokenSource()
        val current = client.getCurrentLocation(
            if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            tokenSource.token
        ).await()
        if (current != null) {
            current.latitude to current.longitude
        } else {
            val last = client.lastLocation.await()
            if (last != null) last.latitude to last.longitude else null
        }
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLocationPickerSheet(
    initialLatitude: Double? = null,
    initialLongitude: Double? = null,
    initialQuery: String = "",
    onDismiss: () -> Unit,
    onConfirmLocation: (PickedMapLocation) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var centerLat by remember { mutableDoubleStateOf(initialLatitude ?: 26.9124) } // Default Jaipur, India
    var centerLon by remember { mutableDoubleStateOf(initialLongitude ?: 75.7873) }
    var zoomLevel by remember { mutableIntStateOf(if (initialLatitude != null) 16 else 13) }

    var searchQuery by remember { mutableStateOf(initialQuery) }
    var searchResults by remember { mutableStateOf<List<PickedMapLocation>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var isResolvingPin by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var pickedLocation by remember {
        mutableStateOf(
            PickedMapLocation(
                latitude = centerLat,
                longitude = centerLon,
                label = if (initialLatitude != null) {
                    formatCoordLabel(centerLat, centerLon)
                } else {
                    "Search a place, drag map, or tap My GPS"
                }
            )
        )
    }

    fun resolveCenterPin() {
        val targetLat = centerLat
        val targetLon = centerLon
        scope.launch {
            isResolvingPin = true
            val resolved = reverseGeocodeCoordinates(context, targetLat, targetLon)
            pickedLocation = resolved
            isResolvingPin = false
        }
    }

    fun runSearch(query: String = searchQuery) {
        if (query.trim().isEmpty()) return
        scope.launch {
            isSearching = true
            statusMessage = null
            val hits = searchPlacesOnline(context, query)
            searchResults = hits
            isSearching = false
            if (hits.isEmpty()) {
                statusMessage = "No places found for \"$query\". Try city, area, or PIN code."
            } else {
                val top = hits.first()
                centerLat = top.latitude
                centerLon = top.longitude
                zoomLevel = 16
                pickedLocation = top
            }
        }
    }

    fun useGpsLocation() {
        scope.launch {
            isLocating = true
            statusMessage = null
            val coords = fetchCurrentDeviceCoordinates(context)
            if (coords != null) {
                centerLat = coords.first
                centerLon = coords.second
                zoomLevel = 16
                isLocating = false
                resolveCenterPin()
            } else {
                isLocating = false
                statusMessage = "Unable to read GPS coordinates on this device. Search your area above instead."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            useGpsLocation()
        } else {
            statusMessage = "Location permission denied. You can still search your address on the map."
        }
    }

    LaunchedEffect(Unit) {
        if (initialLatitude != null && initialLongitude != null) {
            resolveCenterPin()
        } else if (hasLocationPermission(context)) {
            useGpsLocation()
        } else if (initialQuery.isNotBlank()) {
            val hits = searchPlacesOnline(context, initialQuery)
            if (hits.isNotEmpty()) {
                val top = hits.first()
                centerLat = top.latitude
                centerLon = top.longitude
                zoomLevel = 15
                pickedLocation = top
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
                .padding(horizontal = 18.dp)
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
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Search & Pin Delivery Map",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close map picker")
                }
            }

            // Place Search Field + Search Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it; statusMessage = null },
                    placeholder = { Text("Search area, landmark, city or PIN") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = ""; searchResults = emptyList() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear map search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_search_input")
                )
                FilledTonalButton(
                    onClick = { runSearch() },
                    enabled = !isSearching && searchQuery.isNotBlank(),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("map_search_button")
                ) {
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Find")
                    }
                }
            }

            // Search Suggestions List
            if (searchResults.isNotEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        searchResults.take(4).forEachIndexed { idx, place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        centerLat = place.latitude
                                        centerLon = place.longitude
                                        zoomLevel = 16
                                        pickedLocation = place
                                        searchResults = emptyList()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = place.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < searchResults.take(4).lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            // Interactive OSM Map Viewport with drag + zoom + center pin
            val density = LocalDensity.current
            val tileSizeDp = 180.dp
            val tileSizePx = with(density) { tileSizeDp.toPx() }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clipToBounds()
                    .pointerInput(zoomLevel) {
                        detectDragGestures(
                            onDragEnd = { resolveCenterPin() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val (curX, curY) = latLonToTileFraction(centerLat, centerLon, zoomLevel)
                                val newX = curX - (dragAmount.x / tileSizePx)
                                val newY = curY - (dragAmount.y / tileSizePx)
                                val maxTiles = 2.0.pow(zoomLevel)
                                val clampedY = newY.coerceIn(0.0, maxTiles - 0.001)
                                val (newLat, newLon) = tileFractionToLatLon(newX, clampedY, zoomLevel)
                                centerLat = newLat
                                centerLon = newLon
                            }
                        )
                    }
            ) {
                val boxWidthPx = constraints.maxWidth.toFloat()
                val boxHeightPx = constraints.maxHeight.toFloat()

                val (exactTileX, exactTileY) = latLonToTileFraction(centerLat, centerLon, zoomLevel)
                val centerTileX = floor(exactTileX).toInt()
                val centerTileY = floor(exactTileY).toInt()
                val fracX = exactTileX - centerTileX
                val fracY = exactTileY - centerTileY
                val maxIndex = (1 shl zoomLevel)

                for (dx in -1..1) {
                    for (dy in -1..1) {
                        val rawX = centerTileX + dx
                        val wrappedX = ((rawX % maxIndex) + maxIndex) % maxIndex
                        val tileY = centerTileY + dy
                        if (tileY in 0 until maxIndex) {
                            val leftPx = (boxWidthPx / 2f) + ((dx - fracX) * tileSizePx).toFloat()
                            val topPx = (boxHeightPx / 2f) + ((dy - fracY) * tileSizePx).toFloat()
                            val tileUrl = "https://tile.openstreetmap.org/$zoomLevel/$wrappedX/$tileY.png"
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(tileUrl)
                                    .addHeader("User-Agent", OSM_USER_AGENT)
                                    .crossfade(false)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .offset { IntOffset(leftPx.toInt(), topPx.toInt()) }
                                    .size(tileSizeDp + 1.dp)
                            )
                        }
                    }
                }

                // Center Delivery Pin Marker
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Delivery Pin",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(width = 10.dp, height = 4.dp)
                    ) {}
                }

                // Coordinates & Drag Hint Pill
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Drag map · ${formatCoordLabel(centerLat, centerLon)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Zoom Controls & GPS Button Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                useGpsLocation()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.testTag("map_my_gps_button")
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "Use my GPS location")
                        }
                    }
                    FilledTonalIconButton(
                        onClick = { if (zoomLevel < 18) zoomLevel += 1 }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom in map")
                    }
                    FilledTonalIconButton(
                        onClick = { if (zoomLevel > 4) zoomLevel -= 1 }
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom out map")
                    }
                }
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Resolved Location Card + Google Maps Preview Link
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isResolvingPin) "Detecting address from pin…" else "Selected Pin Address",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        OutlinedButton(
                            onClick = {
                                openLocationInGoogleMaps(
                                    context = context,
                                    latitude = centerLat,
                                    longitude = centerLon,
                                    addressQuery = pickedLocation.label
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Google Maps")
                        }
                    }
                    Text(
                        text = pickedLocation.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (pickedLocation.city.isNotBlank() || pickedLocation.pincode.isNotBlank()) {
                        Text(
                            text = listOfNotNull(
                                pickedLocation.city.takeIf { it.isNotBlank() },
                                pickedLocation.state.takeIf { it.isNotBlank() },
                                pickedLocation.pincode.takeIf { it.isNotBlank() }?.let { "PIN $it" }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onConfirmLocation(
                            pickedLocation.copy(
                                latitude = centerLat,
                                longitude = centerLon
                            )
                        )
                    },
                    enabled = !isResolvingPin,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("confirm_map_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use This Location")
                }
            }
        }
    }
}
