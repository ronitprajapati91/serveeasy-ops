package com.ronit.serveeasyops.core.di

import android.content.Context
import androidx.room.Room
import com.ronit.serveeasyops.core.database.AppDatabase
import com.ronit.serveeasyops.features.bookings.data.local.dao.BookingDao
import com.ronit.serveeasyops.features.bookings.data.local.dao.PendingStatusChangeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun provideBookingDao(db: AppDatabase): BookingDao = db.bookingDao()

    @Provides
    fun providePendingStatusChangeDao(db: AppDatabase): PendingStatusChangeDao = db.pendingStatusChangeDao()
}
