package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.horizontalFadingEdges
import com.drdisagree.teledrive.presentation.components.wheelToHorizontalScroll
import com.drdisagree.teledrive.presentation.settings.components.ThemeColorTile
import com.drdisagree.teledrive.presentation.theme.colorScheme

/**
 * Horizontal row of theme preview cards. Each card previews the theme's real
 * scheme in the mode the app is currently in (light or dark), so what you see
 * is what selecting it applies. Tapping applies immediately app-wide.
 */
@Composable
fun ThemeColorPicker(
    labels: Map<ThemeColor, String>,
    selected: ThemeColor,
    onSelect: (ThemeColor) -> Unit
) {
    val themes = ThemeColor.entries
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = themes.indexOf(selected).coerceAtLeast(0)
    )
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalFadingEdges(listState)
                .wheelToHorizontalScroll(listState)
        ) {
            items(themes, key = { it.name }) { theme ->
                ThemeColorTile(
                    scheme = theme.colorScheme(darkTheme),
                    label = labels[theme].orEmpty(),
                    selected = theme == selected,
                    onClick = { onSelect(theme) }
                )
            }
        }
        HorizontalScrollbar(listState)
    }
}
