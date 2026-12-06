package com.example.cinescope.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cinescope.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "cinescope_session")

/**
 * Menyimpan token dan data sesi di DataStore (penyimpanan lokal perangkat, tanpa Room).
 * Sesi dianggap aktif selama refresh token masih tersimpan.
 */
class TokenStore(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore

    private val prefs: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val accessToken: Flow<String?> = prefs.map { it[KEY_ACCESS] }
    val refreshToken: Flow<String?> = prefs.map { it[KEY_REFRESH] }

    val isLoggedIn: Flow<Boolean> = refreshToken
        .map { !it.isNullOrEmpty() }
        .distinctUntilChanged()

    val user: Flow<User?> = prefs.map { p ->
        val id = p[KEY_USER_ID]
        val nama = p[KEY_USER_NAMA]
        val email = p[KEY_USER_EMAIL]
        val role = p[KEY_USER_ROLE]
        if (id != null && nama != null && email != null && role != null) {
            User(userId = id, nama = nama, email = email, role = role)
        } else {
            null
        }
    }

    suspend fun saveSession(accessToken: String, refreshToken: String, user: User) {
        dataStore.edit { p ->
            p[KEY_ACCESS] = accessToken
            p[KEY_REFRESH] = refreshToken
            p[KEY_USER_ID] = user.userId
            p[KEY_USER_NAMA] = user.nama
            p[KEY_USER_EMAIL] = user.email
            p[KEY_USER_ROLE] = user.role
        }
    }

    suspend fun updateAccessToken(accessToken: String) {
        dataStore.edit { it[KEY_ACCESS] = accessToken }
    }

    suspend fun updateUser(user: User) {
        dataStore.edit { p ->
            p[KEY_USER_ID] = user.userId
            p[KEY_USER_NAMA] = user.nama
            p[KEY_USER_EMAIL] = user.email
            p[KEY_USER_ROLE] = user.role
        }
    }

    /** Logout (REQ-AUTH-5): menghapus token dan data sesi dari perangkat. */
    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_ACCESS = stringPreferencesKey("access_token")
        val KEY_REFRESH = stringPreferencesKey("refresh_token")
        val KEY_USER_ID = intPreferencesKey("user_id")
        val KEY_USER_NAMA = stringPreferencesKey("user_nama")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_USER_ROLE = stringPreferencesKey("user_role")
    }
}
