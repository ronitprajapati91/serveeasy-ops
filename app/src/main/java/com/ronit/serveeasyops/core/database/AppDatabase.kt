package com.ronit.serveeasyops.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ronit.serveeasyops.features.bookings.data.local.dao.BookingDao
import com.ronit.serveeasyops.features.bookings.data.local.dao.PendingStatusChangeDao
import com.ronit.serveeasyops.features.bookings.data.local.entity.BookingEntity
import com.ronit.serveeasyops.features.bookings.data.local.entity.PendingStatusChangeEntity
import com.ronit.serveeasyops.features.bookings.data.local.entity.StatusHistoryEntity
@Database(
    entities = [BookingEntity::class, StatusHistoryEntity::class, PendingStatusChangeEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookingDao(): BookingDao

    abstract fun pendingStatusChangeDao(): PendingStatusChangeDao

    companion object {
        const val NAME = "serveeasy.db"
    }
}
