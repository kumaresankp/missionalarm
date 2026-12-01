package com.kumaresan.missionalarm.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kumaresan.missionalarm.AppContainer
import com.kumaresan.missionalarm.alarm.PermissionHelper
import com.kumaresan.missionalarm.ui.components.AlarmDutyDrawerSheet
import com.kumaresan.missionalarm.ui.components.DrawerDestination
import com.kumaresan.missionalarm.ui.screens.AboutAlarmDutyScreen
import com.kumaresan.missionalarm.ui.screens.AboutDeveloperScreen
import com.kumaresan.missionalarm.ui.screens.AlarmEditorScreen
import com.kumaresan.missionalarm.ui.screens.AlarmEditorViewModel
import com.kumaresan.missionalarm.ui.screens.ContactUsScreen
import com.kumaresan.missionalarm.ui.screens.HomeScreen
import com.kumaresan.missionalarm.ui.screens.HomeViewModel
import com.kumaresan.missionalarm.ui.screens.PrivacyPolicyScreen
import com.kumaresan.missionalarm.ui.screens.SettingsScreen
import com.kumaresan.missionalarm.ui.screens.WakeStreakScreen
import com.kumaresan.missionalarm.util.ExternalIntentHelper
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val EDITOR = "editor/{alarmId}"
    const val SETTINGS = "settings"
    const val WAKE_STREAK = "wake_streak"
    const val CONTACT_US = "contact_us"
    const val ABOUT_DEVELOPER = "about_developer"
    const val PRIVACY_POLICY = "privacy_policy"
    const val ABOUT_ALARMDUTY = "about_alarmduty"
    fun editorFor(alarmId: Long) = "editor/$alarmId"
}

@Composable
fun MissionAlarmNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    val streakCount by container.alarmRepository.currentStreakFlow
        .collectAsStateWithLifecycle(initialValue = 0)
    var permissionHealth by remember { mutableStateOf(PermissionHelper.checkHealth(context)) }
    var permissionSheetTrigger by remember { mutableIntStateOf(0) }
    val appVersionName = remember { ExternalIntentHelper.getAppVersionName(context) }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            permissionHealth = PermissionHelper.checkHealth(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionHealth = PermissionHelper.checkHealth(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val selectedDrawerDestination = when (currentRoute) {
        Routes.SETTINGS -> DrawerDestination.SETTINGS
        Routes.WAKE_STREAK -> DrawerDestination.WAKE_STREAK
        Routes.CONTACT_US -> DrawerDestination.CONTACT_US
        Routes.ABOUT_DEVELOPER -> DrawerDestination.ABOUT_DEVELOPER
        Routes.PRIVACY_POLICY -> DrawerDestination.PRIVACY_POLICY
        Routes.ABOUT_ALARMDUTY -> DrawerDestination.ABOUT_ALARMDUTY
        else -> DrawerDestination.MY_ALARMS
    }

    fun navigateTopLevel(route: String) {
        if (route == Routes.HOME) {
            navController.popBackStack(Routes.HOME, inclusive = false)
        } else {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute == Routes.HOME,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        drawerContent = {
            AlarmDutyDrawerSheet(
                selectedDestination = selectedDrawerDestination,
                appVersionName = appVersionName,
                streakCount = streakCount,
                allPermissionsHealthy = permissionHealth.allHealthy,
                onSelectDestination = { destination ->
                    scope.launch { drawerState.close() }
                    when (destination) {
                        DrawerDestination.MY_ALARMS -> navigateTopLevel(Routes.HOME)
                        DrawerDestination.SETTINGS -> navigateTopLevel(Routes.SETTINGS)
                        DrawerDestination.ALARM_RELIABILITY -> {
                            navigateTopLevel(Routes.HOME)
                            permissionSheetTrigger += 1
                        }
                        DrawerDestination.WAKE_STREAK -> navigateTopLevel(Routes.WAKE_STREAK)
                        DrawerDestination.CONTACT_US -> navigateTopLevel(Routes.CONTACT_US)
                        DrawerDestination.ABOUT_DEVELOPER -> navigateTopLevel(Routes.ABOUT_DEVELOPER)
                        DrawerDestination.PRIVACY_POLICY -> navigateTopLevel(Routes.PRIVACY_POLICY)
                        DrawerDestination.SHARE_APP -> ExternalIntentHelper.shareApp(context)
                        DrawerDestination.RATE_APP -> ExternalIntentHelper.openPlayStoreListing(context)
                        DrawerDestination.ABOUT_ALARMDUTY -> navigateTopLevel(Routes.ABOUT_ALARMDUTY)
                    }
                }
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(150)) }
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
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    externalPermissionSheetTrigger = permissionSheetTrigger,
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

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    preferencesRepository = container.userPreferencesRepository,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenPrivacyPolicy = {
                        navController.navigate(Routes.PRIVACY_POLICY) { launchSingleTop = true }
                    },
                    onOpenAboutAlarmDuty = {
                        navController.navigate(Routes.ABOUT_ALARMDUTY) { launchSingleTop = true }
                    }
                )
            }

            composable(Routes.WAKE_STREAK) {
                WakeStreakScreen(
                    alarmRepository = container.alarmRepository,
                    preferencesRepository = container.userPreferencesRepository,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CONTACT_US) {
                ContactUsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ABOUT_DEVELOPER) {
                AboutDeveloperScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PRIVACY_POLICY) {
                PrivacyPolicyScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ABOUT_ALARMDUTY) {
                AboutAlarmDutyScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenPrivacyPolicy = {
                        navController.navigate(Routes.PRIVACY_POLICY) { launchSingleTop = true }
                    },
                    onOpenContactUs = {
                        navController.navigate(Routes.CONTACT_US) { launchSingleTop = true }
                    },
                    onOpenAboutDeveloper = {
                        navController.navigate(Routes.ABOUT_DEVELOPER) { launchSingleTop = true }
                    }
                )
            }
        }
    }
}
