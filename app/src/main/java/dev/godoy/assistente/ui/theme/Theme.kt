package dev.godoy.assistente.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0B1A33),
    primaryContainer = Color(0xFF1F3A5F),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF00201D),
    secondaryContainer = Color(0xFF1E3B38),
    onSecondaryContainer = Color(0xFFB2EBE4),
    tertiary = Color(0xFFF2B8B5),
    background = Color(0xFF0F1115),
    onBackground = Color(0xFFE3E3E8),
    surface = Color(0xFF0F1115),
    onSurface = Color(0xFFE3E3E8),
    surfaceVariant = Color(0xFF22262E),
    onSurfaceVariant = Color(0xFFB4B9C4),
    surfaceContainerLowest = Color(0xFF0A0C0F),
    surfaceContainerLow = Color(0xFF14171C),
    surfaceContainer = Color(0xFF181B21),
    surfaceContainerHigh = Color(0xFF1E222A),
    surfaceContainerHighest = Color(0xFF262A33),
    outline = Color(0xFF5A606B),
    outlineVariant = Color(0xFF353A44),
)

/** O app é sempre escuro, independentemente da configuração do sistema. */
@Composable
fun AssistenteTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
