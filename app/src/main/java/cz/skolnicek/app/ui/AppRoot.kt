@file:OptIn(ExperimentalMaterial3Api::class)

package cz.skolnicek.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.skolnicek.app.ui.screens.ExamsScreen
import cz.skolnicek.app.ui.screens.GradesScreen
import cz.skolnicek.app.ui.screens.ScheduleScreen
import cz.skolnicek.app.ui.screens.SettingsScreen

enum class Screen(val label: String, val icon: ImageVector) {
    SCHEDULE("Rozvrh", Icons.Rounded.CalendarMonth),
    EXAMS("Písemky", Icons.Rounded.EditNote),
    GRADES("Známky", Icons.Rounded.School),
    SETTINGS("Nastavení", Icons.Rounded.Settings),
}

@Composable
fun AppRoot(viewModel: MainViewModel) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var screenName by rememberSaveable { mutableStateOf(Screen.SCHEDULE.name) }
    val screen = Screen.entries.firstOrNull { it.name == screenName } ?: Screen.SCHEDULE
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message -> snackbar.showSnackbar(message) }
    }
    BackHandler(enabled = screen != Screen.SCHEDULE) {
        screenName = Screen.SCHEDULE.name
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Školníček", fontWeight = FontWeight.Bold)
                        Text(
                            screen.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (screen != Screen.SCHEDULE) {
                        IconButton(onClick = {
                            viewModel.today()
                            screenName = Screen.SCHEDULE.name
                        }) {
                            Icon(Icons.Rounded.Today, contentDescription = "Dnes")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Screen.entries.forEach { item ->
                    NavigationBarItem(
                        selected = screen == item,
                        onClick = { screenName = item.name },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (screen) {
                Screen.SCHEDULE -> ScheduleScreen(ui, viewModel)
                Screen.EXAMS -> ExamsScreen(ui, viewModel)
                Screen.GRADES -> GradesScreen(ui, viewModel)
                Screen.SETTINGS -> SettingsScreen(ui, viewModel)
            }
        }
    }
}
