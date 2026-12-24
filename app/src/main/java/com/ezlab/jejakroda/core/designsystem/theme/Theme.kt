package com.ezlab.jejakroda.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.ezlab.jejakroda.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = PureWhite,
    primaryContainer = MidnightNavyContainer,
    onPrimaryContainer = OffWhiteText,
    secondary = LimeGreen,
    onSecondary = MidnightNavy,
    secondaryContainer = LimeGreenSubtleLight,
    onSecondaryContainer = LimeGreenOnSubtleLight,
    tertiary = StatusInfoLight,
    onTertiary = PureWhite,
    background = SoftSlateBackground,
    onBackground = MidnightNavy,
    surface = PureWhite,
    onSurface = MidnightNavy,
    surfaceVariant = SurfaceElevatedLight,
    onSurfaceVariant = DarkGrayText,
    outline = BorderStrongLight,
    outlineVariant = BorderSubtleLight,
    error = StatusOverdueLight,
    onError = PureWhite,
    errorContainer = StatusOverdueContainerLight,
    onErrorContainer = StatusOverdueLight
)

private val DarkColorScheme = darkColorScheme(
    primary = LimeGreenBright,
    onPrimary = MidnightNavy,
    primaryContainer = DeepNavyElevated,
    onPrimaryContainer = OffWhiteText,
    secondary = LimeGreenBright,
    onSecondary = MidnightNavy,
    secondaryContainer = LimeGreenSubtleDark,
    onSecondaryContainer = LimeGreenOnSubtleDark,
    tertiary = StatusInfoDark,
    onTertiary = MidnightNavy,
    background = DeepNavyBackground,
    onBackground = OffWhiteText,
    surface = DeepNavyCard,
    onSurface = OffWhiteText,
    surfaceVariant = DeepNavyElevated,
    onSurfaceVariant = CoolSlateText,
    outline = BorderStrongDark,
    outlineVariant = BorderSubtleDark,
    error = StatusOverdueDark,
    onError = MidnightNavy,
    errorContainer = StatusOverdueContainerDark,
    onErrorContainer = StatusOverdueDark
)

@Composable
fun JejakRodaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalJejakRodaColors provides extendedColors,
        LocalJejakRodaSpacing provides JejakRodaSpacing()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JejakRodaTypography,
            shapes = JejakRodaShapes,
            content = content
        )
    }
}

object JejakRodaTheme {
    val colors: JejakRodaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJejakRodaColors.current

    val spacing: JejakRodaSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalJejakRodaSpacing.current
}
