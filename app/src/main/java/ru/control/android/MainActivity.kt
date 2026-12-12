package ru.control.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.control.android.ui.HomeScreen
import ru.control.android.ui.PanelScreen
import ru.control.android.ui.SettingsScreen
import ru.control.android.ui.theme.ControlTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ControlTheme {
                ControlRoot()
            }
        }
    }
}

private sealed class Dest(val route: String, val label: String) {
    data object Home : Dest("home", "Кнопки")
    data object Panel : Dest("panel", "Панель")
    data object Settings : Dest("settings", "Настройки")
}

@Composable
private fun ControlRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val items = listOf(Dest.Home, Dest.Panel, Dest.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEach { dest ->
                    val selected = current == dest.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            nav.navigate(dest.route) {
                                popUpTo(nav.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = when (dest) {
                                    Dest.Home -> Icons.Filled.Tune
                                    Dest.Panel -> Icons.Filled.Web
                                    Dest.Settings -> Icons.Filled.Settings
                                    else -> Icons.Filled.Dashboard
                                },
                                contentDescription = dest.label,
                            )
                        },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Dest.Home.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Dest.Home.route) { HomeScreen() }
            composable(Dest.Panel.route) { PanelScreen() }
            composable(Dest.Settings.route) { SettingsScreen() }
        }
    }
}
