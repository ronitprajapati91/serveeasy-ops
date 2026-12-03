package com.ronit.serveeasyops.features.bookings.presentation.state

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
/**
 * Converts between the list's date filter (local start-of-day millis, end exclusive, matching
 * BookingDao's `slotStart >= from AND slotStart < to`) and DateRangePicker's UTC-midnight millis.
 */
object DateRange {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val labelFormat = DateTimeFormatter.ofPattern("d MMM")

    fun today(): Pair<Long, Long> = LocalDate.now(zone).let { it.startMillis() to it.plusDays(1).startMillis() }

    /** Picker selection (UTC midnight, both days inclusive) -> filter range. */
    fun fromPicker(startUtc: Long, endUtc: Long?): Pair<Long, Long> {
        val start = startUtc.utcDate()
        val end = endUtc?.utcDate() ?: start
        return start.startMillis() to end.plusDays(1).startMillis()
    }

    /** Filter range -> picker selection. */
    fun toPicker(from: Long?, to: Long?): Pair<Long?, Long?> = from?.localDate()?.utcMillis() to to?.localDate()?.minusDays(1)?.utcMillis()

    fun label(from: Long?, to: Long?): String {
        if (from == null || to == null) return "Any date"
        if (from to to == today()) return "Today"
        val first = from.localDate()
        val last = to.localDate().minusDays(1)
        return if (first == last) first.format(labelFormat) else "${first.format(labelFormat)} – ${last.format(labelFormat)}"
    }

    private fun LocalDate.startMillis() = atStartOfDay(zone).toInstant().toEpochMilli()

    private fun LocalDate.utcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun Long.utcDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

    private fun Long.localDate() = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
}
