package com.papacenter.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.papacenter.app.PapaApp
import com.papacenter.app.data.repository.ReminderRepository
import kotlinx.coroutines.launch

private fun BroadcastReceiver.runAsync(context: Context, block: suspend (ReminderRepository) -> Unit) {
    val container = (context.applicationContext as PapaApp).container
    val result = goAsync()
    container.scope.launch {
        try {
            block(container.reminders)
        } finally {
            result.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.lastPathSegment?.toLongOrNull() ?: return
        runAsync(context) { repo ->
            when (intent.action) {
                FIRE -> repo.onAlarm(id, snoozed = false)
                FIRE_SNOOZED -> repo.onAlarm(id, snoozed = true)
                DONE -> repo.setDone(id, true)
                SNOOZE -> repo.snooze(id)
            }
        }
    }

    companion object {
        const val FIRE = "com.papacenter.app.FIRE"
        const val FIRE_SNOOZED = "com.papacenter.app.FIRE_SNOOZED"
        const val DONE = "com.papacenter.app.DONE"
        const val SNOOZE = "com.papacenter.app.SNOOZE"
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        runAsync(context) { it.rescheduleAll() }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
