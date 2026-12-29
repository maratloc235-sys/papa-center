package com.papacenter.app.domain.usecase

import com.papacenter.app.domain.model.TxType
import java.time.LocalDate
import java.time.YearMonth

data class DatedAmount(val date: LocalDate, val amount: Amount)

data class MonthTotal(val month: YearMonth, val income: Long, val expense: Long)

data class Statistics(
    val months: List<MonthTotal>,
    val total: MonthlySummary,
    /** Средний расход по месяцам, в которых были расходы. */
    val averageExpense: Long,
    val largestExpense: DatedAmount?,
)

object StatisticsCalculator {
    /** Статистика за [count] месяцев, заканчивая [end]. Пустые месяцы остаются с нулями. */
    fun calculate(items: List<DatedAmount>, end: YearMonth, count: Int): Statistics {
        val range = (count - 1 downTo 0).map { end.minusMonths(it.toLong()) }
        val byMonth = items.groupBy { YearMonth.from(it.date) }
        val inRange = range.flatMap { byMonth[it].orEmpty() }
        val months = range.map { month ->
            val summary = MonthlySummaryCalculator.calculate(byMonth[month].orEmpty().map { it.amount })
            MonthTotal(month, summary.income, summary.expense)
        }
        val spent = months.filter { it.expense > 0 }
        return Statistics(
            months = months,
            total = MonthlySummaryCalculator.calculate(inRange.map { it.amount }),
            averageExpense = if (spent.isEmpty()) 0 else spent.sumOf { it.expense } / spent.size,
            largestExpense = inRange.filter { it.amount.type == TxType.EXPENSE }.maxByOrNull { it.amount.value },
        )
    }
}
