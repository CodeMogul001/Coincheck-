package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val CoincheckLightColorScheme = lightColorScheme(
    primary = GeckoGreen,
    onPrimary = White,
    primaryContainer = GeckoBrightGreen,
    onPrimaryContainer = InkPrimary,
    secondary = GeckoSuccess,
    onSecondary = White,
    secondaryContainer = SafeContainer,
    onSecondaryContainer = SafeContent,
    tertiary = GeckoWarning,
    onTertiary = CautionContent,
    error = GeckoDanger,
    onError = White,
    errorContainer = AvoidContainer,
    onErrorContainer = AvoidContent,
    background = White,
    onBackground = InkPrimary,
    surface = White,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = BorderLight,
    outlineVariant = SurfaceMuted
)

@Composable
fun CoincheckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CoincheckLightColorScheme,
        typography = CoincheckTypography,
        content = content
    )
}
