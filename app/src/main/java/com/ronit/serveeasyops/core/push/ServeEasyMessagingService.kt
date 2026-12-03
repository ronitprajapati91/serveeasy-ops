package com.ronit.serveeasyops.core.push

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ronit.serveeasyops.MainActivity
import com.ronit.serveeasyops.R
import com.ronit.serveeasyops.core.common.ApplicationScope
import com.ronit.serveeasyops.core.notifications.NotificationChannels
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber
/**
 * Expected data payload: { "type": "new_booking" | "booking_cancelled", "booking_id": "b-101",
 * "title": "...", "body": "..." }. Data messages refresh Room so lists are fresh on open.
 */
@AndroidEntryPoint
class ServeEasyMessagingService : FirebaseMessagingService() {
    @Inject lateinit var bookingRepository: BookingRepository

    @Inject lateinit var deviceRegistrar: DeviceRegistrar

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override fun onNewToken(token: String) {
        deviceRegistrar.register(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        Timber.tag("FCM").d("Message received: data=%s notification=%s", data, message.notification?.title)
        // booking_id is optional: without it the notification simply opens the app.
        val bookingId = data["booking_id"]
        if (bookingId != null) appScope.launch { bookingRepository.refreshBooking(bookingId) }

        val channel = when (data["type"]) {
            TYPE_CANCELLED -> NotificationChannels.BOOKING_CANCELLED
            else -> NotificationChannels.NEW_BOOKING
        }
        val title = data["title"] ?: message.notification?.title ?: getString(R.string.app_name)
        val body = data["body"] ?: message.notification?.body.orEmpty()
        showNotification(bookingId, channel, title, body)
    }

    private fun showNotification(bookingId: String?, channel: String, title: String, body: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) {
            return
        }
        val intent = if (bookingId != null) {
            Intent(Intent.ACTION_VIEW, "serveeasy-ops://bookings/$bookingId".toUri(), this, MainActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val notificationId = bookingId?.hashCode() ?: System.currentTimeMillis().toInt()
        val pending = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(this).notify(notificationId, notification)
    }

    private companion object {
        const val TYPE_CANCELLED = "booking_cancelled"
    }
}
