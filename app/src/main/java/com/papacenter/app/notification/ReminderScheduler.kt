package com.papacenter.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.papacenter.app.data.db.entity.Reminder

class ReminderScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun canExact(): Boolean = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    fun schedule(reminder: Reminder) {
        cancel(reminder.id)
        if (reminder.isDone) return
        val firedAt = reminder.firedAt
        if (firedAt == null || firedAt < reminder.triggerAt) set(reminder.triggerAt, intent(reminder.id, false))
        reminder.snoozeUntil?.let { set(it, intent(reminder.id, true)) }
    }

    fun cancel(id: Long) {
        alarms.cancel(intent(id, false))
        alarms.cancel(intent(id, true))
    }

    private fun set(at: Long, pending: PendingIntent) {
        // Прошедшее время AlarmManager отрабатывает сразу — так догоняются пропущенные.
        if (canExact()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                return
            } catch (_: SecurityException) {
                // разрешение отозвали между проверкой и вызовом
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    private fun intent(id: Long, snoozed: Boolean): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(if (snoozed) ReminderReceiver.FIRE_SNOOZED else ReminderReceiver.FIRE)
            .setData(Uri.parse("papa://reminder/$id"))
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
