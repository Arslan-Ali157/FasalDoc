package com.fasaldoc.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fasaldoc.app.screens.AnalyzingScreen
import com.fasaldoc.app.screens.HistoryScreen
import com.fasaldoc.app.screens.HomeScreen
import com.fasaldoc.app.screens.ResultScreen
import com.fasaldoc.app.screens.SettingsScreen
import com.fasaldoc.app.screens.SplashScreen
import com.fasaldoc.app.viewmodel.ScanViewModel

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Home : Screen("home")
    data object Analyzing : Screen("analyzing")
    data object Result : Screen("result")
    data object History : Screen("history")
    data object Settings : Screen("settings")
}

@Composable
fun AppNavigation(sharedViewModel: ScanViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen(navController)
        }
        composable(Screen.Home.route) {
            HomeScreen(navController, sharedViewModel)
        }
        composable(Screen.Analyzing.route) {
            AnalyzingScreen(navController, sharedViewModel)
        }
        composable(Screen.Result.route) {
            ResultScreen(navController, sharedViewModel)
        }
        composable(Screen.History.route) {
            HistoryScreen(navController, sharedViewModel)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(navController, sharedViewModel)
        }
    }
}
