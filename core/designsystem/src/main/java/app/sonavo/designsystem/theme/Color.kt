package app.sonavo.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import app.sonavo.model.ColorPalettePreset

// Superfícies neutras do protótipo Material You (Light & Dark)
private val LightSurface = Color(0xFFF8FAF0)
private val LightSurfaceContainerLow = Color(0xFFF2F5EA)
private val LightSurfaceContainer = Color(0xFFECEFE4)
private val LightSurfaceContainerHigh = Color(0xFFE6E9DF)
private val LightSurfaceContainerHighest = Color(0xFFE0E4D9)
private val LightOnSurface = Color(0xFF191D16)
private val LightOnSurfaceVariant = Color(0xFF43483E)
private val LightOutlineVariant = Color(0xFFC3C8BC)

private val DarkSurface = Color(0xFF11140F)
private val DarkSurfaceContainerLow = Color(0xFF191D16)
private val DarkSurfaceContainer = Color(0xFF1D211A)
private val DarkSurfaceContainerHigh = Color(0xFF282B24)
private val DarkSurfaceContainerHighest = Color(0xFF32362E)
private val DarkOnSurface = Color(0xFFE1E4DA)
private val DarkOnSurfaceVariant = Color(0xFFC3C8BC)
private val DarkOutlineVariant = Color(0xFF43483E)

fun lightSchemeFor(preset: ColorPalettePreset): ColorScheme = when (preset) {
    ColorPalettePreset.SAGE -> lightColorScheme(
        primary = Color(0xFF386A20),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFB8F397),
        onPrimaryContainer = Color(0xFF072100),
        secondary = Color(0xFF55624C),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD9E7CB),
        onSecondaryContainer = Color(0xFF131F0D),
        tertiary = Color(0xFF386666),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFBBEBEB),
        onTertiaryContainer = Color(0xFF002020),
        background = LightSurface,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceContainerHigh,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = LightSurfaceContainerHighest,
        outline = Color(0xFF74796D),
        outlineVariant = LightOutlineVariant,
    )
    ColorPalettePreset.LAVENDER -> lightColorScheme(
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF21005D),
        secondary = Color(0xFF625B71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8),
        onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF7D5260),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E4),
        onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFEF7FF),
        onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFEF7FF),
        onSurface = Color(0xFF1D1B20),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F2FA),
        surfaceContainer = Color(0xFFF3EDF7),
        surfaceContainerHigh = Color(0xFFECE6F0),
        surfaceContainerHighest = Color(0xFFE6E0E9),
        onSurfaceVariant = Color(0xFF49454F),
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),
    )
    ColorPalettePreset.TERRACOTTA -> lightColorScheme(
        primary = Color(0xFF9C4146),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDADA),
        onPrimaryContainer = Color(0xFF40000A),
        secondary = Color(0xFF775657),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF4DDDC),
        onSecondaryContainer = Color(0xFF2C1516),
        tertiary = Color(0xFF775652),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDAD5),
        onTertiaryContainer = Color(0xFF2C1512),
        background = Color(0xFFFFF8F7),
        onBackground = Color(0xFF22191A),
        surface = Color(0xFFFFF8F7),
        onSurface = Color(0xFF22191A),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFF0F0),
        surfaceContainer = Color(0xFFFCEAE9),
        surfaceContainerHigh = Color(0xFFF6E4E3),
        surfaceContainerHighest = Color(0xFFF0DEDE),
        onSurfaceVariant = Color(0xFF524343),
        outline = Color(0xFF857373),
        outlineVariant = Color(0xFFD7C1C1),
    )
    ColorPalettePreset.OCEAN -> lightColorScheme(
        primary = Color(0xFF006493),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCAE6FF),
        onPrimaryContainer = Color(0xFF001E30),
        secondary = Color(0xFF50606F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD3E5F5),
        onSecondaryContainer = Color(0xFF0C1D29),
        tertiary = Color(0xFF4F5C92),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDCE1FF),
        onTertiaryContainer = Color(0xFF06164B),
        background = Color(0xFFF7F9FF),
        onBackground = Color(0xFF181C20),
        surface = Color(0xFFF7F9FF),
        onSurface = Color(0xFF181C20),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1F4FA),
        surfaceContainer = Color(0xFFEBEEF4),
        surfaceContainerHigh = Color(0xFFE5E8EE),
        surfaceContainerHighest = Color(0xFFDFE3E9),
        onSurfaceVariant = Color(0xFF41474D),
        outline = Color(0xFF71787E),
        outlineVariant = Color(0xFFC1C7CE),
    )
}

fun darkSchemeFor(preset: ColorPalettePreset): ColorScheme = when (preset) {
    ColorPalettePreset.SAGE -> darkColorScheme(
        primary = Color(0xFF9DD67D),
        onPrimary = Color(0xFF103800),
        primaryContainer = Color(0xFF205107),
        onPrimaryContainer = Color(0xFFB8F397),
        secondary = Color(0xFFBCCBB0),
        onSecondary = Color(0xFF273420),
        secondaryContainer = Color(0xFF3B4B32),
        onSecondaryContainer = Color(0xFFD9E7CB),
        tertiary = Color(0xFFA0CFCF),
        onTertiary = Color(0xFF003737),
        tertiaryContainer = Color(0xFF1E4D4D),
        onTertiaryContainer = Color(0xFFBBEBEB),
        background = DarkSurface,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceContainerHigh,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFF0C0F0A),
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceContainerHighest,
        outline = Color(0xFF8D9386),
        outlineVariant = DarkOutlineVariant,
    )
    ColorPalettePreset.LAVENDER -> darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B),
        onPrimaryContainer = Color(0xFFEADDFF),
        secondary = Color(0xFFCCC2DC),
        onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458),
        onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8),
        onTertiary = Color(0xFF492532),
        tertiaryContainer = Color(0xFF633B48),
        onTertiaryContainer = Color(0xFFFFD8E4),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE6E0E9),
        surface = Color(0xFF141218),
        onSurface = Color(0xFFE6E0E9),
        surfaceContainerLowest = Color(0xFF0F0D13),
        surfaceContainerLow = Color(0xFF1D1B20),
        surfaceContainer = Color(0xFF211F26),
        surfaceContainerHigh = Color(0xFF2B2930),
        surfaceContainerHighest = Color(0xFF36343B),
        onSurfaceVariant = Color(0xFFCAC4D0),
        outline = Color(0xFF938F99),
        outlineVariant = Color(0xFF49454F),
    )
    ColorPalettePreset.TERRACOTTA -> darkColorScheme(
        primary = Color(0xFFFFB3B4),
        onPrimary = Color(0xFF5F131B),
        primaryContainer = Color(0xFF7E2930),
        onPrimaryContainer = Color(0xFFFFDADA),
        secondary = Color(0xFFE6BDBA),
        onSecondary = Color(0xFF442929),
        secondaryContainer = Color(0xFF5D3F40),
        onSecondaryContainer = Color(0xFFF4DDDC),
        tertiary = Color(0xFFE7BDB7),
        onTertiary = Color(0xFF442926),
        tertiaryContainer = Color(0xFF5D3F3B),
        onTertiaryContainer = Color(0xFFFFDAD5),
        background = Color(0xFF1A1112),
        onBackground = Color(0xFFF0DEDF),
        surface = Color(0xFF1A1112),
        onSurface = Color(0xFFF0DEDF),
        surfaceContainerLowest = Color(0xFF140C0D),
        surfaceContainerLow = Color(0xFF22191A),
        surfaceContainer = Color(0xFF271D1E),
        surfaceContainerHigh = Color(0xFF322728),
        surfaceContainerHighest = Color(0xFF3D3233),
        onSurfaceVariant = Color(0xFFD7C1C1),
        outline = Color(0xFF9F8C8C),
        outlineVariant = Color(0xFF524343),
    )
    ColorPalettePreset.OCEAN -> darkColorScheme(
        primary = Color(0xFF8DCDFF),
        onPrimary = Color(0xFF00344F),
        primaryContainer = Color(0xFF004B70),
        onPrimaryContainer = Color(0xFFCAE6FF),
        secondary = Color(0xFFB7C9D9),
        onSecondary = Color(0xFF22323F),
        secondaryContainer = Color(0xFF384956),
        onSecondaryContainer = Color(0xFFD3E5F5),
        tertiary = Color(0xFFB8C4FF),
        onTertiary = Color(0xFF1F2C61),
        tertiaryContainer = Color(0xFF374379),
        onTertiaryContainer = Color(0xFFDCE1FF),
        background = Color(0xFF101418),
        onBackground = Color(0xFFE0E2E8),
        surface = Color(0xFF101418),
        onSurface = Color(0xFFE0E2E8),
        surfaceContainerLowest = Color(0xFF0B0F12),
        surfaceContainerLow = Color(0xFF181C20),
        surfaceContainer = Color(0xFF1C2024),
        surfaceContainerHigh = Color(0xFF272A2F),
        surfaceContainerHighest = Color(0xFF31353A),
        onSurfaceVariant = Color(0xFFC1C7CE),
        outline = Color(0xFF8B9198),
        outlineVariant = Color(0xFF41474D),
    )
}

// Cores do disco de vinil e acentos ambientais para Cover Flow / Now Playing
val VinylGrooveDark = Color(0xFF16141A)
val VinylEdgeSheen = Color(0xFF2E2A36)
val VinylHighlightRing = Color(0xFF474152)

val AmbientWarmCoral = Color(0xFFD95D39)
val AmbientMidnightViolet = Color(0xFF7F5AF0)
val AmbientBotanicalSage = Color(0xFF386A20)
