package com.ronit.serveeasyops.features.bookings.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ronit.serveeasyops.features.bookings.domain.model.BookingStatus
fun BookingStatus.color(): Color = when (this) {
    BookingStatus.PENDING -> Color(0xFFE09A00)
    BookingStatus.CONFIRMED -> Color(0xFF1E88E5)
    BookingStatus.IN_PROGRESS -> Color(0xFF8E24AA)
    BookingStatus.COMPLETED -> Color(0xFF2E9D48)
    BookingStatus.CANCELLED -> Color(0xFFE53935)
}

fun BookingStatus.icon(): ImageVector = when (this) {
    BookingStatus.PENDING -> Icons.Filled.Schedule
    BookingStatus.CONFIRMED -> Icons.Filled.EventAvailable
    BookingStatus.IN_PROGRESS -> Icons.Filled.Engineering
    BookingStatus.COMPLETED -> Icons.Filled.CheckCircle
    BookingStatus.CANCELLED -> Icons.Filled.Cancel
}

fun BookingStatus.label(): String = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

/** Verb shown on the button that moves a booking to this status. */
fun BookingStatus.actionLabel(): String = when (this) {
    BookingStatus.PENDING -> "Mark pending"
    BookingStatus.CONFIRMED -> "Confirm"
    BookingStatus.IN_PROGRESS -> "Start job"
    BookingStatus.COMPLETED -> "Complete job"
    BookingStatus.CANCELLED -> "Cancel booking"
}

/** Hue used by Google Maps BitmapDescriptorFactory.defaultMarker(hue). */
fun BookingStatus.markerHue(): Float = when (this) {
    BookingStatus.PENDING -> 45f
    BookingStatus.CONFIRMED -> 210f
    BookingStatus.IN_PROGRESS -> 285f
    BookingStatus.COMPLETED -> 120f
    BookingStatus.CANCELLED -> 0f
}

/** Tinted pill with a coloured dot; not clickable (it is a label, not an action). */
@Composable
fun StatusChip(status: BookingStatus, modifier: Modifier = Modifier) {
    val color = status.color()
    Surface(color = color.copy(alpha = 0.14f), shape = CircleShape, modifier = modifier) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(status.label(), color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}
