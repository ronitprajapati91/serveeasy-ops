package com.ronit.serveeasyops.features.bookings.data.local.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
private val Context.syncDataStore by preferencesDataStore(name = "sync_prefs")

/** Non-secret app state (DataStore). Secrets go to [com.ronit.serveeasyops.core.security.TokenStorage]. */
@Singleton
class SyncPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    val lastSyncedAt: Flow<Instant?> = context.syncDataStore.data.map { prefs ->
        prefs[LAST_SYNCED]?.let(Instant::ofEpochMilli)
    }

    suspend fun markSynced(at: Instant = Instant.now()) {
        context.syncDataStore.edit { it[LAST_SYNCED] = at.toEpochMilli() }
    }

    suspend fun clear() {
        context.syncDataStore.edit { it.clear() }
    }

    private companion object {
        val LAST_SYNCED = longPreferencesKey("last_synced_at")
    }
}
