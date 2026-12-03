package com.ronit.serveeasyops.features.auth.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.ronit.serveeasyops.features.auth.domain.model.Role
import com.ronit.serveeasyops.features.auth.domain.model.Session
import com.ronit.serveeasyops.features.auth.domain.model.User
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
/**
 * Stores the JWT in EncryptedSharedPreferences. The AES-256 master key lives in the
 * Android Keystore, so the token never touches plain SharedPreferences.
 */
// security-crypto is deprecated upstream but is what the brief names; a Tink + DataStore
// implementation is the drop-in replacement if needed.
@Suppress("DEPRECATION")
@Singleton
class TokenStorage @Inject constructor(@ApplicationContext context: Context) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val _loaded = MutableStateFlow(false)

    /** False until [load] has read the encrypted prefs; the splash screen waits on it. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /** Call once off the main thread (Keystore access is slow) during app start. */
    fun load() {
        _session.value = read()
        _loaded.value = true
    }

    /** Synchronous read for the OkHttp interceptor (runs on an OkHttp thread). */
    fun accessToken(): String? = _session.value?.accessToken

    fun save(session: Session) {
        prefs.edit {
            putString(KEY_TOKEN, session.accessToken)
            putLong(KEY_EXPIRES_AT, session.expiresAtEpochMillis)
            putString(KEY_USER_ID, session.user.id)
            putString(KEY_USER_NAME, session.user.name)
            putString(KEY_USER_EMAIL, session.user.email)
            putString(KEY_USER_ROLE, session.user.role.name)
        }
        _session.value = session
    }

    fun clear() {
        prefs.edit { clear() }
        _session.value = null
    }

    private fun read(): Session? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        if (expiresAt in 1..<System.currentTimeMillis()) return null
        val user = User(
            id = prefs.getString(KEY_USER_ID, null).orEmpty(),
            name = prefs.getString(KEY_USER_NAME, null).orEmpty(),
            email = prefs.getString(KEY_USER_EMAIL, null).orEmpty(),
            role = runCatching { Role.valueOf(prefs.getString(KEY_USER_ROLE, null)!!) }
                .getOrDefault(Role.UNKNOWN)
        )
        return Session(token, expiresAt, user)
    }

    private companion object {
        const val FILE_NAME = "secure_session"
        const val KEY_TOKEN = "access_token"
        const val KEY_EXPIRES_AT = "expires_at"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_ROLE = "user_role"
    }
}
