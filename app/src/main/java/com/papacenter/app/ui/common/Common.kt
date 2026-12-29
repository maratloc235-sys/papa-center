package com.papacenter.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.papacenter.app.PapaApp
import com.papacenter.app.di.AppContainer

/** ViewModel с зависимостями из контейнера приложения. */
@Composable
inline fun <reified T : ViewModel> appViewModel(key: String? = null, crossinline create: (AppContainer) -> T): T {
    val container = (LocalContext.current.applicationContext as PapaApp).container
    return viewModel(key = key, factory = androidx.lifecycle.viewmodel.viewModelFactory {
        addInitializer(T::class) { create(container) }
    })
}

val Sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@Composable
fun EmptyState(icon: ImageVector, text: String, button: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Button(onClick, Modifier.heightIn(min = 56.dp)) { Text(button) }
    }
}

@Composable
fun ConfirmDialog(title: String, confirm: String = "Удалить", onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** Выбор категории с возможностью добавить свою. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(names: List<String>, selected: String, onSelect: (String) -> Unit, onAdd: (String) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { name ->
            FilterChip(name == selected, { onSelect(name) }, { Text(name) }, Modifier.heightIn(min = 48.dp))
        }
        TextButton({ adding = true }, Modifier.heightIn(min = 48.dp)) { Text("+ своя") }
    }
    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("Новая категория") },
        text = {
            OutlinedTextField(newName, { newName = it.take(30) }, label = { Text("Название") }, singleLine = true, keyboardOptions = Sentences)
        },
        confirmButton = {
            TextButton(
                enabled = newName.isNotBlank(),
                onClick = {
                    val name = newName.trim()
                    onAdd(name); onSelect(name)
                    newName = ""; adding = false
                },
            ) { Text("Добавить") }
        },
        dismissButton = { TextButton({ adding = false }) { Text("Отмена") } },
    )
}
