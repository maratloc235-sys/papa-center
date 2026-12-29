package com.papacenter.app

import com.papacenter.app.domain.model.TxType
import com.papacenter.app.domain.usecase.Amount
import com.papacenter.app.domain.usecase.DatedAmount
import com.papacenter.app.domain.usecase.StatisticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StatisticsTest {
    private fun item(date: String, value: Long, type: TxType = TxType.EXPENSE) =
        DatedAmount(LocalDate.parse(date), Amount(value, type, "Прочее"))

    @Test fun periodAcrossYears() {
        val s = StatisticsCalculator.calculate(
            listOf(
                item("2025-09-30", 999), // вне периода
                item("2025-11-10", 300),
                item("2026-01-05", 100),
                item("2026-01-06", 1000, TxType.INCOME),
            ),
            YearMonth.of(2026, 1), 3,
        )
        assertEquals(listOf(300L, 0L, 100L), s.months.map { it.expense })
        assertEquals(400L, s.total.expense)
        assertEquals(600L, s.total.balance)
        assertEquals(200L, s.averageExpense)
        assertEquals(300L, s.largestExpense?.amount?.value)
    }

    @Test fun empty() {
        val s = StatisticsCalculator.calculate(emptyList(), YearMonth.of(2026, 1), 6)
        assertEquals(6, s.months.size)
        assertEquals(0L, s.averageExpense)
        assertNull(s.largestExpense)
    }
}
