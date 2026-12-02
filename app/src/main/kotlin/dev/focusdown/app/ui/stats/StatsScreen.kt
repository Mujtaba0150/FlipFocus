package dev.focusdown.app.ui.stats

import dev.focusdown.app.ui.theme.LocalFirstDayOfWeek
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.text.rememberTextMeasurer
import dev.focusdown.app.ui.components.fitMonthLabels
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import dev.focusdown.app.ui.components.LocalToday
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.runtime.withFrameNanos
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
import dev.focusdown.app.domain.stats.StatsPeriod
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import dev.focusdown.app.data.settings.GridLayout
import dev.focusdown.app.ui.theme.LocalGridLayout
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import dev.focusdown.app.ui.theme.LocalMonthStartColor
import dev.focusdown.app.ui.theme.LocalShowGoalDots
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.FilledTonalIconButton

@Composable
fun StatsRoute(
    modifier: Modifier = Modifier,
    /** Each new value scrolls to the consistency grid (the Grid widget was tapped). */
    gridRequest: Int = 0,
    viewModel: StatsViewModel = viewModel(),
) {
    val savedSummary by viewModel.summary.collectAsState()
    val savedSessions by viewModel.sessions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val goals by viewModel.goals.collectAsState()

    // During the guided tour the test drive is shown as if it were a session — top of Recent
    // sessions and counted in the numbers — but it's never saved and vanishes when the tour ends.
    val preview = LocalSpotlight.current?.practicePreview
    val sessions = remember(savedSessions, preview) { if (preview != null) listOf(preview) + savedSessions else savedSessions }
    val today = LocalToday.current
    val firstDay = LocalFirstDayOfWeek.current
    val previewSummary = remember(sessions, preview, goals, today, firstDay) {
        preview?.let { StatsCalculator.calculate(sessions, today, ZoneId.systemDefault(), goals, firstDay) }
    }
    val summary = previewSummary ?: savedSummary

    val dailyTotals = remember(sessions) { StatsCalculator.dailyTotals(sessions, ZoneId.systemDefault()) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = editingId?.let { id -> sessions.firstOrNull { it.id == id } }

    BackHandler(enabled = showHistory) { showHistory = false }

    // Scroll positions the guided tour asks for, so each highlighted card is on screen:
    // glide its section to the top of the page.
    val scrollState = rememberScrollState()
    val anchors = remember { mutableMapOf<String, Int>() }
    suspend fun glideTo(section: String?) {
        scrollState.animateScrollTo(section?.let { anchors[it] } ?: 0, tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }
    SpotlightAction("stats.top") { glideTo(null) }
    SpotlightAction("stats.grid") { glideTo("grid") }
    SpotlightAction("stats.weekly") { glideTo("weekly") }
    SpotlightAction("stats.recent") { glideTo("recent") }

    LaunchedEffect(gridRequest) {
        if (gridRequest == 0) return@LaunchedEffect
        showHistory = false
        // The grid's position is known once the page has been laid out.
        repeat(60) { if (anchors["grid"] == null) withFrameNanos { } }
        glideTo("grid")
    }

    if (showHistory) {
        HistoryScreen(
            modifier = modifier,
            sessions = sessions,
            onBack = { showHistory = false },
            onSessionClick = { editingId = it.id },
        )
    } else {
        val entries = remember(sessions) { sessions.toEntries() }
        StatsOverview(
            modifier = modifier,
            summary = summary,
            goalsSet = goals.isSet,
            dailyTotals = dailyTotals,
            sessions = sessions,
            scrollState = scrollState,
            anchors = anchors,
            recent = entries.take(RECENT_COUNT),
            hasMore = entries.size > RECENT_COUNT,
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

private const val RECENT_COUNT = 4

/** Id of the test drive's preview row — never a real (database) session id. */
const val PRACTICE_PREVIEW_SESSION_ID = -1L

private val BAR_MAX_HEIGHT = 100.dp

@Composable
private fun StatsOverview(
    modifier: Modifier,
    summary: StatsSummary,
    /** With goals set, the top row gains a goal streak card and Today shows progress. */
    goalsSet: Boolean,
    dailyTotals: Map<LocalDate, Long>,
    sessions: List<SessionRecord>,
    scrollState: ScrollState,
    /** Where each tour section starts, in scroll pixels. */
    anchors: MutableMap<String, Int>,
    recent: List<SessionEntry>,
    hasMore: Boolean,
    onSeeAll: () -> Unit,
    onSessionClick: (SessionRecord) -> Unit,
) {
    // The insights follow the week the weekly snapshot is showing.
    val today = LocalToday.current
    val firstDay = LocalFirstDayOfWeek.current
    var periodName by rememberSaveable { mutableStateOf(StatsPeriod.WEEK.name) }
    val period = StatsPeriod.valueOf(periodName)
    // Starts again on the current period when the first day of the week changes.
    var shownStartDay by rememberSaveable(firstDay) { mutableStateOf(StatsCalculator.periodStart(today, period, firstDay).toEpochDay()) }
    val shownStart = LocalDate.ofEpochDay(shownStartDay)
    val zone = remember { ZoneId.systemDefault() }
    val periodSessions = remember(sessions, shownStart, period) {
        StatsCalculator.sessionsIn(sessions, shownStart, StatsCalculator.periodEnd(shownStart, period), zone)
    }
    val periodSummary = remember(periodSessions, today) { StatsCalculator.calculate(periodSessions, today, zone) }
    // A day opened from the consistency grid, for the snapshot to jump to.
    var jumpTo by remember { mutableStateOf<LocalDate?>(null) }
    val scope = rememberCoroutineScope()

    // A plain scrolling column rather than a lazy list: the page is a dozen fixed items, and a
    // lazy list threw away each card scrolled off screen and rebuilt it (and its cached
    // drawing) when it scrolled back — which is what made scrolling the Stats screen stutter.
    val padding = with(LocalDensity.current) { 24.dp.roundToPx() }
    fun Modifier.anchor(section: String) = onPlaced { anchors[section] = (it.positionInParent().y.toInt() - padding).coerceAtLeast(0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        run {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ScreenTitle(stringResource(R.string.tab_stats)) }
        }

        run {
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
                    label = stringResource(if (goalsSet) R.string.streak_short else R.string.day_streak),
                    footnote = stringResource(R.string.best_streak, summary.bestStreakDays),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    compact = goalsSet,
                )
                if (goalsSet) {
                    HeroStat(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Flag,
                        value = "${summary.currentGoalStreakDays}",
                        label = stringResource(R.string.goal_streak_short),
                        footnote = stringResource(R.string.best_streak, summary.bestGoalStreakDays),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        compact = true,
                    )
                }
                val goal = summary.todayGoalSeconds
                HeroStat(
                    // The widest number on the row, so the widest card.
                    modifier = Modifier.weight(if (goalsSet) 1.4f else 1f),
                    icon = Icons.Filled.Today,
                    value = formatDurationShort(summary.todaySeconds),
                    label = if (goal > 0) stringResource(R.string.today_of_goal, formatDurationShort(goal)) else stringResource(R.string.today),
                    footnote = stringResource(R.string.this_week_footnote, formatDurationShort(summary.thisWeekSeconds)),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    progress = if (goal > 0) (summary.todaySeconds.toFloat() / goal).coerceIn(0f, 1f) else null,
                    compact = goalsSet,
                )
            }
        }

        run {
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
                    footnote = stringResource(R.string.daily_average, formatDurationShort(summary.thisMonthSeconds / today.dayOfMonth)),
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

        run {
            Box(modifier = Modifier.anchor("grid").spotlightTarget("stats.grid")) {
                StatsCard(title = stringResource(R.string.consistency_grid)) {
                    ConsistencyGrid(
                        summary.heatmapWeeks,
                        sessions,
                        // Show that day in the snapshot below, and scroll down to it.
                        onOpenDay = { date ->
                            periodName = StatsPeriod.DAY.name
                            shownStartDay = date.toEpochDay()
                            jumpTo = date
                            scope.launch { scrollState.animateScrollTo(anchors["weekly"] ?: 0, tween(550, easing = FastOutSlowInEasing)) }
                        },
                    )
                }
            }
        }

        // One card: the day/week/month chosen at the top drives the chart and the insights.
        Box(modifier = Modifier.anchor("weekly")) {
            StatsCard(title = stringResource(R.string.snapshot)) {
                Column(modifier = Modifier.spotlightTarget("stats.weekly")) {
                    PeriodFilter(period) { picked ->
                        periodName = picked.name
                        shownStartDay = StatsCalculator.periodStart(today, picked, firstDay).toEpochDay()
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PeriodSnapshot(
                        period,
                        dailyTotals,
                        sessions,
                        onShown = { shownStartDay = it.toEpochDay() },
                        jumpTo = jumpTo,
                        onJumped = { jumpTo = null },
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.insights), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Insights(
                    periodSummary,
                    emptyText = stringResource(
                        when {
                            sessions.isEmpty() -> R.string.insights_empty
                            period == StatsPeriod.DAY -> R.string.insights_empty_day
                            period == StatsPeriod.MONTH -> R.string.insights_empty_month
                            else -> R.string.insights_empty_week
                        },
                    ),
                    // A best weekday means nothing for one day; show when it started instead.
                    firstSessionMillis = if (period == StatsPeriod.DAY) periodSessions.minOfOrNull { it.startedAtEpochMillis } else null,
                )
            }
        }

        run {
            Row(
                modifier = Modifier
                    .anchor("recent")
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
            run {
                Text(
                    stringResource(R.string.no_sessions_yet),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            recent.forEach { entry ->
                key(entry.key) {
                    // The newest session is part of the tour's "Recent sessions" highlight.
                    val target = if (entry.key == recent.first().key) Modifier.spotlightTarget("stats.recentFirst") else Modifier
                    Box(modifier = target) {
                        SessionEntryCard(entry, onSessionClick)
                    }
                }
            }
            run {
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
    /** Shown as a bar in place of [footnote], e.g. today's progress toward the goal. */
    progress: Float? = null,
    /** Three cards to a row: less padding and smaller text. */
    compact: Boolean = false,
) {
    // Every card has the same three single-line texts, and fills the row's height, so all
    // four cards are exactly the same size whatever their numbers are.
    Surface(modifier = modifier.fillMaxHeight(), shape = RoundedCornerShape(28.dp), color = container, contentColor = content) {
        Column(modifier = Modifier.padding(if (compact) 14.dp else 20.dp)) {
            Box(
                modifier = Modifier
                    .size(if (compact) 36.dp else 44.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null)
            }
            Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
            Text(
                value,
                style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
            )
            Text(
                label,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (progress != null) {
                // Same height as a footnote line, so the cards in a row still match.
                Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.CenterStart) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = content,
                        trackColor = content.copy(alpha = 0.2f),
                        drawStopIndicator = {},
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )
                }
            } else {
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
}

@Composable
private fun StatsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        // Rendered once into its own cached texture, which scrolling then just moves. Without
        // this every scroll frame re-drew everything on the card — hundreds of squares for
        // the year grid — and that redraw alone took ~12ms a frame on a budget phone.
        modifier = Modifier.fillMaxWidth().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

// ---- Consistency grid -------------------------------------------------------------------

/**
 * The last 12 months as rows, one square per day of the month (columns 1..31). The squares
 * are true squares; the rows are spaced out just enough for each month's name to fit.
 */
@Composable
private fun YearInPixels(
    weeks: List<List<HeatmapDay>>,
    width: Dp,
    colorOf: (HeatmapDay) -> Color,
    decorate: DecorateSquare,
    selected: HeatmapDay?,
    selectedOutline: Color,
    onSelect: SquareTapped,
) {
    val today = LocalToday.current
    val byDate = remember(weeks) { weeks.flatten().associateBy { it.date } }
    val months = remember(today) { (11 downTo 0).map { today.withDayOfMonth(1).minusMonths(it.toLong()) } }
    val canvas = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val gap = 2.dp
    val cellWidth = (width - LABEL_WIDTH - gap * 30) / 31
    val cellHeight = cellWidth
    // Each row is at least as tall as a line of label text; the square sits in its middle.
    val rowHeight = maxOf(cellWidth + gap, 13.dp)
    val locale = currentLocale()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp)

    Column {
    // Day numbers along the top, centred over their columns.
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            listOf(1, 10, 20, 31).forEach {
                Text("$it", style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, softWrap = false)
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val stride = (cellWidth + gap).toPx()
        val start = LABEL_WIDTH.toPx()
        layout(constraints.maxWidth, placeables.maxOfOrNull { it.height } ?: 0) {
            listOf(1, 10, 20, 31).forEachIndexed { k, day ->
                val center = start + stride * (day - 1) + cellWidth.toPx() / 2f
                placeables[k].place((center - placeables[k].width / 2f).roundToInt(), 0)
            }
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
    Row {
        Column(modifier = Modifier.width(LABEL_WIDTH)) {
            months.forEach { month ->
                Box(modifier = Modifier.height(rowHeight), contentAlignment = Alignment.CenterStart) {
                    Text(
                        month.month.getDisplayName(TextStyle.SHORT, locale),
                        style = labelStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                    )
                }
            }
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(rowHeight * months.size)
                .onGloballyPositioned { canvas[0] = it }
                .pointerInput(months, byDate) {
                    detectTapGestures { pos ->
                        val strideX = (cellWidth + gap).toPx()
                        val strideY = rowHeight.toPx()
                        val column = (pos.x / strideX).toInt()
                        val row = (pos.y / strideY).toInt()
                        val month = months.getOrNull(row) ?: return@detectTapGestures
                        if (column >= month.lengthOfMonth()) return@detectTapGestures
                        val date = month.plusDays(column.toLong())
                        val day = byDate[date] ?: HeatmapDay(date, 0, date.isAfter(today))
                        val top = row * strideY + (strideY - cellHeight.toPx()) / 2f
                        val square = Rect(column * strideX, top, column * strideX + cellWidth.toPx(), top + cellHeight.toPx())
                        if (!day.isFuture) canvas[0]?.let { onSelect(day, it, square) }
                    }
                },
        ) {
            val w = cellWidth.toPx()
            val h = cellHeight.toPx()
            val strideX = (cellWidth + gap).toPx()
            val strideY = rowHeight.toPx()
            val inset = (strideY - h) / 2f
            val corner = CornerRadius(minOf(w, h) * 0.3f)
            months.forEachIndexed { row, month ->
                for (d in 0 until month.lengthOfMonth()) {
                    val date = month.plusDays(d.toLong())
                    if (date.isAfter(today)) break
                    val day = byDate[date] ?: HeatmapDay(date, 0, false)
                    val topLeft = Offset(d * strideX, row * strideY + inset)
                    drawRoundRect(colorOf(day), topLeft, Size(w, h), corner)
                    decorate(day, topLeft, Size(w, h))
                    if (day.date == selected?.date) {
                        drawRoundRect(selectedOutline, topLeft, Size(w, h), corner, style = Stroke(width = 1.dp.toPx()))
                    }
                }
            }
        }
    }
    }
}

/**
 * The last 12 months as small calendars, four to a row: a column per weekday, each week
 * of the month a row, so weekdays line up like a wall calendar.
 */
@Composable
private fun MonthCalendars(
    weeks: List<List<HeatmapDay>>,
    width: Dp,
    colorOf: (HeatmapDay) -> Color,
    decorate: DecorateSquare,
    selected: HeatmapDay?,
    selectedOutline: Color,
    onSelect: SquareTapped,
) {
    val today = LocalToday.current
    val byDate = remember(weeks) { weeks.flatten().associateBy { it.date } }
    val months = remember(today) { (11 downTo 0).map { today.withDayOfMonth(1).minusMonths(it.toLong()) } }
    val firstDay = LocalFirstDayOfWeek.current
    val monthGap = 10.dp
    val gap = 1.5.dp
    val monthWidth = (width - monthGap * 3) / 4
    val cell = (monthWidth - gap * 6) / 7
    val locale = currentLocale()
    val labelStyle = MaterialTheme.typography.labelSmall

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        months.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(monthGap)) {
                row.forEach { month ->
                    // Where the 1st falls, counting from the first day of the week.
                    val lead = Math.floorMod(month.dayOfWeek.value - firstDay.value, 7)
                    Column(modifier = Modifier.width(monthWidth)) {
                        Text(
                            // The year only where it isn't this one, on that year's first month shown.
                            if (month.year != today.year && (month == months.first() || month.monthValue == 1)) {
                                month.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
                            } else {
                                month.month.getDisplayName(TextStyle.SHORT, locale)
                            },
                            style = labelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val canvas = remember(month) { arrayOfNulls<LayoutCoordinates>(1) }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                // Always six week rows tall, so the calendars in a row line up.
                                .height(cell * 6 + gap * 5)
                                .onGloballyPositioned { canvas[0] = it }
                                .pointerInput(month, byDate) {
                                    detectTapGestures { pos ->
                                        val stride = (cell + gap).toPx()
                                        val index = (pos.y / stride).toInt() * 7 + (pos.x / stride).toInt() - lead
                                        if (index !in 0 until month.lengthOfMonth()) return@detectTapGestures
                                        val date = month.plusDays(index.toLong())
                                        if (date.isAfter(today)) return@detectTapGestures
                                        val slot = index + lead
                                        val square = Rect(Offset((slot % 7) * stride, (slot / 7) * stride), Size(cell.toPx(), cell.toPx()))
                                        canvas[0]?.let { onSelect(byDate[date] ?: HeatmapDay(date, 0, false), it, square) }
                                    }
                                },
                        ) {
                            val c = cell.toPx()
                            val stride = (cell + gap).toPx()
                            val corner = CornerRadius(c * 0.28f)
                            for (d in 0 until month.lengthOfMonth()) {
                                val date = month.plusDays(d.toLong())
                                if (date.isAfter(today)) break
                                val slot = lead + d
                                val topLeft = Offset((slot % 7) * stride, (slot / 7) * stride)
                                val day = byDate[date] ?: HeatmapDay(date, 0, false)
                                drawRoundRect(colorOf(day), topLeft, Size(c, c), corner)
                                decorate(day, topLeft, Size(c, c))
                                if (date == selected?.date) {
                                    drawRoundRect(selectedOutline, topLeft, Size(c, c), corner, style = Stroke(width = 1.dp.toPx()))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One strip of the consistency grid: columns are weeks, rows the days of the week, with each
 * month's label above the column it starts in. Drawn on one Canvas rather than a tappable
 * box per day, which made scrolling the Stats screen stutter.
 */
@Composable
private fun HeatmapStrip(
    weeks: List<List<HeatmapDay>>,
    cell: Dp,
    gap: Dp,
    colorOf: (HeatmapDay) -> Color,
    decorate: DecorateSquare,
    selected: HeatmapDay?,
    selectedOutline: Color,
    /** When set, the 1st of each month gets a ring in this colour. */
    monthStart: Color?,
    onSelect: SquareTapped,
) {
    val canvas = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // Each month gets the longest form of its name that fits, measured; see fitMonthLabels.
    val labelStyle = MaterialTheme.typography.labelSmall
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val locale = currentLocale()
    val monthLabels = remember(weeks, cell, gap, labelStyle, density, locale) {
        val step = (cell + gap).value
        val starts = weeks.indices
            .filter { i -> i == 0 || weeks[i - 1].first().date.month != weeks[i].first().date.month }
            .map { it to weeks[it].first().date.month.getDisplayName(TextStyle.SHORT, locale) }
        fitMonthLabels(starts, step, weeks.size * step - gap.value, spacing = 2f) { text ->
            measurer.measure(text, labelStyle, softWrap = false).size.width / density.density
        }.toMap()
    }
    Column {
    // Each name placed at its column's exact position, as the squares below are drawn: laying
    // them out column by column rounds every column to whole pixels, and that adds up across
    // the strip until the names sit columns away from their months.
    Box(modifier = Modifier.fillMaxWidth()) {
        monthLabels.forEach { (column, label) ->
            Text(
                label,
                style = labelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
                modifier = Modifier.absoluteOffset { IntOffset((column * (cell + gap).toPx()).roundToInt(), 0) },
            )
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
    val rows = weeks.maxOfOrNull { it.size } ?: 0
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(cell * rows + gap * (rows - 1).coerceAtLeast(0))
            .onGloballyPositioned { canvas[0] = it }
            .pointerInput(weeks) {
                detectTapGestures { pos ->
                    // Squares are small, so a tap anywhere in a square's slot (gap included) counts.
                    val stride = (cell + gap).toPx()
                    val column = (pos.x / stride).toInt()
                    val row = (pos.y / stride).toInt()
                    val day = weeks.getOrNull(column)?.getOrNull(row)
                    val square = Rect(Offset(column * stride, row * stride), Size(cell.toPx(), cell.toPx()))
                    if (day != null && !day.isFuture) canvas[0]?.let { onSelect(day, it, square) }
                }
            },
    ) {
        val cellPx = cell.toPx()
        val stride = (cell + gap).toPx()
        val corner = CornerRadius(cellPx * 0.28f)
        weeks.forEachIndexed { column, week ->
            week.forEachIndexed { row, day ->
                if (!day.isFuture) {
                    val topLeft = Offset(column * stride, row * stride)
                    drawRoundRect(colorOf(day), topLeft, Size(cellPx, cellPx), corner)
                    decorate(day, topLeft, Size(cellPx, cellPx))
                    if (monthStart != null && day.date.dayOfMonth == 1) {
                        // A ring just inside the square, so its focus shading still shows.
                        val ring = maxOf(1.dp.toPx(), cellPx * 0.16f)
                        drawRoundRect(
                            monthStart,
                            Offset(topLeft.x + ring / 2f, topLeft.y + ring / 2f),
                            Size(cellPx - ring, cellPx - ring),
                            corner,
                            style = Stroke(width = ring),
                        )
                    }
                    if (day == selected) {
                        drawRoundRect(selectedOutline, topLeft, Size(cellPx, cellPx), corner, style = Stroke(width = 1.5.dp.toPx()))
                    }
                }
            }
        }
    }
    }
}

/** Draws on top of a day's square (the goal mark): the day, and where its square is. */
private typealias DecorateSquare = DrawScope.(HeatmapDay, Offset, Size) -> Unit

/**
 * The goal dot: the accent taken most of the way to black, so it shows on every square. A dark
 * accent (as light themes have) goes further, to stand out as well as on a dark theme's lighter one.
 */
internal fun goalDotColor(accent: Color): Color = lerp(accent, Color.Black, if (accent.luminance() < 0.4f) 0.75f else 0.55f)

/** A grid square was tapped: the day, the canvas it's drawn on, and its square in that canvas. */
private typealias SquareTapped = (HeatmapDay, LayoutCoordinates, Rect) -> Unit

/** Puts the popup centred above the tapped square — or below it when there's no room above. */
private class NextToSquare(private val square: Rect, private val gap: Int, private val minTop: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val centreX = anchorBounds.left + square.center.x
        val x = (centreX - popupContentSize.width / 2f).roundToInt()
            .coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap))
        val above = (anchorBounds.top + square.top).roundToInt() - gap - popupContentSize.height
        val y = if (above >= minTop) above else (anchorBounds.top + square.bottom).roundToInt() + gap
        return IntOffset(x, y)
    }
}

/**
 * A mini insights card for the tapped day: its total, sessions, longest, pickups, when focus
 * started and ended, and time by category. Tapping anywhere else closes it.
 */
@Composable
private fun DayPopup(
    day: HeatmapDay,
    square: Rect,
    sessions: List<SessionRecord>,
    onDismiss: () -> Unit,
    /** Opens the day in the snapshot's Day view; no button when null (e.g. the settings preview). */
    onOpenDay: ((LocalDate) -> Unit)?,
) {
    val density = LocalDensity.current
    val zone = remember { ZoneId.systemDefault() }
    val daySessions = remember(sessions, day.date) { StatsCalculator.sessionsIn(sessions, day.date, day.date.plusDays(1), zone) }
    val gap = with(density) { 8.dp.roundToPx() }
    val minTop = with(density) { 96.dp.roundToPx() }
    val provider = remember(square, gap, minTop) { NextToSquare(square, gap, minTop) }
    val locale = currentLocale()
    val timeFormat = android.text.format.DateFormat.getTimeFormat(LocalContext.current)
    val scheme = MaterialTheme.colorScheme

    // Whole minutes throughout, with the rounding shared out so the categories always add up
    // to the total shown (rounding each one down on its own came up a few minutes short).
    val totalSeconds = if (daySessions.isNotEmpty()) daySessions.sumOf { it.focusedSeconds } else day.seconds
    val categories = remember(daySessions) {
        val totals = daySessions.groupBy { it.category }
            .map { (category, list) -> category to list.sumOf { it.focusedSeconds } }
            .sortedByDescending { it.second }
        totals.map { it.first }.zip(apportionMinutes(totals.map { it.second }))
    }
    val totalMinutes = if (categories.isNotEmpty()) categories.sumOf { it.second } else Math.round(totalSeconds / 60.0)

    // Focusable, so a tap outside only closes it rather than also pressing what's underneath.
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnClickOutside = true),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = scheme.surfaceContainerHighest,
            tonalElevation = 3.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.width(264.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            day.date.format(DateTimeFormatter.ofPattern(if (day.date.year == LocalDate.now().year) "EEEE d MMMM" else "EEEE d MMMM yyyy", locale)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            if (totalMinutes > 0) stringResource(R.string.focused_amount, formatDurationShort(totalMinutes * 60)) else stringResource(R.string.no_focus_that_day),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (totalMinutes > 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (totalMinutes > 0) scheme.primary else scheme.onSurfaceVariant,
                        )
                    }
                    if (onOpenDay != null) {
                        FilledTonalIconButton(
                            onClick = {
                                onDismiss()
                                onOpenDay(day.date)
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.open_day), modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (daySessions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniStat(
                            "${daySessions.size}",
                            stringResource(if (daySessions.size == 1) R.string.mini_session else R.string.mini_sessions),
                            Modifier.weight(1f),
                        )
                        // Rounded to the nearest minute like the total, so one 30m 40s session
                        // reads 31m in both places.
                        MiniStat(
                            formatDurationShort(Math.round(daySessions.maxOf { it.focusedSeconds } / 60.0) * 60),
                            stringResource(R.string.mini_longest),
                            Modifier.weight(1f),
                        )
                        MiniStat("${daySessions.sumOf { it.pickupCount }}", stringResource(R.string.mini_pickups), Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val first = daySessions.minOf { it.startedAtEpochMillis }
                    val last = daySessions.maxOf { it.startedAtEpochMillis + it.focusedSeconds * 1_000L }
                    Text(
                        stringResource(R.string.day_span, timeFormat.format(java.util.Date(first)), timeFormat.format(java.util.Date(last))),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    categories.forEach { (category, minutes) ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor(category, scheme)),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(category.displayLabelOrUncategorized(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text(formatDurationShort(minutes * 60), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                        }
                }
            }
        }
    }
}

/**
 * Rounds [seconds] to whole minutes so the parts add up to the rounded total: each gets its
 * minutes rounded down, then the minutes left over go to the parts that lost the most.
 */
internal fun apportionMinutes(seconds: List<Long>): List<Long> {
    val total = Math.round(seconds.sum() / 60.0)
    val floors = seconds.map { it / 60 }.toMutableList()
    var left = total - floors.sum()
    seconds.indices.sortedByDescending { seconds[it] % 60 }.forEach { i ->
        if (left > 0) {
            floors[i]++
            left--
        }
    }
    return floors
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

private val LABEL_WIDTH = 30.dp
private const val RECENT_WEEKS = 17

/**
 * The consistency grid, in the layout chosen under Settings → Appearance → Grid. Also used
 * there, with sample data, as the live preview.
 */
@Composable
internal fun ConsistencyGrid(
    weeks: List<List<HeatmapDay>>,
    /** The sessions behind [weeks], for the tapped day's popup. */
    sessions: List<SessionRecord> = emptyList(),
    layout: GridLayout = LocalGridLayout.current,
    monthStart: Color? = LocalMonthStartColor.current,
    showGoalDots: Boolean = LocalShowGoalDots.current,
    onOpenDay: ((LocalDate) -> Unit)? = null,
) {
    val shown = remember(weeks, layout) { if (layout == GridLayout.RECENT) weeks.takeLast(RECENT_WEEKS) else weeks }
    val maxSeconds = shown.flatten().maxOfOrNull { it.seconds }?.coerceAtLeast(1) ?: 1
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val accent = MaterialTheme.colorScheme.primary
    val levels = listOf(empty, accent.copy(alpha = 0.3f), accent.copy(alpha = 0.5f), accent.copy(alpha = 0.75f), accent)
    // Cleared when the layout changes, since the picked day may not be in the new one.
    var selected by remember(layout) { mutableStateOf<HeatmapDay?>(null) }
    // Where the tapped square is, relative to the grid, so its popup can sit right by it.
    var square by remember(layout) { mutableStateOf<Rect?>(null) }
    val grid = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val select: SquareTapped = { day, canvas, rect ->
        val gridCoords = grid[0]
        if (gridCoords != null && gridCoords.isAttached && canvas.isAttached) {
            square = rect.translate(gridCoords.localPositionOf(canvas, Offset.Zero))
            selected = day
        }
    }
    val outline = MaterialTheme.colorScheme.onSurface

    fun levelOf(seconds: Long): Int = if (seconds <= 0) 0 else ceil(4.0 * seconds / maxSeconds).toInt().coerceIn(1, 4)
    val colorOf: (HeatmapDay) -> Color = { levels[levelOf(it.seconds)] }
    // Days that met their goal get a dot in a deep shade of the accent, darker than any square.
    val goalDot = goalDotColor(accent)
    val decorate: DecorateSquare = { day, topLeft, size ->
        if (showGoalDots && day.goalMet) {
            drawCircle(goalDot, radius = size.minDimension * 0.2f, center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth().onGloballyPositioned { grid[0] = it }) {
        when (layout) {
            GridLayout.HALF_YEAR -> {
                // The whole year as two half-year strips, older half on top.
                val strips = remember(shown) { shown.chunked((shown.size + 1) / 2) }
                val columns = strips.maxOfOrNull { it.size } ?: 1
                val gap = 2.dp
                val cell = (maxWidth - gap * (columns - 1)) / columns
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    strips.forEach { strip ->
                        HeatmapStrip(strip, cell, gap, colorOf, decorate, selected, outline, monthStart, onSelect = select)
                    }
                }
            }
            GridLayout.YEAR_STRIP, GridLayout.RECENT -> {
                val gap = if (layout == GridLayout.RECENT) 4.dp else 1.dp
                val cell = (maxWidth - gap * (shown.size - 1)) / shown.size
                HeatmapStrip(shown, cell, gap, colorOf, decorate, selected, outline, monthStart, onSelect = select)
            }
            GridLayout.YEAR_IN_PIXELS -> YearInPixels(shown, maxWidth, colorOf, decorate, selected, outline, onSelect = select)
            GridLayout.MONTHS -> MonthCalendars(shown, maxWidth, colorOf, decorate, selected, outline, onSelect = select)
        }
        val day = selected
        val at = square
        if (day != null && at != null) DayPopup(day, at, sessions, onDismiss = { selected = null }, onOpenDay = onOpenDay)
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.tap_day_hint),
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

// ---- Snapshot: day / week / month ---------------------------------------------------------

/** Day | Week | Month: which span the snapshot (chart and insights) covers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodFilter(selected: StatsPeriod, onSelected: (StatsPeriod) -> Unit) {
    val periods = StatsPeriod.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        periods.forEachIndexed { index, period ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onSelected(period) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = periods.size),
            ) {
                Text(
                    stringResource(
                        when (period) {
                            StatsPeriod.DAY -> R.string.period_day
                            StatsPeriod.WEEK -> R.string.period_week
                            StatsPeriod.MONTH -> R.string.period_month
                        },
                    ),
                )
            }
        }
    }
}

private fun maxPeriods(period: StatsPeriod) = when (period) {
    StatsPeriod.DAY -> 3_650
    StatsPeriod.WEEK -> MAX_WEEKS
    StatsPeriod.MONTH -> 120
}

/** "Today" / "Yesterday" / "Wed 12 Nov", the week's label, or "This month" / "October". */
@Composable
private fun periodLabel(start: LocalDate, period: StatsPeriod, today: LocalDate): String {
    val locale = currentLocale()
    return when (period) {
        StatsPeriod.DAY -> when (start) {
            today -> stringResource(R.string.today_label)
            today.minusDays(1) -> stringResource(R.string.yesterday)
            else -> start.format(DateTimeFormatter.ofPattern(if (start.year == today.year) "EEE d MMM" else "EEE d MMM yyyy", locale))
        }
        StatsPeriod.WEEK -> weekLabel(start, StatsCalculator.weekStart(today, LocalFirstDayOfWeek.current), today)
        StatsPeriod.MONTH -> when {
            start == today.withDayOfMonth(1) -> stringResource(R.string.this_month)
            else -> start.format(DateTimeFormatter.ofPattern(if (start.year == today.year) "LLLL" else "LLLL yyyy", locale))
                .replaceFirstChar { it.titlecase(locale) }
        }
    }
}

/**
 * One page per day, week or month, from the one with your first session up to the current
 * one (shown first). Swipe or use the arrows to browse, or tap the label for a wheel.
 */
@Composable
private fun PeriodSnapshot(
    period: StatsPeriod,
    dailyTotals: Map<LocalDate, Long>,
    sessions: List<SessionRecord>,
    onShown: (LocalDate) -> Unit,
    /** Go straight to the period containing this date (then [onJumped] is called). */
    jumpTo: LocalDate? = null,
    onJumped: () -> Unit = {},
) {
    val report by rememberUpdatedState(onShown)
    val today = LocalToday.current
    val firstDay = LocalFirstDayOfWeek.current
    val current = StatsCalculator.periodStart(today, period, firstDay)
    val count = dailyTotals.keys.minOrNull()
        ?.let { StatsCalculator.periodsBetween(it, today, period, firstDay).coerceAtMost(maxPeriods(period)) }
        ?: 1
    fun startAt(page: Int): LocalDate = StatsCalculator.shiftPeriod(current, period, -(count - 1 - page).toLong())

    fun totalOf(start: LocalDate): Long = when (period) {
        StatsPeriod.DAY -> dailyTotals[start] ?: 0L
        StatsPeriod.WEEK -> StatsCalculator.weekByDay(dailyTotals, start).sum()
        StatsPeriod.MONTH -> StatsCalculator.monthByDay(dailyTotals, start).sum()
    }

    // Re-created when the period or the number of pages changes (history loading, an import
    // adding older ones), so it always opens on the current day/week/month.
    key(period, count) {
        val pagerState = rememberPagerState(initialPage = count - 1, pageCount = { count })
        val scope = rememberCoroutineScope()
        val page = pagerState.currentPage
        var showPicker by rememberSaveable { mutableStateOf(false) }
        // Tell the insights which one has settled into view (not every page swiped past).
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collect { report(startAt(it)) }
        }
        LaunchedEffect(jumpTo, pagerState) {
            val target = jumpTo ?: return@LaunchedEffect
            val page = count - StatsCalculator.periodsBetween(target, today, period)
            if (page in 0 until count) pagerState.scrollToPage(page)
            onJumped()
        }

        val (previousLabel, nextLabel, chooseLabel) = when (period) {
            StatsPeriod.DAY -> Triple(R.string.previous_day, R.string.next_day, R.string.choose_day)
            StatsPeriod.WEEK -> Triple(R.string.previous_week, R.string.next_week, R.string.choose_week)
            StatsPeriod.MONTH -> Triple(R.string.previous_month, R.string.next_month, R.string.choose_month)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(page - 1) } },
                enabled = page > 0,
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(previousLabel)) }
            // Tap the label to pick from a wheel — much quicker than swiping far back.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = stringResource(chooseLabel)) { showPicker = true }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    periodLabel(startAt(page), period, today),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
                enabled = page < count - 1,
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(nextLabel)) }
        }

        Spacer(modifier = Modifier.height(8.dp))

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth(), pageSpacing = 16.dp) { index ->
            val start = startAt(index)
            when (period) {
                StatsPeriod.DAY -> DayPage(start, sessions, isToday = start == today)
                StatsPeriod.WEEK -> WeekPage(
                    weekStart = start,
                    dailyTotals = dailyTotals,
                    todayIndex = if (start == current) java.time.temporal.ChronoUnit.DAYS.between(start, today).toInt() else null,
                )
                StatsPeriod.MONTH -> MonthPage(start, dailyTotals, todayIndex = if (start == current) today.dayOfMonth - 1 else null)
            }
        }

        if (showPicker) {
            PeriodPickerSheet(
                count = count,
                initial = page,
                title = stringResource(chooseLabel),
                currentLabel = periodLabel(current, period, today),
                label = { periodLabel(startAt(it), period, today) },
                total = { totalOf(startAt(it)) },
                onPicked = { target ->
                    showPicker = false
                    scope.launch {
                        // Glide to nearby ones; jump straight to far ones.
                        if (kotlin.math.abs(target - pagerState.currentPage) <= 3) pagerState.animateScrollToPage(target)
                        else pagerState.scrollToPage(target)
                    }
                },
                onDismiss = { showPicker = false },
            )
        }
    }
}

/**
 * "2h 10m focused" with the change against the previous day/week/month at the far end — or
 * on its own line underneath when both don't fit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SnapshotHeader(total: Long, previousTotal: Long, changeText: Int) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.align(Alignment.Bottom)) {
            Text(
                formatDurationShort(total),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.focused_lower), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (previousTotal > 0) {
            val change = ((total - previousTotal) * 100.0 / previousTotal).roundToInt()
            Text(
                text = stringResource(changeText, change),
                style = MaterialTheme.typography.labelLarge,
                color = if (change >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Bottom),
            )
        }
    }
}

/** A day, hour by hour. */
@Composable
private fun DayPage(day: LocalDate, sessions: List<SessionRecord>, isToday: Boolean) {
    val zone = remember { ZoneId.systemDefault() }
    val hours = remember(sessions, day) { StatsCalculator.hourlyTotals(sessions, day, zone) }
    val previous = remember(sessions, day) { StatsCalculator.hourlyTotals(sessions, day.minusDays(1), zone).sum() }
    val hourLabel = @Composable { hour: Int -> formatHourShort(hour) }
    val axis = listOf(0, 6, 12, 18).map { it to hourLabel(it) }
    val ranges = (0 until 24).map { formatHourRange(it) }
    Column {
        SnapshotHeader(hours.sum(), previous, R.string.change_vs_day_before)
        Spacer(modifier = Modifier.height(16.dp))
        DenseBarChart(
            values = hours,
            highlight = if (isToday) java.time.LocalTime.now().hour else null,
            axis = axis,
            detail = { i -> ranges[i] },
            hint = stringResource(R.string.tap_hour_hint),
        )
    }
}

/** A month, one bar per day. */
@Composable
private fun MonthPage(monthStart: LocalDate, dailyTotals: Map<LocalDate, Long>, todayIndex: Int?) {
    val days = remember(dailyTotals, monthStart) { StatsCalculator.monthByDay(dailyTotals, monthStart) }
    val previous = remember(dailyTotals, monthStart) { StatsCalculator.monthByDay(dailyTotals, monthStart.minusMonths(1)).sum() }
    val locale = currentLocale()
    val axis = listOf(1, 8, 15, 22, 29).filter { it <= days.size }.map { (it - 1) to "$it" }
    val dayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE d", locale) }
    Column {
        SnapshotHeader(days.sum(), previous, R.string.change_vs_month_before)
        Spacer(modifier = Modifier.height(16.dp))
        DenseBarChart(
            values = days,
            highlight = todayIndex,
            axis = axis,
            detail = { i -> monthStart.plusDays(i.toLong()).format(dayFormat) },
            hint = stringResource(R.string.tap_day_hint),
        )
    }
}

/**
 * Many thin bars (24 hours, or a month's days) drawn on one Canvas rather than as a
 * composable per bar, so it stays cheap to scroll past. Tap a bar for its value.
 */
@Composable
private fun DenseBarChart(
    values: List<Long>,
    highlight: Int?,
    axis: List<Pair<Int, String>>,
    detail: (Int) -> String,
    hint: String,
) {
    var selected by remember(values) { mutableStateOf<Int?>(null) }
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val max = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val n = values.size

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_MAX_HEIGHT)
            .pointerInput(values) {
                detectTapGestures { pos ->
                    val index = (pos.x / (size.width / n.toFloat())).toInt().coerceIn(0, n - 1)
                    selected = if (selected == index) null else index
                }
            },
    ) {
        val slot = size.width / n
        val gap = (slot * 0.28f).coerceAtLeast(2f)
        val barWidth = slot - gap
        val minBar = 4.dp.toPx()
        val corner = CornerRadius(minOf(barWidth / 2f, 4.dp.toPx()))
        values.forEachIndexed { i, v ->
            val h = if (v > 0) (size.height * v / max).coerceAtLeast(minBar * 1.5f) else minBar
            val color = when {
                v == 0L -> empty
                i == selected || i == highlight -> primary
                else -> primary.copy(alpha = 0.55f)
            }
            drawRoundRect(color, Offset(i * slot + gap / 2f, size.height - h), Size(barWidth, h), corner)
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    // Axis labels centred under their bars (kept inside the chart at the edges).
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            axis.forEach { (_, text) ->
                Text(
                    text,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                )
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = constraints.maxWidth
        val slot = width.toFloat() / n
        layout(width, placeables.maxOfOrNull { it.height } ?: 0) {
            placeables.forEachIndexed { k, placeable ->
                val center = slot * (axis[k].first + 0.5f)
                placeable.place((center - placeable.width / 2f).roundToInt().coerceIn(0, (width - placeable.width).coerceAtLeast(0)), 0)
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        selected?.let { stringResource(R.string.day_detail, detail(it), formatDurationShort(values[it])) } ?: hint,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "6 am" / "18:00" — an hour on the day chart's axis, following the phone's 12/24-hour setting. */
@Composable
private fun formatHourShort(hour: Int): String {
    val pattern = if (android.text.format.DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h a"
    return java.time.LocalTime.of(hour, 0).format(DateTimeFormatter.ofPattern(pattern, currentLocale()))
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
 * A vertical scroll wheel of every day, week or month, oldest at the top: flick to go far
 * back at once, it snaps to the one in the middle band (with a tick for each one passed), and
 * each row shows its total so busy ones are easy to spot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodPickerSheet(
    count: Int,
    initial: Int,
    title: String,
    /** "Today" / "This week" / "This month": the button that jumps back to the current one. */
    currentLabel: String,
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
            title,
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
                items(count) { index ->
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
            TextButton(onClick = { onPicked(count - 1) }) { Text(currentLabel) }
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
        SnapshotHeader(total, previousTotal, R.string.change_vs_week_before)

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
                        weekStart.plusDays(index.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, currentLocale()),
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
private fun Insights(summary: StatsSummary, emptyText: String, firstSessionMillis: Long? = null) {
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
        if (firstSessionMillis != null) {
            stringResource(R.string.first_session) to android.text.format.DateFormat.getTimeFormat(LocalContext.current).format(java.util.Date(firstSessionMillis))
        } else {
            stringResource(R.string.best_day) to (summary.bestWeekday?.getDisplayName(TextStyle.FULL, currentLocale()) ?: "—")
        },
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

/** A row of the session lists: one session, or a Pomodoro's rounds as one. */
internal sealed interface SessionEntry {
    val key: String

    data class Single(val session: SessionRecord) : SessionEntry {
        override val key get() = "s${session.id}"
    }

    /** [rounds] newest first, as the lists are. */
    data class Pomodoro(val rounds: List<SessionRecord>) : SessionEntry {
        override val key get() = "p${rounds.first().pomodoroId}"
    }
}

/** Groups each Pomodoro's rounds (newest-first [this]) into one entry, where its newest round was. */
internal fun List<SessionRecord>.toEntries(): List<SessionEntry> {
    val byPomodoro = filter { it.pomodoroId != null }.groupBy { it.pomodoroId }
    val seen = HashSet<Long>()
    return mapNotNull { session ->
        val id = session.pomodoroId
        when {
            id == null -> SessionEntry.Single(session)
            !seen.add(id) -> null
            else -> byPomodoro.getValue(id).let { if (it.size == 1) SessionEntry.Single(session) else SessionEntry.Pomodoro(it) }
        }
    }
}

@Composable
private fun SessionEntryCard(entry: SessionEntry, onSessionClick: (SessionRecord) -> Unit) {
    when (entry) {
        is SessionEntry.Single -> SessionCard(session = entry.session, onClick = { onSessionClick(entry.session) })
        is SessionEntry.Pomodoro -> PomodoroCard(entry.rounds, onSessionClick)
    }
}

/**
 * A Pomodoro's rounds as one card: total focus, rounds and pickups. A tap opens it to show each
 * round, which opens for editing like any session.
 */
@Composable
private fun PomodoroCard(rounds: List<SessionRecord>, onSessionClick: (SessionRecord) -> Unit) {
    var expanded by rememberSaveable(rounds.first().pomodoroId) { mutableStateOf(false) }
    val first = rounds.last()
    val color = categoryColor(first.category, MaterialTheme.colorScheme)
    val label = first.category.displayLabelOrUncategorized()
    val started = Instant.ofEpochMilli(first.startedAtEpochMillis).atZone(ZoneId.systemDefault())

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = { expanded = !expanded },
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pluralStringResource(R.plurals.pomodoro_card_title, rounds.size, rounds.size),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = stringResource(if (expanded) R.string.pomodoro_card_hide_rounds else R.string.pomodoro_card_show_rounds),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(
                                R.string.date_time,
                                started.format(DateTimeFormatter.ofPattern("d MMM", currentLocale())),
                                android.text.format.DateFormat.getTimeFormat(LocalContext.current)
                                    .format(java.util.Date(first.startedAtEpochMillis)),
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
                            "${rounds.sumOf { it.pickupCount }}",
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
                        formatDurationShort(rounds.sumOf { it.focusedSeconds }),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = color,
                        maxLines = 1,
                    )
                }
            }
        }
        if (expanded) {
            // Oldest first, numbered as they were run; set in so they read as part of the card.
            rounds.asReversed().forEachIndexed { index, round ->
                Box(modifier = Modifier.padding(start = 24.dp)) {
                    SessionCard(
                        session = round,
                        onClick = { onSessionClick(round) },
                        title = stringResource(R.string.pomodoro_card_round, index + 1),
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: SessionRecord, onClick: () -> Unit, title: String? = null) {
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
                    title ?: session.notes?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: stringResource(R.string.session_title, label),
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
            items(monthSessions.toEntries(), key = { it.key }) { entry ->
                SessionEntryCard(entry, onSessionClick)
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
