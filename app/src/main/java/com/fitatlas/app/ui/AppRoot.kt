package com.fitatlas.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.fitatlas.app.ui.screens.HomeScreen
import com.fitatlas.app.ui.screens.ProfileScreen
import com.fitatlas.app.ui.screens.SearchScreen
import com.fitatlas.app.ui.screens.SubGroupScreen
import com.fitatlas.app.ui.screens.TimerScreen
import com.fitatlas.app.ui.theme.FitTheme

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val PROFILE = "profile"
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
    Tab(Routes.HOME, "Home", Icons.Rounded.Home),
    Tab(Routes.SEARCH, "Explore", Icons.Rounded.Search),
    Tab(Routes.FAVORITES, "Saved", Icons.Rounded.FavoriteBorder),
    Tab(Routes.HISTORY, "History", Icons.Rounded.History),
    Tab(Routes.PROFILE, "Profile", Icons.Rounded.Person),
)

/** Navigation helper passed to screens. */
class Nav(private val controller: NavHostController) {
    fun to(route: String) = controller.navigate(route) { launchSingleTop = true }
    fun back() { controller.popBackStack() }
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val controller = rememberNavController()
    val nav = remember(controller) { Nav(controller) }
    val backStack by controller.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = FitTheme.extra.card, tonalElevation = 0.dp) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                controller.navigate(tab.route) {
                                    popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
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
        NavHost(controller, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) { HomeScreen(vm, nav) }
            composable(Routes.SEARCH) { SearchScreen(vm, nav) }
            composable(Routes.FAVORITES) { FavoritesScreen(vm, nav) }
            composable(Routes.HISTORY) { HistoryScreen(vm) }
            composable(Routes.PROFILE) { ProfileScreen(vm) }
            composable("category/{id}") { CategoryScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("group/{id}") { GroupScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("sub/{id}") { SubGroupScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
            composable("exercise/{id}") { ExerciseDetailScreen(vm, nav, it.arguments?.getString("id").orEmpty()) }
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

