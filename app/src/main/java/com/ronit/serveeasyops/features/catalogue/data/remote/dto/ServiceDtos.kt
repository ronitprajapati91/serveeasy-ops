package com.ronit.serveeasyops.features.catalogue.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
@Serializable
data class ServiceDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val price: Double,
    @SerialName("duration_minutes") val durationMinutes: Int,
    val active: Boolean
)

@Serializable
data class ActiveRequest(val active: Boolean)
