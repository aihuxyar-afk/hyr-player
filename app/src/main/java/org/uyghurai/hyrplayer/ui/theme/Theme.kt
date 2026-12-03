package org.uyghurai.hyrplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = SkyBluePrimary,
    onPrimary = Color.White,
    secondary = EtlesGoldAccent,
    onSecondary = Color.White,
    tertiary = EmeraldSafe,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    onBackground = LightOnSurface,
    onSurface = LightOnSurface
)

private val DarkColors = darkColorScheme(
    primary = SkyBlueLight,
    onPrimary = DarkBackground,
    secondary = EtlesGoldAccent,
    onSecondary = DarkBackground,
    tertiary = EmeraldSafe,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = DarkOnSurface,
    onSurface = DarkOnSurface
)

@Composable
fun HyrPlayerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = HyrTypography,
        content = content
    )
}
