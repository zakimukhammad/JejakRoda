package com.ezlab.jejakroda.domain.model

import java.time.LocalDate

enum class ChecklistType {
    ROUTINE,
    PRE_TRIP
}

data class ChecklistItem(
    val id: String,
    val checklistId: String,
    val itemName: String,
    val conditionStatus: ConditionStatus = ConditionStatus.GOOD,
    val sortOrder: Int = 0,
    val notes: String? = null
)

data class VehicleChecklist(
    val id: String,
    val vehicleId: String,
    val checklistType: ChecklistType = ChecklistType.ROUTINE,
    val title: String,
    val checkedDate: LocalDate,
    val odometerKm: Double? = null,
    val goodCount: Int = 0,
    val needsCheckCount: Int = 0,
    val needsRepairCount: Int = 0,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val items: List<ChecklistItem> = emptyList()
)

object ChecklistTemplates {
    fun defaultItemsFor(vehicleType: VehicleType): List<String> = when (vehicleType) {
        VehicleType.CAR -> listOf(
            "Kondisi Ban",
            "Tekanan Ban",
            "Kondisi Rem",
            "Lampu Kendaraan",
            "Aki",
            "Oli Mesin",
            "Cairan Pendingin",
            "Wiper & Air Wiper"
        )
        VehicleType.MOTORCYCLE -> listOf(
            "Ban",
            "Rem",
            "Lampu",
            "Oli Mesin",
            "Rantai / V-Belt",
            "Aki",
            "Suspensi"
        )
        VehicleType.BICYCLE -> listOf(
            "Ban & Tekanan",
            "Rem",
            "Rantai",
            "Gear / Shifter",
            "Pedal & Crank",
            "Suspensi (jika tersedia)"
        )
    }
}
