package com.drdisagree.teledrive.presentation.scaffold

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.navigation.TopLevelDestination
import org.jetbrains.compose.resources.stringResource

/**
 * One tab: icon over label, both always visible. The selected tab brightens
 * (filled icon, emphasized label, full-strength colour, slight icon scale-up)
 * while unselected tabs stay muted (outlined icon). The sliding segment
 * behind the selected tab is drawn by [FloatingNavigationBar].
 *
 * Accessibility: [selectable] with [Role.Tab] exposes the selected state;
 * the label text is the tab's name, so the icon is decorative
 * (contentDescription = null) rather than a duplicate announcement.
 * The touch target is the full tab cell width by [ITEM_HEIGHT] (54dp),
 * above the 48dp floor.
 */
@Composable
internal fun NavigationPillItem(
    destination: TopLevelDestination,
    selected: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedColor else unselectedColor,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tabItemColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1f else UNSELECTED_ICON_SCALE,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tabItemIconScale"
    )
    Column(
        modifier = modifier
            .padding(top = ITEM_TOP)
            .height(ITEM_HEIGHT)
            .clip(RoundedCornerShape(ITEM_CORNER))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(ICON_SIZE)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = stringResource(destination.labelRes),
            style = if (selected) {
                MaterialTheme.typography.labelMediumEmphasized
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private const val UNSELECTED_ICON_SCALE = 0.92f

private val ITEM_TOP = 6.dp
private val ITEM_HEIGHT = 54.dp
private val ITEM_CORNER = 27.dp
private val ICON_SIZE = 22.dp
