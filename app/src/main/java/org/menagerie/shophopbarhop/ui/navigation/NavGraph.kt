package org.menagerie.shophopbarhop.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.menagerie.shophopbarhop.ui.components.CameraScreen
import org.menagerie.shophopbarhop.ui.screens.HomeScreen
import org.menagerie.shophopbarhop.ui.viewmodel.MainViewModel

/**
 * A composable that defines the navigation graph for the application.
 *
 * This composable sets up the navigation between the home screen and the camera screen.
 *
 * @param modifier The modifier to be applied to the composable.
 * @param viewModel The view model for the main screen.
 */
@Composable
fun NavGraph(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                navController = navController
            )
        }
        composable(Screen.Camera.route) {
            CameraScreen(
                navController = navController,
                viewModel = viewModel
            )
        }
    }
}
