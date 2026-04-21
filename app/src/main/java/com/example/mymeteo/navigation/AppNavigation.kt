package com.example.mymeteo.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.mymeteo.ui.screens.*

@OptIn(ExperimentalMaterial3Api::class) // PrimaryTabRow пока требует аннотацию
@Composable
fun AppNavigation() {
    var tab by remember { mutableIntStateOf(0) } // mutableIntStateOf чуть эффективнее для чисел
    val titles = listOf("Dashboard", "Charts", "Settings")

    Scaffold(
        topBar = {
            Column {
                // Используем  PrimaryTabRow
                PrimaryTabRow(
                    selectedTabIndex = tab,
                    modifier = Modifier.statusBarsPadding(),
                    tabs = {
                        titles.forEachIndexed { i, t ->
                            Tab(
                                selected = tab == i,
                                onClick = { tab = i },
                                text = { Text(t) }
                            )
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> DashboardScreen()
                1 -> ChartsScreen()
                2 -> SettingsScreen()
            }
        }
    }
}
