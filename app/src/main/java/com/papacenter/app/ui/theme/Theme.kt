package com.papacenter.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.papacenter.app.data.prefs.Settings

private val Dark = darkColorScheme(
    primary = Color(0xFFE0B45A), onPrimary = Color(0xFF2B1D00),
    primaryContainer = Color(0xFF5A4318), onPrimaryContainer = Color(0xFFFFE2A8),
    secondary = Color(0xFFD7C3A3), onSecondary = Color(0xFF3A2E18),
    secondaryContainer = Color(0xFF4E4029), onSecondaryContainer = Color(0xFFF4DFBD),
    background = Color(0xFF1A1512), onBackground = Color(0xFFEFE3D5),
    surface = Color(0xFF1A1512), onSurface = Color(0xFFEFE3D5),
    surfaceVariant = Color(0xFF3A3029), onSurfaceVariant = Color(0xFFD6C6B4),
    surfaceContainerLow = Color(0xFF221C17), surfaceContainer = Color(0xFF27201A),
    surfaceContainerHigh = Color(0xFF302720), surfaceContainerHighest = Color(0xFF2D251E),
    outline = Color(0xFFA08D78),
)

private val Light = lightColorScheme(
    primary = Color(0xFF7A5900), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDF9E), onPrimaryContainer = Color(0xFF261A00),
    secondary = Color(0xFF6B5B3F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4DFBB), onSecondaryContainer = Color(0xFF241A04),
    background = Color(0xFFFFF8F0), onBackground = Color(0xFF201B13),
    surface = Color(0xFFFFF8F0), onSurface = Color(0xFF201B13),
    surfaceVariant = Color(0xFFEDE1CF), onSurfaceVariant = Color(0xFF4D4639),
    surfaceContainerLow = Color(0xFFFAF2E6), surfaceContainer = Color(0xFFF5ECDF),
    surfaceContainerHigh = Color(0xFFEFE6D9), surfaceContainerHighest = Color(0xFFF4EADA),
    outline = Color(0xFF7F7667),
)

private val PapaShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp), large = RoundedCornerShape(26.dp),
)

private val PartyDark = darkColorScheme(
    primary = Color(0xFFFFC94A), onPrimary = Color(0xFF3A2600),
    primaryContainer = Color(0xFF6A2C70), onPrimaryContainer = Color(0xFFFFE8F4),
    secondary = Color(0xFF6FE0D2), onSecondary = Color(0xFF00363A),
    secondaryContainer = Color(0xFF8A2F55), onSecondaryContainer = Color(0xFFFFE3EC),
    tertiaryContainer = Color(0xFF1F5F5B), onTertiaryContainer = Color(0xFFD5FFF8),
    background = Color(0xFF1D1128), onBackground = Color(0xFFF6EAFB),
    surface = Color(0xFF1D1128), onSurface = Color(0xFFF6EAFB),
    surfaceVariant = Color(0xFF45304F), onSurfaceVariant = Color(0xFFDCC7E4),
    surfaceContainerLow = Color(0xFF261733), surfaceContainer = Color(0xFF2B1B39),
    surfaceContainerHigh = Color(0xFF342243), surfaceContainerHighest = Color(0xFF33213F),
    outline = Color(0xFFA98CB5),
)

private val PartyLight = lightColorScheme(
    primary = Color(0xFFB0246B), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD6EA), onPrimaryContainer = Color(0xFF3E0022),
    secondary = Color(0xFF006A63), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE6AE), onSecondaryContainer = Color(0xFF261A00),
    tertiaryContainer = Color(0xFFB9F2EA), onTertiaryContainer = Color(0xFF00201D),
    background = Color(0xFFFFF7FB), onBackground = Color(0xFF22191F),
    surface = Color(0xFFFFF7FB), onSurface = Color(0xFF22191F),
    surfaceVariant = Color(0xFFF3DDEA), onSurfaceVariant = Color(0xFF51434B),
    surfaceContainerLow = Color(0xFFFDF0F6), surfaceContainer = Color(0xFFF9EAF2),
    surfaceContainerHigh = Color(0xFFF5E3ED), surfaceContainerHighest = Color(0xFFFCE9F3),
    outline = Color(0xFF83737C),
)

private fun TextStyle.atLeast16() =
    if (fontSize.value < 16f) copy(fontSize = 16.sp, lineHeight = 22.sp) else this

private val PapaTypography = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        bodyLarge = bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = bodyMedium.atLeast16(), bodySmall = bodySmall.atLeast16(),
        titleMedium = titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold), titleSmall = titleSmall.atLeast16(),
        labelLarge = labelLarge.atLeast16(), labelMedium = labelMedium.atLeast16(),
        labelSmall = labelSmall.atLeast16(),
    )
}

@Composable
fun PapaTheme(settings: Settings, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    // Размер из настроек приложения умножается на системный.
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * settings.fontSize.scale)) {
        MaterialTheme(
            colorScheme = when {
                settings.festive -> if (settings.darkTheme) PartyDark else PartyLight
                settings.darkTheme -> Dark
                else -> Light
            },
            typography = PapaTypography,
            shapes = PapaShapes,
            content = content,
        )
    }
}
