package com.papacenter.app.ui.reminders

import androidx.compose.foundation.layout.Box
import com.papacenter.app.ui.common.SectionHeader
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

private val dayFormat = DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale("ru"))
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

private fun moment(r: Reminder) = Instant.ofEpochMilli(r.snoozeUntil ?: r.triggerAt).atZone(ZoneId.systemDefault())

private fun isOverdue(r: Reminder) =
    !r.isDone && r.snoozeUntil == null && r.triggerAt <= System.currentTimeMillis()

private fun subtitle(r: Reminder): String = listOfNotNull(
    moment(r).format(dayFormat),
    r.repeatRule.takeIf { it != RepeatRule.NONE }?.label?.lowercase(),
    "отложено".takeIf { !r.isDone && r.snoozeUntil != null },
    "просрочено".takeIf { isOverdue(r) },
).joinToString(" · ")

@Composable
private fun ReminderCard(r: Reminder, onOpen: () -> Unit, onDone: (Boolean) -> Unit, onDelete: () -> Unit) {
    val decoration = if (r.isDone) TextDecoration.LineThrough else null
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = when {
        r.isDone -> muted
        isOverdue(r) -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Card(onClick = onOpen, Modifier.fillMaxWidth()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(r.isDone, onDone, Modifier.semantics { contentDescription = "Выполнено: ${r.title}" })
            Column(Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 8.dp)) {
                Text(moment(r).format(timeFormat), color = accent, style = MaterialTheme.typography.headlineMedium, textDecoration = decoration)
                Text(r.title, style = MaterialTheme.typography.titleMedium, textDecoration = decoration)
                if (r.description.isNotEmpty()) Text(r.description, maxLines = 2, textDecoration = decoration)
                Text(subtitle(r), color = if (isOverdue(r)) accent else muted)
            }
            IconButton(onDelete) { Icon(Icons.Filled.Delete, "Удалить напоминание", tint = muted) }
        }
    }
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
            val (done, active) = list.partition { it.isDone }
            fun section(title: String, part: List<Reminder>) {
                if (part.isEmpty()) return
                item(key = title) { Box(Modifier.animateItem()) { SectionHeader(title) } }
                items(part, key = { it.id }) { r ->
                    Box(Modifier.animateItem()) {
                        ReminderCard(r, { onOpen(r.id) }, { vm.setDone(r.id, it) }, { toDelete = r.id })
                    }
                }
            }
            section("Предстоящие", active)
            section("Выполненные", done)
        }
    }
    toDelete?.let { id ->
        ConfirmDialog("Удалить напоминание?", onConfirm = { vm.delete(id) }, onDismiss = { toDelete = null })
    }
}
