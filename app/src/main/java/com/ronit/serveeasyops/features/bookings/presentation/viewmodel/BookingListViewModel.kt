package com.ronit.serveeasyops.features.bookings.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingFilter
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import com.ronit.serveeasyops.features.bookings.presentation.state.DateRange
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
@HiltViewModel
class BookingListViewModel @Inject constructor(private val repository: BookingRepository, private val savedState: SavedStateHandle) :
    ViewModel() {
    private val initialStatus: String? = savedState["status"] // BookingListRoute.status
    private val todayOnly: Boolean = savedState["todayOnly"] ?: false // BookingListRoute.todayOnly
    private val today: Pair<Long, Long>? = if (todayOnly) DateRange.today() else null

    // Filters live in SavedStateHandle so they survive rotation and process death.
    val query: StateFlow<String> = savedState.getStateFlow(KEY_QUERY, "")
    val status: StateFlow<String?> = savedState.getStateFlow(KEY_STATUS, initialStatus)
    val fromMillis: StateFlow<Long?> = savedState.getStateFlow(KEY_FROM, today?.first)

    /** Exclusive end (start of the day after the last selected day). */
    val toMillis: StateFlow<Long?> = savedState.getStateFlow(KEY_TO, today?.second)

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val bookings: Flow<PagingData<Booking>> =
        combine(query.debounce(300), status, fromMillis, toMillis) { q, s, from, to ->
            BookingFilter(
                status = s?.let(BookingStatus::valueOf),
                from = from?.let(Instant::ofEpochMilli),
                to = to?.let(Instant::ofEpochMilli),
                query = q
            )
        }.flatMapLatest(repository::pagedBookings).cachedIn(viewModelScope)

    fun onQueryChange(value: String) {
        savedState[KEY_QUERY] = value
    }

    fun onStatusChange(value: BookingStatus?) {
        savedState[KEY_STATUS] = value?.name
    }

    fun onDateRangeChange(from: Long?, to: Long?) {
        savedState[KEY_FROM] = from
        savedState[KEY_TO] = to
    }

    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            repository.refresh()
            _refreshing.value = false
        }
    }

    private companion object {
        const val KEY_QUERY = "q"
        const val KEY_STATUS = "status_filter"
        const val KEY_FROM = "from"
        const val KEY_TO = "to"
    }
}
