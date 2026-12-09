// Интерфейс и навигация: не менее 3 экранов, Jetpack Compose, Navigation, Material Design 3.
// Плавающая стеклянная панель вкладок (Liquid Glass).

package com.example.recipebook.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.recipebook.R
import com.example.recipebook.ui.glass.AmbientBackground
import com.example.recipebook.ui.glass.glass
import com.example.recipebook.ui.theme.Capsule
import com.example.recipebook.ui.theme.appColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private const val HOME = "home"
private const val FAVORITES = "favorites"
private const val PLAN = "plan"
private const val SHOPPING = "shopping"
private const val MORE = "more"
private const val NOTES = "notes"
private const val SETTINGS = "settings"
private const val LIST = "list/{kind}/{value}"
private const val MEAL = "meal/{id}"
private const val COOK = "cook/{id}"
private const val WEB = "web/{title}/{url}"

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(HOME, R.string.tab_recipes, Icons.Filled.Home),
    Tab(FAVORITES, R.string.tab_favorites, Icons.Filled.Favorite),
    Tab(PLAN, R.string.tab_plan, Icons.Filled.DateRange),
    Tab(SHOPPING, R.string.tab_shopping, Icons.Filled.ShoppingCart),
    Tab(MORE, R.string.tab_more, Icons.Filled.Menu)
)

private fun NavController.openList(kind: ListKind, value: String) =
    navigate("list/${kind.name}/${Uri.encode(value)}")

private fun NavController.openMeal(id: String) = navigate("meal/${Uri.encode(id)}")

private fun NavController.openCook(id: String) = navigate("cook/${Uri.encode(id)}")

private fun NavController.openWeb(title: String, url: String) =
    navigate("web/${Uri.encode(title)}/${Uri.encode(url)}")

@Composable
fun RecipeApp() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val haze = rememberHazeState()
    val selected = tabs.indexOfFirst { it.route == route }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .hazeSource(haze)
        ) {
            AmbientBackground(Modifier.matchParentSize())
            NavHost(
                navController = nav,
                startDestination = HOME,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.98f) },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.98f) },
                popExitTransition = { fadeOut(tween(160)) }
            ) {
                composable(HOME) {
                    HomeScreen(
                        onCategory = { nav.openList(ListKind.CATEGORY, it) },
                        onSearch = { kind, text -> nav.openList(kind, text) },
                        onOpenMeal = nav::openMeal
                    )
                }
                composable(FAVORITES) { FavoritesScreen(onOpen = nav::openMeal) }
                composable(PLAN) { PlannerScreen(onOpenMeal = nav::openMeal) }
                composable(SHOPPING) { ShoppingScreen(onOpenMeal = nav::openMeal) }
                composable(MORE) {
                    MoreScreen(
                        onNotes = { nav.navigate(NOTES) },
                        onSettings = { nav.navigate(SETTINGS) }
                    )
                }
                composable(NOTES) {
                    NotesScreen(onBack = { nav.popBackStack() }, onOpenMeal = nav::openMeal)
                }
                composable(SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
                composable(LIST) {
                    MealListScreen(onBack = { nav.popBackStack() }, onOpen = nav::openMeal)
                }
                composable(MEAL) {
                    DetailScreen(
                        onBack = { nav.popBackStack() },
                        onOpenWeb = nav::openWeb,
                        onCook = nav::openCook
                    )
                }
                composable(COOK) { CookScreen(onClose = { nav.popBackStack() }) }
                composable(WEB) { backStack ->
                    WebScreen(
                        title = backStack.arguments?.getString("title").orEmpty(),
                        url = backStack.arguments?.getString("url").orEmpty(),
                        onBack = { nav.popBackStack() }
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = selected >= 0,
            enter = fadeIn(tween(250)) + slideInVertically(spring(dampingRatio = 0.75f)) { it },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            GlassTabBar(
                selected = selected.coerceAtLeast(0),
                haze = haze,
                onSelect = { index ->
                    nav.navigate(tabs[index].route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
private fun GlassTabBar(selected: Int, haze: HazeState, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(68.dp)
            .glass(haze, Capsule, elevation = 14.dp)
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            val itemWidth = maxWidth / tabs.size
            val x by animateDpAsState(
                targetValue = itemWidth * selected,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "lens"
            )
            Box(
                Modifier
                    .offset { IntOffset(x.roundToPx(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(Capsule)
                    .background(scheme.primaryContainer.copy(alpha = 0.75f))
                    .border(1.dp, appColors.rim.copy(alpha = 0.45f), Capsule)
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    val active = index == selected
                    val tint = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(Capsule)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) { onSelect(index) }
                    ) {
                        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
