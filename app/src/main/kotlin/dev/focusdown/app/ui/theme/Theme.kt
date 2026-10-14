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
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.PaletteStyleOption
import dev.focusdown.app.data.settings.RingSettings
import dev.focusdown.app.data.settings.ThemeMode
import dev.focusdown.app.data.settings.GridLayout

/** Ring appearance, provided app-wide so every ring (home, session, settings preview) matches. */
val LocalRingSettings = staticCompositionLocalOf { RingSettings() }

/** The consistency grid's layout, provided app-wide like the ring (Stats, settings preview). */
val LocalGridLayout = staticCompositionLocalOf { GridLayout.HALF_YEAR }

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
            )
        }
        if (pureBlack) base.toPureBlack() else base
    }

    CompositionLocalProvider(LocalRingSettings provides settings.ring, LocalGridLayout provides settings.gridLayout) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

/** AMOLED: true-black backgrounds, with containers kept just off-black so cards still read as cards. */
private fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
)

private fun PaletteStyleOption.toKolor(): PaletteStyle = when (this) {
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
