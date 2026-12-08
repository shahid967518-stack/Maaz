package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BerryPrimary,
    onPrimary = OnBerryPrimary,
    primaryContainer = BerryContainer,
    onPrimaryContainer = OnBerryContainer,
    secondary = CaramelSecondary,
    onSecondary = OnCaramelSecondary,
    secondaryContainer = CaramelContainer,
    onSecondaryContainer = OnCaramelContainer,
    tertiary = MintTertiary,
    onTertiary = OnMintTertiary,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintTertiaryContainer,
    background = SugarBackground,
    onBackground = SugarOnBackground,
    surface = SugarSurface,
    onSurface = SugarOnBackground,
    surfaceVariant = SugarSurfaceVariant,
    onSurfaceVariant = SugarOnSurfaceVariant,
    outline = SugarOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = BerryPrimaryDark,
    onPrimary = OnBerryPrimaryDark,
    primaryContainer = BerryContainerDark,
    onPrimaryContainer = OnBerryContainerDark,
    secondary = CaramelSecondaryDark,
    onSecondary = OnCaramelSecondaryDark,
    secondaryContainer = CaramelContainerDark,
    onSecondaryContainer = OnCaramelContainerDark,
    tertiary = MintTertiaryDark,
    onTertiary = OnMintTertiaryDark,
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = OnMintTertiaryContainerDark,
    background = PlumBackgroundDark,
    onBackground = PlumOnBackgroundDark,
    surface = PlumSurfaceDark,
    onSurface = PlumOnBackgroundDark,
    surfaceVariant = PlumSurfaceVariantDark,
    onSurfaceVariant = PlumOnSurfaceVariantDark,
    outline = PlumOutlineDark
)

val CandyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CandyBlastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CandyTypography,
        shapes = CandyShapes,
        content = content
    )
}
