package com.ronit.serveeasyops.features.auth.data.remote

import com.ronit.serveeasyops.features.auth.data.remote.dto.LoginRequest
import com.ronit.serveeasyops.features.auth.data.remote.dto.LoginResponse
import retrofit2.http.Body
import retrofit2.http.POST
interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse
}
