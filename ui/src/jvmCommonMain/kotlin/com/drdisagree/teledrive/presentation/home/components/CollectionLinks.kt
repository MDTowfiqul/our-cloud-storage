package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.collection.CollectionType
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.GroupedList
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.collection_offline_on_device
import com.drdisagree.teledrive.resources.home_active_transfers
import com.drdisagree.teledrive.resources.home_transfer_history
import com.drdisagree.teledrive.resources.trash
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CollectionLinks(
    showArchived: Boolean,
    showHidden: Boolean,
    activeTransferCount: Int,
    offlineBytes: Long,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit
) {
    GroupedList(horizontalPadding = 0.dp) {
        CollectionType.entries.forEach { collection ->
            val visible = when (collection) {
                CollectionType.ARCHIVED -> showArchived
                CollectionType.HIDDEN -> showHidden
                else -> true
            }
            add(visible = visible) {
                CollectionRow(
                    icon = collection.icon,
                    title = stringResource(collection.titleRes),
                    subtitle = when {
                        collection == CollectionType.AVAILABLE_OFFLINE && offlineBytes > 0 ->
                            stringResource(
                                Res.string.collection_offline_on_device,
                                Formatters.bytes(offlineBytes)
                            )
                        // Archived/Hidden subtitles state where the files are;
                        // Favorites ("Files you starred") and empty Offline only
                        // repeat their titles, so they get none.
                        collection == CollectionType.ARCHIVED ||
                            collection == CollectionType.HIDDEN ->
                            stringResource(collection.subtitleRes)

                        else -> null
                    },
                    onClick = { onOpenCollection(collection) }
                )
            }
        }
        add {
            CollectionRow(
                icon = Icons.Filled.SwapVert,
                title = stringResource(Res.string.home_transfer_history),
                subtitle = if (activeTransferCount > 0) {
                    pluralStringResource(
                        Res.plurals.home_active_transfers,
                        activeTransferCount,
                        activeTransferCount
                    )
                } else {
                    null
                },
                onClick = onOpenTransfers
            )
        }
        add {
            CollectionRow(
                icon = Icons.Filled.Delete,
                title = stringResource(Res.string.trash),
                onClick = onOpenTrash
            )
        }
    }
}
