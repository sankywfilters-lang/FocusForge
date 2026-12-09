package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppThemeStyle

private val MidnightNavyColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172B5E),
    onPrimaryContainer = ElectricBlueBright,
    secondary = RoyalPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF281C4F),
    onSecondaryContainer = LuminousViolet,
    tertiary = NeonCyan,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepNavyBg,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    outline = NavyOutline,
    error = RoseAlert,
    onError = Color.White
)

private val CosmicVioletColorScheme = MidnightNavyColorScheme.copy(
    primary = RoyalPurple,
    primaryContainer = Color(0xFF2B1C54),
    onPrimaryContainer = LuminousViolet,
    secondary = ElectricBlue,
    background = Color(0xFF06050F),
    surface = Color(0xFF0E0B22),
    surfaceVariant = Color(0xFF171336),
    surfaceContainer = Color(0xFF171336),
    surfaceContainerHigh = Color(0xFF201B4A)
)

private val ElectricObsidianColorScheme = MidnightNavyColorScheme.copy(
    primary = ElectricBlueBright,
    secondary = NeonCyan,
    background = Color(0xFF030408),
    surface = Color(0xFF080C18),
    surfaceVariant = Color(0xFF10182B),
    surfaceContainer = Color(0xFF10182B),
    surfaceContainerHigh = Color(0xFF17223B)
)

private val AuroraCyanColorScheme = MidnightNavyColorScheme.copy(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF0D3547),
    onPrimaryContainer = Color(0xFF8BE9FD),
    secondary = RoyalPurple,
    background = Color(0xFF040911),
    surface = Color(0xFF091322),
    surfaceVariant = Color(0xFF102036),
    surfaceContainer = Color(0xFF102036),
    surfaceContainerHigh = Color(0xFF162C47)
)

val FocusForgeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FocusForgeTheme(
    themeId: String = AppThemeStyle.MIDNIGHT_NAVY.id,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeId) {
        AppThemeStyle.COSMIC_VIOLET.id -> CosmicVioletColorScheme
        AppThemeStyle.ELECTRIC_OBSIDIAN.id -> ElectricObsidianColorScheme
        AppThemeStyle.AURORA_CYAN.id -> AuroraCyanColorScheme
        else -> MidnightNavyColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FocusForgeTypography,
        shapes = FocusForgeShapes,
        content = content
    )
}
