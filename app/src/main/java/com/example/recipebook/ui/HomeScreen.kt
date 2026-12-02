// Реализовать категории, ингредиенты и поиск. Экраны, навигация, управление состоянием.

package com.example.recipebook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import com.example.recipebook.data.model.Category

@Composable
fun HomeScreen(
    onCategory: (String) -> Unit,
    onSearch: (ListKind, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = viewModel(factory = RecipesViewModel.Factory)
) {
    val state by viewModel.categories.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var byIngredient by rememberSaveable { mutableStateOf(false) }

    fun submit() {
        if (query.isBlank()) return
        onSearch(if (byIngredient) ListKind.INGREDIENT else ListKind.SEARCH, query.trim())
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = {
                        Text(
                            stringResource(
                                if (byIngredient) R.string.search_hint_ingredient
                                else R.string.search_hint_name
                            )
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = ::submit, enabled = query.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.search)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
                ) {
                    FilterChip(
                        selected = !byIngredient,
                        onClick = { byIngredient = false },
                        label = { Text(stringResource(R.string.by_name)) }
                    )
                    FilterChip(
                        selected = byIngredient,
                        onClick = { byIngredient = true },
                        label = { Text(stringResource(R.string.by_ingredient)) }
                    )
                }
                SectionTitle(stringResource(R.string.categories))
            }
        }
        when (val current = state) {
            is Load.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                LoadingBox(Modifier.padding(vertical = 48.dp))
            }
            is Load.Failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                ErrorBox(current, onRetry = viewModel::load)
            }
            is Load.Ready -> {
                if (current.data.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyBox(
                            title = stringResource(R.string.no_categories),
                            hint = stringResource(R.string.no_categories_hint)
                        )
                    }
                }
                items(current.data, key = { it.id }) { category ->
                    CategoryCard(category, onClick = { onCategory(category.name) })
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(category: Category, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Photo(
            url = category.thumb,
            scale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.5f)
        )
        Text(
            text = categoryLabel(category.name),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(12.dp)
        )
    }
}
