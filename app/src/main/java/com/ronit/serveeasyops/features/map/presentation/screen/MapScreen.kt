package com.ronit.serveeasyops.features.map.presentation.screen

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.ronit.serveeasyops.R
import com.ronit.serveeasyops.core.ui.util.formatTime
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.presentation.component.StatusChip
import com.ronit.serveeasyops.features.bookings.presentation.component.color
import com.ronit.serveeasyops.features.bookings.presentation.component.label
import com.ronit.serveeasyops.features.bookings.presentation.component.markerHue
import com.ronit.serveeasyops.features.map.presentation.viewmodel.MapViewModel
import kotlinx.coroutines.launch
private val KATHMANDU = LatLng(27.7172, 85.3240)

private enum class LocationPermission { UNKNOWN, GRANTED, DENIED, PERMANENTLY_DENIED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(onBack: () -> Unit, onOpenBooking: (String) -> Unit, viewModel: MapViewModel = hiltViewModel()) {
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

    var permission by rememberSaveable {
        mutableStateOf(if (granted()) LocationPermission.GRANTED else LocationPermission.UNKNOWN)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permission = when {
            result.values.any { it } -> LocationPermission.GRANTED
            // No rationale after a denial = "Don't ask again" (or denied twice on 11+).
            activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) -> LocationPermission.PERMANENTLY_DENIED
            else -> LocationPermission.DENIED
        }
    }
    LaunchedEffect(Unit) {
        if (permission == LocationPermission.UNKNOWN) {
            launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
    LaunchedEffect(bookings.size) { if (bookings.isNotEmpty()) viewModel.onMapShown(bookings.size) }

    // UI state that survives rotation: which statuses are hidden and which booking is selected.
    var hidden by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var mapLoaded by remember { mutableStateOf(false) }
    val visible = bookings.filter { it.status.name !in hidden }
    val selected = visible.firstOrNull { it.id == selectedId }

    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(KATHMANDU, 12f) }
    fun fitAll(list: List<Booking>) {
        if (!mapLoaded || list.isEmpty()) return
        scope.launch {
            if (list.size == 1) {
                camera.animate(CameraUpdateFactory.newLatLngZoom(LatLng(list[0].lat, list[0].lng), 15f))
            } else {
                val bounds = LatLngBounds.builder().apply { list.forEach { include(LatLng(it.lat, it.lng)) } }.build()
                camera.animate(CameraUpdateFactory.newLatLngBounds(bounds, 120))
            }
        }
    }
    // Frame today's bookings once the map and the data are both ready.
    LaunchedEffect(mapLoaded, bookings.isNotEmpty()) { fitAll(bookings) }

    val dark = isSystemInDarkTheme()
    val mapStyle = remember(dark) { if (dark) MapStyleOptions.loadRawResourceStyle(context, R.raw.map_dark) else null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Today's bookings")
                        Text(
                            "${visible.size} of ${bookings.size} on the map",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camera,
                properties = MapProperties(
                    isMyLocationEnabled = permission == LocationPermission.GRANTED,
                    mapStyleOptions = mapStyle
                ),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
                onMapLoaded = { mapLoaded = true },
                onMapClick = { selectedId = null }
            ) {
                visible.forEach { booking ->
                    Marker(
                        state = remember(booking.id, booking.lat, booking.lng) { MarkerState(LatLng(booking.lat, booking.lng)) },
                        title = booking.customerName,
                        icon = BitmapDescriptorFactory.defaultMarker(booking.status.markerHue()),
                        zIndex = if (booking.id == selectedId) 1f else 0f,
                        onClick = { marker ->
                            // Show our own card instead of the default info window, and centre the pin.
                            selectedId = booking.id
                            scope.launch { camera.animate(CameraUpdateFactory.newLatLng(marker.position)) }
                            true
                        }
                    )
                }
            }

            // Overlays
            Column(Modifier.fillMaxWidth()) {
                StatusFilterRow(bookings, hidden) { status ->
                    hidden = if (status.name in hidden) hidden - status.name else hidden + status.name
                    if (selected?.status == status) selectedId = null
                }
                when (permission) {
                    LocationPermission.DENIED -> Banner(
                        Icons.Filled.LocationOff,
                        "Location denied. Your position is hidden on the map.",
                        "Ask again"
                    ) { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
                    LocationPermission.PERMANENTLY_DENIED -> Banner(
                        Icons.Filled.LocationOff,
                        "Location is blocked. Turn it on in Settings to see where you are.",
                        "Settings"
                    ) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    }
                    else -> Unit
                }
                if (bookings.isEmpty()) {
                    Banner(Icons.Filled.Schedule, "No bookings today. Pull to refresh on the dashboard to check again.", null) {}
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmallFloatingActionButton(onClick = { fitAll(visible) }) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Show all bookings")
                }
                selected?.let { booking ->
                    SelectedBookingCard(booking, onOpen = { onOpenBooking(booking.id) }, onClose = { selectedId = null })
                }
            }
        }
    }
}

/** One chip per status present today, with its count; tapping hides or shows those markers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusFilterRow(bookings: List<Booking>, hidden: List<String>, onToggle: (BookingStatus) -> Unit) {
    val counts = bookings.groupingBy { it.status }.eachCount()
    if (counts.isEmpty()) return
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BookingStatus.entries.filter { it in counts }.forEach { status ->
            val shown = status.name !in hidden
            FilterChip(
                selected = shown,
                onClick = { onToggle(status) },
                label = { Text("${status.label()} ${counts.getValue(status)}") },
                leadingIcon = { Box(Modifier.size(10.dp).background(status.color(), CircleShape)) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )
        }
    }
}

@Composable
private fun SelectedBookingCard(booking: Booking, onOpen: () -> Unit, onClose: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    booking.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusChip(booking.status)
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close") }
            }
            Text(
                "${booking.serviceName} · ${booking.slotStart.formatTime()} – ${booking.slotEnd.formatTime()}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(booking.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text("Open booking") }
        }
    }
}

@Composable
private fun Banner(icon: ImageVector, text: String, action: String?, onAction: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}
