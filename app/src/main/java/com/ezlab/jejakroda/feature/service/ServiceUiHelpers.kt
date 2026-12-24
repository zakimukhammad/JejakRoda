package com.ezlab.jejakroda.feature.service

import com.ezlab.jejakroda.domain.model.ServiceItemType
import com.ezlab.jejakroda.domain.model.ServicePeriodFilter
import com.ezlab.jejakroda.domain.model.ServiceType

fun ServiceType.displayLabel(): String = when (this) {
    ServiceType.PERIODIC_SERVICE -> "Servis Berkala"
    ServiceType.OIL_CHANGE -> "Ganti Oli"
    ServiceType.FILTER_CHANGE -> "Ganti Filter"
    ServiceType.TIRE_CHANGE -> "Ganti Ban"
    ServiceType.BRAKE_REPAIR -> "Perbaikan Rem"
    ServiceType.ENGINE_REPAIR -> "Perbaikan Mesin"
    ServiceType.TRANSMISSION_SERVICE -> "Perawatan Transmisi"
    ServiceType.ELECTRICAL_SERVICE -> "Perawatan Kelistrikan"
    ServiceType.SUSPENSION_SERVICE -> "Perawatan Suspensi"
    ServiceType.CHAIN_SERVICE -> "Perawatan Rantai"
    ServiceType.OTHER -> "Perawatan Lainnya"
}

fun ServiceItemType.displayLabel(): String = when (this) {
    ServiceItemType.COMPONENT_REPLACEMENT -> "Ganti Komponen"
    ServiceItemType.INSPECTION -> "Pemeriksaan"
    ServiceItemType.REPAIR_TASK -> "Pekerjaan Perbaikan"
}

fun ServicePeriodFilter.displayLabel(): String = when (this) {
    ServicePeriodFilter.ALL -> "Semua Waktu"
    ServicePeriodFilter.THIS_MONTH -> "Bulan Ini"
    ServicePeriodFilter.THIS_YEAR -> "Tahun Ini"
}
