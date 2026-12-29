package com.papacenter.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.papacenter.app.ui.finance.StatisticsScreen
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.papacenter.app.ui.finance.FinanceScreen
import com.papacenter.app.ui.finance.TransactionEditScreen
import com.papacenter.app.ui.notes.NoteEditScreen
import com.papacenter.app.ui.notes.NotesScreen
import com.papacenter.app.ui.reminders.ReminderEditScreen
import com.papacenter.app.ui.reminders.RemindersScreen
import com.papacenter.app.ui.settings.SettingsScreen
import com.papacenter.app.ui.shopping.ShoppingScreen

enum class NavItem(val route: String, val label: String, val icon: ImageVector) {
    NOTES("notes", "Заметки", Icons.AutoMirrored.Filled.Notes),
    REMINDERS("reminders", "Напоминания", Icons.Filled.Notifications),
    SHOPPING("shopping", "Покупки", Icons.Filled.ShoppingCart),
    FINANCE("finance", "Финансы", Icons.Filled.AccountBalanceWallet),
}

private fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun PapaNavHost(openReminders: Boolean, onRemindersOpened: () -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val settings = { nav.navigate("settings") { launchSingleTop = true } }

    Scaffold(
        bottomBar = {
            if (route == null || NavItem.entries.any { it.route == route }) NavigationBar {
                // Подписи не растут вместе с настройкой шрифта, иначе «Напоминания» не помещается.
                val size = with(LocalDensity.current) { 12.dp.toSp() }
                NavItem.entries.forEach { item ->
                    NavigationBarItem(
                        selected = route == item.route,
                        onClick = { nav.openTab(item.route) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label, fontSize = size, letterSpacing = 0.sp, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, NavItem.NOTES.route, Modifier.padding(bottom = padding.calculateBottomPadding()).consumeWindowInsets(PaddingValues(bottom = padding.calculateBottomPadding())),
            enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 8 } },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { -it / 8 } },
            popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { it / 8 } },
        ) {
            val idArg = listOf(navArgument("id") { type = NavType.LongType })
            composable(NavItem.NOTES.route) { NotesScreen({ nav.navigate("note/$it") }, settings) }
            composable(NavItem.REMINDERS.route) { RemindersScreen({ nav.navigate("reminder/$it") }, settings) }
            composable(NavItem.SHOPPING.route) { ShoppingScreen(settings) }
            composable(NavItem.FINANCE.route) { FinanceScreen({ nav.navigate("transaction/$it") }, { nav.navigate("statistics") { launchSingleTop = true } }, settings) }
            composable("statistics") { StatisticsScreen { nav.popBackStack() } }
            composable("note/{id}", idArg) { NoteEditScreen(it.arguments!!.getLong("id")) { nav.popBackStack() } }
            composable("reminder/{id}", idArg) { ReminderEditScreen(it.arguments!!.getLong("id")) { nav.popBackStack() } }
            composable("transaction/{id}", idArg) { TransactionEditScreen(it.arguments!!.getLong("id")) { nav.popBackStack() } }
            composable("settings") { SettingsScreen { nav.popBackStack() } }
        }
        // Внутри Scaffold: к этому моменту граф навигации уже установлен.
        LaunchedEffect(openReminders) {
            if (openReminders) {
                nav.popBackStack(NavItem.NOTES.route, inclusive = false)
                nav.openTab(NavItem.REMINDERS.route)
                onRemindersOpened()
            }
        }
    }
}
