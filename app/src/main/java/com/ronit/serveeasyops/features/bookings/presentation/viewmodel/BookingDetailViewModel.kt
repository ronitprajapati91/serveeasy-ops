package com.ronit.serveeasyops.features.bookings.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronit.serveeasyops.core.error.AppError
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.auth.domain.repository.AuthRepository
import com.ronit.serveeasyops.features.bookings.data.sync.SyncConflicts
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import com.ronit.serveeasyops.features.bookings.domain.rules.RolePermissions
import com.ronit.serveeasyops.features.bookings.domain.usecase.UpdateBookingStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
sealed interface BookingDetailUiState {
    data object Loading : BookingDetailUiState

    data object NotFound : BookingDetailUiState

    data class Content(val booking: Booking, val allowedActions: List<BookingStatus>, val updating: Boolean) : BookingDetailUiState
}

sealed interface BookingDetailEvent {
    data class Message(val text: String) : BookingDetailEvent

    data class StartLocationSharing(val bookingId: String) : BookingDetailEvent
}

@HiltViewModel
class BookingDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: BookingRepository,
    private val updateStatus: UpdateBookingStatusUseCase,
    authRepository: AuthRepository,
    syncConflicts: SyncConflicts
) : ViewModel() {
    // Nav args of type-safe routes are stored by property name (BookingDetailRoute.id).
    // Reading the key directly (not toRoute()) keeps this VM testable on the plain JVM.
    private val bookingId: String = checkNotNull(savedState["id"])
    private val updating = MutableStateFlow(false)
    private val loaded = MutableStateFlow(false)

    private val _events = Channel<BookingDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state: StateFlow<BookingDetailUiState> =
        combine(
            repository.observeBooking(bookingId),
            authRepository.session.map { it?.user?.role ?: Role.UNKNOWN },
            updating,
            loaded
        ) { booking, role, isUpdating, isLoaded ->
            when {
                booking != null -> BookingDetailUiState.Content(
                    booking = booking,
                    // Valid for the status AND allowed for the signed-in role.
                    allowedActions = RolePermissions.allowedActions(booking.status, role).toList(),
                    updating = isUpdating
                )
                isLoaded -> BookingDetailUiState.NotFound
                else -> BookingDetailUiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookingDetailUiState.Loading)

    init {
        // Opened from a push / deep link on a cold start: the row may not be in Room yet.
        viewModelScope.launch {
            repository.refreshBooking(bookingId)
            loaded.value = true
        }
        // The server rejected this booking's change (sent in the background): say why on this screen.
        viewModelScope.launch {
            syncConflicts.events.filter { it.bookingId == bookingId }
                .collect { _events.send(BookingDetailEvent.Message(it.reason)) }
        }
    }

    fun changeStatus(target: BookingStatus) {
        val booking = (state.value as? BookingDetailUiState.Content)?.booking ?: return
        viewModelScope.launch {
            updating.value = true
            updateStatus(booking, target)
                .onSuccess {
                    if (target == BookingStatus.IN_PROGRESS) {
                        _events.send(BookingDetailEvent.StartLocationSharing(booking.id))
                    }
                }
                .onFailure { e ->
                    val text = when (e) {
                        is AppError.InvalidTransition, is AppError.RoleNotAllowed -> e.message.orEmpty()
                        else -> "Could not update status"
                    }
                    _events.send(BookingDetailEvent.Message(text))
                }
            updating.value = false
        }
    }
}
