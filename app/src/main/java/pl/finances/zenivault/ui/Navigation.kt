package pl.finances.zenivault.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pl.finances.zenivault.data.Session
import pl.finances.zenivault.data.SessionState
import pl.finances.zenivault.data.ZeniVaultApi

object Routes {
    const val START = "start"
    const val ABOUT = "informacje"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val SALDO = "ustaw-saldo"
    const val HOME = "home"
    const val ANALYSIS = "analiza"
    const val CATEGORIES = "kategorie"
    const val SAVINGS = "oszczednosci"
    const val CALENDAR = "kalendarz"
    const val TRANSACTIONS = "transakcje"
    const val ADD_GOAL = "dodaj-cel"
    const val ADD_OBLIGATION = "dodaj-termin"
    const val ADD_TRANSACTION = "dodaj-transakcje"

    val public = setOf(START, ABOUT, LOGIN, REGISTER)
}

@Composable
fun AppNavigation(api: ZeniVaultApi, session: Session) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val sessionState by session.state.collectAsStateWithLifecycle()
    val startRoute = remember { if (sessionState == SessionState.LOGGED_IN) Routes.HOME else Routes.START }
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var nickname by rememberSaveable { mutableStateOf("") }

    // Koniec sesji (wylogowanie, wygaśnięcie) zamyka wszystkie ekrany z danymi użytkownika.
    LaunchedEffect(sessionState, currentRoute) {
        if (sessionState != SessionState.LOGGED_IN && currentRoute != null && currentRoute !in Routes.public) {
            nav.replaceAll(if (sessionState == SessionState.EXPIRED) Routes.LOGIN else Routes.START)
        }
    }

    val user = UserActions(
        currentRoute = currentRoute,
        goHome = { nav.openFromHome(Routes.HOME) },
        open = { route -> if (route != currentRoute) nav.openFromHome(route) },
        logout = { scope.launch { session.logout() } },
    )

    NavHost(navController = nav, startDestination = startRoute) {
        composable(Routes.START) {
            StartScreen(
                onAbout = { nav.openOnce(Routes.ABOUT) },
                onLogin = { nav.openOnce(Routes.LOGIN) },
                onRegister = {
                    nickname = it
                    nav.openOnce(Routes.REGISTER)
                },
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { nav.replaceAll(Routes.START) }, onLogin = { nav.openOnce(Routes.LOGIN) })
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                api = api,
                sessionExpired = sessionState == SessionState.EXPIRED,
                onBack = { nav.replaceAll(Routes.START) },
                onAbout = { nav.openOnce(Routes.ABOUT) },
                onRegister = {
                    nickname = ""
                    nav.openOnce(Routes.REGISTER)
                },
                onLoggedIn = { nav.replaceAll(Routes.HOME) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                api = api,
                initialUsername = nickname,
                onBack = { nav.replaceAll(Routes.START) },
                onLogin = { nav.openOnce(Routes.LOGIN) },
                onRegistered = { nav.replaceAll(Routes.SALDO) },
            )
        }
        composable(Routes.SALDO) {
            SaldoScreen(api, onFinished = { nav.replaceAll(Routes.HOME) })
        }
        composable(Routes.HOME) { HomeScreen(api, user) }
        composable(Routes.ANALYSIS) { AnalysisScreen(api, user) }
        composable(Routes.CATEGORIES) { CategoriesScreen(api, user) }
        composable(Routes.SAVINGS) { SavingsScreen(api, user) }
        composable(Routes.CALENDAR) { CalendarScreen(api, user) }
        composable(Routes.TRANSACTIONS) { TransactionsScreen(api, user) }
        composable(Routes.ADD_GOAL) { AddGoalScreen(api, user) }
        composable(Routes.ADD_OBLIGATION) { AddObligationScreen(api, user) }
        composable(Routes.ADD_TRANSACTION) { AddTransactionScreen(api, user) }
    }
}

private fun NavHostController.openOnce(route: String) = navigate(route) { launchSingleTop = true }

/** Ekrany użytkownika leżą zawsze bezpośrednio nad ekranem głównym, więc "wstecz" prowadzi do niego. */
private fun NavHostController.openFromHome(route: String) = navigate(route) {
    popUpTo(Routes.HOME)
    launchSingleTop = true
}

private fun NavHostController.replaceAll(route: String) = navigate(route) {
    popUpTo(graph.id) { inclusive = true }
    launchSingleTop = true
}
