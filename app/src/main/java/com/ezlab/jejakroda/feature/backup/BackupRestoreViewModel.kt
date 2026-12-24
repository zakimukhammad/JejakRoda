package com.ezlab.jejakroda.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.BackupFormat
import com.ezlab.jejakroda.domain.model.BackupSummary
import com.ezlab.jejakroda.domain.model.RestoreMode
import com.ezlab.jejakroda.domain.usecase.backup.ExportBackupUseCase
import com.ezlab.jejakroda.domain.usecase.backup.GetLocalBackupSummaryUseCase
import com.ezlab.jejakroda.domain.usecase.backup.InspectBackupUseCase
import com.ezlab.jejakroda.domain.usecase.backup.RestoreBackupUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RestorePreviewState(
    val sourceUri: String,
    val summary: BackupSummary,
    val selectedMode: RestoreMode = RestoreMode.MERGE
)

data class BackupRestoreUiState(
    val localSummary: BackupSummary? = null,
    val lastBackupTimestamp: Long? = null,
    val lastBackupFormat: String? = null,
    val isBusy: Boolean = false,
    val busyMessage: String? = null,
    val restorePreview: RestorePreviewState? = null
)

sealed interface BackupRestoreUiEffect {
    data class ShowMessage(val message: String) : BackupRestoreUiEffect
    data class RestoreCompleted(val message: String) : BackupRestoreUiEffect
}

class BackupRestoreViewModel(
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
    private val getLocalBackupSummaryUseCase: GetLocalBackupSummaryUseCase,
    private val exportBackupUseCase: ExportBackupUseCase,
    private val inspectBackupUseCase: InspectBackupUseCase,
    private val restoreBackupUseCase: RestoreBackupUseCase
) : ViewModel() {

    private data class InternalState(
        val localSummary: BackupSummary? = null,
        val isBusy: Boolean = false,
        val busyMessage: String? = null,
        val restorePreview: RestorePreviewState? = null
    )

    private val internalState = MutableStateFlow(InternalState())
    private val _effects = Channel<BackupRestoreUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        refreshLocalSummary()
    }

    val uiState: StateFlow<BackupRestoreUiState> = combine(
        observeAppPreferencesUseCase(),
        internalState
    ) { prefs, internal ->
        BackupRestoreUiState(
            localSummary = internal.localSummary,
            lastBackupTimestamp = prefs.lastBackupTimestamp,
            lastBackupFormat = prefs.lastBackupFormat,
            isBusy = internal.isBusy,
            busyMessage = internal.busyMessage,
            restorePreview = internal.restorePreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupRestoreUiState()
    )

    fun refreshLocalSummary() {
        viewModelScope.launch {
            runCatching { getLocalBackupSummaryUseCase() }
                .onSuccess { summary -> internalState.update { it.copy(localSummary = summary) } }
        }
    }

    fun onExportToUri(destinationUriString: String, format: BackupFormat) {
        viewModelScope.launch {
            internalState.update {
                it.copy(
                    isBusy = true,
                    busyMessage = if (format == BackupFormat.ZIP) "Mengemas backup ZIP & foto..." else "Menyimpan backup JSON..."
                )
            }
            val result = exportBackupUseCase(destinationUriString, format)
            internalState.update { it.copy(isBusy = false, busyMessage = null) }

            when (result) {
                is AppResult.Success -> _effects.send(
                    BackupRestoreUiEffect.ShowMessage(
                        "Backup ${format.name} berhasil disimpan (${result.data.vehicleCount} kendaraan, ${result.data.mediaCount} foto)."
                    )
                )
                is AppResult.Error -> _effects.send(
                    BackupRestoreUiEffect.ShowMessage(extractErrorMessage(result.error))
                )
            }
        }
    }

    fun onInspectFile(sourceUriString: String) {
        viewModelScope.launch {
            internalState.update { it.copy(isBusy = true, busyMessage = "Memvalidasi integritas file backup...") }
            val result = inspectBackupUseCase(sourceUriString)
            internalState.update { it.copy(isBusy = false, busyMessage = null) }

            when (result) {
                is AppResult.Success -> {
                    internalState.update {
                        it.copy(
                            restorePreview = RestorePreviewState(
                                sourceUri = sourceUriString,
                                summary = result.data,
                                selectedMode = RestoreMode.MERGE
                            )
                        )
                    }
                }
                is AppResult.Error -> _effects.send(
                    BackupRestoreUiEffect.ShowMessage(extractErrorMessage(result.error))
                )
            }
        }
    }

    fun onSelectRestoreMode(mode: RestoreMode) {
        internalState.update { state ->
            state.copy(restorePreview = state.restorePreview?.copy(selectedMode = mode))
        }
    }

    fun onDismissRestorePreview() {
        internalState.update { it.copy(restorePreview = null) }
    }

    fun onConfirmRestore() {
        val preview = internalState.value.restorePreview ?: return
        internalState.update {
            it.copy(
                restorePreview = null,
                isBusy = true,
                busyMessage = "Memulihkan data & menjadwalkan ulang pengingat..."
            )
        }
        viewModelScope.launch {
            val result = restoreBackupUseCase(preview.sourceUri, preview.selectedMode)
            internalState.update { it.copy(isBusy = false, busyMessage = null) }

            when (result) {
                is AppResult.Success -> {
                    refreshLocalSummary()
                    _effects.send(
                        BackupRestoreUiEffect.RestoreCompleted(
                            "Pemulihan berhasil: ${result.data.vehiclesRestored} kendaraan, ${result.data.servicesRestored} servis, ${result.data.mediaRestored} foto."
                        )
                    )
                }
                is AppResult.Error -> _effects.send(
                    BackupRestoreUiEffect.ShowMessage(extractErrorMessage(result.error))
                )
            }
        }
    }

    private fun extractErrorMessage(error: AppError): String = when (error) {
        is AppError.BackupInvalid -> error.detail ?: "File backup tidak valid."
        is AppError.Storage -> error.message
        is AppError.Validation -> error.message
        else -> "Terjadi kesalahan saat memproses backup."
    }
}
