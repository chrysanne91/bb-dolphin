package vn.bbdolphin.offline.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DolphinColors.TealPrimary,
    onPrimary = Color.White,
    primaryContainer = DolphinColors.SoftSurface,
    onPrimaryContainer = DolphinColors.TealDark,
    secondary = DolphinColors.SkyOcean,
    onSecondary = Color.White,
    secondaryContainer = DolphinColors.OceanGlass,
    onSecondaryContainer = DolphinColors.InkText,
    tertiary = DolphinColors.VioletSkill,
    onTertiary = Color.White,
    background = DolphinColors.CanvasBackground,
    onBackground = DolphinColors.InkText,
    surface = DolphinColors.CardSurface,
    onSurface = DolphinColors.InkText,
    surfaceVariant = DolphinColors.SoftSurface,
    onSurfaceVariant = DolphinColors.MutedText,
    outline = DolphinColors.CardBorder,
    error = DolphinColors.ErrorRose,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4CD6C3),
    onPrimary = Color(0xFF003730),
    primaryContainer = DolphinColors.TealDark,
    onPrimaryContainer = Color(0xFFA7F3E7),
    secondary = Color(0xFF7BC8EC),
    onSecondary = Color(0xFF00344A),
    tertiary = Color(0xFFCBB9F0),
    onTertiary = Color(0xFF332357),
    background = DolphinColors.DarkCanvas,
    onBackground = DolphinColors.DarkOnSurface,
    surface = DolphinColors.DarkSurface,
    onSurface = DolphinColors.DarkOnSurface,
    surfaceVariant = DolphinColors.DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF9AC0B8),
    outline = DolphinColors.DarkOutline,
    error = Color(0xFFFF8A93),
    onError = Color(0xFF5D0A14)
)

val DolphinShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BBDolphinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = DolphinTypography,
        shapes = DolphinShapes,
        content = content
    )
}
