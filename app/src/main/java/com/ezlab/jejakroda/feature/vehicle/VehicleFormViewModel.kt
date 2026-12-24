package com.ezlab.jejakroda.feature.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.VehicleFormInput
import com.ezlab.jejakroda.domain.model.VehicleType
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import com.ezlab.jejakroda.domain.usecase.vehicle.AddVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.UpdateVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.VehicleValidator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleFormUiState(
    val isEditMode: Boolean = false,
    val isLoadingExisting: Boolean = false,
    val vehicleId: String? = null,
    val vehicleType: VehicleType = VehicleType.CAR,
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val yearText: String = "",
    val licensePlate: String = "",
    val vinNumber: String = "",
    val engineNumber: String = "",
    val initialOdometerText: String = "0",
    val notes: String = "",
    val isPrimary: Boolean = false,
    val existingPhotoPath: String? = null,
    val selectedPhotoUri: String? = null,
    val removeExistingPhoto: Boolean = false,
    val nameError: String? = null,
    val brandError: String? = null,
    val modelError: String? = null,
    val yearError: String? = null,
    val odometerError: String? = null,
    val isSubmitting: Boolean = false
)

sealed interface VehicleFormUiEffect {
    data class Saved(val vehicleId: String, val message: String) : VehicleFormUiEffect
    data class ShowError(val message: String) : VehicleFormUiEffect
}

class VehicleFormViewModel(
    private val vehicleId: String?,
    private val vehicleRepository: VehicleRepository,
    private val addVehicleUseCase: AddVehicleUseCase,
    private val updateVehicleUseCase: UpdateVehicleUseCase,
    private val validator: VehicleValidator,
    private val dateTimeProvider: DateTimeProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        VehicleFormUiState(
            isEditMode = vehicleId != null,
            isLoadingExisting = vehicleId != null,
            vehicleId = vehicleId,
            yearText = dateTimeProvider.today().year.toString()
        )
    )
    val uiState: StateFlow<VehicleFormUiState> = _uiState.asStateFlow()

    private val _effects = Channel<VehicleFormUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        if (vehicleId != null) {
            loadExistingVehicle(vehicleId)
        }
    }

    private fun loadExistingVehicle(id: String) {
        viewModelScope.launch {
            val vehicle = vehicleRepository.getVehicleById(id)
            if (vehicle == null) {
                _uiState.update { it.copy(isLoadingExisting = false) }
                _effects.send(VehicleFormUiEffect.ShowError("Kendaraan tidak ditemukan."))
                return@launch
            }
            _uiState.update {
                it.copy(
                    isLoadingExisting = false,
                    vehicleType = vehicle.vehicleType,
                    name = vehicle.name,
                    brand = vehicle.brand,
                    model = vehicle.model,
                    yearText = vehicle.manufactureYear.toString(),
                    licensePlate = vehicle.licensePlate.orEmpty(),
                    vinNumber = vehicle.vinNumber.orEmpty(),
                    engineNumber = vehicle.engineNumber.orEmpty(),
                    initialOdometerText = if (vehicle.vehicleType == VehicleType.BICYCLE) {
                        vehicle.initialOdometerKm.toString()
                    } else {
                        vehicle.initialOdometerKm.toLong().toString()
                    },
                    notes = vehicle.notes.orEmpty(),
                    isPrimary = vehicle.isPrimary,
                    existingPhotoPath = vehicle.photoAbsolutePath
                )
            }
        }
    }

    fun onVehicleTypeChanged(type: VehicleType) {
        if (_uiState.value.isEditMode) return
        _uiState.update { it.copy(vehicleType = type) }
    }

    fun onNameChanged(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onBrandChanged(value: String) = _uiState.update { it.copy(brand = value, brandError = null) }
    fun onModelChanged(value: String) = _uiState.update { it.copy(model = value, modelError = null) }
    fun onYearChanged(value: String) = _uiState.update { it.copy(yearText = value.take(4), yearError = null) }
    fun onLicensePlateChanged(value: String) = _uiState.update { it.copy(licensePlate = value) }
    fun onVinChanged(value: String) = _uiState.update { it.copy(vinNumber = value) }
    fun onEngineNumberChanged(value: String) = _uiState.update { it.copy(engineNumber = value) }
    fun onInitialOdometerChanged(value: String) =
        _uiState.update { it.copy(initialOdometerText = value, odometerError = null) }
    fun onNotesChanged(value: String) = _uiState.update { it.copy(notes = value) }
    fun onIsPrimaryChanged(checked: Boolean) = _uiState.update { it.copy(isPrimary = checked) }

    fun onPhotoSelected(uriString: String) {
        _uiState.update {
            it.copy(selectedPhotoUri = uriString, removeExistingPhoto = false)
        }
    }

    fun onRemovePhoto() {
        _uiState.update {
            it.copy(
                selectedPhotoUri = null,
                existingPhotoPath = null,
                removeExistingPhoto = true
            )
        }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val parsedKm = state.initialOdometerText.replace(',', '.').toDoubleOrNull()
        val formInput = VehicleFormInput(
            name = state.name,
            vehicleType = state.vehicleType,
            brand = state.brand,
            model = state.model,
            manufactureYear = state.yearText.toIntOrNull(),
            licensePlate = state.licensePlate,
            vinNumber = state.vinNumber,
            engineNumber = state.engineNumber,
            purchaseDate = null,
            initialOdometerKm = parsedKm,
            isPrimary = state.isPrimary,
            notes = state.notes
        )

        val validation = validator.validate(
            input = formInput,
            currentYear = dateTimeProvider.today().year,
            validateInitialOdometer = !state.isEditMode
        )

        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    nameError = validation.nameError,
                    brandError = validation.brandError,
                    modelError = validation.modelError,
                    yearError = validation.yearError,
                    odometerError = validation.odometerError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = if (state.isEditMode && state.vehicleId != null) {
                updateVehicleUseCase(
                    vehicleId = state.vehicleId,
                    rawInput = formInput,
                    newPhotoSourceUri = state.selectedPhotoUri,
                    removeExistingPhoto = state.removeExistingPhoto
                )
            } else {
                addVehicleUseCase(
                    rawInput = formInput,
                    photoSourceUri = state.selectedPhotoUri
                )
            }

            _uiState.update { it.copy(isSubmitting = false) }
            when (result) {
                is AppResult.Success -> _effects.send(
                    VehicleFormUiEffect.Saved(
                        vehicleId = result.data.id,
                        message = if (state.isEditMode) "Profil kendaraan diperbarui." else "Kendaraan berhasil ditambahkan."
                    )
                )
                is AppResult.Error -> {
                    val msg = when (val err = result.error) {
                        is AppError.Validation -> err.message
                        is AppError.Storage -> err.message
                        else -> "Terjadi kesalahan saat menyimpan kendaraan."
                    }
                    _effects.send(VehicleFormUiEffect.ShowError(msg))
                }
            }
        }
    }
}
