package com.ronit.serveeasyops.features.bookings.data.sync

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
/** [reason] is user-facing text, e.g. "This booking no longer exists." */
data class SyncConflict(val bookingId: String, val attemptedStatus: String, val reason: String)

/** Worker -> UI channel for rejected changes (400/404/409), shown as a snackbar. */
@Singleton
class SyncConflicts @Inject constructor() {
    private val _events = MutableSharedFlow<SyncConflict>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<SyncConflict> = _events.asSharedFlow()

    fun emit(conflict: SyncConflict) {
        _events.tryEmit(conflict)
    }
}
