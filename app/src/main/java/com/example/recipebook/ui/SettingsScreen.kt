// DataStore: Не менее 2 сохраняемых настроек. DataStore — для пищевых предпочтений, темы и матового стекла.
// WorkManager: фоновое обновление сохранённых рецептов, запуск вручную и состояние задачи.

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.recipebook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import com.example.recipebook.R
import com.example.recipebook.data.model.ThemeMode
import com.example.recipebook.ui.glass.GlassButton
import com.example.recipebook.ui.glass.TintedButton
import com.example.recipebook.ui.theme.FieldShape

private val intervals = listOf(15 to R.string.every_15_min, 360 to R.string.every_6_hours, 1440 to R.string.every_day)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val refreshState by viewModel.refreshState.collectAsStateWithLifecycle()
    val periodic by viewModel.periodic.collectAsStateWithLifecycle()
    val cache by viewModel.cache.collectAsStateWithLifecycle()
    var ingredient by rememberSaveable { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    fun addIngredient() {
        viewModel.addIngredient(ingredient)
        ingredient = ""
    }

    GlassScreen(
        title = stringResource(R.string.tab_settings),
        onBack = onBack,
        modifier = modifier
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
        ) {
            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(stringResource(R.string.diet_section))
                    Text(
                        text = stringResource(R.string.diet_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.hide_categories),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        knownCategories.forEach { name ->
                            TonalChip(
                                text = categoryLabel(name),
                                selected = settings.excludedCategories.any { it.equals(name, ignoreCase = true) },
                                onClick = { viewModel.toggleCategory(name) }
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.hide_ingredients),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    OutlinedTextField(
                        value = ingredient,
                        onValueChange = { ingredient = it },
                        singleLine = true,
                        shape = FieldShape,
                        label = { Text(stringResource(R.string.ingredient_hint)) },
                        trailingIcon = {
                            IconButton(onClick = ::addIngredient, enabled = ingredient.isNotBlank()) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add))
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addIngredient() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.excludedIngredients.sorted().forEach { word ->
                            InputChip(
                                selected = false,
                                onClick = { viewModel.removeIngredient(word) },
                                label = { Text(word) },
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.delete))
                                }
                            )
                        }
                    }
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.look_section))
                    val modes = listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                                colors = segmentColors(),
                                icon = {}
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.matte_glass), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = stringResource(R.string.matte_glass_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = settings.matteGlass, onCheckedChange = viewModel::setMatteGlass)
                    }
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.refresh_section))
                    Text(
                        text = stringResource(R.string.refresh_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.wifi_only),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = settings.wifiOnly, onCheckedChange = viewModel::setWifiOnly)
                    }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        intervals.forEachIndexed { index, (minutes, label) ->
                            SegmentedButton(
                                selected = settings.refreshMinutes == minutes,
                                onClick = { viewModel.setRefreshMinutes(minutes) },
                                shape = SegmentedButtonDefaults.itemShape(index, intervals.size),
                                colors = segmentColors(),
                                icon = {}
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                    Text(
                        text = periodicLabel(periodic),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (settings.lastRefreshAt == 0L) {
                            stringResource(R.string.never_refreshed)
                        } else {
                            stringResource(
                                R.string.last_refresh,
                                formatTime(settings.lastRefreshAt),
                                settings.lastRefreshChecked,
                                settings.lastRefreshChanged
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val busy = refreshState == WorkInfo.State.RUNNING || refreshState == WorkInfo.State.ENQUEUED
                    TintedButton(
                        text = stringResource(R.string.refresh_now),
                        onClick = viewModel::refreshNow,
                        icon = Icons.Filled.Refresh,
                        enabled = !busy
                    )
                    refreshLabel(refreshState)?.let {
                        Text(
                            text = stringResource(it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(stringResource(R.string.storage_section))
                    Text(
                        text = stringResource(R.string.cache_summary, cache.meals, cache.lists),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = cache.lastSavedAt?.let { stringResource(R.string.cache_last, formatTime(it)) }
                            ?: stringResource(R.string.cache_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GlassButton(
                        text = stringResource(R.string.cache_clear),
                        onClick = { confirmClear = true },
                        haze = null,
                        icon = Icons.Filled.Delete,
                        enabled = cache.lists > 0 || cache.meals > 0
                    )
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.cache_clear_title),
            text = stringResource(R.string.cache_clear_text),
            confirm = stringResource(R.string.cache_clear),
            onDismiss = { confirmClear = false },
            onConfirm = {
                viewModel.clearCache()
                confirmClear = false
            }
        )
    }
}

@Composable
private fun segmentColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    activeBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
    inactiveContainerColor = androidx.compose.ui.graphics.Color.Transparent,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
)

@Composable
private fun periodicLabel(info: WorkInfo?): String {
    if (info == null) return stringResource(R.string.auto_not_scheduled)
    val next = info.nextScheduleTimeMillis
    return if (info.state == WorkInfo.State.CANCELLED || info.state == WorkInfo.State.FAILED) {
        stringResource(R.string.auto_not_scheduled)
    } else if (next > 0L && next != Long.MAX_VALUE) {
        stringResource(R.string.auto_scheduled, formatTime(next))
    } else {
        stringResource(R.string.auto_scheduled_unknown)
    }
}

private fun refreshLabel(state: WorkInfo.State?): Int? = when (state) {
    WorkInfo.State.ENQUEUED -> R.string.refresh_waiting
    WorkInfo.State.RUNNING -> R.string.refresh_running
    WorkInfo.State.SUCCEEDED -> R.string.refresh_done
    WorkInfo.State.FAILED -> R.string.refresh_failed
    else -> null
}
