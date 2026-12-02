package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val MaradyDarkColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = BgDeep,
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentStrong,
    secondary = AccentStrong,
    onSecondary = BgDeep,
    secondaryContainer = BgCardHover,
    onSecondaryContainer = TextMain,
    tertiary = Success,
    onTertiary = BgDeep,
    background = BgDeep,
    onBackground = TextMain,
    surface = BgSurface,
    onSurface = TextMain,
    surfaceVariant = BgCard,
    onSurfaceVariant = TextDim,
    surfaceContainer = BgCard,
    surfaceContainerHigh = BgElevated,
    outline = BorderSoft,
    outlineVariant = BorderSubtle,
    error = Danger,
    onError = BgDeep,
    errorContainer = DangerSoft,
    onErrorContainer = DangerText,
)

@Composable
fun MaradyTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MaradyDarkColorScheme,
            typography = MaradyTypography,
            content = content,
        )
    }
}
