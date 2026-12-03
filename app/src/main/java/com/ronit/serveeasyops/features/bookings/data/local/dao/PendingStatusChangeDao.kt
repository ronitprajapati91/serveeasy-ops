package com.ronit.serveeasyops.features.bookings.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ronit.serveeasyops.features.bookings.data.local.entity.PendingStatusChangeEntity
@Dao
interface PendingStatusChangeDao {
    @Upsert
    suspend fun upsert(change: PendingStatusChangeEntity)

    @Query("SELECT * FROM pending_status_changes ORDER BY createdAt")
    suspend fun all(): List<PendingStatusChangeEntity>

    @Query("SELECT * FROM pending_status_changes WHERE bookingId = :bookingId")
    suspend fun get(bookingId: String): PendingStatusChangeEntity?

    @Query("DELETE FROM pending_status_changes WHERE bookingId = :bookingId")
    suspend fun delete(bookingId: String)
}
