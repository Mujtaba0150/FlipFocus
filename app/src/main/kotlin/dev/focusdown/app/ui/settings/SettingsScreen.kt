package dev.focusdown.app.ui.settings

import dev.focusdown.app.data.settings.WeekStart
import dev.focusdown.app.ui.theme.LocalFirstDayOfWeek
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import dev.focusdown.app.data.settings.PomodoroTileDefaults
import dev.focusdown.app.ui.components.PomodoroSetupForm
import androidx.compose.material.icons.filled.Repeat
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.runtime.CompositionLocalProvider
import dev.focusdown.app.ui.theme.LocalRingSettings
import dev.focusdown.app.data.settings.RingSettings
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.RadioButton
import dev.focusdown.app.data.settings.AppLanguage
import dev.focusdown.app.data.settings.AppLanguages
import androidx.compose.material.icons.filled.Replay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.PaletteStyleOption
import dev.focusdown.app.data.settings.RingStyle
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.ui.components.FocusRing
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import dev.focusdown.app.ui.components.autoFocus
import dev.focusdown.app.ui.components.selectedAll
import dev.focusdown.app.ui.components.formatDurationShort
import dev.focusdown.app.ui.components.currentLocale
import java.time.DayOfWeek
import dev.focusdown.app.domain.stats.DailyGoals
import dev.focusdown.app.domain.stats.GoalDays
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.DateRange
import dev.focusdown.app.ui.components.SessionSetupForm
import dev.focusdown.app.data.settings.TileDefaults
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import dev.focusdown.app.ui.components.ScreenTitle
import dev.focusdown.app.ui.components.SectionLabel
import dev.focusdown.app.ui.components.SettingsGroup
import dev.focusdown.app.ui.components.SettingsRow
import dev.focusdown.app.ui.components.SubPageHeader
import dev.focusdown.app.ui.components.SwitchRow
import dev.focusdown.app.ui.theme.supportsDynamicColor
import java.time.LocalDate
import kotlin.math.roundToInt
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.focusdown.app.R
import dev.focusdown.app.ui.components.spotlightTarget
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.focusdown.app.data.settings.GridLayout
import dev.focusdown.app.ui.stats.ConsistencyGrid
import dev.focusdown.app.domain.stats.StatsCalculator
import dev.focusdown.app.domain.model.SessionRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Flag
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import dev.focusdown.app.reminders.ReminderScheduler
import dev.focusdown.app.data.settings.DailyCondition
import androidx.compose.material.icons.filled.AlarmOn
import java.time.format.TextStyle
import java.time.LocalTime
import dev.focusdown.app.data.settings.ReminderKind
import dev.focusdown.app.data.settings.Reminder
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import dev.focusdown.app.ui.components.milestoneTitle
import dev.focusdown.app.domain.stats.MilestoneKind
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SettingsRemote
import dev.focusdown.app.ui.theme.withBrighterPrimary
import dev.focusdown.app.ui.theme.LocalSeedToColor

private const val REPO_URL = "https://github.com/Mujtaba0150/FaceDownOSS"

private enum class SettingsPage(val parent: SettingsPage? = null) {
    MAIN,
    TIMER(MAIN),
    GOALS(MAIN),
    POMODORO(MAIN),
    POMODORO_PRESETS(POMODORO),
    POMODORO_DEFAULTS(POMODORO),
    POMODORO_TILE(POMODORO),
    MILESTONES(MAIN),
    REMINDERS(MAIN),
    COUNTDOWN(MAIN),
    COUNTDOWN_PRESETS(COUNTDOWN),
    COUNTDOWN_DEFAULTS(COUNTDOWN),
    COUNTDOWN_TILE(COUNTDOWN),
    CATEGORIES(MAIN),
    APPEARANCE(MAIN),
    APPEARANCE_THEME(APPEARANCE),
    APPEARANCE_ACCENT(APPEARANCE),
    APPEARANCE_RING(APPEARANCE),
    APPEARANCE_GRID(APPEARANCE),
    DATA(MAIN),
    CREDITS(MAIN),
}

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    val current = settings ?: return

    // Back goes up one level: an Appearance page returns to the Appearance menu.
    BackHandler(enabled = page != SettingsPage.MAIN) { page = page.parent ?: SettingsPage.MAIN }

    val back = { page = page.parent ?: SettingsPage.MAIN }

    // Each Appearance page manages its own scrolling so its live preview can stay pinned.
    val appearanceTab = when (page) {
        SettingsPage.APPEARANCE_THEME -> AppearanceTab.THEME
        SettingsPage.APPEARANCE_ACCENT -> AppearanceTab.COLOURS
        SettingsPage.APPEARANCE_RING -> AppearanceTab.RING
        SettingsPage.APPEARANCE_GRID -> AppearanceTab.GRID
        else -> null
    }
    if (appearanceTab != null) {
        AppearancePage(current, viewModel, appearanceTab, back, modifier)
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
    ) {
        item {
            when (page) {
                SettingsPage.MAIN -> MainPage(
                    onNavigate = { page = it },
                    onReplayIntro = { viewModel.update { it.copy(onboardingCompleted = false, toursSeen = emptySet()) } },
                )
                SettingsPage.TIMER -> TimerOptionsPage(current, viewModel, back)
                SettingsPage.GOALS -> DailyGoalPage(current, viewModel, back)
                SettingsPage.POMODORO -> ModeMenuPage(
                    title = stringResource(R.string.pomodoro),
                    presetsSubtitle = stringResource(R.string.pomodoro_presets_subtitle),
                    defaultsSubtitle = stringResource(R.string.pomodoro_defaults_subtitle),
                    tileSubtitle = stringResource(R.string.pomodoro_tile_row_subtitle),
                    onOpen = { page = it },
                    pages = Triple(SettingsPage.POMODORO_PRESETS, SettingsPage.POMODORO_DEFAULTS, SettingsPage.POMODORO_TILE),
                    onBack = back,
                )
                SettingsPage.POMODORO_PRESETS -> PomodoroPresetsPage(current, viewModel, back)
                SettingsPage.POMODORO_DEFAULTS -> PomodoroDefaultsPage(current, viewModel, back)
                SettingsPage.POMODORO_TILE -> PomodoroTilePage(current, viewModel, back)
                SettingsPage.MILESTONES -> MilestonesPage(viewModel, back)
                SettingsPage.REMINDERS -> RemindersPage(current, viewModel, back)
                SettingsPage.COUNTDOWN -> ModeMenuPage(
                    title = stringResource(R.string.countdown),
                    presetsSubtitle = stringResource(R.string.countdown_presets_subtitle),
                    defaultsSubtitle = stringResource(R.string.countdown_defaults_subtitle),
                    tileSubtitle = stringResource(R.string.countdown_tile_subtitle),
                    onOpen = { page = it },
                    pages = Triple(SettingsPage.COUNTDOWN_PRESETS, SettingsPage.COUNTDOWN_DEFAULTS, SettingsPage.COUNTDOWN_TILE),
                    onBack = back,
                )
                SettingsPage.COUNTDOWN_PRESETS -> CountdownPresetsPage(viewModel, back)
                SettingsPage.COUNTDOWN_DEFAULTS -> CountdownDefaultsPage(current, viewModel, back)
                SettingsPage.COUNTDOWN_TILE -> CountdownTilePage(current, viewModel, back)
                SettingsPage.CATEGORIES -> CategoriesPage(viewModel, back)
                SettingsPage.APPEARANCE -> AppearanceMenu(
                    viewModel = viewModel,
                    onOpen = { tab ->
                        page = when (tab) {
                            AppearanceTab.THEME -> SettingsPage.APPEARANCE_THEME
                            AppearanceTab.COLOURS -> SettingsPage.APPEARANCE_ACCENT
                            AppearanceTab.RING -> SettingsPage.APPEARANCE_RING
                            AppearanceTab.GRID -> SettingsPage.APPEARANCE_GRID
                        }
                    },
                    onBack = back,
                )
                SettingsPage.APPEARANCE_THEME, SettingsPage.APPEARANCE_ACCENT,
                SettingsPage.APPEARANCE_RING, SettingsPage.APPEARANCE_GRID -> Unit // handled above
                SettingsPage.DATA -> DataPage(current, viewModel, back)
                SettingsPage.CREDITS -> CreditsPage(back)
            }
        }
    }
}

// ---- Main -------------------------------------------------------------------------------

@Composable
private fun MainPage(onNavigate: (SettingsPage) -> Unit, onReplayIntro: () -> Unit) {
    val context = LocalContext.current
    var showLanguagePicker by remember { mutableStateOf(false) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    Column {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ScreenTitle(stringResource(R.string.tab_settings)) }

        // Grouped by what they're about: starting sessions, keeping at it, the app itself, and the project.
        SectionLabel(stringResource(R.string.settings_section_timer))
        SettingsGroup {
            SettingsRow(Icons.Filled.Alarm, stringResource(R.string.timer_options), stringResource(R.string.timer_options_subtitle), onClick = { onNavigate(SettingsPage.TIMER) }, modifier = Modifier.spotlightTarget("settings.timerOptions"))
            SettingsRow(Icons.Filled.Timer, stringResource(R.string.countdown), stringResource(R.string.countdown_row_subtitle), onClick = { onNavigate(SettingsPage.COUNTDOWN) }, modifier = Modifier.spotlightTarget("settings.countdown"))
            SettingsRow(Icons.Filled.Repeat, stringResource(R.string.pomodoro), stringResource(R.string.pomodoro_settings_subtitle), onClick = { onNavigate(SettingsPage.POMODORO) }, modifier = Modifier.spotlightTarget("settings.pomodoro"))
            SettingsRow(Icons.Filled.Category, stringResource(R.string.categories), stringResource(R.string.categories_row_subtitle), onClick = { onNavigate(SettingsPage.CATEGORIES) }, modifier = Modifier.spotlightTarget("settings.categories"))
        }

        SectionLabel(stringResource(R.string.settings_section_goals))
        SettingsGroup {
            SettingsRow(Icons.Filled.Flag, stringResource(R.string.daily_goal), stringResource(R.string.daily_goal_subtitle), onClick = { onNavigate(SettingsPage.GOALS) }, modifier = Modifier.spotlightTarget("settings.goal"))
            SettingsRow(Icons.Filled.Notifications, stringResource(R.string.reminders), stringResource(R.string.reminders_subtitle), onClick = { onNavigate(SettingsPage.REMINDERS) }, modifier = Modifier.spotlightTarget("settings.reminders"))
            SettingsRow(Icons.Filled.EmojiEvents, stringResource(R.string.milestones), stringResource(R.string.milestones_subtitle), onClick = { onNavigate(SettingsPage.MILESTONES) }, modifier = Modifier.spotlightTarget("settings.milestones"))
        }

        SectionLabel(stringResource(R.string.settings_section_app))
        SettingsGroup {
            SettingsRow(Icons.Filled.Palette, stringResource(R.string.appearance), stringResource(R.string.appearance_subtitle), onClick = { onNavigate(SettingsPage.APPEARANCE) }, modifier = Modifier.spotlightTarget("settings.appearance"))
            SettingsRow(
                icon = Icons.Filled.Language,
                title = stringResource(R.string.language),
                subtitle = AppLanguages.current()?.nativeName ?: stringResource(R.string.system_default),
                onClick = { showLanguagePicker = true },
                modifier = Modifier.spotlightTarget("settings.language"),
            )
            SettingsRow(Icons.Outlined.Storage, stringResource(R.string.data), stringResource(R.string.data_subtitle), onClick = { onNavigate(SettingsPage.DATA) }, modifier = Modifier.spotlightTarget("settings.data"))
        }

        SectionLabel(stringResource(R.string.about_app))
        SettingsGroup {
            SettingsRow(Icons.Filled.Groups, stringResource(R.string.credits), stringResource(R.string.credits_subtitle), onClick = { onNavigate(SettingsPage.CREDITS) })
            SettingsRow(Icons.Filled.Replay, stringResource(R.string.replay_intro), stringResource(R.string.replay_intro_subtitle), onClick = onReplayIntro)
            SettingsRow(Icons.Filled.BugReport, stringResource(R.string.report_bug), stringResource(R.string.report_bug_subtitle), onClick = {
                context.openUrl("$REPO_URL/issues/new")
            })
            SettingsRow(Icons.Filled.Code, stringResource(R.string.source_code), stringResource(R.string.source_code_subtitle), onClick = { context.openUrl(REPO_URL) })
            SettingsRow(Icons.Filled.Info, stringResource(R.string.about), stringResource(R.string.version, version))
        }
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(onDismiss = { showLanguagePicker = false })
    }
}

/** Radio list of languages; picking one applies it straight away (the screen is recreated). */
@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val current = remember { AppLanguages.current() }
    val options: List<AppLanguage?> = listOf(null) + AppLanguages.supported

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                if (option != current) AppLanguages.apply(option)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == current, onClick = null, modifier = Modifier.padding(12.dp))
                        Text(option?.nativeName ?: stringResource(R.string.system_default), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---- Daily goal -------------------------------------------------------------------------

// ---- Reminders --------------------------------------------------------------------------

/** Each reminder: on or off and its time; the daily one also has its days and when it applies. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemindersPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val locale = currentLocale()
    val timeFormat = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    // Re-checked when coming back, e.g. from the system page that allows them.
    var notificationsOn by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    /** Asks for notifications: the permission prompt where Android has one, else the app's notification settings. */
    val allowNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
    }
    var pickingTime by remember { mutableStateOf<ReminderKind?>(null) }
    var exactOn by remember { mutableStateOf(ReminderScheduler.canBeExact(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { exactOn = ReminderScheduler.canBeExact(context) }

    Column {
        SubPageHeader(stringResource(R.string.reminders), subtitle = null, onBack = onBack)
        if (!notificationsOn && settings.reminders.values.any { it.enabled }) {
            Spacer(modifier = Modifier.height(8.dp))
            SettingsGroup {
                SettingsRow(
                    Icons.Filled.NotificationsOff,
                    stringResource(R.string.reminders_notifications_off),
                    onClick = allowNotifications,
                    trailing = { TextButton(onClick = allowNotifications) { Text(stringResource(R.string.allow)) } },
                )
            }
        }
        // Without "Alarms & reminders", Android may deliver them up to an hour late.
        if (!exactOn && settings.reminders.values.any { it.enabled }) {
            Spacer(modifier = Modifier.height(8.dp))
            val openExact = { context.startActivity(ReminderScheduler.exactPermissionIntent(context)) }
            SettingsGroup {
                SettingsRow(
                    Icons.Filled.AlarmOn,
                    stringResource(R.string.reminders_exact_title),
                    stringResource(R.string.reminders_exact_body),
                    onClick = openExact,
                    trailing = { TextButton(onClick = openExact) { Text(stringResource(R.string.allow)) } },
                )
            }
        }
        ReminderKind.entries.forEach { kind ->
            val reminder = settings.reminders[kind] ?: Reminder.default(kind)
            Spacer(modifier = Modifier.height(16.dp))
            SettingsGroup {
                SwitchRow(
                    kind.icon(),
                    stringResource(kind.title()),
                    stringResource(kind.subtitle()),
                    reminder.enabled,
                ) { on ->
                    viewModel.updateReminder(kind) { it.copy(enabled = on) }
                    if (on && !notificationsOn) allowNotifications()
                }
                if (reminder.enabled) {
                    SettingsRow(
                        Icons.Filled.Schedule,
                        stringResource(R.string.reminder_time),
                        LocalTime.of(reminder.minuteOfDay / 60, reminder.minuteOfDay % 60).format(timeFormat),
                        onClick = { pickingTime = kind },
                    )
                    if (kind == ReminderKind.DAILY) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val bit = 1 shl (day.value - 1)
                                FilterChip(
                                    selected = reminder.onDay(day),
                                    onClick = { viewModel.updateReminder(kind) { it.copy(days = it.days xor bit) } },
                                    label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                                )
                            }
                        }
                        // When it goes out on those days: part of this reminder, not one of its own.
                        Column(modifier = Modifier.padding(start = 8.dp, end = 16.dp, bottom = 8.dp)) {
                            DailyCondition.entries.forEach { condition ->
                                // Only with a goal to reach.
                                val available = condition != DailyCondition.GOAL_NOT_MET || settings.dailyGoals.isSet
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .selectable(
                                            selected = reminder.condition == condition,
                                            enabled = available,
                                            role = Role.RadioButton,
                                            onClick = { viewModel.updateReminder(kind) { it.copy(condition = condition) } },
                                        )
                                        .alpha(if (available) 1f else 0.4f)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = reminder.condition == condition, onClick = null, enabled = available)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(stringResource(condition.label()), style = MaterialTheme.typography.bodyLarge)
                                        if (!available) {
                                            Text(
                                                stringResource(R.string.reminder_goal_needs_goal),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    pickingTime?.let { kind ->
        val minute = (settings.reminders[kind] ?: Reminder.default(kind)).minuteOfDay
        ReminderTimeDialog(
            initialMinuteOfDay = minute,
            onDismiss = { pickingTime = null },
            onSet = { picked ->
                viewModel.updateReminder(kind) { it.copy(minuteOfDay = picked) }
                pickingTime = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(initialMinuteOfDay: Int, onDismiss: () -> Unit, onSet: (Int) -> Unit) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialMinuteOfDay / 60,
        initialMinute = initialMinuteOfDay % 60,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_time)) },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onSet(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.set)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun ReminderKind.title(): Int = when (this) {
    ReminderKind.DAILY -> R.string.reminder_daily
    ReminderKind.STREAK -> R.string.reminder_streak
}

private fun ReminderKind.subtitle(): Int = when (this) {
    ReminderKind.DAILY -> R.string.reminder_daily_subtitle
    ReminderKind.STREAK -> R.string.reminder_streak_subtitle
}

private fun ReminderKind.icon(): ImageVector = when (this) {
    ReminderKind.DAILY -> Icons.Filled.Alarm
    ReminderKind.STREAK -> Icons.Filled.LocalFireDepartment
}

private fun DailyCondition.label(): Int = when (this) {
    DailyCondition.ALWAYS -> R.string.reminder_condition_always
    DailyCondition.NOT_FOCUSED -> R.string.reminder_condition_not_focused
    DailyCondition.GOAL_NOT_MET -> R.string.reminder_condition_goal
}

// ---- Milestones -------------------------------------------------------------------------

/** Every milestone by kind: reached ones with their date, the rest greyed out. */
@Composable
private fun MilestonesPage(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val milestones by viewModel.milestones.collectAsState()
    val locale = currentLocale()
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    Column {
        SubPageHeader(stringResource(R.string.milestones), subtitle = null, onBack = onBack)
        milestones.groupBy { it.milestone.kind }.forEach { (kind, list) ->
            SectionLabel(stringResource(kind.sectionTitle()))
            // Each kind is one row of cards, scrolled sideways.
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { it.milestone.target }) { progress ->
                    MilestoneCard(
                        title = milestoneTitle(progress.milestone),
                        date = progress.reachedOn?.format(dateFormat),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** One milestone: greyed out until reached, then with the date it was. */
@Composable
private fun MilestoneCard(title: String, date: String?) {
    val reached = date != null
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(140.dp)
            .alpha(if (reached) 1f else 0.4f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (reached) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (reached) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            // Two lines for every title, so the cards in a row line up.
            Text(title, style = MaterialTheme.typography.titleSmall, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                date ?: stringResource(R.string.milestone_not_reached),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

private fun MilestoneKind.sectionTitle(): Int = when (this) {
    MilestoneKind.TOTAL_HOURS -> R.string.milestones_time
    MilestoneKind.DAY_STREAK -> R.string.milestones_day_streak
    MilestoneKind.SESSIONS -> R.string.milestones_sessions
    MilestoneKind.GOAL_STREAK -> R.string.milestones_goal_streak
}

/** A focus target for each day of the week; a day without one is skipped by the goal streak. */
@Composable
private fun DailyGoalPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val goals = settings.dailyGoals.minutesByWeekday
    val locale = currentLocale()
    /** Which day's goal is being edited: 0..6 (Monday first), or [ALL_DAYS]. */
    var editing by remember { mutableStateOf<Int?>(null) }
    val save = { change: (List<Int>) -> List<Int> ->
        viewModel.updateDailyGoals { DailyGoals(change(it.minutesByWeekday)) }
    }

    Column {
        SubPageHeader(stringResource(R.string.daily_goal), subtitle = null, onBack = onBack)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            stringResource(R.string.daily_goal_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        SettingsGroup {
            SettingsRow(
                icon = Icons.Filled.DateRange,
                title = stringResource(R.string.every_day),
                subtitle = goals.distinct().singleOrNull()?.let { goalLabel(it) } ?: stringResource(R.string.goal_varies),
                onClick = { editing = ALL_DAYS },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        SettingsGroup {
            DayOfWeek.entries.forEachIndexed { index, day ->
                SettingsRow(
                    icon = Icons.Filled.Today,
                    title = day.getDisplayName(java.time.format.TextStyle.FULL, locale),
                    subtitle = goalLabel(goals[index]),
                    onClick = { editing = index },
                )
            }
        }
    }

    editing?.let { index ->
        val dayName = if (index == ALL_DAYS) stringResource(R.string.every_day) else DayOfWeek.of(index + 1).getDisplayName(java.time.format.TextStyle.FULL, locale)
        GoalDialog(
            title = dayName,
            initialMinutes = if (index == ALL_DAYS) goals.distinct().singleOrNull()?.takeIf { it > 0 } else goals[index].takeIf { it > 0 },
            onSet = { minutes ->
                save { old -> if (index == ALL_DAYS) List(7) { minutes } else old.toMutableList().also { it[index] = minutes } }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

private const val ALL_DAYS = -1

@Composable
private fun goalLabel(minutes: Int): String =
    if (minutes > 0) formatDurationShort(minutes * 60L) else stringResource(R.string.no_goal)

/** Minutes for one day's goal (or every day's); "No goal" clears it. */
@Composable
private fun GoalDialog(title: String, initialMinutes: Int?, onSet: (Int) -> Unit, onDismiss: () -> Unit) {
    var field by remember { mutableStateOf(selectedAll(initialMinutes?.toString().orEmpty())) }
    val minutes = field.text.toIntOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = field,
                    onValueChange = { input -> field = input.copy(text = input.text.filter(Char::isDigit).take(4)) },
                    label = { Text(stringResource(R.string.minutes)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.autoFocus(),
                )
                Text(
                    minutes?.let { formatDurationShort(it * 60L) } ?: stringResource(R.string.enter_minutes_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { minutes?.let(onSet) }, enabled = minutes != null) { Text(stringResource(R.string.set)) }
        },
        dismissButton = {
            TextButton(onClick = { onSet(0) }) { Text(stringResource(R.string.no_goal)) }
        },
    )
}

// ---- Quick Settings tile ----------------------------------------------------------------

/** A mode's own menu: its presets, its session defaults and its Quick Settings tile. */
@Composable
private fun ModeMenuPage(
    title: String,
    presetsSubtitle: String,
    defaultsSubtitle: String,
    tileSubtitle: String,
    /** The presets, session defaults and tile pages, in that order. */
    pages: Triple<SettingsPage, SettingsPage, SettingsPage>,
    onOpen: (SettingsPage) -> Unit,
    onBack: () -> Unit,
) {
    Column {
        SubPageHeader(title, subtitle = null, onBack = onBack)
        Spacer(modifier = Modifier.height(8.dp))
        SettingsGroup {
            SettingsRow(Icons.Filled.Timer, stringResource(R.string.presets), presetsSubtitle, onClick = { onOpen(pages.first) })
            SettingsRow(Icons.Filled.Tune, stringResource(R.string.session_defaults), defaultsSubtitle, onClick = { onOpen(pages.second) })
            SettingsRow(Icons.Filled.TouchApp, stringResource(R.string.tile_settings), tileSubtitle, onClick = { onOpen(pages.third) })
        }
    }
}

/** What a tap on the Countdown Quick Settings tile starts; saved as it changes. */
@Composable
private fun CountdownTilePage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val presets by viewModel.presetMinutes.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val tile = settings.tile
    val save = { change: (TileDefaults) -> TileDefaults -> viewModel.update { it.copy(tile = change(it.tile)) } }

    Column {
        SubPageHeader(stringResource(R.string.tile_settings), subtitle = stringResource(R.string.countdown), onBack = onBack)
        SettingsHint(stringResource(R.string.tile_settings_hint))
        SessionSetupForm(
            minutes = tile.minutes,
            categoryId = tile.categoryId,
            overtime = tile.overtime,
            // Shown off without DND access, since it couldn't switch on anyway.
            dnd = tile.dnd && viewModel.hasDndAccess(),
            noPause = tile.noPause,
            presets = presets,
            categories = categories,
            hasDndAccess = viewModel::hasDndAccess,
            onOpenDndSettings = { context.startActivity(viewModel.dndAccessSettingsIntent()) },
            // An empty field isn't saved; the last amount stays until a new one is typed.
            onMinutesChange = { minutes -> minutes?.let { m -> save { it.copy(minutes = m) } } },
            onCategoryChange = { id -> save { it.copy(categoryId = id) } },
            onOvertimeChange = { on -> save { it.copy(overtime = on) } },
            onDndChange = { on -> save { it.copy(dnd = on) } },
            onNoPauseChange = { on -> save { it.copy(noPause = on) } },
        )
    }
}

/** What a tap on the Pomodoro Quick Settings tile starts; saved as it changes. */
@Composable
private fun PomodoroTilePage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val categories by viewModel.categories.collectAsState()
    val pomodoro = settings.pomodoroTile
    val save = { change: (PomodoroTileDefaults) -> PomodoroTileDefaults -> viewModel.update { it.copy(pomodoroTile = change(it.pomodoroTile)) } }

    Column {
        SubPageHeader(stringResource(R.string.tile_settings), subtitle = stringResource(R.string.pomodoro), onBack = onBack)
        SettingsHint(stringResource(R.string.pomodoro_tile_hint))
        PomodoroSetupForm(
            plan = pomodoro.plan,
            categoryId = pomodoro.categoryId,
            dnd = pomodoro.dnd && viewModel.hasDndAccess(),
            noPause = pomodoro.noPause,
            presets = settings.pomodoroPresets,
            categories = categories,
            hasDndAccess = viewModel::hasDndAccess,
            onOpenDndSettings = { context.startActivity(viewModel.dndAccessSettingsIntent()) },
            onPlanChange = { plan -> save { it.copy(plan = plan) } },
            onCategoryChange = { id -> save { it.copy(categoryId = id) } },
            onDndChange = { on -> save { it.copy(dnd = on) } },
            onNoPauseChange = { on -> save { it.copy(noPause = on) } },
        )
    }
}

@Composable
private fun SettingsHint(text: String) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}

// ---- Timer options ----------------------------------------------------------------------

@Composable
private fun TimerOptionsPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current

    val tonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data ?: return@rememberLauncherForActivityResult
        val picked = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        viewModel.update { it.copy(alarmToneUri = picked?.toString()) }
    }
    val toneTitle = remember(settings.alarmToneUri) { context.toneTitle(settings.alarmToneUri) }

    Column {
        SubPageHeader(stringResource(R.string.timer_options), subtitle = null, onBack = onBack)

        SectionLabel(stringResource(R.string.when_timer_finishes))
        SettingsGroup {
            SwitchRow(Icons.AutoMirrored.Filled.VolumeUp, stringResource(R.string.play_sound), stringResource(R.string.play_sound_subtitle), settings.playSound) { on ->
                viewModel.update { it.copy(playSound = on) }
            }
            SettingsRow(
                icon = Icons.Filled.Alarm,
                title = stringResource(R.string.alarm_tone),
                subtitle = toneTitle,
                enabled = settings.playSound,
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, context.getString(R.string.alarm_tone))
                        settings.alarmToneUri?.let { putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it)) }
                    }
                    tonePicker.launch(intent)
                },
            )
            SwitchRow(Icons.Filled.Vibration, stringResource(R.string.vibration), stringResource(R.string.vibration_subtitle), settings.vibrate) { on ->
                viewModel.update { it.copy(vibrate = on) }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SectionLabel(stringResource(R.string.when_picked_up))
        SettingsGroup {
            SwitchRow(Icons.AutoMirrored.Filled.VolumeUp, stringResource(R.string.pickup_sound), stringResource(R.string.pickup_sound_subtitle), settings.pickupSound) { on ->
                viewModel.update { it.copy(pickupSound = on) }
            }
            SwitchRow(Icons.Filled.Vibration, stringResource(R.string.pickup_vibration), stringResource(R.string.pickup_vibration_subtitle), settings.pickupVibrate) { on ->
                viewModel.update { it.copy(pickupVibrate = on) }
            }
        }
        SettingsHint(stringResource(R.string.pickup_warning_hint))

        // Showing over the lock screen needs "Display over other apps"; re-checked whenever
        // the screen comes back, e.g. from the system page that grants it.
        val context = LocalContext.current
        var canOverlay by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(context)) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canOverlay = android.provider.Settings.canDrawOverlays(context) }
        Spacer(modifier = Modifier.height(16.dp))
        SectionLabel(stringResource(R.string.lock_screen_section))
        SettingsGroup {
            SwitchRow(
                Icons.Filled.ScreenLockPortrait,
                stringResource(R.string.lock_screen_view),
                stringResource(
                    if (settings.lockScreenEnabled && !canOverlay) R.string.lock_screen_view_needs_permission else R.string.lock_screen_view_subtitle,
                ),
                settings.lockScreenEnabled && canOverlay,
            ) { on ->
                if (on && !canOverlay) {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                    )
                }
                viewModel.update { it.copy(lockScreenEnabled = on) }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SectionLabel(stringResource(R.string.automation))
        SettingsGroup {
            SwitchRow(
                Icons.Filled.SettingsRemote,
                stringResource(R.string.automation_start),
                stringResource(R.string.automation_start_subtitle),
                settings.automationEnabled,
            ) { on -> viewModel.update { it.copy(automationEnabled = on) } }
        }
    }
}

private fun Context.toneTitle(uri: String?): String {
    if (uri == null) return getString(R.string.default_notification_sound)
    return runCatching { RingtoneManager.getRingtone(this, Uri.parse(uri))?.getTitle(this) }.getOrNull()
        ?: getString(R.string.custom_tone)
}

// ---- Appearance -------------------------------------------------------------------------

private enum class AppearanceTab(@StringRes val label: Int, @StringRes val subtitle: Int, val icon: ImageVector) {
    THEME(R.string.tab_theme, R.string.appearance_theme_subtitle, Icons.Filled.DarkMode),
    COLOURS(R.string.tab_accent, R.string.appearance_accent_subtitle, Icons.Filled.Palette),
    RING(R.string.tab_ring, R.string.appearance_ring_subtitle, Icons.Filled.AllInclusive),
    GRID(R.string.tab_grid, R.string.appearance_grid_subtitle, Icons.Filled.GridView),
}

/** Settings → Appearance: one row per part of the look, and a reset for all of it. */
@Composable
private fun AppearanceMenu(viewModel: SettingsViewModel, onOpen: (AppearanceTab) -> Unit, onBack: () -> Unit) {
    var confirmReset by remember { mutableStateOf(false) }
    Column {
        SubPageHeader(stringResource(R.string.appearance), subtitle = null, onBack = onBack)
        SettingsGroup {
            AppearanceTab.entries.forEach { tab ->
                SettingsRow(tab.icon, stringResource(tab.label), stringResource(tab.subtitle), onClick = { onOpen(tab) })
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        val showGoalBar = viewModel.settings.collectAsState().value?.showGoalBar ?: true
        SettingsGroup {
            SwitchRow(
                Icons.Filled.Flag,
                stringResource(R.string.show_goal_bar),
                stringResource(R.string.show_goal_bar_subtitle),
                showGoalBar,
            ) { on -> viewModel.update { it.copy(showGoalBar = on) } }
        }
        Spacer(modifier = Modifier.height(16.dp))
        SettingsGroup {
            SettingsRow(
                Icons.Filled.Restore,
                stringResource(R.string.reset_appearance),
                onClick = { confirmReset = true },
            )
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_appearance_title)) },
            text = { Text(stringResource(R.string.reset_appearance_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    viewModel.resetAppearance()
                }) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * Appearance is built around a pinned live preview: the header, preview and tab switcher
 * never scroll, only the controls of the selected tab do — so every change is visible the
 * moment it's made, without scrolling back up.
 */
@Composable
private fun AppearancePage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    tab: AppearanceTab,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Sliders reshape this draft live while dragging (only saved on release), and the preview
    // draws from it — so the ring visibly changes under your finger.
    var ringDraft by remember(settings.ring) { mutableStateOf(settings.ring) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(tab.label),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                )
                Text(stringResource(R.string.appearance), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (tab == AppearanceTab.GRID) {
            GridPreview(settings.gridLayout)
        } else {
            CompositionLocalProvider(LocalRingSettings provides ringDraft) { AppearancePreview() }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            when (tab) {
                AppearanceTab.THEME -> ThemeTab(settings, viewModel)
                AppearanceTab.COLOURS -> ColoursTab(settings, viewModel)
                AppearanceTab.RING -> RingTab(ringDraft, viewModel, onDraft = { change -> ringDraft = change(ringDraft) })
                AppearanceTab.GRID -> GridTab(settings, viewModel)
            }
        }
    }
}

/** The consistency grid in the chosen layout, filled with a year of made-up sessions. */
@Composable
private fun GridPreview(layout: GridLayout) {
    val firstDay = LocalFirstDayOfWeek.current
    val sample = remember(firstDay) {
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now()
        val random = java.util.Random(7)
        val sample = (0 until 364).mapNotNull { back ->
            val day = today.minusDays(back.toLong())
            // Busier weekdays, the odd quiet day, and a habit that grows towards today.
            val chance = (if (day.dayOfWeek.value >= 6) 0.55 else 0.85) - back / 1200.0
            if (random.nextDouble() > chance) return@mapNotNull null
            SessionRecord(
                id = back.toLong(),
                startedAtEpochMillis = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
                focusedSeconds = (20 + random.nextInt(200)) * 60L,
                pickupCount = 0,
                category = null,
                notes = null,
            )
        }
        // A 2 hour goal every day, so the goal dots show (and follow their switch).
        val goals = GoalDays((0L until 364L).associate { today.minusDays(it) to 2 * 3600L })
        sample to StatsCalculator.calculate(sample, today, zone, goals, firstDay).heatmapWeeks
    }
    val (sessions, weeks) = sample
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(stringResource(R.string.consistency_grid), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            ConsistencyGrid(weeks, sessions, layout)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GridTab(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionLabel(stringResource(R.string.grid_layout))
    SettingsGroup {
        listOf(
            Triple(GridLayout.RECENT, R.string.grid_recent, R.string.grid_recent_body),
            Triple(GridLayout.MONTHS, R.string.grid_months, R.string.grid_months_body),
            Triple(GridLayout.HALF_YEAR, R.string.grid_half_year, R.string.grid_half_year_body),
            Triple(GridLayout.YEAR_IN_PIXELS, R.string.grid_year_in_pixels, R.string.grid_year_in_pixels_body),
            Triple(GridLayout.YEAR_STRIP, R.string.grid_year_strip, R.string.grid_year_strip_body),
        ).forEach { (layout, title, body) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.update { it.copy(gridLayout = layout) } }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = settings.gridLayout == layout, onClick = null)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    SectionLabel(stringResource(R.string.first_day_of_week))
    SettingsGroup {
        val locale = currentLocale()
        fun dayName(day: DayOfWeek) = day.getDisplayName(java.time.format.TextStyle.FULL, locale)
        WeekStart.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.update { it.copy(weekStart = option) } }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = settings.weekStart == option, onClick = null)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    if (option == WeekStart.LANGUAGE) {
                        Text(stringResource(R.string.week_start_language), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.week_start_language_body, dayName(option.firstDay(locale))),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(dayName(option.firstDay(locale)), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    SectionLabel(stringResource(R.string.daily_goal))
    SettingsGroup {
        SwitchRow(
            Icons.Filled.Flag,
            stringResource(R.string.show_goal_dots),
            stringResource(R.string.show_goal_dots_subtitle),
            settings.showGoalDots,
        ) { on -> viewModel.update { it.copy(showGoalDots = on) } }
    }

    // Marking month starts suits the layouts whose columns are weeks; the month calendars and
    // year in pixels already show where each month begins.
    if (settings.gridLayout in setOf(GridLayout.HALF_YEAR, GridLayout.YEAR_STRIP, GridLayout.RECENT)) {
        Spacer(modifier = Modifier.height(16.dp))
        SectionLabel(stringResource(R.string.month_starts))
        SettingsGroup {
            SwitchRow(
                Icons.Filled.Flag,
                stringResource(R.string.mark_month_starts),
                stringResource(R.string.mark_month_starts_subtitle),
                settings.markMonthStarts,
            ) { on -> viewModel.update { it.copy(markMonthStarts = on) } }
        }
        if (settings.markMonthStarts) {
            Spacer(modifier = Modifier.height(16.dp))
            val themeColour = MaterialTheme.colorScheme.tertiary
            // Swatches show each colour as it will actually look: through your palette style.
            val seedToColor = LocalSeedToColor.current
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 4,
            ) {
                // The first swatch follows the theme; the rest are fixed colours.
                ColorSwatch(themeColour, selected = settings.monthStartColor == null, enabled = true) {
                    viewModel.update { it.copy(monthStartColor = null) }
                }
                AppSettings.PRESET_SEED_COLORS.drop(1).forEach { argb ->
                    ColorSwatch(seedToColor(argb), selected = settings.monthStartColor == argb, enabled = true) {
                        viewModel.update { it.copy(monthStartColor = argb) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.month_start_colour_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(R.string.custom_hue), style = MaterialTheme.typography.titleSmall)
            HueSlider(
                seedColor = settings.monthStartColor ?: themeColour.toArgb(),
                enabled = true,
                onHuePicked = { argb -> viewModel.update { it.copy(monthStartColor = argb) } },
            )
        }
    }
}

/** A miniature of the real app — ring, button, chip, switch and palette — drawn with the live theme. */
@Composable
private fun AppearancePreview() {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.background,
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            // Thickness and wave height are in dp, so at this size they'd look about twice as heavy
            // as on the 270dp timer ring: scale them down to keep the same proportions.
            val ring = LocalRingSettings.current
            val scale = 128f / 270f
            FocusRing(
                progress = 0.62f,
                animate = true,
                ring = ring.copy(thickness = ring.thickness * scale, waveAmplitude = ring.waveAmplitude * scale),
                modifier = Modifier.size(128.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("25", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                    Text(pluralStringResource(R.plurals.minutes_unit, 25), style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(stringResource(R.string.start), style = MaterialTheme.typography.labelLarge) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                        Text(stringResource(R.string.category_focus), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = true, onCheckedChange = null)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.surfaceContainerHighest).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, scheme.outlineVariant, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

// -- Theme tab

@Composable
private fun ThemeTab(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionLabel(stringResource(R.string.mode))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeMode.entries.forEach { mode ->
            ThemeModeTile(
                mode = mode,
                pureBlack = settings.pureBlack,
                selected = settings.themeMode == mode,
                modifier = Modifier.weight(1f),
            ) { viewModel.update { it.copy(themeMode = mode) } }
        }
    }

    SectionLabel(stringResource(R.string.dark_mode))
    SettingsGroup {
        SwitchRow(Icons.Filled.DarkMode, stringResource(R.string.pure_black), stringResource(R.string.pure_black_subtitle), settings.pureBlack) { on ->
            viewModel.update { it.copy(pureBlack = on) }
        }
    }
}

/** A tiny drawing of the theme: light, dark, or split for "follow the system". */
@Composable
private fun ThemeModeTile(
    mode: ThemeMode,
    pureBlack: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val light = Color(0xFFF4F4F4)
    val dark = if (pureBlack) Color.Black else Color(0xFF1E1E1E)
    val accent = MaterialTheme.colorScheme.primary
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onClick),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                when (mode) {
                    ThemeMode.SYSTEM -> {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(light))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(dark))
                    }
                    ThemeMode.LIGHT -> Box(modifier = Modifier.fillMaxSize().background(light))
                    ThemeMode.DARK -> Box(modifier = Modifier.fillMaxSize().background(dark))
                }
            }
            // A little "button" in the accent colour so the tile reads as an app screen.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(width = 44.dp, height = 10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.swatch_selected), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            stringResource(mode.labelRes()),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        )
    }
}

// -- Colours tab

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColoursTab(settings: AppSettings, viewModel: SettingsViewModel) {
    val customColorActive = !settings.useDynamicColor || !supportsDynamicColor

    SectionLabel(stringResource(R.string.source))
    SettingsGroup {
        SwitchRow(
            icon = Icons.Filled.Wallpaper,
            title = stringResource(R.string.material_you),
            subtitle = if (supportsDynamicColor) stringResource(R.string.material_you_subtitle) else stringResource(R.string.material_you_unsupported),
            checked = settings.useDynamicColor && supportsDynamicColor,
            enabled = supportsDynamicColor,
        ) { on -> viewModel.update { it.copy(useDynamicColor = on) } }
    }
    if (!customColorActive) {
        Text(
            stringResource(R.string.pick_accent_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
    }

    SectionLabel(stringResource(R.string.accent))
    SettingsGroup {
        Column(
            modifier = Modifier
                .padding(16.dp)
                // Dimmed (but still usable) while Material You is in charge of colours.
                .alpha(if (customColorActive) 1f else 0.55f),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 4,
            ) {
                AppSettings.PRESET_SEED_COLORS.forEach { argb ->
                    ColorSwatch(
                        color = Color(argb),
                        selected = customColorActive && settings.seedColor == argb,
                        enabled = true,
                    ) { viewModel.update { it.copy(seedColor = argb, useDynamicColor = false) } }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(R.string.custom_hue), style = MaterialTheme.typography.titleSmall)
            HueSlider(
                seedColor = settings.seedColor,
                enabled = true,
                onHuePicked = { argb -> viewModel.update { it.copy(seedColor = argb, useDynamicColor = false) } },
            )
        }
    }

    SectionLabel(stringResource(R.string.palette_style))
    PaletteStyleGrid(settings, customColorActive) { style ->
        viewModel.update { it.copy(paletteStyle = style, useDynamicColor = false) }
    }
}

/** Each palette style shows the three key colours it would produce from the current accent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteStyleGrid(
    settings: AppSettings,
    customColorActive: Boolean,
    onPick: (PaletteStyleOption) -> Unit,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val previews = remember(settings.seedColor, dark) {
        PaletteStyleOption.entries.associateWith { style ->
            val scheme = com.materialkolor.dynamicColorScheme(
                seedColor = Color(settings.seedColor),
                isDark = dark,
                isAmoled = false,
                style = style.toKolorStyle(),
            ).let { if (dark) it else it.withBrighterPrimary() } // the accent as the light theme makes it
            listOf(scheme.primary, scheme.secondary, scheme.tertiary)
        }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 3,
    ) {
        PaletteStyleOption.entries.forEach { style ->
            val selected = customColorActive && settings.paletteStyle == style
            Surface(
                onClick = { onPick(style) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                        previews.getValue(style).forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(stringResource(style.labelRes()), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

private fun PaletteStyleOption.toKolorStyle(): com.materialkolor.PaletteStyle =
    com.materialkolor.PaletteStyle.valueOf(name)

// -- Ring tab

@Composable
private fun RingTab(
    ring: RingSettings,
    viewModel: SettingsViewModel,
    onDraft: ((RingSettings) -> RingSettings) -> Unit,
) {

    SectionLabel(stringResource(R.string.style))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RingStyle.entries.forEach { style ->
            val selected = ring.style == style
            Surface(
                onClick = { viewModel.updateRing { it.copy(style = style) } },
                shape = RoundedCornerShape(20.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    FocusRing(
                        progress = 0.7f,
                        // Same settings, just this style, with thickness capped so it reads at this size.
                        ring = ring.copy(style = style, thickness = ring.thickness.coerceAtMost(7f), waveAmplitude = ring.waveAmplitude.coerceAtMost(3f)),
                        modifier = Modifier.size(64.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(style.labelRes()), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    SectionLabel(stringResource(R.string.shape))
    SettingsGroup {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            LabeledSlider(
                label = stringResource(R.string.thickness),
                value = ring.thickness,
                range = 3f..20f,
                valueLabel = { stringResource(R.string.value_dp, it.roundToInt()) },
                onLiveChange = { v -> onDraft { it.copy(thickness = v) } },
            ) { v -> viewModel.updateRing { it.copy(thickness = v) } }
            if (ring.style == RingStyle.WAVY) {
                LabeledSlider(
                    label = stringResource(R.string.wave_height),
                    value = ring.waveAmplitude,
                    range = 1f..8f,
                    valueLabel = { stringResource(R.string.value_dp, it.roundToInt()) },
                    onLiveChange = { v -> onDraft { it.copy(waveAmplitude = v) } },
                ) { v -> viewModel.updateRing { it.copy(waveAmplitude = v) } }
                LabeledSlider(
                    label = stringResource(R.string.waves),
                    value = ring.waveCount.toFloat(),
                    range = 6f..30f,
                    valueLabel = { "${it.roundToInt()}" },
                    steps = 23,
                    onLiveChange = { v -> onDraft { it.copy(waveCount = v.roundToInt()) } },
                ) { v -> viewModel.updateRing { it.copy(waveCount = v.roundToInt()) } }
            }
        }
    }

    SectionLabel(stringResource(R.string.details))
    SettingsGroup {
        SwitchRow(Icons.Filled.AllInclusive, stringResource(R.string.show_track), stringResource(R.string.show_track_subtitle), ring.showTrack) { on ->
            viewModel.updateRing { it.copy(showTrack = on) }
        }
        // Wavy rings can drift; solid and dashed rings can fade instead.
        if (ring.style == RingStyle.WAVY) {
            SwitchRow(Icons.Filled.AutoAwesome, stringResource(R.string.animate_wave), stringResource(R.string.animate_wave_subtitle), ring.animate) { on ->
                viewModel.updateRing { it.copy(animate = on) }
            }
        } else {
            SwitchRow(Icons.Filled.Gradient, stringResource(R.string.fade), stringResource(R.string.fade_subtitle), ring.fade) { on ->
                onDraft { it.copy(fade = on) }
                viewModel.updateRing { it.copy(fade = on) }
            }
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Dark on light swatches, light on dark ones, so it shows on every colour.
        val checkColor = if (color.luminance() > 0.4f) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.9f)
        if (selected) Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.swatch_selected), tint = checkColor)
    }
}

@Composable
private fun HueSlider(seedColor: Int, enabled: Boolean, onHuePicked: (Int) -> Unit) {
    val initialHue = remember(seedColor) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seedColor, hsv)
        hsv[0]
    }
    var hue by remember(seedColor) { mutableFloatStateOf(initialHue) }
    val rainbow = remember { Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 0.6f, 0.9f) }) }

    Column {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(rainbow),
        )
        Slider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = { onHuePicked(Color.hsv(hue, 0.6f, 0.85f).toArgb()) },
            valueRange = 0f..359f,
            enabled = enabled,
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: @Composable (Float) -> String,
    steps: Int = 0,
    onLiveChange: (Float) -> Unit = {},
    onChange: (Float) -> Unit,
) {
    // Local state while dragging (reported live for previews); persisted only on release so
    // DataStore isn't written 60 times a second.
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueLabel(local), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = local,
            onValueChange = {
                local = it
                onLiveChange(it)
            },
            onValueChangeFinished = { onChange(local) },
            valueRange = range,
            steps = steps,
        )
    }
}

// ---- Data -------------------------------------------------------------------------------

@Composable
private fun DataPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now().toString() }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportJson)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importJson)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(viewModel::setAutoBackupFolder)
    }
    val folderName = remember(settings.autoBackupFolderUri) {
        settings.autoBackupFolderUri?.let { DocumentFile.fromTreeUri(context, Uri.parse(it))?.name ?: context.getString(R.string.selected_folder) }
    }

    Column {
        SubPageHeader(stringResource(R.string.data_management), subtitle = null, onBack = onBack)

        SectionLabel(stringResource(R.string.export_data))
        SettingsGroup {
            SettingsRow(Icons.Filled.TableChart, stringResource(R.string.export_csv), stringResource(R.string.export_csv_subtitle), onClick = {
                csvLauncher.launch("facedown-oss-sessions-$today.csv")
            })
            SettingsRow(Icons.Filled.Save, stringResource(R.string.create_backup), stringResource(R.string.create_backup_subtitle), onClick = {
                jsonLauncher.launch("facedown-oss-backup-$today.json")
            })
        }

        SectionLabel(stringResource(R.string.restore_data))
        SettingsGroup {
            SettingsRow(Icons.Filled.Download, stringResource(R.string.import_backup), stringResource(R.string.import_backup_subtitle), onClick = {
                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
            })
        }

        SectionLabel(stringResource(R.string.online_backup))
        SettingsGroup {
            SettingsRow(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(R.string.auto_backup_folder),
                subtitle = folderName?.let { stringResource(R.string.auto_backup_on, it) }
                    ?: stringResource(R.string.auto_backup_off),
                onClick = { folderLauncher.launch(null) },
            )
            if (settings.autoBackupFolderUri != null) {
                SettingsRow(Icons.Filled.CloudUpload, stringResource(R.string.back_up_now), null, onClick = viewModel::backupNow)
                SettingsRow(Icons.Filled.Person, stringResource(R.string.turn_off_auto_backup), null, onClick = { viewModel.setAutoBackupFolder(null) })
            }
            SettingsRow(
                icon = Icons.Filled.Cloud,
                title = stringResource(R.string.google_backup),
                subtitle = stringResource(R.string.google_backup_subtitle),
            )
        }

        SectionLabel(stringResource(R.string.delete_data))
        SettingsGroup {
            SettingsRow(Icons.Filled.DeleteForever, stringResource(R.string.clear_history), stringResource(R.string.clear_history_subtitle), onClick = { confirmClear = true })
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_history_title)) },
            text = { Text(stringResource(R.string.clear_history_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearHistory()
                }) { Text(stringResource(R.string.delete_everything), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ---- Credits ----------------------------------------------------------------------------

private data class LibraryCredit(val name: String, val license: String, val url: String)

private val libraries = listOf(
    LibraryCredit("Kotlin & kotlinx.coroutines", "Apache 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    LibraryCredit("Jetpack Compose & Material 3", "Apache 2.0", "https://developer.android.com/jetpack/compose"),
    LibraryCredit("AndroidX Room", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/room"),
    LibraryCredit("AndroidX DataStore", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/datastore"),
    LibraryCredit("AndroidX Lifecycle & Activity", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/lifecycle"),
    LibraryCredit("MaterialKolor", "MIT", "https://github.com/jordond/MaterialKolor"),
)

@Composable
private fun CreditsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    Column {
        SubPageHeader(stringResource(R.string.credits), subtitle = null, onBack = onBack)

        SectionLabel(stringResource(R.string.maintainer))
        SettingsGroup {
            SettingsRow(Icons.Filled.Person, "Mujtaba Ali", stringResource(R.string.maintainer_handle), onClick = {
                context.openUrl("https://github.com/Mujtaba0150")
            })
        }

        SectionLabel(stringResource(R.string.contributors))
        SettingsGroup {
            SettingsRow(Icons.Filled.Groups, stringResource(R.string.everyone_contributed), stringResource(R.string.see_full_list), onClick = {
                context.openUrl("$REPO_URL/graphs/contributors")
            })
            SettingsRow(Icons.Filled.Code, stringResource(R.string.want_to_help), stringResource(R.string.want_to_help_subtitle), onClick = { context.openUrl(REPO_URL) })
        }

        SectionLabel(stringResource(R.string.inspiration))
        SettingsGroup {
            SettingsRow(
                Icons.Filled.Timer,
                stringResource(R.string.facedown),
                stringResource(R.string.inspiration_body),
            )
            SettingsRow(
                Icons.Filled.Palette,
                stringResource(R.string.tomato),
                stringResource(R.string.inspiration_tomato_body),
                onClick = { context.openUrl("https://github.com/nsh07/Tomato") },
            )
        }

        SectionLabel(stringResource(R.string.open_source_libraries))
        SettingsGroup {
            libraries.forEach { lib ->
                SettingsRow(Icons.Filled.Code, lib.name, lib.license, onClick = { context.openUrl(lib.url) })
            }
        }
    }
}

private fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}


@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_mode_system
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.DARK -> R.string.theme_mode_dark
}

@StringRes
private fun RingStyle.labelRes(): Int = when (this) {
    RingStyle.WAVY -> R.string.ring_style_wavy
    RingStyle.SOLID -> R.string.ring_style_solid
    RingStyle.DASHED -> R.string.ring_style_dashed
}

@StringRes
private fun PaletteStyleOption.labelRes(): Int = when (this) {
    PaletteStyleOption.TonalSpot -> R.string.palette_tonal
    PaletteStyleOption.Vibrant -> R.string.palette_vibrant
    PaletteStyleOption.Expressive -> R.string.palette_expressive
    PaletteStyleOption.Rainbow -> R.string.palette_rainbow
    PaletteStyleOption.FruitSalad -> R.string.palette_fruit_salad
    PaletteStyleOption.Fidelity -> R.string.palette_fidelity
    PaletteStyleOption.Content -> R.string.palette_content
    PaletteStyleOption.Neutral -> R.string.palette_neutral
    PaletteStyleOption.Monochrome -> R.string.palette_monochrome
}
