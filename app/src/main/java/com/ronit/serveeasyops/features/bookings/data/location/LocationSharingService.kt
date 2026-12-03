package com.ronit.serveeasyops.features.bookings.data.location

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.ronit.serveeasyops.MainActivity
import com.ronit.serveeasyops.R
import com.ronit.serveeasyops.core.notifications.NotificationChannels
import com.ronit.serveeasyops.features.bookings.data.remote.BookingsApi
import com.ronit.serveeasyops.features.bookings.data.remote.dto.LocationRequest as LocationBody
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
/**
 * Foreground service (type=location) started when a booking goes IN_PROGRESS.
 * Sends the location every 60s and stops itself when the booking becomes final
 * or the user taps "Stop" in the notification.
 */
@AndroidEntryPoint
class LocationSharingService : LifecycleService() {
    @Inject lateinit var api: BookingsApi

    @Inject lateinit var bookingRepository: BookingRepository

    @Inject lateinit var fused: FusedLocationProviderClient

    private var bookingId: String? = null

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            val id = bookingId ?: return
            lifecycleScope.launch {
                runCatching {
                    api.sendLocation(LocationBody(location.latitude, location.longitude, id, Instant.now().toString()))
                }.onFailure { Timber.w(it, "Location upload failed") }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSharing()
            return START_NOT_STICKY
        }
        val id = intent?.getStringExtra(EXTRA_BOOKING_ID) ?: return START_NOT_STICKY.also { stopSelf() }
        if (!hasLocationPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        bookingId = id
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(id),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } catch (e: Exception) {
            // Android 12+/14+: a location FGS can't be (re)started while the app is in the
            // background (e.g. START_REDELIVER_INTENT after process death). Stop instead of crashing.
            Timber.w(e, "Cannot start location foreground service now")
            stopSelf()
            return START_NOT_STICKY
        }
        startUpdates()
        // Stop automatically on COMPLETED / CANCELLED (from any source: UI, socket, push).
        lifecycleScope.launch {
            bookingRepository.observeBooking(id).filter { it == null || it.status.isFinal }.first()
            stopSharing()
        }
        return START_REDELIVER_INTENT
    }

    @Suppress("MissingPermission") // checked in hasLocationPermission()
    private fun startUpdates() {
        // "Approximate" (coarse-only) grants still share, just at city-block accuracy.
        val priority = if (hasFinePermission()) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
        val request = LocationRequest.Builder(priority, INTERVAL_MS)
            .setMinUpdateIntervalMillis(INTERVAL_MS)
            .build()
        fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun stopSharing() {
        fused.removeLocationUpdates(callback)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun hasFinePermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun hasLocationPermission() = hasFinePermission() ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun buildNotification(bookingId: String): Notification {
        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, LocationSharingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationChannels.LOCATION_SHARING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.location_sharing_title))
            .setContentText(getString(R.string.location_sharing_text, bookingId))
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.stop), stopIntent)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 42
        private const val INTERVAL_MS = 60_000L
        private const val EXTRA_BOOKING_ID = "booking_id"
        private const val ACTION_STOP = "com.ronit.serveeasyops.STOP_LOCATION"

        fun start(context: Context, bookingId: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, LocationSharingService::class.java).putExtra(EXTRA_BOOKING_ID, bookingId)
            )
        }

        fun stop(context: Context) {
            context.startService(Intent(context, LocationSharingService::class.java).setAction(ACTION_STOP))
        }
    }
}
