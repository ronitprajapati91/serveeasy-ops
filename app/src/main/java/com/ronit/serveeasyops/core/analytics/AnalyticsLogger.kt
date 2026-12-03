package com.ronit.serveeasyops.core.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import timber.log.Timber
/**
 * Thin wrapper over Firebase Analytics + Crashlytics. Everything is a no-op when
 * google-services.json is missing, so the app still runs for reviewers without Firebase.
 */
@Singleton
class AnalyticsLogger @Inject constructor(@ApplicationContext private val context: Context) {
    private val firebaseReady: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    fun bookingStatusChanged(bookingId: String, from: String, to: String) =
        log(EVENT_STATUS_CHANGED, "booking_id" to bookingId, "from" to from, "to" to to)

    fun mapOpened(markerCount: Int) = log(EVENT_MAP_OPENED, "marker_count" to markerCount.toString())

    fun serviceSaved(serviceId: String, isNew: Boolean) = log(EVENT_SERVICE_SAVED, "service_id" to serviceId, "is_new" to isNew.toString())

    /** Non-fatal report for failed API calls. */
    fun recordNonFatal(throwable: Throwable, endpoint: String? = null) {
        Timber.w(throwable, "Non-fatal %s", endpoint.orEmpty())
        if (!firebaseReady) return
        FirebaseCrashlytics.getInstance().apply {
            endpoint?.let { setCustomKey("endpoint", it) }
            recordException(throwable)
        }
    }

    private fun log(name: String, vararg params: Pair<String, String>) {
        Timber.d("analytics %s %s", name, params.toList())
        if (!firebaseReady) return
        val bundle = Bundle().apply { params.forEach { (k, v) -> putString(k, v) } }
        FirebaseAnalytics.getInstance(context).logEvent(name, bundle)
    }

    private companion object {
        const val EVENT_STATUS_CHANGED = "booking_status_changed"
        const val EVENT_MAP_OPENED = "map_opened"
        const val EVENT_SERVICE_SAVED = "service_saved"
    }
}
