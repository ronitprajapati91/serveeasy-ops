package com.ronit.serveeasyops.core.network

import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import javax.inject.Inject
import okhttp3.Interceptor
import okhttp3.Response
/** Adds the bearer token; on 401 clears the session and tells the UI to go back to login. */
class AuthInterceptor @Inject constructor(private val tokenStorage: TokenStorage, private val sessionEvents: SessionEvents) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenStorage.accessToken()
        val authed = if (token != null && request.header(HEADER) == null) {
            request.newBuilder().header(HEADER, "Bearer $token").build()
        } else {
            request
        }
        val response = chain.proceed(authed)
        if (response.code == 401 && !request.url.encodedPath.endsWith("/auth/login")) {
            tokenStorage.clear()
            sessionEvents.notifyExpired()
        }
        return response
    }

    private companion object {
        const val HEADER = "Authorization"
    }
}
