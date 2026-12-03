package com.ronit.serveeasyops.features.bookings.domain.rules

import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.CANCELLED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.COMPLETED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.CONFIRMED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.IN_PROGRESS
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.PENDING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class BookingStatusTransitionsTest {
    @Test
    fun `pending can be confirmed or cancelled`() {
        assertEquals(setOf(CONFIRMED, CANCELLED), BookingStatusTransitions.allowedNext(PENDING))
    }

    @Test
    fun `confirmed can start or be cancelled`() {
        assertEquals(setOf(IN_PROGRESS, CANCELLED), BookingStatusTransitions.allowedNext(CONFIRMED))
    }

    @Test
    fun `in progress can only complete`() {
        assertEquals(setOf(COMPLETED), BookingStatusTransitions.allowedNext(IN_PROGRESS))
    }

    @Test
    fun `final states allow nothing`() {
        assertTrue(BookingStatusTransitions.allowedNext(COMPLETED).isEmpty())
        assertTrue(BookingStatusTransitions.allowedNext(CANCELLED).isEmpty())
    }

    @Test
    fun `skipping steps is rejected`() {
        assertFalse(BookingStatusTransitions.isAllowed(PENDING, IN_PROGRESS))
        assertFalse(BookingStatusTransitions.isAllowed(PENDING, COMPLETED))
        assertFalse(BookingStatusTransitions.isAllowed(IN_PROGRESS, CANCELLED))
    }

    @Test
    fun `no status can transition to itself`() {
        BookingStatus.entries.forEach { assertFalse(BookingStatusTransitions.isAllowed(it, it)) }
    }

    @Test
    fun `every status has a rule`() {
        BookingStatus.entries.forEach { BookingStatusTransitions.allowedNext(it) }
    }
}
