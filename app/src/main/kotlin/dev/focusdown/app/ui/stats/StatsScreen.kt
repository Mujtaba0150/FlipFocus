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
import dev.focusdown.app.ui.components.glideToItem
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.ceil
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.focusdown.app.R
import dev.focusdown.app.ui.components.currentLocale
import dev.focusdown.app.ui.components.displayLabel
import dev.focusdown.app.ui.components.displayLabelOrUncategorized
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.focusdown.app.ui.components.spotlightTarget
import dev.focusdown.app.ui.components.LocalSpotlight
import dev.focusdown.app.ui.components.SpotlightAction
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.HorizontalDivider

@Composable
fun StatsRoute(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(),
) {
    val savedSummary by viewModel.summary.collectAsState()
    val savedSessions by viewModel.sessions.collectAsState()
    val categories by viewModel.categories.collectAsState()

    // During the guided tour the test drive is shown as if it were a session — top of Recent
    // sessions and counted in the numbers — but it's never saved and vanishes when the tour ends.
    val preview = LocalSpotlight.current?.practicePreview
    val sessions = remember(savedSessions, preview) { if (preview != null) listOf(preview) + savedSessions else savedSessions }
    val previewSummary = remember(sessions, preview) {
        preview?.let { StatsCalculator.calculate(sessions, LocalDate.now(), ZoneId.systemDefault()) }
    }
    val summary = previewSummary ?: savedSummary

    val dailyTotals = remember(sessions) { StatsCalculator.dailyTotals(sessions, ZoneId.systemDefault()) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = editingId?.let { id -> sessions.firstOrNull { it.id == id } }

    BackHandler(enabled = showHistory) { showHistory = false }

    // Scroll positions the guided tour asks for, so each highlighted card is on screen.
    val listState = rememberLazyListState()
    SpotlightAction("stats.top") { listState.glideToItem(0) }
    SpotlightAction("stats.grid") { listState.glideToItem(STATS_ITEM_GRID) }
    SpotlightAction("stats.weekly") { listState.glideToItem(STATS_ITEM_WEEKLY) }
    SpotlightAction("stats.recent") { listState.glideToItem(STATS_ITEM_RECENT) }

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
            sessions = sessions,
            listState = listState,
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

/** Id of the test drive's preview row — never a real (database) session id. */
const val PRACTICE_PREVIEW_SESSION_ID = -1L

// LazyColumn item positions in StatsOverview, used to scroll tour steps into view.
private const val STATS_ITEM_GRID = 3
private const val STATS_ITEM_WEEKLY = 4
private const val STATS_ITEM_RECENT = 5
private val BAR_MAX_HEIGHT = 100.dp

@Composable
private fun StatsOverview(
    modifier: Modifier,
    summary: StatsSummary,
    dailyTotals: Map<LocalDate, Long>,
    sessions: List<SessionRecord>,
    listState: LazyListState,
    recent: List<SessionRecord>,
    hasMore: Boolean,
    onSeeAll: () -> Unit,
    onSessionClick: (SessionRecord) -> Unit,
) {
    // The insights follow the week the weekly snapshot is showing.
    val today = remember { LocalDate.now() }
    val currentWeek = StatsCalculator.weekStart(today)
    var shownWeek by rememberSaveable { mutableStateOf(currentWeek.toEpochDay()) }
    val weekStart = LocalDate.ofEpochDay(shownWeek)
    val weekSummary = remember(sessions, weekStart) {
        val zone = ZoneId.systemDefault()
        val end = weekStart.plusWeeks(1)
        val inWeek = sessions.filter {
            val date = Instant.ofEpochMilli(it.startedAtEpochMillis).atZone(zone).toLocalDate()
            !date.isBefore(weekStart) && date.isBefore(end)
        }
        StatsCalculator.calculate(inWeek, today, zone)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ScreenTitle(stringResource(R.string.tab_stats)) }
        }

        item {
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .spotlightTarget("stats.summary1"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${summary.currentStreakDays}",
                    label = stringResource(R.string.day_streak),
                    footnote = stringResource(R.string.best_streak, summary.bestStreakDays),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Today,
                    value = formatDurationShort(summary.todaySeconds),
                    label = stringResource(R.string.today),
                    footnote = stringResource(R.string.this_week_footnote, formatDurationShort(summary.thisWeekSeconds)),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .spotlightTarget("stats.summary2"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.CalendarMonth,
                    value = formatDurationShort(summary.thisMonthSeconds),
                    label = stringResource(R.string.this_month),
                    footnote = stringResource(R.string.daily_average, formatDurationShort(summary.thisMonthSeconds / LocalDate.now().dayOfMonth)),
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.HourglassBottom,
                    value = formatDurationShort(summary.totalSeconds),
                    label = stringResource(R.string.total_focus),
                    footnote = pluralStringResource(R.plurals.session_count, summary.sessionCount, summary.sessionCount),
                    container = MaterialTheme.colorScheme.surfaceContainerHighest,
                    content = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        item {
            Box(modifier = Modifier.spotlightTarget("stats.grid")) {
                StatsCard(title = stringResource(R.string.consistency_grid)) { ConsistencyGrid(summary.heatmapWeeks) }
            }
        }

        // One card: the week chosen at the top drives both the chart and the insights under it.
        item {
            StatsCard(title = stringResource(R.string.weekly_snapshot)) {
                Column(modifier = Modifier.spotlightTarget("stats.weekly")) {
                    WeeklySnapshot(dailyTotals, onWeekShown = { shownWeek = it.toEpochDay() })
                }
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.insights), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Insights(
                    weekSummary,
                    emptyText = stringResource(if (sessions.isEmpty()) R.string.insights_empty else R.string.insights_empty_week),
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .spotlightTarget("stats.recent"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.recent_sessions),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (hasMore) TextButton(onClick = onSeeAll) { Text(stringResource(R.string.see_all)) }
            }
        }

        if (recent.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_sessions_yet),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(recent, key = { it.id }) { session ->
                // The newest session is part of the tour's "Recent sessions" highlight.
                val target = if (session.id == recent.first().id) Modifier.spotlightTarget("stats.recentFirst") else Modifier
                Box(modifier = target) {
                    SessionCard(session = session, onClick = { onSessionClick(session) })
                }
            }
            item {
                Text(
                    stringResource(R.string.tap_session_hint),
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

        val rows = weeks.maxOfOrNull { it.size } ?: 0
        Column {
            // Drawn in one go rather than as a separate tappable box per day: building well
            // over a hundred little boxes each time the grid scrolled into view made scrolling
            // the Stats screen stutter. Columns are weeks, rows are days.
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cell * rows + gap * (rows - 1).coerceAtLeast(0))
                    .pointerInput(weeks) {
                        detectTapGestures { pos ->
                            val stride = (cell + gap).toPx()
                            val column = (pos.x / stride).toInt()
                            val row = (pos.y / stride).toInt()
                            // Taps in the gaps between cells don't count.
                            val inCell = pos.x - column * stride <= cell.toPx() && pos.y - row * stride <= cell.toPx()
                            val day = weeks.getOrNull(column)?.getOrNull(row)
                            if (inCell && day != null && !day.isFuture) selected = day
                        }
                    },
            ) {
                val cellPx = cell.toPx()
                val stride = (cell + gap).toPx()
                val corner = CornerRadius(cellPx * 0.28f)
                weeks.forEachIndexed { column, week ->
                    week.forEachIndexed { row, day ->
                        if (!day.isFuture) {
                            drawRoundRect(
                                color = levels[levelOf(day.seconds)],
                                topLeft = Offset(column * stride, row * stride),
                                size = Size(cellPx, cellPx),
                                cornerRadius = corner,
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
                                month.getDisplayName(TextStyle.SHORT, currentLocale()),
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
            text = selected?.let { stringResource(R.string.day_detail, it.date.format(DateTimeFormatter.ofPattern("EEE d MMM", currentLocale())), formatDurationShort(it.seconds)) }
                ?: stringResource(R.string.tap_day_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(stringResource(R.string.less), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Text(stringResource(R.string.more), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---- Weekly snapshot --------------------------------------------------------------------

/**
 * One page per week, from the week of your first session up to this one (shown first).
 * Swipe — or use the arrows — to browse earlier and later weeks.
 */
@Composable
private fun WeeklySnapshot(dailyTotals: Map<LocalDate, Long>, onWeekShown: (LocalDate) -> Unit) {
    val reportWeek by rememberUpdatedState(onWeekShown)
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
        var showPicker by rememberSaveable { mutableStateOf(false) }
        // Tell the insights which week has settled into view (not every page swiped past).
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collect { reportWeek(weekAt(it)) }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(page - 1) } },
                enabled = page > 0,
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_week)) }
            // Tap the week to pick one from a wheel — much quicker than swiping far back.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = stringResource(R.string.choose_week)) { showPicker = true }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    weekLabel(weekAt(page), currentWeek, today),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
                enabled = page < weekCount - 1,
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_week)) }
        }

        Spacer(modifier = Modifier.height(8.dp))

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth(), pageSpacing = 16.dp) { index ->
            WeekPage(
                weekStart = weekAt(index),
                dailyTotals = dailyTotals,
                todayIndex = if (weekAt(index) == currentWeek) today.dayOfWeek.value - 1 else null,
            )
        }

        if (showPicker) {
            WeekPickerSheet(
                weekCount = weekCount,
                initial = page,
                label = { weekLabel(weekAt(it), currentWeek, today) },
                total = { index -> (0L until 7L).sumOf { dailyTotals[weekAt(index).plusDays(it)] ?: 0L } },
                onPicked = { target ->
                    showPicker = false
                    scope.launch {
                        // Glide to nearby weeks; jump straight to far ones.
                        if (kotlin.math.abs(target - pagerState.currentPage) <= 3) pagerState.animateScrollToPage(target)
                        else pagerState.scrollToPage(target)
                    }
                },
                onDismiss = { showPicker = false },
            )
        }
    }
}

private val WHEEL_ITEM_HEIGHT = 48.dp

private object KeepScroll : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = available
    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available
}
private const val WHEEL_VISIBLE_ITEMS = 5

/** Index of the wheel row nearest the middle band right now. */
private fun LazyListState.centeredIndex(): Int {
    val info = layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - center) }?.index ?: firstVisibleItemIndex
}

/**
 * A vertical scroll wheel of every week, oldest at the top: flick to go back months at a
 * time, it snaps to the week in the middle band (with a tick for each one passed), and each
 * row shows that week's total so busy weeks are easy to spot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekPickerSheet(
    weekCount: Int,
    initial: Int,
    label: @Composable (Int) -> String,
    total: (Int) -> Long,
    onPicked: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // With a padding of two rows above and below, scrolling to a row puts it in the middle.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val centered by remember { derivedStateOf { listState.centeredIndex() } }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var lastTick by remember { mutableStateOf(initial) }
    LaunchedEffect(centered) {
        if (centered != lastTick) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            lastTick = centered
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Text(
            stringResource(R.string.choose_week),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WHEEL_ITEM_HEIGHT * WHEEL_VISIBLE_ITEMS),
        ) {
            // The selection band.
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(WHEEL_ITEM_HEIGHT)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            )
            val itemHeightPx = with(LocalDensity.current) { WHEEL_ITEM_HEIGHT.toPx() }
            LazyColumn(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = WHEEL_ITEM_HEIGHT * (WHEEL_VISIBLE_ITEMS / 2)),
                // Keeps any leftover scroll at either end, so flicking hard to the oldest week
                // doesn't carry on into the sheet and close it.
                modifier = Modifier.fillMaxSize().nestedScroll(KeepScroll),
            ) {
                items(weekCount) { index ->
                    val isCentered = index == centered
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WHEEL_ITEM_HEIGHT)
                            // Rows fade and shrink away from the middle, like a drum. Read while
                            // drawing, so scrolling doesn't rebuild the rows.
                            .graphicsLayer {
                                val info = listState.layoutInfo
                                val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                                val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                                val distance = item?.let { kotlin.math.abs(it.offset + it.size / 2f - center) / itemHeightPx } ?: 2f
                                alpha = (1f - distance * 0.3f).coerceIn(0.25f, 1f)
                                val scale = (1f - distance * 0.07f).coerceIn(0.8f, 1f)
                                scaleX = scale
                                scaleY = scale
                            }
                            .clickable { scope.launch { listState.animateScrollToItem(index) } }
                            .padding(horizontal = 36.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label(index),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCentered) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            formatDurationShort(total(index)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isCentered) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { onPicked(weekCount - 1) }) { Text(stringResource(R.string.this_week)) }
            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = { onPicked(centered) }) {
                Text(stringResource(R.string.week_picker_go), modifier = Modifier.padding(horizontal = 12.dp))
            }
        }
    }
}

private const val MAX_WEEKS = 520

@Composable
private fun weekLabel(weekStart: LocalDate, currentWeek: LocalDate, today: LocalDate): String {
    if (weekStart == currentWeek) return stringResource(R.string.this_week)
    if (weekStart == currentWeek.minusWeeks(1)) return stringResource(R.string.last_week)
    val end = weekStart.plusDays(6)
    val startPattern = if (weekStart.month == end.month) "d" else "d MMM"
    val endPattern = if (end.year == today.year) "d MMM" else "d MMM yyyy"
    val locale = currentLocale()
    return stringResource(
        R.string.week_range,
        weekStart.format(DateTimeFormatter.ofPattern(startPattern, locale)),
        end.format(DateTimeFormatter.ofPattern(endPattern, locale)),
    )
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
            Text(stringResource(R.string.focused_lower), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.weight(1f))
            if (previousTotal > 0) {
                val change = ((total - previousTotal) * 100.0 / previousTotal).roundToInt()
                Text(
                    text = stringResource(R.string.change_vs_week_before, change),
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
                        DayOfWeek.of(index + 1).getDisplayName(TextStyle.SHORT, currentLocale()),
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
private fun Insights(summary: StatsSummary, emptyText: String) {
    if (summary.sessionCount == 0) {
        Text(
            emptyText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    val tiles = listOf(
        stringResource(R.string.avg_session) to formatDurationShort(summary.averageSessionSeconds),
        stringResource(R.string.longest) to formatDurationShort(summary.longestSessionSeconds),
        stringResource(R.string.avg_pickups) to "%.1f".format(summary.averagePickups),
        stringResource(R.string.sessions) to "${summary.sessionCount}",
        stringResource(R.string.best_day) to (summary.bestWeekday?.getDisplayName(TextStyle.FULL, currentLocale()) ?: "—"),
        stringResource(R.string.peak_hour) to (summary.peakHour?.let { formatHourRange(it) } ?: "—"),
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
                                // Long values ("10 pm–11 pm", "Wednesday") step down a size
                                // rather than getting cut off.
                                style = if (value.length > 8) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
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
    Text(stringResource(R.string.time_by_category), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(12.dp))

    val maxCategory = summary.categoryTotals.maxOfOrNull { it.seconds }?.coerceAtLeast(1) ?: 1
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        summary.categoryTotals.forEach { total ->
            val color = categoryColor(total.category, scheme)
            Column {
                Row {
                    Text(
                        total.category.displayLabelOrUncategorized(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.category_total, formatDurationShort(total.seconds), total.sessions),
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
@Composable
private fun formatBarLabel(seconds: Long): String {
    val minutes = (seconds / 60).toInt()
    return when {
        minutes < 60 -> stringResource(R.string.duration_m, minutes)
        minutes < 600 && minutes % 60 != 0 -> stringResource(R.string.duration_h_decimal, minutes / 60.0)
        else -> stringResource(R.string.duration_h, minutes / 60)
    }
}

/** "8 AM–9 AM", or "08:00–09:00" when the phone uses 24-hour time. */
@Composable
private fun formatHourRange(hour: Int): String {
    val pattern = if (android.text.format.DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h a"
    val formatter = DateTimeFormatter.ofPattern(pattern, currentLocale())
    return stringResource(
        R.string.hour_range,
        java.time.LocalTime.of(hour, 0).format(formatter),
        java.time.LocalTime.of((hour + 1) % 24, 0).format(formatter),
    )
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

@Composable
private fun SessionCard(session: SessionRecord, onClick: () -> Unit) {
    val color = categoryColor(session.category, MaterialTheme.colorScheme)
    val label = session.category.displayLabelOrUncategorized()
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
                    session.notes?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: stringResource(R.string.session_title, label),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The date gives way (ellipsis) so the pickup count is never pushed off-screen.
                    Text(
                        stringResource(
                            R.string.date_time,
                            started.format(DateTimeFormatter.ofPattern("d MMM", currentLocale())),
                            android.text.format.DateFormat.getTimeFormat(LocalContext.current)
                                .format(java.util.Date(session.startedAtEpochMillis)),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = stringResource(R.string.pickups),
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
                    // The test drive is the one sub-minute "session", so it's shown in seconds.
                    if (session.id == PRACTICE_PREVIEW_SESSION_ID) {
                        stringResource(R.string.duration_s, session.focusedSeconds.toInt())
                    } else {
                        formatDurationShort(session.focusedSeconds)
                    },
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
    val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", currentLocale())

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SubPageHeader(
                title = stringResource(R.string.session_history),
                subtitle = pluralStringResource(R.plurals.session_count, sessions.size, sessions.size),
                onBack = onBack,
            )
        }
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
            Text(stringResource(R.string.edit_session), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                stringResource(
                    R.string.date_time,
                    started.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", currentLocale())),
                    android.text.format.DateFormat.getTimeFormat(LocalContext.current)
                        .format(java.util.Date(session.startedAtEpochMillis)),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))
            Text(stringResource(R.string.category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { option ->
                    FilterChip(
                        selected = option == category,
                        onClick = { category = option },
                        label = { Text(option.displayLabel()) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.minutes)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pickupsText,
                    onValueChange = { pickupsText = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.pickups)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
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
                    Text(stringResource(R.string.delete))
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
                    Text(stringResource(R.string.save))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_session_title)) },
            text = { Text(stringResource(R.string.delete_session_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
