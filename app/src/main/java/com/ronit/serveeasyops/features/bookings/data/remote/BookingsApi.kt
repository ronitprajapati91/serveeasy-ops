package com.ronit.serveeasyops.features.bookings.data.remote

import com.ronit.serveeasyops.core.network.dto.PagedResponse
import com.ronit.serveeasyops.features.bookings.data.remote.dto.BookingDto
import com.ronit.serveeasyops.features.bookings.data.remote.dto.LocationRequest
import com.ronit.serveeasyops.features.bookings.data.remote.dto.StatusUpdateRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
interface BookingsApi {
    @GET("admin/bookings")
    suspend fun bookings(
        @Query("status") status: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("q") query: String? = null,
        @Query("page") page: Int = 1
    ): PagedResponse<BookingDto>

    @GET("admin/bookings/{id}")
    suspend fun booking(@Path("id") id: String): BookingDto

    @PATCH("admin/bookings/{id}/status")
    suspend fun updateStatus(@Path("id") id: String, @Body body: StatusUpdateRequest): BookingDto

    @POST("staff/location")
    suspend fun sendLocation(@Body body: LocationRequest)
}
