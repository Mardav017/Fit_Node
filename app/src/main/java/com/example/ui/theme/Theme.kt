package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FitNodeDarkScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = OnElectricLime,
    primaryContainer = LimeContainerDark,
    onPrimaryContainer = OnLimeContainerDark,
    secondary = CompletedEmerald,
    onSecondary = OnElectricLime,
    secondaryContainer = ElevatedCharcoal,
    onSecondaryContainer = PureTextDark,
    tertiary = PrGold,
    onTertiary = OnElectricLime,
    tertiaryContainer = PrGoldContainer,
    onTertiaryContainer = PrGold,
    background = ObsidianBlack,
    onBackground = PureTextDark,
    surface = CharcoalSurface,
    onSurface = PureTextDark,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = MutedTextDark,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = ElevatedCharcoal,
    surfaceContainerHigh = HighSurfaceCharcoal,
    surfaceContainerHighest = HighSurfaceCharcoal,
    outline = SubtleBorderDark,
    outlineVariant = SubtleBorderDark,
    error = FailureCrimson,
    onError = ObsidianBlack
)

private val FitNodeLightScheme = lightColorScheme(
    primary = SportLimeLight,
    onPrimary = OnSportLimeLight,
    primaryContainer = LimeContainerLight,
    onPrimaryContainer = OnLimeContainerLight,
    secondary = SportLimeLight,
    onSecondary = OnSportLimeLight,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = PureTextLight,
    tertiary = WarmupAmber,
    onTertiary = PureTextLight,
    background = LightBackground,
    onBackground = PureTextLight,
    surface = LightSurface,
    onSurface = PureTextLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedTextLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = SubtleBorderLight,
    outlineVariant = SubtleBorderLight,
    error = FailureCrimson,
    onError = LightSurface
)

val FitNodeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FitNodeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FitNodeDarkScheme else FitNodeLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = FitNodeTypography,
        shapes = FitNodeShapes,
        content = content
    )
}
