package com.ronit.serveeasyops.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
@Serializable
data class PagedResponse<T>(val data: List<T>, val page: Int, @SerialName("total_pages") val totalPages: Int)

@Serializable
data class ErrorDto(val code: String? = null, val message: String? = null)
