package com.retaino.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.retaino.app.data.ThemeMode
import com.retaino.app.ui.navigation.RetainoNavHost
import com.retaino.app.ui.navigation.startRoute
import com.retaino.app.ui.theme.RetainoTheme
import com.retaino.app.viewmodel.SessionViewModel

class MainActivity : ComponentActivity() {

    private val sessionViewModel: SessionViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = (application as RetainoApp).container
                return SessionViewModel(container.prefs) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Keep the splash (Retaino logo) on screen until the saved settings are loaded.
        splash.setKeepOnScreenCondition { sessionViewModel.settings.value == null }
        enableEdgeToEdge()
        setContent {
            val settings by sessionViewModel.settings.collectAsState()
            RetainoTheme(themeMode = settings?.themeMode ?: ThemeMode.LIGHT) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val s = settings
                    if (s != null) {
                        // Decided once, when the saved settings are first available.
                        val start = remember { startRoute(s) }
                        RetainoNavHost(start = start, session = sessionViewModel)
                    }
                }
            }
        }
    }
}
