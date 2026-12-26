package com.ezlab.jejakroda.domain.usecase.checklist

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.ChecklistItem
import com.ezlab.jejakroda.domain.model.ChecklistType
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.VehicleChecklist
import com.ezlab.jejakroda.domain.repository.ChecklistRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

class ObserveChecklistsUseCase(
    private val checklistRepository: ChecklistRepository
) {
    operator fun invoke(vehicleId: String): Flow<List<VehicleChecklist>> =
        checklistRepository.observeChecklists(vehicleId)
}

data class ChecklistDraftItem(
    val itemName: String,
    val conditionStatus: ConditionStatus = ConditionStatus.GOOD,
    val notes: String? = null
)

class SaveChecklistSessionUseCase(
    private val checklistRepository: ChecklistRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        vehicleId: String,
        title: String,
        checklistType: ChecklistType = ChecklistType.ROUTINE,
        checkedDate: LocalDate,
        odometerKm: Double?,
        notes: String?,
        draftItems: List<ChecklistDraftItem>
    ): AppResult<VehicleChecklist> {
        val cleanTitle = title.trim()
        if (vehicleId.isBlank()) {
            return AppResult.Error(AppError.Validation("vehicleId", "Kendaraan wajib dipilih."))
        }
        if (cleanTitle.isEmpty()) {
            return AppResult.Error(AppError.Validation("title", "Judul pemeriksaan wajib diisi."))
        }
        val validItems = draftItems.filter { it.itemName.isNotBlank() }
        if (validItems.isEmpty()) {
            return AppResult.Error(AppError.Validation("items", "Minimal satu poin pemeriksaan wajib diisi."))
        }
        if (odometerKm != null && odometerKm < 0.0) {
            return AppResult.Error(AppError.Validation("odometerKm", "Kilometer tidak boleh negatif."))
        }

        val checklistId = UUID.randomUUID().toString()
        val now = dateTimeProvider.nowMillis()
        val items = validItems.mapIndexed { idx, draft ->
            ChecklistItem(
                id = UUID.randomUUID().toString(),
                checklistId = checklistId,
                itemName = draft.itemName.trim(),
                conditionStatus = draft.conditionStatus,
                sortOrder = idx,
                notes = draft.notes?.trim()?.takeIf { it.isNotEmpty() }
            )
        }

        val checklist = VehicleChecklist(
            id = checklistId,
            vehicleId = vehicleId,
            checklistType = checklistType,
            title = cleanTitle,
            checkedDate = checkedDate,
            odometerKm = odometerKm,
            goodCount = items.count { it.conditionStatus == ConditionStatus.GOOD },
            needsCheckCount = items.count { it.conditionStatus == ConditionStatus.NEEDS_CHECK },
            needsRepairCount = items.count { it.conditionStatus == ConditionStatus.NEEDS_REPAIR },
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = now,
            updatedAt = now,
            items = items
        )
        return checklistRepository.saveChecklist(checklist)
    }
}

class DeleteChecklistUseCase(
    private val checklistRepository: ChecklistRepository
) {
    suspend operator fun invoke(checklistId: String): AppResult<Unit> =
        checklistRepository.deleteChecklist(checklistId)
}
