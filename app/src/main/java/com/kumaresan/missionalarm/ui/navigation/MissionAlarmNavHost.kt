package com.kumaresan.missionalarm.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kumaresan.missionalarm.AppContainer
import com.kumaresan.missionalarm.ui.screens.AlarmEditorScreen
import com.kumaresan.missionalarm.ui.screens.AlarmEditorViewModel
import com.kumaresan.missionalarm.ui.screens.HomeScreen
import com.kumaresan.missionalarm.ui.screens.HomeViewModel

private object Routes {
    const val HOME = "home"
    const val EDITOR = "editor/{alarmId}"
    fun editorFor(alarmId: Long) = "editor/$alarmId"
}

@Composable
fun MissionAlarmNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(
                    alarmRepository = container.alarmRepository,
                    preferencesRepository = container.userPreferencesRepository
                )
            )
            HomeScreen(
                viewModel = homeViewModel,
                onCreateAlarm = {
                    navController.navigate(Routes.editorFor(-1L))
                },
                onEditAlarm = { alarmId ->
                    navController.navigate(Routes.editorFor(alarmId))
                }
            )
        }

        composable(
            route = Routes.EDITOR,
            arguments = listOf(
                navArgument("alarmId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: -1L
            val editorViewModel: AlarmEditorViewModel = viewModel(
                factory = AlarmEditorViewModel.Factory(
                    alarmId = alarmId,
                    alarmRepository = container.alarmRepository,
                    preferencesRepository = container.userPreferencesRepository
                )
            )
            AlarmEditorScreen(
                viewModel = editorViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
