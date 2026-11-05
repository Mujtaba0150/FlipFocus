package dev.focusdown.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.focusdown.app.R
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.stats.StatsCalculator
import dev.focusdown.app.domain.stats.StatsSummary
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min

/** Today's total focus time, with this week's under it. Tapping opens Stats. */
class TodayWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        provideContent {
            val (colors, summary) = liveStats(context, initial)
            val goal = summary.todayGoalSeconds
            GlanceTheme(colors = colors) {
                StatCard(
                    icon = R.drawable.ic_widget_today,
                    // With a goal today: "Today · of 2h", and a bar in place of the week's total.
                    label = if (goal > 0) {
                        context.getString(R.string.widget_today_of_goal, formatWidgetDuration(context, goal))
                    } else {
                        context.getString(R.string.today)
                    },
                    value = formatWidgetDuration(context, summary.todaySeconds),
                    footnote = context.getString(R.string.this_week_footnote, formatWidgetDuration(context, summary.thisWeekSeconds)),
                    progress = if (goal > 0) (summary.todaySeconds.toFloat() / goal).coerceIn(0f, 1f) else null,
                    container = GlanceTheme.colors.primaryContainer,
                    content = GlanceTheme.colors.onPrimaryContainer,
                )
            }
        }
    }
}

/** The current day streak, with the best one under it. Tapping opens Stats. */
class StreakWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        provideContent {
            val (colors, summary) = liveStats(context, initial)
            GlanceTheme(colors = colors) {
                StatCard(
                    icon = R.drawable.ic_widget_streak,
                    label = context.getString(R.string.widget_streak_label),
                    value = summary.currentStreakDays.toString(),
                    unit = context.resources.getQuantityString(R.plurals.widget_streak_unit, summary.currentStreakDays),
                    footnote = context.getString(R.string.best_streak, summary.bestStreakDays),
                    container = GlanceTheme.colors.tertiaryContainer,
                    content = GlanceTheme.colors.onTertiaryContainer,
                )
            }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}

/** Colours and stats, following the settings and history live. */
@Composable
private fun liveStats(context: Context, initial: WidgetData): Pair<androidx.glance.color.ColorProviders, StatsSummary> {
    val data = liveWidgetData(context, initial)
    val colors = remember(data.settings) { widgetColors(context, data.settings) }
    val summary = remember(data.sessions, data.goalDays) {
        StatsCalculator.calculate(data.sessions, LocalDate.now(), ZoneId.systemDefault(), data.goalDays)
    }
    return colors to summary
}

/**
 * Expressive stat card: a small icon + label up top, one big bold number, a quiet line under
 * it — on a tinted container, with the launcher's own widget corner radius.
 */
@Composable
private fun StatCard(
    icon: Int,
    label: String,
    value: String,
    /** Shown from 2x2 up. */
    footnote: String,
    /** A word after the number in smaller type ("days"). */
    unit: String? = null,
    /** From 2x2 up, a bar in place of [footnote] (today's progress toward the goal). */
    progress: Float? = null,
    container: ColorProvider,
    content: ColorProvider,
) {
    val context = LocalContext.current
    val size: DpSize = LocalSize.current
    // Short (2x1, the default): just the label and the number. From 2x2 up: label at the top,
    // the number low down, and the footnote under it.
    val compact = size.height < 110.dp
    val padH = 16f
    val padV = if (compact) 12f else 16f
    // The number grows with the widget, but always fits inside its padding — sized for wide
    // (even monospaced) system fonts, where a bold character is about 0.66 of the type size.
    val available = size.width.value - padH * 2
    val units = value.length + (unit?.length?.plus(1) ?: 0) * UNIT_SCALE
    // Compact: the height left under the label row, over the number's line height (about 1.35x
    // its type size), so it's never cut off at the bottom.
    val byHeight = if (compact) (size.height.value - padV * 2 - 20f) / 1.35f else size.height.value * 0.3f
    val valueSize = min(byHeight, available / (units * 0.66f)).coerceIn(16f, 72f)

    val labelRow: @Composable () -> Unit = {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(content),
                modifier = GlanceModifier.size(18.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(label, style = TextStyle(color = content, fontSize = 14.sp, fontWeight = FontWeight.Medium), maxLines = 1)
        }
    }
    val valueRow: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = TextStyle(color = content, fontSize = valueSize.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            if (unit != null) {
                Text(
                    " $unit",
                    style = TextStyle(color = content, fontSize = (valueSize * UNIT_SCALE).sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    modifier = GlanceModifier.padding(bottom = (valueSize * 0.1f).dp),
                )
            }
        }
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(28.dp)
            .background(container)
            .padding(horizontal = padH.dp, vertical = padV.dp)
            .clickable(actionStartActivity(WidgetLaunch.openStatsIntent(context))),
        verticalAlignment = Alignment.Vertical.Top,
    ) {
        // Label pinned to the top and the number to the bottom, so side-by-side widgets line up.
        labelRow()
        Spacer(GlanceModifier.defaultWeight())
        valueRow()
        if (!compact) {
            if (progress != null) {
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator(
                    progress = progress,
                    color = content,
                    backgroundColor = GlanceTheme.colors.surface,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp),
                )
            } else {
                Spacer(GlanceModifier.height(2.dp))
                Text(footnote, style = TextStyle(color = content, fontSize = 13.sp), maxLines = 1)
            }
        }
    }
}

/** The unit word's size relative to the big number. */
private const val UNIT_SCALE = 0.4f
