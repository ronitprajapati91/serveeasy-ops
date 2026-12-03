package com.ronit.serveeasyops.features.bookings.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
@Entity(
    tableName = "bookings",
    indices = [Index("status"), Index("slotStart")]
)
data class BookingEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val customerPhone: String?,
    val serviceId: String,
    val serviceName: String,
    val slotStart: Long,
    val slotEnd: Long,
    val address: String,
    val lat: Double,
    val lng: Double,
    val notes: String?,
    val status: String,
    val updatedAt: Long,
    /** True while a queued status change for this booking has not reached the server. */
    val pendingSync: Boolean = false
)
