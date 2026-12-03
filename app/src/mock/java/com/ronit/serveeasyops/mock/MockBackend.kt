package com.ronit.serveeasyops.mock

import android.content.Context
import java.net.InetAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import mockwebserver3.MockWebServer
import timber.log.Timber
/**
 * Starts an in-process MockWebServer on 127.0.0.1:8089 (BuildConfig.BASE_URL of the mock
 * flavor). It serves the REST contract and the /ws/admin/bookings WebSocket.
 */
object MockBackend {
    private const val PORT = 8089
    private const val MAX_ATTEMPTS = 5
    private const val RETRY_DELAY_MS = 300L
    private const val READY_TIMEOUT_MS = 2_000L

    private val LOOPBACK: InetAddress = InetAddress.getByAddress("localhost", byteArrayOf(127, 0, 0, 1))

    @Volatile
    private var server: MockWebServer? = null

    fun start(context: Context) {
        if (server != null) return
        val ready = CountDownLatch(1)
        // Binding a socket is network I/O: keep it off the main thread (StrictMode).
        thread(name = "mock-backend") {
            val db = MockDatabase()
            for (attempt in 1..MAX_ATTEMPTS) {
                val started = runCatching {
                    MockWebServer().apply {
                        dispatcher = MockDispatcher(db)
                        start(LOOPBACK, PORT)
                    }
                }
                started.onSuccess {
                    server = it
                    Timber.i("Mock backend on %s", it.url("/"))
                }.onFailure { Timber.w(it, "Mock backend failed to start (attempt %d/%d)", attempt, MAX_ATTEMPTS) }
                if (started.isSuccess) break
                Thread.sleep(RETRY_DELAY_MS)
            }
            if (server == null) Timber.e("Mock backend could not start; requests will fail")
            ready.countDown()
        }
        ready.await(READY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }
}
