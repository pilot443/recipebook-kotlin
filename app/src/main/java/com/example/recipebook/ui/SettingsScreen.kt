// DataStore: Не менее 2 сохраняемых настроек. DataStore — для пищевых предпочтений.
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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

private val intervals = listOf(15 to R.string.every_15_min, 360 to R.string.every_6_hours, 1440 to R.string.every_day)

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val refreshState by viewModel.refreshState.collectAsStateWithLifecycle()
    var ingredient by rememberSaveable { mutableStateOf("") }

    fun addIngredient() {
        viewModel.addIngredient(ingredient)
        ingredient = ""
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_settings)) }) }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SectionTitle(stringResource(R.string.diet_section))
            Text(
                text = stringResource(R.string.diet_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.hide_categories),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                knownCategories.forEach { name ->
                    FilterChip(
                        selected = settings.excludedCategories.any { it.equals(name, ignoreCase = true) },
                        onClick = { viewModel.toggleCategory(name) },
                        label = { Text(categoryLabel(name)) }
                    )
                }
            }
            Text(
                text = stringResource(R.string.hide_ingredients),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            OutlinedTextField(
                value = ingredient,
                onValueChange = { ingredient = it },
                singleLine = true,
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

            SectionTitle(stringResource(R.string.look_section), Modifier.padding(top = 20.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val modes = listOf(
                    ThemeMode.SYSTEM to R.string.theme_system,
                    ThemeMode.LIGHT to R.string.theme_light,
                    ThemeMode.DARK to R.string.theme_dark
                )
                modes.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setTheme(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, modes.size)
                    ) { Text(stringResource(label)) }
                }
            }

            SectionTitle(stringResource(R.string.refresh_section), Modifier.padding(top = 20.dp))
            Text(
                text = stringResource(R.string.refresh_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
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
                        shape = SegmentedButtonDefaults.itemShape(index, intervals.size)
                    ) { Text(stringResource(label)) }
                }
            }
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
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            val busy = refreshState == WorkInfo.State.RUNNING || refreshState == WorkInfo.State.ENQUEUED
            Button(onClick = viewModel::refreshNow, enabled = !busy) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text(stringResource(R.string.refresh_now), Modifier.padding(start = 8.dp))
            }
            refreshLabel(refreshState)?.let {
                Text(
                    text = stringResource(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun refreshLabel(state: WorkInfo.State?): Int? = when (state) {
    WorkInfo.State.ENQUEUED -> R.string.refresh_waiting
    WorkInfo.State.RUNNING -> R.string.refresh_running
    WorkInfo.State.SUCCEEDED -> R.string.refresh_done
    WorkInfo.State.FAILED -> R.string.refresh_failed
    else -> null
}
