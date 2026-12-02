package dev.focusdown.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import dev.focusdown.app.domain.engine.PomodoroPlan
import dev.focusdown.app.domain.stats.DailyGoals
import dev.focusdown.app.widget.WidgetUpdates

// DataStore must be a single instance per file per process — the top-level delegate guarantees that.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Persists [AppSettings]. Every screen and the foreground service read the same [settings] flow. */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dataStore = appContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        var widgetsChanged = false
        dataStore.edit { prefs ->
            val old = prefs.toSettings()
            val updated = transform(old)
            prefs.write(updated)
            widgetsChanged = old.widgetLook() != updated.widgetLook()
        }
        // The widgets use the app's colours and ring style.
        if (widgetsChanged) WidgetUpdates.refreshAll(appContext)
    }

    /** The settings the home-screen widgets are drawn with (goals: the Today widget and grid). */
    private fun AppSettings.widgetLook() =
        listOf(themeMode, pureBlack, useDynamicColor, seedColor, paletteStyle, ring, gridLayout, markMonthStarts, monthStartColor, showGoalDots, dailyGoals)

    suspend fun updateRing(transform: (RingSettings) -> RingSettings) =
        update { it.copy(ring = transform(it.ring)) }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        val ringDefaults = RingSettings()
        return AppSettings(
            playSound = this[Keys.PLAY_SOUND] ?: defaults.playSound,
            vibrate = this[Keys.VIBRATE] ?: defaults.vibrate,
            pickupSound = this[Keys.PICKUP_SOUND] ?: defaults.pickupSound,
            pickupVibrate = this[Keys.PICKUP_VIBRATE] ?: defaults.pickupVibrate,
            alarmToneUri = this[Keys.ALARM_TONE],
            dndEnabled = this[Keys.DND] ?: defaults.dndEnabled,
            overtimeEnabled = this[Keys.OVERTIME] ?: defaults.overtimeEnabled,
            noPauseEnabled = this[Keys.NO_PAUSE] ?: defaults.noPauseEnabled,
            lockScreenEnabled = this[Keys.LOCK_SCREEN] ?: defaults.lockScreenEnabled,
            automationEnabled = this[Keys.AUTOMATION] ?: defaults.automationEnabled,
            pomodoroDndEnabled = this[Keys.POMODORO_DND] ?: defaults.pomodoroDndEnabled,
            pomodoroNoPauseEnabled = this[Keys.POMODORO_NO_PAUSE] ?: defaults.pomodoroNoPauseEnabled,
            pomodoroMode = this[Keys.POMODORO_MODE] ?: defaults.pomodoroMode,
            pomodoroPresets = this[Keys.POMODORO_PRESETS]?.let(::decodePlans)?.takeIf { it.isNotEmpty() } ?: defaults.pomodoroPresets,
            pomodoro = PomodoroPlan(
                focusMinutes = (this[Keys.POMODORO_FOCUS] ?: defaults.pomodoro.focusMinutes).coerceIn(1, 999),
                shortBreakMinutes = (this[Keys.POMODORO_SHORT] ?: defaults.pomodoro.shortBreakMinutes).coerceIn(1, 999),
                longBreakMinutes = (this[Keys.POMODORO_LONG] ?: defaults.pomodoro.longBreakMinutes).coerceIn(1, 999),
                longBreakEvery = (this[Keys.POMODORO_LONG_EVERY] ?: defaults.pomodoro.longBreakEvery).coerceIn(1, PomodoroPlan.MAX_ROUNDS),
                rounds = (this[Keys.POMODORO_ROUNDS] ?: defaults.pomodoro.rounds).coerceIn(1, PomodoroPlan.MAX_ROUNDS),
            ),
            reminders = ReminderKind.entries.associateWith { kind ->
                val default = Reminder.default(kind)
                Reminder(
                    enabled = this[Keys.reminderEnabled(kind)] ?: default.enabled,
                    minuteOfDay = (this[Keys.reminderMinute(kind)] ?: default.minuteOfDay).coerceIn(0, 24 * 60 - 1),
                    days = (this[Keys.reminderDays(kind)] ?: default.days) and Reminder.ALL_DAYS,
                    condition = enumOrDefault(this[Keys.reminderCondition(kind)], default.condition),
                )
            },
            dailyGoals = this[Keys.DAILY_GOALS]
                ?.split(',')
                ?.mapNotNull { it.toIntOrNull()?.coerceAtLeast(0) }
                ?.takeIf { it.size == 7 }
                ?.let(::DailyGoals)
                ?: defaults.dailyGoals,
            tile = TileDefaults(
                minutes = this[Keys.TILE_MINUTES] ?: defaults.tile.minutes,
                categoryId = this[Keys.TILE_CATEGORY] ?: defaults.tile.categoryId,
                overtime = this[Keys.TILE_OVERTIME] ?: defaults.tile.overtime,
                dnd = this[Keys.TILE_DND] ?: defaults.tile.dnd,
                noPause = this[Keys.TILE_NO_PAUSE] ?: defaults.tile.noPause,
            ),
            pomodoroTile = PomodoroTileDefaults(
                plan = PomodoroPlan(
                    focusMinutes = this[Keys.POMODORO_TILE_FOCUS] ?: defaults.pomodoroTile.plan.focusMinutes,
                    shortBreakMinutes = this[Keys.POMODORO_TILE_SHORT_BREAK] ?: defaults.pomodoroTile.plan.shortBreakMinutes,
                    longBreakMinutes = this[Keys.POMODORO_TILE_LONG_BREAK] ?: defaults.pomodoroTile.plan.longBreakMinutes,
                    longBreakEvery = this[Keys.POMODORO_TILE_LONG_EVERY] ?: defaults.pomodoroTile.plan.longBreakEvery,
                    rounds = this[Keys.POMODORO_TILE_ROUNDS] ?: defaults.pomodoroTile.plan.rounds,
                ),
                categoryId = this[Keys.POMODORO_TILE_CATEGORY] ?: defaults.pomodoroTile.categoryId,
                dnd = this[Keys.POMODORO_TILE_DND] ?: defaults.pomodoroTile.dnd,
                noPause = this[Keys.POMODORO_TILE_NO_PAUSE] ?: defaults.pomodoroTile.noPause,
            ),
            themeMode = enumOrDefault(this[Keys.THEME_MODE], defaults.themeMode),
            gridLayout = enumOrDefault(this[Keys.GRID_LAYOUT], defaults.gridLayout),
            weekStart = enumOrDefault(this[Keys.WEEK_START], defaults.weekStart),
            markMonthStarts = this[Keys.MARK_MONTH_STARTS] ?: defaults.markMonthStarts,
            showGoalBar = this[Keys.SHOW_GOAL_BAR] ?: defaults.showGoalBar,
            showGoalDots = this[Keys.SHOW_GOAL_DOTS] ?: defaults.showGoalDots,
            monthStartColor = this[Keys.MONTH_START_COLOR],
            pureBlack = this[Keys.PURE_BLACK] ?: defaults.pureBlack,
            useDynamicColor = this[Keys.DYNAMIC_COLOR] ?: defaults.useDynamicColor,
            seedColor = this[Keys.SEED_COLOR] ?: defaults.seedColor,
            paletteStyle = enumOrDefault(this[Keys.PALETTE_STYLE], defaults.paletteStyle),
            ring = RingSettings(
                style = enumOrDefault(this[Keys.RING_STYLE], ringDefaults.style),
                thickness = this[Keys.RING_THICKNESS] ?: ringDefaults.thickness,
                waveAmplitude = this[Keys.RING_WAVE_AMPLITUDE] ?: ringDefaults.waveAmplitude,
                waveCount = this[Keys.RING_WAVE_COUNT] ?: ringDefaults.waveCount,
                showTrack = this[Keys.RING_SHOW_TRACK] ?: ringDefaults.showTrack,
                animate = this[Keys.RING_ANIMATE] ?: ringDefaults.animate,
                fade = this[Keys.RING_FADE] ?: ringDefaults.fade,
            ),
            autoBackupFolderUri = this[Keys.AUTO_BACKUP_FOLDER],
            onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: defaults.onboardingCompleted,
            toursSeen = this[Keys.TOURS_SEEN] ?: defaults.toursSeen,
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.write(s: AppSettings) {
        this[Keys.PLAY_SOUND] = s.playSound
        this[Keys.VIBRATE] = s.vibrate
        this[Keys.PICKUP_SOUND] = s.pickupSound
        this[Keys.PICKUP_VIBRATE] = s.pickupVibrate
        setOrRemove(Keys.ALARM_TONE, s.alarmToneUri)
        this[Keys.DND] = s.dndEnabled
        this[Keys.OVERTIME] = s.overtimeEnabled
        this[Keys.NO_PAUSE] = s.noPauseEnabled
        this[Keys.LOCK_SCREEN] = s.lockScreenEnabled
        this[Keys.AUTOMATION] = s.automationEnabled
        this[Keys.POMODORO_DND] = s.pomodoroDndEnabled
        this[Keys.POMODORO_NO_PAUSE] = s.pomodoroNoPauseEnabled
        this[Keys.POMODORO_MODE] = s.pomodoroMode
        this[Keys.POMODORO_FOCUS] = s.pomodoro.focusMinutes
        this[Keys.POMODORO_SHORT] = s.pomodoro.shortBreakMinutes
        this[Keys.POMODORO_LONG] = s.pomodoro.longBreakMinutes
        this[Keys.POMODORO_LONG_EVERY] = s.pomodoro.longBreakEvery
        this[Keys.POMODORO_ROUNDS] = s.pomodoro.rounds
        this[Keys.POMODORO_PRESETS] = encodePlans(s.pomodoroPresets)
        s.reminders.forEach { (kind, reminder) ->
            this[Keys.reminderEnabled(kind)] = reminder.enabled
            this[Keys.reminderMinute(kind)] = reminder.minuteOfDay
            this[Keys.reminderDays(kind)] = reminder.days
            this[Keys.reminderCondition(kind)] = reminder.condition.name
        }
        this[Keys.DAILY_GOALS] = s.dailyGoals.minutesByWeekday.joinToString(",")
        this[Keys.TILE_MINUTES] = s.tile.minutes
        this[Keys.TILE_CATEGORY] = s.tile.categoryId
        this[Keys.TILE_OVERTIME] = s.tile.overtime
        this[Keys.TILE_DND] = s.tile.dnd
        this[Keys.TILE_NO_PAUSE] = s.tile.noPause
        this[Keys.POMODORO_TILE_FOCUS] = s.pomodoroTile.plan.focusMinutes
        this[Keys.POMODORO_TILE_SHORT_BREAK] = s.pomodoroTile.plan.shortBreakMinutes
        this[Keys.POMODORO_TILE_LONG_BREAK] = s.pomodoroTile.plan.longBreakMinutes
        this[Keys.POMODORO_TILE_LONG_EVERY] = s.pomodoroTile.plan.longBreakEvery
        this[Keys.POMODORO_TILE_ROUNDS] = s.pomodoroTile.plan.rounds
        this[Keys.POMODORO_TILE_CATEGORY] = s.pomodoroTile.categoryId
        this[Keys.POMODORO_TILE_DND] = s.pomodoroTile.dnd
        this[Keys.POMODORO_TILE_NO_PAUSE] = s.pomodoroTile.noPause
        this[Keys.THEME_MODE] = s.themeMode.name
        this[Keys.GRID_LAYOUT] = s.gridLayout.name
        this[Keys.WEEK_START] = s.weekStart.name
        this[Keys.MARK_MONTH_STARTS] = s.markMonthStarts
        this[Keys.SHOW_GOAL_BAR] = s.showGoalBar
        this[Keys.SHOW_GOAL_DOTS] = s.showGoalDots
        s.monthStartColor?.let { this[Keys.MONTH_START_COLOR] = it } ?: remove(Keys.MONTH_START_COLOR)
        this[Keys.PURE_BLACK] = s.pureBlack
        this[Keys.DYNAMIC_COLOR] = s.useDynamicColor
        this[Keys.SEED_COLOR] = s.seedColor
        this[Keys.PALETTE_STYLE] = s.paletteStyle.name
        this[Keys.RING_STYLE] = s.ring.style.name
        this[Keys.RING_THICKNESS] = s.ring.thickness
        this[Keys.RING_WAVE_AMPLITUDE] = s.ring.waveAmplitude
        this[Keys.RING_WAVE_COUNT] = s.ring.waveCount
        this[Keys.RING_SHOW_TRACK] = s.ring.showTrack
        this[Keys.RING_ANIMATE] = s.ring.animate
        this[Keys.RING_FADE] = s.ring.fade
        setOrRemove(Keys.AUTO_BACKUP_FOLDER, s.autoBackupFolderUri)
        this[Keys.ONBOARDING_COMPLETED] = s.onboardingCompleted
        this[Keys.TOURS_SEEN] = s.toursSeen
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setOrRemove(
        key: Preferences.Key<String>,
        value: String?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    private object Keys {
        val PLAY_SOUND = booleanPreferencesKey("play_sound")
        val VIBRATE = booleanPreferencesKey("vibrate")
        val PICKUP_SOUND = booleanPreferencesKey("pickup_sound")
        val PICKUP_VIBRATE = booleanPreferencesKey("pickup_vibrate")
        val ALARM_TONE = stringPreferencesKey("alarm_tone_uri")
        val DND = booleanPreferencesKey("dnd_enabled")
        val OVERTIME = booleanPreferencesKey("overtime_enabled")
        val NO_PAUSE = booleanPreferencesKey("no_pause_enabled")
        val POMODORO_DND = booleanPreferencesKey("pomodoro_dnd_enabled")
        val POMODORO_NO_PAUSE = booleanPreferencesKey("pomodoro_no_pause_enabled")
        val POMODORO_MODE = booleanPreferencesKey("pomodoro_mode")
        val POMODORO_FOCUS = intPreferencesKey("pomodoro_focus_minutes")
        val POMODORO_SHORT = intPreferencesKey("pomodoro_short_break_minutes")
        val POMODORO_LONG = intPreferencesKey("pomodoro_long_break_minutes")
        val POMODORO_LONG_EVERY = intPreferencesKey("pomodoro_long_break_every")
        val POMODORO_ROUNDS = intPreferencesKey("pomodoro_rounds")
        /** "focus,short,long,every,rounds" per preset, separated by ";". */
        val POMODORO_PRESETS = stringPreferencesKey("pomodoro_presets")
        val LOCK_SCREEN = booleanPreferencesKey("lock_screen_view")
        /** Seven comma-separated minute counts, Monday first. */
        val DAILY_GOALS = stringPreferencesKey("daily_goals")
        val TILE_MINUTES = intPreferencesKey("tile_minutes")
        val TILE_CATEGORY = stringPreferencesKey("tile_category")
        val TILE_OVERTIME = booleanPreferencesKey("tile_overtime")
        val TILE_DND = booleanPreferencesKey("tile_dnd")
        val TILE_NO_PAUSE = booleanPreferencesKey("tile_no_pause")
        val POMODORO_TILE_FOCUS = intPreferencesKey("pomodoro_tile_focus_minutes")
        val POMODORO_TILE_SHORT_BREAK = intPreferencesKey("pomodoro_tile_short_break_minutes")
        val POMODORO_TILE_LONG_BREAK = intPreferencesKey("pomodoro_tile_long_break_minutes")
        val POMODORO_TILE_LONG_EVERY = intPreferencesKey("pomodoro_tile_long_break_every")
        val POMODORO_TILE_ROUNDS = intPreferencesKey("pomodoro_tile_rounds")
        val POMODORO_TILE_CATEGORY = stringPreferencesKey("pomodoro_tile_category")
        val POMODORO_TILE_DND = booleanPreferencesKey("pomodoro_tile_dnd")
        val POMODORO_TILE_NO_PAUSE = booleanPreferencesKey("pomodoro_tile_no_pause")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GRID_LAYOUT = stringPreferencesKey("grid_layout")
        val WEEK_START = stringPreferencesKey("week_start")
        val MARK_MONTH_STARTS = booleanPreferencesKey("mark_month_starts")
        val SHOW_GOAL_BAR = booleanPreferencesKey("show_goal_bar")
        val AUTOMATION = booleanPreferencesKey("automation_enabled")
        fun reminderEnabled(kind: ReminderKind) = booleanPreferencesKey("reminder_${kind.name.lowercase()}_enabled")
        fun reminderMinute(kind: ReminderKind) = intPreferencesKey("reminder_${kind.name.lowercase()}_minute")
        fun reminderDays(kind: ReminderKind) = intPreferencesKey("reminder_${kind.name.lowercase()}_days")
        fun reminderCondition(kind: ReminderKind) = stringPreferencesKey("reminder_${kind.name.lowercase()}_condition")
        val SHOW_GOAL_DOTS = booleanPreferencesKey("show_goal_dots")
        val MONTH_START_COLOR = intPreferencesKey("month_start_color")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SEED_COLOR = intPreferencesKey("seed_color")
        val PALETTE_STYLE = stringPreferencesKey("palette_style")
        val RING_STYLE = stringPreferencesKey("ring_style")
        val RING_THICKNESS = floatPreferencesKey("ring_thickness")
        val RING_WAVE_AMPLITUDE = floatPreferencesKey("ring_wave_amplitude")
        val RING_WAVE_COUNT = intPreferencesKey("ring_wave_count")
        val RING_SHOW_TRACK = booleanPreferencesKey("ring_show_track")
        val RING_ANIMATE = booleanPreferencesKey("ring_animate")
        val RING_FADE = booleanPreferencesKey("ring_fade")
        val AUTO_BACKUP_FOLDER = stringPreferencesKey("auto_backup_folder_uri")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val TOURS_SEEN = stringSetPreferencesKey("tours_seen")
    }
}

private fun encodePlans(plans: List<PomodoroPlan>): String =
    plans.joinToString(";") { "${it.focusMinutes},${it.shortBreakMinutes},${it.longBreakMinutes},${it.longBreakEvery},${it.rounds}" }

/** Unreadable entries are skipped. */
private fun decodePlans(text: String): List<PomodoroPlan> = text.split(";").mapNotNull { entry ->
    val n = entry.split(",").map { it.toIntOrNull() ?: return@mapNotNull null }
    if (n.size != 5) return@mapNotNull null
    PomodoroPlan(
        focusMinutes = n[0].coerceIn(1, 999),
        shortBreakMinutes = n[1].coerceIn(1, 999),
        longBreakMinutes = n[2].coerceIn(1, 999),
        longBreakEvery = n[3].coerceIn(1, PomodoroPlan.MAX_ROUNDS),
        rounds = n[4].coerceIn(1, PomodoroPlan.MAX_ROUNDS),
    )
}
