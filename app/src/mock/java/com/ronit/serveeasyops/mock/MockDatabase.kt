package com.ronit.serveeasyops.mock

import com.ronit.serveeasyops.features.bookings.data.remote.dto.BookingDto
import com.ronit.serveeasyops.features.bookings.data.remote.dto.StatusHistoryDto
import com.ronit.serveeasyops.features.catalogue.data.remote.dto.ServiceDto
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
/** In-memory data for the mock backend. Seeded with bookings around today in Kathmandu. */
class MockDatabase {
    data class MockUser(val id: String, val name: String, val email: String, val password: String, val role: String)

    val users = listOf(
        MockUser("u-admin", "Alice Admin", "admin@serveeasy.test", "Admin@123", "ADMIN"),
        MockUser("u-staff", "Sam Staff", "staff@serveeasy.test", "Staff@123", "STAFF"),
        MockUser("u-cust", "Chris Customer", "customer@serveeasy.test", "Customer@123", "CUSTOMER")
    )

    val services = ConcurrentHashMap<String, ServiceDto>().apply {
        listOf(
            ServiceDto("s-1", "AC Repair", "Split and window AC servicing", 2500.0, 90, true),
            ServiceDto("s-2", "Plumbing", "Leaks, taps and fittings", 1200.0, 60, true),
            ServiceDto("s-3", "Deep Cleaning", "Full home deep clean", 6000.0, 240, true),
            ServiceDto("s-4", "Electrician", "Wiring and fixtures", 1500.0, 60, true),
            ServiceDto("s-5", "Pest Control", "Cockroach and termite treatment", 3500.0, 120, false)
        ).forEach { put(it.id, it) }
    }

    val bookings = ConcurrentHashMap<String, BookingDto>()

    private val customers = listOf(
        "John Smith", "Emma Johnson", "Oliver Brown", "Sophia Williams", "James Taylor",
        "Olivia Davies", "William Wilson", "Ava Thomas", "Henry Clarke", "Grace Walker"
    )
    private val places = listOf(
        Triple("Thamel, Kathmandu", 27.7154, 85.3123),
        Triple("Baneshwor, Kathmandu", 27.6915, 85.3420),
        Triple("Patan Durbar Square, Lalitpur", 27.6727, 85.3253),
        Triple("Boudha, Kathmandu", 27.7215, 85.3620),
        Triple("Kalanki, Kathmandu", 27.6935, 85.2814),
        Triple("Jawalakhel, Lalitpur", 27.6726, 85.3137),
        Triple("Maharajgunj, Kathmandu", 27.7369, 85.3304),
        Triple("Bhaktapur Durbar Square", 27.6720, 85.4280)
    )

    // Statuses that make sense for the booking's day: past work is closed, only today's jobs
    // can be underway, and future jobs can only be waiting, scheduled or called off.
    private val pastStatuses = listOf("COMPLETED", "COMPLETED", "CANCELLED")
    private val todayStatuses = listOf("PENDING", "CONFIRMED", "IN_PROGRESS", "COMPLETED")
    private val futureStatuses = listOf("PENDING", "CONFIRMED", "PENDING", "CANCELLED")

    private val zone = ZoneId.of("Asia/Kathmandu")

    init {
        val today = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        repeat(40) { i ->
            val dayOffset = (i % 5) - 1L // yesterday .. +3 days
            val start = today.plus(dayOffset, ChronoUnit.DAYS).plus(8L + (i / 5), ChronoUnit.HOURS) // 8 AM..3 PM, one slot per hour per day
            val choices = when {
                dayOffset < 0 -> pastStatuses
                dayOffset == 0L -> todayStatuses
                else -> futureStatuses
            }
            bookings["b-${100 + i}"] = newBooking("b-${100 + i}", i, start, choices[(i / 5) % choices.size])
        }
    }

    fun isToday(booking: BookingDto): Boolean = Instant.parse(booking.slotStart).atZone(zone).toLocalDate() == LocalDate.now(zone)

    fun newBooking(
        id: String = "b-${UUID.randomUUID().toString().take(6)}",
        seed: Int,
        start: Instant,
        status: String = "PENDING"
    ): BookingDto {
        // Bookings on the same day share seed % 5, so mix in seed / 5 to vary who, what and where.
        // (7 is coprime with 10 customers and 8 places, so a day's 8 bookings are all different.)
        val mix = seed + 2 * (seed / 5)
        val service = services.values.sortedBy { it.id }[mix % services.size]
        val place = places[mix % places.size]
        val now = Instant.now().toString()
        return BookingDto(
            id = id,
            customerName = customers[mix % customers.size],
            customerPhone = "+97798${(10000000 + seed * 7919) % 100000000}",
            serviceId = service.id,
            serviceName = service.name,
            slotStart = start.toString(),
            slotEnd = start.plus(service.durationMinutes.toLong(), ChronoUnit.MINUTES).toString(),
            address = place.first,
            lat = place.second + (seed % 7) * 0.0012,
            lng = place.third + (seed % 5) * 0.0015,
            notes = if (seed % 3 == 0) "Call before arriving" else null,
            status = status,
            updatedAt = now,
            history = listOf(StatusHistoryDto(status, now, "system"))
        )
    }
}
