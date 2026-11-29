package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KopiKasirShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KopiKasirTheme(
    darkTheme: Boolean = false,
    accentTheme: AppAccentTheme = AppAccentTheme.QILO_BLUE,
    content: @Composable () -> Unit
) {
    val palette = buildKopiKasirPalette(isDark = darkTheme, accent = accentTheme)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color(0xFF0A0F0D),
            primaryContainer = palette.container,
            onPrimaryContainer = palette.deep,
            secondary = palette.deep,
            onSecondary = Color(0xFF0A0F0D),
            secondaryContainer = palette.chipSurface,
            onSecondaryContainer = palette.inkDark,
            tertiary = palette.primary,
            onTertiary = Color(0xFF0A0F0D),
            tertiaryContainer = palette.container,
            onTertiaryContainer = palette.deep,
            background = palette.subtleBg,
            onBackground = palette.inkDark,
            surface = palette.canvas,
            onSurface = palette.inkDark,
            surfaceVariant = palette.chipSurface,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color(0xFF2B0B0B),
            errorContainer = palette.dangerContainer,
            onErrorContainer = palette.danger
        )
    } else {
        val lightOnPrimary = if (accentTheme == AppAccentTheme.QILO_MINT) {
            Color(0xFF042F21)
        } else {
            Color.White
        }
        lightColorScheme(
            primary = palette.primary,
            onPrimary = lightOnPrimary,
            primaryContainer = palette.container,
            onPrimaryContainer = palette.deep,
            secondary = palette.deep,
            onSecondary = Color.White,
            secondaryContainer = palette.chipSurface,
            onSecondaryContainer = palette.inkDark,
            tertiary = palette.primary,
            onTertiary = Color.White,
            tertiaryContainer = palette.container,
            onTertiaryContainer = palette.deep,
            background = palette.canvas,
            onBackground = palette.inkDark,
            surface = palette.canvas,
            onSurface = palette.inkDark,
            surfaceVariant = palette.chipSurface,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerContainer,
            onErrorContainer = palette.danger
        )
    }

    CompositionLocalProvider(LocalKopiKasirPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KopiKasirTypography,
            shapes = KopiKasirShapes,
            content = content
        )
    }
}
