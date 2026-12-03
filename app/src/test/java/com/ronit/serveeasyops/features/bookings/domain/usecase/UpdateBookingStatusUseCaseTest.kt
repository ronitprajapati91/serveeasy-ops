package com.ronit.serveeasyops.features.bookings.domain.usecase

import com.ronit.serveeasyops.core.error.AppError
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import com.ronit.serveeasyops.testutil.booking
import com.ronit.serveeasyops.testutil.signedInAs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
class UpdateBookingStatusUseCaseTest {
    private val repository = mockk<BookingRepository>()
    private val useCase = UpdateBookingStatusUseCase(repository, signedInAs(Role.ADMIN))

    @Test
    fun `illegal transition never reaches the repository`() = runTest {
        val result = useCase(booking(status = BookingStatus.PENDING), BookingStatus.COMPLETED)

        assertTrue(result.exceptionOrNull() is AppError.InvalidTransition)
        coVerify(exactly = 0) { repository.updateStatus(any(), any()) }
    }

    @Test
    fun `legal transition is delegated`() = runTest {
        coEvery { repository.updateStatus("b-1", BookingStatus.CONFIRMED) } returns Result.success(Unit)

        val result = useCase(booking(status = BookingStatus.PENDING), BookingStatus.CONFIRMED)

        assertTrue(result.isSuccess)
        coVerify { repository.updateStatus("b-1", BookingStatus.CONFIRMED) }
    }

    @Test
    fun `staff cannot confirm even though the transition is valid`() = runTest {
        val staffUseCase = UpdateBookingStatusUseCase(repository, signedInAs(Role.STAFF))

        val result = staffUseCase(booking(status = BookingStatus.PENDING), BookingStatus.CONFIRMED)

        assertTrue(result.exceptionOrNull() is AppError.RoleNotAllowed)
        coVerify(exactly = 0) { repository.updateStatus(any(), any()) }
    }

    @Test
    fun `staff can start a confirmed job`() = runTest {
        coEvery { repository.updateStatus("b-1", BookingStatus.IN_PROGRESS) } returns Result.success(Unit)
        val staffUseCase = UpdateBookingStatusUseCase(repository, signedInAs(Role.STAFF))

        val result = staffUseCase(booking(status = BookingStatus.CONFIRMED), BookingStatus.IN_PROGRESS)

        assertTrue(result.isSuccess)
    }
}
