package com.ronit.serveeasyops.features.catalogue.bridge

import android.content.Context
import com.ronit.serveeasyops.BuildConfig
import com.ronit.serveeasyops.core.analytics.AnalyticsLogger
import com.ronit.serveeasyops.core.common.ApplicationScope
import com.ronit.serveeasyops.core.network.ConnectivityObserver
import com.ronit.serveeasyops.core.network.SessionEvents
import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import com.ronit.serveeasyops.features.bookings.data.local.dao.BookingDao
import dagger.hilt.android.qualifiers.ApplicationContext
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterEngineCache
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
/**
 * Creates one FlutterEngine at app start, runs Dart main() so the first open is instant,
 * caches it in [FlutterEngineCache] and wires the custom channels.
 */
@Singleton
class FlutterEngineManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val appScope: CoroutineScope,
    private val tokenStorage: TokenStorage,
    private val sessionEvents: SessionEvents,
    private val connectivity: ConnectivityObserver,
    private val bookingDao: BookingDao,
    private val catalogueEvents: CatalogueEvents,
    private val analytics: AnalyticsLogger
) {
    /** Must be called on the main thread. */
    fun warmUp() {
        if (FlutterEngineCache.getInstance().contains(FlutterContract.ENGINE_ID)) return
        val engine = FlutterEngine(context).apply {
            dartExecutor.executeDartEntrypoint(DartExecutor.DartEntrypoint.createDefault())
        }
        registerMethodChannel(engine)
        registerEventChannel(engine)
        FlutterEngineCache.getInstance().put(FlutterContract.ENGINE_ID, engine)
    }

    private fun registerMethodChannel(engine: FlutterEngine) {
        MethodChannel(engine.dartExecutor.binaryMessenger, FlutterContract.METHOD_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    // Flutter never stores the token; it asks for it per request.
                    FlutterContract.GET_AUTH_TOKEN -> result.success(tokenStorage.accessToken())
                    FlutterContract.GET_BASE_URL -> result.success(BuildConfig.BASE_URL)
                    // Lets the catalogue hide edit controls for STAFF (the server still enforces it with 403).
                    FlutterContract.GET_USER_ROLE -> result.success(tokenStorage.session.value?.user?.role?.name)
                    FlutterContract.ON_SERVICE_SAVED -> {
                        val id = call.argument<String>("id")
                        val isNew = call.argument<Boolean>("isNew") ?: false
                        if (id == null) {
                            result.error("ARG", "id is required", null)
                        } else {
                            catalogueEvents.emit(ServiceSaved(id, isNew))
                            analytics.serviceSaved(id, isNew)
                            result.success(null)
                        }
                    }
                    FlutterContract.ON_UNAUTHORIZED -> {
                        tokenStorage.clear()
                        sessionEvents.notifyExpired()
                        result.success(null)
                    }
                    else -> result.notImplemented()
                }
            }
    }

    /** Streams {"online": Boolean, "pendingCount": Int} into the Flutter header. */
    private fun registerEventChannel(engine: FlutterEngine) {
        EventChannel(engine.dartExecutor.binaryMessenger, FlutterContract.EVENT_CHANNEL)
            .setStreamHandler(
                object : EventChannel.StreamHandler {
                    private var job: Job? = null

                    override fun onListen(arguments: Any?, events: EventChannel.EventSink) {
                        job?.cancel()
                        job = appScope.launch(Dispatchers.Main) {
                            combine(connectivity.isOnline, bookingDao.observePendingCount()) { online, pending ->
                                mapOf("online" to online, "pendingCount" to pending)
                            }.distinctUntilChanged()
                                .flowOn(Dispatchers.Default)
                                .collect { events.success(it) } // EventSink must be called on main
                        }
                    }

                    override fun onCancel(arguments: Any?) {
                        job?.cancel()
                        job = null
                    }
                }
            )
    }
}
