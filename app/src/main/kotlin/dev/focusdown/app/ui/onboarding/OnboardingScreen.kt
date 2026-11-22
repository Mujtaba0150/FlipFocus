package dev.focusdown.app.ui.onboarding

import androidx.compose.material.icons.filled.AlarmOn
import dev.focusdown.app.reminders.ReminderScheduler
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.R
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.ui.components.FocusRing
import dev.focusdown.app.ui.components.PhoneFlip
import dev.focusdown.app.ui.components.SectionLabel
import dev.focusdown.app.ui.components.SettingsGroup
import dev.focusdown.app.ui.components.SwitchRow
import dev.focusdown.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.ScreenLockPortrait
import android.content.Intent
import android.net.Uri

private const val PAGE_COUNT = 4

/**
 * First-run intro: what the app does, how a session works, the two optional permissions, and
 * the session defaults. Finishing (or skipping) marks it done; Settings → About can replay it.
 */
@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val current = settings ?: return
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    val isLast = page == PAGE_COUNT - 1

    BackHandler(enabled = page > 0) { scope.launch { pagerState.animateScrollToPage(page - 1) } }

    // A Surface (not just a background colour) so text gets the theme's on-background colour;
    // outside the main Scaffold there's nothing else providing it.
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        // Skip sits top-right on every page but the last, where "Get started" does the same job.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (!isLast) TextButton(onClick = onFinished) { Text(stringResource(R.string.onboarding_skip)) }
        }

        // All pages are built up front, while the first is showing, rather than mid-swipe —
        // building a page during the swipe made it stutter on a fresh install.
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = PAGE_COUNT - 1,
            modifier = Modifier.weight(1f),
        ) { index ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (index) {
                    0 -> WelcomePage()
                    1 -> HowItWorksPage()
                    2 -> PermissionsPage(viewModel)
                    else -> DefaultsPage(current, viewModel)
                }
            }
        }

        PageDots(current = page, count = PAGE_COUNT)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (page > 0) {
                    TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(page - 1) } }) {
                        Text(stringResource(R.string.onboarding_back))
                    }
                }
            }
            Button(
                onClick = { if (isLast) onFinished() else scope.launch { pagerState.animateScrollToPage(page + 1) } },
                modifier = Modifier.height(52.dp),
            ) {
                Text(
                    stringResource(if (isLast) R.string.onboarding_get_started else R.string.onboarding_next),
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    }
    }
}

@Composable
private fun PageDots(current: Int, count: Int) {
    val description = stringResource(R.string.onboarding_page_indicator, current + 1, count)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dotWidth")
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
            )
        }
    }
}

@Composable
private fun PageTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PageBody(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---- 1. Welcome -------------------------------------------------------------------------

/** One full loop of the chasing ring; whole turns at both ends, so the restart is seamless. */
private const val CHASE_LOOP_MS = 15_000f
private const val CHASE_CYCLE_MS = 3_000f
/** How far the head (then the tail) moves ahead in each cycle. 5 cycles = 3 whole turns. */
private const val CHASE_JUMP = 216f
private const val CHASE_MIN_SWEEP = 24f
/** The whole ring also turns slowly: 2 turns per loop. */
private const val CHASE_SPIN_MS = 7_500f

/**
 * Where the chasing ring's arc starts (degrees clockwise from 12 o'clock) and how long it is,
 * at [timeMs] into the loop. In each cycle the head races ahead while the tail waits, then the
 * tail catches up while the head waits, so the arc grows and shrinks but never stops moving.
 */
private fun chaseArc(timeMs: Float): Pair<Float, Float> {
    val cycle = (timeMs / CHASE_CYCLE_MS).toInt()
    val f = (timeMs % CHASE_CYCLE_MS) / CHASE_CYCLE_MS
    val ease = FastOutSlowInEasing
    val head = cycle * CHASE_JUMP + CHASE_JUMP * ease.transform((f / 0.5f).coerceAtMost(1f))
    val tail = cycle * CHASE_JUMP + CHASE_JUMP * ease.transform(((f - 0.5f) / 0.5f).coerceAtLeast(0f))
    val spin = timeMs / CHASE_SPIN_MS * 360f
    return (tail + spin) % 360f to (head - tail + CHASE_MIN_SWEEP)
}

@Composable
private fun WelcomePage() {
    val transition = rememberInfiniteTransition(label = "welcome")
    // An endless "chasing" ring: one clock drives it, see [chaseArc].
    val chaseClock = transition.animateFloat(
        initialValue = 0f,
        targetValue = CHASE_LOOP_MS,
        animationSpec = infiniteRepeatable(tween(durationMillis = CHASE_LOOP_MS.toInt(), easing = LinearEasing), RepeatMode.Restart),
        label = "welcomeChase",
    )
    // The phone flips face down, holds, and flips back — the whole idea in one icon.
    val flip = transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                // Rests about 2.2 s on each side; each turn takes 0.7 s.
                durationMillis = 5_800
                0f at 0
                0f at 2_000 using FastOutSlowInEasing
                180f at 2_700
                180f at 4_900 using FastOutSlowInEasing
                360f at 5_600
                // Hold to the end: otherwise the last stretch runs from 360 back to 0, spinning
                // the phone right round in a single frame.
                360f at 5_800
            },
        ),
        label = "welcomeFlip",
    )

    Spacer(modifier = Modifier.height(16.dp))
    FocusRing(
        progress = 0f,
        progressProvider = { chaseArc(chaseClock.value).second / 360f },
        rotationProvider = { chaseArc(chaseClock.value).first },
        animate = true,
        modifier = Modifier.size(220.dp),
    ) {
        PhoneFlip(angle = { flip.value }, modifier = Modifier.size(110.dp))
    }
    Spacer(modifier = Modifier.height(32.dp))
    Text(
        stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )
    Spacer(modifier = Modifier.height(8.dp))
    PageTitle(stringResource(R.string.onboarding_welcome_title))
    Spacer(modifier = Modifier.height(16.dp))
    PageBody(stringResource(R.string.onboarding_welcome_body))
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        stringResource(R.string.onboarding_welcome_footnote),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

// ---- 2. How it works --------------------------------------------------------------------

@Composable
private fun HowItWorksPage() {
    Spacer(modifier = Modifier.height(8.dp))
    PageTitle(stringResource(R.string.onboarding_how_title))
    Spacer(modifier = Modifier.height(24.dp))
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        HowRow(Icons.Filled.Smartphone, R.string.onboarding_how_flip_title, R.string.onboarding_how_flip_body)
        HowRow(Icons.Filled.PanTool, R.string.onboarding_how_pickup_title, R.string.onboarding_how_pickup_body)
        HowRow(Icons.Filled.MoreTime, R.string.onboarding_how_overtime_title, R.string.onboarding_how_overtime_body)
        HowRow(Icons.Filled.AllInclusive, R.string.onboarding_how_freehand_title, R.string.onboarding_how_freehand_body)
        HowRow(Icons.Filled.Pause, R.string.onboarding_how_pause_title, R.string.onboarding_how_pause_body)
        HowRow(Icons.Filled.Repeat, R.string.onboarding_how_pomodoro_title, R.string.onboarding_how_pomodoro_body)
    }
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun HowRow(icon: ImageVector, title: Int, body: Int) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---- 3. Permissions ---------------------------------------------------------------------

@Composable
private fun PermissionsPage(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    var notificationsGranted by remember { mutableStateOf(context.hasNotificationPermission()) }
    var dndGranted by remember { mutableStateOf(viewModel.hasDndAccess()) }
    var overlayGranted by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(context)) }
    var exactGranted by remember { mutableStateOf(ReminderScheduler.canBeExact(context)) }
    // Set when "Allow" is tapped for the lock-screen timer, so granting it there also turns
    // the feature on (it's off by default, and that's the reason to allow it).
    var askedForOverlay by remember { mutableStateOf(false) }

    // All can change outside the app (system dialog / settings screen), so re-check on return.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsGranted = context.hasNotificationPermission()
        dndGranted = viewModel.hasDndAccess()
        exactGranted = ReminderScheduler.canBeExact(context)
        val overlayNow = android.provider.Settings.canDrawOverlays(context)
        if (overlayNow && askedForOverlay) {
            viewModel.update { it.copy(lockScreenEnabled = true) }
            askedForOverlay = false
        }
        overlayGranted = overlayNow
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsGranted = granted
    }

    Spacer(modifier = Modifier.height(8.dp))
    PageTitle(stringResource(R.string.onboarding_permissions_title))
    Spacer(modifier = Modifier.height(12.dp))
    PageBody(stringResource(R.string.onboarding_permissions_body))
    Spacer(modifier = Modifier.height(24.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PermissionCard(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.onboarding_notifications_title),
            body = stringResource(R.string.onboarding_notifications_body),
            granted = notificationsGranted,
            onAllow = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
        PermissionCard(
            icon = Icons.Outlined.DoNotDisturbOn,
            title = stringResource(R.string.onboarding_dnd_title),
            body = stringResource(R.string.onboarding_dnd_body),
            granted = dndGranted,
            onAllow = { context.startActivity(viewModel.dndAccessSettingsIntent()) },
        )
        PermissionCard(
            icon = Icons.Filled.ScreenLockPortrait,
            title = stringResource(R.string.onboarding_lock_screen_title),
            body = stringResource(R.string.onboarding_lock_screen_body),
            granted = overlayGranted,
            onAllow = {
                askedForOverlay = true
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                )
            },
        )
        // Before Android 12 exact alarms need no permission, so there's nothing to ask.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PermissionCard(
                icon = Icons.Filled.AlarmOn,
                title = stringResource(R.string.onboarding_exact_title),
                body = stringResource(R.string.onboarding_exact_body),
                granted = exactGranted,
                onAllow = { context.startActivity(ReminderScheduler.exactPermissionIntent(context)) },
            )
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    body: String,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))
            if (granted) {
                FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.onboarding_allowed))
                }
            } else {
                Button(onClick = onAllow, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.onboarding_allow))
                }
            }
        }
    }
}

private fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

// ---- 4. Defaults ------------------------------------------------------------------------

@Composable
private fun DefaultsPage(settings: AppSettings, viewModel: SettingsViewModel) {
    var dndAvailable by remember { mutableStateOf(viewModel.hasDndAccess()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { dndAvailable = viewModel.hasDndAccess() }

    Spacer(modifier = Modifier.height(8.dp))
    PageTitle(stringResource(R.string.onboarding_defaults_title))
    Spacer(modifier = Modifier.height(12.dp))
    PageBody(stringResource(R.string.onboarding_defaults_body))
    Spacer(modifier = Modifier.height(4.dp))

    SectionLabel(stringResource(R.string.countdown), Modifier.fillMaxWidth())
    SettingsGroup {
        SwitchRow(
            Icons.Filled.MoreTime,
            stringResource(R.string.overtime),
            stringResource(R.string.overtime_subtitle),
            settings.overtimeEnabled,
        ) { on -> viewModel.update { it.copy(overtimeEnabled = on) } }
        DndRow(settings.dndEnabled, dndAvailable) { on -> viewModel.update { it.copy(dndEnabled = on) } }
        NoPauseRow(settings.noPauseEnabled) { on -> viewModel.update { it.copy(noPauseEnabled = on) } }
    }

    SectionLabel(stringResource(R.string.pomodoro), Modifier.fillMaxWidth())
    SettingsGroup {
        DndRow(settings.pomodoroDndEnabled, dndAvailable) { on -> viewModel.update { it.copy(pomodoroDndEnabled = on) } }
        NoPauseRow(settings.pomodoroNoPauseEnabled) { on -> viewModel.update { it.copy(pomodoroNoPauseEnabled = on) } }
    }
    Spacer(modifier = Modifier.height(16.dp))
}

/** Do Not Disturb, off and disabled until access is allowed on the permissions page. */
@Composable
private fun DndRow(checked: Boolean, available: Boolean, onChange: (Boolean) -> Unit) {
    SwitchRow(
        icon = Icons.Outlined.DoNotDisturbOn,
        title = stringResource(R.string.do_not_disturb),
        subtitle = stringResource(if (available) R.string.do_not_disturb_subtitle else R.string.onboarding_dnd_needs_access),
        checked = checked && available,
        enabled = available,
        onCheckedChange = onChange,
    )
}

@Composable
private fun NoPauseRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    SwitchRow(Icons.Filled.Pause, stringResource(R.string.no_pause_mode), stringResource(R.string.no_pause_mode_subtitle), checked, onCheckedChange = onChange)
}
