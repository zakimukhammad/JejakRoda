package com.ezlab.jejakroda.feature.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.userMessage
import com.ezlab.jejakroda.domain.model.CurrencyCode
import com.ezlab.jejakroda.domain.model.DistanceUnit
import com.ezlab.jejakroda.domain.model.ReportData
import com.ezlab.jejakroda.domain.model.ReportExportFormat
import com.ezlab.jejakroda.domain.model.ReportPeriodFilter
import com.ezlab.jejakroda.domain.model.Vehicle
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.report.ExportReportUseCase
import com.ezlab.jejakroda.domain.usecase.report.GenerateReportDataUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportUiState(
    val isLoading: Boolean = true,
    val isExporting: Boolean = false,
    val selectedVehicleId: String? = null,
    val selectedPeriod: ReportPeriodFilter = ReportPeriodFilter.THIS_YEAR,
    val vehicles: List<Vehicle> = emptyList(),
    val report: ReportData = ReportData(),
    val currencyCode: CurrencyCode = CurrencyCode.IDR,
    val distanceUnit: DistanceUnit = DistanceUnit.KM
)

sealed interface ReportUiEffect {
    data class ShowMessage(val message: String) : ReportUiEffect
    data class ShareFile(val absolutePath: String, val mimeType: String) : ReportUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModel(
    initialVehicleId: String?,
    observeVehiclesUseCase: ObserveVehiclesUseCase,
    private val generateReportDataUseCase: GenerateReportDataUseCase,
    private val exportReportUseCase: ExportReportUseCase,
    observeAppPreferencesUseCase: ObserveAppPreferencesUseCase
) : ViewModel() {

    private val selectedVehicleId = MutableStateFlow(initialVehicleId)
    private val selectedPeriod = MutableStateFlow(ReportPeriodFilter.THIS_YEAR)
    private val isExporting = MutableStateFlow(false)
    private val _effects = Channel<ReportUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val reportFlow = combine(selectedVehicleId, selectedPeriod) { vid, period ->
        vid to period
    }.flatMapLatest { (vid, period) ->
        generateReportDataUseCase(vid, period)
    }

    val uiState: StateFlow<ReportUiState> = combine(
        observeVehiclesUseCase(includeArchived = false),
        reportFlow,
        combine(selectedVehicleId, selectedPeriod, isExporting) { vid, period, exp -> Triple(vid, period, exp) },
        observeAppPreferencesUseCase()
    ) { vehicles, report, (vid, period, exporting), prefs ->
        ReportUiState(
            isLoading = false,
            isExporting = exporting,
            selectedVehicleId = vid,
            selectedPeriod = period,
            vehicles = vehicles,
            report = report,
            currencyCode = prefs.currencyCode,
            distanceUnit = prefs.distanceUnit
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportUiState(selectedVehicleId = initialVehicleId)
    )

    fun onVehicleSelected(vehicleId: String?) {
        selectedVehicleId.value = vehicleId
    }

    fun onPeriodSelected(period: ReportPeriodFilter) {
        selectedPeriod.value = period
    }

    fun onExportToUri(format: ReportExportFormat, destinationUriString: String) {
        val snapshot = uiState.value
        viewModelScope.launch {
            isExporting.value = true
            when (val res = exportReportUseCase.exportToUri(
                report = snapshot.report,
                format = format,
                currencyCode = snapshot.currencyCode,
                distanceUnit = snapshot.distanceUnit,
                destinationUriString = destinationUriString
            )) {
                is AppResult.Success -> _effects.send(
                    ReportUiEffect.ShowMessage("Laporan ${format.name} berhasil disimpan.")
                )
                is AppResult.Error -> _effects.send(ReportUiEffect.ShowMessage(res.error.userMessage()))
            }
            isExporting.value = false
        }
    }

    fun onShareReport(format: ReportExportFormat) {
        val snapshot = uiState.value
        viewModelScope.launch {
            isExporting.value = true
            when (val res = exportReportUseCase.createShareablePath(
                report = snapshot.report,
                format = format,
                currencyCode = snapshot.currencyCode,
                distanceUnit = snapshot.distanceUnit
            )) {
                is AppResult.Success -> _effects.send(
                    ReportUiEffect.ShareFile(res.data, format.mimeType)
                )
                is AppResult.Error -> _effects.send(ReportUiEffect.ShowMessage(res.error.userMessage()))
            }
            isExporting.value = false
        }
    }
}
