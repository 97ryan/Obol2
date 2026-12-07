package app.obol.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.obol.R
import app.obol.domain.model.UserSettings
import app.obol.ui.activity.ActivityScreen
import app.obol.ui.categories.CategoriesScreen
import app.obol.ui.changelog.ChangelogScreen
import app.obol.ui.onboarding.OnboardingScreen
import app.obol.ui.overview.OverviewScreen
import app.obol.ui.periodic.PeriodicEditorScreen
import app.obol.ui.periodic.PeriodicScreen
import app.obol.ui.settings.SettingsScreen
import app.obol.ui.transaction.TransactionEditorScreen
import kotlin.reflect.KClass

private enum class TopLevel(val route: Any, val routeClass: KClass<*>, val icon: ImageVector, val label: Int) {
    OVERVIEW(OverviewRoute, OverviewRoute::class, Icons.Rounded.PieChart, R.string.nav_overview),
    ACTIVITY(ActivityRoute, ActivityRoute::class, Icons.AutoMirrored.Rounded.ReceiptLong, R.string.nav_activity),
    PERIODIC(PeriodicRoute, PeriodicRoute::class, Icons.Rounded.Autorenew, R.string.nav_periodic),
    SETTINGS(SettingsRoute, SettingsRoute::class, Icons.Rounded.Settings, R.string.nav_settings),
}

private fun NavHostController.navigateTopLevel(route: Any) = navigate(route) {
    // Overview is always the root once onboarding is done.
    popUpTo<OverviewRoute> { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun ObolApp(settings: UserSettings) {
    val nav = rememberNavController()
    // Decided once: later settings changes must not rebuild the graph.
    val start: Any = remember { if (settings.onboardingComplete) OverviewRoute else OnboardingRoute }
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val showBar = TopLevel.entries.any { top -> destination?.hierarchy?.any { it.hasRoute(top.routeClass) } == true }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = showBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                NavigationBar {
                    TopLevel.entries.forEach { top ->
                        val selected = destination?.hierarchy?.any { it.hasRoute(top.routeClass) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.navigateTopLevel(top.route) },
                            icon = { Icon(top.icon, contentDescription = null) },
                            label = { Text(stringResource(top.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = start,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            // Material "fade through": quick fade-out, gentle fade+scale in.
            enterTransition = { fadeIn(tween(220, delayMillis = 70)) + scaleIn(tween(220, delayMillis = 70), initialScale = 0.97f) },
            exitTransition = { fadeOut(tween(90)) },
            popEnterTransition = { fadeIn(tween(220, delayMillis = 70)) + scaleIn(tween(220, delayMillis = 70), initialScale = 0.97f) },
            popExitTransition = { fadeOut(tween(90)) },
        ) {
            composable<OnboardingRoute> {
                OnboardingScreen(onFinished = {
                    nav.navigate(OverviewRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                })
            }
            composable<OverviewRoute> {
                OverviewScreen(
                    onAddTransaction = { income -> nav.navigate(TransactionEditorRoute(income = income)) },
                    onOpenTransaction = { id -> nav.navigate(TransactionEditorRoute(id = id)) },
                    onSeeAllActivity = { nav.navigateTopLevel(ActivityRoute) },
                    onOpenSettings = { nav.navigateTopLevel(SettingsRoute) },
                )
            }
            composable<ActivityRoute> {
                ActivityScreen(
                    onAddTransaction = { nav.navigate(TransactionEditorRoute()) },
                    onOpenTransaction = { id -> nav.navigate(TransactionEditorRoute(id = id)) },
                )
            }
            composable<PeriodicRoute> {
                PeriodicScreen(
                    onAdd = { nav.navigate(PeriodicEditorRoute()) },
                    onOpen = { id -> nav.navigate(PeriodicEditorRoute(id)) },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onOpenCategories = { nav.navigate(CategoriesRoute) },
                    onOpenChangelog = { nav.navigate(ChangelogRoute) },
                )
            }
            composable<TransactionEditorRoute>(
                enterTransition = { slideInVertically(tween(260)) { it / 10 } + fadeIn(tween(200)) },
                popExitTransition = { slideOutVertically(tween(200)) { it / 10 } + fadeOut(tween(160)) },
            ) {
                TransactionEditorScreen(onDone = { nav.popBackStack() })
            }
            composable<PeriodicEditorRoute>(
                enterTransition = { slideInVertically(tween(260)) { it / 10 } + fadeIn(tween(200)) },
                popExitTransition = { slideOutVertically(tween(200)) { it / 10 } + fadeOut(tween(160)) },
            ) {
                PeriodicEditorScreen(onDone = { nav.popBackStack() })
            }
            composable<CategoriesRoute> {
                CategoriesScreen(onBack = { nav.popBackStack() })
            }
            composable<ChangelogRoute> {
                ChangelogScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}

