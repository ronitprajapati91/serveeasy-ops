package com.ronit.serveeasyops.features.bookings.data.mapper

import com.ronit.serveeasyops.features.bookings.data.local.entity.BookingEntity
import com.ronit.serveeasyops.features.bookings.data.local.entity.StatusHistoryEntity
import com.ronit.serveeasyops.features.bookings.data.remote.dto.BookingDto
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.model.StatusHistoryEntry
import java.time.Instant
fun BookingDto.toEntity(pendingSync: Boolean = false) = BookingEntity(
    id = id,
    customerName = customerName,
    customerPhone = customerPhone,
    serviceId = serviceId,
    serviceName = serviceName,
    slotStart = Instant.parse(slotStart).toEpochMilli(),
    slotEnd = Instant.parse(slotEnd).toEpochMilli(),
    address = address,
    lat = lat,
    lng = lng,
    notes = notes,
    status = status,
    updatedAt = Instant.parse(updatedAt).toEpochMilli(),
    pendingSync = pendingSync
)

fun BookingDto.historyEntities() = history.map {
    StatusHistoryEntity(
        bookingId = id,
        status = it.status,
        changedAt = Instant.parse(it.changedAt).toEpochMilli(),
        changedBy = it.changedBy
    )
}

fun BookingEntity.toDomain(history: List<StatusHistoryEntity> = emptyList()) = Booking(
    id = id,
    customerName = customerName,
    customerPhone = customerPhone,
    serviceId = serviceId,
    serviceName = serviceName,
    slotStart = Instant.ofEpochMilli(slotStart),
    slotEnd = Instant.ofEpochMilli(slotEnd),
    address = address,
    lat = lat,
    lng = lng,
    notes = notes,
    status = BookingStatus.valueOf(status),
    hasPendingSync = pendingSync,
    history = history.map {
        StatusHistoryEntry(BookingStatus.valueOf(it.status), Instant.ofEpochMilli(it.changedAt), it.changedBy)
    }
)
