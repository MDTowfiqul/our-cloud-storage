package com.drdisagree.teledrive.presentation.migrate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.migrate_provider_export_subtitle
import com.drdisagree.teledrive.resources.migrate_provider_photos_subtitle
import org.jetbrains.compose.resources.stringResource

/**
 * Monogram tile in the same 40dp circle the Settings section rows use, rotating
 * through the theme's container colors so providers are told apart without
 * brand logos or hard-coded brand colors.
 */
@Composable
fun ProviderTile(ui: ImportProviderUi, index: Int, modifier: Modifier = Modifier) {
    val (container, content) = when (index % 3) {
        0 -> MaterialTheme.colorScheme.primaryContainer to
                MaterialTheme.colorScheme.onPrimaryContainer

        1 -> MaterialTheme.colorScheme.secondaryContainer to
                MaterialTheme.colorScheme.onSecondaryContainer

        else -> MaterialTheme.colorScheme.tertiaryContainer to
                MaterialTheme.colorScheme.onTertiaryContainer
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .background(color = container, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ui.monogram,
            color = content,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (ui.monogram.length > 2) 11.sp else 14.sp
        )
    }
}

/** One provider in the migrate hub, laid out like a Settings section row. */
@Composable
fun ProviderRow(
    ui: ImportProviderUi,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = stringResource(ui.nameRes)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProviderTile(ui, index)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (ui.provider.isTakeout) {
                    stringResource(Res.string.migrate_provider_photos_subtitle)
                } else {
                    stringResource(Res.string.migrate_provider_export_subtitle, name)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
