package com.ronit.serveeasyops

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.ronit.serveeasyops.core.network.SessionEvents
import com.ronit.serveeasyops.core.ui.theme.ServeEasyOpsTheme
import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import com.ronit.serveeasyops.features.catalogue.bridge.CatalogueLauncher
import com.ronit.serveeasyops.navigation.AppNavHost
import com.ronit.serveeasyops.navigation.DEEP_LINK_BOOKINGS
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import androidx.compose.runtime.collectAsState

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var tokenStorage: TokenStorage

    @Inject lateinit var sessionEvents: SessionEvents

    private var navController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Cold start from a tray notification: turn FCM extras into our deep link
        // before the NavHost reads the intent.
        if (savedInstanceState == null) intent.toBookingDeepLink()
        // Keep the splash until the encrypted session has been read, so we start on the right screen.
        splash.setKeepOnScreenCondition { !tokenStorage.loaded.value }
        enableEdgeToEdge()
        setContent {
            ServeEasyOpsTheme {
                val loaded by tokenStorage.loaded.collectAsStateWithLifecycle()
                if (loaded) {
                    val controller = rememberNavController()
                    SideEffect { navController = controller }
                    AppNavHost(
                        navController = controller,
                        signedIn = tokenStorage.session.collectAsState().value != null,
                        sessionExpired = sessionEvents.expired,
                        onOpenCatalogue = { CatalogueLauncher.open(this) }
                    )
                }
            }
        }
    }

    /** singleTask: notification taps while the app is alive (background) arrive here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.toBookingDeepLink()
        setIntent(intent)
        navController?.handleDeepLink(intent)
    }

    private fun Intent.toBookingDeepLink() {
        if (data != null) return
        val bookingId = extras?.getString(EXTRA_BOOKING_ID) ?: return
        action = Intent.ACTION_VIEW
        data = "$DEEP_LINK_BOOKINGS/$bookingId".toUri()
    }

    private companion object {
        const val EXTRA_BOOKING_ID = "booking_id"
    }
}
