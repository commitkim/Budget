package com.geonwoo.budget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.geonwoo.budget.data.datastore.AccentPalette

private fun lightColors(accent: AccentPalette) = lightColorScheme(
    primary = Color(accent.primaryHex),
    onPrimary = Color.White,
    primaryContainer = Color(accent.softHex),
    onPrimaryContainer = Color(accent.darkHex),
    secondary = Income,
    onSecondary = Color.White,
    tertiary = Expense,
    onTertiary = Color.White,
    background = Color(accent.bgLightHex),
    onBackground = TextPrimaryLight,
    surface = Color(accent.bgLightHex),
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(accent.chipLightHex),
    onSurfaceVariant = TextSecondaryLight,
    error = Expense,
    onError = Color.White,
    outline = Color(0xFFD5DCE6),
    outlineVariant = Color(accent.chipLightHex),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(accent.chipLightHex),
    surfaceContainerHighest = Color(accent.chipLightHex),
    surfaceContainerLow = Color.White,
    surfaceContainerLowest = Color.White
)

private fun darkColors(accent: AccentPalette) = darkColorScheme(
    primary = Color(accent.primaryHex),
    onPrimary = Color.White,
    primaryContainer = Color(accent.darkHex).copy(alpha = 0.28f),
    onPrimaryContainer = Color(accent.softHex),
    secondary = Income,
    onSecondary = Color.White,
    tertiary = Expense,
    onTertiary = Color.White,
    background = BgDark,
    onBackground = TextPrimaryDark,
    surface = BgDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondaryDark,
    error = Expense,
    onError = Color.White,
    outline = DividerDark,
    outlineVariant = DividerDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDark,
    surfaceContainerHighest = CardDark,
    surfaceContainerLow = BgDark,
    surfaceContainerLowest = BgDark
)

@Composable
expect fun SystemBarAppearance(colorScheme: ColorScheme)

@Composable
fun BudgetBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentPalette = AccentPalette.BLUE,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkColors(accent) else lightColors(accent)
    SystemBarAppearance(colorScheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
