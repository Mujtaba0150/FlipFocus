package dev.focusdown.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Rect.Companion.Zero
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.focusdown.app.R
import dev.focusdown.app.domain.model.SessionRecord
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.geometry.RoundRect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.FastOutLinearInEasing
import kotlin.math.roundToInt

/**
 * One step of the guided tour.
 *
 * @param targets element keys registered with [spotlightTarget]; several are merged into one highlight.
 * @param screen if set, the tour switches to that screen (see [SpotlightController.navigate]) first.
 * @param action if set, a screen-registered action (see [SpotlightAction]) runs first, e.g. to
 *   scroll a list so the element is on screen.
 * @param testDrive this step offers the practice session; its button starts it instead of "Next".
 */
data class SpotlightStep(
    val targets: List<String>,
    @StringRes val title: Int,
    @StringRes val body: Int,
    val screen: String? = null,
    val action: String? = null,
    val testDrive: Boolean = false,
)

data class SpotlightTour(val id: String, val steps: List<SpotlightStep>)

/** The one guided tour, shown after the intro. Stored once seen, so keep the id stable. */
const val TOUR_APP = "app"

/**
 * Runs the guided tour: knows where every highlightable element is (in root coordinates),
 * which step is showing, and how to reach other screens. Provided once at the root via
 * [LocalSpotlight]; screens only tag elements ([spotlightTarget]) and expose actions.
 */
class SpotlightController(private val markSeen: (String) -> Unit) {
    internal val bounds = mutableStateMapOf<String, Rect>()
    @OptIn(ExperimentalFoundationApi::class)
    internal val bringIntoView = mutableMapOf<String, BringIntoViewRequester>()
    internal val actions = mutableMapOf<String, suspend () -> Unit>()

    var seen: Set<String> by mutableStateOf(emptySet())
    var active: SpotlightTour? by mutableStateOf(null)
        private set
    internal var stepIndex by mutableIntStateOf(0)

    /** Hidden while the practice session runs, so the real session screen is usable. */
    var paused by mutableStateOf(false)
        private set

    /** The test drive's result, shown on the Stats screen until the tour ends. Never saved. */
    var practicePreview: SessionRecord? by mutableStateOf(null)
        private set

    /** Switches to a screen by name; set by whoever owns navigation. */
    var navigate: (String) -> Unit = {}

    /** Starts the practice session; set by whoever owns the timer. */
    var startPractice: () -> Unit = {}

    fun start(tour: SpotlightTour) {
        if (active != null || tour.id in seen) return
        stepIndex = 0
        paused = false
        practicePreview = null
        active = tour
    }

    internal fun next() {
        val tour = active ?: return
        if (stepIndex >= tour.steps.lastIndex) finish() else stepIndex += 1
    }

    internal fun beginPractice() {
        paused = true
        startPractice()
    }

    /**
     * Called when the practice session is over. [preview] is null if it didn't complete (it was
     * cancelled while waiting for the flip) — the test can't be skipped on its own, so the tour
     * simply comes back to the test step.
     */
    fun practiceEnded(preview: SessionRecord?) {
        if (!paused) return
        paused = false
        if (preview != null) {
            practicePreview = preview
            next()
        }
    }

    internal fun finish() {
        val tour = active ?: return
        active = null
        paused = false
        practicePreview = null
        seen = seen + tour.id
        markSeen(tour.id)
    }
}

val LocalSpotlight = staticCompositionLocalOf<SpotlightController?> { null }

/**
 * Marks this element as a spotlight target called [key]. It can also scroll itself into view
 * (inside any scrolling parent) when its tour step comes up.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.spotlightTarget(key: String): Modifier {
    val controller = LocalSpotlight.current ?: return this
    val requester = remember { BringIntoViewRequester() }
    DisposableEffect(key) {
        controller.bringIntoView[key] = requester
        onDispose {
            controller.bounds.remove(key)
            controller.bringIntoView.remove(key)
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onGloballyPositioned { controller.bounds[key] = it.boundsInRoot() }
}

/**
 * Scrolls item [index] to the top of the list in one even glide. Unlike `animateScrollToItem`,
 * which jumps the last stretch when the item hasn't been laid out yet, this estimates the
 * distance from the rows on screen, glides it, then eases out any small error.
 */
suspend fun LazyListState.glideToItem(index: Int, durationMillis: Int = 550) {
    fun offsetOf() = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.offset
    val distance = offsetOf()?.toFloat() ?: run {
        val visible = layoutInfo.visibleItemsInfo
        val first = visible.firstOrNull() ?: return scrollToItem(index)
        val averageHeight = visible.map { it.size }.average().toFloat()
        first.offset + (index - first.index) * averageHeight
    }
    animateScrollBy(distance, tween(durationMillis, easing = FastOutSlowInEasing))
    offsetOf()?.takeIf { kotlin.math.abs(it) > 1 }?.let { animateScrollBy(it.toFloat(), tween(220, easing = FastOutSlowInEasing)) }
}

/**
 * Lets a tour step run [run] by name while this screen is showing — e.g. scrolling a lazy list,
 * whose far-down rows don't exist (so can't bring themselves into view) until scrolled to.
 */
@Composable
fun SpotlightAction(name: String, run: suspend () -> Unit) {
    val controller = LocalSpotlight.current ?: return
    val current by rememberUpdatedState(run)
    DisposableEffect(name) {
        controller.actions[name] = { current() }
        onDispose { controller.actions.remove(name) }
    }
}

/** Wraps [content] and draws the running tour, if any, on top of it. */
@Composable
fun SpotlightHost(controller: SpotlightController, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSpotlight provides controller) {
        Box(modifier = Modifier.fillMaxSize()) {
            // The app and the tour overlay each get their own layer, so a frame of the overlay's
            // animation redraws just the overlay — the screen underneath is recorded once and
            // reused, not redrawn along with it 60 times a second.
            Box(modifier = Modifier.fillMaxSize().graphicsLayer()) { content() }
            val tour = controller.active
            if (tour != null && !controller.paused) {
                key(tour.id) { SpotlightOverlay(controller, tour) }
            }
        }
    }
}

private const val MISSING_TARGET_WAIT_MILLIS = 900L
private const val SCREEN_SWITCH_MILLIS = 400L
private const val SCRIM_ALPHA = 0.84f
/** How long a newly reached screen is shown as-is before the tour focuses on it. */
private const val PEEK_MILLIS = 650L

/** One ease for everything that moves between steps on the same screen, so they land together. */
private fun <T> move() = tween<T>(durationMillis = 380, easing = FastOutSlowInEasing)

/** The telescope closing in on a screen's first element, and opening back out when leaving it. */
private val IrisIn = tween<Float>(durationMillis = 800, easing = FastOutSlowInEasing)
private val IrisOut = tween<Float>(durationMillis = 420, easing = FastOutLinearInEasing)

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun lerpRect(a: Rect, b: Rect, t: Float) =
    Rect(lerpF(a.left, b.left, t), lerpF(a.top, b.top, t), lerpF(a.right, b.right, t), lerpF(a.bottom, b.bottom, t))

/** The card is invisible while the telescope is open, and fades in over its last stretch. */
private fun cardVisibility(iris: Float) = ((iris - 0.6f) / 0.4f).coerceIn(0f, 1f)

/*
 * Performance: everything that moves (the hole, the telescope, the card's position and fade,
 * the test step's pulse and arrow) is read only while drawing or placing, never while composing,
 * so an animation frame just redraws — the card and its text aren't rebuilt 60 times a second.
 */
@Composable
private fun SpotlightOverlay(controller: SpotlightController, tour: SpotlightTour) {
    val index = controller.stepIndex
    var preparedFor by remember { mutableIntStateOf(-1) }
    val prepared = preparedFor == index
    val step = tour.steps.getOrNull(index)
    val scope = rememberCoroutineScope()

    // 0 = wide open (the page fully visible), 1 = closed in on the element.
    val iris = remember { Animatable(0f) }
    // The next element appears by closing the telescope on it, rather than gliding over.
    var irisInNext by remember { mutableStateOf(true) }

    /** Ends the tour by opening the telescope back out over the page. */
    fun close() {
        scope.launch {
            iris.animateTo(0f, IrisOut)
            controller.finish()
        }
    }

    LaunchedEffect(index) {
        val s = step ?: return@LaunchedEffect
        s.screen?.let {
            // Leaving for another screen: open out, switch, and let the new page be seen as it
            // normally looks for a moment before closing in on it.
            if (iris.value > 0f) iris.animateTo(0f, IrisOut)
            irisInNext = true
            controller.navigate(it)
            delay(SCREEN_SWITCH_MILLIS + PEEK_MILLIS)
        }
        s.action?.let { name -> controller.actions[name]?.invoke() }
        // Scroll the element(s) into view if inside something scrollable and off screen: each in
        // turn, so a step over several rows (a settings group) ends with all of them showing.
        s.targets.forEach { key ->
            @OptIn(ExperimentalFoundationApi::class)
            runCatching { controller.bringIntoView[key]?.bringIntoView() }
        }
        withFrameNanos { } // one frame for layout to catch up, rather than a fixed wait
        preparedFor = index
    }

    /** Where [s]'s element(s) are on screen right now, merged into one rectangle. */
    fun boundsOf(s: SpotlightStep?): Rect? = s?.targets
        ?.mapNotNull { controller.bounds[it] }
        // Off-screen elements report an empty (clipped) rectangle — treat them as missing.
        ?.filter { it.width > 1f && it.height > 1f }
        ?.takeIf { it.isNotEmpty() }
        ?.reduce { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }

    // Only read once the step is ready: reading element positions here while the page is still
    // scrolling would rebuild the whole overlay on every frame of the scroll.
    val target: Rect? = if (prepared) boundsOf(step) else null

    // A step whose element isn't on screen (e.g. a feature that's hidden) is skipped quietly.
    LaunchedEffect(index, target == null, prepared) {
        if (prepared && target == null) {
            delay(MISSING_TARGET_WAIT_MILLIS)
            controller.next()
        }
    }
    if (step == null) {
        LaunchedEffect(Unit) { controller.finish() }
        return
    }

    val density = LocalDensity.current
    val padPx = with(density) { 8.dp.toPx() }
    fun padded(r: Rect) = Rect(r.left - padPx, r.top - padPx, r.right + padPx, r.bottom + padPx)
    val shown = target?.let(::padded)

    val rect = remember { Animatable(Zero, Rect.VectorConverter) }
    var displayed by remember { mutableStateOf<Rect?>(null) }
    var shownStep by remember { mutableIntStateOf(index) }
    // The card sits next to the highlight: [anchor] is the y of its edge nearest the highlight
    // and [side] says which edge (0 = card below, anchored by its top; 1 = above, by its
    // bottom). Both animate, and the card's own height is applied only when placing it, so a
    // change of text height never restarts the slide.
    val anchor = remember { Animatable(0f) }
    val side = remember { Animatable(0f) }

    val shownSpec = tour.steps[shownStep.coerceIn(0, tour.steps.lastIndex)]
    val isTest = shownSpec.testDrive && shownStep == index && displayed != null
    val currentIsTest by rememberUpdatedState(isTest)
    val isLastStep by rememberUpdatedState(index == tour.steps.lastIndex)

    val accent = MaterialTheme.colorScheme.primary
    val cornerPx = with(density) { 20.dp.toPx() }
    val strokePx = with(density) { 2.dp.toPx() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()
        val topInset = WindowInsets.safeDrawing.getTop(density).toFloat()
        val bottomInset = WindowInsets.safeDrawing.getBottom(density).toFloat()

        LaunchedEffect(shown) {
            if (shown == null) return@LaunchedEffect
            val newStep = shownStep != index
            // Where the old element is now (it may have scrolled), to glide on from there.
            val from = if (newStep) boundsOf(tour.steps.getOrNull(shownStep))?.let(::padded) else null
            shownStep = index
            displayed = shown
            val below = shown.center.y < screenHeight / 2
            // The test step leaves room between the card and the button for the arrow.
            val gap = with(density) { (if (tour.steps[index].testDrive) 96.dp else 16.dp).toPx() }
            val anchorY = if (below) shown.bottom + gap else shown.top - gap
            val sideV = if (below) 0f else 1f
            if (irisInNext) {
                irisInNext = false
                rect.snapTo(shown)
                anchor.snapTo(anchorY)
                side.snapTo(sideV)
                // Let the frame that lays the card out for its new text pass first, so a slow
                // frame doesn't eat into the start of the animation.
                withFrameNanos { }
                iris.animateTo(1f, IrisIn)
            } else {
                if (from != null) rect.snapTo(from)
                coroutineScope {
                    // Moved on before the telescope finished closing: finish it alongside.
                    if (iris.value < 1f) launch { iris.animateTo(1f, move()) }
                    launch { rect.animateTo(shown, move()) }
                    launch { anchor.animateTo(anchorY, move()) }
                    launch { side.animateTo(sideV, move()) }
                }
            }
        }

        val scrimPath = remember { Path() }

        /** The element being highlighted this frame (read while drawing only). */
        fun focusNow(): Rect {
            // While the next step gets ready (scrolling), stay with the current element live.
            if (controller.stepIndex != shownStep && !rect.isRunning) {
                boundsOf(tour.steps.getOrNull(shownStep))?.let { return padded(it) }
            }
            return rect.value
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // The backdrop swallows every touch so the screen underneath can't be used
                // mid-tour, including while the telescope moves. Normally a tap moves on; on
                // the test step only a tap on the highlighted Start button counts, and it
                // starts the test. One long-lived handler reads the current step, so quick
                // taps aren't dropped between steps.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        up.consume()
                        when {
                            iris.isRunning || iris.value < 1f -> Unit
                            currentIsTest -> if (rect.value.contains(up.position)) controller.beginPractice()
                            isLastStep -> close()
                            else -> controller.next()
                        }
                    }
                }
                .graphicsLayer(),
        ) {
            val t = iris.value
            if (t <= 0f || displayed == null) return@Canvas
            val focus = focusNow()
            // Wide open, the hole is a circle around the element big enough to cover the
            // screen; closing, it shrinks and squares off onto the element.
            val c = focus.center
            val radius = maxOf(
                kotlin.math.hypot(c.x, c.y),
                kotlin.math.hypot(screenWidth - c.x, c.y),
                kotlin.math.hypot(c.x, screenHeight - c.y),
                kotlin.math.hypot(screenWidth - c.x, screenHeight - c.y),
            ) + 24f
            val wide = Rect(c.x - radius, c.y - radius, c.x + radius, c.y + radius)
            val hole = lerpRect(wide, focus, t)
            val corner = CornerRadius(lerpF(radius, cornerPx, t).coerceAtMost(minOf(hole.width, hole.height) / 2f))
            // The backdrop is one shape — the screen with the hole cut out — rather than a dark
            // layer with the hole erased from it: no off-screen buffer to fill every frame,
            // which is what made the tour stutter on slower phones. The darkness gathers
            // quickly as the telescope starts to close.
            scrimPath.reset()
            scrimPath.fillType = PathFillType.EvenOdd
            scrimPath.addRect(Rect(0f, 0f, size.width, size.height))
            scrimPath.addRoundRect(RoundRect(hole, corner))
            drawPath(scrimPath, Color.Black.copy(alpha = SCRIM_ALPHA * (t * 1.6f).coerceAtMost(1f)))
            drawRoundRect(accent.copy(alpha = t), hole.topLeft, hole.size, corner, style = Stroke(width = strokePx))
        }

        val destination = displayed
        if (destination != null && isTest) {
            TestCallout(
                hole = { rect.value },
                below = destination.center.y < screenHeight / 2,
                accent = accent,
                visibility = { cardVisibility(iris.value) },
            )
        }
        // The card is built straight away (invisible until the telescope closes) rather than
        // at the moment the first animation starts, which would stall that animation.
        run {

            val rise = with(density) { 24.dp.toPx() }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            val h = placeable.height
                            val y = anchor.value - h * side.value
                            val min = topInset + 16f
                            val max = (screenHeight - bottomInset - 16f - h).coerceAtLeast(min)
                            placeable.placeRelativeWithLayer(0, y.coerceIn(min, max).roundToInt()) {
                                val v = cardVisibility(iris.value)
                                alpha = v
                                // Rises gently away from the highlight as it appears.
                                translationY = (1f - v) * rise * (if (side.value < 0.5f) 1f else -1f)
                            }
                        }
                    }
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    AnimatedContent(
                        targetState = shownStep,
                        transitionSpec = {
                            fadeIn(tween(180, delayMillis = 60)).togetherWith(fadeOut(tween(100)))
                                .using(SizeTransform(clip = false) { _, _ -> move() })
                        },
                        label = "tourText",
                    ) { stepIndex ->
                        val texts = tour.steps[stepIndex]
                        Column {
                            Text(
                                if (texts.testDrive) {
                                    stringResource(R.string.tour_test_your_turn)
                                } else {
                                    stringResource(R.string.tour_step_counter, stepIndex + 1, tour.steps.size)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = if (texts.testDrive) FontWeight.Bold else FontWeight.Normal,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                stringResource(texts.title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                stringResource(texts.body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    val isLast = shownStep == tour.steps.lastIndex
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { close() }) { Text(stringResource(R.string.tour_skip)) }
                        Spacer(modifier = Modifier.weight(1f))
                        // The test step has no button of its own: the arrow and the real Start
                        // button are the call to action.
                        AnimatedVisibility(visible = !shownSpec.testDrive, enter = fadeIn(), exit = fadeOut()) {
                            Button(onClick = { if (isLast) close() else controller.next() }) {
                                Crossfade(targetState = isLast, label = "nextLabel") { last ->
                                    Text(
                                        stringResource(if (last) R.string.tour_done else R.string.onboarding_next),
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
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
 * The test step's call to action: a ring pulsing out of the highlight and a curved arrow
 * bouncing at it. Composed only on that step, so its endless animations don't run otherwise.
 */
@Composable
private fun TestCallout(hole: () -> Rect, below: Boolean, accent: Color, visibility: () -> Float) {
    val transition = rememberInfiniteTransition(label = "testCallout")
    val pulse = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val bounce = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounce",
    )
    Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = visibility() }) {
        val h = hole()
        val corner = 20.dp.toPx()
        // A ring that grows out of the outline and fades, over and over.
        val p = pulse.value
        val grow = 18.dp.toPx() * p
        drawRoundRect(
            color = accent.copy(alpha = 0.7f * (1f - p)),
            topLeft = Offset(h.left - grow, h.top - grow),
            size = Size(h.width + grow * 2f, h.height + grow * 2f),
            cornerRadius = CornerRadius(corner + grow),
            style = Stroke(width = 3.dp.toPx()),
        )
        // A hand-drawn-looking curved arrow from the card's side, bouncing at the button.
        val bob = 10.dp.toPx() * bounce.value
        val dir = if (below) 1f else -1f // which way is "towards the card" from the button
        val edge = if (below) h.bottom else h.top
        val tip = Offset(h.center.x, edge + dir * (14.dp.toPx() + bob))
        val tail = Offset(h.center.x + size.width * 0.22f, edge + dir * 86.dp.toPx())
        val control = Offset(tail.x + size.width * 0.08f, (tail.y + tip.y) / 2f)
        val path = Path().apply {
            moveTo(tail.x, tail.y)
            quadraticTo(control.x, control.y, tip.x, tip.y)
        }
        val width = 4.dp.toPx()
        drawPath(path, accent, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Arrowhead at the tip, angled along the curve's final direction.
        val dx = tip.x - control.x
        val dy = tip.y - control.y
        val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        val head = 16.dp.toPx()
        val left = Offset(tip.x - head * (ux * 0.866f - uy * 0.5f), tip.y - head * (uy * 0.866f + ux * 0.5f))
        val right = Offset(tip.x - head * (ux * 0.866f + uy * 0.5f), tip.y - head * (uy * 0.866f - ux * 0.5f))
        drawLine(accent, tip, left, strokeWidth = width, cap = StrokeCap.Round)
        drawLine(accent, tip, right, strokeWidth = width, cap = StrokeCap.Round)
    }
}
