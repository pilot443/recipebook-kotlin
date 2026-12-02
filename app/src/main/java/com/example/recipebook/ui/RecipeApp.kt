// Интерфейс и навигация: не менее 3 экранов, Jetpack Compose, Navigation, Material Design 3.

package com.example.recipebook.ui

import android.net.Uri
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.recipebook.R

private const val HOME = "home"
private const val FAVORITES = "favorites"
private const val NOTES = "notes"
private const val SETTINGS = "settings"
private const val LIST = "list/{kind}/{value}"
private const val MEAL = "meal/{id}"
private const val WEB = "web/{title}/{url}"

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(HOME, R.string.tab_recipes, Icons.Filled.Home),
    Tab(FAVORITES, R.string.tab_favorites, Icons.Filled.Favorite),
    Tab(NOTES, R.string.tab_notes, Icons.Filled.Create),
    Tab(SETTINGS, R.string.tab_settings, Icons.Filled.Settings)
)

private fun NavController.openList(kind: ListKind, value: String) =
    navigate("list/${kind.name}/${Uri.encode(value)}")

private fun NavController.openMeal(id: String) = navigate("meal/${Uri.encode(id)}")

private fun NavController.openWeb(title: String, url: String) =
    navigate("web/${Uri.encode(title)}/${Uri.encode(url)}")

@Composable
fun RecipeApp() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = HOME,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable(HOME) {
                HomeScreen(
                    onCategory = { nav.openList(ListKind.CATEGORY, it) },
                    onSearch = { kind, text -> nav.openList(kind, text) }
                )
            }
            composable(FAVORITES) { FavoritesScreen(onOpen = nav::openMeal) }
            composable(NOTES) { NotesScreen(onOpenMeal = nav::openMeal) }
            composable(SETTINGS) { SettingsScreen() }
            composable(LIST) {
                MealListScreen(onBack = { nav.popBackStack() }, onOpen = nav::openMeal)
            }
            composable(MEAL) {
                DetailScreen(onBack = { nav.popBackStack() }, onOpenWeb = nav::openWeb)
            }
            composable(WEB) { backStack ->
                WebScreen(
                    title = backStack.arguments?.getString("title").orEmpty(),
                    url = backStack.arguments?.getString("url").orEmpty(),
                    onBack = { nav.popBackStack() }
                )
            }
        }
    }
}
