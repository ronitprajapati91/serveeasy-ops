package com.ronit.serveeasyops.core.network

import com.ronit.serveeasyops.core.error.AppError
import java.io.IOException
import retrofit2.HttpException
fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this
    is IOException -> AppError.Network
    is HttpException -> {
        val body = response()?.errorBody()?.string()
        when (code()) {
            400 -> AppError.Validation(body)
            401 -> AppError.Unauthorized
            403 -> AppError.Forbidden
            404 -> AppError.NotFound
            409 -> AppError.Conflict(body)
            else -> AppError.Server(code())
        }
    }
    else -> AppError.Unknown(this)
}
