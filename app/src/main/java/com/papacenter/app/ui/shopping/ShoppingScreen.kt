package com.papacenter.app.ui.shopping

import androidx.compose.animation.core.animateFloatAsState
import com.papacenter.app.ui.common.animatedAmount
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import com.papacenter.app.ui.common.LetterBadge
import com.papacenter.app.ui.common.categoryColor
import com.papacenter.app.ui.common.heroBrush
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.data.db.entity.ShoppingItem
import com.papacenter.app.domain.usecase.Money
import com.papacenter.app.ui.common.CategoryPicker
import com.papacenter.app.ui.common.ConfirmDialog
import com.papacenter.app.ui.common.EmptyState
import com.papacenter.app.ui.common.Sentences
import com.papacenter.app.ui.common.TabScaffold
import com.papacenter.app.ui.common.appViewModel
import kotlinx.coroutines.launch

@Composable
fun ShoppingScreen(onSettings: () -> Unit) {
    val vm = appViewModel { ShoppingViewModel(it.shopping, it.categories) }
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun remove(item: ShoppingItem) {
        vm.delete(item)
        scope.launch {
            val result = snackbar.showSnackbar("Удалено: ${item.name}", "Вернуть", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) vm.save(item.copy(id = 0)) // новый ключ строки, иначе она останется «смахнутой»
        }
    }

    TabScaffold(
        "Покупки", onSettings, onAdd = { editing = 0 }, snackbar = snackbar,
        actions = {
            if (items?.any { it.isBought } == true) TextButton({ confirmClear = true }) { Text("Очистить купленное") }
        },
    ) { padding ->
        val list = items ?: return@TabScaffold
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.ShoppingCart, "Список пуст", "Добавить", { editing = 0 }, Modifier.padding(padding))
        } else Column(Modifier.padding(padding).fillMaxSize()) {
            val bought = list.count { it.isBought }
            val total = list.filter { !it.isBought }.sumOf { (it.price ?: 0) * it.quantity }
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp).fillMaxWidth()
                    .background(heroBrush(), MaterialTheme.shapes.large).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val onHero = MaterialTheme.colorScheme.onPrimaryContainer
                Text("Осталось купить на", color = onHero)
                Text(Money.format(animatedAmount(total)), color = onHero, style = MaterialTheme.typography.headlineMedium)
                val done by animateFloatAsState(bought.toFloat() / list.size, label = "bought")
                LinearProgressIndicator(progress = { done }, Modifier.fillMaxWidth().height(8.dp))
                Text("Куплено $bought из ${list.size}", color = onHero)
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it.id }) { item ->
                    Box(Modifier.animateItem()) {
                        ShoppingRow(item, onToggle = { vm.save(item.copy(isBought = it)) }, onEdit = { editing = item.id }, onRemove = { remove(item) })
                    }
                }
            }
        }
    }

    editing?.let { id ->
        val item = items?.firstOrNull { it.id == id }
        if (id == 0L || item != null) ShoppingDialog(item, categories, vm::addCategory, onDismiss = { editing = null }) {
            vm.save(it); editing = null
        }
    }
    if (confirmClear) ConfirmDialog("Убрать все купленные?", "Убрать", { vm.clearBought() }, { confirmClear = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingRow(item: ShoppingItem, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    val remove by rememberUpdatedState(onRemove)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it != androidx.compose.material3.SwipeToDismissBoxValue.Settled) remove()
            true
        },
        positionalThreshold = { it * 0.5f },
    )
    SwipeToDismissBox(
        state,
        modifier = Modifier.clip(MaterialTheme.shapes.medium),
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Icon(Icons.Filled.Delete, null) }
        },
    ) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHighest).clickable(onClick = onEdit)
                .semantics { customActions = listOf(CustomAccessibilityAction("Удалить") { onRemove(); true }) }
                .heightIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(item.isBought, onToggle, Modifier.semantics { contentDescription = "Куплено: ${item.name}" })
            LetterBadge(item.category, categoryColor(item.category))
            val decoration = if (item.isBought) TextDecoration.LineThrough else null
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, textDecoration = decoration)
                Text("${item.quantity} шт. · ${item.category}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item.price?.let { Text(Money.format(it * item.quantity), textDecoration = decoration) }
        }
    }
}

@Composable
private fun ShoppingDialog(
    item: ShoppingItem?,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ShoppingItem) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(item?.name ?: "") }
    var quantity by rememberSaveable { mutableStateOf((item?.quantity ?: 1).toString()) }
    var price by rememberSaveable { mutableStateOf(item?.price?.let(Money::plain) ?: "") }
    var category by rememberSaveable { mutableStateOf(item?.category ?: "Продукты") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "Добавить покупку" else "Изменить") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; error = null }, label = { Text("Название") }, keyboardOptions = Sentences)
                OutlinedTextField(
                    quantity, { quantity = it; error = null }, label = { Text("Количество") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    price, { price = it; error = null }, label = { Text("Цена за штуку, ₽") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                CategoryPicker(categories, category, { category = it }, onAddCategory)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                val count = quantity.trim().toIntOrNull()
                val cost = price.takeIf { it.isNotBlank() }?.let(Money::parse)
                when {
                    name.isBlank() -> error = "Введите название"
                    count == null || count !in 1..100_000 -> error = "Количество — целое число от 1"
                    price.isNotBlank() && cost == null -> error = "Проверьте цену, например 89,90"
                    else -> onSave(ShoppingItem(item?.id ?: 0, name.trim(), count, cost, item?.isBought ?: false, category))
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}
