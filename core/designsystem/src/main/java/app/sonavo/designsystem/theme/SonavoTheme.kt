package app.sonavo.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import app.sonavo.model.ColorPalettePreset
import app.sonavo.model.ThemePreference

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun SonavoTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    colorPalette: ColorPalettePreset = ColorPalettePreset.SAGE,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> darkSchemeFor(colorPalette)
        else -> lightSchemeFor(colorPalette)
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonavoTypography,
            shapes = SonavoShapes,
            content = content,
        )
    }
}
