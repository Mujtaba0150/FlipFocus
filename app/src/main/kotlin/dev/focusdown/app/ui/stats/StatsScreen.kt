package dev.focusdown.app.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.IconButton
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import dev.focusdown.app.domain.stats.StatsCalculator
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionRecord
import dev.focusdown.app.domain.stats.HeatmapDay
import dev.focusdown.app.domain.stats.StatsSummary
import dev.focusdown.app.ui.components.ScreenTitle
import dev.focusdown.app.ui.components.SubPageHeader
import dev.focusdown.app.ui.components.formatDurationShort
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun StatsRoute(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(),
) {
    val summary by viewModel.summary.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val categories by viewModel.categories.collectAsState()

    val dailyTotals = remember(sessions) { StatsCalculator.dailyTotals(sessions, ZoneId.systemDefault()) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = editingId?.let { id -> sessions.firstOrNull { it.id == id } }

    BackHandler(enabled = showHistory) { showHistory = false }

    if (showHistory) {
        HistoryScreen(
            modifier = modifier,
            sessions = sessions,
            onBack = { showHistory = false },
            onSessionClick = { editingId = it.id },
        )
    } else {
        StatsOverview(
            modifier = modifier,
            summary = summary,
            dailyTotals = dailyTotals,
            recent = sessions.take(RECENT_COUNT),
            hasMore = sessions.size > RECENT_COUNT,
            onSeeAll = { showHistory = true },
            onSessionClick = { editingId = it.id },
        )
    }

    if (editing != null) {
        EditSessionSheet(
            session = editing,
            categories = categories,
            onSave = {
                viewModel.updateSession(it)
                editingId = null
            },
            onDelete = {
                viewModel.deleteSession(editing.id)
                editingId = null
            },
            onDismiss = { editingId = null },
        )
    }
}

private const val RECENT_COUNT = 5
private val BAR_MAX_HEIGHT = 100.dp

@Composable
private fun StatsOverview(
    modifier: Modifier,
    summary: StatsSummary,
    dailyTotals: Map<LocalDate, Long>,
    recent: List<SessionRecord>,
    hasMore: Boolean,
    onSeeAll: () -> Unit,
    onSessionClick: (SessionRecord) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ScreenTitle("Stats") }
        }

        item {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${summary.currentStreakDays}",
                    label = "Day streak",
                    footnote = "Best: ${summary.bestStreakDays}",
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Today,
                    value = formatDurationShort(summary.todaySeconds),
                    label = "Today",
                    footnote = "This week: ${formatDurationShort(summary.thisWeekSeconds)}",
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.CalendarMonth,
                    value = formatDurationShort(summary.thisMonthSeconds),
                    label = "This month",
                    footnote = "Daily avg: ${formatDurationShort(summary.thisMonthSeconds / LocalDate.now().dayOfMonth)}",
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.HourglassBottom,
                    value = formatDurationShort(summary.totalSeconds),
                    label = "Total focus",
                    footnote = "${summary.sessionCount} sessions",
                    container = MaterialTheme.colorScheme.surfaceContainerHighest,
                    content = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        item { StatsCard(title = "Consistency grid") { ConsistencyGrid(summary.heatmapWeeks) } }

        item { StatsCard(title = "Weekly snapshot") { WeeklySnapshot(dailyTotals) } }

        item { StatsCard(title = "Insights") { Insights(summary) } }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Recent sessions",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (hasMore) TextButton(onClick = onSeeAll) { Text("See all") }
            }
        }

        if (recent.isEmpty()) {
            item {
                Text(
                    "No sessions yet. Finish a focus session and it'll show up here.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(recent, key = { it.id }) { session ->
                SessionCard(session = session, onClick = { onSessionClick(session) })
            }
            item {
                Text(
                    "Tap a session to change its category, length or notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HeroStat(
    modifier: Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    footnote: String,
    container: Color,
    content: Color,
) {
    // Every card has the same three single-line texts, and fills the row's height, so all
    // four cards are exactly the same size whatever their numbers are.
    Surface(modifier = modifier.fillMaxHeight(), shape = RoundedCornerShape(28.dp), color = container, contentColor = content) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
            )
            Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                footnote,
                style = MaterialTheme.typography.bodySmall,
                color = content.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

// ---- Consistency grid -------------------------------------------------------------------

@Composable
private fun ConsistencyGrid(weeks: List<List<HeatmapDay>>) {
    val maxSeconds = weeks.flatten().maxOfOrNull { it.seconds }?.coerceAtLeast(1) ?: 1
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val accent = MaterialTheme.colorScheme.primary
    val levels = listOf(empty, accent.copy(alpha = 0.3f), accent.copy(alpha = 0.5f), accent.copy(alpha = 0.75f), accent)
    var selected by remember { mutableStateOf<HeatmapDay?>(null) }

    fun levelOf(seconds: Long): Int = if (seconds <= 0) 0 else ceil(4.0 * seconds / maxSeconds).toInt().coerceIn(1, 4)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 4.dp
        val cell = (maxWidth - gap * (weeks.size - 1)) / weeks.size

        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                weeks.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier
                                    .size(cell)
                                    .clip(RoundedCornerShape(cell * 0.28f))
                                    .background(if (day.isFuture) Color.Transparent else levels[levelOf(day.seconds)])
                                    .clickable(enabled = !day.isFuture) { selected = day },
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            // Month labels under the first column that starts in a new month.
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                weeks.forEachIndexed { index, week ->
                    val month = week.first().date.month
                    val showLabel = index == 0 || weeks[index - 1].first().date.month != month
                    Box(modifier = Modifier.width(cell)) {
                        if (showLabel && index < weeks.size - 1) {
                            Text(
                                month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(align = Alignment.Start, unbounded = true),
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = selected?.let { "${it.date.format(DateTimeFormatter.ofPattern("EEE d MMM"))}: ${formatDurationShort(it.seconds)}" }
                ?: "Tap a day for details",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(4.dp))
        levels.forEach { color ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .size(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---- Weekly snapshot --------------------------------------------------------------------

/**
 * One page per week, from the week of your first session up to this one (shown first).
 * Swipe — or use the arrows — to browse earlier and later weeks.
 */
@Composable
private fun WeeklySnapshot(dailyTotals: Map<LocalDate, Long>) {
    val today = remember { LocalDate.now() }
    val currentWeek = StatsCalculator.weekStart(today)
    val earliest = dailyTotals.keys.minOrNull()
    val weekCount = earliest
        ?.let { (ChronoUnit.WEEKS.between(StatsCalculator.weekStart(it), currentWeek).toInt() + 1).coerceIn(1, MAX_WEEKS) }
        ?: 1
    fun weekAt(page: Int): LocalDate = currentWeek.minusWeeks((weekCount - 1 - page).toLong())

    // Re-created when the number of weeks changes (e.g. history finishes loading or an import
    // adds older weeks), so it always opens on the current week rather than the oldest one.
    key(weekCount) {
        val pagerState = rememberPagerState(initialPage = weekCount - 1, pageCount = { weekCount })
        val scope = rememberCoroutineScope()
        val page = pagerState.currentPage

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(page - 1) } },
                enabled = page > 0,
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week") }
            Text(
                weekLabel(weekAt(page), currentWeek, today),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
                enabled = page < weekCount - 1,
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week") }
        }

        Spacer(modifier = Modifier.height(8.dp))

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth(), pageSpacing = 16.dp) { index ->
            WeekPage(
                weekStart = weekAt(index),
                dailyTotals = dailyTotals,
                todayIndex = if (weekAt(index) == currentWeek) today.dayOfWeek.value - 1 else null,
            )
        }
    }
}

private const val MAX_WEEKS = 520

private fun weekLabel(weekStart: LocalDate, currentWeek: LocalDate, today: LocalDate): String {
    if (weekStart == currentWeek) return "This week"
    if (weekStart == currentWeek.minusWeeks(1)) return "Last week"
    val end = weekStart.plusDays(6)
    val startPattern = if (weekStart.month == end.month) "d" else "d MMM"
    val endPattern = if (end.year == today.year) "d MMM" else "d MMM yyyy"
    return weekStart.format(DateTimeFormatter.ofPattern(startPattern)) + " \u2013 " +
        end.format(DateTimeFormatter.ofPattern(endPattern))
}

@Composable
private fun WeekPage(weekStart: LocalDate, dailyTotals: Map<LocalDate, Long>, todayIndex: Int?) {
    val days = StatsCalculator.weekByDay(dailyTotals, weekStart)
    val total = days.sum()
    val previousTotal = StatsCalculator.weekByDay(dailyTotals, weekStart.minusWeeks(1)).sum()
    val max = days.maxOrNull()?.coerceAtLeast(1) ?: 1

    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                formatDurationShort(total),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("focused", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.weight(1f))
            if (previousTotal > 0) {
                val change = ((total - previousTotal) * 100.0 / previousTotal).roundToInt()
                Text(
                    text = (if (change >= 0) "+" else "") + "$change% vs week before",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (change >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            days.forEachIndexed { index, seconds ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (seconds > 0) {
                        Text(
                            formatBarLabel(seconds),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    val fraction = (seconds.toFloat() / max).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (seconds > 0) (BAR_MAX_HEIGHT * fraction).coerceAtLeast(6.dp) else 6.dp)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(
                                when {
                                    seconds == 0L -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    index == todayIndex -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                },
                            ),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        DayOfWeek.of(index + 1).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (index == todayIndex) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

// ---- Insights (more analytics) ----------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Insights(summary: StatsSummary) {
    if (summary.sessionCount == 0) {
        Text(
            "Insights appear after your first session.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    val tiles = listOf(
        "Avg session" to formatDurationShort(summary.averageSessionSeconds),
        "Longest" to formatDurationShort(summary.longestSessionSeconds),
        "Avg pickups" to "%.1f".format(summary.averagePickups),
        "Sessions" to "${summary.sessionCount}",
        "Best day" to (summary.bestWeekday?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: "—"),
        "Peak hour" to (summary.peakHour?.let(::formatHourRange) ?: "—"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (label, value) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                value,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))
    Text("Time by category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(12.dp))

    val maxCategory = summary.categoryTotals.maxOfOrNull { it.seconds }?.coerceAtLeast(1) ?: 1
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        summary.categoryTotals.forEach { total ->
            val color = categoryColor(total.category, scheme)
            Column {
                Row {
                    Text(
                        total.category?.label ?: "Uncategorized",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${formatDurationShort(total.seconds)} · ${total.sessions}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(total.seconds.toFloat() / maxCategory)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }
    }
}

/** Narrow enough to sit above a bar: "45m", "1.5h", "12h". */
private fun formatBarLabel(seconds: Long): String {
    val minutes = seconds / 60
    return when {
        minutes < 60 -> "${minutes}m"
        minutes < 600 -> "%.1fh".format(minutes / 60.0).replace(".0h", "h")
        else -> "${minutes / 60}h"
    }
}

private fun formatHourRange(hour: Int): String {
    fun label(h: Int): String {
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12${if (h < 12) "am" else "pm"}"
    }
    return "${label(hour)}–${label((hour + 1) % 24)}"
}

// ---- Sessions ---------------------------------------------------------------------------

/** Stable per-category colour, tuned for the current light/dark scheme. */
fun categoryColor(category: SessionCategory?, scheme: ColorScheme): Color {
    if (category == null) return scheme.outline
    val hues = floatArrayOf(160f, 245f, 35f, 330f, 200f, 95f, 275f, 15f)
    val defaultOrder = listOf("focus", "work", "study", "other")
    val index = defaultOrder.indexOf(category.id).takeIf { it >= 0 }
        ?: (Math.floorMod(category.id.hashCode(), hues.size))
    val dark = scheme.background.luminance() < 0.5f
    return Color.hsl(hues[index % hues.size], saturation = 0.55f, lightness = if (dark) 0.68f else 0.42f)
}

private val sessionDateFormat = DateTimeFormatter.ofPattern("d MMM, h:mm a")

@Composable
private fun SessionCard(session: SessionRecord, onClick: () -> Unit) {
    val color = categoryColor(session.category, MaterialTheme.colorScheme)
    val label = session.category?.label ?: "Uncategorized"
    val started = Instant.ofEpochMilli(session.startedAtEpochMillis).atZone(ZoneId.systemDefault())

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = color.copy(alpha = 0.16f)) {
                Text(
                    label.uppercase(),
                    modifier = Modifier
                        .width(76.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    session.notes?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "$label session",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The date gives way (ellipsis) so the pickup count is never pushed off-screen.
                    Text(
                        started.format(sessionDateFormat),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = "Pickups",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "${session.pickupCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatDurationShort(session.focusedSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = color,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    modifier: Modifier,
    sessions: List<SessionRecord>,
    onBack: () -> Unit,
    onSessionClick: (SessionRecord) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val grouped = remember(sessions) {
        sessions.groupBy { YearMonth.from(Instant.ofEpochMilli(it.startedAtEpochMillis).atZone(zone)) }
    }
    val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SubPageHeader(title = "Session history", subtitle = "${sessions.size} sessions", onBack = onBack) }
        grouped.forEach { (month, monthSessions) ->
            item(key = month.toString()) {
                Row(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        month.format(monthFormat),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        formatDurationShort(monthSessions.sumOf { it.focusedSeconds }),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(monthSessions, key = { it.id }) { session ->
                SessionCard(session = session, onClick = { onSessionClick(session) })
            }
        }
    }
}

// ---- Edit sheet (roadmap: "Edit recent sessions") -----------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditSessionSheet(
    session: SessionRecord,
    categories: List<SessionCategory>,
    onSave: (SessionRecord) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var category by remember(session.id) { mutableStateOf(session.category) }
    var minutesText by remember(session.id) { mutableStateOf((session.focusedSeconds / 60).toString()) }
    var pickupsText by remember(session.id) { mutableStateOf(session.pickupCount.toString()) }
    var notes by remember(session.id) { mutableStateOf(session.notes.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val minutes = minutesText.toLongOrNull()
    val pickups = pickupsText.toIntOrNull()
    val valid = minutes != null && minutes >= 0 && pickups != null && pickups >= 0
    val started = Instant.ofEpochMilli(session.startedAtEpochMillis).atZone(ZoneId.systemDefault())

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("Edit session", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                started.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy · h:mm a")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))
            Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { option ->
                    FilterChip(
                        selected = option == category,
                        onClick = { category = option },
                        label = { Text(option.label) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Minutes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pickupsText,
                    onValueChange = { pickupsText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Pickups") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
                Button(
                    onClick = {
                        // Keep the original seconds if the minutes value wasn't actually changed.
                        val newSeconds = if (minutes == session.focusedSeconds / 60) session.focusedSeconds else minutes!! * 60
                        onSave(
                            session.copy(
                                category = category,
                                focusedSeconds = newSeconds,
                                pickupCount = pickups!!,
                                notes = notes.trim().ifEmpty { null },
                            ),
                        )
                    },
                    enabled = valid,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this session?") },
            text = { Text("It will be removed from your history and stats. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
