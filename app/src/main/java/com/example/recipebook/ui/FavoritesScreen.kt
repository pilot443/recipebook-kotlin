// Реализовать избранное и поиск по сохранённым рецептам. Room — для избранных рецептов.

package com.example.recipebook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen(
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = viewModel(factory = FavoritesViewModel.Factory)
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val removedText = stringResource(R.string.removed_from_favorites)
    val undoText = stringResource(R.string.undo)

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop() + 20.dp,
                bottom = tabBarClearance()
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                ScreenTitle(
                    title = stringResource(R.string.tab_favorites),
                    subtitle = stringResource(R.string.favorites_subtitle)
                )
            }
            item {
                SearchCapsule(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    hint = stringResource(R.string.search_favorites),
                    onSearch = {},
                    haze = null,
                    modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                )
            }
            if (items.isEmpty()) {
                item {
                    if (query.isBlank()) {
                        EmptyBox(
                            title = stringResource(R.string.no_favorites),
                            hint = stringResource(R.string.no_favorites_hint),
                            icon = Icons.Filled.Favorite,
                            modifier = Modifier.padding(vertical = 40.dp)
                        )
                    } else {
                        EmptyBox(
                            title = stringResource(R.string.nothing_found),
                            hint = stringResource(R.string.nothing_found_favorites),
                            icon = Icons.Filled.Search,
                            modifier = Modifier.padding(vertical = 40.dp)
                        )
                    }
                }
            }
            items(items, key = { it.meal.id }) { item ->
                MealCard(
                    name = item.meal.name,
                    subtitle = favoriteSubtitle(item),
                    thumb = item.meal.thumb,
                    onClick = { onOpen(item.meal.id) },
                    trailing = {
                        IconButton(onClick = {
                            viewModel.remove(item.meal)
                            scope.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                val result = snackbar.showSnackbar(
                                    message = removedText,
                                    actionLabel = undoText
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.undoRemove()
                                }
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = stringResource(R.string.remove_favorite),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = tabBarClearance() - 8.dp)
        ) { SnackbarHost(snackbar) }
    }
}

@Composable
private fun favoriteSubtitle(item: FavoriteItem): String {
    val parts = mutableListOf<String>()
    if (item.meal.category.isNotEmpty()) parts += categoryLabel(item.meal.category)
    if (item.meal.area.isNotEmpty()) parts += item.meal.area
    if (item.notes > 0) parts += stringResource(R.string.notes_count, item.notes)
    if (item.conflicts.isNotEmpty()) parts += stringResource(R.string.has_conflicts)
    return parts.joinToString(" · ")
}
