package com.dfuse.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dfuse.app.presentation.tasks.WorkflowCanvasScreen

@Composable
fun DFuseNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = DFuseDestinations.HOME,
        modifier = modifier
    ) {
        composable(route = DFuseDestinations.HOME) {
            WorkflowCanvasScreen()
        }
    }
}
