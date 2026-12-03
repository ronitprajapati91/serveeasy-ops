package com.ronit.serveeasyops

import android.app.Application
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.ronit.serveeasyops.core.common.ApplicationScope
import com.ronit.serveeasyops.core.notifications.NotificationChannels
import com.ronit.serveeasyops.core.push.DeviceRegistrar
import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import com.ronit.serveeasyops.features.bookings.data.sync.LiveBookingSync
import com.ronit.serveeasyops.features.catalogue.bridge.FlutterEngineManager
import com.ronit.serveeasyops.mock.MockBackend
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
@HiltAndroidApp
class ServeEasyApp :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var tokenStorage: TokenStorage

    @Inject lateinit var liveBookingSync: LiveBookingSync

    @Inject lateinit var flutterEngineManager: FlutterEngineManager

    @Inject lateinit var deviceRegistrar: DeviceRegistrar

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        if (BuildConfig.DEBUG) enableStrictMode()
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())

        if (BuildConfig.USE_MOCK_SERVER) MockBackend.start(this)
        NotificationChannels.createAll(this)

        // Keystore + encrypted prefs are slow: read the session off the main thread.
        appScope.launch(Dispatchers.IO) {
            tokenStorage.load()
            // Already signed in from a previous run: (re)send the FCM token. Also logs it in debug.
            if (tokenStorage.session.value != null) deviceRegistrar.registerCurrentToken()
        }
        liveBookingSync.start()
        flutterEngineManager.warmUp()
    }

    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().detectActivityLeaks().penaltyLog().build()
        )
    }
}
