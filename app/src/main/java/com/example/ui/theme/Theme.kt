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
    primary = SierraTerracotta,
    onPrimary = Color.White,
    primaryContainer = SierraTerracottaSoft,
    onPrimaryContainer = SierraTerracottaOnSoft,
    secondary = CloudForestJade,
    onSecondary = Color.White,
    secondaryContainer = CloudForestSoft,
    onSecondaryContainer = CloudForestOnSoft,
    tertiary = VanillaOchre,
    onTertiary = Color.White,
    tertiaryContainer = VanillaOchreSoft,
    onTertiaryContainer = VanillaOchreOnSoft,
    background = CottonPaper,
    onBackground = InkDark,
    surface = LinenCard,
    onSurface = InkDark,
    surfaceVariant = LinenVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F2EA),
    surfaceContainer = LinenVariant,
    surfaceContainerHigh = LinenElevated,
    surfaceContainerHighest = Color(0xFFE5D9C8),
    outline = HairlineWarm,
    outlineVariant = Color(0xFFE7DDD0),
    error = ErrorClay,
    onError = Color.White,
    errorContainer = ErrorClaySoft,
    onErrorContainer = OnErrorClaySoft,
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaNight,
    onPrimary = OnTerracottaNight,
    primaryContainer = SierraTerracottaDark,
    onPrimaryContainer = SierraTerracottaSoft,
    secondary = CloudForestJadeLight,
    onSecondary = CloudForestOnSoft,
    secondaryContainer = CloudForestJade,
    onSecondaryContainer = CloudForestSoft,
    tertiary = VanillaOchreLight,
    onTertiary = VanillaOchreOnSoft,
    tertiaryContainer = Color(0xFF5D3C0B),
    onTertiaryContainer = VanillaOchreSoft,
    background = ForestNight,
    onBackground = ParchmentLight,
    surface = ForestCard,
    onSurface = ParchmentLight,
    surfaceVariant = ForestVariant,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = Color(0xFF0E1310),
    surfaceContainerLow = ForestCard,
    surfaceContainer = ForestVariant,
    surfaceContainerHigh = Color(0xFF2C3933),
    surfaceContainerHighest = Color(0xFF36453E),
    outline = ForestHairline,
    outlineVariant = Color(0xFF2A3630),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = ErrorClaySoft,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VozTotonacaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
