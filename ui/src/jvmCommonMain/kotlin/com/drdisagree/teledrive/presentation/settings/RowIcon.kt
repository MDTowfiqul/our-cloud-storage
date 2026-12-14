package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Settings row icon on a tinted tile in the theme's primary container, so the
 * chosen color theme shows throughout Settings. A caller-supplied [tint]
 * (e.g. error for a destructive row) tints both tile and icon instead.
 */
@Composable
internal fun RowIcon(icon: ImageVector?, tint: Color? = null) {
    icon ?: return
    Box(
        modifier = Modifier
            .size(ROW_ICON_TILE_SIZE)
            .background(
                color = tint?.copy(alpha = 0.16f)
                    ?: MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(ROW_ICON_SIZE)
        )
    }
    Spacer(Modifier.width(16.dp))
}

private val ROW_ICON_TILE_SIZE = 36.dp
private val ROW_ICON_SIZE = 20.dp
