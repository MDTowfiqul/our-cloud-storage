package com.drdisagree.teledrive.presentation.migrate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.platform.LocalUrlOpener
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.migrate_active_exists
import com.drdisagree.teledrive.resources.migrate_back
import com.drdisagree.teledrive.resources.migrate_cancel
import com.drdisagree.teledrive.resources.migrate_cancel_confirm
import com.drdisagree.teledrive.resources.migrate_done
import com.drdisagree.teledrive.resources.migrate_error_generic
import com.drdisagree.teledrive.resources.migrate_explain_body
import com.drdisagree.teledrive.resources.migrate_have_files
import com.drdisagree.teledrive.resources.migrate_next
import com.drdisagree.teledrive.resources.migrate_open_active
import com.drdisagree.teledrive.resources.migrate_open_takeout
import com.drdisagree.teledrive.resources.migrate_open_transfers
import com.drdisagree.teledrive.resources.migrate_option_albums
import com.drdisagree.teledrive.resources.migrate_option_albums_sub
import com.drdisagree.teledrive.resources.migrate_option_charging
import com.drdisagree.teledrive.resources.migrate_option_description_geo
import com.drdisagree.teledrive.resources.migrate_option_description_geo_sub
import com.drdisagree.teledrive.resources.migrate_option_favorites
import com.drdisagree.teledrive.resources.migrate_option_favorites_sub
import com.drdisagree.teledrive.resources.migrate_option_people
import com.drdisagree.teledrive.resources.migrate_option_people_sub
import com.drdisagree.teledrive.resources.migrate_option_skip_videos
import com.drdisagree.teledrive.resources.migrate_option_trash
import com.drdisagree.teledrive.resources.migrate_option_trash_sub
import com.drdisagree.teledrive.resources.migrate_option_wifi
import com.drdisagree.teledrive.resources.migrate_pause
import com.drdisagree.teledrive.resources.migrate_pick_body
import com.drdisagree.teledrive.resources.migrate_pick_folder
import com.drdisagree.teledrive.resources.migrate_pick_zips
import com.drdisagree.teledrive.resources.migrate_picked_count
import com.drdisagree.teledrive.resources.migrate_picker_unavailable
import com.drdisagree.teledrive.resources.migrate_progress_counts
import com.drdisagree.teledrive.resources.migrate_progress_speed
import com.drdisagree.teledrive.resources.migrate_progress_waiting
import com.drdisagree.teledrive.resources.migrate_report_cancelled
import com.drdisagree.teledrive.resources.migrate_report_copies
import com.drdisagree.teledrive.resources.migrate_report_duplicates
import com.drdisagree.teledrive.resources.migrate_report_failed
import com.drdisagree.teledrive.resources.migrate_report_ignored_media
import com.drdisagree.teledrive.resources.migrate_report_ignored_media_folders
import com.drdisagree.teledrive.resources.migrate_report_not_safe
import com.drdisagree.teledrive.resources.migrate_report_not_safe_ignored
import com.drdisagree.teledrive.resources.migrate_report_safe
import com.drdisagree.teledrive.resources.migrate_report_skipped
import com.drdisagree.teledrive.resources.migrate_report_title
import com.drdisagree.teledrive.resources.migrate_report_uploaded
import com.drdisagree.teledrive.resources.migrate_report_warnings
import com.drdisagree.teledrive.resources.migrate_resume
import com.drdisagree.teledrive.resources.migrate_retry_failed
import com.drdisagree.teledrive.resources.migrate_scan
import com.drdisagree.teledrive.resources.migrate_scanning
import com.drdisagree.teledrive.resources.migrate_scanning_entries
import com.drdisagree.teledrive.resources.migrate_start
import com.drdisagree.teledrive.resources.migrate_step_explain
import com.drdisagree.teledrive.resources.migrate_step_options
import com.drdisagree.teledrive.resources.migrate_step_pick
import com.drdisagree.teledrive.resources.migrate_step_progress
import com.drdisagree.teledrive.resources.migrate_step_summary
import com.drdisagree.teledrive.resources.migrate_summary_albums
import com.drdisagree.teledrive.resources.migrate_summary_archive_trash
import com.drdisagree.teledrive.resources.migrate_summary_dates
import com.drdisagree.teledrive.resources.migrate_summary_entries
import com.drdisagree.teledrive.resources.migrate_summary_ignored_media
import com.drdisagree.teledrive.resources.migrate_summary_ignored_media_folders
import com.drdisagree.teledrive.resources.migrate_summary_zero_folders
import com.drdisagree.teledrive.resources.migrate_summary_zero_hint
import com.drdisagree.teledrive.resources.migrate_summary_duplicates
import com.drdisagree.teledrive.resources.migrate_summary_in_drive
import com.drdisagree.teledrive.resources.migrate_summary_media
import com.drdisagree.teledrive.resources.migrate_summary_space
import com.drdisagree.teledrive.resources.migrate_summary_space_low
import com.drdisagree.teledrive.resources.migrate_summary_target
import com.drdisagree.teledrive.resources.migrate_summary_unreadable
import com.drdisagree.teledrive.resources.migrate_summary_warnings
import com.drdisagree.teledrive.resources.migrate_provider_cancel_confirm
import com.drdisagree.teledrive.resources.migrate_provider_error_generic
import com.drdisagree.teledrive.resources.migrate_provider_explain_note
import com.drdisagree.teledrive.resources.migrate_provider_export_subtitle
import com.drdisagree.teledrive.resources.migrate_provider_open_export
import com.drdisagree.teledrive.resources.migrate_provider_pick_body
import com.drdisagree.teledrive.resources.migrate_provider_pick_title
import com.drdisagree.teledrive.resources.migrate_provider_progress_counts
import com.drdisagree.teledrive.resources.migrate_provider_report_cancelled
import com.drdisagree.teledrive.resources.migrate_provider_report_copies
import com.drdisagree.teledrive.resources.migrate_provider_report_not_safe
import com.drdisagree.teledrive.resources.migrate_provider_report_safe
import com.drdisagree.teledrive.resources.migrate_provider_report_warnings
import com.drdisagree.teledrive.resources.migrate_provider_summary_duplicates
import com.drdisagree.teledrive.resources.migrate_provider_summary_files
import com.drdisagree.teledrive.resources.migrate_provider_summary_ignored
import com.drdisagree.teledrive.resources.migrate_provider_summary_target
import com.drdisagree.teledrive.resources.migrate_provider_title
import com.drdisagree.teledrive.resources.migrate_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Migration wizard for one provider. Google Photos runs the Takeout flow with
 * sidecar metadata; every other provider runs export instructions plus the
 * generic ZIP/folder import. Pick, progress and report steps are shared, with
 * provider-aware wording. Entry points are the hub (MigrateHubScreen), the Home
 * card and the Settings row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrateScreen(
    onBack: () -> Unit,
    onOpenTransfers: () -> Unit = {},
    provider: ImportProvider = ImportProvider.GOOGLE_PHOTOS,
    viewModel: MigrateViewModel = koinViewModel()
) {
    LaunchedEffect(provider) { viewModel.setProvider(provider) }
    val rawState by viewModel.uiState.collectAsStateWithLifecycle()
    // Until the effect lands, show the requested provider rather than flashing
    // the Google Photos wizard; an opened session carries its own provider.
    val state = if (rawState.session == null && rawState.report == null) {
        rawState.copy(provider = provider)
    } else {
        rawState
    }
    val providerName = stringResource(state.provider.ui().nameRes)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.provider.isTakeout) {
                            stringResource(Res.string.migrate_title)
                        } else {
                            stringResource(Res.string.migrate_provider_title, providerName)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.common_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.error?.let {
                Text(
                    if (state.provider.isTakeout) {
                        stringResource(Res.string.migrate_error_generic)
                    } else {
                        stringResource(
                            Res.string.migrate_provider_error_generic,
                            providerName
                        )
                    },
                    color = MaterialTheme.colorScheme.error
                )
            }
            when (state.step) {
                MigrateStep.EXPLAIN -> ExplainStep(state, viewModel)
                MigrateStep.PICK -> PickStep(state, viewModel)
                MigrateStep.SUMMARY -> SummaryStep(state, viewModel)
                MigrateStep.OPTIONS -> OptionsStep(state, viewModel)
                MigrateStep.PROGRESS -> ProgressStep(state, viewModel, onOpenTransfers)
                MigrateStep.REPORT -> ReportStep(state, viewModel, onBack)
            }
        }
    }
}

@Composable
fun MigrateReportScreen(
    sessionId: String,
    onBack: () -> Unit,
    onOpenTransfers: () -> Unit = {},
    viewModel: MigrateViewModel = koinViewModel()
) {
    LaunchedEffect(sessionId) { viewModel.openSession(sessionId) }
    MigrateScreen(onBack = onBack, onOpenTransfers = onOpenTransfers, viewModel = viewModel)
}

@Composable
private fun StepTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun ExplainStep(state: MigrateUiState, viewModel: MigrateViewModel) {
    val urlOpener = LocalUrlOpener.current
    val providerUi = state.provider.ui()
    val providerName = stringResource(providerUi.nameRes)
    StepTitle(
        if (state.provider.isTakeout) {
            stringResource(Res.string.migrate_step_explain)
        } else {
            stringResource(Res.string.migrate_provider_export_subtitle, providerName)
        }
    )
    state.activeSession?.let { active ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(Res.string.migrate_active_exists))
                Button(onClick = { viewModel.openSession(active.id) }) {
                    Text(stringResource(Res.string.migrate_open_active))
                }
            }
        }
    }
    val exportStepsRes = providerUi.exportStepsRes
    if (state.provider.isTakeout || exportStepsRes == null) {
        Text(stringResource(Res.string.migrate_explain_body))
    } else {
        Text(stringResource(exportStepsRes))
        Text(
            stringResource(
                Res.string.migrate_provider_explain_note,
                state.provider.rootFolderName
            )
        )
    }
    val exportUrl = providerUi.exportUrl
    if (exportUrl != null) {
        OutlinedButton(
            onClick = { urlOpener.open(exportUrl) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (state.provider.isTakeout) {
                    stringResource(Res.string.migrate_open_takeout)
                } else {
                    stringResource(Res.string.migrate_provider_open_export, providerName)
                }
            )
        }
    }
    Button(
        onClick = { viewModel.goTo(MigrateStep.PICK) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(Res.string.migrate_have_files))
    }
}

@Composable
private fun PickStep(state: MigrateUiState, viewModel: MigrateViewModel) {
    val picker = LocalTakeoutPicker.current
    val providerName = stringResource(state.provider.ui().nameRes)
    StepTitle(
        if (state.provider.isTakeout) {
            stringResource(Res.string.migrate_step_pick)
        } else {
            stringResource(Res.string.migrate_provider_pick_title, providerName)
        }
    )
    Text(
        if (state.provider.isTakeout) {
            stringResource(Res.string.migrate_pick_body)
        } else {
            stringResource(Res.string.migrate_provider_pick_body, providerName)
        }
    )
    if (picker == null) {
        Text(stringResource(Res.string.migrate_picker_unavailable))
    } else {
        Button(
            onClick = { picker.pickZips { viewModel.onPicked(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.scanning
        ) {
            Text(stringResource(Res.string.migrate_pick_zips))
        }
        OutlinedButton(
            onClick = {
                picker.pickFolder { reference ->
                    if (reference != null) viewModel.onPicked(listOf(reference))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.scanning
        ) {
            Text(stringResource(Res.string.migrate_pick_folder))
        }
    }
    if (state.pickedReferences.isNotEmpty()) {
        Text(
            stringResource(
                Res.string.migrate_picked_count,
                state.pickedReferences.size
            )
        )
    }
    if (state.scanning) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(
            stringResource(
                Res.string.migrate_scanning,
                state.scanSourceName.orEmpty()
            )
        )
        if (state.scanEntriesSeen > 0) {
            Text(
                stringResource(
                    Res.string.migrate_scanning_entries,
                    state.scanEntriesSeen
                )
            )
        }
        OutlinedButton(onClick = viewModel::cancelScan, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.migrate_back))
        }
    } else {
        Button(
            onClick = viewModel::scan,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.pickedReferences.isNotEmpty()
        ) {
            Text(stringResource(Res.string.migrate_scan))
        }
        OutlinedButton(
            onClick = { viewModel.goTo(MigrateStep.EXPLAIN) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.migrate_back))
        }
    }
}

@Composable
private fun SummaryStep(state: MigrateUiState, viewModel: MigrateViewModel) {
    if (!state.provider.isTakeout) {
        ArchiveSummaryStep(state, viewModel)
        return
    }
    val summary = state.summary
    StepTitle(stringResource(Res.string.migrate_step_summary))
    if (summary == null) {
        Text(stringResource(Res.string.migrate_error_generic))
        return
    }
    Text(summary.sourceNames.joinToString("\n"))
    Text(
        stringResource(
            Res.string.migrate_summary_media,
            summary.photoCount,
            summary.videoCount,
            Formatters.bytes(summary.totalBytes)
        )
    )
    if (summary.albumNames.isNotEmpty()) {
        Text(
            stringResource(
                Res.string.migrate_summary_albums,
                summary.albumNames.size,
                summary.albumOccurrences
            )
        )
        Text(summary.albumNames.joinToString(", "))
    }
    val earliest = summary.earliestTakenMs
    val latest = summary.latestTakenMs
    if (earliest != null && latest != null) {
        Text(
            stringResource(
                Res.string.migrate_summary_dates,
                Formatters.date(earliest),
                Formatters.date(latest)
            )
        )
    }
    Text(
        stringResource(
            Res.string.migrate_summary_duplicates,
            summary.estimatedDuplicates
        )
    )
    Text(
        stringResource(
            Res.string.migrate_summary_in_drive,
            summary.estimatedAlreadyInDrive
        )
    )
    Text(
        stringResource(
            Res.string.migrate_summary_archive_trash,
            summary.archiveCount,
            summary.trashCount
        )
    )
    Text(
        stringResource(
            Res.string.migrate_summary_warnings,
            summary.missingSidecars,
            summary.unpairedSidecars
        )
    )
    Text(
        stringResource(
            Res.string.migrate_summary_entries,
            summary.totalEntries,
            summary.ignoredEntries
        )
    )
    if (summary.ignoredMediaEntries > 0) {
        Text(
            stringResource(
                Res.string.migrate_summary_ignored_media,
                summary.ignoredMediaEntries,
                Formatters.bytes(summary.ignoredMediaBytes)
            ),
            color = MaterialTheme.colorScheme.error
        )
        if (summary.ignoredMediaFolders.isNotEmpty()) {
            Text(
                stringResource(
                    Res.string.migrate_summary_ignored_media_folders,
                    summary.ignoredMediaFolders.joinToString(", ")
                )
            )
        }
    }
    if (summary.mediaCount == 0) {
        Text(
            stringResource(Res.string.migrate_summary_zero_hint),
            color = MaterialTheme.colorScheme.error
        )
        if (summary.topFolders.isNotEmpty()) {
            Text(
                stringResource(
                    Res.string.migrate_summary_zero_folders,
                    summary.topFolders.joinToString(", ")
                )
            )
        }
    }
    if (summary.unreadableSources.isNotEmpty()) {
        Text(
            stringResource(
                Res.string.migrate_summary_unreadable,
                summary.unreadableSources.joinToString(", ")
            ),
            color = MaterialTheme.colorScheme.error
        )
    }
    Text(
        stringResource(
            Res.string.migrate_summary_space,
            Formatters.bytes(summary.freeBytes),
            Formatters.bytes(summary.stagingWindowBytes),
            Formatters.bytes(summary.largestFileBytes)
        )
    )
    if (!summary.fitsOnDevice) {
        Text(
            stringResource(Res.string.migrate_summary_space_low),
            color = MaterialTheme.colorScheme.error
        )
    }
    Text(stringResource(Res.string.migrate_summary_target))
    Button(
        onClick = { viewModel.goTo(MigrateStep.OPTIONS) },
        modifier = Modifier.fillMaxWidth(),
        enabled = summary.mediaCount > 0
    ) {
        Text(stringResource(Res.string.migrate_next))
    }
    OutlinedButton(
        onClick = { viewModel.goTo(MigrateStep.PICK) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(Res.string.migrate_back))
    }
}

@Composable
private fun ArchiveSummaryStep(state: MigrateUiState, viewModel: MigrateViewModel) {
    val summary = state.archiveSummary
    StepTitle(stringResource(Res.string.migrate_step_summary))
    if (summary == null) {
        Text(
            stringResource(
                Res.string.migrate_provider_error_generic,
                stringResource(state.provider.ui().nameRes)
            )
        )
        return
    }
    Text(summary.sourceNames.joinToString("\n"))
    Text(
        stringResource(
            Res.string.migrate_provider_summary_files,
            summary.fileCount,
            summary.folderCount,
            Formatters.bytes(summary.totalBytes)
        )
    )
    Text(
        stringResource(
            Res.string.migrate_provider_summary_duplicates,
            summary.estimatedDuplicates
        )
    )
    Text(
        stringResource(
            Res.string.migrate_summary_in_drive,
            summary.estimatedAlreadyInDrive
        )
    )
    if (summary.ignoredEntries > 0 || summary.nestedArchives > 0) {
        Text(
            stringResource(
                Res.string.migrate_provider_summary_ignored,
                summary.ignoredEntries,
                summary.nestedArchives
            )
        )
    }
    if (summary.unreadableSources.isNotEmpty()) {
        Text(
            stringResource(
                Res.string.migrate_summary_unreadable,
                summary.unreadableSources.joinToString(", ")
            ),
            color = MaterialTheme.colorScheme.error
        )
    }
    Text(
        stringResource(
            Res.string.migrate_summary_space,
            Formatters.bytes(summary.freeBytes),
            Formatters.bytes(summary.stagingWindowBytes),
            Formatters.bytes(summary.largestFileBytes)
        )
    )
    if (!summary.fitsOnDevice) {
        Text(
            stringResource(Res.string.migrate_summary_space_low),
            color = MaterialTheme.colorScheme.error
        )
    }
    Text(
        stringResource(
            Res.string.migrate_provider_summary_target,
            state.provider.rootFolderName
        )
    )
    Button(
        onClick = { viewModel.goTo(MigrateStep.OPTIONS) },
        modifier = Modifier.fillMaxWidth(),
        enabled = summary.fileCount > 0
    ) {
        Text(stringResource(Res.string.migrate_next))
    }
    OutlinedButton(
        onClick = { viewModel.goTo(MigrateStep.PICK) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(Res.string.migrate_back))
    }
}

@Composable
private fun OptionRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TakeoutOptionRows(state: MigrateUiState, viewModel: MigrateViewModel) {
    val options = state.options
    OptionRow(
        title = stringResource(Res.string.migrate_option_albums),
        subtitle = stringResource(Res.string.migrate_option_albums_sub),
        checked = options.albumCopies
    ) { viewModel.updateOptions { it.copy(albumCopies = !it.albumCopies) } }
    OptionRow(
        title = stringResource(Res.string.migrate_option_favorites),
        subtitle = stringResource(Res.string.migrate_option_favorites_sub),
        checked = options.favorites
    ) { viewModel.updateOptions { it.copy(favorites = !it.favorites) } }
    OptionRow(
        title = stringResource(Res.string.migrate_option_description_geo),
        subtitle = stringResource(Res.string.migrate_option_description_geo_sub),
        checked = options.descriptionAndGeo
    ) { viewModel.updateOptions { it.copy(descriptionAndGeo = !it.descriptionAndGeo) } }
    OptionRow(
        title = stringResource(Res.string.migrate_option_people),
        subtitle = stringResource(Res.string.migrate_option_people_sub),
        checked = options.people
    ) { viewModel.updateOptions { it.copy(people = !it.people) } }
    OptionRow(
        title = stringResource(Res.string.migrate_option_trash),
        subtitle = stringResource(Res.string.migrate_option_trash_sub),
        checked = options.includeTrash
    ) { viewModel.updateOptions { it.copy(includeTrash = !it.includeTrash) } }
}

@Composable
private fun OptionsStep(state: MigrateUiState, viewModel: MigrateViewModel) {
    val options = state.options
    StepTitle(stringResource(Res.string.migrate_step_options))
    if (state.provider.isTakeout) {
        TakeoutOptionRows(state, viewModel)
    }
    OptionRow(
        title = stringResource(Res.string.migrate_option_wifi),
        subtitle = null,
        checked = options.wifiOnly
    ) { viewModel.updateOptions { it.copy(wifiOnly = !it.wifiOnly) } }
    OptionRow(
        title = stringResource(Res.string.migrate_option_charging),
        subtitle = null,
        checked = options.chargingOnly
    ) { viewModel.updateOptions { it.copy(chargingOnly = !it.chargingOnly) } }
    OptionRow(
        title = stringResource(Res.string.migrate_option_skip_videos),
        subtitle = null,
        checked = options.skipVideos
    ) { viewModel.updateOptions { it.copy(skipVideos = !it.skipVideos) } }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = viewModel::start,
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.starting
    ) {
        Text(stringResource(Res.string.migrate_start))
    }
    OutlinedButton(
        onClick = { viewModel.goTo(MigrateStep.SUMMARY) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(Res.string.migrate_back))
    }
}

@Composable
private fun ProgressStep(
    state: MigrateUiState,
    viewModel: MigrateViewModel,
    onOpenTransfers: () -> Unit
) {
    var confirmCancel by remember { mutableStateOf(false) }
    StepTitle(stringResource(Res.string.migrate_step_progress))
    val counts = state.counts
    if (counts != null) {
        LinearProgressIndicator(
            progress = { counts.fraction },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            stringResource(
                if (state.provider.isTakeout) {
                    Res.string.migrate_progress_counts
                } else {
                    Res.string.migrate_provider_progress_counts
                },
                counts.settled,
                counts.total,
                counts.duplicates,
                counts.copied,
                counts.failed
            )
        )
        val speed = state.speedBytesPerSecond
        if (speed > 0) {
            val remainingBytes = (counts.totalBytes - counts.uploadedBytes -
                    counts.duplicateBytes).coerceAtLeast(0)
            val etaSeconds = remainingBytes / speed
            Text(
                stringResource(
                    Res.string.migrate_progress_speed,
                    Formatters.speed(speed),
                    formatEta(etaSeconds)
                )
            )
        } else {
            Text(stringResource(Res.string.migrate_progress_waiting))
        }
    }
    when (state.session?.status) {
        ImportSessionStatus.RUNNING -> {
            OutlinedButton(onClick = viewModel::pause, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.migrate_pause))
            }
        }

        ImportSessionStatus.PAUSED -> {
            Button(onClick = viewModel::resume, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.migrate_resume))
            }
        }

        else -> Unit
    }
    OutlinedButton(onClick = onOpenTransfers, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.migrate_open_transfers))
    }
    TextButton(
        onClick = { confirmCancel = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(Res.string.migrate_cancel),
            color = MaterialTheme.colorScheme.error
        )
    }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            text = {
                Text(
                    stringResource(
                        if (state.provider.isTakeout) {
                            Res.string.migrate_cancel_confirm
                        } else {
                            Res.string.migrate_provider_cancel_confirm
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmCancel = false
                        viewModel.cancel()
                    }
                ) {
                    Text(stringResource(Res.string.migrate_cancel))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) {
                    Text(stringResource(Res.string.migrate_back))
                }
            }
        )
    }
}

@Composable
private fun ReportStep(
    state: MigrateUiState,
    viewModel: MigrateViewModel,
    onBack: () -> Unit
) {
    StepTitle(stringResource(Res.string.migrate_report_title))
    val report = state.report
    val counts = report?.counts ?: state.counts
    if (counts != null) {
        Text(
            stringResource(
                Res.string.migrate_report_uploaded,
                counts.uploaded,
                Formatters.bytes(counts.uploadedBytes)
            )
        )
        Text(
            stringResource(
                Res.string.migrate_report_duplicates,
                counts.duplicates,
                Formatters.bytes(counts.duplicateBytes)
            )
        )
        Text(
            stringResource(
                if (state.provider.isTakeout) {
                    Res.string.migrate_report_copies
                } else {
                    Res.string.migrate_provider_report_copies
                },
                counts.copied
            )
        )
        Text(stringResource(Res.string.migrate_report_failed, counts.failed))
        Text(stringResource(Res.string.migrate_report_skipped, counts.skipped))
        if (state.provider.isTakeout) {
            Text(
                stringResource(
                    Res.string.migrate_report_warnings,
                    counts.warnings,
                    counts.truncatedMetadata,
                    counts.revivedFromTrash
                )
            )
        } else {
            Text(
                stringResource(
                    Res.string.migrate_provider_report_warnings,
                    counts.warnings,
                    counts.revivedFromTrash
                )
            )
        }
    }
    val status = report?.session?.status ?: state.session?.status
    val providerName = stringResource(state.provider.ui().nameRes)
    val scanOptions = report?.session?.options ?: state.session?.options
    val unrecognizedMedia = scanOptions?.scanIgnoredMediaEntries ?: 0
    if (unrecognizedMedia > 0) {
        Text(
            stringResource(
                Res.string.migrate_report_ignored_media,
                unrecognizedMedia,
                Formatters.bytes(scanOptions?.scanIgnoredMediaBytes ?: 0)
            ),
            color = MaterialTheme.colorScheme.error
        )
        val folders = scanOptions?.scanIgnoredMediaFolders.orEmpty()
        if (folders.isNotEmpty()) {
            Text(
                stringResource(
                    Res.string.migrate_report_ignored_media_folders,
                    folders.joinToString(", ")
                )
            )
        }
    }
    val fullyRecognized = scanOptions?.sourceFullyRecognized ?: true
    when {
        status == ImportSessionStatus.CANCELLED -> Text(
            if (state.provider.isTakeout) {
                stringResource(Res.string.migrate_report_cancelled)
            } else {
                stringResource(Res.string.migrate_provider_report_cancelled)
            }
        )

        status == ImportSessionStatus.COMPLETED &&
                counts?.safeToDeleteSource == true && fullyRecognized ->
            Text(
                if (state.provider.isTakeout) {
                    stringResource(Res.string.migrate_report_safe)
                } else {
                    stringResource(
                        Res.string.migrate_provider_report_safe,
                        providerName
                    )
                }
            )

        status == ImportSessionStatus.COMPLETED && !fullyRecognized -> Text(
            stringResource(Res.string.migrate_report_not_safe_ignored),
            color = MaterialTheme.colorScheme.error
        )

        else -> Text(
            if (state.provider.isTakeout) {
                stringResource(Res.string.migrate_report_not_safe)
            } else {
                stringResource(
                    Res.string.migrate_provider_report_not_safe,
                    providerName
                )
            }
        )
    }
    report?.failures?.takeIf { it.isNotEmpty() }?.let { failures ->
        Spacer(Modifier.height(4.dp))
        failures.forEach { failure ->
            Text(
                buildString {
                    append(failure.fileName)
                    failure.albumName?.let { append(" · $it") }
                    failure.reason?.let { append(" — $it") }
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
        Button(onClick = viewModel::retryFailed, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.migrate_retry_failed))
        }
    }
    Button(
        onClick = {
            viewModel.dismissReport()
            onBack()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(Res.string.migrate_done))
    }
}

private fun formatEta(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m"
        else -> "${totalSeconds}s"
    }
}
