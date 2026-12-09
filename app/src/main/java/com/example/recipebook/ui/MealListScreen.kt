// Реализовать категории, поиск и избранное: список блюд категории, результаты поиска.

package com.example.recipebook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R

@Composable
fun MealListScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MealListViewModel = viewModel(factory = MealListViewModel.Factory)
) {
    val state by viewModel.content.collectAsStateWithLifecycle()
    val title = when (viewModel.kind) {
        ListKind.CATEGORY -> categoryLabel(viewModel.value)
        ListKind.SEARCH -> stringResource(R.string.title_search, viewModel.value)
        ListKind.INGREDIENT -> stringResource(R.string.title_ingredient, viewModel.value)
    }

    GlassScreen(title = title, onBack = onBack, modifier = modifier) { padding ->
        val box = Modifier.fillMaxSize()
        when (val current = state) {
            is Load.Loading -> LoadingBox(box.padding(padding))
            is Load.Failed -> ErrorBox(current, onRetry = viewModel::load, modifier = box.padding(padding))
            is Load.Ready -> {
                if (current.data.items.isEmpty()) {
                    EmptyBox(
                        title = stringResource(R.string.nothing_found),
                        hint = if (current.data.hidden > 0) {
                            stringResource(R.string.nothing_found_hidden, current.data.hidden)
                        } else {
                            stringResource(R.string.nothing_found_hint)
                        },
                        icon = Icons.Filled.Search,
                        modifier = box.padding(padding)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = box
                    ) {
                        current.cachedAt?.let { stamp ->
                            item { OfflineBanner(stamp) }
                        }
                        if (current.data.hidden > 0) {
                            item {
                                Text(
                                    text = stringResource(R.string.hidden_by_prefs, current.data.hidden),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(current.data.items, key = { it.id }) { item ->
                            MealCard(
                                name = item.name,
                                subtitle = subtitle(item),
                                thumb = item.thumb,
                                onClick = { onOpen(item.id) },
                                trailing = {
                                    if (item.saved) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = stringResource(R.string.in_favorites),
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.padding(end = 8.dp)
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
}

private fun subtitle(item: MealItem): String =
    listOf(categoryLabel(item.category).takeIf { item.category.isNotEmpty() }, item.area.takeIf { it.isNotEmpty() })
        .filterNotNull()
        .joinToString(" · ")
