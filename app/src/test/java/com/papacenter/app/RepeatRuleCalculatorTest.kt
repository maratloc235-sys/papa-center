package com.papacenter.app

import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.domain.usecase.RepeatRuleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RepeatRuleCalculatorTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private fun ms(text: String, z: ZoneId = zone) = LocalDateTime.parse(text).atZone(z).toInstant().toEpochMilli()
    private fun next(anchor: String, rule: RepeatRule, after: String) =
        RepeatRuleCalculator.next(ms(anchor), rule, ms(after), zone)

    @Test fun none() = assertNull(next("2026-01-01T09:00", RepeatRule.NONE, "2026-01-01T09:00"))

    @Test fun futureAnchorIsKept() =
        assertEquals(ms("2026-05-01T09:00"), next("2026-05-01T09:00", RepeatRule.DAILY, "2026-01-01T00:00"))

    @Test fun dailyIsStrictlyAfter() =
        assertEquals(ms("2026-01-03T09:00"), next("2026-01-01T09:00", RepeatRule.DAILY, "2026-01-02T09:00"))

    @Test fun dailySkipsMissedDays() =
        assertEquals(ms("2026-03-11T09:00"), next("2026-01-01T09:00", RepeatRule.DAILY, "2026-03-10T12:00"))

    @Test fun weekly() =
        assertEquals(ms("2026-01-15T09:00"), next("2026-01-01T09:00", RepeatRule.WEEKLY, "2026-01-08T10:00"))

    @Test fun monthlyKeepsDay31() {
        assertEquals(ms("2026-02-28T09:00"), next("2026-01-31T09:00", RepeatRule.MONTHLY, "2026-01-31T09:00"))
        assertEquals(ms("2026-03-31T09:00"), next("2026-01-31T09:00", RepeatRule.MONTHLY, "2026-02-28T09:00"))
    }

    @Test fun dailyKeepsLocalTimeAcrossDst() {
        val berlin = ZoneId.of("Europe/Berlin")
        assertEquals(
            ms("2026-03-29T09:00", berlin),
            RepeatRuleCalculator.next(ms("2026-03-28T09:00", berlin), RepeatRule.DAILY, ms("2026-03-28T09:00", berlin), berlin),
        )
    }
}
