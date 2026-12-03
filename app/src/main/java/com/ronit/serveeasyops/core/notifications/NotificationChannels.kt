package com.ronit.serveeasyops.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
object NotificationChannels {
    const val NEW_BOOKING = "new_booking"
    const val BOOKING_CANCELLED = "booking_cancelled"
    const val LOCATION_SHARING = "location_sharing"

    fun createAll(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(NEW_BOOKING, "New bookings", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(BOOKING_CANCELLED, "Cancelled bookings", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(LOCATION_SHARING, "Location sharing", NotificationManager.IMPORTANCE_LOW)
            )
        )
    }
}
