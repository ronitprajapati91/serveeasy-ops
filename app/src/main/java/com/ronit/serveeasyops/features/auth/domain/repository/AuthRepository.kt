package com.ronit.serveeasyops.features.auth.domain.repository

import com.ronit.serveeasyops.features.auth.domain.model.Session
import kotlinx.coroutines.flow.Flow
interface AuthRepository {
    /** Emits the current session, or null when signed out. Survives process death. */
    val session: Flow<Session?>

    suspend fun login(email: String, password: String): Result<Session>

    suspend fun logout()
}
