package com.fitatlas.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fitatlas.app.ui.screens.BodyPartScreen
import com.fitatlas.app.ui.screens.CategoryScreen
import com.fitatlas.app.ui.screens.ExerciseDetailScreen
import com.fitatlas.app.ui.screens.FavoritesScreen
import com.fitatlas.app.ui.screens.GroupScreen
import com.fitatlas.app.ui.screens.HistoryScreen
import com.fitatlas.app.ui.screens.LibraryScreen
import com.fitatlas.app.ui.screens.MeScreen
import com.fitatlas.app.ui.screens.NutritionScreen
import com.fitatlas.app.ui.screens.OnboardingScreen
import com.fitatlas.app.ui.screens.PlanScreen
import com.fitatlas.app.ui.screens.SearchScreen
import com.fitatlas.app.ui.screens.SessionScreen
import com.fitatlas.app.ui.screens.SettingsScreen
import com.fitatlas.app.ui.screens.TodayScreen
import com.fitatlas.app.ui.screens.SubGroupScreen
import com.fitatlas.app.ui.screens.TimerScreen
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.three.Library3DScreen
import com.fitatlas.app.ui.three.LicensesScreen
import com.fitatlas.app.ui.three.Viewer3DScreen

object Routes {
    const val TODAY = "today"
    const val PLAN = "plan"
    const val LIBRARY = "library"
    const val NUTRITION = "nutrition"
    const val ME = "me"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ONBOARDING = "onboarding"
    const val LIBRARY_3D = "library3d"
    const val LICENSES = "licenses"
    fun viewer3d(target: String) = "viewer3d/" + android.net.Uri.encode(target)
    fun session(week: Int, day: Int) = "session/$week/$day"
    fun category(id: String) = "category/$id"
    fun group(id: String) = "group/$id"
    fun sub(id: String) = "sub/$id"
    fun exercise(id: String) = "exercise/$id"
    fun bodyPart(id: String) = "bodypart/$id"
    fun timerExercise(id: String) = "timer/exercise/$id"
    fun timerGroup(id: String) = "timer/group/$id"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.TODAY, "Today", Icons.Rounded.Home),
    Tab(Routes.PLAN, "Plan", Icons.Rounded.DateRange),
    Tab(Routes.LIBRARY, "Library", Icons.Rounded.FitnessCenter),
    Tab(Routes.NUTRITION, "Nutrition", Icons.Rounded.Restaurant),
    Tab(Routes.ME, "Me", Icons.Rounded.Person),
)

/** Navigation helper passed to screens. */
class Nav(private val controller: NavHostController) {
    fun to(route: String) = controller.navigate(route) { launchSingleTop = true }
    fun back() { controller.popBackStack() }

    /**
     * Switch bottom-bar tab. Today is the start destination, so it is reached by popping back to it —
     * using restoreState for the start destination would bring back the stack we just left (the old bug).
     */
    fun tab(route: String) {
        if (route == Routes.TODAY) {
            if (!controller.popBackStack(Routes.TODAY, inclusive = false)) {
                controller.navigate(Routes.TODAY) { popUpTo(controller.graph.id) { inclusive = true }; launchSingleTop = true }
            }
            return
        }
        controller.navigate(route) {
            popUpTo(controller.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val controller = rememberNavController()
    val nav = remember(controller) { Nav(controller) }
    val backStack by controller.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }
    val profile by vm.profile.collectAsStateWithLifecycle()
    var askedOnboarding by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(profile.onboarded) {
        if (!profile.onboarded && !askedOnboarding) {
            askedOnboarding = true
            controller.navigate(Routes.ONBOARDING)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = FitTheme.extra.card, tonalElevation = 0.dp) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { nav.tab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = FitTheme.extra.muted,
                                unselectedTextColor = FitTheme.extra.muted,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(controller, startDestination = Routes.TODAY, modifier = Modifier.padding(padding)) {
            composable(Routes.TODAY) { TodayScreen(vm, nav) }
            composable(Routes.PLAN) { PlanScreen(vm, nav) }
            composable(Routes.LIBRARY) { LibraryScreen(vm, nav) }
            composable(Routes.NUTRITION) { NutritionScreen(vm, nav) }
            composable(Routes.ME) { MeScreen(vm, nav) }
            composable(Routes.SEARCH) { SearchScreen(vm, nav) }
            composable(Routes.FAVORITES) { FavoritesScreen(vm, nav) }
            composable(Routes.HISTORY) { HistoryScreen(vm, nav) }
            composable(Routes.SETTINGS) { SettingsScreen(vm, nav) }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(vm, nav, onDone = {
                    controller.popBackStack(Routes.TODAY, inclusive = false)
                    nav.tab(Routes.PLAN)
                })
            }
            composable("session/{week}/{day}") {
                SessionScreen(
                    vm, nav,
                    week = it.arguments?.getString("week")?.toIntOrNull() ?: 1,
                    day = it.arguments?.getString("day")?.toIntOrNull() ?: 0,
                )
            }
            composable("category/{id}") { CategoryScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("group/{id}") { GroupScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("sub/{id}") { SubGroupScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("exercise/{id}") { ExerciseDetailScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable(Routes.LIBRARY_3D) { Library3DScreen(vm, nav) }
            composable(Routes.LICENSES) { LicensesScreen(vm, nav) }
            composable("viewer3d/{target}") { Viewer3DScreen(vm, nav, it.arguments?.getString("target").orEmpty()) }
            composable("bodypart/{id}") { BodyPartScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("timer/{mode}/{id}") {
                TimerScreen(
                    vm, nav,
                    mode = it.arguments?.getString("mode").orEmpty(),
                    id = it.arguments?.getString("id").orEmpty(),
                )
            }
        }
    }
}

