package com.papacenter.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.PapaApp
import com.papacenter.app.R
import com.papacenter.app.data.prefs.FontSize
import com.papacenter.app.di.AppContainer
import com.papacenter.app.ui.common.ConfirmDialog
import com.papacenter.app.ui.common.DetailScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

/** Работает в области приложения: уход с экрана не прервёт запись копии. */
private fun AppContainer.run(context: Context, ok: String, fail: String, block: suspend () -> Unit) {
    scope.launch {
        val result = runCatching { withContext(Dispatchers.IO) { block() } }
        withContext(Dispatchers.Main) { toast(context, if (result.isSuccess) ok else fail) }
    }
}

private fun export(container: AppContainer, context: Context, uri: Uri) =
    container.run(context, "Копия сохранена", "Не удалось сохранить копию") {
        val json = container.backup.export()
        context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
    }

private fun restore(container: AppContainer, context: Context, uri: Uri) =
    container.run(context, "Данные восстановлены", "Не удалось прочитать копию. Данные не изменены.") {
        val json = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        container.reminders.cancelAll()
        try {
            container.backup.import(json)
        } finally {
            container.reminders.rescheduleAll()
        }
    }

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val container = (context as PapaApp).container
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    var pending by rememberSaveable { mutableStateOf<String?>(null) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) export(container, context, it)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        pending = it?.toString()
    }

    DetailScaffold("Настройки", onBack) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(settings.darkTheme, role = Role.Switch) {
                    container.settings.update(settings.copy(darkTheme = it))
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Тёмная тема", Modifier.weight(1f))
                Switch(settings.darkTheme, onCheckedChange = null)
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(settings.festive, role = Role.Switch) {
                    container.settings.update(settings.copy(festive = it, cardCollapsed = false))
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Праздничная тема 🎂", Modifier.weight(1f))
                Switch(settings.festive, onCheckedChange = null)
            }
            Text("Размер шрифта")
            FontSizeSelector(settings.fontSize) { container.settings.update(settings.copy(fontSize = it)) }
            Button({ save.launch("papa-center-backup.json") }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Сохранить резервную копию")
            }
            OutlinedButton({ open.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Восстановить из копии")
            }
            Text(stringResource(R.string.dedication), color = MaterialTheme.colorScheme.primary)
        }
    }
    pending?.let { uri ->
        ConfirmDialog(
            "Заменить все данные данными из копии?", "Заменить",
            onConfirm = { restore(container, context, Uri.parse(uri)) },
            onDismiss = { pending = null },
        )
    }
}

/** Три равные кнопки в один ряд. */
@Composable
private fun FontSizeSelector(selected: FontSize, onSelect: (FontSize) -> Unit) {
    // Подписи не растут вместе с выбранным размером, иначе не помещаются в ряд.
    val textSize = with(LocalDensity.current) { 15.dp.toSp() }
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FontSize.entries.forEach {
            val active = it == selected
            Surface(
                selected = active,
                onClick = { onSelect(it) },
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 56.dp).semantics { role = Role.RadioButton },
                shape = MaterialTheme.shapes.small,
                color = if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(it.label, fontSize = textSize, lineHeight = textSize * 1.3f, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
