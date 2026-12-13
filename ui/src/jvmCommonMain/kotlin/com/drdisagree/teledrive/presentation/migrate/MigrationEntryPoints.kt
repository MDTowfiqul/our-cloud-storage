package com.drdisagree.teledrive.presentation.migrate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.drdisagree.teledrive.resources.migrate_home_card_title
import com.drdisagree.teledrive.resources.migrate_settings_subtitle
import com.drdisagree.teledrive.resources.migrate_title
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
 * Home entry point for the integrator: place near the Backup card. Renders nothing
 * when there is no migration, or after a finished report was dismissed. Tapping
 * opens the wizard/report via [onOpen] with the session id (null for a fresh start).
 */
@Composable
fun MigrationHomeCard(
    onOpen: (sessionId: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MigrationStatusViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session = state.session ?: return
    if (session.dismissed && session.status.isTerminal) return
    val counts = state.counts
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpen(session.id) }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(Res.string.migrate_home_card_title),
                style = MaterialTheme.typography.titleMedium
            )
            when {
                session.status == ImportSessionStatus.RUNNING && counts != null -> {
                    LinearProgressIndicator(
                        progress = { counts.fraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        stringResource(
                            Res.string.migrate_home_card_progress,
                            counts.settled,
                            counts.total
                        )
                    )
                }

                session.status == ImportSessionStatus.PAUSED && counts != null -> {
                    Text(
                        stringResource(
                            Res.string.migrate_home_card_paused,
                            counts.settled,
                            counts.total
                        )
                    )
                }

                counts != null && counts.failed > 0 -> {
                    Text(
                        stringResource(
                            Res.string.migrate_home_card_done_failures,
                            counts.failed
                        )
                    )
                }

                else -> Text(stringResource(Res.string.migrate_home_card_done))
            }
        }
    }
}

/**
 * Settings entry point for the integrator: place in the Backup section beside the
 * Wi-Fi/charging switches. [onOpen] navigates to Route.Migrate.
 */
@Composable
fun MigrationSettingsRow(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.migrate_title),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                stringResource(Res.string.migrate_settings_subtitle),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
