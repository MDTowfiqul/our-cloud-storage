package com.drdisagree.teledrive.presentation.scaffold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass

/**
 * The floating HUD shell: inset from the screen edges (16dp sides, 12dp
 * bottom, above the system navigation bar), fully rounded, elevated so it
 * floats over scrolling content. Width is capped so the bar stays a centred
 * pill on wide compact windows instead of stretching edge to edge; the
 * navigation rail takes over at the medium breakpoint.
 *
 * The container colour comes from [tabBarPalette] — dark in both light and
 * dark themes, per the reference design.
 */
@Composable
internal fun NavigationBarContainer(
    backdrop: GlassBackdrop?,
    palette: TabBarPalette,
    content: @Composable () -> Unit
) {
    val placement = Modifier
        .widthIn(max = BAR_MAX_WIDTH)
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = BAR_MARGIN_HORIZONTAL, vertical = BAR_MARGIN_VERTICAL)
    if (backdrop == null) {
        Surface(
            shape = RoundedCornerShape(BAR_CORNER),
            color = palette.container,
            // No tonal tint: keep the exact role colour in coloured themes.
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            modifier = placement,
            content = content
        )
        return
    }
    Box(
        modifier = placement
            .liquidGlass(
                backdrop,
                GlassStyles.bar(BAR_CORNER, palette.container)
            )
            .pointerInput(Unit) {}
    ) {
        CompositionLocalProvider(
            LocalContentColor provides palette.unselectedContent,
            content = content
        )
    }
}

private val BAR_CORNER = 36.dp
private val BAR_MAX_WIDTH = 520.dp
private val BAR_MARGIN_HORIZONTAL = 16.dp
private val BAR_MARGIN_VERTICAL = 12.dp
