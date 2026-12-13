package com.drdisagree.teledrive.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle

/**
 * Our Cloud Storage uses a fixed black/white monochrome scheme (Telistore-style),
 * in both light and dark mode. The themeColor/themeStyle parameters are kept for
 * call-site compatibility but intentionally ignored: no dynamic/Material You colors.
 */
private val MonochromeLight: ColorScheme = lightColorScheme(
    primary = Color(0xFF0A0A0A), onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E8E8), onPrimaryContainer = Color(0xFF0A0A0A),
    inversePrimary = Color.White,
    secondary = Color(0xFF444444), onSecondary = Color.White,
    secondaryContainer = Color(0xFFECECEC), onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF666666), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0F0F0), onTertiaryContainer = Color(0xFF1A1A1A),
    background = Color.White, onBackground = Color(0xFF0A0A0A),
    surface = Color.White, onSurface = Color(0xFF0A0A0A),
    surfaceVariant = Color(0xFFF0F0F0), onSurfaceVariant = Color(0xFF555555),
    surfaceTint = Color(0xFF0A0A0A),
    inverseSurface = Color(0xFF0A0A0A), inverseOnSurface = Color.White,
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFFBDBDBD), outlineVariant = Color(0xFFE0E0E0),
    scrim = Color.Black, surfaceBright = Color.White, surfaceDim = Color(0xFFF2F2F2),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF5F5F5), surfaceContainerHigh = Color(0xFFEEEEEE),
    surfaceContainerHighest = Color(0xFFE6E6E6)
)

private val MonochromeDark: ColorScheme = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color(0xFF2C2C2C), onPrimaryContainer = Color.White,
    inversePrimary = Color.Black,
    secondary = Color(0xFFCCCCCC), onSecondary = Color.Black,
    secondaryContainer = Color(0xFF262626), onSecondaryContainer = Color(0xFFF0F0F0),
    tertiary = Color(0xFFAAAAAA), onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF222222), onTertiaryContainer = Color(0xFFF0F0F0),
    background = Color.Black, onBackground = Color.White,
    surface = Color(0xFF0A0A0A), onSurface = Color.White,
    surfaceVariant = Color(0xFF1E1E1E), onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceTint = Color.White,
    inverseSurface = Color.White, inverseOnSurface = Color.Black,
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF555555), outlineVariant = Color(0xFF333333),
    scrim = Color.Black, surfaceBright = Color(0xFF2C2C2C), surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF1C1C1C), surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2C2C2C)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TeleDriveTheme(
    darkTheme: Boolean = systemDarkTheme(),
    themeColor: ThemeColor? = null,
    themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    // Fixed monochrome: themeColor/themeStyle/pureBlack intentionally ignored.
    val colorScheme = if (darkTheme) MonochromeDark else MonochromeLight
    PlatformThemeSideEffects(darkTheme)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = teleDriveTypography(),
        shapes = TeleDriveShapes,
        content = content
    )
}
