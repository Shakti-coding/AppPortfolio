package com.apkportfolio.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.apkportfolio.app.ui.screens.*

sealed class Screen(val route: String) {
    object List : Screen("list")
    object Add : Screen("add")
    object Detail : Screen("detail/{appId}") {
        fun createRoute(appId: String) = "detail/$appId"
    }
    object Edit : Screen("edit/{appId}") {
        fun createRoute(appId: String) = "edit/$appId"
    }
    object Settings : Screen("settings")
    object SourceExplorer : Screen("source/{appId}") {
        fun createRoute(appId: String) = "source/$appId"
    }
    object History : Screen("history/{appId}") {
        fun createRoute(appId: String) = "history/$appId"
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.List.route) {
        composable(Screen.List.route) {
            AppListScreen(
                onAddClick = { navController.navigate(Screen.Add.route) },
                onItemClick = { appId -> navController.navigate(Screen.Detail.createRoute(appId)) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onExploreSource = { appId -> navController.navigate(Screen.SourceExplorer.createRoute(appId)) }
            )
        }
        composable(Screen.Add.route) {
            AddEditAppScreen(
                appId = null,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.Detail.route,
            arguments = listOf(navArgument("appId") { type = NavType.StringType })
        ) { backStackEntry ->
            val appId = backStackEntry.arguments?.getString("appId") ?: return@composable
            AppDetailScreen(
                appId = appId,
                onEditClick = { navController.navigate(Screen.Edit.createRoute(appId)) },
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack() },
                onExploreSource = { navController.navigate(Screen.SourceExplorer.createRoute(appId)) },
                onViewHistory = { navController.navigate(Screen.History.createRoute(appId)) }
            )
        }
        composable(
            route = Screen.Edit.route,
            arguments = listOf(navArgument("appId") { type = NavType.StringType })
        ) { backStackEntry ->
            val appId = backStackEntry.arguments?.getString("appId") ?: return@composable
            AddEditAppScreen(
                appId = appId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.SourceExplorer.route,
            arguments = listOf(navArgument("appId") { type = NavType.StringType })
        ) { backStackEntry ->
            val appId = backStackEntry.arguments?.getString("appId") ?: return@composable
            SourceCodeExplorerScreen(
                appId = appId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.History.route,
            arguments = listOf(navArgument("appId") { type = NavType.StringType })
        ) { backStackEntry ->
            val appId = backStackEntry.arguments?.getString("appId") ?: return@composable
            HistoryScreen(
                appId = appId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
