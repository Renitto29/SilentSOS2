package com.example.silentsos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.silentsos.ui.MainViewModel
import com.example.silentsos.ui.screens.distress.DistressScreen
import com.example.silentsos.ui.screens.home.HomeScreen
import com.example.silentsos.ui.screens.home.PermissionHandler
import com.example.silentsos.ui.screens.location.LiveLocationScreen
import com.example.silentsos.ui.screens.settings.SettingsScreen
import com.example.silentsos.ui.screens.splash.SplashScreen

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Home : Screen("home")
    object Distress : Screen("distress")
    object Settings : Screen("settings")
    object LiveLocation : Screen("live_location")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val mainViewModel: MainViewModel = hiltViewModel()

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            PermissionHandler {
                HomeScreen(
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onNavigateToDistress = {
                        navController.navigate(Screen.Distress.route)
                    },
                    onNavigateToLiveLocation = {
                        navController.navigate(Screen.LiveLocation.route)
                    },
                    viewModel = mainViewModel
                )
            }
        }

        composable(Screen.Distress.route) {
            DistressScreen(
                viewModel = mainViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = mainViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.LiveLocation.route) {
            LiveLocationScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}