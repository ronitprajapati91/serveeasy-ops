package com.ronit.serveeasyops.features.bookings.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
@Entity(
    tableName = "booking_status_history",
    foreignKeys = [
        ForeignKey(
            entity = BookingEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookingId")]
)
data class StatusHistoryEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val bookingId: String,
    val status: String,
    val changedAt: Long,
    val changedBy: String?
)
