package com.ezlab.jejakroda.core.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.feature.backup.BackupRestoreScreen
import com.ezlab.jejakroda.feature.checklist.ChecklistScreen
import com.ezlab.jejakroda.feature.dashboard.DashboardScreen
import com.ezlab.jejakroda.feature.document.DocumentScreen
import com.ezlab.jejakroda.feature.expense.ExpenseScreen
import com.ezlab.jejakroda.feature.fuel.FuelLogScreen
import com.ezlab.jejakroda.feature.maintenance.ComponentDetailScreen
import com.ezlab.jejakroda.feature.maintenance.ComponentListScreen
import com.ezlab.jejakroda.feature.maintenance.ScheduleFormScreen
import com.ezlab.jejakroda.feature.odometer.OdometerHistoryScreen
import com.ezlab.jejakroda.feature.odometer.RecordOdometerScreen
import com.ezlab.jejakroda.feature.onboarding.OnboardingScreen
import com.ezlab.jejakroda.feature.onboarding.SplashScreen
import com.ezlab.jejakroda.feature.reminder.ReminderHubScreen
import com.ezlab.jejakroda.feature.report.ReportScreen
import com.ezlab.jejakroda.feature.service.HistoryTabScreen
import com.ezlab.jejakroda.feature.service.ServiceDetailScreen
import com.ezlab.jejakroda.feature.service.ServiceFormScreen
import com.ezlab.jejakroda.feature.service.ServiceHistoryScreen
import com.ezlab.jejakroda.feature.settings.SettingsScreen
import com.ezlab.jejakroda.feature.vehicle.VehicleDetailScreen
import com.ezlab.jejakroda.feature.vehicle.VehicleFormScreen
import com.ezlab.jejakroda.feature.vehicle.VehicleListScreen

@Composable
fun JejakRodaNavHost(
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = BottomNavTab.entries.any { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    BottomNavTab.entries.forEach { tab ->
                        val selected = currentDestination?.hasRoute(tab.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigateToBottomTab(tab.route)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = JejakRodaTheme.colors.onBrandAccentSubtle,
                                selectedTextColor = JejakRodaTheme.colors.textPrimary,
                                indicatorColor = JejakRodaTheme.colors.brandAccentSubtle,
                                unselectedIconColor = JejakRodaTheme.colors.textSecondary,
                                unselectedTextColor = JejakRodaTheme.colors.textSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SplashRoute,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable<SplashRoute> {
                SplashScreen(
                    onNavigateToOnboarding = {
                        navController.navigate(OnboardingRoute) {
                            popUpTo<SplashRoute> { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        navController.navigate(DashboardRoute) {
                            popUpTo<SplashRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<OnboardingRoute> {
                OnboardingScreen(
                    onNavigateToDashboard = {
                        navController.navigate(DashboardRoute) {
                            popUpTo<OnboardingRoute> { inclusive = true }
                        }
                    },
                    onNavigateToRestoreBackup = {
                        navController.navigate(BackupRestoreRoute)
                    }
                )
            }

            composable<DashboardRoute> {
                DashboardScreen(
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) },
                    onRecordOdometerClick = { id -> navController.navigate(RecordOdometerRoute(id)) },
                    onRecordServiceClick = { id -> navController.navigate(AddServiceRoute(id)) },
                    onServiceClick = { id -> navController.navigate(ServiceDetailRoute(id)) },
                    onScheduleClick = { id -> navController.navigate(ComponentDetailRoute(id)) },
                    onVehicleClick = { id -> navController.navigate(VehicleDetailRoute(id)) },
                    onViewRemindersClick = {
                        navController.navigateToBottomTab(RemindersRoute)
                    }
                )
            }

            composable<VehiclesRoute> {
                VehicleListScreen(
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) },
                    onVehicleClick = { id -> navController.navigate(VehicleDetailRoute(id)) },
                    onEditVehicleClick = { id -> navController.navigate(EditVehicleRoute(id)) }
                )
            }

            composable<AddVehicleRoute> {
                VehicleFormScreen(
                    vehicleId = null,
                    onBackClick = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.navigate(VehicleDetailRoute(savedId)) {
                            popUpTo<AddVehicleRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<EditVehicleRoute> { entry ->
                val route = entry.toRoute<EditVehicleRoute>()
                VehicleFormScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable<VehicleDetailRoute> { entry ->
                val route = entry.toRoute<VehicleDetailRoute>()
                VehicleDetailScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { id -> navController.navigate(EditVehicleRoute(id)) },
                    onRecordOdometerClick = { id -> navController.navigate(RecordOdometerRoute(id)) },
                    onOdometerHistoryClick = { id -> navController.navigate(OdometerHistoryRoute(id)) },
                    onComponentsClick = { id -> navController.navigate(ComponentListRoute(id)) },
                    onVehicleServicesClick = { id -> navController.navigate(VehicleServicesRoute(id)) },
                    onVehicleExpensesClick = { id -> navController.navigate(ExpensesRoute(vehicleId = id)) },
                    onVehicleDocumentsClick = { id -> navController.navigate(DocumentsRoute(vehicleId = id)) },
                    onVehicleChecklistClick = { id -> navController.navigate(ChecklistRoute(id)) },
                    onVehicleFuelClick = { id -> navController.navigate(FuelLogRoute(id)) },
                    onServiceDetailClick = { id -> navController.navigate(ServiceDetailRoute(id)) }
                )
            }

            composable<RecordOdometerRoute> { entry ->
                val route = entry.toRoute<RecordOdometerRoute>()
                RecordOdometerScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) },
                    onOpenHistory = { id ->
                        navController.navigate(OdometerHistoryRoute(id)) {
                            popUpTo<RecordOdometerRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<OdometerHistoryRoute> { entry ->
                val route = entry.toRoute<OdometerHistoryRoute>()
                OdometerHistoryScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onRecordOdometerClick = { id -> navController.navigate(RecordOdometerRoute(id)) }
                )
            }

            composable<HistoryRoute> {
                HistoryTabScreen(
                    onAddServiceClick = { id -> navController.navigate(AddServiceRoute(id)) },
                    onServiceClick = { id -> navController.navigate(ServiceDetailRoute(id)) },
                    onOpenFuelLog = { vid -> navController.navigate(FuelLogRoute(vid)) },
                    onOpenReportClick = { navController.navigate(ReportRoute(null)) },
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) }
                )
            }

            composable<VehicleServicesRoute> { entry ->
                val route = entry.toRoute<VehicleServicesRoute>()
                ServiceHistoryScreen(
                    initialVehicleId = route.vehicleId,
                    showBackButton = true,
                    onBackClick = { navController.popBackStack() },
                    onAddServiceClick = { id -> navController.navigate(AddServiceRoute(id ?: route.vehicleId)) },
                    onServiceClick = { id -> navController.navigate(ServiceDetailRoute(id)) }
                )
            }

            composable<AddServiceRoute> { entry ->
                val route = entry.toRoute<AddServiceRoute>()
                ServiceFormScreen(
                    editRecordId = null,
                    initialVehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) },
                    onSaved = { savedId ->
                        navController.navigate(ServiceDetailRoute(savedId)) {
                            popUpTo<AddServiceRoute> { inclusive = true }
                        }
                    }
                )
            }

            composable<EditServiceRoute> { entry ->
                val route = entry.toRoute<EditServiceRoute>()
                ServiceFormScreen(
                    editRecordId = route.serviceRecordId,
                    initialVehicleId = null,
                    onBackClick = { navController.popBackStack() },
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable<ServiceDetailRoute> { entry ->
                val route = entry.toRoute<ServiceDetailRoute>()
                ServiceDetailScreen(
                    serviceRecordId = route.serviceRecordId,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { id -> navController.navigate(EditServiceRoute(id)) }
                )
            }

            composable<ComponentListRoute> { entry ->
                val route = entry.toRoute<ComponentListRoute>()
                ComponentListScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onAddScheduleClick = { vid -> navController.navigate(ScheduleFormRoute(vid, null)) },
                    onScheduleClick = { sid -> navController.navigate(ComponentDetailRoute(sid)) }
                )
            }

            composable<ComponentDetailRoute>(
                deepLinks = listOf(
                    navDeepLink<ComponentDetailRoute>(basePath = "jejakroda://schedule")
                )
            ) { entry ->
                val route = entry.toRoute<ComponentDetailRoute>()
                ComponentDetailScreen(
                    scheduleId = route.scheduleId,
                    onBackClick = { navController.popBackStack() },
                    onEditScheduleClick = { vid, sid -> navController.navigate(ScheduleFormRoute(vid, sid)) },
                    onRecordServiceClick = { vid -> navController.navigate(AddServiceRoute(vid)) }
                )
            }

            composable<ScheduleFormRoute> { entry ->
                val route = entry.toRoute<ScheduleFormRoute>()
                ScheduleFormScreen(
                    vehicleId = route.vehicleId,
                    scheduleId = route.scheduleId,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable<RemindersRoute> {
                ReminderHubScreen(
                    onScheduleClick = { sid -> navController.navigate(ComponentDetailRoute(sid)) },
                    onDocumentClick = { vid -> navController.navigate(DocumentsRoute(vehicleId = vid)) }
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    onOpenBackupRestore = { navController.navigate(BackupRestoreRoute) },
                    onOpenExpenseCategories = {
                        navController.navigate(ExpensesRoute(vehicleId = null, openCategories = true))
                    },
                    onOpenDocuments = { navController.navigate(DocumentsRoute(vehicleId = null)) },
                    onOpenReport = { navController.navigate(ReportRoute(vehicleId = null)) }
                )
            }

            composable<ExpensesRoute> { entry ->
                val route = entry.toRoute<ExpensesRoute>()
                ExpenseScreen(
                    initialVehicleId = route.vehicleId,
                    openCategoryManagerInitially = route.openCategories,
                    showTopBar = true,
                    onBackClick = { navController.popBackStack() },
                    onOpenServiceDetail = { sid -> navController.navigate(ServiceDetailRoute(sid)) },
                    onOpenFuelLog = { vid -> navController.navigate(FuelLogRoute(vid)) },
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) }
                )
            }

            composable<DocumentsRoute>(
                deepLinks = listOf(
                    navDeepLink<DocumentsRoute>(basePath = "jejakroda://documents")
                )
            ) { entry ->
                val route = entry.toRoute<DocumentsRoute>()
                DocumentScreen(
                    initialVehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onAddVehicleClick = { navController.navigate(AddVehicleRoute) }
                )
            }

            composable<ChecklistRoute> { entry ->
                val route = entry.toRoute<ChecklistRoute>()
                ChecklistScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() },
                    onRecordServiceClick = { vid -> navController.navigate(AddServiceRoute(vid)) }
                )
            }

            composable<FuelLogRoute> { entry ->
                val route = entry.toRoute<FuelLogRoute>()
                FuelLogScreen(
                    vehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable<ReportRoute> { entry ->
                val route = entry.toRoute<ReportRoute>()
                ReportScreen(
                    initialVehicleId = route.vehicleId,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable<BackupRestoreRoute> {
                BackupRestoreScreen(
                    onBackClick = { navController.popBackStack() },
                    onRestoreCompletedNavigateDashboard = {
                        navController.navigate(DashboardRoute) {
                            popUpTo(navController.graph.id) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}

private fun NavHostController.navigateToBottomTab(route: Any) {
    navigate(route) {
        popUpTo<DashboardRoute> {
            saveState = true
            inclusive = false
        }
        launchSingleTop = true
        restoreState = true
    }
}
