package dev.focusdown.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.focusdown.app.R
import dev.focusdown.app.domain.model.SessionRecord
import kotlinx.coroutines.delay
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

    /** Called when the practice session is over; [preview] is null if it didn't complete. */
    fun practiceEnded(preview: SessionRecord?) {
        if (!paused) return
        practicePreview = preview
        paused = false
        next()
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
            content()
            val tour = controller.active
            if (tour != null && !controller.paused) {
                key(tour.id) { SpotlightOverlay(controller, tour) }
            }
        }
    }
}

private const val MISSING_TARGET_WAIT_MILLIS = 900L
private const val SETTLE_MILLIS = 120L
private const val SCREEN_SWITCH_MILLIS = 450L

@Composable
private fun SpotlightOverlay(controller: SpotlightController, tour: SpotlightTour) {
    val index = controller.stepIndex
    var preparedFor by remember { mutableIntStateOf(-1) }
    val prepared = preparedFor == index
    val step = tour.steps.getOrNull(index)

    LaunchedEffect(index) {
        val s = step ?: return@LaunchedEffect
        s.screen?.let {
            controller.navigate(it)
            delay(SCREEN_SWITCH_MILLIS) // let the new screen appear and lay out
        }
        s.action?.let { name -> controller.actions[name]?.invoke() }
        // Scroll the element into view if it's inside something scrollable and off screen.
        s.targets.firstOrNull()?.let { key ->
            @OptIn(ExperimentalFoundationApi::class)
            runCatching { controller.bringIntoView[key]?.bringIntoView() }
        }
        delay(SETTLE_MILLIS)
        preparedFor = index
    }

    /** Where [s]'s element(s) are on screen right now, merged into one rectangle. */
    fun boundsOf(s: SpotlightStep?): Rect? = s?.targets
        ?.mapNotNull { controller.bounds[it] }
        // Off-screen elements report an empty (clipped) rectangle — treat them as missing.
        ?.filter { it.width > 1f && it.height > 1f }
        ?.takeIf { it.isNotEmpty() }
        ?.reduce { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }

    val target: Rect? = boundsOf(step)?.takeIf { prepared }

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

    // One highlight and one card for the whole tour. While the next step is getting ready
    // (switching screens, scrolling) they stay with the current element; once the next target
    // is known the highlight glides over, the card eases to its new spot and resizes, and the
    // text cross-fades — so no step looks like a box being built from scratch.
    val rect = remember { Animatable(Zero, Rect.VectorConverter) }
    var displayed by remember { mutableStateOf<Rect?>(null) }
    var shownStep by remember { mutableIntStateOf(index) }
    LaunchedEffect(shown) {
        if (shown == null) return@LaunchedEffect
        shownStep = index
        if (displayed == null) {
            displayed = shown
            rect.snapTo(shown) // the very first step appears in place, no fly-in
        } else {
            displayed = shown
            rect.animateTo(shown, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }
    // While preparing, follow the current element live (e.g. as its screen scrolls).
    val previous = boundsOf(tour.steps.getOrNull(shownStep))?.let(::padded)
    val following = index != shownStep && previous != null && !rect.isRunning
    LaunchedEffect(previous, following) {
        if (following && previous != null) {
            rect.snapTo(previous)
            displayed = previous
        }
    }
    val hole = if (following) previous!! else rect.value
    val scrimAlpha by animateFloatAsState(if (displayed != null) 0.78f else 0.6f, tween(300), label = "scrim")
    val accent = MaterialTheme.colorScheme.primary
    val cornerPx = with(density) { 20.dp.toPx() }
    val strokePx = with(density) { 2.dp.toPx() }
    val shownSpec = tour.steps[shownStep.coerceIn(0, tour.steps.lastIndex)]

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // The backdrop swallows every touch so the screen underneath can't be used
                // mid-tour, and a tap on it moves on. It sits *behind* the card, so the card's
                // own buttons get their taps without also triggering this.
                .pointerInput(index) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            up.consume()
                            controller.next()
                        }
                    }
                }
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawRect(Color.Black.copy(alpha = scrimAlpha))
            if (displayed != null) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = hole.topLeft,
                    size = hole.size,
                    cornerRadius = CornerRadius(cornerPx),
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = accent,
                    topLeft = hole.topLeft,
                    size = hole.size,
                    cornerRadius = CornerRadius(cornerPx),
                    style = Stroke(width = strokePx),
                )
            }
        }

        val destination = displayed
        if (destination != null) {
            val screenHeight = constraints.maxHeight.toFloat()
            val topInset = WindowInsets.safeDrawing.getTop(density).toFloat()
            val bottomInset = WindowInsets.safeDrawing.getBottom(density).toFloat()
            val gap = with(density) { 16.dp.toPx() }
            var cardHeight by remember { mutableIntStateOf(0) }
            // Below the highlight if it's in the top half of the screen, otherwise above it,
            // kept clear of the status and navigation bars, and eased between positions.
            val below = destination.center.y < screenHeight / 2
            val rawY = if (below) destination.bottom + gap else destination.top - gap - cardHeight
            val targetY = rawY.coerceIn(topInset + gap, (screenHeight - bottomInset - gap - cardHeight).coerceAtLeast(topInset + gap))
            val y by animateFloatAsState(targetY, spring(stiffness = Spring.StiffnessMediumLow), label = "cardY")
            val isLast = shownStep == tour.steps.lastIndex

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .offset { IntOffset(0, y.roundToInt()) }
                    .onSizeChanged { cardHeight = it.height },
            ) {
                Column(
                    modifier = Modifier
                        // Grows/shrinks smoothly when the next step's text is longer or shorter.
                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                        .padding(20.dp),
                ) {
                    AnimatedContent(
                        targetState = shownStep,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (fadeIn(tween(220, delayMillis = 90)) + slideInHorizontally(tween(260)) { w -> if (forward) w / 8 else -w / 8 })
                                .togetherWith(fadeOut(tween(90)) + slideOutHorizontally(tween(180)) { w -> if (forward) -w / 8 else w / 8 })
                                .using(SizeTransform(clip = false))
                        },
                        label = "tourText",
                    ) { stepIndex ->
                        val texts = tour.steps[stepIndex]
                        Column {
                            Text(
                                stringResource(R.string.tour_step_counter, stepIndex + 1, tour.steps.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stringResource(texts.title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                stringResource(texts.body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    // The buttons stay put; only their labels change, with a fade.
                    Row {
                        TextButton(onClick = { if (shownSpec.testDrive) controller.next() else controller.finish() }) {
                            Crossfade(targetState = shownSpec.testDrive, label = "skipLabel") { testDrive ->
                                Text(stringResource(if (testDrive) R.string.tour_test_drive_skip else R.string.tour_skip))
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(onClick = { if (shownSpec.testDrive) controller.beginPractice() else controller.next() }) {
                            val label = when {
                                shownSpec.testDrive -> R.string.tour_test_drive_try
                                isLast -> R.string.tour_done
                                else -> R.string.onboarding_next
                            }
                            Crossfade(targetState = label, label = "nextLabel") { res ->
                                Text(stringResource(res), modifier = Modifier.padding(horizontal = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
