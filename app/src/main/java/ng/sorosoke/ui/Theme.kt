package ng.sorosoke.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NaijaGreen = Color(0xFF0B7A3B)
val CapBurgundy = Color(0xFF7B1E3A)
val SunGold = Color(0xFFFFC83D)

@Composable
fun SorosokeTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme(
        primary = Color(0xFF5FD18F), onPrimary = Color(0xFF00391C), secondary = Color(0xFFE88AA3), tertiary = SunGold, onTertiary = Color.Black,
    ) else lightColorScheme(
        primary = NaijaGreen, onPrimary = Color.White, secondary = CapBurgundy, tertiary = SunGold, onTertiary = Color.Black,
        background = Color(0xFFF7F5EF), surface = Color(0xFFF7F5EF),
    )
    MaterialTheme(colorScheme = colors, content = content)
}
