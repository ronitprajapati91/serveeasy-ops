package com.ronit.serveeasyops.features.bookings.domain.rules

import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.CANCELLED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.COMPLETED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.CONFIRMED
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.IN_PROGRESS
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus.PENDING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class RolePermissionsTest {
    @Test
    fun `admin gets every valid action`() {
        assertEquals(setOf(CONFIRMED, CANCELLED), RolePermissions.allowedActions(PENDING, Role.ADMIN))
        assertEquals(setOf(IN_PROGRESS, CANCELLED), RolePermissions.allowedActions(CONFIRMED, Role.ADMIN))
        assertEquals(setOf(COMPLETED), RolePermissions.allowedActions(IN_PROGRESS, Role.ADMIN))
    }

    @Test
    fun `staff can only start and complete jobs`() {
        assertEquals(emptySet<Any>(), RolePermissions.allowedActions(PENDING, Role.STAFF))
        assertEquals(setOf(IN_PROGRESS), RolePermissions.allowedActions(CONFIRMED, Role.STAFF))
        assertEquals(setOf(COMPLETED), RolePermissions.allowedActions(IN_PROGRESS, Role.STAFF))
    }

    @Test
    fun `role rules never widen the status rules`() {
        // Even an admin cannot skip steps.
        assertFalse(IN_PROGRESS in RolePermissions.allowedActions(PENDING, Role.ADMIN))
        assertTrue(RolePermissions.allowedActions(COMPLETED, Role.ADMIN).isEmpty())
    }

    @Test
    fun `other roles can do nothing`() {
        listOf(Role.CUSTOMER, Role.UNKNOWN).forEach { role ->
            assertTrue(RolePermissions.allowedActions(PENDING, role).isEmpty())
            assertTrue(RolePermissions.allowedActions(CONFIRMED, role).isEmpty())
        }
    }

    @Test
    fun `only admins edit the catalogue`() {
        assertTrue(RolePermissions.canEditCatalogue(Role.ADMIN))
        assertFalse(RolePermissions.canEditCatalogue(Role.STAFF))
    }
}
