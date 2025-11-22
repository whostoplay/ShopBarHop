package com.menagerie.scrollbar.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.menagerie.scrollbar.ui.components.CameraScreen
import com.menagerie.scrollbar.ui.screens.HomeScreen
import com.menagerie.scrollbar.ui.viewmodel.MainViewModel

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
