// План недели: три приёма пищи на каждый день, блюда из избранного, ингредиенты плана уходят в покупки.

@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.recipebook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import com.example.recipebook.data.model.Meal
import com.example.recipebook.ui.glass.GlassButton
import com.example.recipebook.ui.theme.CardInnerShape
import com.example.recipebook.ui.theme.SheetShape
import com.example.recipebook.ui.theme.appColors
import java.util.Calendar

private data class Slot(val day: Int, val slot: Int)

@Composable
fun PlannerScreen(
    onOpenMeal: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlannerViewModel = viewModel(factory = PlannerViewModel.Factory)
) {
    val plan by viewModel.plan.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val days = stringArrayResource(R.array.week_days)
    val slots = stringArrayResource(R.array.meal_slots)
    var picking by remember { mutableStateOf<Slot?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val addedText = stringResource(R.string.plan_added_to_shopping)
    val emptyText = stringResource(R.string.plan_nothing_to_add)
    val today = remember {
        (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    LaunchedEffect(viewModel) {
        viewModel.added.collect { count ->
            snackbar.showSnackbar(if (count > 0) addedText.format(count) else emptyText)
        }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop() + 20.dp,
                bottom = tabBarClearance()
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                ScreenTitle(
                    title = stringResource(R.string.tab_plan),
                    subtitle = stringResource(R.string.plan_subtitle)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = stringResource(R.string.plan_to_shopping),
                        onClick = viewModel::toShopping,
                        haze = null,
                        icon = Icons.Filled.ShoppingCart,
                        enabled = plan.isNotEmpty()
                    )
                    GlassButton(
                        text = stringResource(R.string.plan_clear),
                        onClick = viewModel::clear,
                        haze = null,
                        icon = Icons.Filled.Close,
                        enabled = plan.isNotEmpty()
                    )
                }
            }
            if (favorites.isEmpty() && plan.isEmpty()) {
                item {
                    EmptyBox(
                        title = stringResource(R.string.plan_empty_title),
                        hint = stringResource(R.string.plan_empty_hint),
                        icon = Icons.Filled.DateRange,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            items(days.size) { day ->
                PaperCard(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = days[day],
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (day == today) InfoPill(stringResource(R.string.plan_today))
                    }
                    slots.forEachIndexed { slot, slotName ->
                        val entry = plan.firstOrNull { it.day == day && it.slot == slot }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    if (entry != null) onOpenMeal(entry.mealId) else picking = Slot(day, slot)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (entry != null) {
                                Photo(
                                    url = entry.thumb,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CardInnerShape)
                                )
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = slotName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = entry.mealName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { viewModel.remove(entry.id) }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CardInnerShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = slotName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                    }
                    Box(Modifier.size(8.dp))
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = tabBarClearance() - 8.dp)
        ) { SnackbarHost(snackbar) }
    }

    picking?.let { target ->
        PickMealSheet(
            title = "${days[target.day]}, ${slots[target.slot].lowercase()}",
            favorites = favorites,
            onPick = { meal ->
                viewModel.add(target.day, target.slot, meal)
                picking = null
            },
            onDismiss = { picking = null }
        )
    }
}

@Composable
private fun PickMealSheet(
    title: String,
    favorites: List<Meal>,
    onPick: (Meal) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = appColors.paperSolid
    ) {
        Column(Modifier.navigationBarsPadding()) {
            SectionTitle(title, Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            if (favorites.isEmpty()) {
                EmptyBox(
                    title = stringResource(R.string.plan_pick_empty_title),
                    hint = stringResource(R.string.plan_pick_empty_hint),
                    icon = Icons.Filled.DateRange,
                    modifier = Modifier.heightIn(min = 240.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 520.dp)
                ) {
                    items(favorites, key = { it.id }) { meal ->
                        MealCard(
                            name = meal.name,
                            subtitle = listOf(categoryLabel(meal.category), meal.area)
                                .filter { it.isNotEmpty() }
                                .joinToString(" · "),
                            thumb = meal.thumb,
                            onClick = { onPick(meal) }
                        )
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
            ) { Text(stringResource(R.string.cancel)) }
        }
    }
}
