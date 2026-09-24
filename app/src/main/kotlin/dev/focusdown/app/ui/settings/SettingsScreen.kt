package dev.focusdown.app.ui.settings

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.runtime.CompositionLocalProvider
import dev.focusdown.app.ui.theme.LocalRingSettings
import dev.focusdown.app.data.settings.RingSettings
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material3.LocalContentColor
import dev.focusdown.app.ui.components.RingStyleIcon
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.RadioButton
import dev.focusdown.app.data.settings.AppLanguage
import dev.focusdown.app.data.settings.AppLanguages
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.PaletteStyleOption
import dev.focusdown.app.data.settings.RingStyle
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.ui.components.FocusRing
import dev.focusdown.app.ui.components.ScreenTitle
import dev.focusdown.app.ui.components.SectionLabel
import dev.focusdown.app.ui.components.SettingsGroup
import dev.focusdown.app.ui.components.SettingsRow
import dev.focusdown.app.ui.components.SubPageHeader
import dev.focusdown.app.ui.components.SwitchRow
import dev.focusdown.app.ui.theme.supportsDynamicColor
import java.time.LocalDate
import kotlin.math.roundToInt

private const val REPO_URL = "https://github.com/Mujtaba0150/FaceDownOSS"

private enum class SettingsPage { MAIN, TIMER, DURATIONS, CATEGORIES, APPEARANCE, DATA, CREDITS }

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    val current = settings ?: return

    BackHandler(enabled = page != SettingsPage.MAIN) { page = SettingsPage.MAIN }
    val back = { page = SettingsPage.MAIN }

    // Appearance manages its own scrolling so its live preview can stay pinned on screen.
    if (page == SettingsPage.APPEARANCE) {
        AppearancePage(current, viewModel, back, modifier)
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
    ) {
        item {
            when (page) {
                SettingsPage.MAIN -> MainPage(onNavigate = { page = it })
                SettingsPage.TIMER -> TimerOptionsPage(current, viewModel, back)
                SettingsPage.DURATIONS -> DurationsPage(viewModel, back)
                SettingsPage.CATEGORIES -> CategoriesPage(viewModel, back)
                SettingsPage.APPEARANCE -> Unit // handled above
                SettingsPage.DATA -> DataPage(current, viewModel, back)
                SettingsPage.CREDITS -> CreditsPage(back)
            }
        }
    }
}

// ---- Main -------------------------------------------------------------------------------

@Composable
private fun MainPage(onNavigate: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    var showLanguagePicker by remember { mutableStateOf(false) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    Column {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ScreenTitle("Settings") }

        SectionLabel("Preferences")
        SettingsGroup {
            SettingsRow(Icons.Filled.Alarm, "Timer options", "Sounds, haptics, session defaults", onClick = { onNavigate(SettingsPage.TIMER) })
            SettingsRow(Icons.Filled.Timer, "Durations", "Add, edit or remove quick-pick times", onClick = { onNavigate(SettingsPage.DURATIONS) })
            SettingsRow(Icons.Filled.Category, "Categories", "Add, rename or remove categories", onClick = { onNavigate(SettingsPage.CATEGORIES) })
            SettingsRow(Icons.Filled.Palette, "Appearance", "Theme, colours, ring style", onClick = { onNavigate(SettingsPage.APPEARANCE) })
            SettingsRow(
                icon = Icons.Filled.Language,
                title = "Language",
                subtitle = AppLanguages.current()?.nativeName ?: "System default",
                onClick = { showLanguagePicker = true },
            )
        }

        SectionLabel("Support")
        SettingsGroup {
            SettingsRow(Icons.Filled.BugReport, "Report a bug", "Found an issue? Open one on GitHub", onClick = {
                context.openUrl("$REPO_URL/issues/new")
            })
            SettingsRow(Icons.Filled.Code, "Source code", "FaceDown OSS is open source", onClick = { context.openUrl(REPO_URL) })
        }

        SectionLabel("Data management")
        SettingsGroup {
            SettingsRow(Icons.Outlined.Storage, "Data", "Export, import, backup, delete", onClick = { onNavigate(SettingsPage.DATA) })
        }

        SectionLabel("About FaceDown OSS")
        SettingsGroup {
            SettingsRow(Icons.Filled.Groups, "Credits", "The people and libraries behind the app", onClick = { onNavigate(SettingsPage.CREDITS) })
            SettingsRow(Icons.Filled.Info, "About", "Version $version")
        }
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(onDismiss = { showLanguagePicker = false })
    }
}

/** Radio list of languages; picking one applies it straight away (the screen is recreated). */
@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val current = remember { AppLanguages.current() }
    val options: List<AppLanguage?> = listOf(null) + AppLanguages.supported

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Language") },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                if (option != current) AppLanguages.apply(option)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == current, onClick = null, modifier = Modifier.padding(12.dp))
                        Text(option?.nativeName ?: "System default", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---- Timer options ----------------------------------------------------------------------

@Composable
private fun TimerOptionsPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var showDndAccessDialog by remember { mutableStateOf(false) }

    val tonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data ?: return@rememberLauncherForActivityResult
        val picked = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        viewModel.update { it.copy(alarmToneUri = picked?.toString()) }
    }
    val toneTitle = remember(settings.alarmToneUri) { context.toneTitle(settings.alarmToneUri) }

    Column {
        SubPageHeader("Timer options", "Settings", onBack)

        SectionLabel("When the timer finishes")
        SettingsGroup {
            SwitchRow(Icons.AutoMirrored.Filled.VolumeUp, "Play sound", "Chime when you reach your target", settings.playSound) { on ->
                viewModel.update { it.copy(playSound = on) }
            }
            SettingsRow(
                icon = Icons.Filled.Alarm,
                title = "Alarm tone",
                subtitle = toneTitle,
                enabled = settings.playSound,
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Alarm tone")
                        settings.alarmToneUri?.let { putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it)) }
                    }
                    tonePicker.launch(intent)
                },
            )
            SwitchRow(Icons.Filled.Vibration, "Vibration", "Vibrate when you reach your target", settings.vibrate) { on ->
                viewModel.update { it.copy(vibrate = on) }
            }
        }

        SectionLabel("Session defaults")
        Text(
            "Same switches as the icons on the Timer screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        SettingsGroup {
            SwitchRow(Icons.Outlined.DoNotDisturbOn, "Do not disturb", "Silence interruptions while face down", settings.dndEnabled) { on ->
                if (on && !viewModel.hasDndAccess()) showDndAccessDialog = true
                else viewModel.update { it.copy(dndEnabled = on) }
            }
            SwitchRow(Icons.Filled.MoreTime, "Overtime", "Keep counting after the target until you pick up", settings.overtimeEnabled) { on ->
                viewModel.update { it.copy(overtimeEnabled = on) }
            }
            SwitchRow(Icons.Filled.Pause, "No pause mode", "Lifting the phone never pauses or fails the session", settings.noPauseEnabled) { on ->
                viewModel.update { it.copy(noPauseEnabled = on) }
            }
        }
    }

    if (showDndAccessDialog) {
        AlertDialog(
            onDismissRequest = { showDndAccessDialog = false },
            title = { Text("Allow Do Not Disturb access") },
            text = { Text("FaceDown OSS needs Do Not Disturb access to silence notifications during a session.") },
            confirmButton = {
                TextButton(onClick = {
                    showDndAccessDialog = false
                    context.startActivity(viewModel.dndAccessSettingsIntent())
                }) { Text("Open Settings") }
            },
            dismissButton = { TextButton(onClick = { showDndAccessDialog = false }) { Text("Not now") } },
        )
    }
}

private fun Context.toneTitle(uri: String?): String {
    if (uri == null) return "Default notification sound"
    return runCatching { RingtoneManager.getRingtone(this, Uri.parse(uri))?.getTitle(this) }.getOrNull() ?: "Custom tone"
}

// ---- Appearance -------------------------------------------------------------------------

private enum class AppearanceTab(val label: String, val icon: ImageVector) {
    THEME("Theme", Icons.Filled.DarkMode),
    COLOURS("Colours", Icons.Filled.Palette),
    RING("Ring", Icons.Filled.AllInclusive),
}

/**
 * Appearance is built around a pinned live preview: the header, preview and tab switcher
 * never scroll, only the controls of the selected tab do — so every change is visible the
 * moment it's made, without scrolling back up.
 */
@Composable
private fun AppearancePage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableStateOf(AppearanceTab.THEME) }
    var confirmReset by remember { mutableStateOf(false) }
    // Sliders reshape this draft live while dragging (only saved on release), and the preview
    // draws from it — so the ring visibly changes under your finger.
    var ringDraft by remember(settings.ring) { mutableStateOf(settings.ring) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "Appearance",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { confirmReset = true }) {
                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset")
            }
        }

        CompositionLocalProvider(LocalRingSettings provides ringDraft) { AppearancePreview() }

        Spacer(modifier = Modifier.height(12.dp))
        PillTabs(selected = tab, ringStyle = ringDraft.style, onSelect = { tab = it })
        Spacer(modifier = Modifier.height(4.dp))

        // One scroll state per tab, so switching tabs starts each at its own position
        // instead of inheriting the previous tab's offset.
        val scrollStates = AppearanceTab.entries.associateWith { rememberScrollState() }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollStates.getValue(tab))
                .padding(bottom = 24.dp),
        ) {
            when (tab) {
                AppearanceTab.THEME -> ThemeTab(settings, viewModel)
                AppearanceTab.COLOURS -> ColoursTab(settings, viewModel)
                AppearanceTab.RING -> RingTab(ringDraft, viewModel, onDraft = { change -> ringDraft = change(ringDraft) })
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset appearance?") },
            text = { Text("Theme, colours and ring style go back to their defaults. Your data isn't affected.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    viewModel.resetAppearance()
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

/** A miniature of the real app — ring, button, chip, switch and palette — drawn with the live theme. */
@Composable
private fun AppearancePreview() {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.background,
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            FocusRing(progress = 0.62f, animate = true, modifier = Modifier.size(128.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("25", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                    Text("mins", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { Text("Start", style = MaterialTheme.typography.labelLarge) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                        Text("Focus", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = true, onCheckedChange = null)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.surfaceContainerHighest).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, scheme.outlineVariant, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillTabs(selected: AppearanceTab, ringStyle: RingStyle, onSelect: (AppearanceTab) -> Unit) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(4.dp)) {
            AppearanceTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Surface(
                    onClick = { onSelect(tab) },
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (tab == AppearanceTab.RING) {
                            // The Ring tab's icon is a circle drawn in the currently selected style.
                            RingStyleIcon(style = ringStyle, color = LocalContentColor.current, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

// -- Theme tab

@Composable
private fun ThemeTab(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionLabel("Mode")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeMode.entries.forEach { mode ->
            ThemeModeTile(
                mode = mode,
                pureBlack = settings.pureBlack,
                selected = settings.themeMode == mode,
                modifier = Modifier.weight(1f),
            ) { viewModel.update { it.copy(themeMode = mode) } }
        }
    }

    SectionLabel("Dark mode")
    SettingsGroup {
        SwitchRow(Icons.Filled.DarkMode, "Pure black (AMOLED)", "True black backgrounds, easier on OLED batteries", settings.pureBlack) { on ->
            viewModel.update { it.copy(pureBlack = on) }
        }
    }
}

/** A tiny drawing of the theme: light, dark, or split for "follow the system". */
@Composable
private fun ThemeModeTile(
    mode: ThemeMode,
    pureBlack: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val light = Color(0xFFF4F4F4)
    val dark = if (pureBlack) Color.Black else Color(0xFF1E1E1E)
    val accent = MaterialTheme.colorScheme.primary
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onClick),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                when (mode) {
                    ThemeMode.SYSTEM -> {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(light))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(dark))
                    }
                    ThemeMode.LIGHT -> Box(modifier = Modifier.fillMaxSize().background(light))
                    ThemeMode.DARK -> Box(modifier = Modifier.fillMaxSize().background(dark))
                }
            }
            // A little "button" in the accent colour so the tile reads as an app screen.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(width = 44.dp, height = 10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            mode.name.lowercase().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        )
    }
}

// -- Colours tab

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColoursTab(settings: AppSettings, viewModel: SettingsViewModel) {
    val customColorActive = !settings.useDynamicColor || !supportsDynamicColor

    SectionLabel("Source")
    SettingsGroup {
        SwitchRow(
            icon = Icons.Filled.Wallpaper,
            title = "Material You",
            subtitle = if (supportsDynamicColor) "Match your wallpaper colours" else "Needs Android 12 or newer",
            checked = settings.useDynamicColor && supportsDynamicColor,
            enabled = supportsDynamicColor,
        ) { on -> viewModel.update { it.copy(useDynamicColor = on) } }
    }
    if (!customColorActive) {
        Text(
            "Pick an accent below to use your own colours instead.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
    }

    SectionLabel("Accent")
    SettingsGroup {
        Column(
            modifier = Modifier
                .padding(16.dp)
                // Dimmed (but still usable) while Material You is in charge of colours.
                .alpha(if (customColorActive) 1f else 0.55f),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 4,
            ) {
                AppSettings.PRESET_SEED_COLORS.forEach { argb ->
                    ColorSwatch(
                        color = Color(argb),
                        selected = customColorActive && settings.seedColor == argb,
                        enabled = true,
                    ) { viewModel.update { it.copy(seedColor = argb, useDynamicColor = false) } }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Custom hue", style = MaterialTheme.typography.titleSmall)
            HueSlider(
                seedColor = settings.seedColor,
                enabled = true,
                onHuePicked = { argb -> viewModel.update { it.copy(seedColor = argb, useDynamicColor = false) } },
            )
        }
    }

    SectionLabel("Palette style")
    PaletteStyleGrid(settings, customColorActive) { style ->
        viewModel.update { it.copy(paletteStyle = style, useDynamicColor = false) }
    }
}

/** Each palette style shows the three key colours it would produce from the current accent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteStyleGrid(
    settings: AppSettings,
    customColorActive: Boolean,
    onPick: (PaletteStyleOption) -> Unit,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val previews = remember(settings.seedColor, dark) {
        PaletteStyleOption.entries.associateWith { style ->
            val scheme = com.materialkolor.dynamicColorScheme(
                seedColor = Color(settings.seedColor),
                isDark = dark,
                isAmoled = false,
                style = style.toKolorStyle(),
            )
            listOf(scheme.primary, scheme.secondary, scheme.tertiary)
        }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 3,
    ) {
        PaletteStyleOption.entries.forEach { style ->
            val selected = customColorActive && settings.paletteStyle == style
            Surface(
                onClick = { onPick(style) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                        previews.getValue(style).forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(style.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

private fun PaletteStyleOption.toKolorStyle(): com.materialkolor.PaletteStyle =
    com.materialkolor.PaletteStyle.valueOf(name)

// -- Ring tab

@Composable
private fun RingTab(
    ring: RingSettings,
    viewModel: SettingsViewModel,
    onDraft: ((RingSettings) -> RingSettings) -> Unit,
) {

    SectionLabel("Style")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RingStyle.entries.forEach { style ->
            val selected = ring.style == style
            Surface(
                onClick = { viewModel.updateRing { it.copy(style = style) } },
                shape = RoundedCornerShape(20.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    FocusRing(
                        progress = 0.7f,
                        // Same settings, just this style, with thickness capped so it reads at this size.
                        ring = ring.copy(style = style, thickness = ring.thickness.coerceAtMost(7f), waveAmplitude = ring.waveAmplitude.coerceAtMost(3f)),
                        modifier = Modifier.size(64.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(style.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    SectionLabel("Shape")
    SettingsGroup {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            LabeledSlider(
                label = "Thickness",
                value = ring.thickness,
                range = 3f..20f,
                valueLabel = { "${it.roundToInt()} dp" },
                onLiveChange = { v -> onDraft { it.copy(thickness = v) } },
            ) { v -> viewModel.updateRing { it.copy(thickness = v) } }
            if (ring.style == RingStyle.WAVY) {
                LabeledSlider(
                    label = "Wave height",
                    value = ring.waveAmplitude,
                    range = 1f..8f,
                    valueLabel = { "${it.roundToInt()} dp" },
                    onLiveChange = { v -> onDraft { it.copy(waveAmplitude = v) } },
                ) { v -> viewModel.updateRing { it.copy(waveAmplitude = v) } }
                LabeledSlider(
                    label = "Waves",
                    value = ring.waveCount.toFloat(),
                    range = 6f..30f,
                    valueLabel = { "${it.roundToInt()}" },
                    steps = 23,
                    onLiveChange = { v -> onDraft { it.copy(waveCount = v.roundToInt()) } },
                ) { v -> viewModel.updateRing { it.copy(waveCount = v.roundToInt()) } }
            }
        }
    }

    SectionLabel("Details")
    SettingsGroup {
        SwitchRow(Icons.Filled.AllInclusive, "Show track", "Faint ring behind the progress", ring.showTrack) { on ->
            viewModel.updateRing { it.copy(showTrack = on) }
        }
        // Wavy rings can drift; solid and dashed rings can fade instead.
        if (ring.style == RingStyle.WAVY) {
            SwitchRow(Icons.Filled.AutoAwesome, "Animate wave", "Let the wave drift while a session runs", ring.animate) { on ->
                viewModel.updateRing { it.copy(animate = on) }
            }
        } else {
            SwitchRow(Icons.Filled.Gradient, "Fade", "Colour fades from the start towards the current time", ring.fade) { on ->
                onDraft { it.copy(fade = on) }
                viewModel.updateRing { it.copy(fade = on) }
            }
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.Black.copy(alpha = 0.7f))
    }
}

@Composable
private fun HueSlider(seedColor: Int, enabled: Boolean, onHuePicked: (Int) -> Unit) {
    val initialHue = remember(seedColor) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seedColor, hsv)
        hsv[0]
    }
    var hue by remember(seedColor) { mutableFloatStateOf(initialHue) }
    val rainbow = remember { Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 0.6f, 0.9f) }) }

    Column {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(rainbow),
        )
        Slider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = { onHuePicked(Color.hsv(hue, 0.6f, 0.85f).toArgb()) },
            valueRange = 0f..359f,
            enabled = enabled,
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: (Float) -> String,
    steps: Int = 0,
    onLiveChange: (Float) -> Unit = {},
    onChange: (Float) -> Unit,
) {
    // Local state while dragging (reported live for previews); persisted only on release so
    // DataStore isn't written 60 times a second.
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueLabel(local), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = local,
            onValueChange = {
                local = it
                onLiveChange(it)
            },
            onValueChangeFinished = { onChange(local) },
            valueRange = range,
            steps = steps,
        )
    }
}

// ---- Data -------------------------------------------------------------------------------

@Composable
private fun DataPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now().toString() }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportJson)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importJson)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(viewModel::setAutoBackupFolder)
    }
    val folderName = remember(settings.autoBackupFolderUri) {
        settings.autoBackupFolderUri?.let { DocumentFile.fromTreeUri(context, Uri.parse(it))?.name ?: "Selected folder" }
    }

    Column {
        SubPageHeader("Data management", "Settings", onBack)

        SectionLabel("Export data")
        SettingsGroup {
            SettingsRow(Icons.Filled.TableChart, "Export to CSV", "Best for spreadsheets and manual analysis", onClick = {
                csvLauncher.launch("facedown-oss-sessions-$today.csv")
            })
            SettingsRow(Icons.Filled.Save, "Create backup (JSON)", "Best for moving to a new phone", onClick = {
                jsonLauncher.launch("facedown-oss-backup-$today.json")
            })
        }

        SectionLabel("Restore data")
        SettingsGroup {
            SettingsRow(Icons.Filled.Download, "Import from backup", "Merge sessions from a JSON backup", onClick = {
                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
            })
        }

        SectionLabel("Online backup")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Outlined.FolderOpen,
                title = "Auto-backup folder",
                subtitle = folderName?.let { "Backing up to “$it” after every session" }
                    ?: "Off — pick a folder (e.g. Google Drive or Nextcloud) to sync your history",
                onClick = { folderLauncher.launch(null) },
            )
            if (settings.autoBackupFolderUri != null) {
                SettingsRow(Icons.Filled.CloudUpload, "Back up now", null, onClick = viewModel::backupNow)
                SettingsRow(Icons.Filled.Person, "Turn off auto-backup", null, onClick = { viewModel.setAutoBackupFolder(null) })
            }
            SettingsRow(
                icon = Icons.Filled.Cloud,
                title = "Google account backup",
                subtitle = "If device backup is on, Android also saves your history and settings to your Google account and restores them on a new phone.",
            )
        }

        SectionLabel("Delete data")
        SettingsGroup {
            SettingsRow(Icons.Filled.DeleteForever, "Clear history", "Delete all sessions permanently", onClick = { confirmClear = true })
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all history?") },
            text = { Text("Every session will be deleted permanently. Your categories, presets and settings are kept. Consider creating a backup first.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearHistory()
                }) { Text("Delete everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

// ---- Credits ----------------------------------------------------------------------------

private data class LibraryCredit(val name: String, val license: String, val url: String)

private val libraries = listOf(
    LibraryCredit("Kotlin & kotlinx.coroutines", "Apache 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    LibraryCredit("Jetpack Compose & Material 3", "Apache 2.0", "https://developer.android.com/jetpack/compose"),
    LibraryCredit("AndroidX Room", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/room"),
    LibraryCredit("AndroidX DataStore", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/datastore"),
    LibraryCredit("AndroidX Lifecycle & Activity", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/lifecycle"),
    LibraryCredit("MaterialKolor", "MIT", "https://github.com/jordond/MaterialKolor"),
)

@Composable
private fun CreditsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    Column {
        SubPageHeader("Credits", "Settings", onBack)

        SectionLabel("Maintainer")
        SettingsGroup {
            SettingsRow(Icons.Filled.Person, "Mujtaba Ali", "@Mujtaba0150 on GitHub", onClick = {
                context.openUrl("https://github.com/Mujtaba0150")
            })
        }

        SectionLabel("Contributors")
        SettingsGroup {
            SettingsRow(Icons.Filled.Groups, "Everyone who contributed", "See the full list on GitHub", onClick = {
                context.openUrl("$REPO_URL/graphs/contributors")
            })
            SettingsRow(Icons.Filled.Code, "Want to help?", "Issues and pull requests are welcome", onClick = { context.openUrl(REPO_URL) })
        }

        SectionLabel("Inspiration")
        SettingsGroup {
            SettingsRow(
                Icons.Filled.Timer,
                "FaceDown",
                "The flip-to-focus idea comes from FaceDown. FaceDown OSS is an independent, open-source take on it.",
            )
        }

        SectionLabel("Open-source libraries")
        SettingsGroup {
            libraries.forEach { lib ->
                SettingsRow(Icons.Filled.Code, lib.name, lib.license, onClick = { context.openUrl(lib.url) })
            }
        }
    }
}

private fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
