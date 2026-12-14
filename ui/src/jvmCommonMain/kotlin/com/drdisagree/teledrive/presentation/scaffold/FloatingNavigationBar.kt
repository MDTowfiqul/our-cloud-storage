package com.drdisagree.teledrive.presentation.scaffold

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.drdisagree.teledrive.presentation.DpRect
import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.navigation.TopLevelDestination

/**
 * Tab Bar HUD (reference "TAB Bar Design No.17"): a floating dark rounded bar
 * with one highlighted segment that slides behind the selected tab, an icon
 * and label on every tab, and a thin indicator line under the segment.
 *
 * Colours come only from [MaterialTheme.colorScheme] roles, picked so the bar
 * stays dark and the segment stays the bright element in every theme:
 * - Light themes: the bar is `inverseSurface` (the dark role in a light
 *   scheme, matching the reference) and the segment is `primaryContainer`,
 *   the light tinted role, with `onPrimaryContainer` content. Unselected
 *   tabs are `inverseOnSurface` muted by alpha.
 * - Dark themes: `inverseSurface` would flip to a glaring light bar, so the
 *   bar is `surfaceContainerHighest` (elevated dark, theme-tinted) and the
 *   segment is `primary` (the light role in a dark scheme) with `onPrimary`
 *   content. Unselected tabs are `onSurfaceVariant`.
 *
 * In both modes segment/content are a guaranteed-contrast role pair
 * (`primaryContainer`/`onPrimaryContainer`, `primary`/`onPrimary`), and the
 * segment is light against the dark bar, so this holds for the monochrome
 * scheme and for coloured schemes (Emerald/Ocean/Sunset/Violet) alike.
 */
internal data class TabBarPalette(
    val container: Color,
    val segment: Color,
    val selectedContent: Color,
    val unselectedContent: Color,
    val indicator: Color
)

@Composable
internal fun tabBarPalette(): TabBarPalette {
    val scheme = MaterialTheme.colorScheme
    // Same dark-mode probe GlassStyles uses; the scheme itself is the source
    // of truth, so this follows whichever theme (light/dark variant) is live.
    val dark = scheme.surface.luminance() < 0.5f
    return if (dark) {
        TabBarPalette(
            container = scheme.surfaceContainerHighest,
            segment = scheme.primary,
            selectedContent = scheme.onPrimary,
            unselectedContent = scheme.onSurfaceVariant,
            indicator = scheme.onSurface
        )
    } else {
        TabBarPalette(
            container = scheme.inverseSurface,
            segment = scheme.primaryContainer,
            selectedContent = scheme.onPrimaryContainer,
            unselectedContent = scheme.inverseOnSurface.copy(alpha = UNSELECTED_ALPHA),
            indicator = scheme.inverseOnSurface
        )
    }
}

/** A single segment slides between tabs instead of each tab drawing its own. */
@Composable
internal fun FloatingNavigationBar(
    backdrop: GlassBackdrop?,
    selectedIndex: Int,
    onNavigate: (TopLevelDestination) -> Unit,
    slots: Map<Int, DpRect>,
    onSlotMeasured: (Int, DpRect) -> Unit
) {
    val entries = TopLevelDestination.entries
    val palette = tabBarPalette()

    val density = LocalDensity.current
    val selectedSlot = slots[selectedIndex]

    // The segment is inset a few dp inside the selected tab's cell, so it
    // reads as a floating pill within the bar rather than a full-cell block.
    val segmentSpec = spring<Dp>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )
    val segmentX by animateDpAsState(
        targetValue = (selectedSlot?.left ?: 0.dp) + SEGMENT_INSET_X,
        animationSpec = segmentSpec,
        label = "tabSegmentX"
    )
    val segmentWidth by animateDpAsState(
        targetValue = max((selectedSlot?.width ?: 0.dp) - SEGMENT_INSET_X * 2, 0.dp),
        animationSpec = segmentSpec,
        label = "tabSegmentWidth"
    )

    NavigationBarContainer(backdrop, palette) {
        Box(
            modifier = Modifier
                .height(BAR_HEIGHT)
                .padding(horizontal = BAR_PADDING)
        ) {
            if (selectedSlot != null) {
                Box(
                    modifier = Modifier
                        .absoluteOffset(x = segmentX, y = SEGMENT_TOP)
                        .width(segmentWidth)
                        .height(SEGMENT_HEIGHT)
                        .then(
                            if (backdrop != null) {
                                Modifier.liquidGlass(
                                    backdrop,
                                    GlassStyles.indicator(palette.segment)
                                )
                            } else {
                                Modifier.background(
                                    color = palette.segment,
                                    shape = CircleShape
                                )
                            }
                        )
                )
                // Thin indicator line centred under the segment, riding the
                // same spring so it travels with the pill between tabs.
                Box(
                    modifier = Modifier
                        .absoluteOffset(
                            x = segmentX + (segmentWidth - INDICATOR_WIDTH) / 2,
                            y = INDICATOR_TOP
                        )
                        .width(INDICATOR_WIDTH)
                        .height(INDICATOR_HEIGHT)
                        .background(
                            color = palette.indicator,
                            shape = RoundedCornerShape(INDICATOR_HEIGHT / 2)
                        )
                )
            }
            Row(modifier = Modifier.fillMaxSize()) {
                entries.forEachIndexed { index, destination ->
                    NavigationPillItem(
                        destination = destination,
                        selected = index == selectedIndex,
                        selectedColor = palette.selectedContent,
                        unselectedColor = palette.unselectedContent,
                        onClick = { if (index != selectedIndex) onNavigate(destination) },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coordinates ->
                                val left = with(density) {
                                    coordinates.positionInParent().x.toDp()
                                }
                                val width = with(density) { coordinates.size.width.toDp() }
                                onSlotMeasured(index, DpRect(left, width))
                            }
                    )
                }
            }
        }
    }
}

private const val UNSELECTED_ALPHA = 0.62f

/** Keep in sync with BottomBarHeight: 12dp margin + this bar + 12dp clearance. */
internal val TAB_BAR_HEIGHT = 72.dp

private val BAR_HEIGHT = TAB_BAR_HEIGHT
private val BAR_PADDING = 6.dp
private val SEGMENT_TOP = 6.dp
private val SEGMENT_HEIGHT = 54.dp
private val SEGMENT_INSET_X = 3.dp
private val INDICATOR_WIDTH = 28.dp
private val INDICATOR_HEIGHT = 3.dp
private val INDICATOR_TOP = 64.dp
