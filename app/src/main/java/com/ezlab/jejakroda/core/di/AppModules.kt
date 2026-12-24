package com.ezlab.jejakroda.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DefaultDispatcherProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.core.common.SystemDateTimeProvider
import com.ezlab.jejakroda.core.common.TimberAppLogger
import com.ezlab.jejakroda.data.datastore.PreferencesDataStoreManager
import com.ezlab.jejakroda.data.datastore.jejakRodaDataStore
import com.ezlab.jejakroda.data.local.database.JejakRodaDatabase
import com.ezlab.jejakroda.data.local.database.RoomTransactionRunner
import com.ezlab.jejakroda.data.local.database.TransactionRunner
import com.ezlab.jejakroda.data.repository.PreferencesRepositoryImpl
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.usecase.preferences.CompleteOnboardingUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.ObserveAppPreferencesUseCase
import com.ezlab.jejakroda.domain.usecase.preferences.UpdateThemeModeUseCase
import com.ezlab.jejakroda.feature.onboarding.OnboardingViewModel
import com.ezlab.jejakroda.feature.onboarding.SplashViewModel
import com.ezlab.jejakroda.feature.settings.FoundationSettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val coreModule = module {
    single<DispatcherProvider> { DefaultDispatcherProvider() }
    single<DateTimeProvider> { SystemDateTimeProvider() }
    single<AppLogger> { TimberAppLogger() }
}

val databaseModule = module {
    single { JejakRodaDatabase.create(androidContext()) }
    single { get<JejakRodaDatabase>().expenseCategoryDao() }
    singleOf(::RoomTransactionRunner) bind TransactionRunner::class
    single<DataStore<Preferences>> { androidContext().jejakRodaDataStore }
    singleOf(::PreferencesDataStoreManager)
}

val repositoryModule = module {
    singleOf(::PreferencesRepositoryImpl) bind PreferencesRepository::class
}

val useCaseModule = module {
    factoryOf(::ObserveAppPreferencesUseCase)
    factoryOf(::CompleteOnboardingUseCase)
    factoryOf(::UpdateThemeModeUseCase)
}

val viewModelModule = module {
    viewModelOf(::SplashViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::FoundationSettingsViewModel)
}

val allAppModules = listOf(
    coreModule,
    databaseModule,
    repositoryModule,
    useCaseModule,
    viewModelModule
)
