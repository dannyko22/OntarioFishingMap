package com.ontariofishingmap.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PineGreen = Color(0xFF0B4F3A)
val PineGreenLight = Color(0xFF2E7D63)
val LakeTeal = Color(0xFF15657A)
val SunsetAmber = Color(0xFFD97706)
val SafeGreen = Color(0xFF15803D)
val CautionAmber = Color(0xFFB45309)
val DangerRed = Color(0xFFB91C1C)

private val LightColors = lightColorScheme(
    primary = PineGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8EBD9),
    onPrimaryContainer = Color(0xFF002116),
    secondary = LakeTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC5E8F2),
    onSecondaryContainer = Color(0xFF001F28),
    tertiary = SunsetAmber,
    onTertiary = Color.White,
    background = Color(0xFFF6FBF8),
    onBackground = Color(0xFF161D1A),
    surface = Color(0xFFF6FBF8),
    onSurface = Color(0xFF161D1A),
    surfaceVariant = Color(0xFFDBE5DF),
    onSurfaceVariant = Color(0xFF404944)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7DD8B4),
    onPrimary = Color(0xFF003827),
    primaryContainer = Color(0xFF00513A),
    onPrimaryContainer = Color(0xFF99F5CF),
    secondary = Color(0xFF8BCEE2),
    onSecondary = Color(0xFF003543),
    secondaryContainer = Color(0xFF004E60),
    onSecondaryContainer = Color(0xFFB7EAFA),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF452B00),
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFDFE4E0),
    surface = Color(0xFF0F1512),
    onSurface = Color(0xFFDFE4E0),
    surfaceVariant = Color(0xFF404944),
    onSurfaceVariant = Color(0xFFC0C9C3)
)

@Composable
fun OntarioFishingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
