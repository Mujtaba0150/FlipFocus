package dev.focusdown.app.widget

import dev.focusdown.app.data.goals.GoalHistory
import dev.focusdown.app.domain.stats.GoalDays
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import dev.focusdown.app.domain.engine.PomodoroPlan
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.glance.appwidget.updateAll
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import androidx.room.InvalidationTracker
import com.materialkolor.dynamicColorScheme
import dev.focusdown.app.R
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.RingSettings
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.domain.model.SessionRecord
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.first
import dev.focusdown.app.ui.components.drawStillRing
import dev.focusdown.app.ui.theme.toKolor
import dev.focusdown.app.ui.theme.withBrighterPrimary
import dev.focusdown.app.ui.theme.toPureBlack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The widgets' colours, following the app's own Appearance settings: Material You wallpaper
 * colours or the chosen accent, the palette style, light/dark/system and pure black.
 */
fun widgetColors(context: Context, settings: AppSettings): ColorProviders {
    fun scheme(dark: Boolean): ColorScheme {
        val pureBlack = dark && settings.pureBlack
        val base = if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            dynamicColorScheme(
                seedColor = Color(settings.seedColor),
                isDark = dark,
                isAmoled = pureBlack,
                style = settings.paletteStyle.toKolor(),
            ).let { if (dark) it else it.withBrighterPrimary() } // as the app's own light theme does
        }
        return if (pureBlack) base.toPureBlack() else base
    }
    return when (settings.themeMode) {
        ThemeMode.SYSTEM -> ColorProviders(light = scheme(false), dark = scheme(true))
        ThemeMode.LIGHT -> scheme(false).let { ColorProviders(light = it, dark = it) }
        ThemeMode.DARK -> scheme(true).let { ColorProviders(light = it, dark = it) }
    }
}

/**
 * The person's ring (style, thickness, wave, track, fade) as an image, drawn in white so the
 * widget can tint it with the theme's accent — which also keeps it right in light and dark.
 * Drawn at the proportions of the Timer screen's 250dp ring.
 */
fun ringBitmap(ring: RingSettings, progress: Float, sizePx: Int = 420): Bitmap {
    val image = ImageBitmap(sizePx, sizePx)
    CanvasDrawScope().draw(
        Density(sizePx / 250f),
        LayoutDirection.Ltr,
        Canvas(image),
        Size(sizePx.toFloat(), sizePx.toFloat()),
    ) {
        drawStillRing(progress, Color.White, Color.White.copy(alpha = 0.25f), ring)
    }
    return image.asAndroidBitmap()
}

/**
 * A Pomodoro's timeline as two white images of the same size, laid over each other: the
 * focus bars, and the breaks (long ones solid, short ones faint). The widget tints the first
 * with the theme's primary colour and the second with its tertiary, as in the app.
 */
fun pomodoroTimelineBitmaps(plan: PomodoroPlan, widthPx: Int = 600, heightPx: Int = 30): Pair<Bitmap, Bitmap> {
    val focus = ImageBitmap(widthPx, heightPx)
    val breaks = ImageBitmap(widthPx, heightPx)
    data class Block(val minutes: Int, val isBreak: Boolean, val alpha: Float)
    val blocks = buildList {
        for (round in 1..plan.rounds) {
            add(Block(plan.focusMinutes, false, 1f))
            if (round < plan.rounds) {
                val long = plan.longBreakAfter(round)
                add(Block(if (long) plan.longBreakMinutes else plan.shortBreakMinutes, true, if (long) 1f else 0.45f))
            }
        }
    }
    val gap = heightPx * 0.4f
    val usable = widthPx - gap * (blocks.size - 1)
    val total = blocks.sumOf { it.minutes }.toFloat()
    val size = Size(widthPx.toFloat(), heightPx.toFloat())
    val density = Density(1f)
    var x = 0f
    blocks.forEach { block ->
        val width = usable * block.minutes / total
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(if (block.isBreak) breaks else focus), size) {
            drawRoundRect(
                color = Color.White.copy(alpha = block.alpha),
                topLeft = Offset(x, 0f),
                size = Size(width, heightPx.toFloat()),
                cornerRadius = CornerRadius(heightPx / 2f),
            )
        }
        x += width + gap
    }
    return focus.asAndroidBitmap() to breaks.asAndroidBitmap()
}

/** One white dot per round, a dot's width apart, for the Pomodoro widget to tint. */
fun pomodoroRoundDotsBitmap(rounds: Int, dotPx: Int = 30): Bitmap {
    val bitmap = ImageBitmap(dotPx * (2 * rounds - 1), dotPx)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(bitmap.width.toFloat(), dotPx.toFloat())) {
        repeat(rounds) { i -> drawCircle(Color.White, dotPx / 2f, Offset(dotPx * (2 * i + 0.5f), dotPx / 2f)) }
    }
    return bitmap.asAndroidBitmap()
}

/** "1h 25m" / "25m", like the Stats screen. */
fun formatWidgetDuration(context: Context, totalSeconds: Long): String {
    val hours = (totalSeconds / 3600).toInt()
    val minutes = ((totalSeconds % 3600) / 60).toInt()
    return when {
        hours > 0 && minutes > 0 -> context.getString(R.string.duration_h_m, hours, minutes)
        hours > 0 -> context.getString(R.string.duration_h, hours)
        else -> context.getString(R.string.duration_m, minutes)
    }
}

/** What the widgets are drawn from: the app's settings and the session history. */
data class WidgetData(val settings: AppSettings, val sessions: List<SessionRecord>, val goalDays: GoalDays)

/** Read once before a widget's first draw, so it starts with real data. */
suspend fun loadWidgetData(context: Context) = WidgetData(
    SettingsRepository(context).settings.first(),
    SessionRepository(AppDatabase.getInstance(context)).sessions.first(),
    GoalHistory(context).goalDays.first(),
)

/**
 * The same data, kept live for as long as the widget's Glance session runs. A refresh while
 * a session is alive only redraws — it doesn't read anything again — so anything read once,
 * outside, would stay stale (e.g. a changed grid layout or ring style wouldn't show).
 */
@Composable
fun liveWidgetData(context: Context, initial: WidgetData): WidgetData {
    val settingsFlow = remember { SettingsRepository(context).settings }
    val sessionsFlow = remember { SessionRepository(AppDatabase.getInstance(context)).sessions }
    val settings by settingsFlow.collectAsState(initial.settings)
    val sessions by sessionsFlow.collectAsState(initial.sessions)
    val goalDaysFlow = remember { GoalHistory(context).goalDays }
    val goalDays by goalDaysFlow.collectAsState(initial.goalDays)
    return WidgetData(settings, sessions, goalDays)
}

/** Keeps the widgets current: after sessions change, and after Appearance settings change. */
object WidgetUpdates {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pending: Job? = null

    /** Called once the database exists: any write to the session history refreshes the stats widgets. */
    fun watch(context: Context, database: AppDatabase) {
        val appContext = context.applicationContext
        database.invalidationTracker.addObserver(
            object : InvalidationTracker.Observer("sessions", "goal_days") {
                override fun onInvalidated(tables: Set<String>) = refresh(appContext, timer = false)
            },
        )
    }

    /** Colours or ring style changed: everything is redrawn. */
    fun refreshAll(context: Context) = refresh(context.applicationContext, timer = true)

    /** Whether the refresh waiting to run should redraw the Timer and Pomodoro widgets too. */
    private var timerRequested = false

    @Synchronized
    private fun refresh(context: Context, timer: Boolean) {
        timerRequested = timerRequested || timer
        pending?.cancel()
        // A burst of writes (e.g. a backup import) becomes one refresh.
        pending = scope.launch {
            delay(300)
            val includeTimer = synchronized(this@WidgetUpdates) { timerRequested.also { timerRequested = false } }
            runCatching {
                TodayWidget().updateAll(context)
                StreakWidget().updateAll(context)
                GridWidget().updateAll(context)
                if (includeTimer) {
                    TimerWidget().updateAll(context)
                    PomodoroWidget().updateAll(context)
                }
            }
        }
    }
}
