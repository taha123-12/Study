package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NileNavy,
    onPrimary = Color.White,
    primaryContainer = NileNavyContainer,
    onPrimaryContainer = OnNileNavyContainer,
    secondary = TurquoiseAccent,
    onSecondary = Color.White,
    secondaryContainer = TurquoiseContainer,
    onSecondaryContainer = OnTurquoiseContainer,
    tertiary = AmberGold,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = PapyrusBackground,
    onBackground = SlateInk,
    surface = PapyrusSurface,
    onSurface = SlateInk,
    surfaceVariant = PapyrusSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = PapyrusSurface,
    surfaceContainer = PapyrusSurfaceVariant,
    surfaceContainerHigh = PapyrusContainerHigh,
    outline = WarmOutline,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorCrimsonContainer,
    onErrorContainer = ErrorCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousTeal,
    onPrimary = MidnightBackground,
    primaryContainer = LuminousTealContainer,
    onPrimaryContainer = LuminousTeal,
    secondary = SkyBluePrimary,
    onSecondary = MidnightBackground,
    secondaryContainer = SkyBlueContainer,
    onSecondaryContainer = CrispOffWhite,
    tertiary = SoftGold,
    onTertiary = MidnightBackground,
    tertiaryContainer = SoftGoldContainer,
    onTertiaryContainer = SoftGold,
    background = MidnightBackground,
    onBackground = CrispOffWhite,
    surface = CharcoalIndigo,
    onSurface = CrispOffWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = MutedSlateLight,
    surfaceContainerLow = CharcoalIndigo,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = Color(0xFF233856),
    outline = CharcoalOutline,
    error = Color(0xFFF87171),
    onError = MidnightBackground,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFCA5A5)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ExplainsStudyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
