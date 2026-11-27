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
    primary = ObsidianBlack,
    onPrimary = PureWhite,
    primaryContainer = SoftGoldContainer,
    onPrimaryContainer = ObsidianBlack,
    secondary = DeepGold,
    onSecondary = PureWhite,
    secondaryContainer = SoftAlabaster,
    onSecondaryContainer = ObsidianBlack,
    tertiary = ChampagneGold,
    onTertiary = ObsidianBlack,
    background = WarmIvory,
    onBackground = ObsidianBlack,
    surface = PureWhite,
    onSurface = ObsidianBlack,
    surfaceVariant = SoftAlabaster,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = WarmIvory,
    surfaceContainer = SoftAlabaster,
    surfaceContainerHigh = StoneSurface,
    outline = HairlineBorder,
    outlineVariant = StoneSurface,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

private val DarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepGold,
    onPrimaryContainer = PureWhite,
    secondary = ChampagneGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = DeepCharcoal,
    onSecondaryContainer = WarmIvory,
    tertiary = ChampagneGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = WarmIvory,
    surface = Color(0xFF17171B),
    onSurface = WarmIvory,
    surfaceVariant = DeepCharcoal,
    onSurfaceVariant = Color(0xFFB5B2AA),
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = Color(0xFF17171B),
    surfaceContainer = DeepCharcoal,
    surfaceContainerHigh = Color(0xFF282830),
    outline = Color(0xFF33333C),
    outlineVariant = Color(0xFF26262D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val FarazShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FarazFashionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FarazTypography,
        shapes = FarazShapes,
        content = content
    )
}
