package com.ronit.serveeasyops.core.error

import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus

/** Typed failures surfaced to the UI. Mapped from HTTP codes in the data layer. */
sealed class AppError(message: String? = null) : Exception(message) {
    data object Network : AppError("No connection")
    data object Unauthorized : AppError("Session expired")
    data object Forbidden : AppError("Role not allowed")
    data object NotFound : AppError("Not found")
    data class Conflict(val serverMessage: String?) : AppError(serverMessage)
    data class Validation(val serverMessage: String?) : AppError(serverMessage)
    data class InvalidTransition(val from: BookingStatus, val to: BookingStatus) : AppError("Cannot move booking from $from to $to")
    data class RoleNotAllowed(val role: Role, val to: BookingStatus) :
        AppError("Your role (${role.name.lowercase()}) cannot move a booking to ${to.name}. Ask an admin.")
    data class Server(val code: Int) : AppError("Server error $code")
    data class Unknown(val throwable: Throwable) : AppError(throwable.message)
}
