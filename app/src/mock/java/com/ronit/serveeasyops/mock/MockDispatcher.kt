package com.ronit.serveeasyops.mock

import com.ronit.serveeasyops.core.network.dto.ErrorDto
import com.ronit.serveeasyops.core.network.dto.PagedResponse
import com.ronit.serveeasyops.features.auth.data.remote.dto.LoginRequest
import com.ronit.serveeasyops.features.auth.data.remote.dto.LoginResponse
import com.ronit.serveeasyops.features.auth.data.remote.dto.UserDto
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.bookings.data.remote.dto.BookingDto
import com.ronit.serveeasyops.features.bookings.data.remote.dto.BookingSocketEvent
import com.ronit.serveeasyops.features.bookings.data.remote.dto.StatusHistoryDto
import com.ronit.serveeasyops.features.bookings.data.remote.dto.StatusUpdateRequest
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.rules.BookingStatusTransitions
import com.ronit.serveeasyops.features.bookings.domain.rules.RolePermissions
import com.ronit.serveeasyops.features.catalogue.data.remote.dto.ActiveRequest
import com.ronit.serveeasyops.features.catalogue.data.remote.dto.ServiceDto
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.serialization.json.Json
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
/**
 * Routes requests for the mock backend.
 *
 * Error simulation:
 *  - wrong password -> 400, CUSTOMER role -> 403, missing/unknown token -> 401
 *  - unknown id -> 404, invalid or stale status transition -> 409
 *  - STAFF confirming/cancelling a booking or editing a service -> 403
 *  - header `X-Mock-Fail: 500` (or customer name "boom") -> 500
 * WebSocket: every 45s a random new booking or status change is pushed to connected clients.
 */
class MockDispatcher(private val db: MockDatabase) : Dispatcher() {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val sockets = CopyOnWriteArraySet<WebSocket>()
    private val ticker = Executors.newSingleThreadScheduledExecutor()

    init {
        ticker.scheduleWithFixedDelay(::pushRandomEvent, 45, 45, TimeUnit.SECONDS)
    }

    override fun dispatch(request: RecordedRequest): MockResponse {
        val url = request.url
        val path = url.encodedPath
        val method = request.method
        if (request.headers["X-Mock-Fail"] == "500") return error(500, "Simulated server error")

        if (method == "POST" && path == "/auth/login") return login(request)

        val userId = request.headers["Authorization"]?.removePrefix("Bearer ")?.let(::userIdFromToken)
            ?: return error(401, "Missing or invalid token")
        val role = db.users.first { it.id == userId }.role

        return when {
            path == "/ws/admin/bookings" -> webSocket()
            method == "GET" && path == "/admin/bookings" -> listBookings(request)
            method == "GET" && path.matches(Regex("/admin/bookings/[^/]+")) ->
                db.bookings[path.substringAfterLast('/')]?.let(::ok) ?: error(404, "Booking not found")
            method == "PATCH" && path.matches(Regex("/admin/bookings/[^/]+/status")) ->
                updateStatus(path.split('/')[3], request, userId, role)
            method == "POST" && path == "/staff/location" -> MockResponse.Builder().code(204).build()
            method == "POST" && path == "/devices" -> MockResponse.Builder().code(204).build()
            method == "GET" && path == "/services" -> listServices(request)
            method == "POST" && path == "/services" -> saveService(request, null, role)
            method == "PUT" && path.matches(Regex("/services/[^/]+")) -> saveService(request, path.substringAfterLast('/'), role)
            method == "PATCH" && path.matches(Regex("/services/[^/]+/active")) -> setActive(path.split('/')[2], request, role)
            else -> error(404, "No route for $method $path")
        }
    }

    private fun login(request: RecordedRequest): MockResponse {
        val body = runCatching { json.decodeFromString<LoginRequest>(request.bodyText()) }
            .getOrElse { return error(400, "Malformed body") }
        val user = db.users.firstOrNull { it.email.equals(body.email, ignoreCase = true) }
        if (user == null || user.password != body.password) return error(400, "Invalid email or password")
        if (user.role != "ADMIN" && user.role != "STAFF") return error(403, "Role ${user.role} cannot use the ops app")
        // Stateless token "mock.<userId>.<nonce>": stays valid after the app (and this
        // in-memory server) restarts, like a real JWT would until it expires.
        val token = "mock.${user.id}.${UUID.randomUUID()}"
        return ok(LoginResponse(token, 3600, UserDto(user.id, user.name, user.email, user.role)))
    }

    private fun listBookings(request: RecordedRequest): MockResponse {
        val url = request.url
        val status = url.queryParameter("status")?.takeIf { it.isNotBlank() }
        val from = url.queryParameter("from")?.takeIf { it.isNotBlank() }?.let(Instant::parse)
        val to = url.queryParameter("to")?.takeIf { it.isNotBlank() }?.let(Instant::parse)
        val q = url.queryParameter("q").orEmpty()
        if (q.equals("boom", ignoreCase = true)) return error(500, "Simulated server error")
        val page = url.queryParameter("page")?.toIntOrNull() ?: 1
        val filtered = db.bookings.values
            .filter { status == null || it.status == status }
            .filter { from == null || !Instant.parse(it.slotStart).isBefore(from) }
            .filter { to == null || Instant.parse(it.slotStart).isBefore(to) }
            .filter { q.isBlank() || it.customerName.contains(q, ignoreCase = true) }
            .sortedBy { it.slotStart }
        return ok(paged(filtered, page))
    }

    private fun updateStatus(id: String, request: RecordedRequest, userId: String, role: String): MockResponse {
        val booking = db.bookings[id] ?: return error(404, "Booking not found")
        val target = runCatching { json.decodeFromString<StatusUpdateRequest>(request.bodyText()).status }
            .mapCatching { BookingStatus.valueOf(it) }
            .getOrElse { return error(400, "Unknown status") }
        val current = BookingStatus.valueOf(booking.status)
        if (!BookingStatusTransitions.isAllowed(current, target)) {
            return error(409, "Booking is $current, cannot move to $target")
        }
        // Same role rules as the app's domain layer: STAFF may only start and complete jobs.
        if (!RolePermissions.canMoveBookingTo(Role.valueOf(role), target)) {
            return error(403, "Only admins can confirm or cancel bookings")
        }
        val now = Instant.now().toString()
        val updated = booking.copy(
            status = target.name,
            updatedAt = now,
            history = booking.history + StatusHistoryDto(target.name, now, userId)
        )
        db.bookings[id] = updated
        broadcast(BookingSocketEvent("booking_status_changed", updated))
        return ok(updated)
    }

    private fun listServices(request: RecordedRequest): MockResponse {
        val q = request.url.queryParameter("q").orEmpty()
        val page = request.url.queryParameter("page")?.toIntOrNull() ?: 1
        val items = db.services.values.filter { q.isBlank() || it.name.contains(q, ignoreCase = true) }.sortedBy { it.name }
        return ok(paged(items, page))
    }

    private fun saveService(request: RecordedRequest, id: String?, role: String): MockResponse {
        if (role != "ADMIN") return error(403, "Only admins can edit services")
        val body = runCatching { json.decodeFromString<ServiceDto>(request.bodyText()) }
            .getOrElse { return error(400, "Malformed service") }
        if (body.name.isBlank() || body.price <= 0 || body.durationMinutes <= 0) return error(400, "Invalid service fields")
        if (id != null && !db.services.containsKey(id)) return error(404, "Service not found")
        val saved = body.copy(id = id ?: "s-${UUID.randomUUID().toString().take(6)}")
        db.services[saved.id] = saved
        return ok(saved)
    }

    private fun setActive(id: String, request: RecordedRequest, role: String): MockResponse {
        if (role != "ADMIN") return error(403, "Only admins can change services")
        val service = db.services[id] ?: return error(404, "Service not found")
        val active = runCatching { json.decodeFromString<ActiveRequest>(request.bodyText()).active }
            .getOrElse { return error(400, "Malformed body") }
        return ok(service.copy(active = active).also { db.services[id] = it })
    }

    // --- WebSocket -------------------------------------------------------------------------

    private fun webSocket(): MockResponse = MockResponse.Builder()
        .webSocketUpgrade(
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    sockets += webSocket
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    sockets -= webSocket
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    sockets -= webSocket
                }
            }
        )
        .build()

    private fun pushRandomEvent() {
        if (sockets.isEmpty()) return
        // Only realistic changes: anyone can confirm or cancel, but only today's jobs start or finish.
        fun realisticNext(b: BookingDto) = BookingStatusTransitions.allowedNext(BookingStatus.valueOf(b.status))
            .filter { it == BookingStatus.CONFIRMED || it == BookingStatus.CANCELLED || db.isToday(b) }
        val open = db.bookings.values.filter { realisticNext(it).isNotEmpty() }
        val event = if (Random.nextBoolean() || open.isEmpty()) {
            val start = Instant.now().plus(Random.nextLong(1, 8), ChronoUnit.HOURS)
            db.newBooking(seed = Random.nextInt(1000), start = start).also { db.bookings[it.id] = it }
                .let { BookingSocketEvent("booking_created", it) }
        } else {
            val b = open.random()
            val next = realisticNext(b).random()
            val now = Instant.now().toString()
            val by = if (next == BookingStatus.CANCELLED) "customer" else "system"
            b.copy(status = next.name, updatedAt = now, history = b.history + StatusHistoryDto(next.name, now, by))
                .also { db.bookings[it.id] = it }
                .let { BookingSocketEvent("booking_status_changed", it) }
        }
        broadcast(event)
    }

    private fun broadcast(event: BookingSocketEvent) {
        val text = json.encodeToString(BookingSocketEvent.serializer(), event)
        sockets.forEach { it.send(text) }
    }

    // --- helpers -----------------------------------------------------------------------------

    private fun <T> paged(items: List<T>, page: Int, size: Int = 20): PagedResponse<T> {
        val totalPages = maxOf(1, (items.size + size - 1) / size)
        return PagedResponse(items.drop((page - 1) * size).take(size), page, totalPages)
    }

    private inline fun <reified T> ok(body: T): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json")
        .body(json.encodeToString(body))
        .build()

    private fun error(code: Int, message: String): MockResponse = MockResponse.Builder()
        .code(code)
        .addHeader("Content-Type", "application/json")
        .body(json.encodeToString(ErrorDto(code.toString(), message)))
        .build()

    private fun userIdFromToken(token: String): String? {
        val parts = token.split('.')
        if (parts.size != 3 || parts[0] != "mock") return null
        return parts[1].takeIf { id -> db.users.any { it.id == id } }
    }

    private fun RecordedRequest.bodyText(): String = body?.utf8().orEmpty()
}
