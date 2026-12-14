package com.drdisagree.teledrive.presentation.migrate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationSession
import com.drdisagree.teledrive.domain.repository.MigrationRepository
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.migrate_home_card_done
import com.drdisagree.teledrive.resources.migrate_home_card_done_failures
import com.drdisagree.teledrive.resources.migrate_home_card_paused
import com.drdisagree.teledrive.resources.migrate_home_card_progress
import com.drdisagree.teledrive.resources.migrate_home_card_provider_title
import com.drdisagree.teledrive.resources.migrate_hub_subtitle
import com.drdisagree.teledrive.resources.migrate_hub_title
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

data class MigrationStatusUiState(
    val session: MigrationSession? = null,
    val counts: MigrationCounts? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationStatusViewModel(
    migrationRepository: MigrationRepository
) : ViewModel() {

    val uiState: StateFlow<MigrationStatusUiState> =
        migrationRepository.observeLatestSession()
            .flatMapLatest { session ->
                if (session == null) {
                    flowOf(MigrationStatusUiState())
                } else {
                    combine(
                        flowOf(session),
                        migrationRepository.observeCounts(session.id)
                    ) { current, counts ->
                        MigrationStatusUiState(current, counts)
                    }
                }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                MigrationStatusUiState()
            )
}

/**
 * Home entry point. With no live migration it invites into the migrate hub
 * ([onOpen] with a null session id); with one it shows that session's provider
 * and progress and opens it. A dismissed finished report returns to the invite.
 */
@Composable
fun MigrationHomeCard(
    onOpen: (sessionId: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MigrationStatusViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session = state.session?.takeUnless { it.dismissed && it.status.isTerminal }
    val counts = state.counts
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onOpen(session?.id) },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (session != null) {
                    val ui = session.provider.ui()
                    ProviderTile(ui, IMPORT_PROVIDER_UI.indexOf(ui))
                } else {
                    MigrationIconTile()
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (session != null) {
                            stringResource(
                                Res.string.migrate_home_card_provider_title,
                                stringResource(session.provider.ui().nameRes)
                            )
                        } else {
                            stringResource(Res.string.migrate_hub_title)
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = when {
                            session == null ->
                                stringResource(Res.string.migrate_hub_subtitle)

                            session.status == ImportSessionStatus.PAUSED &&
                                    counts != null -> stringResource(
                                Res.string.migrate_home_card_paused,
                                counts.settled,
                                counts.total
                            )

                            session.status == ImportSessionStatus.RUNNING &&
                                    counts != null -> stringResource(
                                Res.string.migrate_home_card_progress,
                                counts.settled,
                                counts.total
                            )

                            counts != null && counts.failed > 0 -> stringResource(
                                Res.string.migrate_home_card_done_failures,
                                counts.failed
                            )

                            else -> stringResource(Res.string.migrate_home_card_done)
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
            if (session?.status == ImportSessionStatus.RUNNING &&
                counts != null && counts.total > 0
            ) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { counts.fraction },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** The 40dp icon tile Settings section rows use, with the migration icon. */
@Composable
private fun MigrationIconTile() {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CloudDownload,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/**
 * Settings entry point, laid out exactly like the section rows around it:
 * icon tile, title, subtitle, chevron. [onOpen] navigates to the migrate hub.
 */
@Composable
fun MigrationSettingsRow(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MigrationIconTile()
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.migrate_hub_title),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = stringResource(Res.string.migrate_hub_subtitle),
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
