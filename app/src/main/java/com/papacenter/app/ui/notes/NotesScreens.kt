package com.papacenter.app.ui.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.papacenter.app.PapaApp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import com.papacenter.app.ui.common.LocalFestive
import com.papacenter.app.ui.common.LocalShowGreeting
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import com.papacenter.app.ui.common.categoryColor
import com.papacenter.app.ui.common.heroBrush
import java.time.LocalTime
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.R
import com.papacenter.app.ui.common.ConfirmDialog
import com.papacenter.app.ui.common.DetailScaffold
import com.papacenter.app.ui.common.EmptyState
import com.papacenter.app.ui.common.Sentences
import com.papacenter.app.ui.common.TabScaffold
import com.papacenter.app.ui.common.appViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale("ru"))

@Composable
fun NotesScreen(onOpen: (Long) -> Unit, onSettings: () -> Unit) {
    val vm = appViewModel { NotesViewModel(it.notes) }
    val notes by vm.notes.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()

    val festive = LocalFestive.current
    val showGreeting = LocalShowGreeting.current
    val prefs = (LocalContext.current.applicationContext as PapaApp).container.settings
    val settings by prefs.settings.collectAsStateWithLifecycle()
    // После нажатия большая плашка сворачивается в значок в заголовке.
    val collapsed = festive && settings.cardCollapsed

    TabScaffold(
        "Заметки", onSettings, onAdd = { onOpen(0) },
        actions = {
            if (collapsed) IconButton(
                { showGreeting() },
                Modifier.semantics { contentDescription = "Открыть поздравление" },
            ) { Text("🎂", style = MaterialTheme.typography.headlineSmall) }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            AnimatedVisibility(!collapsed, exit = shrinkVertically() + scaleOut() + fadeOut()) {
                val hour = LocalTime.now().hour
                val greeting = when (hour) {
                    in 5..11 -> "Доброе утро!"
                    in 12..17 -> "Добрый день!"
                    in 18..22 -> "Добрый вечер!"
                    else -> "Доброй ночи!"
                }
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(enabled = festive, onClickLabel = "Открыть поздравление") {
                            prefs.update(settings.copy(cardCollapsed = true))
                            showGreeting()
                        }
                        .background(heroBrush(), MaterialTheme.shapes.large).padding(20.dp),
                ) {
                    Text(if (festive) "🎉 " + stringResource(R.string.birthday_title) else greeting, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(if (festive) "Нажмите, чтобы открыть поздравление" else stringResource(R.string.dedication), color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            OutlinedTextField(
                query, { vm.query.value = it },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Поиск") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton({ vm.query.value = "" }) { Icon(Icons.Filled.Close, "Очистить поиск") }
                },
                singleLine = true,
                shape = CircleShape,
            )
            val list = notes ?: return@Column
            if (list.isEmpty()) {
                if (query.isBlank()) EmptyState(Icons.Filled.EditNote, "Пока нет заметок", "Создать", { onOpen(0) })
                else Text("Ничего не найдено", Modifier.padding(16.dp))
            } else LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it.id }) { note ->
                    Card(onClick = { onOpen(note.id) }, Modifier.animateItem().fillMaxWidth()) {
                        val accent = categoryColor(note.id.toString())
                        Column(
                            Modifier.fillMaxWidth()
                                .drawBehind { drawRect(accent, size = Size(6.dp.toPx(), size.height)) }
                                .padding(start = 22.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
                        ) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (note.content.isNotEmpty()) Text(note.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                Instant.ofEpochMilli(note.updatedAt).atZone(ZoneId.systemDefault()).format(dateFormat),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteEditScreen(id: Long, onBack: () -> Unit) {
    val vm = appViewModel { NoteEditViewModel(it.notes, it.scope, id) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val close = { vm.save(); onBack() }

    BackHandler(onBack = { close() })
    // Сохраняем и при сворачивании приложения.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.save() }

    DetailScaffold(
        if (id == 0L) "Новая заметка" else "Заметка",
        onBack = { close() },
        actions = { IconButton({ confirm = true }) { Icon(Icons.Filled.Delete, "Удалить заметку") } },
    ) { padding ->
        Column(Modifier.padding(padding).imePadding().padding(16.dp).fillMaxSize()) {
            OutlinedTextField(
                vm.title, { vm.title = it }, Modifier.fillMaxWidth(), enabled = vm.loaded,
                label = { Text("Заголовок") }, keyboardOptions = Sentences,
            )
            OutlinedTextField(
                vm.content, { vm.content = it }, Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp), enabled = vm.loaded,
                label = { Text("Текст") }, keyboardOptions = Sentences,
            )
        }
    }
    if (confirm) ConfirmDialog("Удалить заметку?", onConfirm = { vm.delete(); onBack() }, onDismiss = { confirm = false })
}
