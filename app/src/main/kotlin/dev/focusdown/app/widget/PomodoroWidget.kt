package dev.focusdown.app.widget

import dev.focusdown.app.data.settings.RingStyle
import dev.focusdown.app.data.settings.RingSettings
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
            val size = LocalSize.current
            val side = min(size.width.value, size.height.value)
            // Down at 1x1 there's room for less padding.
            val small = side < 90f
            val padding = if (small) 4f else 10f
            val fontSize = (side * 0.3f).coerceIn(14f, 72f)
            // The timeline images are 20:1; drawn at about half the ring's width.
            val timelineWidth = side * 0.45f
            val timelineHeight = (timelineWidth / 20f).coerceAtLeast(4f)
            // Its middle sits just under the digits (not the number's whole line, which is
            // padded well beyond them).
            val digitsHalf = fontSize * context.resources.configuration.fontScale * 0.36f
            val timelineCentre = digitsHalf + 4f + timelineHeight / 2f
            // Only from 2x2 up, only while each round's bar is wide enough to make out, and only
            // while it fits inside the ring: a bigger number (or text size) or a smaller widget
            // would push its ends into the ring, so it's hidden.
            val showTimeline = timeline != null && size.width.value >= 110f && size.height.value >= 110f &&
                plan != null && timelineReadable(plan, timelineWidth) &&
                fitsInsideRing(settings.ring, side - 2 * padding, timelineWidth, timelineCentre + timelineHeight / 2f)
            GlanceTheme(colors = colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .appWidgetBackground()
                        .cornerRadius(28.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .padding(padding.dp)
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
                                fontSize = fontSize.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            ),
                            maxLines = 1,
                        )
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
                    if (showTimeline && timeline != null) {
                        // Centred on the ring like the number: a spacer twice its offset above
                        // it puts its middle that far below the centre.
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(modifier = GlanceModifier.height((timelineCentre * 2f).dp))
                            Box {
                                Image(
                                    provider = timeline.first,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                                    contentScale = ContentScale.FillBounds,
                                    modifier = GlanceModifier.width(timelineWidth.dp).height(timelineHeight.dp),
                                )
                                Image(
                                    provider = timeline.second,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(GlanceTheme.colors.tertiary),
                                    contentScale = ContentScale.FillBounds,
                                    modifier = GlanceModifier.width(timelineWidth.dp).height(timelineHeight.dp),
                                )
                            }
                        }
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

/**
 * Whether a bar [width] wide, its bottom edge [bottom] below the centre, stays inside the ring
 * drawn [ringDiameter] across (all in dp), with a little room to spare. The ring image is
 * drawn on a 250-unit square ([ringBitmap]), so its inner edge sits at 125 units, less the
 * stroke and, for the wavy style, the wave above and below the line.
 */
private fun fitsInsideRing(ring: RingSettings, ringDiameter: Float, width: Float, bottom: Float): Boolean {
    val wave = if (ring.style == RingStyle.WAVY) ring.waveAmplitude else 0f
    val inner = (125f - ring.thickness - 2f * wave) * ringDiameter / 250f - 3f
    val halfWidth = width / 2f
    return halfWidth * halfWidth + bottom * bottom <= inner * inner
}

/**
 * Whether [plan]'s timeline drawn [width] dp wide still shows its rounds: each focus bar at
 * least [MIN_FOCUS_BAR_DP] wide. A long plan squeezes them into slivers, so it's left out.
 * Matches [pomodoroTimelineBitmaps], whose gaps are 2% of the width.
 */
internal fun timelineReadable(plan: PomodoroPlan, width: Float): Boolean {
    val blocks = plan.rounds * 2 - 1
    val usable = width - width * 0.02f * (blocks - 1)
    val total = plan.totalMinutes.toFloat()
    if (usable <= 0f || total <= 0f) return false
    return usable * plan.focusMinutes / total >= MIN_FOCUS_BAR_DP
}

private const val MIN_FOCUS_BAR_DP = 4f

class PomodoroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PomodoroWidget()
}
