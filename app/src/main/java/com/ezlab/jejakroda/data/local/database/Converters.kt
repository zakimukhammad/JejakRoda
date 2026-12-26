package com.ezlab.jejakroda.data.local.database

import androidx.room.TypeConverter
import com.ezlab.jejakroda.domain.model.ChecklistType
import com.ezlab.jejakroda.domain.model.ComponentCategory
import com.ezlab.jejakroda.domain.model.ConditionStatus
import com.ezlab.jejakroda.domain.model.DocumentType
import com.ezlab.jejakroda.domain.model.ExpenseSourceType
import com.ezlab.jejakroda.domain.model.MaintenanceActionType
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.model.NotificationType
import com.ezlab.jejakroda.domain.model.OdometerEntryType
import com.ezlab.jejakroda.domain.model.ServiceItemType
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.model.VehicleType
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromVehicleType(value: VehicleType?): String? = value?.name

    @TypeConverter
    fun toVehicleType(value: String?): VehicleType? = value?.let(VehicleType::valueOf)

    @TypeConverter
    fun fromMaintenanceTrackingMode(value: MaintenanceTrackingMode?): String? = value?.name

    @TypeConverter
    fun toMaintenanceTrackingMode(value: String?): MaintenanceTrackingMode? =
        value?.let(MaintenanceTrackingMode::valueOf)

    @TypeConverter
    fun fromConditionStatus(value: ConditionStatus?): String? = value?.name

    @TypeConverter
    fun toConditionStatus(value: String?): ConditionStatus? = value?.let(ConditionStatus::valueOf)

    @TypeConverter
    fun fromOdometerEntryType(value: OdometerEntryType?): String? = value?.name

    @TypeConverter
    fun toOdometerEntryType(value: String?): OdometerEntryType? =
        value?.let(OdometerEntryType::valueOf)

    @TypeConverter
    fun fromServiceType(value: ServiceType?): String? = value?.name

    @TypeConverter
    fun toServiceType(value: String?): ServiceType? = value?.let(ServiceType::valueOf)

    @TypeConverter
    fun fromMediaOwnerType(value: MediaOwnerType?): String? = value?.name

    @TypeConverter
    fun toMediaOwnerType(value: String?): MediaOwnerType? = value?.let(MediaOwnerType::valueOf)

    @TypeConverter
    fun fromServiceItemType(value: ServiceItemType?): String? = value?.name

    @TypeConverter
    fun toServiceItemType(value: String?): ServiceItemType? = value?.let(ServiceItemType::valueOf)

    @TypeConverter
    fun fromExpenseSourceType(value: ExpenseSourceType?): String? = value?.name

    @TypeConverter
    fun toExpenseSourceType(value: String?): ExpenseSourceType? = value?.let(ExpenseSourceType::valueOf)

    @TypeConverter
    fun fromComponentCategory(value: ComponentCategory?): String? = value?.name

    @TypeConverter
    fun toComponentCategory(value: String?): ComponentCategory? = value?.let(ComponentCategory::valueOf)

    @TypeConverter
    fun fromMaintenanceActionType(value: MaintenanceActionType?): String? = value?.name

    @TypeConverter
    fun toMaintenanceActionType(value: String?): MaintenanceActionType? =
        value?.let(MaintenanceActionType::valueOf)

    @TypeConverter
    fun fromNotificationType(value: NotificationType?): String? = value?.name

    @TypeConverter
    fun toNotificationType(value: String?): NotificationType? =
        value?.let(NotificationType::valueOf)

    @TypeConverter
    fun fromDocumentType(value: DocumentType?): String? = value?.name

    @TypeConverter
    fun toDocumentType(value: String?): DocumentType? =
        value?.let(DocumentType::valueOf)

    @TypeConverter
    fun fromChecklistType(value: ChecklistType?): String? = value?.name

    @TypeConverter
    fun toChecklistType(value: String?): ChecklistType? =
        value?.let(ChecklistType::valueOf)
}
