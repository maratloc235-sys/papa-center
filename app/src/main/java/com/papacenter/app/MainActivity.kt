package com.papacenter.app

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
                PapaNavHost(openReminders.value) { openReminders.value = false }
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
