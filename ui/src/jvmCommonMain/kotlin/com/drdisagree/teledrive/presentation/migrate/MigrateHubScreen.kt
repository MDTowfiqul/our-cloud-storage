package com.drdisagree.teledrive.presentation.migrate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.presentation.components.GroupedList
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.migrate_active_exists
import com.drdisagree.teledrive.resources.migrate_home_card_paused
import com.drdisagree.teledrive.resources.migrate_home_card_progress
import com.drdisagree.teledrive.resources.migrate_home_card_provider_title
import com.drdisagree.teledrive.resources.migrate_hub_intro
import com.drdisagree.teledrive.resources.migrate_hub_title
import com.drdisagree.teledrive.resources.migrate_open_active
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Migration hub: every provider the drive can import from. Google Photos opens
 * its Takeout wizard; the rest open export instructions plus the generic
 * ZIP/folder import. No provider signs in or reads an account directly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrateHubScreen(
    onBack: () -> Unit,
    onOpenProvider: (ImportProvider) -> Unit,
    onOpenSession: (sessionId: String) -> Unit,
    viewModel: MigrationStatusViewModel = koinViewModel()
) {
    val scrollState = rememberScrollState()
    val lifted by rememberToolbarLift(scrollState)
    val status by viewModel.uiState.collectAsStateWithLifecycle()

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle {
                        Text(stringResource(Res.string.migrate_hub_title))
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconTooltip(label = stringResource(Res.string.common_back)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(
                                        Res.string.common_back
                                    )
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Spacer(Modifier.height(padding.calculateTopPadding() + 8.dp))
                Text(
                    text = stringResource(Res.string.migrate_hub_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(16.dp))
                val session = status.session
                if (session != null && !session.status.isTerminal) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                stringResource(
                                    Res.string.migrate_home_card_provider_title,
                                    stringResource(session.provider.ui().nameRes)
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(Res.string.migrate_active_exists),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val counts = status.counts
                            if (counts != null && counts.total > 0) {
                                Spacer(Modifier.height(12.dp))
                                if (session.status == ImportSessionStatus.RUNNING) {
                                    LinearProgressIndicator(
                                        progress = { counts.fraction },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        stringResource(
                                            Res.string.migrate_home_card_progress,
                                            counts.settled,
                                            counts.total
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        stringResource(
                                            Res.string.migrate_home_card_paused,
                                            counts.settled,
                                            counts.total
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onOpenSession(session.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(Res.string.migrate_open_active))
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                GroupedList(horizontalPadding = 16.dp) {
                    IMPORT_PROVIDER_UI.forEachIndexed { index, ui ->
                        add {
                            ProviderRow(
                                ui = ui,
                                index = index,
                                onClick = { onOpenProvider(ui.provider) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp + padding.calculateBottomPadding()))
            }
            VerticalScrollbar(
                scrollState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}
