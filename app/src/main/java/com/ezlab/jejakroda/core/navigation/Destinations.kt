package com.ezlab.jejakroda.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.ezlab.jejakroda.R
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object OnboardingRoute

@Serializable
data object DashboardRoute

@Serializable
data object VehiclesRoute

@Serializable
data object AddVehicleRoute

@Serializable
data class EditVehicleRoute(val vehicleId: String)

@Serializable
data class VehicleDetailRoute(val vehicleId: String)

@Serializable
data class RecordOdometerRoute(val vehicleId: String? = null)

@Serializable
data class OdometerHistoryRoute(val vehicleId: String)

@Serializable
data object HistoryRoute

@Serializable
data class VehicleServicesRoute(val vehicleId: String)

@Serializable
data class AddServiceRoute(val vehicleId: String? = null)

@Serializable
data class EditServiceRoute(val serviceRecordId: String)

@Serializable
data class ServiceDetailRoute(val serviceRecordId: String)

@Serializable
data class ComponentListRoute(val vehicleId: String)

@Serializable
data class ComponentDetailRoute(val scheduleId: String)

@Serializable
data class ScheduleFormRoute(val vehicleId: String, val scheduleId: String? = null)

@Serializable
data object RemindersRoute

@Serializable
data object SettingsRoute

@Serializable
data object BackupRestoreRoute

@Serializable
data class ExpensesRoute(
    val vehicleId: String? = null,
    val openCategories: Boolean = false
)

@Serializable
data class DocumentsRoute(
    val vehicleId: String? = null
)

@Serializable
data class ChecklistRoute(val vehicleId: String)

@Serializable
data class FuelLogRoute(val vehicleId: String)

@Serializable
data class ReportRoute(val vehicleId: String? = null)

enum class BottomNavTab(
    val route: Any,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    DASHBOARD(DashboardRoute, R.string.nav_dashboard, Icons.Rounded.Home),
    VEHICLES(VehiclesRoute, R.string.nav_vehicles, Icons.Rounded.DirectionsCar),
    HISTORY(HistoryRoute, R.string.nav_history, Icons.Rounded.History),
    REMINDERS(RemindersRoute, R.string.nav_reminders, Icons.Rounded.Notifications),
    SETTINGS(SettingsRoute, R.string.nav_settings, Icons.Rounded.Settings)
}
