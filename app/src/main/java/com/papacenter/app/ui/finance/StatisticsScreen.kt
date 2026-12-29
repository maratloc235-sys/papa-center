package com.papacenter.app.ui.finance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.domain.usecase.Money
import com.papacenter.app.domain.usecase.MonthTotal
import com.papacenter.app.ui.common.DetailScaffold
import com.papacenter.app.ui.common.appViewModel
import com.papacenter.app.ui.common.appear
import com.papacenter.app.ui.common.categoryColor
import com.papacenter.app.ui.common.heroBrush
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ru = Locale("ru")
private val incomeColor = Color(0xFF4CAF82)
private val expenseColor = Color(0xFFE8735A)

@Composable
fun StatisticsScreen(onBack: () -> Unit) {
    val vm = appViewModel { StatisticsViewModel(it.finance, it.categories) }
    val state by vm.state.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()

    DetailScaffold("Статистика", onBack) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 6, 12).forEach {
                    FilterChip(period == it, { vm.period.value = it }, { Text("$it мес.") }, Modifier.heightIn(min = 48.dp))
                }
            }
            val data = state ?: return@Column
            val stats = data.statistics
            if (stats.total.income == 0L && stats.total.expense == 0L) {
                Text("За этот период операций нет")
                return@Column
            }
            val onHero = MaterialTheme.colorScheme.onPrimaryContainer
            Column(Modifier.fillMaxWidth().background(heroBrush(), MaterialTheme.shapes.large).padding(20.dp)) {
                Text("Доход: ${Money.format(stats.total.income)}", color = onHero)
                Text("Расход: ${Money.format(stats.total.expense)}", color = onHero)
                Text("Остаток: ${Money.format(stats.total.balance)}", color = onHero, style = MaterialTheme.typography.titleLarge)
                Text("В среднем расход в месяц: ${Money.format(stats.averageExpense)}", color = onHero)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("■ Доход", color = incomeColor)
                        Text("■ Расход", color = expenseColor)
                    }
                    Bars(stats.months)
                }
            }

            Text("По месяцам", style = MaterialTheme.typography.titleLarge)
            stats.months.asReversed().forEach {
                val name = it.month.month.getDisplayName(TextStyle.FULL_STANDALONE, ru).replaceFirstChar { c -> c.uppercase(ru) }
                Column {
                    Text("$name ${it.month.year}", style = MaterialTheme.typography.titleMedium)
                    Text("+${Money.format(it.income)}   −${Money.format(it.expense)}")
                }
            }

            if (stats.total.shares.isNotEmpty()) Text("На что уходят деньги", style = MaterialTheme.typography.titleLarge)
            val grow = appear(period)
            stats.total.shares.forEach {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(it.category, Modifier.weight(1f))
                        Text(Money.format(it.sum))
                    }
                    LinearProgressIndicator(
                        progress = { it.fraction * grow },
                        Modifier.fillMaxWidth().height(10.dp),
                        color = categoryColor(it.category, data.colors[it.category]),
                    )
                }
            }

            stats.largestExpense?.let {
                Text(
                    "Самая крупная трата: ${Money.format(it.amount.value)}, ${it.amount.category}, " +
                        it.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", ru)),
                )
            }
        }
    }
}

/** Парные столбики «доход / расход», вырастающие при открытии. */
@Composable
private fun Bars(months: List<MonthTotal>) {
    val grow = appear(months.size, 900)
    val max = months.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1)
    Canvas(
        Modifier.fillMaxWidth().height(180.dp)
            .semantics { contentDescription = "Диаграмма доходов и расходов, значения в списке ниже" },
    ) {
        val slot = size.width / months.size
        val bar = slot * 0.35f
        months.forEachIndexed { i, month ->
            listOf(month.income to incomeColor, month.expense to expenseColor).forEachIndexed { j, (value, color) ->
                val height = size.height * (value.toFloat() / max) * grow
                drawRoundRect(
                    color,
                    Offset(slot * i + slot * 0.15f + bar * j, size.height - height),
                    Size(bar * 0.92f, height),
                    CornerRadius(4.dp.toPx()),
                )
            }
        }
    }
    // Подписи фиксированного размера, чтобы 12 месяцев помещались в ряд.
    val textSize = with(LocalDensity.current) { 11.dp.toSp() }
    Row {
        months.forEach {
            Text(
                it.month.month.getDisplayName(TextStyle.SHORT_STANDALONE, ru).take(3),
                Modifier.weight(1f), fontSize = textSize, textAlign = TextAlign.Center, maxLines = 1,
            )
        }
    }
}
