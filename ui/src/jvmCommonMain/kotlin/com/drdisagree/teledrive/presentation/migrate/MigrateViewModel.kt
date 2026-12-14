package com.drdisagree.teledrive.presentation.migrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import com.drdisagree.teledrive.domain.repository.MigrationRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MigrateViewModel(
    private val migrationRepository: MigrationRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MigrateUiState())
    val uiState: StateFlow<MigrateUiState> = _uiState.asStateFlow()

    private var sessionJob: Job? = null
    private var scanJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = settingsRepository.preferences.first()
            _uiState.update { state ->
                state.copy(
                    options = state.options.copy(
                        wifiOnly = prefs.backupWifiOnly,
                        chargingOnly = prefs.backupChargingOnly
                    )
                )
            }
        }
        viewModelScope.launch {
            migrationRepository.observeActiveSession().collect { active ->
                _uiState.update { it.copy(activeSession = active) }
            }
        }
    }

    /**
     * Points the wizard at [provider]. A fresh wizard resets; an opened session
     * keeps its own provider, which [openSession] sets from the session itself.
     */
    fun setProvider(provider: ImportProvider) {
        _uiState.update { state ->
            if (state.provider == provider || state.session != null ||
                state.report != null
            ) {
                state
            } else {
                state.copy(
                    provider = provider,
                    step = MigrateStep.EXPLAIN,
                    pickedReferences = emptyList(),
                    summary = null,
                    archiveSummary = null,
                    error = null,
                    options = state.options.copy(providerId = provider.id)
                )
            }
        }
    }

    fun goTo(step: MigrateStep) {
        _uiState.update { it.copy(step = step, error = null) }
    }

    fun onPicked(references: List<String>) {
        if (references.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                pickedReferences = (state.pickedReferences + references).distinct(),
                error = null
            )
        }
    }

    fun clearPicked() {
        _uiState.update { it.copy(pickedReferences = emptyList(), summary = null) }
    }

    fun scan() {
        val references = _uiState.value.pickedReferences
        if (references.isEmpty() || _uiState.value.scanning) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(scanning = true, error = null, scanEntriesSeen = 0)
            }
            val provider = _uiState.value.provider
            val onProgress = { name: String, seen: Int ->
                _uiState.update {
                    it.copy(scanSourceName = name, scanEntriesSeen = seen)
                }
            }
            if (provider.isTakeout) {
                when (val result = migrationRepository.scan(references, onProgress)) {
                    is AppResult.Success -> _uiState.update {
                        it.copy(
                            scanning = false,
                            summary = result.value,
                            step = MigrateStep.SUMMARY
                        )
                    }

                    is AppResult.Failure -> _uiState.update {
                        it.copy(scanning = false, error = result.error.toString())
                    }
                }
            } else {
                when (
                    val result = migrationRepository.scanArchive(
                        provider, references, onProgress
                    )
                ) {
                    is AppResult.Success -> _uiState.update {
                        it.copy(
                            scanning = false,
                            archiveSummary = result.value,
                            step = MigrateStep.SUMMARY
                        )
                    }

                    is AppResult.Failure -> _uiState.update {
                        it.copy(scanning = false, error = result.error.toString())
                    }
                }
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        _uiState.update { it.copy(scanning = false) }
    }

    fun updateOptions(transform: (MigrationOptions) -> MigrationOptions) {
        _uiState.update { it.copy(options = transform(it.options)) }
    }

    fun start() {
        if (_uiState.value.starting) return
        viewModelScope.launch {
            _uiState.update { it.copy(starting = true, error = null) }
            val options = _uiState.value.options.copy(
                providerId = _uiState.value.provider.id
            )
            when (val result = migrationRepository.start(options)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(starting = false, step = MigrateStep.PROGRESS)
                    }
                    observeSession(result.value)
                }

                is AppResult.Failure -> _uiState.update {
                    it.copy(starting = false, error = result.error.toString())
                }
            }
        }
    }

    /** Opens an existing session at its progress or report step. */
    fun openSession(sessionId: String) {
        viewModelScope.launch {
            val report = migrationRepository.report(sessionId)
            val status = report?.session?.status
            _uiState.update {
                it.copy(
                    provider = report?.session?.provider ?: it.provider,
                    report = report,
                    step = if (status != null && status.isTerminal) {
                        MigrateStep.REPORT
                    } else {
                        MigrateStep.PROGRESS
                    }
                )
            }
            observeSession(sessionId)
        }
    }

    private fun observeSession(sessionId: String) {
        sessionJob?.cancel()
        sessionJob = viewModelScope.launch {
            launch {
                migrationRepository.observeSession(sessionId).collect { session ->
                    _uiState.update { state ->
                        val finished = session?.status?.isTerminal == true
                        state.copy(
                            session = session,
                            step = if (finished && state.step == MigrateStep.PROGRESS) {
                                MigrateStep.REPORT
                            } else {
                                state.step
                            }
                        )
                    }
                    if (session?.status?.isTerminal == true) {
                        val report = migrationRepository.report(sessionId)
                        _uiState.update { it.copy(report = report) }
                    }
                }
            }
            launch {
                migrationRepository.observeCounts(sessionId).collect { counts ->
                    _uiState.update { it.copy(counts = counts) }
                }
            }
            launch {
                migrationRepository.observeSpeed(sessionId).collect { speed ->
                    _uiState.update { it.copy(speedBytesPerSecond = speed) }
                }
            }
        }
    }

    fun pause() {
        val sessionId = _uiState.value.session?.id ?: return
        viewModelScope.launch { migrationRepository.pause(sessionId) }
    }

    fun resume() {
        val sessionId = _uiState.value.session?.id
            ?: _uiState.value.activeSession?.id
            ?: return
        viewModelScope.launch {
            migrationRepository.resume(sessionId)
            _uiState.update { it.copy(step = MigrateStep.PROGRESS) }
            observeSession(sessionId)
        }
    }

    fun cancel() {
        val sessionId = _uiState.value.session?.id ?: return
        viewModelScope.launch { migrationRepository.cancel(sessionId) }
    }

    fun retryFailed() {
        val sessionId = _uiState.value.session?.id
            ?: _uiState.value.report?.session?.id
            ?: return
        viewModelScope.launch {
            migrationRepository.retryFailed(sessionId)
            _uiState.update { it.copy(step = MigrateStep.PROGRESS, report = null) }
            observeSession(sessionId)
        }
    }

    fun dismissReport() {
        val sessionId = _uiState.value.report?.session?.id
            ?: _uiState.value.session?.id
            ?: return
        viewModelScope.launch { migrationRepository.dismiss(sessionId) }
    }

    val isRunning: Boolean
        get() = _uiState.value.session?.status == ImportSessionStatus.RUNNING
}
