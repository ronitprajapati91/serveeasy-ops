package com.ronit.serveeasyops.core.push

import com.ronit.serveeasyops.core.push.dto.DeviceRequest
import retrofit2.http.Body
import retrofit2.http.POST
interface DeviceApi {
    @POST("devices")
    suspend fun registerDevice(@Body body: DeviceRequest)
}
