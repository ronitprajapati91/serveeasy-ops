package com.ronit.serveeasyops.navigation

import kotlinx.serialization.Serializable
@Serializable object LoginRoute

@Serializable object DashboardRoute

/** [todayOnly] pre-sets the date filter to today, e.g. when opened from a dashboard count card. */
@Serializable data class BookingListRoute(val status: String? = null, val todayOnly: Boolean = false)

@Serializable data class BookingDetailRoute(val id: String)

@Serializable object MapRoute

const val DEEP_LINK_BOOKINGS = "serveeasy-ops://bookings"
