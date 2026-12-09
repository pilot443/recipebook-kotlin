// Режим готовки: экран по шагам с блокировкой выключения экрана. Стекло только на кнопках управления.

package com.example.recipebook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import com.example.recipebook.data.model.Meal
import com.example.recipebook.ui.glass.GlassButton
import com.example.recipebook.ui.glass.GlassIconButton
import com.example.recipebook.ui.glass.GlassOver
import com.example.recipebook.ui.glass.TintedButton
import com.example.recipebook.ui.glass.glass
import com.example.recipebook.ui.glass.photoInk
import com.example.recipebook.ui.theme.CardShape
import com.example.recipebook.ui.theme.DarkOnPrimary
import com.example.recipebook.ui.theme.DarkPrimary
import com.example.recipebook.ui.theme.Capsule
import com.example.recipebook.ui.theme.StepTextStyle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private val cookPanel = Color(0xE60F1A14)
private val cookAccent = DarkPrimary

@Composable
fun CookScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CookViewModel = viewModel(factory = CookViewModel.Factory)
) {
    val state by viewModel.meal.collectAsStateWithLifecycle()
    KeepScreenOn()
    StatusBarIcons(lightIcons = true)
    Box(modifier.fillMaxSize().background(Color(0xFF0F1A14))) {
        when (val current = state) {
            is Load.Loading -> LoadingBox()
            is Load.Failed -> {
                ErrorBox(current, onRetry = viewModel::load)
                Box(Modifier.statusBarsPadding().padding(16.dp)) {
                    GlassIconButton(Icons.Filled.Close, stringResource(R.string.close), onClose, null, over = GlassOver.Photo)
                }
            }
            is Load.Ready -> CookContent(current.data, onClose)
        }
    }
}

@Composable
private fun CookContent(meal: Meal, onClose: () -> Unit) {
    val steps = remember(meal.instructions) { instructionSteps(meal.instructions) }
    val pages = steps.size + 1
    val pager = rememberPagerState { pages }
    val scope = rememberCoroutineScope()
    val haze = rememberHazeState()
    val checked = remember { mutableStateListOf<Int>() }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().hazeSource(haze)) {
            Photo(meal.thumb, Modifier.fillMaxSize().blur(22.dp))
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)))
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                GlassIconButton(
                    icon = Icons.Filled.Close,
                    description = stringResource(R.string.close),
                    onClick = onClose,
                    haze = haze,
                    over = GlassOver.Photo
                )
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                        .glass(haze, Capsule, GlassOver.Photo, elevation = 0.dp)
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (pager.currentPage == 0) {
                            stringResource(R.string.cook_prepare)
                        } else {
                            stringResource(R.string.cook_step_of, pager.currentPage, steps.size)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = photoInk
                    )
                    LinearProgressIndicator(
                        progress = { pager.currentPage / (pages - 1).coerceAtLeast(1).toFloat() },
                        color = cookAccent,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }
            }
            HorizontalPager(
                state = pager,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Column(
                    Modifier
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .clip(CardShape)
                        .background(cookPanel)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    if (page == 0) {
                        Text(
                            text = meal.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = photoInk
                        )
                        Text(
                            text = stringResource(R.string.cook_prepare_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                        )
                        meal.ingredients.forEachIndexed { index, ingredient ->
                            val done = index in checked
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(Capsule)
                                    .clickable { if (done) checked.remove(index) else checked.add(index) }
                                    .padding(vertical = 10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(end = 14.dp)
                                        .size(26.dp)
                                        .clip(Capsule)
                                        .background(
                                            if (done) cookAccent
                                            else Color.White.copy(alpha = 0.16f)
                                        )
                                ) {
                                    if (done) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = DarkOnPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = ingredient.name.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (done) Color.White.copy(alpha = 0.5f) else photoInk
                                    )
                                    if (ingredient.measure.isNotEmpty()) {
                                        Text(
                                            text = ingredient.measure,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "$page",
                            style = MaterialTheme.typography.displaySmall,
                            color = cookAccent
                        )
                        Text(
                            text = steps[page - 1],
                            style = StepTextStyle,
                            color = photoInk,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassButton(
                    text = stringResource(R.string.previous),
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    haze = haze,
                    over = GlassOver.Photo,
                    enabled = pager.currentPage > 0,
                    modifier = Modifier.weight(1f)
                )
                val last = pager.currentPage == pages - 1
                TintedButton(
                    text = stringResource(if (last) R.string.cook_done else R.string.next),
                    onClick = {
                        if (last) onClose()
                        else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
