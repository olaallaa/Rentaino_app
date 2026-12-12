package com.retaino.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.retaino.app.ui.screens.AddCardScreen
import com.retaino.app.ui.screens.DeckDetailScreen
import com.retaino.app.ui.screens.LoginScreen
import com.retaino.app.ui.screens.MainScreen
import com.retaino.app.ui.screens.NewDeckScreen
import com.retaino.app.ui.screens.SettingsScreen
import com.retaino.app.ui.screens.SignUpScreen
import com.retaino.app.ui.screens.StudyScreen
import com.retaino.app.ui.screens.WelcomeScreen
import com.retaino.app.data.AppSettings
import com.retaino.app.data.ThemeMode
import com.retaino.app.viewmodel.CardEditorViewModel
import com.retaino.app.viewmodel.DeckDetailViewModel
import com.retaino.app.viewmodel.DecksViewModel
import com.retaino.app.viewmodel.SessionViewModel
import com.retaino.app.viewmodel.appViewModel

object Routes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val NEW_DECK = "new_deck"
    const val DECK = "deck/{deckId}"
    const val CARD_EDITOR = "card_editor/{deckId}/{cardId}"
    const val STUDY = "study/{deckId}"

    fun deck(id: Long) = "deck/$id"
    fun addCard(deckId: Long) = "card_editor/$deckId/-1"
    fun editCard(deckId: Long, cardId: Long) = "card_editor/$deckId/$cardId"
    fun study(id: Long) = "study/$id"
}

fun startRoute(s: AppSettings): String = when {
    !s.onboardingDone -> Routes.WELCOME
    !s.loggedIn -> Routes.LOGIN
    else -> Routes.MAIN
}

private val deckArg = listOf(navArgument("deckId") { type = NavType.LongType })
private val editorArgs = listOf(
    navArgument("deckId") { type = NavType.LongType },
    navArgument("cardId") { type = NavType.LongType }
)

private fun NavHostController.goToMainClearingStack() {
    navigate(Routes.MAIN) { popUpTo(graph.id) { inclusive = true } }
}

@Composable
fun RetainoNavHost(start: String, session: SessionViewModel) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = start) {

        composable(Routes.WELCOME) {
            WelcomeScreen(onGetStarted = {
                session.finishOnboarding()
                val loggedIn = session.settings.value?.loggedIn == true
                if (loggedIn) nav.goToMainClearingStack()
                else nav.navigate(Routes.LOGIN) { popUpTo(Routes.WELCOME) { inclusive = true } }
            })
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onLogin = { email, password, onResult ->
                    session.login(email, password) { error ->
                        onResult(error)
                        if (error == null) nav.goToMainClearingStack()
                    }
                },
                onGoToSignUp = { nav.navigate(Routes.SIGNUP) }
            )
        }

        composable(Routes.SIGNUP) {
            SignUpScreen(
                onSignUp = { name, email, password ->
                    session.signUp(name, email, password) { nav.goToMainClearingStack() }
                },
                onBack = { nav.popBackStack() },
                onGoToLogin = {
                    if (!nav.popBackStack(Routes.LOGIN, inclusive = false)) {
                        nav.navigate(Routes.LOGIN) { popUpTo(Routes.SIGNUP) { inclusive = true } }
                    }
                }
            )
        }

        composable(Routes.MAIN) {
            val settings by session.settings.collectAsState()
            MainScreen(
                userName = settings?.userName.orEmpty(),
                onOpenDeck = { nav.navigate(Routes.deck(it)) },
                onNewDeck = { nav.navigate(Routes.NEW_DECK) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.SETTINGS) {
            val settings by session.settings.collectAsState()
            SettingsScreen(
                themeMode = settings?.themeMode ?: ThemeMode.LIGHT,
                onThemeChange = { session.setTheme(it) },
                onBack = { nav.popBackStack() },
                onLogout = {
                    session.logout()
                    nav.navigate(Routes.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
                }
            )
        }

        composable(Routes.NEW_DECK) {
            val vm = appViewModel { DecksViewModel(it.repository) }
            NewDeckScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onCreated = { id ->
                    nav.navigate(Routes.deck(id)) { popUpTo(Routes.NEW_DECK) { inclusive = true } }
                }
            )
        }

        composable(Routes.DECK, arguments = deckArg) { entry ->
            val deckId = entry.arguments?.getLong("deckId") ?: 0L
            val vm = appViewModel { DeckDetailViewModel(it.repository, deckId) }
            DeckDetailScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onStudy = { nav.navigate(Routes.study(deckId)) },
                onAddCard = { nav.navigate(Routes.addCard(deckId)) },
                onEditCard = { cardId -> nav.navigate(Routes.editCard(deckId, cardId)) }
            )
        }

        composable(Routes.CARD_EDITOR, arguments = editorArgs) { entry ->
            val deckId = entry.arguments?.getLong("deckId") ?: 0L
            val cardId = entry.arguments?.getLong("cardId") ?: -1L
            val vm = appViewModel { CardEditorViewModel(it.repository, it.media, deckId, cardId) }
            AddCardScreen(viewModel = vm, onBack = { nav.popBackStack() })
        }

        composable(Routes.STUDY, arguments = deckArg) { entry ->
            val deckId = entry.arguments?.getLong("deckId") ?: 0L
            StudyScreen(deckId = deckId, onClose = { nav.popBackStack() })
        }
    }
}
