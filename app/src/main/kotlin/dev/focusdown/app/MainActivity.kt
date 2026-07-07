package dev.focusdown.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.focusdown.app.ui.home.HomeRoute
import dev.focusdown.app.ui.theme.FaceDownOssTheme

class MainActivity : ComponentActivity() {

    // No-op callback: this is a best-effort ask. If denied, the foreground service notification
    // just won't be visible — the session still runs and tracks correctly either way (see
    // FocusForegroundService), so there's nothing else to react to here.
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            FaceDownOssTheme {
                AppScaffold()
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val alreadyGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!alreadyGranted) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private enum class AppTab(val label: String) {
    TIMER("Timer"),
    STATS("Stats"),
    SETTINGS("Settings"),
}

@Composable
private fun AppScaffold() {
    var selectedTab by remember { mutableStateOf(AppTab.TIMER) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == AppTab.TIMER,
                    onClick = { selectedTab = AppTab.TIMER },
                    icon = { Icon(Icons.Filled.Timer, contentDescription = null) },
                    label = { Text(AppTab.TIMER.label) },
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.STATS,
                    onClick = { selectedTab = AppTab.STATS },
                    icon = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                    label = { Text(AppTab.STATS.label) },
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { selectedTab = AppTab.SETTINGS },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label) },
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()

        when (selectedTab) {
            AppTab.TIMER -> HomeRoute(modifier = contentModifier)
            AppTab.STATS -> PlaceholderScreen(modifier = contentModifier, label = "Stats \u2014 coming soon")
            AppTab.SETTINGS -> PlaceholderScreen(modifier = contentModifier, label = "Settings \u2014 coming soon")
        }
    }
}

@Composable
private fun PlaceholderScreen(modifier: Modifier = Modifier, label: String) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(label)
    }
}
