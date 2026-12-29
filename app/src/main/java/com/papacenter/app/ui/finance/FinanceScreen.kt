package com.papacenter.app.ui.finance

import androidx.compose.material.icons.filled.BarChart
import com.papacenter.app.ui.common.animatedAmount
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.papacenter.app.ui.common.LetterBadge
import com.papacenter.app.ui.common.categoryColor
import com.papacenter.app.ui.common.heroBrush
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.domain.model.TxType
import com.papacenter.app.domain.usecase.Money
import com.papacenter.app.export.CsvExporter
import com.papacenter.app.ui.common.TabScaffold
import com.papacenter.app.ui.common.appViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ru = Locale("ru")
private val dayFormat = DateTimeFormatter.ofPattern("d MMMM", ru)

@Composable
fun FinanceScreen(onOpen: (Long) -> Unit, onStatistics: () -> Unit, onSettings: () -> Unit) {
    val vm = appViewModel { FinanceViewModel(it.finance, it.categories) }
    val state by vm.state.collectAsStateWithLifecycle()
    val month by vm.month.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    TabScaffold(
        "Финансы", onSettings, onAdd = { onOpen(0) },
        actions = {
            IconButton(onStatistics) { Icon(Icons.Filled.BarChart, "Статистика") }
            val items = state?.items
            if (!items.isNullOrEmpty()) IconButton({
                scope.launch {
                    runCatching { context.startActivity(CsvExporter.share(context, "finance-$month.csv", vm.csvRows(items))) }
                        .onFailure { Toast.makeText(context, "Не удалось создать отчёт", Toast.LENGTH_LONG).show() }
                }
            }) { Icon(Icons.Filled.Share, "Отправить отчёт CSV") }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ vm.shift(-1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Предыдущий месяц") }
                    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, ru).replaceFirstChar { it.uppercase(ru) }
                    Text("$name ${month.year}", Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                    IconButton({ vm.shift(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Следующий месяц") }
                }
            }
            val data = state?.takeIf { it.month == month } ?: return@LazyColumn
            item {
                val onHero = MaterialTheme.colorScheme.onPrimaryContainer
                Column(
                    Modifier.fillMaxWidth().background(heroBrush(), MaterialTheme.shapes.large).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Баланс за месяц", color = onHero)
                    Text(Money.format(animatedAmount(data.summary.balance)), color = onHero, style = MaterialTheme.typography.headlineMedium)
                    SummaryLine("↑ Доход", animatedAmount(data.summary.income), onHero)
                    SummaryLine("↓ Расход", animatedAmount(data.summary.expense), onHero)
                }
            }
            if (data.items.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Нет операций за этот месяц", Modifier.padding(16.dp), textAlign = TextAlign.Center)
                    Button({ onOpen(0) }, Modifier.heightIn(min = 56.dp)) { Text("Добавить") }
                }
            } else {
                if (data.summary.shares.isNotEmpty()) item { PieChart(data.summary.shares, data.colors) }
                items(data.items, key = { it.id }) { tx ->
                    Card(onClick = { onOpen(tx.id) }, Modifier.animateItem().fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            val hex = data.colors[tx.category].takeIf { tx.type == TxType.EXPENSE }
                            LetterBadge(tx.category, categoryColor(tx.category, hex))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(tx.category, style = MaterialTheme.typography.titleMedium)
                                if (tx.note.isNotEmpty()) Text(tx.note)
                                Text(LocalDate.ofEpochDay(tx.date).format(dayFormat), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val income = tx.type == TxType.INCOME
                            Text(
                                (if (income) "+" else "−") + Money.format(tx.amount),
                                color = if (income) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: Long, color: Color) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), color = color)
        Text(Money.format(value), color = color, style = MaterialTheme.typography.titleMedium)
    }
}
