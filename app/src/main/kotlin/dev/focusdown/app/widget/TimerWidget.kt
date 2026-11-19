package dev.focusdown.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import dev.focusdown.app.R
import dev.focusdown.app.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlin.math.min

/**
 * One Timer widget's setup: how long, its category ([categoryId] `null` = ask before each
 * session starts), and its own overtime / DND / no-pause choices.
 */
data class TimerWidgetConfig(
    val minutes: Int,
    val overtime: Boolean,
    val dnd: Boolean,
    val noPause: Boolean,
    val categoryId: String? = null,
) {

    fun writeTo(prefs: androidx.datastore.preferences.core.MutablePreferences) {
        prefs[MINUTES] = minutes
        prefs[OVERTIME] = overtime
        prefs[DND] = dnd
        prefs[NO_PAUSE] = noPause
        if (categoryId != null) prefs[CATEGORY] = categoryId else prefs.remove(CATEGORY)
    }

    companion object {
        private val MINUTES = intPreferencesKey("minutes")
        private val OVERTIME = booleanPreferencesKey("overtime")
        private val DND = booleanPreferencesKey("dnd")
        private val NO_PAUSE = booleanPreferencesKey("no_pause")
        private val CATEGORY = stringPreferencesKey("category")

        /** `null` until the widget has been set up. */
        fun from(prefs: Preferences): TimerWidgetConfig? = prefs[MINUTES]?.let {
            TimerWidgetConfig(it, prefs[OVERTIME] ?: false, prefs[DND] ?: false, prefs[NO_PAUSE] ?: false, prefs[CATEGORY])
        }
    }
}

/**
 * A focus session of a set length, one tap away: the person's ring (filled to the amount, as
 * on the Timer screen) around the minutes. Tapping opens the app straight into the session.
 */
class TimerWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val settings = liveWidgetData(context, initial).settings
            val colors = remember(settings) { widgetColors(context, settings) }
            val config = TimerWidgetConfig.from(currentState<Preferences>())
            // Same as the Timer screen: the ring shows the amount as a share of an hour.
            val progress = ((config?.minutes ?: 0) / 60f).coerceAtMost(1f)
            val ring = remember(settings.ring, progress) { ImageProvider(ringBitmap(settings.ring, progress)) }
            val tap = if (config != null) {
                WidgetLaunch.startTimerIntent(context, appWidgetId, config)
            } else {
                configureIntent(context, appWidgetId)
            }
            val side = min(LocalSize.current.width.value, LocalSize.current.height.value)
            // Down at 1x1 there's room for less padding.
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
                            text = config?.minutes?.toString() ?: "+",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = (side * 0.32f).coerceIn(14f, 76f).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            ),
                            maxLines = 1,
                        )
                        // Just the number, centred in the ring; a widget not set up yet says so.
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
        Intent(context, TimerWidgetConfigActivity::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

class TimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TimerWidget()
}
