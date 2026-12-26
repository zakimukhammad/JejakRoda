package com.ezlab.jejakroda.di

import android.content.Context
import androidx.work.WorkerParameters
import com.ezlab.jejakroda.core.di.coreModule
import com.ezlab.jejakroda.core.di.databaseModule
import com.ezlab.jejakroda.core.di.repositoryModule
import com.ezlab.jejakroda.core.di.useCaseModule
import com.ezlab.jejakroda.core.di.viewModelModule
import com.ezlab.jejakroda.core.di.workerModule
import com.ezlab.jejakroda.feature.checklist.ChecklistViewModel
import com.ezlab.jejakroda.feature.document.DocumentViewModel
import com.ezlab.jejakroda.feature.expense.ExpenseViewModel
import com.ezlab.jejakroda.feature.fuel.FuelLogViewModel
import com.ezlab.jejakroda.feature.maintenance.ComponentDetailViewModel
import com.ezlab.jejakroda.feature.report.ReportViewModel
import com.ezlab.jejakroda.feature.maintenance.ComponentListViewModel
import com.ezlab.jejakroda.feature.maintenance.ScheduleFormViewModel
import com.ezlab.jejakroda.feature.odometer.OdometerHistoryViewModel
import com.ezlab.jejakroda.feature.odometer.RecordOdometerViewModel
import com.ezlab.jejakroda.feature.service.ServiceDetailViewModel
import com.ezlab.jejakroda.feature.service.ServiceFormViewModel
import com.ezlab.jejakroda.feature.service.ServiceHistoryViewModel
import com.ezlab.jejakroda.feature.vehicle.VehicleDetailViewModel
import com.ezlab.jejakroda.feature.vehicle.VehicleFormViewModel
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify

class KoinModulesVerificationTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun verifyAllKoinModulesGraph() {
        val combinedModule = module {
            includes(
                coreModule,
                databaseModule,
                repositoryModule,
                useCaseModule,
                viewModelModule,
                workerModule
            )
        }
        combinedModule.verify(
            extraTypes = listOf(Context::class, WorkerParameters::class),
            injections = injectedParameters(
                definition<VehicleFormViewModel>(String::class),
                definition<VehicleDetailViewModel>(String::class),
                definition<RecordOdometerViewModel>(String::class),
                definition<OdometerHistoryViewModel>(String::class),
                definition<ServiceHistoryViewModel>(String::class),
                definition<ServiceFormViewModel>(String::class, String::class),
                definition<ServiceDetailViewModel>(String::class),
                definition<ComponentListViewModel>(String::class),
                definition<ComponentDetailViewModel>(String::class),
                definition<ScheduleFormViewModel>(String::class, String::class),
                definition<ExpenseViewModel>(String::class),
                definition<DocumentViewModel>(String::class),
                definition<ChecklistViewModel>(String::class),
                definition<FuelLogViewModel>(String::class),
                definition<ReportViewModel>(String::class)
            )
        )
    }
}
