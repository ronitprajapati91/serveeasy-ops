package com.ronit.serveeasyops.features.bookings.presentation.screen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronit.serveeasyops.core.ui.util.formatSlot
import com.ronit.serveeasyops.core.ui.util.formatTime
import com.ronit.serveeasyops.features.bookings.data.location.LocationSharingService
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.presentation.component.StatusChip
import com.ronit.serveeasyops.features.bookings.presentation.component.actionLabel
import com.ronit.serveeasyops.features.bookings.presentation.component.color
import com.ronit.serveeasyops.features.bookings.presentation.component.icon
import com.ronit.serveeasyops.features.bookings.presentation.component.label
import com.ronit.serveeasyops.features.bookings.presentation.viewmodel.BookingDetailEvent
import com.ronit.serveeasyops.features.bookings.presentation.viewmodel.BookingDetailUiState
import com.ronit.serveeasyops.features.bookings.presentation.viewmodel.BookingDetailViewModel
import kotlinx.coroutines.launch
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailScreen(onBack: () -> Unit, viewModel: BookingDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingShareId by remember { mutableStateOf<String?>(null) }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val id = pendingShareId
        pendingShareId = null
        if (id == null) return@rememberLauncherForActivityResult
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        when {
            fine -> LocationSharingService.start(context, id)
            coarse -> {
                LocationSharingService.start(context, id)
                scope.launch { snackbar.showSnackbar("Sharing approximate location. Allow precise location for accurate tracking.") }
            }
            else -> scope.launch { snackbar.showSnackbar("Location permission denied. Live location is not being shared.") }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is BookingDetailEvent.Message -> snackbar.showSnackbar(event.text)
                is BookingDetailEvent.StartLocationSharing -> {
                    pendingShareId = event.bookingId
                    locationPermission.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Booking") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                BookingDetailUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                BookingDetailUiState.NotFound -> Text("Booking not found", Modifier.align(Alignment.Center))
                is BookingDetailUiState.Content -> BookingDetailContent(
                    booking = s.booking,
                    actions = s.allowedActions,
                    updating = s.updating,
                    onAction = viewModel::changeStatus,
                    onStopSharing = { LocationSharingService.stop(context) }
                )
            }
        }
    }
}

@Composable
fun BookingDetailContent(
    booking: Booking,
    actions: List<BookingStatus>,
    updating: Boolean,
    onAction: (BookingStatus) -> Unit,
    onStopSharing: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(booking.customerName, style = MaterialTheme.typography.headlineSmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(booking.status)
                if (booking.hasPendingSync) {
                    Icon(Icons.Filled.CloudUpload, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text("Waiting to sync", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        // Details
        OutlinedCard {
            Column(Modifier.padding(vertical = 4.dp)) {
                DetailRow(Icons.Filled.Build, "Service", booking.serviceName)
                DetailRow(Icons.Filled.Schedule, "Slot", "${booking.slotStart.formatSlot()} – ${booking.slotEnd.formatTime()}")
                DetailRow(Icons.Filled.Place, "Address", booking.address)
                booking.customerPhone?.let { DetailRow(Icons.Filled.Phone, "Phone", it) }
                booking.notes?.let { DetailRow(Icons.Filled.Description, "Notes", it) }
            }
        }

        // Location sharing (only while the job is underway)
        if (booking.status == BookingStatus.IN_PROGRESS) {
            Card(colors = CardDefaults.cardColors(containerColor = BookingStatus.IN_PROGRESS.color().copy(alpha = 0.12f))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MyLocation, null, tint = BookingStatus.IN_PROGRESS.color())
                    Spacer(Modifier.width(12.dp))
                    Text("Your location is shared every minute while this job is in progress.", Modifier.weight(1f))
                    TextButton(onClick = onStopSharing) { Text("Stop") }
                }
            }
        }

        // Actions: only the transitions allowed by the domain and role rules are rendered.
        if (actions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.sortedBy { it == BookingStatus.CANCELLED }.forEach { target ->
                    if (target == BookingStatus.CANCELLED) {
                        OutlinedButton(
                            onClick = { onAction(target) },
                            enabled = !updating,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text(target.actionLabel()) }
                    } else {
                        Button(onClick = { onAction(target) }, enabled = !updating, modifier = Modifier.fillMaxWidth()) {
                            Icon(target.icon(), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(target.actionLabel())
                        }
                    }
                }
            }
        }

        // History
        if (booking.history.isNotEmpty()) {
            Text("History", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                booking.history.sortedByDescending { it.changedAt }.forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(entry.status.color(), CircleShape))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(entry.status.label(), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                listOfNotNull(entry.changedAt.formatSlot(), entry.changedBy?.let { "by $it" }).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        overlineContent = { Text(label) },
        headlineContent = { Text(value) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
