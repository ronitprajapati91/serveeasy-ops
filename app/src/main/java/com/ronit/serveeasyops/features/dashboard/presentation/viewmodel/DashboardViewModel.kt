package com.ronit.serveeasyops.features.dashboard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronit.serveeasyops.core.network.ConnectivityObserver
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.auth.domain.model.Session
import com.ronit.serveeasyops.features.auth.domain.repository.AuthRepository
import com.ronit.serveeasyops.features.bookings.data.sync.SyncConflicts
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.DashboardCounts
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import com.ronit.serveeasyops.features.catalogue.bridge.CatalogueEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
data class DashboardUiState(
    val userName: String = "",
    val role: Role = Role.UNKNOWN,
    val counts: DashboardCounts = DashboardCounts(0, 0, 0),
    val lastSyncedAt: Instant? = null,
    val online: Boolean = true,
    val refreshing: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val bookingRepository: BookingRepository,
    private val authRepository: AuthRepository,
    connectivity: ConnectivityObserver,
    catalogueEvents: CatalogueEvents,
    syncConflicts: SyncConflicts
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val state: StateFlow<DashboardUiState> = combine(
        authRepository.session,
        bookingRepository.observeTodayCounts(),
        bookingRepository.observeLastSyncedAt(),
        connectivity.isOnline,
        refreshing
    ) { session: Session?, counts, synced, online, isRefreshing ->
        DashboardUiState(
            userName = session?.user?.name.orEmpty(),
            role = session?.user?.role ?: Role.UNKNOWN,
            counts = counts,
            lastSyncedAt = synced,
            online = online,
            refreshing = isRefreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    /** Today's jobs that still need attention, earliest first (the "Next up" list). */
    val nextJobs: StateFlow<List<Booking>> = bookingRepository.observeTodayBookings()
        .map { list -> list.filterNot { it.status.isFinal }.sortedBy { it.slotStart }.take(NEXT_JOBS_LIMIT) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refresh()
        // Flutter saved a service -> refresh native data.
        viewModelScope.launch { catalogueEvents.serviceSaved.collect { refresh() } }
        viewModelScope.launch {
            syncConflicts.events.collect {
                _messages.send("Booking ${it.bookingId}: ${it.reason}")
            }
        }
    }

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            bookingRepository.refresh().onFailure { _messages.send("Could not refresh. Showing cached data.") }
            refreshing.value = false
        }
    }

    private companion object {
        const val NEXT_JOBS_LIMIT = 4
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }
}
