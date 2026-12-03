package com.ronit.serveeasyops.core.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.ronit.serveeasyops.core.common.ApplicationScope
import com.ronit.serveeasyops.core.push.dto.DeviceRequest
import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import retrofit2.HttpException
import timber.log.Timber
/** Sends the FCM token to POST /devices after login and whenever FCM rotates it. */
@Singleton
class DeviceRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    private val api: DeviceApi,
    private val tokenStorage: TokenStorage
) {
    fun registerCurrentToken() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            Timber.w("Firebase not configured (no app/google-services.json): push disabled")
            return
        }
        scope.launch {
            runCatching { FirebaseMessaging.getInstance().token.await() }
                .onSuccess(::register)
                .onFailure { Timber.w(it, "No FCM token") }
        }
    }

    fun register(fcmToken: String) {
        // Timber is only planted in debug builds, so the token never reaches release logs.
        // Logcat filter: tag:FCM
        Timber.tag("FCM").d("FCM token: %s", fcmToken)
        if (tokenStorage.accessToken() == null) return // registered after next login
        scope.launch {
            // Retry with backoff: at app start the network (or the mock server) may not be ready yet.
            repeat(MAX_ATTEMPTS) { attempt ->
                val result = runCatching { api.registerDevice(DeviceRequest(fcmToken)) }
                if (result.isSuccess) {
                    Timber.tag("FCM").d("Device registered")
                    return@launch
                }
                val error = result.exceptionOrNull()
                Timber.w(error, "Device registration failed (attempt %d)", attempt + 1)
                // 4xx (e.g. 401) will not fix itself by retrying.
                if (error is HttpException && error.code() in 400..499) return@launch
                delay(BASE_DELAY_MS shl attempt)
            }
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 4
        const val BASE_DELAY_MS = 2_000L
    }
}
