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
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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

private enum class SettingsPage { MAIN, TIMER, APPEARANCE, DATA, CREDITS }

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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
    ) {
        item {
            when (page) {
                SettingsPage.MAIN -> MainPage(onNavigate = { page = it })
                SettingsPage.TIMER -> TimerOptionsPage(current, viewModel, back)
                SettingsPage.APPEARANCE -> AppearancePage(current, viewModel, back)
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
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    Column {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ScreenTitle("Settings") }

        SectionLabel("Preferences")
        SettingsGroup {
            SettingsRow(Icons.Filled.Alarm, "Timer options", "Sounds, haptics, session defaults", onClick = { onNavigate(SettingsPage.TIMER) })
            SettingsRow(Icons.Filled.Palette, "Appearance", "Theme, colours, ring style", onClick = { onNavigate(SettingsPage.APPEARANCE) })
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
            SwitchRow(Icons.Filled.Lock, "No pause mode", "Lifting the phone never pauses or fails the session", settings.noPauseEnabled) { on ->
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppearancePage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val ring = settings.ring
    val customColorActive = !settings.useDynamicColor || !supportsDynamicColor

    Column {
        SubPageHeader("Appearance", "Settings", onBack)

        Spacer(modifier = Modifier.height(16.dp))
        AppearancePreview()

        SectionLabel("Theme")
        SettingsGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = ThemeMode.entries
                    modes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.update { it.copy(themeMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                        ) {
                            Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
            }
            SwitchRow(Icons.Filled.DarkMode, "Pure black (AMOLED)", "True black backgrounds in dark mode", settings.pureBlack) { on ->
                viewModel.update { it.copy(pureBlack = on) }
            }
        }

        SectionLabel("Colours")
        SettingsGroup {
            SwitchRow(
                icon = Icons.Filled.Wallpaper,
                title = "Material You",
                subtitle = if (supportsDynamicColor) "Use colours from your wallpaper" else "Needs Android 12 or newer",
                checked = settings.useDynamicColor && supportsDynamicColor,
                enabled = supportsDynamicColor,
            ) { on -> viewModel.update { it.copy(useDynamicColor = on) } }

            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    // Dimmed (but still usable) while Material You is in charge of colours.
                    .alpha(if (customColorActive) 1f else 0.55f),
            ) {
                Text("Accent colour", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppSettings.PRESET_SEED_COLORS.forEach { argb ->
                        ColorSwatch(
                            color = Color(argb),
                            selected = customColorActive && settings.seedColor == argb,
                            // Always tappable: picking a colour is how you leave Material You.
                            enabled = true,
                        ) { viewModel.update { it.copy(seedColor = argb, useDynamicColor = false) } }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Custom hue", style = MaterialTheme.typography.bodyMedium)
                HueSlider(
                    seedColor = settings.seedColor,
                    enabled = true,
                    onHuePicked = { argb -> viewModel.update { it.copy(seedColor = argb, useDynamicColor = false) } },
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("Palette style", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaletteStyleOption.entries.forEach { style ->
                        FilterChip(
                            selected = settings.paletteStyle == style,
                            onClick = { viewModel.update { it.copy(paletteStyle = style, useDynamicColor = false) } },
                            label = { Text(style.label) },
                        )
                    }
                }
            }
        }

        SectionLabel("Ring")
        SettingsGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Style", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val styles = RingStyle.entries
                    styles.forEachIndexed { index, style ->
                        SegmentedButton(
                            selected = ring.style == style,
                            onClick = { viewModel.updateRing { it.copy(style = style) } },
                            shape = SegmentedButtonDefaults.itemShape(index, styles.size),
                        ) {
                            Text(style.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }

                LabeledSlider("Thickness", ring.thickness, 3f..20f, "${ring.thickness.roundToInt()} dp") { v ->
                    viewModel.updateRing { it.copy(thickness = v) }
                }
                if (ring.style == RingStyle.WAVY) {
                    LabeledSlider("Wave height", ring.waveAmplitude, 1f..8f, "${ring.waveAmplitude.roundToInt()} dp") { v ->
                        viewModel.updateRing { it.copy(waveAmplitude = v) }
                    }
                    LabeledSlider("Waves", ring.waveCount.toFloat(), 6f..30f, "${ring.waveCount}", steps = 23) { v ->
                        viewModel.updateRing { it.copy(waveCount = v.roundToInt()) }
                    }
                }
            }
            SwitchRow(Icons.Filled.AllInclusive, "Show track", "Faint ring behind the progress", ring.showTrack) { on ->
                viewModel.updateRing { it.copy(showTrack = on) }
            }
            SwitchRow(
                icon = Icons.Filled.AutoAwesome,
                title = "Animate wave",
                subtitle = "Let the wave drift while a session runs",
                checked = ring.animate,
                enabled = ring.style == RingStyle.WAVY,
            ) { on -> viewModel.updateRing { it.copy(animate = on) } }
        }

        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(onClick = viewModel::resetAppearance, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Restore, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reset appearance")
        }
    }
}

/** Live preview: the ring as it'll look, plus the palette it's drawn from. */
@Composable
private fun AppearancePreview() {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(28.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            FocusRing(progress = 0.62f, animate = true, modifier = Modifier.size(140.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("25", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                    Text("mins", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Primary" to scheme.primary,
                    "Secondary" to scheme.secondaryContainer,
                    "Tertiary" to scheme.tertiaryContainer,
                    "Surface" to scheme.surfaceContainerHighest,
                ).forEach { (label, color) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, scheme.outlineVariant, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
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
    valueLabel: String,
    steps: Int = 0,
    onChange: (Float) -> Unit,
) {
    // Local state while dragging; persist on release so DataStore isn't written 60 times a second.
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = local,
            onValueChange = { local = it },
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
