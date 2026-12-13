package com.example.finalprojectgroup4.navigation

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.finalprojectgroup4.features.auth.AuthViewModel
import com.example.finalprojectgroup4.features.auth.LoginScreen
import com.example.finalprojectgroup4.features.checkins.CheckinDetailScreen
import com.example.finalprojectgroup4.features.checkins.CheckinListScreen
import com.example.finalprojectgroup4.features.checkins.NewCheckinScreen
import com.example.finalprojectgroup4.features.home.HomeScreen
import com.example.finalprojectgroup4.features.home.HomeViewModel
import com.example.finalprojectgroup4.features.map.MapScreen
import com.example.finalprojectgroup4.features.map.MapViewModel
import com.example.finalprojectgroup4.features.splash.SplashScreen
import com.example.finalprojectgroup4.ui.theme.BarColors

/**
 * The navigation graph: bottom tabs (Home, Map, Check-ins) and the screens opened
 * on top (Splash, Login, Detail, New, Edit), with the bottom bar under the tabs.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    // one AuthViewModel shared by Splash, Login and logout
    val authViewModel: AuthViewModel = viewModel()

    // current route, for the selected tab
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = BottomTab.entries.any { it.route == currentRoute }

    // system bars: white icons over our indigo bars, the theme's default elsewhere
    val activity = LocalActivity.current as? ComponentActivity
    val isLightTheme = BarColors.isLightTheme

    // the status bar changes once a screen change has finished
    val visibleEntries by navController.visibleEntries.collectAsState()
    val settledRoute = visibleEntries.singleOrNull()?.destination?.route
    var statusOverTopBar by remember { mutableStateOf(false) }
    LaunchedEffect(settledRoute) {
        if (settledRoute != null) statusOverTopBar = settledRoute !in ROUTES_WITHOUT_TOP_BAR
    }

    // the navigation bar follows the bottom bar
    LaunchedEffect(activity, isLightTheme, statusOverTopBar, showBottomBar) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (statusOverTopBar) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle = if (showBottomBar) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.auto(DEFAULT_LIGHT_SCRIM, DEFAULT_DARK_SCRIM)
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .weight(1f)
                // the bottom bar already leaves room for the system navigation bar
                .then(
                    if (showBottomBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                    else Modifier
                )
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        // already signed in: skip Login
                        val next = if (authViewModel.signedIn.value) Routes.HOME else Routes.LOGIN
                        navController.navigate(next) {
                            // remove Splash from Back
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.LOGIN) {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoggedIn = {
                        navController.navigate(Routes.HOME) {
                            // remove Login from Back
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) { entry ->
                HomeScreen(
                    onAddCheckin = { navController.navigate(Routes.NEW) },
                    onVenueCheckIn = { venueId -> navController.navigate(Routes.newFromVenue(venueId)) },
                    onCheckinClick = { id -> navController.openDetail(from = entry, checkinId = id) },
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate(Routes.LOGIN) {
                            // clear Back so it can't return to signed-in screens
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.MAP) { entry ->
                MapScreen(
                    onCheckinClick = { id -> navController.openDetail(from = entry, checkinId = id) },
                    onVenueCheckIn = { venueId -> navController.navigate(Routes.newFromVenue(venueId)) }
                )
            }

            composable(Routes.CHECKINS) { entry ->
                CheckinListScreen(
                    onAddCheckin = { navController.navigate(Routes.NEW) },
                    onCheckinClick = { id -> navController.openDetail(from = entry, checkinId = id) }
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.StringType })
            ) {
                CheckinDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.edit(id)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable(Routes.NEW) {
                NewCheckinScreen(
                    onClose = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.NEW_FROM_VENUE,
                arguments = listOf(navArgument(Routes.ARG_VENUE_ID) { type = NavType.StringType })
            ) { entry ->
                val venueId = entry.arguments?.getString(Routes.ARG_VENUE_ID).orEmpty()
                // the screen the Check in button was on, found once
                val source = remember(entry) { navController.previousBackStackEntry }
                // the venue from that screen's ViewModel; null opens an empty form
                val venue = when (source?.destination?.route) {
                    Routes.HOME -> viewModel<HomeViewModel>(source).venue(venueId)
                    Routes.MAP -> viewModel<MapViewModel>(source).venue(venueId)
                    else -> null
                }
                NewCheckinScreen(
                    onClose = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    startVenue = venue
                )
            }

            composable(
                route = Routes.EDIT,
                arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.StringType })
            ) {
                NewCheckinScreen(
                    onClose = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
        }

        if (showBottomBar) {
            SpotBottomBar(
                currentRoute = currentRoute,
                onTabSelected = { tab -> navController.navigateToTab(tab.route) }
            )
        }
    }
}

// the bottom navigation bar, one item per BottomTab
@Composable
private fun SpotBottomBar(
    currentRoute: String?,
    onTabSelected: (BottomTab) -> Unit
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = BarColors.onIndicator,
        selectedTextColor = BarColors.content,
        indicatorColor = BarColors.indicator,
        unselectedIconColor = BarColors.content,
        unselectedTextColor = BarColors.content
    )

    NavigationBar(containerColor = BarColors.container) {
        BottomTab.entries.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onTabSelected(tab) },
                // the label already names the tab
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(label) },
                colors = itemColors
            )
        }
    }
}

// screens without a top bar
private val ROUTES_WITHOUT_TOP_BAR = setOf(Routes.SPLASH, Routes.LOGIN)

// default scrims behind 3-button navigation on older Android
private val DEFAULT_LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DEFAULT_DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

// switches tab, keeping each tab's state
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

// opens a check-in's Detail; ignores a double tap
private fun NavHostController.openDetail(from: NavBackStackEntry, checkinId: String) {
    if (from.lifecycle.currentState == Lifecycle.State.RESUMED) {
        navigate(Routes.detail(checkinId))
    }
}
