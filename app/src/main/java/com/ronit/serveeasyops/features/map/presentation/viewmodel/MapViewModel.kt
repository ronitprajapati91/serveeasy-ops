package com.ronit.serveeasyops.features.map.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronit.serveeasyops.core.analytics.AnalyticsLogger
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
@HiltViewModel
class MapViewModel @Inject constructor(repository: BookingRepository, private val analytics: AnalyticsLogger) : ViewModel() {
    val bookings: StateFlow<List<Booking>> = repository.observeTodayBookings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onMapShown(markerCount: Int) = analytics.mapOpened(markerCount)
}
