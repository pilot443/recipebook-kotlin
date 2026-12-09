// Список покупок: Room, полный CRUD. Ингредиенты попадают сюда из рецептов и из плана недели.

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recipebook.R
import com.example.recipebook.data.model.ShoppingItem
import com.example.recipebook.ui.glass.GlassButton
import com.example.recipebook.ui.theme.FieldShape
import com.example.recipebook.ui.theme.CardShape
import com.example.recipebook.ui.theme.appColors

@Composable
fun ShoppingScreen(
    onOpenMeal: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShoppingViewModel = viewModel(factory = ShoppingViewModel.Factory)
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<ShoppingItem?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    val open = items.filter { !it.checked }
    val bought = items.filter { it.checked }

    fun add() {
        viewModel.add(draft)
        draft = ""
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop() + 20.dp,
            bottom = tabBarClearance()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            ScreenTitle(
                title = stringResource(R.string.tab_shopping),
                subtitle = if (items.isEmpty()) stringResource(R.string.shopping_subtitle_empty)
                else stringResource(R.string.shopping_subtitle, open.size, bought.size)
            )
        }
        item {
            SearchCapsule(
                value = draft,
                onValueChange = { draft = it },
                hint = stringResource(R.string.shopping_hint),
                onSearch = ::add,
                haze = null,
                leading = Icons.Filled.ShoppingCart,
                imeAction = ImeAction.Done,
                action = {
                    IconButton(onClick = ::add, enabled = draft.isNotBlank()) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
        if (items.isEmpty()) {
            item {
                EmptyBox(
                    title = stringResource(R.string.shopping_empty_title),
                    hint = stringResource(R.string.shopping_empty_hint),
                    icon = Icons.Filled.ShoppingCart,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
            }
        }
        if (open.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.shopping_to_buy), Modifier.padding(top = 4.dp)) }
            item {
                PaperCard(Modifier.fillMaxWidth()) {
                    open.forEach { item ->
                        ShoppingRow(
                            item = item,
                            onToggle = { viewModel.setChecked(item, true) },
                            onEdit = { editing = item },
                            onDelete = { viewModel.delete(item) },
                            onOpenMeal = onOpenMeal
                        )
                    }
                }
            }
        }
        if (bought.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.shopping_bought), Modifier.padding(top = 4.dp)) }
            item {
                PaperCard(Modifier.fillMaxWidth()) {
                    bought.forEach { item ->
                        ShoppingRow(
                            item = item,
                            onToggle = { viewModel.setChecked(item, false) },
                            onEdit = { editing = item },
                            onDelete = { viewModel.delete(item) },
                            onOpenMeal = onOpenMeal
                        )
                    }
                }
            }
        }
        if (items.isNotEmpty()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = stringResource(R.string.shopping_clear_bought),
                        onClick = viewModel::clearBought,
                        haze = null,
                        icon = Icons.Filled.Check,
                        enabled = bought.isNotEmpty()
                    )
                    GlassButton(
                        text = stringResource(R.string.shopping_clear_all),
                        onClick = { confirmAll = true },
                        haze = null,
                        icon = Icons.Filled.Delete
                    )
                }
            }
        }
    }

    editing?.let { item ->
        EditShoppingDialog(
            item = item,
            onDismiss = { editing = null },
            onSave = { name, measure ->
                viewModel.edit(item, name, measure)
                editing = null
            }
        )
    }
    if (confirmAll) {
        ConfirmDialog(
            title = stringResource(R.string.shopping_clear_title),
            text = stringResource(R.string.shopping_clear_text),
            confirm = stringResource(R.string.delete),
            onDismiss = { confirmAll = false },
            onConfirm = {
                viewModel.clearAll()
                confirmAll = false
            }
        )
    }
}

@Composable
private fun ShoppingRow(
    item: ShoppingItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMeal: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onToggle)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (item.checked) scheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                .border(2.dp, if (item.checked) scheme.primary else scheme.outline, CircleShape)
        ) {
            if (item.checked) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = item.name.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                color = if (item.checked) scheme.onSurfaceVariant else scheme.onSurface
            )
            val meta = listOfNotNull(item.measure.takeIf { it.isNotEmpty() })
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            if (item.mealId != null && item.mealName != null) {
                Text(
                    text = item.mealName,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(CardShape)
                        .clickable { onOpenMeal(item.mealId) }
                        .padding(vertical = 2.dp)
                )
            }
        }
        IconButton(onClick = onEdit) {
            Icon(
                Icons.Filled.Edit,
                contentDescription = stringResource(R.string.edit),
                tint = scheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.delete),
                tint = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditShoppingDialog(
    item: ShoppingItem,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(item.name) }
    var measure by rememberSaveable { mutableStateOf(item.measure) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = CardShape,
        containerColor = appColors.paperSolid,
        title = { Text(stringResource(R.string.shopping_edit), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.shopping_name)) },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = measure,
                    onValueChange = { measure = it },
                    label = { Text(stringResource(R.string.shopping_measure)) },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, measure) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
