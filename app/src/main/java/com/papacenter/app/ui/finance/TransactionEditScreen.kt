package com.papacenter.app.ui.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.domain.model.TxType
import com.papacenter.app.ui.common.CategoryPicker
import com.papacenter.app.ui.common.ConfirmDialog
import com.papacenter.app.ui.common.DateButton
import com.papacenter.app.ui.common.DetailScaffold
import com.papacenter.app.ui.common.Sentences
import com.papacenter.app.ui.common.appViewModel

@Composable
fun TransactionEditScreen(id: Long, onBack: () -> Unit) {
    val vm = appViewModel { TransactionEditViewModel(it.finance, it.categories, id) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(vm.finished) { if (vm.finished) onBack() }

    DetailScaffold(
        if (id == 0L) "Новая операция" else "Операция",
        onBack = onBack,
        actions = { if (id != 0L) IconButton({ confirm = true }) { Icon(Icons.Filled.Delete, "Удалить операцию") } },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TxType.entries.forEach {
                    FilterChip(vm.type == it, { vm.changeType(it) }, { Text(it.label) }, Modifier.heightIn(min = 48.dp))
                }
            }
            OutlinedTextField(
                vm.amount, { vm.amount = it; vm.error = null }, Modifier.fillMaxWidth(),
                label = { Text("Сумма, ₽") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Text("Категория")
            CategoryPicker(
                categories.filter { it.type == vm.type.name }.map { it.name },
                vm.category, { vm.category = it; vm.error = null }, vm::addCategory,
            )
            OutlinedTextField(
                vm.note, { vm.note = it }, Modifier.fillMaxWidth(),
                label = { Text("Заметка (не обязательно)") }, keyboardOptions = Sentences,
            )
            DateButton(vm.date) { vm.date = it }
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(vm::save, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = vm.loaded) { Text("Сохранить") }
        }
    }
    if (confirm) ConfirmDialog("Удалить операцию?", onConfirm = { vm.delete() }, onDismiss = { confirm = false })
}
