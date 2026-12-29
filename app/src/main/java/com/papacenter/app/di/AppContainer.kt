package com.papacenter.app.di

import android.content.Context
import com.papacenter.app.data.db.AppDatabase
import com.papacenter.app.data.prefs.SettingsPrefs
import com.papacenter.app.data.repository.CategoryRepository
import com.papacenter.app.data.repository.FinanceRepository
import com.papacenter.app.data.repository.NoteRepository
import com.papacenter.app.data.repository.ReminderRepository
import com.papacenter.app.data.repository.ShoppingRepository
import com.papacenter.app.export.JsonBackup
import com.papacenter.app.notification.NotificationHelper
import com.papacenter.app.notification.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Ручное внедрение зависимостей: для приложения такого размера Hilt не нужен. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val db by lazy { AppDatabase.create(context) }
    val settings = SettingsPrefs(context)
    val notifications = NotificationHelper(context)
    val scheduler = ReminderScheduler(context)
    val notes by lazy { NoteRepository(db.notes()) }
    val categories by lazy { CategoryRepository(db.categories()) }
    val shopping by lazy { ShoppingRepository(db.shopping()) }
    val finance by lazy { FinanceRepository(db.transactions()) }
    val reminders by lazy { ReminderRepository(db.reminders(), scheduler, notifications) }
    val backup by lazy { JsonBackup(db) }
}
