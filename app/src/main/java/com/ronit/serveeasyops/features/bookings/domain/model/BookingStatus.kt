package com.ronit.serveeasyops.features.bookings.domain.model

enum class BookingStatus {
    PENDING,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
    ;

    val isFinal: Boolean get() = this == COMPLETED || this == CANCELLED
}
