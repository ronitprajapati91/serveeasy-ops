package com.ronit.serveeasyops.features.bookings.data.remote.websocket

import com.ronit.serveeasyops.BuildConfig
import com.ronit.serveeasyops.features.bookings.data.remote.dto.BookingSocketEvent
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import timber.log.Timber
/**
 * Cold Flow of booking events. Collecting opens the socket; cancelling closes it.
 * Drops are retried with exponential backoff (1s, 2s, 4s ... capped at 30s).
 */
@Singleton
class BookingSocketClient @Inject constructor(private val client: OkHttpClient, private val json: Json) {
    fun events(): Flow<BookingSocketEvent> = callbackFlow {
        val request = Request.Builder().url(BuildConfig.WS_URL).build()
        val socket = client.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching { json.decodeFromString<BookingSocketEvent>(text) }
                        .onSuccess { trySend(it) }
                        .onFailure { Timber.w(it, "Bad socket message") }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    close(IOException("WebSocket failure", t))
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    close(IOException("WebSocket closed: $code $reason"))
                }
            }
        )
        awaitClose { socket.close(NORMAL_CLOSURE, null) }
    }.retryWhen { cause, attempt ->
        val backoff = min(MAX_BACKOFF_MS, BASE_BACKOFF_MS shl attempt.toInt().coerceAtMost(5))
        Timber.i("WebSocket retry #%d in %dms (%s)", attempt, backoff, cause.message)
        delay(backoff)
        true
    }

    private companion object {
        const val NORMAL_CLOSURE = 1000
        const val BASE_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 30_000L
    }
}
