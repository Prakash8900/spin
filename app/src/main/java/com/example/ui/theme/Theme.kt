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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SpinEarnExtras(
    val gold: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val success: Color,
    val successContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val plum: Color,
    val plumContainer: Color,
    val heroStart: Color,
    val heroEnd: Color
)

private val LightExtras = SpinEarnExtras(
    gold = GoldAccent,
    goldContainer = GoldContainerLight,
    onGoldContainer = OnGoldContainerLight,
    success = EmeraldSuccess,
    successContainer = EmeraldContainerLight,
    danger = CoralDanger,
    dangerContainer = CoralContainerLight,
    plum = PlumAccent,
    plumContainer = PlumContainerLight,
    heroStart = HeroDeepNavy,
    heroEnd = HeroCobalt
)

private val DarkExtras = SpinEarnExtras(
    gold = GoldPrimaryDark,
    goldContainer = GoldContainerDark,
    onGoldContainer = OnGoldContainerDark,
    success = Color(0xFF4ADE80),
    successContainer = EmeraldContainerDark,
    danger = Color(0xFFFF7B78),
    dangerContainer = CoralContainerDark,
    plum = PlumPrimaryDark,
    plumContainer = PlumContainerDark,
    heroStart = Color(0xFF0A0F24),
    heroEnd = Color(0xFF1A43B5)
)

val LocalSpinEarnExtras = staticCompositionLocalOf { LightExtras }

private val LightColors = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = OnCobaltContainerLight,
    secondary = GoldDark,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = OnGoldContainerLight,
    tertiary = PlumAccent,
    onTertiary = Color.White,
    tertiaryContainer = PlumContainerLight,
    onTertiaryContainer = OnPlumContainerLight,
    error = CoralDanger,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = Color(0xFF690005),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

private val DarkColors = darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = Color(0xFF072169),
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = OnCobaltContainerDark,
    secondary = GoldPrimaryDark,
    onSecondary = Color(0xFF3E2600),
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = OnGoldContainerDark,
    tertiary = PlumPrimaryDark,
    onTertiary = Color(0xFF280063),
    tertiaryContainer = PlumContainerDark,
    onTertiaryContainer = OnPlumContainerDark,
    error = Color(0xFFFF8A87),
    onError = Color(0xFF5A0A08),
    errorContainer = CoralContainerDark,
    onErrorContainer = Color(0xFFFFDAD8),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

val SpinEarnShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SpinEarnTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extras = if (darkTheme) DarkExtras else LightExtras

    CompositionLocalProvider(LocalSpinEarnExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SpinEarnTypography,
            shapes = SpinEarnShapes,
            content = content
        )
    }
}

object SpinEarnTokens {
    val extras: SpinEarnExtras
        @Composable get() = LocalSpinEarnExtras.current
}
