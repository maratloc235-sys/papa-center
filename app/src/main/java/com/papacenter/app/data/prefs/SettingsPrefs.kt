package com.papacenter.app.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FontSize(val label: String, val scale: Float) {
    NORMAL("Обычный", 1.0f), LARGE("Крупный", 1.15f), HUGE("Очень крупный", 1.3f)
}

data class Settings(val darkTheme: Boolean = true, val fontSize: FontSize = FontSize.NORMAL, val festive: Boolean = true, val cardCollapsed: Boolean = false)

class SettingsPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        Settings(
            prefs.getBoolean("dark", true),
            FontSize.entries.firstOrNull { it.name == prefs.getString("font", null) } ?: FontSize.NORMAL,
            prefs.getBoolean("festive", true),
            prefs.getBoolean("cardCollapsed", false),
        )
    )
    val settings = state.asStateFlow()

    fun update(value: Settings) {
        prefs.edit().putBoolean("dark", value.darkTheme).putString("font", value.fontSize.name).putBoolean("festive", value.festive).putBoolean("cardCollapsed", value.cardCollapsed).apply()
        state.value = value
    }
}
