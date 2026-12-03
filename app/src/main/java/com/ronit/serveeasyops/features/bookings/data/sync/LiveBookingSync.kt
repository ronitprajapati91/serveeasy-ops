package com.ronit.serveeasyops.features.bookings.data.sync

import com.ronit.serveeasyops.core.common.ApplicationScope
import com.ronit.serveeasyops.core.network.ConnectivityObserver
import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import com.ronit.serveeasyops.features.bookings.data.local.dao.BookingDao
import com.ronit.serveeasyops.features.bookings.data.local.dao.PendingStatusChangeDao
import com.ronit.serveeasyops.features.bookings.data.mapper.historyEntities
import com.ronit.serveeasyops.features.bookings.data.mapper.toEntity
import com.ronit.serveeasyops.features.bookings.data.remote.websocket.BookingSocketClient
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
/**
 * Keeps the WebSocket open while signed in and online, and writes every event into Room.
 * Screens never talk to the socket; they just observe Room.
 */
@Singleton
class LiveBookingSync @Inject constructor(
    @ApplicationScope private val scope: CoroutineScope,
    private val socket: BookingSocketClient,
    private val tokenStorage: TokenStorage,
    private val connectivity: ConnectivityObserver,
    private val bookingDao: BookingDao,
    private val pendingDao: PendingStatusChangeDao
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        scope.launch {
            combine(tokenStorage.session, connectivity.isOnline) { session, online -> session != null && online }
                .distinctUntilChanged()
                .flatMapLatest { active -> if (active) socket.events() else emptyFlow() }
                .collect { event ->
                    // A local unsent change wins until the worker resolves it.
                    if (pendingDao.get(event.booking.id) == null) {
                        bookingDao.replaceWithHistory(event.booking.toEntity(), event.booking.historyEntities())
                    }
                }
        }
    }
}
