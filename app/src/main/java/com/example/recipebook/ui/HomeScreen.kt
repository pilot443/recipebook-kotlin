// Реализовать категории, ингредиенты и поиск. Экраны, навигация, управление состоянием.

package com.example.recipebook.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import com.example.recipebook.data.model.Category
import com.example.recipebook.data.model.Meal
import com.example.recipebook.ui.glass.GlassOver
import com.example.recipebook.ui.glass.glass
import com.example.recipebook.ui.glass.photoInk
import com.example.recipebook.ui.theme.CardInnerShape
import com.example.recipebook.ui.theme.CardShape
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun HomeScreen(
    onCategory: (String) -> Unit,
    onSearch: (ListKind, String) -> Unit,
    onOpenMeal: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = viewModel(factory = RecipesViewModel.Factory)
) {
    val state by viewModel.categories.collectAsStateWithLifecycle()
    val day by viewModel.dayMeal.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var byIngredient by rememberSaveable { mutableStateOf(false) }
    val offlineAt = listOfNotNull(state.cachedAtOrNull(), day.cachedAtOrNull()).minOrNull()

    fun submit() {
        if (query.isBlank()) return
        onSearch(if (byIngredient) ListKind.INGREDIENT else ListKind.SEARCH, query.trim())
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop() + 20.dp,
            bottom = tabBarClearance()
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenTitle(
                title = stringResource(R.string.home_title),
                subtitle = stringResource(R.string.home_subtitle)
            )
        }
        if (offlineAt != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { OfflineBanner(offlineAt) }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SearchCapsule(
                    value = query,
                    onValueChange = { query = it },
                    hint = stringResource(
                        if (byIngredient) R.string.search_hint_ingredient else R.string.search_hint_name
                    ),
                    onSearch = ::submit,
                    haze = null
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TonalChip(
                        text = stringResource(R.string.by_name),
                        selected = !byIngredient,
                        onClick = { byIngredient = false }
                    )
                    TonalChip(
                        text = stringResource(R.string.by_ingredient),
                        selected = byIngredient,
                        onClick = { byIngredient = true }
                    )
                }
            }
        }
        when (val current = day) {
            is Load.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.meal_of_day))
                    PaperCard(Modifier.fillMaxWidth().aspectRatio(1.2f)) { LoadingBox() }
                }
            }
            is Load.Failed -> Unit
            is Load.Ready -> item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.meal_of_day))
                    MealOfDayCard(current.data, onClick = { onOpenMeal(current.data.id) })
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionTitle(stringResource(R.string.categories), Modifier.padding(top = 8.dp))
        }
        when (val current = state) {
            is Load.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                LoadingBox(Modifier.padding(vertical = 48.dp))
            }
            is Load.Failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                ErrorBox(current, onRetry = viewModel::load, modifier = Modifier.padding(vertical = 24.dp))
            }
            is Load.Ready -> {
                if (current.data.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyBox(
                            title = stringResource(R.string.no_categories),
                            hint = stringResource(R.string.no_categories_hint),
                            modifier = Modifier.padding(vertical = 24.dp)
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
private fun MealOfDayCard(meal: Meal, onClick: () -> Unit) {
    val haze = rememberHazeState()
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.2f)
            .clip(CardShape)
            .clickable(onClick = onClick)
    ) {
        Photo(meal.thumb, Modifier.fillMaxSize().hazeSource(haze))
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(8.dp)
                .glass(haze, CardInnerShape, GlassOver.Photo, elevation = 0.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = meal.name,
                style = MaterialTheme.typography.titleLarge,
                color = photoInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOf(categoryLabel(meal.category), meal.area).filter { it.isNotEmpty() }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryCard(category: Category, onClick: () -> Unit) {
    PaperCard(onClick = onClick) {
        Photo(
            url = category.thumb,
            scale = ContentScale.Fit,
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth()
                .aspectRatio(1.5f)
                .clip(CardInnerShape)
        )
        Text(
            text = categoryLabel(category.name),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp, top = 4.dp)
        )
    }
}
