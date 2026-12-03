package com.ronit.serveeasyops.features.bookings.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.ronit.serveeasyops.features.bookings.data.local.entity.BookingEntity
import com.ronit.serveeasyops.features.bookings.data.local.entity.StatusHistoryEntity
import com.ronit.serveeasyops.features.bookings.data.local.model.StatusCount
import kotlinx.coroutines.flow.Flow
@Dao
interface BookingDao {
    @Query(
        """
        SELECT * FROM bookings
        WHERE (:status IS NULL OR status = :status)
          AND (:from IS NULL OR slotStart >= :from)
          AND (:to IS NULL OR slotStart < :to)
          AND (:query = '' OR customerName LIKE '%' || :query || '%')
        ORDER BY slotStart ASC
        """
    )
    fun pagingSource(status: String?, from: Long?, to: Long?, query: String): PagingSource<Int, BookingEntity>

    @Query("SELECT * FROM bookings WHERE id = :id")
    fun observe(id: String): Flow<BookingEntity?>

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun get(id: String): BookingEntity?

    @Query("SELECT * FROM bookings WHERE slotStart >= :from AND slotStart < :to ORDER BY slotStart")
    fun observeBetween(from: Long, to: Long): Flow<List<BookingEntity>>

    @Query("SELECT status, COUNT(*) AS count FROM bookings WHERE slotStart >= :from AND slotStart < :to GROUP BY status")
    fun observeCountsBetween(from: Long, to: Long): Flow<List<StatusCount>>

    @Query("SELECT COUNT(*) FROM bookings WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM booking_status_history WHERE bookingId = :bookingId ORDER BY changedAt")
    fun observeHistory(bookingId: String): Flow<List<StatusHistoryEntity>>

    @Upsert
    suspend fun upsert(bookings: List<BookingEntity>)

    /** History rows go with it (ON DELETE CASCADE). */
    @Query("DELETE FROM bookings WHERE id = :id")
    suspend fun delete(id: String)

    /** Drops rows the server no longer returns. Rows with an unsent local change are kept. */
    @Query("DELETE FROM bookings WHERE id NOT IN (:keepIds) AND id NOT IN (SELECT bookingId FROM pending_status_changes)")
    suspend fun deleteAllExcept(keepIds: List<String>)

    @Query("DELETE FROM booking_status_history WHERE bookingId = :bookingId")
    suspend fun clearHistory(bookingId: String)

    @Upsert
    suspend fun upsertHistory(history: List<StatusHistoryEntity>)

    @Transaction
    suspend fun replaceWithHistory(booking: BookingEntity, history: List<StatusHistoryEntity>) {
        upsert(listOf(booking))
        clearHistory(booking.id)
        upsertHistory(history)
    }

    @Query("UPDATE bookings SET status = :status, pendingSync = :pendingSync WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, pendingSync: Boolean)
}
