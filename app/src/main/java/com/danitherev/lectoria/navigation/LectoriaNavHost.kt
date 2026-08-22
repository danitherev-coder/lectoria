package com.danitherev.lectoria.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.danitherev.lectoria.feature.library.LibraryScreen
import com.danitherev.lectoria.feature.settings.SettingsScreen

/**
 * Route constants for the V0.1 navigation graph.
 *
 * String constants keep two routes simple; type-safe route objects would be
 * overkill until the graph grows.
 */
object Routes {
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
}

/**
 * Single navigation host for the app.
 *
 * Starts on Library; Settings is reached from the Library top bar and the
 * system back gesture returns to Library (default NavController behavior).
 */
@Composable
fun LectoriaNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.LIBRARY,
        modifier = modifier,
    ) {
        composable(Routes.LIBRARY) {
            LibraryScreen(onNavigateToSettings = { navController.navigate(Routes.SETTINGS) })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen()
        }
    }
}
