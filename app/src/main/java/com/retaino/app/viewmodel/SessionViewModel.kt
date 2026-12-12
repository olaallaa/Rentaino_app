package com.retaino.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.retaino.app.data.AppSettings
import com.retaino.app.data.ThemeMode
import com.retaino.app.data.UserPrefs
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(private val prefs: UserPrefs) : ViewModel() {

    /** null until DataStore has delivered the first value. */
    val settings: StateFlow<AppSettings?> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun finishOnboarding() {
        viewModelScope.launch { prefs.setOnboardingDone() }
    }

    fun login(email: String, password: String, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(prefs.login(email, password)) }
    }

    fun signUp(name: String, email: String, password: String, onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.signUp(name, email, password)
            onDone()
        }
    }

    fun logout() {
        viewModelScope.launch { prefs.logout() }
    }
}
