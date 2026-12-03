package com.ronit.serveeasyops.features.bookings.di

import com.ronit.serveeasyops.features.bookings.data.remote.BookingsApi
import com.ronit.serveeasyops.features.bookings.data.repository.BookingRepositoryImpl
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit
@Module
@InstallIn(SingletonComponent::class)
abstract class BookingsModule {
    @Binds
    abstract fun bindBookingRepository(impl: BookingRepositoryImpl): BookingRepository

    companion object {
        @Provides
        @Singleton
        fun provideBookingsApi(retrofit: Retrofit): BookingsApi = retrofit.create(BookingsApi::class.java)
    }
}
