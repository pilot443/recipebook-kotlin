// Реализовать ингредиенты, инструкции и избранное. Room: заметки (создание, чтение, изменение, удаление).
// Список покупок: ингредиенты добавляются в Room по одному или все сразу.

@file:OptIn(ExperimentalLayoutApi::class)

package com.example.recipebook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.Note
import com.example.recipebook.ui.glass.GlassButton
import com.example.recipebook.ui.glass.GlassIconButton
import com.example.recipebook.ui.glass.GlassOver
import com.example.recipebook.ui.glass.TintedButton
import com.example.recipebook.ui.theme.FieldShape
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onOpenWeb: (String, String) -> Unit,
    onCook: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = viewModel(factory = DetailViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val meal = (state.meal as? Load.Ready)?.data
    val haze = rememberHazeState()
    val listState = rememberLazyListState()
    val heroVisible by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 250 }
    }
    StatusBarIcons(lightIcons = meal != null && heroVisible)
    val snackbar = remember { SnackbarHostState() }
    val addedText = stringResource(R.string.added_to_shopping)
    val alreadyText = stringResource(R.string.already_in_shopping)

    LaunchedEffect(viewModel) {
        viewModel.added.collect { count ->
            snackbar.showSnackbar(if (count > 0) addedText.format(count) else alreadyText)
        }
    }

    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().hazeSource(haze)) {
            when (val current = state.meal) {
                is Load.Loading -> LoadingBox()
                is Load.Failed -> ErrorBox(current, onRetry = viewModel::load)
                is Load.Ready -> MealContent(
                    meal = current.data,
                    cachedAt = current.cachedAt,
                    state = state,
                    listState = listState,
                    onOpenWeb = onOpenWeb,
                    onCook = { onCook(current.data.id) },
                    onAllToShopping = viewModel::addAllToShopping,
                    onOneToShopping = viewModel::addOneToShopping,
                    onAddNote = viewModel::addNote,
                    onUpdateNote = viewModel::updateNote,
                    onDeleteNote = viewModel::deleteNote
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = stringResource(R.string.back),
                onClick = onBack,
                haze = haze,
                over = GlassOver.Photo
            )
            if (meal != null) {
                GlassIconButton(
                    icon = if (state.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    description = stringResource(
                        if (state.favorite) R.string.remove_favorite else R.string.add_favorite
                    ),
                    onClick = viewModel::toggleFavorite,
                    haze = haze,
                    over = GlassOver.Photo,
                    tint = if (state.favorite) MaterialTheme.colorScheme.tertiary else null
                )
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) { SnackbarHost(snackbar) }
    }
}

@Composable
private fun MealContent(
    meal: Meal,
    cachedAt: Long?,
    state: DetailUiState,
    listState: LazyListState,
    onOpenWeb: (String, String) -> Unit,
    onCook: () -> Unit,
    onAllToShopping: () -> Unit,
    onOneToShopping: (String, String) -> Unit,
    onAddNote: (String) -> Unit,
    onUpdateNote: (Note, String) -> Unit,
    onDeleteNote: (Note) -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = remember(meal.instructions) { instructionSteps(meal.instructions) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var deleting by remember { mutableStateOf<Note?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f)
                    .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            ) {
                Photo(url = meal.thumb, modifier = Modifier.fillMaxSize())
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.38f), Color.Transparent))
                        )
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(meal.name, style = MaterialTheme.typography.headlineSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    if (meal.category.isNotEmpty()) InfoPill(categoryLabel(meal.category))
                    if (meal.area.isNotEmpty()) InfoPill(meal.area)
                    meal.tags.forEach { InfoPill(it) }
                }
            }
        }
        if (cachedAt != null) {
            item { OfflineBanner(cachedAt, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.conflicts.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = stringResource(
                            R.string.conflicts_warning,
                            state.conflicts.joinToString(", ") { categoryLabel(it) }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            ) {
                TintedButton(
                    text = stringResource(R.string.cook_mode),
                    onClick = onCook,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = stringResource(R.string.to_shopping),
                    onClick = onAllToShopping,
                    haze = null,
                    icon = Icons.Filled.ShoppingCart,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            PaperCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                SectionTitle(
                    stringResource(R.string.ingredients),
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp)
                )
                meal.ingredients.forEach { ingredient ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = ingredient.name.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (ingredient.measure.isNotEmpty()) {
                                Text(
                                    text = ingredient.measure,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onOneToShopping(ingredient.name, ingredient.measure) }) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = stringResource(R.string.add_to_shopping_one),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Box(Modifier.size(12.dp))
            }
        }
        if (meal.youtube != null || meal.source != null) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    if (meal.youtube != null) {
                        GlassButton(
                            text = stringResource(R.string.video),
                            onClick = { onOpenWeb(meal.name, videoUrl(meal.youtube)) },
                            haze = null,
                            icon = Icons.Filled.PlayArrow
                        )
                    }
                    if (meal.source != null) {
                        GlassButton(
                            text = stringResource(R.string.source),
                            onClick = { onOpenWeb(meal.name, secureUrl(meal.source)) },
                            haze = null,
                            icon = Icons.Filled.Info
                        )
                    }
                }
            }
        }
        item {
            PaperCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                SectionTitle(
                    stringResource(R.string.instructions),
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
                )
                steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 14.dp)
                        )
                    }
                }
                Box(Modifier.size(12.dp))
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle(stringResource(R.string.my_notes), Modifier.padding(bottom = 10.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(stringResource(R.string.note_label)) },
                    minLines = 2,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
                TintedButton(
                    text = stringResource(R.string.add_note),
                    onClick = {
                        onAddNote(draft)
                        draft = ""
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.padding(top = 10.dp)
                )
                if (state.notes.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_notes_here),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }
        }
        items(state.notes, key = { "note-${it.id}" }) { note ->
            PaperCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 8.dp, end = 6.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(note.text, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = formatTime(note.updatedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    IconButton(onClick = { editing = note }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(onClick = { deleting = note }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                    }
                }
            }
        }
    }

    editing?.let { note ->
        NoteDialog(
            title = stringResource(R.string.edit_note),
            initial = note.text,
            onDismiss = { editing = null },
            onSave = {
                onUpdateNote(note, it)
                editing = null
            }
        )
    }
    deleting?.let { note ->
        ConfirmDialog(
            title = stringResource(R.string.delete_note_title),
            text = stringResource(R.string.delete_note_text),
            confirm = stringResource(R.string.delete),
            onDismiss = { deleting = null },
            onConfirm = {
                onDeleteNote(note)
                deleting = null
            }
        )
    }
}

fun videoUrl(youtube: String): String {
    val id = Regex("[?&]v=([\\w-]+)").find(youtube)?.groupValues?.get(1)
    return if (id != null) "https://m.youtube.com/watch?v=$id" else secureUrl(youtube)
}

fun secureUrl(url: String): String =
    if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
