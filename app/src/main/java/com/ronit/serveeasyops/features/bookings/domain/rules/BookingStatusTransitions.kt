package com.ronit.serveeasyops.features.bookings.domain.rules

import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.CANCELLED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.COMPLETED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.CONFIRMED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.IN_PROGRESS
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.PENDING
/**
 * Single source of truth for the booking state machine (assessment section 3.3).
 * The UI asks [allowedNext] to decide which buttons to show; the use case calls
 * [requireAllowed] so an illegal transition is rejected even if a button leaks through.
 */
object BookingStatusTransitions {
    private val rules: Map<BookingStatus, Set<BookingStatus>> = mapOf(
        PENDING to setOf(CONFIRMED, CANCELLED),
        CONFIRMED to setOf(IN_PROGRESS, CANCELLED),
        IN_PROGRESS to setOf(COMPLETED),
        COMPLETED to emptySet(),
        CANCELLED to emptySet()
    )

    fun allowedNext(from: BookingStatus): Set<BookingStatus> = rules.getValue(from)

    fun isAllowed(from: BookingStatus, to: BookingStatus): Boolean = to in allowedNext(from)
}
