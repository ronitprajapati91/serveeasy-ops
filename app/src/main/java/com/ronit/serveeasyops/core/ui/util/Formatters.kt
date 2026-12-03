package com.ronit.serveeasyops.core.ui.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
private val slotFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
private val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

fun Instant.formatSlot(): String = slotFormatter.format(atZone(ZoneId.systemDefault()))

fun Instant.formatTime(): String = timeFormatter.format(atZone(ZoneId.systemDefault()))

private val shortSlotFormatter = DateTimeFormatter.ofPattern("EEE d MMM · h:mm a")

/** Compact form for list rows, e.g. "Tue 1 Dec · 8:00 AM". */
fun Instant.formatShortSlot(): String = shortSlotFormatter.format(atZone(ZoneId.systemDefault()))
