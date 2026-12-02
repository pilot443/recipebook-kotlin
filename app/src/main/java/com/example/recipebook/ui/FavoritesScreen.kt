// Реализовать избранное и поиск по сохранённым рецептам. Room — для избранных рецептов.

@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.recipebook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_favorites)) }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                singleLine = true,
                label = { Text(stringResource(R.string.search_favorites)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (items.isEmpty()) {
                if (query.isBlank()) {
                    EmptyBox(
                        title = stringResource(R.string.no_favorites),
                        hint = stringResource(R.string.no_favorites_hint)
                    )
                } else {
                    EmptyBox(
                        title = stringResource(R.string.nothing_found),
                        hint = stringResource(R.string.nothing_found_favorites)
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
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
            }
        }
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
