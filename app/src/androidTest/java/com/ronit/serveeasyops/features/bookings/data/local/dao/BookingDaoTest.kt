package com.ronit.serveeasyops.features.bookings.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.ronit.serveeasyops.core.database.AppDatabase
import com.ronit.serveeasyops.features.bookings.data.local.entity.BookingEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class BookingDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    private fun entity(id: String, status: String, start: Long) = BookingEntity(
        id = id, customerName = "C $id", customerPhone = null, serviceId = "s", serviceName = "S",
        slotStart = start, slotEnd = start + 1, address = "A", lat = 0.0, lng = 0.0, notes = null,
        status = status, updatedAt = 0
    )

    @Test
    fun countsByStatusWithinRange() = runTest {
        val dao = db.bookingDao()
        dao.upsert(
            listOf(
                entity("1", "PENDING", 100),
                entity("2", "PENDING", 150),
                entity("3", "CONFIRMED", 120),
                entity("4", "PENDING", 999) // outside range
            )
        )
        dao.observeCountsBetween(0, 500).test {
            val counts = awaitItem().associate { it.status to it.count }
            assertEquals(2, counts["PENDING"])
            assertEquals(1, counts["CONFIRMED"])
        }
    }

    @Test
    fun updateStatusMarksPendingSync() = runTest {
        val dao = db.bookingDao()
        dao.upsert(listOf(entity("1", "PENDING", 100)))
        dao.updateStatus("1", "CONFIRMED", pendingSync = true)
        val row = dao.get("1")!!
        assertEquals("CONFIRMED", row.status)
        assertEquals(true, row.pendingSync)
    }
}
