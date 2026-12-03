package com.ronit.serveeasyops.core.push.dto

import kotlinx.serialization.Serializable
@Serializable
data class DeviceRequest(val token: String, val platform: String = "android")
