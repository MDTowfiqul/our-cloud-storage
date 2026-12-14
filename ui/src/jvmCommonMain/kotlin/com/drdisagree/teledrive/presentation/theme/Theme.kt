package com.drdisagree.teledrive.presentation.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle

/**
 * Applies the selected [ThemeColor] scheme (see ThemePalette.kt) in its light
 * or dark variant; [darkTheme] comes from the Light/Dark/System preference.
 * A null [themeColor] (preference not loaded yet, or an older build's stored
 * value) means Monochrome, the default theme.
 *
 * [themeStyle] and [pureBlack] are kept for call-site compatibility and are
 * intentionally ignored: there is no style/pure-black control in the UI, and
 * every dark scheme already uses a black or near-black background.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TeleDriveTheme(
    darkTheme: Boolean = systemDarkTheme(),
    themeColor: ThemeColor? = null,
    themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = (themeColor ?: ThemeColor.MONOCHROME).colorScheme(darkTheme)
    PlatformThemeSideEffects(darkTheme)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = teleDriveTypography(),
        shapes = TeleDriveShapes,
        content = content
    )
}
