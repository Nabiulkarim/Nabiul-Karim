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

private val KajLightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SaffronAmber,
    onSecondary = Color.White,
    secondaryContainer = SaffronSoftContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = TerracottaAlert,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = WarmParchmentBg,
    onBackground = InkDark,
    surface = WarmSurfaceCard,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = WarmOutline,
    error = DueRed,
    onError = Color.White,
    errorContainer = DueRedBg,
    onErrorContainer = DueRed,
  )

private val KajDarkColorScheme =
  darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF002117),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = DarkSaffron,
    onSecondary = Color(0xFF2B1B00),
    secondaryContainer = DarkSaffronContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF2B0E02),
    tertiaryContainer = Color(0xFF431407),
    onTertiaryContainer = Color(0xFFFED7AA),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
  )

val KajShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun KajHisabTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) KajDarkColorScheme else KajLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = KajHisabTypography,
    shapes = KajShapes,
    content = content,
  )
}
