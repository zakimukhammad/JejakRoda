package com.ezlab.jejakroda.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DefaultDispatcherProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.core.common.SystemDateTimeProvider
import com.ezlab.jejakroda.core.common.TimberAppLogger
import com.ezlab.jejakroda.core.media.InternalMediaStorage
import com.ezlab.jejakroda.core.notification.AndroidNotificationDispatcher
import com.ezlab.jejakroda.core.notification.MaintenanceCheckWorker
import com.ezlab.jejakroda.data.backup.BackupRepositoryImpl
import com.ezlab.jejakroda.data.backup.BackupSchemaUpcasterV1ToV2
import com.ezlab.jejakroda.data.backup.BackupValidator
import com.ezlab.jejakroda.data.report.PdfReportGenerator
import com.ezlab.jejakroda.data.repository.ReportRepositoryImpl
import com.ezlab.jejakroda.domain.report.CsvReportGenerator
import com.ezlab.jejakroda.domain.repository.ReportRepository
import com.ezlab.jejakroda.domain.usecase.report.ExportReportUseCase
import com.ezlab.jejakroda.domain.usecase.report.GenerateReportDataUseCase
import com.ezlab.jejakroda.feature.report.ReportViewModel
import com.ezlab.jejakroda.data.datastore.PreferencesDataStoreManager
import com.ezlab.jejakroda.data.datastore.jejakRodaDataStore
import com.ezlab.jejakroda.data.local.database.JejakRodaDatabase
import com.ezlab.jejakroda.data.local.database.RoomTransactionRunner
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.repository.ChecklistRepositoryImpl
import com.ezlab.jejakroda.data.repository.DocumentRepositoryImpl
import com.ezlab.jejakroda.data.repository.ExpenseRepositoryImpl
import com.ezlab.jejakroda.data.repository.FuelLogRepositoryImpl
import com.ezlab.jejakroda.data.repository.MaintenanceRepositoryImpl
import com.ezlab.jejakroda.data.repository.NotificationRepositoryImpl
import com.ezlab.jejakroda.data.repository.OdometerRepositoryImpl
import com.ezlab.jejakroda.data.repository.PreferencesRepositoryImpl
import com.ezlab.jejakroda.data.repository.ServiceRepositoryImpl
import com.ezlab.jejakroda.data.repository.VehicleRepositoryImpl
import com.ezlab.jejakroda.domain.maintenance.DocumentExpiryEvaluator
import com.ezlab.jejakroda.domain.maintenance.FuelEfficiencyCalculator
import com.ezlab.jejakroda.domain.maintenance.MaintenanceCalculationEngine
import com.ezlab.jejakroda.domain.maintenance.NotificationDeduplicator
import com.ezlab.jejakroda.domain.maintenance.OdometerMetricsCalculator
import com.ezlab.jejakroda.domain.maintenance.ServicePredictionEngine
import com.ezlab.jejakroda.domain.repository.BackupRepository
import com.ezlab.jejakroda.domain.repository.ChecklistRepository
import com.ezlab.jejakroda.domain.repository.DocumentRepository
import com.ezlab.jejakroda.domain.repository.ExpenseRepository
import com.ezlab.jejakroda.domain.repository.FuelLogRepository
import com.ezlab.jejakroda.domain.repository.MaintenanceRepository
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import com.ezlab.jejakroda.domain.repository.NotificationDispatcher
import com.ezlab.jejakroda.domain.repository.NotificationRepository
import com.ezlab.jejakroda.domain.repository.OdometerRepository
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.repository.ServiceRepository
import com.ezlab.jejakroda.domain.repository.VehicleRepository
import com.ezlab.jejakroda.domain.usecase.backup.ExportBackupUseCase
import com.ezlab.jejakroda.domain.usecase.backup.GetLocalBackupSummaryUseCase
import com.ezlab.jejakroda.domain.usecase.backup.InspectBackupUseCase
import com.ezlab.jejakroda.domain.usecase.backup.RestoreBackupUseCase
import com.ezlab.jejakroda.domain.usecase.checklist.DeleteChecklistUseCase
import com.ezlab.jejakroda.domain.usecase.checklist.ObserveChecklistsUseCase
import com.ezlab.jejakroda.domain.usecase.checklist.SaveChecklistSessionUseCase
import com.ezlab.jejakroda.domain.usecase.document.DeleteDocumentUseCase
import com.ezlab.jejakroda.domain.usecase.document.ObserveEvaluatedDocumentsUseCase
import com.ezlab.jejakroda.domain.usecase.document.RenewDocumentUseCase
import com.ezlab.jejakroda.domain.usecase.document.SaveDocumentUseCase
import com.ezlab.jejakroda.domain.usecase.expense.ArchiveOrDeleteExpenseCategoryUseCase
import com.ezlab.jejakroda.domain.usecase.expense.DeleteExpenseUseCase
import com.ezlab.jejakroda.domain.usecase.expense.ObserveExpenseCategoriesUseCase
import com.ezlab.jejakroda.domain.usecase.expense.ObserveExpenseSummaryUseCase
import com.ezlab.jejakroda.domain.usecase.expense.SaveExpenseCategoryUseCase
import com.ezlab.jejakroda.domain.usecase.expense.SaveExpenseUseCase
import com.ezlab.jejakroda.domain.usecase.fuel.DeleteFuelLogUseCase
import com.ezlab.jejakroda.domain.usecase.fuel.ObserveFuelLogsUseCase
import com.ezlab.jejakroda.domain.usecase.fuel.SaveFuelLogUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ApplyVehicleTemplatesUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.DeleteMaintenanceScheduleUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.MarkComponentReplacedUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveEvaluatedMaintenanceUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveMaintenanceComponentsUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ObserveScheduleDetailUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.SaveMaintenanceScheduleUseCase
import com.ezlab.jejakroda.domain.usecase.maintenance.ToggleScheduleReminderUseCase
import com.ezlab.jejakroda.domain.usecase.notification.EvaluateAndDispatchRemindersUseCase
import com.ezlab.jejakroda.domain.usecase.notification.ObserveNotificationSettingsUseCase
import com.ezlab.jejakroda.domain.usecase.notification.SnoozeReminderUseCase
import com.ezlab.jejakroda.domain.usecase.notification.UpdateNotificationSettingsUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.CorrectOdometerUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.DeleteOdometerLogUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.ObserveOdometerHistoryUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.RecordOdometerUseCase
import com.ezlab.jejakroda.domain.usecase.odometer.ResetOdometerUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.CompleteOnboardingUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.UpdateThemeModeUseCase
import com.ezlab.jejakroda.domain.usecase.service.DeleteServiceRecordUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveMonthlyExpenseUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveServiceDetailUseCase
import com.ezlab.jejakroda.domain.usecase.service.ObserveServiceHistoryUseCase
import com.ezlab.jejakroda.domain.usecase.service.SaveServiceRecordUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.AddVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ArchiveVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.DeleteVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehicleDetailUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.ObserveVehiclesUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.SetPrimaryVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.UpdateVehicleUseCase
import com.ezlab.jejakroda.domain.usecase.vehicle.VehicleValidator
import com.ezlab.jejakroda.feature.backup.BackupRestoreViewModel
import com.ezlab.jejakroda.feature.checklist.ChecklistViewModel
import com.ezlab.jejakroda.feature.dashboard.DashboardViewModel
import com.ezlab.jejakroda.feature.document.DocumentViewModel
import com.ezlab.jejakroda.feature.expense.ExpenseViewModel
import com.ezlab.jejakroda.feature.fuel.FuelLogViewModel
import com.ezlab.jejakroda.feature.maintenance.ComponentDetailViewModel
import com.ezlab.jejakroda.feature.maintenance.ComponentListViewModel
import com.ezlab.jejakroda.feature.maintenance.ScheduleFormViewModel
import com.ezlab.jejakroda.feature.odometer.OdometerHistoryViewModel
import com.ezlab.jejakroda.feature.odometer.RecordOdometerViewModel
import com.ezlab.jejakroda.feature.onboarding.OnboardingViewModel
import com.ezlab.jejakroda.feature.onboarding.SplashViewModel
import com.ezlab.jejakroda.feature.reminder.ReminderHubViewModel
import com.ezlab.jejakroda.feature.service.ServiceDetailViewModel
import com.ezlab.jejakroda.feature.service.ServiceFormViewModel
import com.ezlab.jejakroda.feature.service.ServiceHistoryViewModel
import com.ezlab.jejakroda.feature.settings.FoundationSettingsViewModel
import com.ezlab.jejakroda.feature.settings.SettingsViewModel
import com.ezlab.jejakroda.feature.vehicle.VehicleDetailViewModel
import com.ezlab.jejakroda.feature.vehicle.VehicleFormViewModel
import com.ezlab.jejakroda.feature.vehicle.VehicleListViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val coreModule = module {
    single<DispatcherProvider> { DefaultDispatcherProvider() }
    single<DateTimeProvider> { SystemDateTimeProvider() }
    single<AppLogger> { TimberAppLogger() }
    single { InternalMediaStorage(androidContext(), get(), get(), get()) } bind MediaStorageRepository::class
    single<NotificationDispatcher> { AndroidNotificationDispatcher(androidContext(), get()) }
}

val databaseModule = module {
    single { JejakRodaDatabase.create(androidContext()) }
    single { get<JejakRodaDatabase>().expenseCategoryDao() }
    single { get<JejakRodaDatabase>().vehicleDao() }
    single { get<JejakRodaDatabase>().odometerDao() }
    single { get<JejakRodaDatabase>().mediaAttachmentDao() }
    single { get<JejakRodaDatabase>().serviceDao() }
    single { get<JejakRodaDatabase>().expenseDao() }
    single { get<JejakRodaDatabase>().maintenanceComponentDao() }
    single { get<JejakRodaDatabase>().maintenanceScheduleDao() }
    single { get<JejakRodaDatabase>().maintenanceLogDao() }
    single { get<JejakRodaDatabase>().notificationSettingDao() }
    single { get<JejakRodaDatabase>().notificationDispatchLogDao() }
    single { get<JejakRodaDatabase>().documentDao() }
    single { get<JejakRodaDatabase>().checklistDao() }
    single { get<JejakRodaDatabase>().fuelLogDao() }
    single { get<JejakRodaDatabase>().backupDao() }
    singleOf(::RoomTransactionRunner) bind TransactionRunner::class
    single<DataStore<Preferences>> { androidContext().jejakRodaDataStore }
    singleOf(::PreferencesDataStoreManager)
}

val repositoryModule = module {
    singleOf(::PreferencesRepositoryImpl) bind PreferencesRepository::class
    singleOf(::VehicleRepositoryImpl) bind VehicleRepository::class
    singleOf(::OdometerRepositoryImpl) bind OdometerRepository::class
    singleOf(::ServiceRepositoryImpl) bind ServiceRepository::class
    singleOf(::MaintenanceRepositoryImpl) bind MaintenanceRepository::class
    singleOf(::NotificationRepositoryImpl) bind NotificationRepository::class
    singleOf(::ExpenseRepositoryImpl) bind ExpenseRepository::class
    singleOf(::DocumentRepositoryImpl) bind DocumentRepository::class
    singleOf(::ChecklistRepositoryImpl) bind ChecklistRepository::class
    singleOf(::FuelLogRepositoryImpl) bind FuelLogRepository::class
    factoryOf(::BackupValidator)
    factoryOf(::BackupSchemaUpcasterV1ToV2)
    single<BackupRepository> {
        BackupRepositoryImpl(androidContext(), get(), get(), get(), get(), get(), get(), get(), get())
    }
    factoryOf(::CsvReportGenerator)
    factoryOf(::PdfReportGenerator)
    single<ReportRepository> {
        ReportRepositoryImpl(androidContext(), get(), get(), get(), get())
    }
}

val useCaseModule = module {
    factoryOf(::ObserveAppPreferencesUseCase)
    factoryOf(::CompleteOnboardingUseCase)
    factoryOf(::UpdateThemeModeUseCase)

    factoryOf(::VehicleValidator)
    factoryOf(::ObserveVehiclesUseCase)
    factoryOf(::ObserveVehicleDetailUseCase)
    factoryOf(::AddVehicleUseCase)
    factoryOf(::UpdateVehicleUseCase)
    factoryOf(::SetPrimaryVehicleUseCase)
    factoryOf(::ArchiveVehicleUseCase)
    factoryOf(::DeleteVehicleUseCase)

    factoryOf(::OdometerMetricsCalculator)
    factoryOf(::ObserveOdometerHistoryUseCase)
    factoryOf(::RecordOdometerUseCase)
    factoryOf(::CorrectOdometerUseCase)
    factoryOf(::ResetOdometerUseCase)
    factoryOf(::DeleteOdometerLogUseCase)

    factoryOf(::ObserveServiceHistoryUseCase)
    factoryOf(::ObserveServiceDetailUseCase)
    factoryOf(::ObserveMonthlyExpenseUseCase)
    factoryOf(::SaveServiceRecordUseCase)
    factoryOf(::DeleteServiceRecordUseCase)

    factoryOf(::MaintenanceCalculationEngine)
    factoryOf(::ObserveEvaluatedMaintenanceUseCase)
    factoryOf(::ObserveScheduleDetailUseCase)
    factoryOf(::ObserveMaintenanceComponentsUseCase)
    factoryOf(::ApplyVehicleTemplatesUseCase)
    factoryOf(::SaveMaintenanceScheduleUseCase)
    factoryOf(::MarkComponentReplacedUseCase)
    factoryOf(::DeleteMaintenanceScheduleUseCase)
    factoryOf(::ToggleScheduleReminderUseCase)

    factoryOf(::NotificationDeduplicator)
    factoryOf(::DocumentExpiryEvaluator)
    factoryOf(::ObserveNotificationSettingsUseCase)
    factoryOf(::UpdateNotificationSettingsUseCase)
    factoryOf(::SnoozeReminderUseCase)
    factoryOf(::EvaluateAndDispatchRemindersUseCase)

    factoryOf(::ObserveExpenseCategoriesUseCase)
    factoryOf(::ObserveExpenseSummaryUseCase)
    factoryOf(::SaveExpenseUseCase)
    factoryOf(::DeleteExpenseUseCase)
    factoryOf(::SaveExpenseCategoryUseCase)
    factoryOf(::ArchiveOrDeleteExpenseCategoryUseCase)

    factoryOf(::ObserveEvaluatedDocumentsUseCase)
    factoryOf(::SaveDocumentUseCase)
    factoryOf(::RenewDocumentUseCase)
    factoryOf(::DeleteDocumentUseCase)

    factoryOf(::FuelEfficiencyCalculator)
    factoryOf(::ServicePredictionEngine)
    factoryOf(::ObserveChecklistsUseCase)
    factoryOf(::SaveChecklistSessionUseCase)
    factoryOf(::DeleteChecklistUseCase)
    factoryOf(::ObserveFuelLogsUseCase)
    factoryOf(::SaveFuelLogUseCase)
    factoryOf(::DeleteFuelLogUseCase)

    factoryOf(::GenerateReportDataUseCase)
    factoryOf(::ExportReportUseCase)

    factoryOf(::GetLocalBackupSummaryUseCase)
    factoryOf(::ExportBackupUseCase)
    factoryOf(::InspectBackupUseCase)
    factoryOf(::RestoreBackupUseCase)
}

val viewModelModule = module {
    viewModelOf(::SplashViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::FoundationSettingsViewModel)
    viewModelOf(::DashboardViewModel)
    viewModelOf(::VehicleListViewModel)
    viewModelOf(::ReminderHubViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::BackupRestoreViewModel)
    viewModel { (vehicleId: String?) ->
        VehicleFormViewModel(
            vehicleId = vehicleId,
            vehicleRepository = get(),
            addVehicleUseCase = get(),
            updateVehicleUseCase = get(),
            validator = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (vehicleId: String) ->
        VehicleDetailViewModel(
            vehicleId = vehicleId,
            observeVehicleDetailUseCase = get(),
            observeEvaluatedMaintenanceUseCase = get(),
            observeServiceHistoryUseCase = get(),
            observeAppPreferencesUseCase = get(),
            setPrimaryVehicleUseCase = get(),
            archiveVehicleUseCase = get(),
            deleteVehicleUseCase = get()
        )
    }
    viewModel { (initialVehicleId: String?) ->
        RecordOdometerViewModel(
            initialVehicleId = initialVehicleId,
            observeVehiclesUseCase = get(),
            observeAppPreferencesUseCase = get(),
            recordOdometerUseCase = get(),
            resetOdometerUseCase = get(),
            evaluateAndDispatchRemindersUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (vehicleId: String) ->
        OdometerHistoryViewModel(
            vehicleId = vehicleId,
            observeVehicleDetailUseCase = get(),
            observeOdometerHistoryUseCase = get(),
            observeAppPreferencesUseCase = get(),
            correctOdometerUseCase = get(),
            deleteOdometerLogUseCase = get()
        )
    }
    viewModel { (initialVehicleId: String?) ->
        ServiceHistoryViewModel(
            initialVehicleId = initialVehicleId,
            observeVehiclesUseCase = get(),
            observeServiceHistoryUseCase = get(),
            observeAppPreferencesUseCase = get()
        )
    }
    viewModel { (editRecordId: String?, initialVehicleId: String?) ->
        ServiceFormViewModel(
            editRecordId = editRecordId,
            initialVehicleId = initialVehicleId,
            observeVehiclesUseCase = get(),
            serviceRepository = get(),
            saveServiceRecordUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (serviceRecordId: String) ->
        ServiceDetailViewModel(
            serviceRecordId = serviceRecordId,
            observeServiceDetailUseCase = get(),
            observeVehiclesUseCase = get(),
            observeAppPreferencesUseCase = get(),
            deleteServiceRecordUseCase = get()
        )
    }
    viewModel { (vehicleId: String) ->
        ComponentListViewModel(
            vehicleId = vehicleId,
            observeVehicleDetailUseCase = get(),
            observeEvaluatedMaintenanceUseCase = get(),
            observeAppPreferencesUseCase = get(),
            applyVehicleTemplatesUseCase = get()
        )
    }
    viewModel { (scheduleId: String) ->
        ComponentDetailViewModel(
            scheduleId = scheduleId,
            observeScheduleDetailUseCase = get(),
            odometerRepository = get(),
            servicePredictionEngine = get(),
            observeAppPreferencesUseCase = get(),
            markComponentReplacedUseCase = get(),
            toggleScheduleReminderUseCase = get(),
            deleteMaintenanceScheduleUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (vehicleId: String, scheduleId: String?) ->
        ScheduleFormViewModel(
            vehicleId = vehicleId,
            scheduleId = scheduleId,
            vehicleRepository = get(),
            maintenanceRepository = get(),
            saveMaintenanceScheduleUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (initialVehicleId: String?) ->
        ExpenseViewModel(
            initialVehicleId = initialVehicleId,
            observeVehiclesUseCase = get(),
            observeExpenseCategoriesUseCase = get(),
            observeExpenseSummaryUseCase = get(),
            observeAppPreferencesUseCase = get(),
            saveExpenseUseCase = get(),
            deleteExpenseUseCase = get(),
            saveExpenseCategoryUseCase = get(),
            archiveOrDeleteExpenseCategoryUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (initialVehicleId: String?) ->
        DocumentViewModel(
            initialVehicleId = initialVehicleId,
            observeVehiclesUseCase = get(),
            observeEvaluatedDocumentsUseCase = get(),
            observeAppPreferencesUseCase = get(),
            saveDocumentUseCase = get(),
            renewDocumentUseCase = get(),
            deleteDocumentUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (vehicleId: String) ->
        ChecklistViewModel(
            vehicleId = vehicleId,
            observeVehicleDetailUseCase = get(),
            observeChecklistsUseCase = get(),
            observeAppPreferencesUseCase = get(),
            saveChecklistSessionUseCase = get(),
            deleteChecklistUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (vehicleId: String) ->
        FuelLogViewModel(
            vehicleId = vehicleId,
            observeVehicleDetailUseCase = get(),
            observeFuelLogsUseCase = get(),
            observeAppPreferencesUseCase = get(),
            saveFuelLogUseCase = get(),
            deleteFuelLogUseCase = get(),
            dateTimeProvider = get()
        )
    }
    viewModel { (initialVehicleId: String?) ->
        ReportViewModel(
            initialVehicleId = initialVehicleId,
            observeVehiclesUseCase = get(),
            generateReportDataUseCase = get(),
            exportReportUseCase = get(),
            observeAppPreferencesUseCase = get()
        )
    }
}

val workerModule = module {
    workerOf(::MaintenanceCheckWorker)
}

val allAppModules = listOf(
    coreModule,
    databaseModule,
    repositoryModule,
    useCaseModule,
    viewModelModule,
    workerModule
)
