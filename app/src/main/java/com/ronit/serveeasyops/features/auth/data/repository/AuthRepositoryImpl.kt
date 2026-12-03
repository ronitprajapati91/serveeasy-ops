package com.ronit.serveeasyops.features.auth.data.repository

import com.ronit.serveeasyops.core.common.IoDispatcher
import com.ronit.serveeasyops.core.database.AppDatabase
import com.ronit.serveeasyops.core.error.AppError
import com.ronit.serveeasyops.core.network.toAppError
import com.ronit.serveeasyops.features.auth.data.local.TokenStorage
import com.ronit.serveeasyops.features.auth.data.remote.AuthApi
import com.ronit.serveeasyops.features.auth.data.remote.dto.LoginRequest
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.auth.domain.model.Session
import com.ronit.serveeasyops.features.auth.domain.model.User
import com.ronit.serveeasyops.features.auth.domain.repository.AuthRepository
import com.ronit.serveeasyops.features.bookings.data.local.prefs.SyncPreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val tokenStorage: TokenStorage,
    private val database: AppDatabase,
    private val syncPreferences: SyncPreferences,
    @IoDispatcher private val io: CoroutineDispatcher
) : AuthRepository {
    override val session: Flow<Session?> = tokenStorage.session

    override suspend fun login(email: String, password: String): Result<Session> = withContext(io) {
        runCatching {
            val response = api.login(LoginRequest(email.trim(), password))
            val user = User(
                id = response.user.id,
                name = response.user.name,
                email = response.user.email,
                role = runCatching { Role.valueOf(response.user.role) }.getOrDefault(Role.UNKNOWN)
            )
            // Role check on the client too: the server returns 403, but never trust one side only.
            if (!user.canUseOpsApp) throw AppError.Forbidden
            Session(
                accessToken = response.accessToken,
                expiresAtEpochMillis = System.currentTimeMillis() + response.expiresIn * 1000,
                user = user
            ).also(tokenStorage::save)
        }.recoverCatching { throw it.toAppError() }
    }

    override suspend fun logout() = withContext(io) {
        tokenStorage.clear()
        database.clearAllTables()
        syncPreferences.clear()
    }
}
