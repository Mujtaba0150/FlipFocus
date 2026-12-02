package dev.focusdown.app.widget

import dev.focusdown.app.ui.components.fitMonthLabels
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.unit.ColorProvider
import dev.focusdown.app.ui.stats.goalDotColor
import com.materialkolor.dynamicColorScheme
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.GridLayout
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.domain.stats.HeatmapDay
import dev.focusdown.app.domain.stats.StatsCalculator
import dev.focusdown.app.ui.theme.toKolor
import dev.focusdown.app.ui.theme.withBrighterPrimary
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

/**
 * The Stats screen's consistency grid, in whichever layout is chosen in Settings → Grid.
 * Tapping opens Stats at the grid.
 *
 * Drawn as four stacked images — empty squares, focus squares, labels and month-start rings —
 * each in white and tinted from the theme, so it stays right in light and dark.
 */
class GridWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val locale = context.resources.configuration.locales[0]
        provideContent {
            val (settings, sessions, goalDays) = liveWidgetData(context, initial)
            val today = LocalDate.now()
            val firstDay = settings.weekStart.firstDay(locale)
            val weeks = remember(sessions, goalDays, firstDay) {
                StatsCalculator.calculate(sessions, today, ZoneId.systemDefault(), goalDays, firstDay).heatmapWeeks
            }
            val colors = remember(settings) { widgetColors(context, settings) }
            val monthStartTint = remember(settings) { monthStartColor(settings) }
            val size: DpSize = LocalSize.current
            val layers = GridRenderer(
                weeks = weeks,
                layout = settings.gridLayout,
                today = today,
                locale = locale,
                markMonthStarts = settings.markMonthStarts,
                showGoalDots = settings.showGoalDots,
                density = context.resources.displayMetrics.density,
                firstDay = firstDay,
            ).render(widthDp = size.width.value - PADDING * 2, heightDp = size.height.value - PADDING * 2)
            GlanceTheme(colors = colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .appWidgetBackground()
                        .cornerRadius(28.dp)
                        .background(GlanceTheme.colors.widgetBackground)
                        .padding(PADDING.dp)
                        .clickable(actionStartActivity(WidgetLaunch.openStatsGridIntent(context))),
                    contentAlignment = Alignment.Center,
                ) {
                    Layer(layers.empty, GlanceTheme.colors.surfaceVariant)
                    Layer(layers.focus, GlanceTheme.colors.primary)
                    Layer(layers.labels, GlanceTheme.colors.onSurfaceVariant)
                    layers.monthStarts?.let { Layer(it, monthStartTint ?: GlanceTheme.colors.tertiary) }
                    // Same dot as the Stats screen's, on days that met their goal.
                    layers.goalDots?.let { Layer(it, ColorProvider(goalDotColor(GlanceTheme.colors.primary.getColor(context)))) }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Layer(bitmap: Bitmap, tint: ColorProvider) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize(),
        )
    }

    /** The colour picked for the month-start rings, made the way the accent is; null follows the theme. */
    private fun monthStartColor(settings: AppSettings): ColorProvider? {
        val seed = settings.monthStartColor ?: return null
        fun color(dark: Boolean): Color = dynamicColorScheme(
            seedColor = Color(seed),
            isDark = dark,
            isAmoled = dark && settings.pureBlack,
            style = settings.paletteStyle.toKolor(),
        ).let { if (dark) it else it.withBrighterPrimary() }.primary
        return when (settings.themeMode) {
            ThemeMode.SYSTEM -> DayNightColorProvider(day = color(false), night = color(true))
            ThemeMode.LIGHT -> color(false).let { DayNightColorProvider(day = it, night = it) }
            ThemeMode.DARK -> color(true).let { DayNightColorProvider(day = it, night = it) }
        }
    }

    private companion object {
        const val PADDING = 14f
    }
}

class GridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GridWidget()
}

/** The grid's layers, all the same size, in white with alpha. */
class GridLayers(val empty: Bitmap, val focus: Bitmap, val labels: Bitmap, val monthStarts: Bitmap?, val goalDots: Bitmap?)

/**
 * Draws the consistency grid with the same geometry as the Stats screen's layouts. Works in dp:
 * it lays the grid out for the widget's width, then scales it down if it's too tall to fit.
 */
class GridRenderer(
    private val weeks: List<List<HeatmapDay>>,
    private val layout: GridLayout,
    private val today: LocalDate,
    private val locale: Locale,
    private val markMonthStarts: Boolean,
    private val showGoalDots: Boolean,
    private val density: Float,
    /** The day weeks start on, for where each month's 1st falls in the month calendars. */
    private val firstDay: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
) {
    private val byDate = weeks.flatten().associateBy { it.date }
    private val months = (11 downTo 0).map { today.withDayOfMonth(1).minusMonths(it.toLong()) }

    /** A square to draw, in dp. */
    private data class Square(val x: Float, val y: Float, val w: Float, val h: Float, val day: HeatmapDay, val ring: Boolean)

    /** A label to draw, in dp: [x] is its left edge, or its centre when [centred]. */
    private data class Label(val text: String, val x: Float, val y: Float, val size: Float, val centred: Boolean = false)

    private val squares = mutableListOf<Square>()
    private val labels = mutableListOf<Label>()

    fun render(widthDp: Float, heightDp: Float): GridLayers {
        squares.clear()
        labels.clear()
        val naturalHeight = when (layout) {
            GridLayout.RECENT -> strip(weeks.takeLast(RECENT_WEEKS), 0f, widthDp, gap = 4f)
            GridLayout.YEAR_STRIP -> strip(weeks, 0f, widthDp, gap = 1f)
            GridLayout.HALF_YEAR -> {
                val halves = weeks.chunked((weeks.size + 1) / 2)
                var y = 0f
                halves.forEachIndexed { i, half -> y += strip(half, y, widthDp, gap = 2f) + if (i < halves.lastIndex) 12f else 0f }
                y
            }
            GridLayout.YEAR_IN_PIXELS -> yearInPixels(widthDp)
            GridLayout.MONTHS -> monthCalendars(widthDp)
        }
        // Too tall for the widget: shrink everything to fit (the image is then centred).
        val scale = min(1f, heightDp / naturalHeight) * density
        val wPx = (widthDp * scale).toInt().coerceAtLeast(1)
        val hPx = (naturalHeight * scale).toInt().coerceAtLeast(1)
        return draw(wPx, hPx, scale)
    }

    // ---- Layouts (mirroring StatsScreen) ----------------------------------------------------

    /** Weeks as columns, a row per weekday, month names above. Returns its height. */
    private fun strip(shown: List<List<HeatmapDay>>, top: Float, width: Float, gap: Float): Float {
        val cell = (width - gap * (shown.size - 1)) / shown.size
        monthLabels(shown, cell + gap, width).forEach { (column, text) ->
            labels += Label(text, column * (cell + gap), top, LABEL_SIZE)
        }
        val gridTop = top + LABEL_ROW + 4f
        shown.forEachIndexed { column, week ->
            week.forEachIndexed { row, day ->
                if (!day.isFuture) {
                    squares += Square(column * (cell + gap), gridTop + row * (cell + gap), cell, cell, day, ring = day.date.dayOfMonth == 1)
                }
            }
        }
        val rows = shown.maxOfOrNull { it.size } ?: 0
        return LABEL_ROW + 4f + cell * rows + gap * (rows - 1).coerceAtLeast(0)
    }

    private fun yearInPixels(width: Float): Float {
        val gap = 2f
        // Wide enough for the longest month name in the phone's font (e.g. "Sept" in a
        // monospaced one), plus a little space before the squares.
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10f; typeface = Typeface.DEFAULT }
        val labelWidth = maxOf(
            LABEL_WIDTH,
            months.maxOf { labelPaint.measureText(it.month.getDisplayName(TextStyle.SHORT, locale)) } + 4f,
        )
        val cell = (width - labelWidth - gap * 30) / 31
        val rowHeight = maxOf(cell + gap, 13f)
        listOf(1, 10, 20, 31).forEach { day ->
            labels += Label("$day", labelWidth + (cell + gap) * (day - 1) + cell / 2f, 0f, 10f, centred = true)
        }
        val gridTop = 12f + 4f
        months.forEachIndexed { row, month ->
            labels += Label(month.month.getDisplayName(TextStyle.SHORT, locale), 0f, gridTop + row * rowHeight + (rowHeight - 12f) / 2f, 10f)
            for (d in 0 until month.lengthOfMonth()) {
                val date = month.plusDays(d.toLong())
                if (date.isAfter(today)) break
                val day = byDate[date] ?: HeatmapDay(date, 0, false)
                squares += Square(labelWidth + d * (cell + gap), gridTop + row * rowHeight + (rowHeight - cell) / 2f, cell, cell, day, ring = false)
            }
        }
        return gridTop + rowHeight * months.size
    }

    private fun monthCalendars(width: Float): Float {
        val monthGap = 10f
        val gap = 1.5f
        val monthWidth = (width - monthGap * 3) / 4
        val cell = (monthWidth - gap * 6) / 7
        val calendarHeight = LABEL_ROW + 3f + cell * 6 + gap * 5
        months.chunked(4).forEachIndexed { r, row ->
            val top = r * (calendarHeight + 10f)
            row.forEachIndexed { c, month ->
                val left = c * (monthWidth + monthGap)
                val name = if (month.year != today.year && (month == months.first() || month.monthValue == 1)) {
                    month.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
                } else {
                    month.month.getDisplayName(TextStyle.SHORT, locale)
                }
                labels += Label(name, left, top, 11f)
                val lead = Math.floorMod(month.dayOfWeek.value - firstDay.value, 7)
                for (d in 0 until month.lengthOfMonth()) {
                    val date = month.plusDays(d.toLong())
                    if (date.isAfter(today)) break
                    val slot = lead + d
                    val day = byDate[date] ?: HeatmapDay(date, 0, false)
                    squares += Square(left + (slot % 7) * (cell + gap), top + LABEL_ROW + 3f + (slot / 7) * (cell + gap), cell, cell, day, ring = false)
                }
            }
        }
        val rows = (months.size + 3) / 4
        return rows * calendarHeight + (rows - 1) * 10f
    }

    private fun monthName(week: List<HeatmapDay>) = week.first().date.month.getDisplayName(TextStyle.SHORT, locale)

    /** The month names over a strip of week columns [step] dp apart, each in its column; see [fitMonthLabels]. */
    private fun monthLabels(weeks: List<List<HeatmapDay>>, step: Float, width: Float): List<Pair<Int, String>> {
        val starts = weeks.indices
            .filter { i -> i == 0 || weeks[i - 1].first().date.month != weeks[i].first().date.month }
            .map { it to monthName(weeks[it]) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT
            textSize = LABEL_SIZE
        }
        return fitMonthLabels(starts, step, width, LABEL_SPACING) { paint.measureText(it) }
    }

    // ---- Drawing ---------------------------------------------------------------------------

    private fun draw(wPx: Int, hPx: Int, scale: Float): GridLayers {
        val empty = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val focus = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val text = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        // The rings only exist in the week-column layouts, as on the Stats screen.
        val ringsWanted = markMonthStarts && layout in setOf(GridLayout.RECENT, GridLayout.HALF_YEAR, GridLayout.YEAR_STRIP)
        val rings = if (ringsWanted) Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888) else null
        val dots = if (showGoalDots && squares.any { it.day.goalMet }) Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888) else null
        val dotCanvas = dots?.let(::Canvas)

        val maxSeconds = squares.maxOfOrNull { it.day.seconds }?.coerceAtLeast(1) ?: 1
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        val emptyCanvas = Canvas(empty)
        val focusCanvas = Canvas(focus)
        val ringCanvas = rings?.let(::Canvas)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = Paint.Style.STROKE }
        for (s in squares) {
            val rect = RectF(s.x * scale, s.y * scale, (s.x + s.w) * scale, (s.y + s.h) * scale)
            val corner = min(rect.width(), rect.height()) * 0.28f
            val level = if (s.day.seconds <= 0) 0 else ceil(4.0 * s.day.seconds / maxSeconds).toInt().coerceIn(1, 4)
            if (level == 0) {
                emptyCanvas.drawRoundRect(rect, corner, corner, fill)
            } else {
                fill.alpha = (LEVEL_ALPHA[level - 1] * 255).toInt()
                focusCanvas.drawRoundRect(rect, corner, corner, fill)
                fill.alpha = 255
            }
            if (dotCanvas != null && s.day.goalMet) {
                dotCanvas.drawCircle(rect.centerX(), rect.centerY(), min(rect.width(), rect.height()) * 0.2f, fill)
            }
            if (ringCanvas != null && s.ring) {
                // A ring just inside the square, so its shading still shows.
                val width = maxOf(1f * scale, rect.width() * 0.16f)
                ringPaint.strokeWidth = width
                val inner = RectF(rect.left + width / 2, rect.top + width / 2, rect.right - width / 2, rect.bottom - width / 2)
                ringCanvas.drawRoundRect(inner, corner, corner, ringPaint)
            }
        }
        val textCanvas = Canvas(text)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        textPaint.textAlign = Paint.Align.LEFT
        for (l in labels) {
            textPaint.textSize = l.size * scale
            val textWidth = textPaint.measureText(l.text)
            val left = if (l.centred) l.x * scale - textWidth / 2f else l.x * scale
            // Kept inside the image, so a label at the edge (like "31") isn't cut off.
            val x = left.coerceIn(0f, (wPx - textWidth).coerceAtLeast(0f))
            // y is the label's top; drawText wants the baseline.
            textCanvas.drawText(l.text, x, l.y * scale - textPaint.fontMetrics.ascent, textPaint)
        }
        return GridLayers(empty, focus, text, rings, dots)
    }

    private companion object {
        const val RECENT_WEEKS = 17
        const val LABEL_WIDTH = 30f
        const val LABEL_SIZE = 11f
        /** Space kept between one month's name and the next. */
        const val LABEL_SPACING = 2f
        const val LABEL_ROW = 14f
        /** Focus levels 1..4, as on the Stats screen. */
        val LEVEL_ALPHA = floatArrayOf(0.3f, 0.5f, 0.75f, 1f)
    }
}
