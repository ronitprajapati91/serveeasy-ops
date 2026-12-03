package com.ronit.serveeasyops.features.bookings.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.ronit.serveeasyops.core.ui.util.formatShortSlot
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.presentation.component.StatusChip
import com.ronit.serveeasyops.features.bookings.presentation.component.color
import com.ronit.serveeasyops.features.bookings.presentation.component.label
import com.ronit.serveeasyops.features.bookings.presentation.state.DateRange
import com.ronit.serveeasyops.features.bookings.presentation.viewmodel.BookingListViewModel
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingListScreen(onBack: () -> Unit, onOpenBooking: (String) -> Unit, viewModel: BookingListViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val fromMillis by viewModel.fromMillis.collectAsStateWithLifecycle()
    val toMillis by viewModel.toMillis.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val items = viewModel.bookings.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bookings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("Search customer") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = fromMillis != null,
                    onClick = { showDatePicker = true },
                    label = { Text(DateRange.label(fromMillis, toMillis)) },
                    leadingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
                )
                FilterChip(selected = status == null, onClick = { viewModel.onStatusChange(null) }, label = { Text("All") })
                BookingStatus.entries.forEach { s ->
                    FilterChip(
                        selected = status == s.name,
                        onClick = { viewModel.onStatusChange(s) },
                        label = { Text(s.label()) }
                    )
                }
            }
            if (showDatePicker) {
                DateRangeDialog(
                    from = fromMillis,
                    to = toMillis,
                    onApply = { from, to ->
                        viewModel.onDateRangeChange(from, to)
                        showDatePicker = false
                    },
                    onDismiss = { showDatePicker = false }
                )
            }
            PullToRefreshBox(isRefreshing = refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
                when {
                    items.loadState.refresh is LoadState.Loading && items.itemCount == 0 ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    items.itemCount == 0 ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.EventBusy, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("No bookings match these filters", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Try another status or date range.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(count = items.itemCount, key = items.itemKey { it.id }) { index ->
                            items[index]?.let { BookingRow(it, onClick = { onOpenBooking(it.id) }) }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeDialog(from: Long?, to: Long?, onApply: (Long?, Long?) -> Unit, onDismiss: () -> Unit) {
    val (start, end) = DateRange.toPicker(from, to)
    val state = rememberDateRangePickerState(initialSelectedStartDateMillis = start, initialSelectedEndDateMillis = end)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val picked = state.selectedStartDateMillis?.let { DateRange.fromPicker(it, state.selectedEndDateMillis) }
                    onApply(picked?.first, picked?.second)
                },
                enabled = state.selectedStartDateMillis != null
            ) { Text("Apply") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onApply(null, null) }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    ) {
        DateRangePicker(state = state, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BookingRow(booking: Booking, onClick: () -> Unit) {
    val color = booking.status.color()
    ListItem(
        leadingContent = {
            // Initials avatar tinted with the status colour.
            Box(Modifier.size(40.dp).background(color.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                Text(booking.customerName.initials(), color = color, style = MaterialTheme.typography.labelLarge)
            }
        },
        headlineContent = { Text(booking.customerName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                Text("${booking.serviceName} · ${booking.slotStart.formatShortSlot()}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (booking.hasPendingSync) {
                    Text("Waiting to sync", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        },
        trailingContent = { StatusChip(booking.status) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun String.initials(): String = split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
