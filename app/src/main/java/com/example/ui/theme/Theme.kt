package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LedgerColors(
    val heroStart: Color,
    val heroEnd: Color,
    val matchedGreen: Color,
    val matchedGreenBg: Color,
    val dueRed: Color,
    val dueRedBg: Color,
    val warningOrange: Color,
    val warningOrangeBg: Color,
    val onlineBlue: Color,
    val onlineBlueBg: Color,
    val whatsappGreen: Color
)

private val LightLedgerColors = LedgerColors(
    heroStart = EmeraldPrimary,
    heroEnd = EmeraldPrimaryLight,
    matchedGreen = MatchedGreen,
    matchedGreenBg = MatchedGreenContainer,
    dueRed = DueRed,
    dueRedBg = DueRedContainer,
    warningOrange = WarningOrange,
    warningOrangeBg = WarningOrangeContainer,
    onlineBlue = CobaltTertiary,
    onlineBlueBg = CobaltContainer,
    whatsappGreen = WhatsAppGreen
)

private val DarkLedgerColors = LedgerColors(
    heroStart = Color(0xFF0A4734),
    heroEnd = Color(0xFF126B4F),
    matchedGreen = Color(0xFF66DF92),
    matchedGreenBg = Color(0xFF103820),
    dueRed = Color(0xFFFF8A80),
    dueRedBg = Color(0xFF3E1818),
    warningOrange = Color(0xFFFFB27D),
    warningOrangeBg = Color(0xFF3D2411),
    onlineBlue = Color(0xFF82B1FF),
    onlineBlueBg = Color(0xFF122845),
    whatsappGreen = Color(0xFF25B362)
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SaffronSecondary,
    onSecondary = SaffronOnSecondary,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = SaffronOnContainer,
    tertiary = CobaltTertiary,
    onTertiary = CobaltOnTertiary,
    tertiaryContainer = CobaltContainer,
    onTertiaryContainer = CobaltOnContainer,
    background = PaperBackground,
    onBackground = InkOnSurface,
    surface = PaperSurface,
    onSurface = InkOnSurface,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = PaperOutline,
    outlineVariant = Color(0xFFE7E2D8),
    error = DueRed,
    errorContainer = DueRedContainer,
    onError = Color.White,
    onErrorContainer = Color(0xFF690005)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = Color(0xFFFFB978),
    onSecondary = Color(0xFF472300),
    secondaryContainer = Color(0xFF653500),
    onSecondaryContainer = Color(0xFFFFDCBF),
    tertiary = Color(0xFF90CAF9),
    onTertiary = Color(0xFF003258),
    tertiaryContainer = Color(0xFF00497D),
    onTertiaryContainer = Color(0xFFD1E4FF),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF283831),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF4A1818),
    onError = Color(0xFF410002),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun ChalanHisabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
