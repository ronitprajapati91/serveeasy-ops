package com.ronit.serveeasyops.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.ronit.serveeasyops.features.auth.presentation.screen.LoginScreen
import com.ronit.serveeasyops.features.bookings.presentation.screen.BookingDetailScreen
import com.ronit.serveeasyops.features.bookings.presentation.screen.BookingListScreen
import com.ronit.serveeasyops.features.dashboard.presentation.screen.DashboardScreen
import com.ronit.serveeasyops.features.map.presentation.screen.MapScreen
import kotlinx.coroutines.flow.Flow
@Composable
fun AppNavHost(navController: NavHostController, signedIn: Boolean, sessionExpired: Flow<Unit>, onOpenCatalogue: () -> Unit) {
    // A 401 anywhere (REST, Flutter) clears the token and lands here.
    LaunchedEffect(navController) {
        sessionExpired.collect {
            navController.navigate(LoginRoute) { popUpTo(0) { inclusive = true } }
        }
    }

    NavHost(navController, startDestination = if (signedIn) DashboardRoute else LoginRoute) {
        composable<LoginRoute> {
            LoginScreen(onLoggedIn = {
                navController.navigate(DashboardRoute) { popUpTo(LoginRoute) { inclusive = true } }
            })
        }
        composable<DashboardRoute> {
            DashboardScreen(
                onOpenBookings = { status, todayOnly -> navController.navigate(BookingListRoute(status, todayOnly)) },
                onOpenBooking = { navController.navigate(BookingDetailRoute(it)) },
                onOpenMap = { navController.navigate(MapRoute) },
                onOpenCatalogue = onOpenCatalogue,
                onLoggedOut = { navController.navigate(LoginRoute) { popUpTo(0) { inclusive = true } } }
            )
        }
        composable<BookingListRoute> {
            BookingListScreen(
                onBack = navController::popBackStack,
                onOpenBooking = { navController.navigate(BookingDetailRoute(it)) }
            )
        }
        composable<BookingDetailRoute>(
            deepLinks = listOf(navDeepLink<BookingDetailRoute>(basePath = DEEP_LINK_BOOKINGS))
        ) {
            BookingDetailScreen(onBack = {
                if (!navController.popBackStack()) navController.navigate(DashboardRoute)
            })
        }
        composable<MapRoute> {
            MapScreen(
                onBack = navController::popBackStack,
                onOpenBooking = { navController.navigate(BookingDetailRoute(it)) }
            )
        }
    }
}
