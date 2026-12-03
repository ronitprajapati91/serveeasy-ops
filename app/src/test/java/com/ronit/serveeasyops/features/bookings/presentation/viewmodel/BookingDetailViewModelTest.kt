package com.ronit.serveeasyops.features.bookings.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.bookings.data.sync.SyncConflicts
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
import com.ronit.serveeasyops.features.bookings.domain.repository.BookingRepository
import com.ronit.serveeasyops.features.bookings.domain.usecase.UpdateBookingStatusUseCase
import com.ronit.serveeasyops.testutil.MainDispatcherRule
import com.ronit.serveeasyops.testutil.booking
import com.ronit.serveeasyops.testutil.signedInAs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
class BookingDetailViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val bookingFlow = MutableStateFlow(booking(status = BookingStatus.CONFIRMED))
    private val repository = mockk<BookingRepository> {
        every { observeBooking("b-1") } returns bookingFlow
        coEvery { refreshBooking("b-1") } returns Result.success(Unit)
    }

    // Type-safe nav args (toRoute) are read from SavedStateHandle by field name.
    private fun viewModel(role: Role = Role.ADMIN): BookingDetailViewModel {
        val auth = signedInAs(role)
        return BookingDetailViewModel(
            SavedStateHandle(mapOf("id" to "b-1")),
            repository,
            UpdateBookingStatusUseCase(repository, auth),
            auth,
            SyncConflicts()
        )
    }

    @Test
    fun `only allowed actions are exposed`() = runTest {
        viewModel().state.test {
            val content = awaitItem() as BookingDetailUiState.Content
            assertEquals(setOf(BookingStatus.IN_PROGRESS, BookingStatus.CANCELLED), content.allowedActions.toSet())
        }
    }

    @Test
    fun `staff only see the start action on a confirmed booking`() = runTest {
        viewModel(Role.STAFF).state.test {
            val content = awaitItem() as BookingDetailUiState.Content
            assertEquals(listOf(BookingStatus.IN_PROGRESS), content.allowedActions)
        }
    }

    @Test
    fun `actions follow live status changes`() = runTest {
        viewModel().state.test {
            awaitItem()
            bookingFlow.value = booking(status = BookingStatus.IN_PROGRESS)
            val content = awaitItem() as BookingDetailUiState.Content
            assertEquals(listOf(BookingStatus.COMPLETED), content.allowedActions)
        }
    }
}
