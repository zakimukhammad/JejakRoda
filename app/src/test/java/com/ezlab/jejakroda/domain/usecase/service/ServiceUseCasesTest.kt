package com.ezlab.jejakroda.domain.usecase.service

import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.ServiceFilter
import com.ezlab.jejakroda.domain.model.ServiceItemType
import com.ezlab.jejakroda.domain.model.ServicePeriodFilter
import com.ezlab.jejakroda.domain.model.ServiceRecord
import com.ezlab.jejakroda.domain.model.ServiceRecordItem
import com.ezlab.jejakroda.domain.model.ServiceType
import com.ezlab.jejakroda.domain.repository.ServiceRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ServiceUseCasesTest {

    @Test
    fun observeServiceHistoryFiltersByPeriodTypeAndItemSnapshotQuery() = runTest {
        val repo = mockk<ServiceRepository>()
        val dateTime = mockk<DateTimeProvider> {
            every { today() } returns LocalDate.of(2026, 12, 24)
        }
        val r1 = ServiceRecord(
            id = "s1",
            vehicleId = "v1",
            serviceDate = LocalDate.of(2026, 12, 10),
            odometerKm = 25000.0,
            cumulativeDistanceKm = 25000.0,
            serviceType = ServiceType.OIL_CHANGE,
            workshopName = "Bengkel Jaya",
            partsCost = 350000.0,
            laborCost = 100000.0,
            totalCost = 450000.0,
            items = listOf(
                ServiceRecordItem(
                    id = "i1",
                    serviceRecordId = "s1",
                    itemType = ServiceItemType.COMPONENT_REPLACEMENT,
                    itemNameSnapshot = "Oli Mesin 0W-20",
                    subtotalCost = 350000.0
                )
            ),
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val r2 = r1.copy(
            id = "s2",
            serviceDate = LocalDate.of(2026, 5, 1),
            serviceType = ServiceType.BRAKE_REPAIR,
            workshopName = "Bengkel Rem",
            totalCost = 200000.0,
            items = listOf(
                ServiceRecordItem(
                    id = "i2",
                    serviceRecordId = "s2",
                    itemType = ServiceItemType.COMPONENT_REPLACEMENT,
                    itemNameSnapshot = "Kampas Rem Depan",
                    subtotalCost = 200000.0
                )
            )
        )
        every { repo.observeServiceRecords(null) } returns flowOf(listOf(r1, r2))

        val useCase = ObserveServiceHistoryUseCase(repo, dateTime)

        val monthOnly = useCase(ServiceFilter(period = ServicePeriodFilter.THIS_MONTH)).first()
        assertEquals(1, monthOnly.records.size)
        assertEquals(450000.0, monthOnly.totalCost, 0.001)

        val byQuery = useCase(ServiceFilter(query = "kampas")).first()
        assertEquals(1, byQuery.records.size)
        assertEquals("s2", byQuery.records.first().id)
        assertEquals(200000.0, byQuery.totalCost, 0.001)
    }
}
