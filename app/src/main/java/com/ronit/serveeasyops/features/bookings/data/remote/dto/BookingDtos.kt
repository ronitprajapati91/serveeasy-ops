package com.ronit.serveeasyops.features.bookings.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
@Serializable
data class BookingDto(
    val id: String,
    @SerialName("customer_name") val customerName: String,
    @SerialName("customer_phone") val customerPhone: String? = null,
    @SerialName("service_id") val serviceId: String,
    @SerialName("service_name") val serviceName: String,
    @SerialName("slot_start") val slotStart: String,
    @SerialName("slot_end") val slotEnd: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val notes: String? = null,
    val status: String,
    @SerialName("updated_at") val updatedAt: String,
    val history: List<StatusHistoryDto> = emptyList()
)

@Serializable
data class StatusHistoryDto(
    val status: String,
    @SerialName("changed_at") val changedAt: String,
    @SerialName("changed_by") val changedBy: String? = null
)

@Serializable
data class StatusUpdateRequest(val status: String)

@Serializable
data class LocationRequest(
    val lat: Double,
    val lng: Double,
    @SerialName("booking_id") val bookingId: String,
    @SerialName("recorded_at") val recordedAt: String
)

/** Messages pushed on /ws/admin/bookings. */
@Serializable
data class BookingSocketEvent(
    val type: String, // "booking_created" | "booking_status_changed"
    val booking: BookingDto
)
