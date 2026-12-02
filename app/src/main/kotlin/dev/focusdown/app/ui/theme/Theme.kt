package dev.focusdown.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.hct.Hct
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.PaletteStyleOption
import dev.focusdown.app.data.settings.RingSettings
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.data.settings.GridLayout

/** Ring appearance, provided app-wide so every ring (home, session, settings preview) matches. */
val LocalRingSettings = staticCompositionLocalOf { RingSettings() }

/** The consistency grid's layout, provided app-wide like the ring (Stats, settings preview). */
val LocalGridLayout = staticCompositionLocalOf { GridLayout.RECENT }

/** The day weeks start on in Stats, from the "First day of the week" setting. */
val LocalFirstDayOfWeek = staticCompositionLocalOf { java.time.DayOfWeek.MONDAY }

/** Colour that rings the 1st of each month in the consistency grid, or null when that's off. */
val LocalMonthStartColor = staticCompositionLocalOf<Color?> { null }

/** Whether the consistency grid marks days that met their daily goal. */
val LocalShowGoalDots = staticCompositionLocalOf { true }

/**
 * Turns a seed colour (a preset or a picked hue) into the colour it actually becomes as an
 * accent — through the chosen palette style and light/dark theme — so a colour picked for
 * something else (like the month-start ring) matches the way the accent itself is made.
 */
val LocalSeedToColor = staticCompositionLocalOf<(Int) -> Color> { { Color(it) } }

/** True when Material You (wallpaper-based) colours can be used on this device. */
val supportsDynamicColor: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun FaceDownOssTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val pureBlack = darkTheme && settings.pureBlack
    val context = LocalContext.current

    val colorScheme = remember(settings.useDynamicColor, settings.seedColor, settings.paletteStyle, darkTheme, pureBlack) {
        val base: ColorScheme = if (settings.useDynamicColor && supportsDynamicColor) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            dynamicColorScheme(
                seedColor = Color(settings.seedColor),
                isDark = darkTheme,
                isAmoled = pureBlack,
                style = settings.paletteStyle.toKolor(),
            ).let { if (darkTheme) it else it.withBrighterPrimary() }
        }
        if (pureBlack) base.toPureBlack() else base
    }

    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    CompositionLocalProvider(
        LocalRingSettings provides settings.ring,
        LocalGridLayout provides settings.gridLayout,
        LocalFirstDayOfWeek provides settings.weekStart.firstDay(locale),
    ) {
        val seedToColor = remember(darkTheme, pureBlack, settings.paletteStyle) {
            val cache = HashMap<Int, Color>()
            val convert: (Int) -> Color = { seed ->
                cache.getOrPut(seed) {
                    dynamicColorScheme(
                        seedColor = Color(seed),
                        isDark = darkTheme,
                        isAmoled = pureBlack,
                        style = settings.paletteStyle.toKolor(),
                    ).let { if (darkTheme) it else it.withBrighterPrimary() }.primary
                }
            }
            convert
        }
        MaterialTheme(colorScheme = colorScheme) {
            val monthStart = if (settings.markMonthStarts) {
                settings.monthStartColor?.let(seedToColor) ?: colorScheme.tertiary
            } else {
                null
            }
            CompositionLocalProvider(
                LocalMonthStartColor provides monthStart,
                LocalShowGoalDots provides settings.showGoalDots,
                LocalSeedToColor provides seedToColor,
                content = content,
            )
        }
    }
}

/** AMOLED: true-black backgrounds, with containers kept just off-black so cards still read as cards. */
internal fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
)

/**
 * Material's light themes put the accent at tone 40, which turns most seeds dark and muddy
 * (orange becomes brown). Lift it a little and raise its chroma (a grey Monochrome accent stays grey),
 * keeping white text on it (about 3.9:1 against white at tone 54).
 */
internal fun ColorScheme.withBrighterPrimary(): ColorScheme {
    val hct = Hct.fromInt(primary.toArgb())
    val lifted = Hct.from(hct.hue, hct.chroma * 1.4, 54.0)
    return copy(primary = Color(lifted.toInt()), onPrimary = Color.White)
}

internal fun PaletteStyleOption.toKolor(): PaletteStyle = when (this) {
    PaletteStyleOption.TonalSpot -> PaletteStyle.TonalSpot
    PaletteStyleOption.Vibrant -> PaletteStyle.Vibrant
    PaletteStyleOption.Expressive -> PaletteStyle.Expressive
    PaletteStyleOption.Rainbow -> PaletteStyle.Rainbow
    PaletteStyleOption.FruitSalad -> PaletteStyle.FruitSalad
    PaletteStyleOption.Fidelity -> PaletteStyle.Fidelity
    PaletteStyleOption.Content -> PaletteStyle.Content
    PaletteStyleOption.Neutral -> PaletteStyle.Neutral
    PaletteStyleOption.Monochrome -> PaletteStyle.Monochrome
}
