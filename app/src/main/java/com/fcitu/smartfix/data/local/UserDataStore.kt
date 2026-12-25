package com.fcitu.smartfix.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fcitu.smartfix.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserDataStore(
    private val context: Context,
) {

    companion object {
        private val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val USER_ROLE = stringPreferencesKey("user_role")
        private val USER_ID = stringPreferencesKey("user_id")
        private val CACHED_NAME = stringPreferencesKey("cached_name")
        private val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")
        private val PHONE_VERIFIED = booleanPreferencesKey("phone_verified")
    }

    suspend fun saveSession(
        role: UserRole,
        isLoggedIn: Boolean,
        userId: String,
        cachedName: String,
    ) {
        context.dataStore.edit { p ->
            p[IS_LOGGED_IN] = isLoggedIn
            p[USER_ROLE] = role.name
            p[USER_ID] = userId
            p[CACHED_NAME] = cachedName
            // A successful session means the first-launch flow has been completed
            p[IS_FIRST_LAUNCH] = false
        }
    }

    val isLoggedIn: Flow<Boolean> = context.dataStore.data.map { it[IS_LOGGED_IN] ?: false }

    // Safe parse: an unknown stored value must never crash the Splash screen.
    val userRole: Flow<UserRole?> = context.dataStore.data.map { prefs ->
        prefs[USER_ROLE]?.let { role -> runCatching { UserRole.valueOf(role) }.getOrNull() }
    }

    val userId: Flow<String?> = context.dataStore.data.map { it[USER_ID] }

    suspend fun setPhoneVerified(verified: Boolean) {
        context.dataStore.edit { it[PHONE_VERIFIED] = verified }
    }

    val cachedName: Flow<String?> = context.dataStore.data.map { it[CACHED_NAME] }

    /**
     * True until the user completes the first-launch flow (first successful login).
     * Missing value counts as true. Intentionally NOT cleared on logout so the app
     * does not treat a returning user as a brand-new one.
     */
    val isFirstLaunch: Flow<Boolean> = context.dataStore.data.map { it[IS_FIRST_LAUNCH] ?: true }

    suspend fun markFirstLaunchDone() {
        context.dataStore.edit { it[IS_FIRST_LAUNCH] = false }
    }

    suspend fun clearSession() {
        context.dataStore.edit { p ->
            p.remove(IS_LOGGED_IN)
            p.remove(USER_ROLE)
            p.remove(USER_ID)
            p.remove(CACHED_NAME)
            p.remove(PHONE_VERIFIED)
            // NOTE: IS_FIRST_LAUNCH is intentionally NOT removed here;
            // it must survive logout so the app does not treat the user as first-time again.
        }
    }
}