package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PremiumDarkColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = PureWhite,
    primaryContainer = DarkGrey,
    onPrimaryContainer = NeonSilver,
    secondary = ElectricIndigo,
    onSecondary = PureWhite,
    tertiary = StoryGradientMiddle,
    onTertiary = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = PremiumSlate,
    onSurface = PureWhite,
    surfaceVariant = DarkGrey,
    onSurfaceVariant = MutedGrey,
    outline = DarkGrey
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force premium dark by default
    dynamicColor: Boolean = false, // Always use our custom curated luxury theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PremiumDarkColorScheme,
        typography = Typography,
        content = content
    )
}
