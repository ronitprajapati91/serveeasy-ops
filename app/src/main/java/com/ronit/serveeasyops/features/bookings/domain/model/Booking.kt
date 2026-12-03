package com.ronit.serveeasyops.features.bookings.domain.model

import java.time.Instant
data class Booking(
    val id: String,
    val customerName: String,
    val customerPhone: String?,
    val serviceId: String,
    val serviceName: String,
    val slotStart: Instant,
    val slotEnd: Instant,
    val address: String,
    val lat: Double,
    val lng: Double,
    val notes: String?,
    val status: BookingStatus,
    /** True while a local status change is waiting to be sent by WorkManager. */
    val hasPendingSync: Boolean = false,
    val history: List<StatusHistoryEntry> = emptyList()
)

data class StatusHistoryEntry(val status: BookingStatus, val changedAt: Instant, val changedBy: String?)

data class BookingFilter(val status: BookingStatus? = null, val from: Instant? = null, val to: Instant? = null, val query: String = "")

data class DashboardCounts(val pending: Int, val confirmed: Int, val inProgress: Int)
