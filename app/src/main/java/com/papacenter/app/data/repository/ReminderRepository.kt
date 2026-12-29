package com.papacenter.app.data.repository

import com.papacenter.app.data.db.dao.ReminderDao
import com.papacenter.app.data.db.entity.Reminder
import com.papacenter.app.domain.model.RepeatRule
import com.papacenter.app.domain.usecase.RepeatRuleCalculator
import com.papacenter.app.notification.NotificationHelper
import com.papacenter.app.notification.ReminderScheduler
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ReminderRepository(
    private val dao: ReminderDao,
    private val scheduler: ReminderScheduler,
    private val notifications: NotificationHelper,
) {
    val reminders = dao.observe()
    private val lock = Mutex()

    suspend fun get(id: Long) = dao.get(id)

    suspend fun save(reminder: Reminder) = lock.withLock {
        val rowId = dao.upsert(reminder)
        val id = if (reminder.id == 0L) rowId else reminder.id
        notifications.cancel(id)
        scheduler.schedule(reminder.copy(id = id))
    }

    suspend fun delete(id: Long) = lock.withLock {
        scheduler.cancel(id)
        notifications.cancel(id)
        dao.delete(id)
    }

    suspend fun setDone(id: Long, done: Boolean) = lock.withLock {
        val r = dao.get(id) ?: return@withLock
        val now = System.currentTimeMillis()
        var updated = r.copy(isDone = done, snoozeUntil = null)
        if (!done && updated.triggerAt <= now) {
            val next = RepeatRuleCalculator.next(r.anchorAt, r.repeatRule, now)
            // Разовое с прошедшим временем не должно зазвенеть сразу после снятия отметки.
            updated = if (next != null) updated.copy(triggerAt = next) else updated.copy(firedAt = now)
        }
        dao.upsert(updated)
        notifications.cancel(id)
        scheduler.schedule(updated)
    }

    suspend fun snooze(id: Long) = lock.withLock {
        val r = dao.get(id) ?: return@withLock
        notifications.cancel(id)
        if (r.isDone) return@withLock
        val updated = r.copy(snoozeUntil = System.currentTimeMillis() + SNOOZE_MS)
        dao.upsert(updated)
        scheduler.schedule(updated)
    }

    suspend fun onAlarm(id: Long, snoozed: Boolean) = lock.withLock {
        val r = dao.get(id) ?: return@withLock
        if (r.isDone) return@withLock
        notifications.show(r)
        val updated = if (snoozed) {
            r.copy(snoozeUntil = null)
        } else {
            val now = maxOf(System.currentTimeMillis(), r.triggerAt)
            val next = if (r.repeatRule == RepeatRule.NONE) null
            else RepeatRuleCalculator.next(r.anchorAt, r.repeatRule, now)
            r.copy(firedAt = now, triggerAt = next ?: r.triggerAt)
        }
        dao.upsert(updated)
        scheduler.schedule(updated)
    }

    /** После перезагрузки, обновления приложения или восстановления копии. */
    suspend fun rescheduleAll() = lock.withLock { dao.all().forEach(scheduler::schedule) }

    suspend fun cancelAll() = lock.withLock {
        dao.all().forEach { scheduler.cancel(it.id); notifications.cancel(it.id) }
    }

    private companion object { const val SNOOZE_MS = 10 * 60_000L }
}
