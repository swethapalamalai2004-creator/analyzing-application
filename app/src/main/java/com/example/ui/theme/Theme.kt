package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ForesightExtendedColors(
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val onNegativeContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val chartSeries: List<Color>,
    val forecastLine: Color
)

private val LightExtendedColors = ForesightExtendedColors(
    positive = Emerald500,
    positiveContainer = Emerald100,
    onPositiveContainer = Emerald600,
    warning = Amber500,
    warningContainer = Amber100,
    onWarningContainer = Amber600,
    negative = Coral500,
    negativeContainer = Coral100,
    onNegativeContainer = Coral600,
    heroStart = Cobalt900,
    heroEnd = Cobalt700,
    chartSeries = ChartSeriesLight,
    forecastLine = Emerald500
)

private val DarkExtendedColors = ForesightExtendedColors(
    positive = Emerald400,
    positiveContainer = Emerald950,
    onPositiveContainer = Emerald200,
    warning = Amber400,
    warningContainer = Amber950,
    onWarningContainer = Amber100,
    negative = Coral400,
    negativeContainer = Coral950,
    onNegativeContainer = Coral100,
    heroStart = Cobalt900,
    heroEnd = Cobalt800,
    chartSeries = ChartSeriesDark,
    forecastLine = Emerald400
)

private val LightColors = lightColorScheme(
    primary = Cobalt800,
    onPrimary = Color.White,
    primaryContainer = Cobalt100,
    onPrimaryContainer = Cobalt900,
    secondary = Emerald500,
    onSecondary = Color.White,
    secondaryContainer = Emerald100,
    onSecondaryContainer = Emerald600,
    tertiary = Sky500,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = Coral500,
    onError = Color.White,
    errorContainer = Coral100,
    onErrorContainer = Coral600
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Cobalt900,
    primaryContainer = Cobalt700,
    onPrimaryContainer = Cobalt50,
    secondary = Emerald400,
    onSecondary = Emerald950,
    secondaryContainer = Emerald950,
    onSecondaryContainer = Emerald200,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Cobalt900,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Coral400,
    onError = Coral950,
    errorContainer = Coral950,
    onErrorContainer = Coral100
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalForesightColors = staticCompositionLocalOf { LightExtendedColors }

object ForesightTheme {
    val extendedColors: ForesightExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalForesightColors.current
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalForesightColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
