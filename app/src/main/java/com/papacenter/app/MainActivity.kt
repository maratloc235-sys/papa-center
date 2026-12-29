package com.papacenter.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.papacenter.app.ui.common.BirthdayGreeting
import com.papacenter.app.ui.common.LocalFestive
import com.papacenter.app.ui.common.LocalShowGreeting
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papacenter.app.ui.navigation.PapaNavHost
import com.papacenter.app.ui.theme.PapaTheme

class MainActivity : ComponentActivity() {
    private val openReminders = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        val fromNotification = openReminders.value
        val prefs = (application as PapaApp).container.settings
        setContent {
            val settings by prefs.settings.collectAsStateWithLifecycle()
            DisposableEffect(settings.darkTheme) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (settings.darkTheme) SystemBarStyle.dark(transparent)
                else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            PapaTheme(settings) {
                // Поздравление появляется при запуске и открывается заново с карточки на вкладке «Заметки».
                var greeting by rememberSaveable { mutableStateOf(settings.festive && !fromNotification) }
                CompositionLocalProvider(
                    LocalFestive provides settings.festive,
                    LocalShowGreeting provides { greeting = true },
                ) {
                    Box {
                        PapaNavHost(openReminders.value) { openReminders.value = false }
                        if (greeting && settings.festive) BirthdayGreeting { greeting = false }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.getBooleanExtra(OPEN_REMINDERS, false) == true) openReminders.value = true
    }

    companion object { const val OPEN_REMINDERS = "open_reminders" }
}
