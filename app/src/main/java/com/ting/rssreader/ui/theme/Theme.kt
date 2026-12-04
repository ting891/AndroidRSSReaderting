package com.ting.rssreader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    background = Background,
    onBackground = OnSurface,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Outline,
    outlineVariant = Outline
)

private val DarkColors = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = androidx.compose.ui.graphics.Color(0xFF1C1660),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF332C9C),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFE6E3FF),
    secondary = androidx.compose.ui.graphics.Color(0xFF7FDAD5),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF03504D),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFB8F2EE),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = androidx.compose.ui.graphics.Color(0xFF45444F),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF33323C)
)

@Composable
fun RssReaderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
