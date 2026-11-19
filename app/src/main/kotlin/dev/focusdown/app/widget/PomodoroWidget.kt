package dev.focusdown.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import dev.focusdown.app.R
import dev.focusdown.app.domain.engine.PomodoroPlan
import kotlin.math.min

/**
 * One Pomodoro widget's setup: its plan, the category its rounds are saved under
 * ([categoryId] `null` = ask before each Pomodoro starts), and its DND / no-pause choices.
 */
data class PomodoroWidgetConfig(val plan: PomodoroPlan, val categoryId: String?, val dnd: Boolean, val noPause: Boolean) {

    fun writeTo(prefs: MutablePreferences) {
        prefs[FOCUS] = plan.focusMinutes
        prefs[SHORT_BREAK] = plan.shortBreakMinutes
        prefs[LONG_BREAK] = plan.longBreakMinutes
        prefs[LONG_EVERY] = plan.longBreakEvery
        prefs[ROUNDS] = plan.rounds
        if (categoryId != null) prefs[CATEGORY] = categoryId else prefs.remove(CATEGORY)
        prefs[DND] = dnd
        prefs[NO_PAUSE] = noPause
    }

    companion object {
        private val FOCUS = intPreferencesKey("focus_minutes")
        private val SHORT_BREAK = intPreferencesKey("short_break_minutes")
        private val LONG_BREAK = intPreferencesKey("long_break_minutes")
        private val LONG_EVERY = intPreferencesKey("long_break_every")
        private val ROUNDS = intPreferencesKey("rounds")
        private val CATEGORY = stringPreferencesKey("category")
        private val DND = booleanPreferencesKey("dnd")
        private val NO_PAUSE = booleanPreferencesKey("no_pause")

        /** `null` until the widget has been set up. */
        fun from(prefs: Preferences): PomodoroWidgetConfig? {
            val focus = prefs[FOCUS] ?: return null
            val defaults = PomodoroPlan()
            return PomodoroWidgetConfig(
                plan = PomodoroPlan(
                    focusMinutes = focus,
                    shortBreakMinutes = prefs[SHORT_BREAK] ?: defaults.shortBreakMinutes,
                    longBreakMinutes = prefs[LONG_BREAK] ?: defaults.longBreakMinutes,
                    longBreakEvery = prefs[LONG_EVERY] ?: defaults.longBreakEvery,
                    rounds = prefs[ROUNDS] ?: defaults.rounds,
                ),
                categoryId = prefs[CATEGORY],
                dnd = prefs[DND] ?: false,
                noPause = prefs[NO_PAUSE] ?: false,
            )
        }
    }
}

/**
 * A Pomodoro one tap away: the person's ring (filled to the focus length, as on the Timer
 * screen) around the focus minutes, with the plan's timeline under them. Tapping opens the
 * app straight into the first round.
 */
class PomodoroWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val settings = liveWidgetData(context, initial).settings
            val colors = remember(settings) { widgetColors(context, settings) }
            val config = PomodoroWidgetConfig.from(currentState<Preferences>())
            val plan = config?.plan
            val progress = ((plan?.focusMinutes ?: 0) / 60f).coerceAtMost(1f)
            val ring = remember(settings.ring, progress) { ImageProvider(ringBitmap(settings.ring, progress)) }
            val timeline = remember(plan) {
                plan?.let { pomodoroTimelineBitmaps(it).let { (focus, breaks) -> ImageProvider(focus) to ImageProvider(breaks) } }
            }
            val tap = if (config != null) {
                WidgetLaunch.startPomodoroIntent(context, appWidgetId, config)
            } else {
                configureIntent(context, appWidgetId)
            }
            val side = min(LocalSize.current.width.value, LocalSize.current.height.value)
            // Down at 1x1 there's room for less padding, and none for the timeline.
            val small = side < 90f
            GlanceTheme(colors = colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .appWidgetBackground()
                        .cornerRadius(28.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .padding(if (small) 4.dp else 10.dp)
                        .clickable(actionStartActivity(tap)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ring,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize(),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = plan?.focusMinutes?.toString() ?: "+",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = (side * 0.3f).coerceIn(14f, 72f).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            ),
                            maxLines = 1,
                        )
                        if (timeline != null && !small) {
                            // The timeline images are 20:1; drawn at about half the ring's width.
                            val width = (side * 0.45f).dp
                            val height = (side * 0.45f / 20f).coerceAtLeast(4f).dp
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            Box {
                                Image(
                                    provider = timeline.first,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                                    contentScale = ContentScale.FillBounds,
                                    modifier = GlanceModifier.width(width).height(height),
                                )
                                Image(
                                    provider = timeline.second,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(GlanceTheme.colors.tertiary),
                                    contentScale = ContentScale.FillBounds,
                                    modifier = GlanceModifier.width(width).height(height),
                                )
                            }
                        }
                        // A widget not set up yet says so.
                        if (config == null && !small) Text(
                            text = context.getString(R.string.widget_timer_set_up),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = (side * 0.1f).coerceIn(11f, 18f).sp,
                                textAlign = TextAlign.Center,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    private fun configureIntent(context: Context, appWidgetId: Int) =
        Intent(context, PomodoroWidgetConfigActivity::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

class PomodoroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PomodoroWidget()
}
