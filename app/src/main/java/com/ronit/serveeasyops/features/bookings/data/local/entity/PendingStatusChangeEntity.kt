package com.ronit.serveeasyops.features.bookings.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
/**
 * Offline outbox: one row per booking (latest wins). [previousStatus] lets us roll back
 * the optimistic local change if the server answers 409.
 */
@Entity(tableName = "pending_status_changes")
data class PendingStatusChangeEntity(
    @PrimaryKey val bookingId: String,
    val previousStatus: String,
    val targetStatus: String,
    val createdAt: Long
)
