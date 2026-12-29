package com.papacenter.app

import android.app.Application
import com.papacenter.app.di.AppContainer
import kotlinx.coroutines.launch

class PapaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifications.createChannel()
        // Восстанавливает будильники после принудительной остановки приложения.
        container.scope.launch { container.reminders.rescheduleAll() }
    }
}
