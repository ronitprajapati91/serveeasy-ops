package com.ronit.serveeasyops.features.bookings.domain.usecase

import com.ronit.serveeasyops.core.error.AppError
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.auth.domain.repository.AuthRepository
import com.ronit.serveeasyops.features.bookings.domain.model.Booking
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import com.ronit.serveeasyops.features.bookings.domain.rules.BookingStatusTransitions
import com.ronit.serveeasyops.features.bookings.domain.rules.RolePermissions
import javax.inject.Inject
import kotlinx.coroutines.flow.first
/** Enforces the status rules (3.3) and the role rules, so a leaked button can't bypass either. */
class UpdateBookingStatusUseCase @Inject constructor(
    private val repository: BookingRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(booking: Booking, newStatus: BookingStatus): Result<Unit> {
        if (!BookingStatusTransitions.isAllowed(booking.status, newStatus)) {
            return Result.failure(AppError.InvalidTransition(booking.status, newStatus))
        }
        val role = authRepository.session.first()?.user?.role ?: Role.UNKNOWN
        if (!RolePermissions.canMoveBookingTo(role, newStatus)) {
            return Result.failure(AppError.RoleNotAllowed(role, newStatus))
        }
        return repository.updateStatus(booking.id, newStatus)
    }
}
