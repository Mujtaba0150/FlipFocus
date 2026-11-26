package dev.focusdown.app

import androidx.compose.runtime.CompositionLocalProvider
import java.time.LocalDate
import dev.focusdown.app.ui.components.todayFlow
import dev.focusdown.app.ui.components.LocalToday
import android.app.UiModeManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.model.TimerPhase
import dev.focusdown.app.ui.home.HomeRoute
import dev.focusdown.app.ui.onboarding.OnboardingRoute
import androidx.lifecycle.lifecycleScope
import dev.focusdown.app.data.goals.GoalHistory
import dev.focusdown.app.reminders.ReminderScheduler
import kotlinx.coroutines.launch
import dev.focusdown.app.ui.home.HomeViewModel
import dev.focusdown.app.ui.settings.SettingsRoute
import dev.focusdown.app.ui.stats.StatsRoute
import dev.focusdown.app.ui.theme.FaceDownOssTheme
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import dev.focusdown.app.ui.components.SpotlightController
import dev.focusdown.app.ui.components.SpotlightHost
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import dev.focusdown.app.domain.model.SessionRecord
import dev.focusdown.app.ui.components.LocalSpotlight
import dev.focusdown.app.ui.components.SpotlightStep
import dev.focusdown.app.ui.components.SpotlightTour
import dev.focusdown.app.ui.components.TOUR_APP
import dev.focusdown.app.ui.stats.PRACTICE_PREVIEW_SESSION_ID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import dev.focusdown.app.widget.WidgetLaunch

// AppCompatActivity (not plain ComponentActivity) so per-app language changes made through
// AppCompatDelegate are applied by recreating the activity on Android 12 and below.
class MainActivity : AppCompatActivity() {

    /**
     * Set once the first screen can show its real state: the stored settings have loaded, and
     * so has the Timer screen's copy of them. The launch screen stays up until then.
     */
    @Volatile
    private var contentReady = false

    /** What a tapped home-screen widget asked for, until the app has acted on it. */
    private val widgetLaunch = MutableStateFlow<WidgetLaunch?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !contentReady }
        super.onCreate(savedInstanceState)
        // Only a fresh launch: a recreated activity (rotation, language) mustn't act on it again.
        if (savedInstanceState == null) handleWidgetIntent(intent)
        enableEdgeToEdge()
        // Keeps the saved goal days up to date (they're also caught up before a goal change).
        lifecycleScope.launch { GoalHistory(this@MainActivity).saveUpToToday() }
        // Sets the reminders' alarms, e.g. the streak reminder that's on from the start.
        lifecycleScope.launch { ReminderScheduler.rescheduleAll(this@MainActivity) }
        val settingsRepository = SettingsRepository(this)
        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = null)
            // Wait for the stored settings (a few ms) rather than flashing the default theme.
            settings?.let { loaded ->
                LaunchedEffect(loaded.themeMode) { tellSystemThemeMode(loaded.themeMode) }
                val today by remember { todayFlow(this) }.collectAsState(initial = LocalDate.now())
                FaceDownOssTheme(settings = loaded) {
                  CompositionLocalProvider(LocalToday provides today) {
                    if (loaded.onboardingCompleted) {
                        val spotlight = remember {
                            SpotlightController { id ->
                                lifecycleScope.launch { settingsRepository.update { it.copy(toursSeen = it.toursSeen + id) } }
                            }
                        }
                        LaunchedEffect(loaded.toursSeen) { spotlight.seen = loaded.toursSeen }
                        val launch by widgetLaunch.collectAsState()
                        SpotlightHost(spotlight) {
                            AppScaffold(launch, onLaunchHandled = { widgetLaunch.value = null }, onReady = { contentReady = true })
                        }
                    } else {
                        // Widgets do nothing until the intro is done.
                        SideEffect {
                            widgetLaunch.value = null
                            contentReady = true
                        }
                        // The intro also asks for notification permission, with an explanation,
                        // instead of the app prompting the moment it opens.
                        OnboardingRoute(
                            onFinished = {
                                lifecycleScope.launch { settingsRepository.update { it.copy(onboardingCompleted = true) } }
                            },
                        )
                    }
                  }
                }
            }
        }
    }

    /**
     * The launch screen is drawn by the system before the app runs, so it only knows the
     * phone's dark-mode setting. On Android 12+ the app can store its own choice with the
     * system, and the launch screen then follows the theme picked in Appearance.
     */
    private fun tellSystemThemeMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
        val nightMode = when (mode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        }
        uiModeManager.setApplicationNightMode(nightMode)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        WidgetLaunch.from(intent)?.let { widgetLaunch.value = it }
    }
}

private enum class AppTab(@StringRes val label: Int, val selectedIcon: ImageVector, val icon: ImageVector) {
    TIMER(R.string.tab_timer, Icons.Filled.Timer, Icons.Outlined.Timer),
    STATS(R.string.tab_stats, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

@Composable
private fun AppScaffold(widgetLaunch: WidgetLaunch?, onLaunchHandled: () -> Unit, onReady: () -> Unit) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.TIMER) }
    /** Bumped when the Grid widget asks for Stats at the grid. */
    var gridRequest by remember { mutableStateOf(0) }
    val homeViewModel: HomeViewModel = viewModel()
    val phase by homeViewModel.phase.collectAsState()
    // The launch screen waits for the Timer screen's settings, so it doesn't open blank.
    val homeReady by homeViewModel.settingsLoaded.collectAsState()
    if (homeReady) SideEffect { onReady() }

    // A tapped widget: Stats opens the Stats tab; the Timer widget starts its session.
    LaunchedEffect(widgetLaunch) {
        when (widgetLaunch) {
            null -> return@LaunchedEffect
            WidgetLaunch.OpenStats -> selectedTab = AppTab.STATS
            WidgetLaunch.OpenStatsGrid -> {
                selectedTab = AppTab.STATS
                gridRequest++
            }
            is WidgetLaunch.StartTimer -> {
                selectedTab = AppTab.TIMER
                homeViewModel.startWidgetSession(widgetLaunch.minutes, widgetLaunch.overtime, widgetLaunch.dnd, widgetLaunch.noPause, widgetLaunch.categoryId)
            }
            WidgetLaunch.ConfirmEnd -> {
                selectedTab = AppTab.TIMER
                homeViewModel.requestEndConfirmation()
            }
            is WidgetLaunch.StartPomodoro -> {
                selectedTab = AppTab.TIMER
                homeViewModel.startWidgetPomodoro(widgetLaunch.plan, widgetLaunch.categoryId, widgetLaunch.dnd, widgetLaunch.noPause)
            }
        }
        onLaunchHandled()
    }

    // During a session the screen is about the session only — no tab switching.
    val sessionActive = phase is TimerPhase.WaitingToStart ||
        phase is TimerPhase.Running ||
        phase is TimerPhase.GracePeriod ||
        phase is TimerPhase.Paused
    if (sessionActive && selectedTab != AppTab.TIMER) selectedTab = AppTab.TIMER

    GuidedTour(
        onNavigate = { name -> AppTab.entries.firstOrNull { it.name == name }?.let { selectedTab = it } },
        homeViewModel = homeViewModel,
        phase = phase,
    )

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
                AppTab.STATS -> StatsRoute(modifier = contentModifier, gridRequest = gridRequest)
                AppTab.SETTINGS -> SettingsRoute(modifier = contentModifier)
            }
        }
    }
}

/**
 * The one guided tour, shown right after the intro: it walks the Timer screen, offers a
 * 5-second test drive (a real session that's never saved), then moves on to Stats — where the
 * test drive is shown as a preview — and Settings, switching screens by itself.
 */
@Composable
private fun GuidedTour(
    onNavigate: (String) -> Unit,
    homeViewModel: HomeViewModel,
    phase: TimerPhase,
) {
    val spotlight = LocalSpotlight.current ?: return
    val context = LocalContext.current
    val isPractice by homeViewModel.isPractice.collectAsState()

    SideEffect {
        spotlight.navigate = onNavigate
        spotlight.startPractice = {
            onNavigate(AppTab.TIMER.name)
            homeViewModel.startPractice()
        }
    }

    LaunchedEffect(spotlight.seen) {
        if (TOUR_APP in spotlight.seen) return@LaunchedEffect
        delay(TOUR_START_DELAY_MILLIS) // let the first screen settle after the intro
        spotlight.start(appTour())
    }

    // Hand control back to the tour when the test drive ends, however it ends.
    var practiceStarted by remember { mutableStateOf(false) }
    LaunchedEffect(phase, isPractice) {
        if (!isPractice) return@LaunchedEffect
        when (phase) {
            is TimerPhase.Idle -> if (practiceStarted) {
                // Never flipped face down in time, or cancelled.
                practiceStarted = false
                homeViewModel.finishPractice()
                spotlight.practiceEnded(null)
            }
            is TimerPhase.Failed -> {
                practiceStarted = false
                homeViewModel.finishPractice()
                spotlight.practiceEnded(null)
            }
            is TimerPhase.Completed -> {
                practiceStarted = false
                delay(PRACTICE_RESULT_PAUSE_MILLIS) // a beat to register it finished
                homeViewModel.finishPractice()
                spotlight.practiceEnded(
                    SessionRecord(
                        id = PRACTICE_PREVIEW_SESSION_ID,
                        startedAtEpochMillis = phase.result.startedAtEpochMillis,
                        focusedSeconds = phase.result.focusedSeconds,
                        pickupCount = phase.result.pickupCount,
                        category = phase.result.category,
                        notes = context.getString(R.string.tour_test_drive_session_name),
                    ),
                )
            }
            else -> practiceStarted = true
        }
    }
}

private const val TOUR_START_DELAY_MILLIS = 700L
private const val PRACTICE_RESULT_PAUSE_MILLIS = 700L

private fun appTour() = SpotlightTour(
    id = TOUR_APP,
    steps = listOf(
        // Timer
        SpotlightStep(listOf("timer.pomodoro"), R.string.tour_timer_pomodoro_title, R.string.tour_timer_pomodoro_body, screen = AppTab.TIMER.name),
        SpotlightStep(listOf("timer.duration"), R.string.tour_timer_duration_title, R.string.tour_timer_duration_body, action = "timer.countdown"),
        SpotlightStep(listOf("timer.modes"), R.string.tour_timer_modes_title, R.string.tour_timer_modes_body),
        SpotlightStep(listOf("timer.presets"), R.string.tour_timer_presets_title, R.string.tour_timer_presets_body),
        SpotlightStep(listOf("timer.categories"), R.string.tour_timer_categories_title, R.string.tour_timer_categories_body),
        SpotlightStep(listOf("timer.start"), R.string.tour_timer_start_title, R.string.tour_timer_start_body),
        SpotlightStep(listOf("timer.freehand"), R.string.tour_timer_freehand_title, R.string.tour_timer_freehand_body),
        SpotlightStep(listOf("timer.start"), R.string.tour_test_drive_title, R.string.tour_test_drive_body, testDrive = true),
        // Stats (the test drive, if taken, shows up here as a preview)
        SpotlightStep(
            listOf("stats.summary1", "stats.summary2"),
            R.string.tour_stats_summary_title,
            R.string.tour_stats_summary_body,
            screen = AppTab.STATS.name,
            action = "stats.top",
        ),
        SpotlightStep(listOf("stats.grid"), R.string.tour_stats_grid_title, R.string.tour_stats_grid_body, action = "stats.grid"),
        SpotlightStep(listOf("stats.weekly"), R.string.tour_stats_weekly_title, R.string.tour_stats_weekly_body, action = "stats.weekly"),
        SpotlightStep(
            listOf("stats.recent", "stats.recentFirst"),
            R.string.tour_stats_recent_title,
            R.string.tour_stats_recent_body,
            action = "stats.recent",
        ),
        // Settings
        SpotlightStep(
            listOf("settings.timerOptions"),
            R.string.tour_settings_timer_options_title,
            R.string.tour_settings_timer_options_body,
            screen = AppTab.SETTINGS.name,
        ),
        SpotlightStep(listOf("settings.countdown", "settings.pomodoro"), R.string.tour_settings_modes_title, R.string.tour_settings_modes_body),
        SpotlightStep(listOf("settings.categories"), R.string.tour_settings_categories_title, R.string.tour_settings_categories_body),
        SpotlightStep(listOf("settings.tile"), R.string.tour_settings_tile_title, R.string.tour_settings_tile_body),
        SpotlightStep(
            listOf("settings.goal", "settings.reminders", "settings.milestones"),
            R.string.tour_settings_goals_title,
            R.string.tour_settings_goals_body,
        ),
        SpotlightStep(listOf("settings.appearance", "settings.language"), R.string.tour_settings_appearance_title, R.string.tour_settings_appearance_body),
        SpotlightStep(listOf("settings.data"), R.string.tour_settings_data_title, R.string.tour_settings_data_body),
    ),
)

