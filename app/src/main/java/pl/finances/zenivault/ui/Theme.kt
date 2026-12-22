package pl.finances.zenivault.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Brand {
    val Purple = Color(0xFF5118FD)
    val Dark = Color(0xFF180555)
    val Cream = Color(0xFFF1F1DC)
    val Pink = Color(0xFFDD6397)
    val Highlight = Color(0xFF2EC0FB)
    val Confirm = Color(0xFF228B22)
    val Cancel = Color(0xFF8B0000)
    val Positive = Color(0xFF1B7A1B)
    val Negative = Color(0xFFC62828)
    val Amount = Color(0xFF00008B)
    val Muted = Color(0xFF444444)
    val WarningOnPurple = Color(0xFFFFD700)
}

private val colors = lightColorScheme(
    primary = Brand.Purple,
    onPrimary = Color.White,
    background = Brand.Purple,
    onBackground = Color.White,
    surface = Brand.Cream,
    onSurface = Color.Black,
    onSurfaceVariant = Brand.Muted,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Brand.Cream,
    error = Brand.Negative,
)

@Composable
fun ZeniVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
