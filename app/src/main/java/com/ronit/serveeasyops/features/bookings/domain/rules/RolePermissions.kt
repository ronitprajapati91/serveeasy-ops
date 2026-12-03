package com.ronit.serveeasyops.features.bookings.domain.rules

import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
/**
 * Who may do what. Status rules ([BookingStatusTransitions]) say which moves exist;
 * these rules say which of them a role may make:
 *  - ADMIN runs the office: confirms, cancels, starts and completes any booking, and edits the catalogue.
 *  - STAFF are field technicians: they start and complete jobs, and can only view the catalogue.
 * The use case enforces this; the UI only uses it to hide buttons (and the server returns 403).
 */
object RolePermissions {
    private val staffTargets = setOf(BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED)

    fun canMoveBookingTo(role: Role, target: BookingStatus): Boolean = when (role) {
        Role.ADMIN -> true
        Role.STAFF -> target in staffTargets
        Role.CUSTOMER, Role.UNKNOWN -> false
    }

    fun canEditCatalogue(role: Role): Boolean = role == Role.ADMIN

    /** Next statuses that are valid for [from] and allowed for [role]. */
    fun allowedActions(from: BookingStatus, role: Role): Set<BookingStatus> =
        BookingStatusTransitions.allowedNext(from).filterTo(linkedSetOf()) { canMoveBookingTo(role, it) }
}
