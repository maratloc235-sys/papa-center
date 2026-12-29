package com.papacenter.app.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.data.db.entity.Reminder
import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.ui.common.ConfirmDialog
import com.papacenter.app.ui.common.EmptyState
import com.papacenter.app.ui.common.TabScaffold
import com.papacenter.app.ui.common.appViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val format = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale("ru"))

private fun subtitle(r: Reminder): String {
    val at = r.snoozeUntil ?: r.triggerAt
    val text = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(format)
    val extra = when {
        r.isDone -> ""
        r.snoozeUntil != null -> " · отложено"
        at <= System.currentTimeMillis() -> " · просрочено"
        else -> ""
    }
    return if (r.repeatRule == RepeatRule.NONE) text + extra else "$text · ${r.repeatRule.label.lowercase()}$extra"
}

@Composable
fun RemindersScreen(onOpen: (Long) -> Unit, onSettings: () -> Unit) {
    val vm = appViewModel { RemindersViewModel(it.reminders) }
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    var toDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    TabScaffold("Напоминания", onSettings, onAdd = { onOpen(0) }) { padding ->
        val list = reminders ?: return@TabScaffold
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Notifications, "Нет напоминаний", "Создать", { onOpen(0) }, Modifier.padding(padding))
        } else LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(list, key = { it.id }) { r ->
                val decoration = if (r.isDone) TextDecoration.LineThrough else null
                Card(onClick = { onOpen(r.id) }, Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(r.isDone, { vm.setDone(r.id, it) }, Modifier.semantics { contentDescription = "Выполнено: ${r.title}" })
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium, textDecoration = decoration)
                            if (r.description.isNotEmpty()) Text(r.description, maxLines = 2, textDecoration = decoration)
                            Text(subtitle(r), color = MaterialTheme.colorScheme.onSurfaceVariant, textDecoration = decoration)
                        }
                        IconButton({ toDelete = r.id }) { Icon(Icons.Filled.Delete, "Удалить напоминание") }
                    }
                }
            }
        }
    }
    toDelete?.let { id ->
        ConfirmDialog("Удалить напоминание?", onConfirm = { vm.delete(id) }, onDismiss = { toDelete = null })
    }
}
