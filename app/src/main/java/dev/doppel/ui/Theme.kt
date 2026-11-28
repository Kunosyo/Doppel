package dev.doppel.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
class Pal(val bg: Color, val panel: Color, val line: Color, val ink: Color, val dim: Color, val red: Color)

val DarkPal = Pal(Color(0xFF000000), Color(0xFF0E0E0F), Color(0xFF2B2B2E), Color(0xFFF4F4F2), Color(0xFF8C8C91), Color(0xFFD71921))
val LightPal = Pal(Color(0xFFF1F1EF), Color(0xFFFFFFFF), Color(0xFFD6D6D2), Color(0xFF000000), Color(0xFF6E6E73), Color(0xFFD71921))
val LocalPal = staticCompositionLocalOf { DarkPal }

val Mono = FontFamily.Monospace

object T {
    val display = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-1).sp)
    val title = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp)
    val body = TextStyle(fontSize = 15.sp, lineHeight = 22.sp)
    val data = TextStyle(fontFamily = Mono, fontSize = 13.sp, lineHeight = 18.sp)
    val label = TextStyle(fontFamily = Mono, fontSize = 12.sp, lineHeight = 16.sp)
}

@Composable
fun DoppelTheme(content: @Composable () -> Unit) {
    val pal = if (isSystemInDarkTheme()) DarkPal else LightPal
    val scheme = (if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()).copy(
        primary = pal.red, onPrimary = Color.White, background = pal.bg, onBackground = pal.ink,
        surface = pal.panel, onSurface = pal.ink, surfaceContainerLow = pal.panel, surfaceContainerHigh = pal.panel,
        outline = pal.line, outlineVariant = pal.line, onSurfaceVariant = pal.dim,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPal provides pal, content = content)
    }
}
