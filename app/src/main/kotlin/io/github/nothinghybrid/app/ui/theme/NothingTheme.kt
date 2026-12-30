package io.github.nothinghybrid.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NothingBlack = Color(0xFF000000)
val NothingCard = Color(0xFF101010)
val NothingBorder = Color(0xFF262626)
val NothingTextPrimary = Color(0xFFF5F5F5)
val NothingTextMuted = Color(0xFF8E8E93)
val NothingRed = Color(0xFFD71921)
val NothingGreen = Color(0xFF34C759)
val NothingAmber = Color(0xFFFF9F0A)

private val NothingColorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = Color.White,
    background = NothingBlack,
    onBackground = NothingTextPrimary,
    surface = NothingCard,
    onSurface = NothingTextPrimary,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = NothingTextMuted,
    outline = NothingBorder,
)

@Composable
fun NothingHybridTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NothingColorScheme,
        content = content,
    )
}
