package dev.focusdown.app

import android.Manifest
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.model.TimerPhase
import dev.focusdown.app.ui.home.HomeRoute
import dev.focusdown.app.ui.home.HomeViewModel
import dev.focusdown.app.ui.settings.SettingsRoute
import dev.focusdown.app.ui.stats.StatsRoute
import dev.focusdown.app.ui.theme.FaceDownOssTheme
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource

// AppCompatActivity (not plain ComponentActivity) so per-app language changes made through
// AppCompatDelegate are applied by recreating the activity on Android 12 and below.
class MainActivity : AppCompatActivity() {

    // Best-effort ask: if denied, the session notification just isn't visible; tracking still works.
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        val settingsRepository = SettingsRepository(this)
        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = null)
            // Wait for the stored settings (a few ms) rather than flashing the default theme.
            settings?.let { loaded ->
                FaceDownOssTheme(settings = loaded) {
                    AppScaffold()
                }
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

private enum class AppTab(@StringRes val label: Int, val selectedIcon: ImageVector, val icon: ImageVector) {
    TIMER(R.string.tab_timer, Icons.Filled.Timer, Icons.Outlined.Timer),
    STATS(R.string.tab_stats, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

@Composable
private fun AppScaffold() {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.TIMER) }
    val homeViewModel: HomeViewModel = viewModel()
    val phase by homeViewModel.phase.collectAsState()

    // During a session the screen is about the session only — no tab switching.
    val sessionActive = phase is TimerPhase.WaitingToStart ||
        phase is TimerPhase.Running ||
        phase is TimerPhase.GracePeriod ||
        phase is TimerPhase.Paused
    if (sessionActive && selectedTab != AppTab.TIMER) selectedTab = AppTab.TIMER

    // Landscape: a side rail instead of a bottom bar, so the bar doesn't eat a fifth of the height.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AnimatedVisibility(
                visible = !sessionActive && !landscape,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(if (selectedTab == tab) tab.selectedIcon else tab.icon, contentDescription = null)
                            },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            if (landscape && !sessionActive) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    Spacer(modifier = Modifier.weight(1f))
                    AppTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(if (selectedTab == tab) tab.selectedIcon else tab.icon, contentDescription = null)
                            },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            val contentModifier = Modifier
                .weight(1f)
                .fillMaxHeight()
            when (selectedTab) {
                AppTab.TIMER -> HomeRoute(modifier = contentModifier, viewModel = homeViewModel)
                AppTab.STATS -> StatsRoute(modifier = contentModifier)
                AppTab.SETTINGS -> SettingsRoute(modifier = contentModifier)
            }
        }
    }
}
