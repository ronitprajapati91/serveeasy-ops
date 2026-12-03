package com.ronit.serveeasyops.features.bookings.presentation.state

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test
class DateRangeTest {
    private val zone = ZoneId.systemDefault()

    private fun utc(date: LocalDate) = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun local(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `picker range becomes local days with exclusive end`() {
        val (from, to) = DateRange.fromPicker(utc(LocalDate.of(2026, 12, 1)), utc(LocalDate.of(2026, 12, 3)))
        assertEquals(local(LocalDate.of(2026, 12, 1)), from)
        assertEquals(local(LocalDate.of(2026, 12, 4)), to)
    }

    @Test
    fun `single picked day covers that whole day`() {
        val (from, to) = DateRange.fromPicker(utc(LocalDate.of(2026, 12, 1)), null)
        assertEquals(local(LocalDate.of(2026, 12, 2)) - from, to - from)
    }

    @Test
    fun `filter range round trips back to the picker`() {
        val picked = utc(LocalDate.of(2026, 12, 1)) to utc(LocalDate.of(2026, 12, 3))
        val (from, to) = DateRange.fromPicker(picked.first, picked.second)
        assertEquals(picked, DateRange.toPicker(from, to))
    }

    @Test
    fun `labels`() {
        val (from, to) = DateRange.today()
        assertEquals("Today", DateRange.label(from, to))
        assertEquals("Any date", DateRange.label(null, null))
        val (f, t) = DateRange.fromPicker(utc(LocalDate.of(2026, 12, 1)), utc(LocalDate.of(2026, 12, 3)))
        assertEquals("1 Dec – 3 Dec", DateRange.label(f, t))
    }
}
