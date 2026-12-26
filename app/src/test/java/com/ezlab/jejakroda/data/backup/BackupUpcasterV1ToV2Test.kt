package com.ezlab.jejakroda.data.backup

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupUpcasterV1ToV2Test {

    private val upcaster = BackupSchemaUpcasterV1ToV2()
    private val validator = BackupValidator()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun v1JsonBackupDeserializesValidatesAndUpcastsCleanlyToV2() {
        // Simulasi persis payload JSON yang dibuat oleh MVP V1.0 (schemaVersion = 1, tanpa 4 array V1.1)
        val v1Json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0.0",
              "exportedAt": 1798089600000,
              "deviceTimezone": "Asia/Jakarta",
              "data": {
                "vehicles": [
                  {
                    "id": "v1",
                    "name": "Avanza V1",
                    "vehicleType": "CAR",
                    "brand": "Toyota",
                    "model": "Avanza",
                    "manufactureYear": 2022,
                    "initialOdometerKm": 10000.0,
                    "currentOdometerKm": 25000.0,
                    "currentCumulativeKm": 25000.0,
                    "isPrimary": true,
                    "isArchived": false,
                    "createdAt": 1798089600000,
                    "updatedAt": 1798089600000
                  }
                ],
                "expenses": [
                  {
                    "id": "exp-1",
                    "vehicleId": "v1",
                    "categoryId": "cat-routine",
                    "sourceType": "MANUAL",
                    "title": "Parkir",
                    "amount": 15000.0,
                    "expenseDate": "2026-12-24",
                    "createdAt": 1798089600000,
                    "updatedAt": 1798089600000
                  }
                ]
              }
            }
        """.trimIndent()

        val decoded = json.decodeFromString<BackupPayloadDto>(v1Json)
        assertEquals(1, decoded.schemaVersion)
        assertNull(validator.validatePayload(decoded))

        val upcasted = upcaster.upcastIfNeeded(decoded)
        assertEquals(2, upcasted.schemaVersion)
        assertEquals(1, upcasted.data.vehicles.size)
        assertEquals("Avanza V1", upcasted.data.vehicles.first().name)
        assertEquals(1, upcasted.data.expenses.size)
        assertNull(upcasted.data.expenses.first().documentId)
        assertNull(upcasted.data.expenses.first().fuelLogId)
        assertTrue(upcasted.data.vehicleDocuments.isEmpty())
        assertTrue(upcasted.data.vehicleChecklists.isEmpty())
        assertTrue(upcasted.data.checklistItems.isEmpty())
        assertTrue(upcasted.data.fuelLogs.isEmpty())
        assertNull(validator.validatePayload(upcasted))
    }
}
