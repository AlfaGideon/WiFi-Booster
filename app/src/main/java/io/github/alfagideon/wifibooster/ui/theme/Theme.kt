package io.github.alfagideon.wifibooster.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF052e16),
    secondary = Color(0xFF38BDF8),
    tertiary = Color(0xFF818CF8),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF111A2E),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF1B2540),
    onSurfaceVariant = Color(0xFF9CA3AF),
    error = Color(0xFFF87171)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF15803D),
    secondary = Color(0xFF0369A1),
    tertiary = Color(0xFF4338CA)
)

@Composable
fun WifiBoosterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
