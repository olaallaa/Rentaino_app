package com.retaino.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.retaino.app.viewmodel.DecksViewModel
import com.retaino.app.viewmodel.ProfileViewModel
import com.retaino.app.viewmodel.appViewModel

private enum class MainTab(val label: String, val icon: ImageVector) {
    DECKS("Decks", Icons.Filled.Style),
    DISCOVER("Discover", Icons.Filled.Explore),
    PROFILE("Profile", Icons.Filled.Person)
}

@Composable
fun MainScreen(
    userName: String,
    onOpenDeck: (Long) -> Unit,
    onNewDeck: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val decksVm = appViewModel { DecksViewModel(it.repository) }
    val profileVm = appViewModel { ProfileViewModel(it.repository) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                MainTab.entries.forEachIndexed { index, t ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (MainTab.entries[tab]) {
                MainTab.DECKS -> DecksScreen(decksVm, onOpenDeck, onNewDeck)
                MainTab.DISCOVER -> DiscoverScreen(decksVm)
                MainTab.PROFILE -> ProfileScreen(profileVm, userName, onOpenSettings)
            }
        }
    }
}
