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
import com.example.finalprojectgroup4.features.map.ApiCheckScreen
import com.example.finalprojectgroup4.features.map.MapScreen
import com.example.finalprojectgroup4.features.splash.SplashScreen
import com.example.finalprojectgroup4.ui.theme.BarColors

/**
 * The whole navigation graph: one NavHost with bottom tabs (Home, Map, Check-ins)
 * and stack screens (Splash, Login, Detail, New, Edit).
 *
 * Screens never receive the NavController. They get lambdas such as onAddCheckin,
 * and this file decides where each one goes.
 *
 * Layout: a plain Column (no Scaffold here). The NavHost fills the space and the bottom bar
 * sits under it on the three tabs. Each screen owns its own Scaffold and window insets, so
 * screens that want to draw edge-to-edge (Splash, and later the Map) can.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    // One AuthViewModel for the whole app: Splash, Login and logout share its signed-in state
    val authViewModel: AuthViewModel = viewModel()

    // Watch the current route so the bottom bar knows which tab is selected
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = BottomTab.entries.any { it.route == currentRoute }

    // The system's status bar and navigation bar sit on top of our screens (edge-to-edge).
    // Over our indigo bars they must be transparent with white icons; elsewhere they use the
    // system default for the theme (dark icons in light mode, with a light scrim behind the
    // 3-button navigation on older Android versions).
    // Splash and Login have no top bar; Detail and the form have no bottom bar.
    val activity = LocalActivity.current as? ComponentActivity
    val isLightTheme = BarColors.isLightTheme

    // The status bar follows the screen that is fully showing. While two screens animate
    // between each other, visibleEntries holds both, so it keeps the previous value until the
    // animation ends instead of switching while the old screen's top bar is still on screen.
    val visibleEntries by navController.visibleEntries.collectAsState()
    val settledRoute = visibleEntries.singleOrNull()?.destination?.route
    var statusOverTopBar by remember { mutableStateOf(false) }
    LaunchedEffect(settledRoute) {
        if (settledRoute != null) statusOverTopBar = settledRoute !in ROUTES_WITHOUT_TOP_BAR
    }

    // The bottom bar appears and disappears at once, so the navigation bar follows it directly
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
                // When the bottom bar is showing, it already pads itself above the system
                // navigation bar, so the screen above it must not add that space again.
                // The status bar inset is never touched here; each screen handles its own.
                .then(
                    if (showBottomBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                    else Modifier
                )
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        // A user who signed in earlier (Firebase remembers them) skips Login
                        val next = if (authViewModel.signedIn.value) Routes.HOME else Routes.LOGIN
                        navController.navigate(next) {
                            // Remove Splash so Back does not return to it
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
                            // Remove Login so Back from Home leaves the app instead of returning to it
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) { entry ->
                HomeScreen(
                    onAddCheckin = { navController.navigate(Routes.NEW) },
                    // TODO (Track B/D): pass the venue to New check-in so its fields are filled in
                    onVenueCheckIn = { navController.navigate(Routes.NEW) },
                    onCheckinClick = { id -> navController.openDetail(from = entry, checkinId = id) },
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate(Routes.LOGIN) {
                            // Clear the whole back stack so Back cannot return to signed-in screens
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.MAP) { entry ->
                MapScreen(
                    onOpenApiCheck = { navController.navigate(Routes.API_CHECK) },
                    onCheckinClick = { id -> navController.openDetail(from = entry, checkinId = id) }
                )
            }

            composable(Routes.API_CHECK) {
                ApiCheckScreen(onBack = { navController.popBackStack() })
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

/**
 * The bottom navigation bar, built from the BottomTab enum.
 * Same brand colours as SpotTopBar (see BarColors); the selected tab gets a contrasting pill.
 */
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
                // The label below already names the tab, so TalkBack shouldn't read it twice
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(label) },
                colors = itemColors
            )
        }
    }
}

/** Screens drawn without SpotTopBar, so the status bar sits on the plain background. */
private val ROUTES_WITHOUT_TOP_BAR = setOf(Routes.SPLASH, Routes.LOGIN)

/** The scrims enableEdgeToEdge uses by default behind 3-button navigation on older Android. */
private val DEFAULT_LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DEFAULT_DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

/**
 * Standard tab switch: keeps Home at the bottom of the back stack, avoids stacking
 * duplicate copies of a tab, and restores each tab's state when you come back to it.
 */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Opens a check-in's Detail screen, but only while the screen it's tapped from is fully
 * showing (RESUMED). A quick double tap would otherwise push two Detail screens, so Back
 * (or Delete) would land on a second copy instead of returning to the list.
 */
private fun NavHostController.openDetail(from: NavBackStackEntry, checkinId: String) {
    if (from.lifecycle.currentState == Lifecycle.State.RESUMED) {
        navigate(Routes.detail(checkinId))
    }
}
