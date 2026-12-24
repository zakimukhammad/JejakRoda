package com.ezlab.jejakroda.domain.maintenance

import com.ezlab.jejakroda.domain.model.ComponentCategory
import com.ezlab.jejakroda.domain.model.MaintenanceComponent
import com.ezlab.jejakroda.domain.model.MaintenanceTrackingMode
import com.ezlab.jejakroda.domain.model.VehicleType

/**
 * Katalog template perawatan awal per jenis kendaraan.
 * Angka interval bersifat contoh acuan awal dan wajib disesuaikan dengan buku manual pabrikan.
 */
object MaintenanceTemplates {

    val allSystemTemplates: List<MaintenanceComponent> = listOf(
        // === MOBIL ===
        tpl("tpl-car-engine-oil", "Oli Mesin", ComponentCategory.FLUIDS, VehicleType.CAR, MaintenanceTrackingMode.KM_AND_TIME, 5000.0, 6, null, "Sesuaikan viskositas & interval dengan buku manual pabrikan."),
        tpl("tpl-car-oil-filter", "Filter Oli", ComponentCategory.ENGINE, VehicleType.CAR, MaintenanceTrackingMode.KM_AND_TIME, 10000.0, 12, null, "Disarankan diganti setiap 1–2 kali ganti oli."),
        tpl("tpl-car-air-filter", "Filter Udara", ComponentCategory.ENGINE, VehicleType.CAR, MaintenanceTrackingMode.KM_AND_TIME, 10000.0, 12, null, "Periksa lebih cepat bila sering melintasi jalan berdebu."),
        tpl("tpl-car-cabin-filter", "Filter Kabin / AC", ComponentCategory.BODY_GENERAL, VehicleType.CAR, MaintenanceTrackingMode.KM_AND_TIME, 10000.0, 12, null, "Menjaga kualitas udara kabin dan kinerja AC."),
        tpl("tpl-car-spark-plug", "Busi", ComponentCategory.ENGINE, VehicleType.CAR, MaintenanceTrackingMode.KM_AND_TIME, 20000.0, 24, null, "Interval busi iridium dapat lebih panjang sesuai pabrikan."),
        tpl("tpl-car-trans-oil", "Oli Transmisi", ComponentCategory.DRIVETRAIN, VehicleType.CAR, MaintenanceTrackingMode.KM_AND_TIME, 40000.0, 24, null, "Sesuaikan dengan spesifikasi AT/CVT/MT pabrikan."),
        tpl("tpl-car-brake-fluid", "Minyak Rem", ComponentCategory.FLUIDS, VehicleType.CAR, MaintenanceTrackingMode.TIME_ONLY, null, 24, null, "Penggantian berkala berbasis usia cairan rem."),
        tpl("tpl-car-coolant", "Cairan Pendingin (Coolant)", ComponentCategory.FLUIDS, VehicleType.CAR, MaintenanceTrackingMode.TIME_ONLY, null, 24, null, "Periksa level secara rutin dan kuras sesuai jadwal."),
        tpl("tpl-car-tires", "Ban", ComponentCategory.TIRES, VehicleType.CAR, MaintenanceTrackingMode.CONDITION_BASED, null, 3, null, "Periksa ketebalan alur, tekanan, serta rotasi berkala."),
        tpl("tpl-car-brake-pads", "Kampas Rem", ComponentCategory.BRAKES, VehicleType.CAR, MaintenanceTrackingMode.CONDITION_BASED, null, 6, null, "Periksa ketebalan kampas rem depan dan belakang."),
        tpl("tpl-car-battery", "Aki", ComponentCategory.ELECTRICAL, VehicleType.CAR, MaintenanceTrackingMode.CONDITION_BASED, null, 6, null, "Cek tegangan dan kebersihan terminal aki."),

        // === SEPEDA MOTOR ===
        tpl("tpl-moto-engine-oil", "Oli Mesin", ComponentCategory.FLUIDS, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.KM_AND_TIME, 2500.0, 3, null, "Sesuaikan dengan kapasitas & rekomendasi pabrikan motor."),
        tpl("tpl-moto-gear-oil", "Oli Gardan / Transmisi", ComponentCategory.DRIVETRAIN, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.KM_AND_TIME, 8000.0, 8, null, "Khusus motor matic; sesuaikan untuk tipe kopling manual."),
        tpl("tpl-moto-air-filter", "Filter Udara", ComponentCategory.ENGINE, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.KM_AND_TIME, 10000.0, 12, null, "Periksa dan ganti sesuai kondisi jalan harian."),
        tpl("tpl-moto-spark-plug", "Busi", ComponentCategory.ENGINE, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.KM_AND_TIME, 8000.0, 12, null, "Periksa elektroda busi secara berkala."),
        tpl("tpl-moto-chain-belt", "Rantai / V-Belt", ComponentCategory.DRIVETRAIN, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.CONDITION_BASED, null, 3, null, "Cek kekencangan & pelumasan rantai atau keausan V-Belt."),
        tpl("tpl-moto-brake-pads", "Kampas Rem", ComponentCategory.BRAKES, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.CONDITION_BASED, null, 3, null, "Periksa ketebalan kampas depan dan belakang."),
        tpl("tpl-moto-tires", "Ban", ComponentCategory.TIRES, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.CONDITION_BASED, null, 3, null, "Cek tekanan ban dan tanda keausan TWI."),
        tpl("tpl-moto-brake-fluid", "Minyak Rem", ComponentCategory.FLUIDS, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.TIME_ONLY, null, 24, null, "Ganti berkala sesuai rekomendasi pabrikan."),
        tpl("tpl-moto-coolant", "Cairan Pendingin", ComponentCategory.FLUIDS, VehicleType.MOTORCYCLE, MaintenanceTrackingMode.TIME_ONLY, null, 24, null, "Khusus motor berpendingin cairan."),

        // === SEPEDA ===
        tpl("tpl-bike-chain-lube", "Pelumasan & Pembersihan Rantai", ComponentCategory.DRIVETRAIN, VehicleType.BICYCLE, MaintenanceTrackingMode.KM_AND_TIME, 300.0, 1, null, "Bersihkan dan lumasi ulang lebih cepat setelah hujan."),
        tpl("tpl-bike-chain-wear", "Cek Keausan Rantai", ComponentCategory.DRIVETRAIN, VehicleType.BICYCLE, MaintenanceTrackingMode.KM_AND_TIME, 2000.0, 6, null, "Gunakan chain checker agar cassette tetap awet."),
        tpl("tpl-bike-brake-pads", "Kampas Rem Sepeda", ComponentCategory.BRAKES, VehicleType.BICYCLE, MaintenanceTrackingMode.CONDITION_BASED, null, 3, null, "Periksa keausan pad rem cakram / rim brake."),
        tpl("tpl-bike-tires", "Tekanan & Kondisi Ban", ComponentCategory.TIRES, VehicleType.BICYCLE, MaintenanceTrackingMode.CONDITION_BASED, null, null, 14, "Periksa tekanan PSI dan retakan permukaan ban."),
        tpl("tpl-bike-gear", "Setel Gear & Kabel Shifter", ComponentCategory.DRIVETRAIN, VehicleType.BICYCLE, MaintenanceTrackingMode.CONDITION_BASED, null, 6, null, "Pastikan perpindahan gigi presisi dan kabel lancar."),
        tpl("tpl-bike-hub-bb", "Servis Hub & Bottom Bracket", ComponentCategory.DRIVETRAIN, VehicleType.BICYCLE, MaintenanceTrackingMode.KM_AND_TIME, 5000.0, 12, null, "Bersihkan & beri gemuk ulang bearing hub dan BB.")
    )

    fun forVehicleType(type: VehicleType): List<MaintenanceComponent> =
        allSystemTemplates.filter { it.applicableVehicleType == type }

    private fun tpl(
        id: String,
        name: String,
        category: ComponentCategory,
        type: VehicleType,
        mode: MaintenanceTrackingMode,
        km: Double?,
        months: Int?,
        days: Int?,
        desc: String
    ) = MaintenanceComponent(
        id = id,
        name = name,
        category = category,
        applicableVehicleType = type,
        defaultTrackingMode = mode,
        defaultIntervalKm = km,
        defaultIntervalMonths = months,
        defaultIntervalDays = days,
        description = desc,
        isSystemTemplate = true,
        isActive = true
    )
}
