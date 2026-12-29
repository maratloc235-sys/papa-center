package com.papacenter.app.domain.usecase

import com.papacenter.app.domain.model.RepeatRule
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object RepeatRuleCalculator {
    /**
     * Первое срабатывание строго позже [after]. Отсчёт всегда от [anchor], поэтому
     * «31-е каждый месяц» после короткого февраля возвращается на 31-е.
     */
    fun next(anchor: Long, rule: RepeatRule, after: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
        val unit = when (rule) {
            RepeatRule.NONE -> return null
            RepeatRule.DAILY -> ChronoUnit.DAYS
            RepeatRule.WEEKLY -> ChronoUnit.WEEKS
            RepeatRule.MONTHLY -> ChronoUnit.MONTHS
        }
        if (anchor > after) return anchor
        val start = ZonedDateTime.ofInstant(Instant.ofEpochMilli(anchor), zone)
        val end = ZonedDateTime.ofInstant(Instant.ofEpochMilli(after), zone)
        var step = (unit.between(start, end) - 1).coerceAtLeast(0)
        while (true) {
            val candidate = start.plus(step, unit).toInstant().toEpochMilli()
            if (candidate > after) return candidate
            step++
        }
    }
}
