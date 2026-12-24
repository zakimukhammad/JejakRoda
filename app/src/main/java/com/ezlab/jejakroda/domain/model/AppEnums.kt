package com.ezlab.jejakroda.domain.model

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class DistanceUnit(val symbol: String, val kmConversionFactor: Double) {
    KM("km", 1.0),
    MI("mi", 0.621371)
}

enum class CurrencyCode(val symbol: String, val displayName: String) {
    IDR("Rp", "Rupiah Indonesia (IDR)"),
    USD("$", "Dolar AS (USD)"),
    MYR("RM", "Ringgit Malaysia (MYR)"),
    SGD("S$", "Dolar Singapura (SGD)")
}

enum class VehicleType {
    CAR,
    MOTORCYCLE,
    BICYCLE
}

enum class MaintenanceTrackingMode {
    KM_ONLY,
    TIME_ONLY,
    KM_AND_TIME,
    CONDITION_BASED
}

enum class MaintenanceStatus(val severityRank: Int) {
    NORMAL(0),
    APPROACHING(1),
    DUE(2),
    OVERDUE(3)
}

enum class TriggerSource {
    NONE,
    KM,
    TIME,
    BOTH,
    CONDITION
}

enum class ConditionStatus {
    GOOD,
    NEEDS_CHECK,
    NEEDS_REPAIR
}

enum class OdometerEntryType {
    INITIAL,
    REGULAR,
    CORRECTION,
    RESET_OR_REPLACEMENT,
    SERVICE_SYNC,
    FUEL_SYNC
}

enum class ServiceType {
    PERIODIC_SERVICE,
    OIL_CHANGE,
    FILTER_CHANGE,
    TIRE_CHANGE,
    BRAKE_REPAIR,
    ENGINE_REPAIR,
    TRANSMISSION_SERVICE,
    ELECTRICAL_SERVICE,
    SUSPENSION_SERVICE,
    CHAIN_SERVICE,
    OTHER
}
