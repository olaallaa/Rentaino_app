package com.retaino.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "retaino_prefs")

enum class ThemeMode { LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val onboardingDone: Boolean = false,
    val loggedIn: Boolean = false,
    val hasAccount: Boolean = false,
    val userName: String = "",
    val userEmail: String = ""
)

/**
 * Local-only storage for theme + the demo account.
 * NOTE: authentication here is offline/local. Replace with Firebase Auth or your backend for real accounts.
 */
class UserPrefs(private val context: Context) {

    private object K {
        val THEME = stringPreferencesKey("theme")
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val LOGGED_IN = booleanPreferencesKey("logged_in")
        val NAME = stringPreferencesKey("user_name")
        val EMAIL = stringPreferencesKey("user_email")
        val PASS = stringPreferencesKey("user_pass_hash")
        val SEEDED = booleanPreferencesKey("seeded")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[K.THEME] ?: "LIGHT") }
                .getOrDefault(ThemeMode.LIGHT),
            onboardingDone = p[K.ONBOARDING] ?: false,
            loggedIn = p[K.LOGGED_IN] ?: false,
            hasAccount = p[K.EMAIL] != null,
            userName = p[K.NAME] ?: "",
            userEmail = p[K.EMAIL] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[K.THEME] = mode.name }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[K.ONBOARDING] = true }
    }

    suspend fun signUp(name: String, email: String, password: String) {
        context.dataStore.edit {
            it[K.NAME] = name.trim()
            it[K.EMAIL] = email.trim().lowercase()
            it[K.PASS] = hash(password)
            it[K.LOGGED_IN] = true
        }
    }

    /** Returns null on success, or an error message. */
    suspend fun login(email: String, password: String): String? {
        val p = context.dataStore.data.first()
        val savedEmail = p[K.EMAIL] ?: return "No account found on this device. Please sign up first."
        return if (savedEmail == email.trim().lowercase() && p[K.PASS] == hash(password)) {
            context.dataStore.edit { it[K.LOGGED_IN] = true }
            null
        } else {
            "Incorrect email or password."
        }
    }

    suspend fun logout() {
        context.dataStore.edit { it[K.LOGGED_IN] = false }
    }

    suspend fun isSeeded(): Boolean = context.dataStore.data.first()[K.SEEDED] ?: false

    suspend fun markSeeded() {
        context.dataStore.edit { it[K.SEEDED] = true }
    }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
