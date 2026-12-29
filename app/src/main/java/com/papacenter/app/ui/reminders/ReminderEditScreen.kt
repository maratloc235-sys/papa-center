package com.papacenter.app.ui.reminders

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.papacenter.app.PapaApp
import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.ui.common.ConfirmDialog
import com.papacenter.app.ui.common.DateButton
import com.papacenter.app.ui.common.DetailScaffold
import com.papacenter.app.ui.common.Sentences
import com.papacenter.app.ui.common.appViewModel
import java.time.format.DateTimeFormatter

private fun needsNotificationPermission(context: Context) = Build.VERSION.SDK_INT >= 33 &&
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderEditScreen(id: Long, onBack: () -> Unit) {
    val vm = appViewModel { ReminderEditViewModel(it.reminders, id) }
    val context = LocalContext.current
    var confirm by rememberSaveable { mutableStateOf(false) }
    var pickTime by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var askExact by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(vm.finished) { if (vm.finished) onBack() }

    // Сначала уведомления, затем точные будильники; сохраняем при любом ответе.
    val afterNotifications = {
        val scheduler = (context.applicationContext as PapaApp).container.scheduler
        if (scheduler.canExact()) vm.save() else askExact = true
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) afterNotifications() else denied = true
    }

    DetailScaffold(
        if (id == 0L) "Новое напоминание" else "Напоминание",
        onBack = onBack,
        actions = { if (id != 0L) IconButton({ confirm = true }) { Icon(Icons.Filled.Delete, "Удалить напоминание") } },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                vm.title, { vm.title = it; vm.error = null }, Modifier.fillMaxWidth(),
                label = { Text("Заголовок") }, keyboardOptions = Sentences,
            )
            OutlinedTextField(
                vm.description, { vm.description = it }, Modifier.fillMaxWidth(),
                label = { Text("Описание (не обязательно)") }, minLines = 2, keyboardOptions = Sentences,
            )
            DateButton(vm.date) { vm.date = it; vm.error = null }
            OutlinedButton({ pickTime = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Время: ${vm.time.format(DateTimeFormatter.ofPattern("HH:mm"))}")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RepeatRule.entries.forEach {
                    FilterChip(vm.rule == it, { vm.rule = it; vm.error = null }, { Text(it.label) }, Modifier.heightIn(min = 48.dp))
                }
            }
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    if (needsNotificationPermission(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else afterNotifications()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                enabled = vm.loaded,
            ) { Text("Сохранить") }
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(vm.time.hour, vm.time.minute, DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text("Время") },
            text = { TimeInput(state) },
            confirmButton = {
                TextButton({ vm.time = java.time.LocalTime.of(state.hour, state.minute); vm.error = null; pickTime = false }) { Text("Готово") }
            },
            dismissButton = { TextButton({ pickTime = false }) { Text("Отмена") } },
        )
    }
    if (denied) AlertDialog(
        onDismissRequest = { denied = false },
        title = { Text("Уведомления выключены") },
        text = { Text("Без разрешения напоминание сохранится, но не прозвучит.") },
        confirmButton = {
            TextButton({
                denied = false
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }) { Text("Открыть настройки") }
        },
        dismissButton = { TextButton({ denied = false; vm.save() }) { Text("Сохранить так") } },
    )
    if (askExact) AlertDialog(
        onDismissRequest = { askExact = false },
        title = { Text("Точное время") },
        text = { Text("Разрешите «Будильники и напоминания», иначе уведомление может опоздать.") },
        confirmButton = {
            TextButton({
                askExact = false
                if (Build.VERSION.SDK_INT >= 31) context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                )
            }) { Text("Открыть настройки") }
        },
        dismissButton = { TextButton({ askExact = false; vm.save() }) { Text("Сохранить так") } },
    )
    if (confirm) ConfirmDialog("Удалить напоминание?", onConfirm = { vm.delete() }, onDismiss = { confirm = false })
}
