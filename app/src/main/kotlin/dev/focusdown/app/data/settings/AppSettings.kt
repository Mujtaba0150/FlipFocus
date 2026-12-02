package dev.focusdown.app.data.settings

import dev.focusdown.app.domain.engine.PomodoroPlan
import dev.focusdown.app.domain.stats.DailyGoals

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** How the Stats screen's consistency grid lays out its days. */
/** The first day of the week in Stats. */
enum class WeekStart {
    /** Whatever the app's language uses. */
    LANGUAGE,
    MONDAY,
    SATURDAY,
    SUNDAY;

    fun firstDay(locale: java.util.Locale = java.util.Locale.getDefault()): java.time.DayOfWeek = when (this) {
        LANGUAGE -> java.time.temporal.WeekFields.of(locale).firstDayOfWeek
        MONDAY -> java.time.DayOfWeek.MONDAY
        SATURDAY -> java.time.DayOfWeek.SATURDAY
        SUNDAY -> java.time.DayOfWeek.SUNDAY
    }
}

enum class GridLayout {
    /** Only the last 17 weeks, with bigger squares. The default. */
    RECENT,
    /** Twelve small month calendars (Monday..Sunday columns), four to a row. */
    MONTHS,
    /** The year as two strips of ~26 weeks, older half on top. */
    HALF_YEAR,
    /** One row per month, one square per day of the month. */
    YEAR_IN_PIXELS,
    /** All 52 weeks side by side in one strip, GitHub style. */
    YEAR_STRIP,
}

/** How the duration/progress ring is drawn. */
enum class RingStyle { WAVY, SOLID, DASHED }

/**
 * Mirrors MaterialKolor's `PaletteStyle` by name, kept as our own enum so the persisted
 * value doesn't depend on a third-party enum's ordering.
 */
enum class PaletteStyleOption {
    TonalSpot,
    Vibrant,
    Expressive,
    Rainbow,
    FruitSalad,
    Fidelity,
    Content,
    Neutral,
    Monochrome,
}

data class RingSettings(
    val style: RingStyle = RingStyle.WAVY,
    /** Stroke width in dp. */
    val thickness: Float = 10f,
    /** Wave height in dp (wavy style only). */
    val waveAmplitude: Float = 4f,
    /** Number of full waves around the circle (wavy style only). */
    val waveCount: Int = 14,
    /** Draw the faint full-circle track behind the progress arc. */
    val showTrack: Boolean = true,
    /** Gently animate the wave while a session is running (wavy style only). */
    val animate: Boolean = true,
    /**
     * Solid/dashed styles only: draw the progress arc as a gradient that's full colour at
     * the start (12 o'clock) and fades towards the leading edge, i.e. the current time.
     */
    val fade: Boolean = true,
)

/**
 * The reminder notifications: the daily one (on its days, as its [DailyCondition] allows)
 * and the streak one (only if a day streak would end today).
 */
enum class ReminderKind(val defaultEnabled: Boolean, val defaultMinuteOfDay: Int) {
    DAILY(false, 9 * 60),
    STREAK(true, 20 * 60),
}

/** When the daily reminder goes out on its days. */
enum class DailyCondition {
    ALWAYS,
    /** Only if there's been no session that day. */
    NOT_FOCUSED,
    /** Only if that day's goal isn't met yet (and there is one). */
    GOAL_NOT_MET,
}

/** One reminder: whether it's on and its time (minutes after midnight); the daily one also has days and a condition. */
data class Reminder(
    val enabled: Boolean,
    val minuteOfDay: Int,
    /** Bit 0 = Monday … bit 6 = Sunday. */
    val days: Int = ALL_DAYS,
    val condition: DailyCondition = DailyCondition.ALWAYS,
) {
    fun onDay(dayOfWeek: java.time.DayOfWeek): Boolean = days and (1 shl (dayOfWeek.value - 1)) != 0

    companion object {
        const val ALL_DAYS = 0b1111111
        fun default(kind: ReminderKind) = Reminder(kind.defaultEnabled, kind.defaultMinuteOfDay)
    }
}

/** What a plain tap on the Quick Settings tile starts. */
data class TileDefaults(
    val minutes: Int = 25,
    val categoryId: String = "focus",
    val overtime: Boolean = false,
    val dnd: Boolean = false,
    val noPause: Boolean = false,
)

/** What a tap on the Pomodoro Quick Settings tile starts. */
data class PomodoroTileDefaults(
    val plan: PomodoroPlan = PomodoroPlan(),
    val categoryId: String = "focus",
    val dnd: Boolean = false,
    val noPause: Boolean = false,
)

data class AppSettings(
    // Timer options
    val playSound: Boolean = true,
    val vibrate: Boolean = true,
    /** `null` = the device's default notification sound. */
    val alarmToneUri: String? = null,
    /** Beeps, louder each second, during the countdown after a pickup. */
    val pickupSound: Boolean = false,
    /** Buzzes, harder each second, during the countdown after a pickup. */
    val pickupVibrate: Boolean = false,
    val dndEnabled: Boolean = false,
    val overtimeEnabled: Boolean = false,
    val noPauseEnabled: Boolean = false,
    /** Show the running timer over the lock screen (needs "Display over other apps"). */
    val lockScreenEnabled: Boolean = false,
    val tile: TileDefaults = TileDefaults(),
    val pomodoroTile: PomodoroTileDefaults = PomodoroTileDefaults(),
    val reminders: Map<ReminderKind, Reminder> = ReminderKind.entries.associateWith { Reminder.default(it) },
    /** Other apps (Tasker, KWGT…) may start sessions; see docs/automation.md. */
    val automationEnabled: Boolean = true,
    /** Daily focus goals in minutes, Monday..Sunday; 0 = no goal that day. */
    val dailyGoals: DailyGoals = DailyGoals.NONE,
    /** Pomodoro's own Do Not Disturb and No pause defaults; the ones above are Countdown's. */
    val pomodoroDndEnabled: Boolean = false,
    val pomodoroNoPauseEnabled: Boolean = false,
    /** The Timer screen is set to Pomodoro rather than a single session. */
    val pomodoroMode: Boolean = false,
    /** The Pomodoro the Timer screen starts: a preset as picked, rounds as last set. */
    val pomodoro: PomodoroPlan = PomodoroPlan(),
    /** Offered on the Timer screen; added and edited in Settings → Pomodoro. */
    val pomodoroPresets: List<PomodoroPlan> = PomodoroPlan.DEFAULT_PRESETS,

    // Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pureBlack: Boolean = false,
    /** Material You wallpaper colours (Android 12+). When on, [seedColor]/[paletteStyle] are ignored. */
    val useDynamicColor: Boolean = true,
    val seedColor: Int = DEFAULT_SEED_COLOR,
    val paletteStyle: PaletteStyleOption = PaletteStyleOption.TonalSpot,
    val ring: RingSettings = RingSettings(),
    val gridLayout: GridLayout = GridLayout.RECENT,
    /** Where a week starts in Stats: the weekly snapshot, "this week" and the grid. */
    val weekStart: WeekStart = WeekStart.MONDAY,
    /** Ring the 1st of each month in the week-column grid layouts. */
    val markMonthStarts: Boolean = false,
    /** Colour of that ring; `null` follows the theme. */
    val monthStartColor: Int? = null,
    /** A dot on the grid's days that met their daily goal. */
    val showGoalDots: Boolean = true,
    /** The Timer screen's bar showing today's progress toward the daily goal. */
    val showGoalBar: Boolean = true,

    // Data
    /** Storage Access Framework tree URI that every completed session is backed up into. */
    val autoBackupFolderUri: String? = null,

    /** First-run intro finished (or skipped). Settings → About → Replay intro resets it. */
    val onboardingCompleted: Boolean = false,

    /** Spotlight tours already shown, by id ("timer", "stats", "settings"). */
    val toursSeen: Set<String> = emptySet(),
) {
    companion object {
        /** Warm amber — close to the app's original look. */
        const val DEFAULT_SEED_COLOR: Int = 0xFFF2B95E.toInt()

        val PRESET_SEED_COLORS: List<Int> = listOf(
            DEFAULT_SEED_COLOR,
            0xFFE57373.toInt(), // rose
            0xFFBA68C8.toInt(), // purple
            0xFF7986CB.toInt(), // indigo
            0xFF4FC3F7.toInt(), // sky
            0xFF4DB6AC.toInt(), // teal
            0xFF81C784.toInt(), // green
            0xFFA1887F.toInt(), // mocha
        )
    }
}
