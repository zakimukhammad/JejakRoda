package com.ezlab.jejakroda.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ezlab.jejakroda.BuildConfig
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaCard
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaEmptyState
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaInlineBanner
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import com.ezlab.jejakroda.domain.model.ThemeMode
import com.ezlab.jejakroda.feature.dashboard.DashboardScreen
import com.ezlab.jejakroda.feature.maintenance.ComponentDetailScreen
import com.ezlab.jejakroda.feature.maintenance.ComponentListScreen
import com.ezlab.jejakroda.feature.maintenance.ScheduleFormScreen
import com.ezlab.jejakroda.feature.odometer.OdometerHistoryScreen
import com.ezlab.jejakroda.feature.odometer.RecordOdometerScreen
import com.ezlab.jejakroda.feature.onboarding.OnboardingScreen
import com.ezlab.jejakroda.feature.onboarding.SplashScreen
import com.ezlab.jejakroda.feature.service.ServiceDetailScreen
import com.ezlab.jejakroda.feature.service.ServiceFormScreen
import com.ezlab.jejakroda.feature.service.ServiceHistoryScreen
import com.ezlab.jejakroda.feature.settings.FoundationSettingsViewModel
import com.ezlab.jejakroda.feature.vehicle.VehicleDetailScreen
import com.ezlab.jejakroda.feature.vehicle.VehicleFormScreen
import com.ezlab.jejakroda.feature.vehicle.VehicleListScreen
import org.koin.androidx.compose.koinViewModel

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
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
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
            modifier = Modifier.padding(innerPadding)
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
                        navController.navigate(RemindersRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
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
                ServiceHistoryScreen(
                    initialVehicleId = null,
                    showBackButton = false,
                    onAddServiceClick = { id -> navController.navigate(AddServiceRoute(id)) },
                    onServiceClick = { id -> navController.navigate(ServiceDetailRoute(id)) }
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

            composable<ComponentDetailRoute> { entry ->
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
                FoundationModulePlaceholder(
                    title = stringResource(R.string.nav_reminders),
                    icon = Icons.Rounded.Notifications,
                    phaseHint = "Phase 5–6 — Rekomendasi Perawatan & Pengingat"
                )
            }

            composable<SettingsRoute> {
                FoundationSettingsScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoundationModulePlaceholder(
    title: String,
    icon: ImageVector,
    phaseHint: String
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(text = title, style = MaterialTheme.typography.headlineMedium) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        JejakRodaEmptyState(
            icon = icon,
            title = phaseHint,
            description = stringResource(R.string.phase_placeholder_subtitle),
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoundationSettingsScreen(
    viewModel: FoundationSettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        Column(
            modifier = Modifier.padding(JejakRodaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(JejakRodaTheme.spacing.md)
        ) {
            JejakRodaCard {
                Text(
                    text = stringResource(R.string.settings_appearance_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeModeOptionChip(
                        label = stringResource(R.string.theme_system),
                        selected = uiState.themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.onThemeModeSelected(ThemeMode.SYSTEM) }
                    )
                    ThemeModeOptionChip(
                        label = stringResource(R.string.theme_light),
                        selected = uiState.themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.onThemeModeSelected(ThemeMode.LIGHT) }
                    )
                    ThemeModeOptionChip(
                        label = stringResource(R.string.theme_dark),
                        selected = uiState.themeMode == ThemeMode.DARK,
                        onClick = { viewModel.onThemeModeSelected(ThemeMode.DARK) }
                    )
                }
            }

            JejakRodaInlineBanner(message = stringResource(R.string.settings_privacy_note))

            JejakRodaCard {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Versi ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = JejakRodaTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ThemeModeOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, style = MaterialTheme.typography.labelMedium) }
    )
}
