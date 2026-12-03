package ai.captur.demoapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CapturColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    secondary = BrandBlue,
    onSecondary = Paper,
    tertiary = AccentAmber,
    onTertiary = Paper,
    background = OffWhite,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Gray100,
    onSurfaceVariant = Gray600,
    outline = Gray300,
    outlineVariant = Hairline,
    error = StateCrimson,
    onError = Paper,
)

private val CapturShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun CapturTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CapturColorScheme,
        typography = Typography,
        shapes = CapturShapes,
        content = content,
    )
}
