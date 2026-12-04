package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "shin_session")

data class StoredSession(
    val userId: String? = null,
    val accessToken: String? = null,
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
    }

    val sessionFlow: Flow<StoredSession> = context.dataStore.data.map { prefs ->
        StoredSession(
            userId = prefs[Keys.USER_ID],
            accessToken = prefs[Keys.ACCESS_TOKEN],
        )
    }

    suspend fun saveSession(userId: String, accessToken: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            if (accessToken != null) {
                prefs[Keys.ACCESS_TOKEN] = accessToken
            } else {
                prefs.remove(Keys.ACCESS_TOKEN)
            }
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }
}
