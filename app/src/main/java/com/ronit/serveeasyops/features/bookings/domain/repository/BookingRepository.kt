package com.ronit.serveeasyops.features.bookings.domain.repository

import androidx.paging.PagingData
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingFilter
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.model.DashboardCounts
import java.time.Instant
import kotlinx.coroutines.flow.Flow
/** Room is the source of truth; REST and the WebSocket only write into Room. */
interface BookingRepository {
    fun pagedBookings(filter: BookingFilter): Flow<PagingData<Booking>>

    fun observeBooking(id: String): Flow<Booking?>

    fun observeTodayCounts(): Flow<DashboardCounts>

    fun observeTodayBookings(): Flow<List<Booking>>

    fun observeLastSyncedAt(): Flow<Instant?>

    suspend fun refresh(): Result<Unit>

    suspend fun refreshBooking(id: String): Result<Unit>

    /** Applies the change locally and queues it for WorkManager if offline. */
    suspend fun updateStatus(id: String, newStatus: BookingStatus): Result<Unit>
}
