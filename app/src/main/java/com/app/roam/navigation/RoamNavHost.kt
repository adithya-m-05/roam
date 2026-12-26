package com.app.roam.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import com.app.roam.ui.theme.RoamMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.app.roam.AppContainer
import com.app.roam.ui.collections.CollectionsScreen
import com.app.roam.ui.collections.CollectionsViewModel
import com.app.roam.ui.components.DockItem
import com.app.roam.ui.components.GlassBottomDock
import com.app.roam.ui.detail.JourneyDetailScreen
import com.app.roam.ui.detail.JourneyDetailViewModel
import com.app.roam.ui.home.HomeScreen
import com.app.roam.ui.home.HomeViewModel
import com.app.roam.ui.map.MapViewModel
import com.app.roam.ui.map.RoamMapScreen
import com.app.roam.ui.settings.SettingsScreen
import com.app.roam.ui.settings.SettingsViewModel

private val roamDockItems = listOf(
    DockItem(
        route = RoamDestination.Home.route,
        label = "Journeys",
        icon = Icons.Outlined.Explore,
        selectedIcon = Icons.Rounded.Explore
    ),
    DockItem(
        route = "map",
        label = "Map",
        icon = Icons.Outlined.Map,
        selectedIcon = Icons.Rounded.Map
    ),
    DockItem(
        route = RoamDestination.Collections.route,
        label = "Saved",
        icon = Icons.Outlined.CollectionsBookmark,
        selectedIcon = Icons.Rounded.CollectionsBookmark
    )
)

@Composable
fun RoamNavHost(
    container: AppContainer
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showDock = currentRoute == RoamDestination.Home.route ||
        currentRoute?.startsWith("map") == true ||
        currentRoute == RoamDestination.Collections.route

    val selectedDockRoute = when {
        currentRoute?.startsWith("map") == true -> "map"
        currentRoute == RoamDestination.Collections.route -> RoamDestination.Collections.route
        else -> RoamDestination.Home.route
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = RoamDestination.Home.route,
            enterTransition = {
                val isPush = targetState.destination.route == RoamDestination.JourneyDetail.route ||
                    targetState.destination.route == RoamDestination.Settings.route
                if (isPush) {
                    slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = RoamMotion.NavPushDurationMs,
                            easing = RoamMotion.IosDeceleration
                        ),
                        initialOffsetX = { it }
                    )
                } else {
                    fadeIn(tween(RoamMotion.TabFadeDurationMs, easing = RoamMotion.IosDeceleration)) +
                        scaleIn(
                            initialScale = 0.985f,
                            animationSpec = tween(RoamMotion.TabFadeDurationMs, easing = RoamMotion.IosDeceleration)
                        )
                }
            },
            exitTransition = {
                val isPush = targetState.destination.route == RoamDestination.JourneyDetail.route ||
                    targetState.destination.route == RoamDestination.Settings.route
                if (isPush) {
                    slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = RoamMotion.NavPushDurationMs,
                            easing = RoamMotion.IosDeceleration
                        ),
                        targetOffsetX = { (-it * 0.24f).toInt() }
                    ) + fadeOut(
                        animationSpec = tween(RoamMotion.NavPushDurationMs, easing = RoamMotion.IosDeceleration),
                        targetAlpha = 0.72f
                    )
                } else {
                    fadeOut(tween(180, easing = RoamMotion.IosDeceleration))
                }
            },
            popEnterTransition = {
                val isPop = initialState.destination.route == RoamDestination.JourneyDetail.route ||
                    initialState.destination.route == RoamDestination.Settings.route
                if (isPop) {
                    slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = RoamMotion.NavPopDurationMs,
                            easing = RoamMotion.IosDeceleration
                        ),
                        initialOffsetX = { (-it * 0.24f).toInt() }
                    ) + fadeIn(
                        animationSpec = tween(RoamMotion.NavPopDurationMs, easing = RoamMotion.IosDeceleration),
                        initialAlpha = 0.72f
                    )
                } else {
                    fadeIn(tween(RoamMotion.TabFadeDurationMs, easing = RoamMotion.IosDeceleration))
                }
            },
            popExitTransition = {
                val isPop = initialState.destination.route == RoamDestination.JourneyDetail.route ||
                    initialState.destination.route == RoamDestination.Settings.route
                if (isPop) {
                    slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = RoamMotion.NavPopDurationMs,
                            easing = RoamMotion.IosDeceleration
                        ),
                        targetOffsetX = { it }
                    )
                } else {
                    fadeOut(tween(180, easing = RoamMotion.IosDeceleration))
                }
            }
        ) {
            composable(RoamDestination.Home.route) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(container.repository, container.settingsRepository)
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    locationHelper = container.locationHelper,
                    onOpenJourney = { journeyId ->
                        navController.navigate(RoamDestination.JourneyDetail.createRoute(journeyId))
                    },
                    onOpenSettings = {
                        navController.navigate(RoamDestination.Settings.route)
                    }
                )
            }

            composable(
                route = RoamDestination.Map.route,
                arguments = listOf(
                    navArgument("focusId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val focusId = entry.arguments?.getString("focusId")
                val mapViewModel: MapViewModel = viewModel(
                    factory = MapViewModel.Factory(container.repository)
                )
                RoamMapScreen(
                    viewModel = mapViewModel,
                    locationHelper = container.locationHelper,
                    initialFocusJourneyId = focusId,
                    onOpenJourney = { journeyId ->
                        navController.navigate(RoamDestination.JourneyDetail.createRoute(journeyId))
                    }
                )
            }

            composable(RoamDestination.Collections.route) {
                val collectionsViewModel: CollectionsViewModel = viewModel(
                    factory = CollectionsViewModel.Factory(container.repository)
                )
                CollectionsScreen(
                    viewModel = collectionsViewModel,
                    onOpenJourney = { journeyId ->
                        navController.navigate(RoamDestination.JourneyDetail.createRoute(journeyId))
                    },
                    onNavigateHome = {
                        navController.navigate(RoamDestination.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(RoamDestination.Settings.route) {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(
                        container.settingsRepository,
                        container.repository
                    )
                )
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = RoamDestination.JourneyDetail.route,
                arguments = listOf(
                    navArgument("journeyId") { type = NavType.StringType }
                )
            ) { entry ->
                val journeyId = entry.arguments?.getString("journeyId") ?: return@composable
                val detailViewModel: JourneyDetailViewModel = viewModel(
                    factory = JourneyDetailViewModel.Factory(
                        journeyId = journeyId,
                        repository = container.repository,
                        locationHelper = container.locationHelper,
                        settingsRepo = container.settingsRepository
                    )
                )
                JourneyDetailScreen(
                    viewModel = detailViewModel,
                    locationHelper = container.locationHelper,
                    onBack = { navController.popBackStack() },
                    onOpenOnMap = { id ->
                        navController.navigate(RoamDestination.Map.createRoute(id)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        // Suspended Frosted Pill Bottom Navigation Dock
        AnimatedVisibility(
            visible = showDock,
            enter = fadeIn(tween(260, easing = RoamMotion.IosDeceleration)) +
                slideInVertically(animationSpec = RoamMotion.OffsetSmooth) { (it * 0.85f).toInt() },
            exit = fadeOut(tween(180, easing = RoamMotion.IosDeceleration)) +
                slideOutVertically(animationSpec = RoamMotion.OffsetSmooth) { (it * 0.85f).toInt() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = navBottom + 16.dp)
        ) {
            GlassBottomDock(
                items = roamDockItems,
                selectedRoute = selectedDockRoute,
                onSelect = { item ->
                    val targetRoute = if (item.route == "map") {
                        RoamDestination.Map.createRoute(null)
                    } else {
                        item.route
                    }
                    navController.navigate(targetRoute) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
