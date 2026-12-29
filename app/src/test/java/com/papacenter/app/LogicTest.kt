package com.papacenter.app

import com.papacenter.app.domain.model.TxType
import com.papacenter.app.domain.usecase.Amount
import com.papacenter.app.domain.usecase.Money
import com.papacenter.app.domain.usecase.MonthlySummaryCalculator
import com.papacenter.app.export.CsvFormat
import com.papacenter.app.export.CsvRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    @Test fun moneyParse() {
        assertEquals(123450L, Money.parse("1 234,5"))
        assertEquals(100L, Money.parse("1"))
        assertNull(Money.parse("-5"))
        assertNull(Money.parse("1,234"))
        assertNull(Money.parse(""))
    }

    @Test fun moneyFormat() {
        assertEquals("1\u00A0234\u00A0567,05\u00A0₽", Money.format(123456705))
        assertEquals("-10\u00A0₽", Money.format(-1000))
    }

    @Test fun summary() {
        val s = MonthlySummaryCalculator.calculate(
            listOf(
                Amount(10000, TxType.INCOME, "Пенсия"),
                Amount(3000, TxType.EXPENSE, "ЖКХ"),
                Amount(1000, TxType.EXPENSE, "Связь"),
            )
        )
        assertEquals(10000L, s.income)
        assertEquals(4000L, s.expense)
        assertEquals(6000L, s.balance)
        assertEquals("ЖКХ", s.shares.first().category)
        assertEquals(0.75f, s.shares.first().fraction, 0.001f)
    }

    @Test fun emptySummary() = assertTrue(MonthlySummaryCalculator.calculate(emptyList()).shares.isEmpty())

    @Test fun csvEscaping() {
        val csv = CsvFormat.build(listOf(CsvRow(LocalDate.of(2026, 1, 5), "Расход", "Прочее", "=1+1; \"x\"", 150)))
        assertTrue(csv.startsWith("\uFEFFДата;"))
        assertTrue(csv.contains("05.01.2026;Расход;Прочее;\"'=1+1; \"\"x\"\"\";1,50\r\n"))
    }
}
