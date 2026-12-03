package com.ronit.serveeasyops.features.bookings.presentation.screen

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
class BookingDetailContentTest {
    @get:Rule val compose = createComposeRule()

    private val booking = Booking(
        id = "b-1", customerName = "John Smith", customerPhone = null, serviceId = "s-1", serviceName = "AC Repair",
        slotStart = Instant.EPOCH, slotEnd = Instant.EPOCH, address = "Thamel", lat = 0.0, lng = 0.0,
        notes = null, status = BookingStatus.PENDING
    )

    @Test
    fun showsOnlyAllowedActions() {
        var clicked: BookingStatus? = null
        compose.setContent {
            BookingDetailContent(
                booking = booking,
                actions = listOf(BookingStatus.CONFIRMED, BookingStatus.CANCELLED),
                updating = false,
                onAction = { clicked = it },
                onStopSharing = {}
            )
        }
        compose.onAllNodesWithText("Completed").assertCountEquals(0)
        compose.onNodeWithText("Confirm").performClick()
        assertEquals(BookingStatus.CONFIRMED, clicked)
    }
}
