package com.ronit.serveeasyops.testutil

import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.auth.domain.model.Session
import com.ronit.serveeasyops.features.auth.domain.model.User
import com.ronit.serveeasyops.features.auth.domain.repository.AuthRepository
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import kotlinx.coroutines.flow.flowOf
fun booking(id: String = "b-1", status: BookingStatus = BookingStatus.PENDING) = Booking(
    id = id,
    customerName = "John Smith",
    customerPhone = null,
    serviceId = "s-1",
    serviceName = "AC Repair",
    slotStart = Instant.parse("2026-12-01T04:00:00Z"),
    slotEnd = Instant.parse("2026-12-01T05:30:00Z"),
    address = "Thamel",
    lat = 27.71,
    lng = 85.31,
    notes = null,
    status = status
)

fun session(role: Role) = Session(
    accessToken = "token",
    expiresAtEpochMillis = 0L,
    user = User(id = "u-1", name = "Test User", email = "test@serveeasy.test", role = role)
)

/** AuthRepository that is signed in with [role]. */
fun signedInAs(role: Role): AuthRepository = mockk {
    every { session } returns flowOf(session(role))
}
