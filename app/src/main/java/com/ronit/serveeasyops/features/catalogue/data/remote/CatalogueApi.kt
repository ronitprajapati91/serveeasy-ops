package com.ronit.serveeasyops.features.catalogue.data.remote

import com.ronit.serveeasyops.core.network.dto.PagedResponse
import com.ronit.serveeasyops.features.catalogue.data.remote.dto.ActiveRequest
import com.ronit.serveeasyops.features.catalogue.data.remote.dto.ServiceDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
/**
 * Service catalogue endpoints. The Flutter module calls these itself with the token
 * it gets over the MethodChannel; they are declared here for completeness/tests.
 */
interface CatalogueApi {
    @GET("services")
    suspend fun services(@Query("page") page: Int = 1, @Query("q") query: String? = null): PagedResponse<ServiceDto>

    @POST("services")
    suspend fun createService(@Body body: ServiceDto): ServiceDto

    @PUT("services/{id}")
    suspend fun updateService(@Path("id") id: String, @Body body: ServiceDto): ServiceDto

    @PATCH("services/{id}/active")
    suspend fun setServiceActive(@Path("id") id: String, @Body body: ActiveRequest): ServiceDto
}
