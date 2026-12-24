package com.ezlab.jejakroda.di

import android.content.Context
import com.ezlab.jejakroda.core.di.coreModule
import com.ezlab.jejakroda.core.di.databaseModule
import com.ezlab.jejakroda.core.di.repositoryModule
import com.ezlab.jejakroda.core.di.useCaseModule
import com.ezlab.jejakroda.core.di.viewModelModule
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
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
                viewModelModule
            )
        }
        combinedModule.verify(
            extraTypes = listOf(Context::class)
        )
    }
}
