package com.retaino.app.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.retaino.app.RetainoApp
import com.retaino.app.data.AppContainer

@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline builder: (AppContainer) -> VM): VM {
    val app = LocalContext.current.applicationContext as RetainoApp
    return viewModel<VM>(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = builder(app.container) as T
        }
    )
}
