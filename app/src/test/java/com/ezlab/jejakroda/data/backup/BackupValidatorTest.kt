package com.ezlab.jejakroda.data.backup

import com.ezlab.jejakroda.core.common.BackupErrorReason
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {

    private val validator = BackupValidator()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun tc23_rejectsUnsupportedFutureSchemaVersion() {
        val payload = BackupPayloadDto(
            schemaVersion = 99,
            appVersion = "9.9.0",
            exportedAt = 1000L,
            deviceTimezone = "Asia/Jakarta"
        )
        val err = validator.validatePayload(payload)
        assertNotNull(err)
        assertEquals(BackupErrorReason.UNSUPPORTED_SCHEMA_VERSION, err!!.reason)
    }

    @Test
    fun tc23_rejectsZipSlipTraversalPaths() {
        assertFalse(validator.isSafeZipEntryName("../../etc/passwd"))
        assertFalse(validator.isSafeZipEntryName("/absolute/path.jpg"))
        assertFalse(validator.isSafeZipEntryName("media\\..\\secret.jpg"))
        assertFalse(validator.isSafeRelativePath("../evil.jpg"))
        assertTrue(validator.isSafeZipEntryName("media/vehicles/abc-123.jpg"))
        assertTrue(validator.isSafeRelativePath("vehicles/abc-123.jpg"))
    }

    @Test
    fun tc23_rejectsOrphanVehicleReferencesAndInvalidChecksum() {
        val badPayload = BackupPayloadDto(
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appVersion = "1.0.0",
            exportedAt = 1000L,
            deviceTimezone = "Asia/Jakarta",
            data = BackupDataDto(
                vehicles = emptyList(),
                odometerLogs = listOf(
                    OdometerLogDto(
                        id = "odo-1",
                        vehicleId = "missing-vehicle",
                        odometerKm = 1000.0,
                        cumulativeDistanceKm = 1000.0,
                        entryType = "REGULAR",
                        recordedDate = "2026-12-24",
                        recordedAt = 1000L,
                        createdAt = 1000L,
                        updatedAt = 1000L
                    )
                )
            )
        )
        val err = validator.validatePayload(badPayload)
        assertNotNull(err)
        assertEquals(BackupErrorReason.INTEGRITY_VIOLATION, err!!.reason)

        val bytes = json.encodeToString(badPayload).toByteArray()
        val sha = validator.computeSha256(bytes)
        assertTrue(validator.verifySha256(bytes, sha))
        assertFalse(validator.verifySha256(bytes + 1.toByte(), sha))
    }

    @Test
    fun validPayloadPassesSerializationRoundTripAndValidation() {
        val valid = BackupPayloadDto(
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appVersion = "1.0.0",
            exportedAt = 1000L,
            deviceTimezone = "Asia/Jakarta",
            data = BackupDataDto(
                vehicles = listOf(
                    VehicleDto(
                        id = "v1",
                        name = "Avanza",
                        vehicleType = "CAR",
                        brand = "Toyota",
                        model = "Avanza",
                        manufactureYear = 2022,
                        initialOdometerKm = 10000.0,
                        currentOdometerKm = 15000.0,
                        currentCumulativeKm = 15000.0,
                        createdAt = 1000L,
                        updatedAt = 2000L
                    )
                )
            )
        )
        val decoded = json.decodeFromString<BackupPayloadDto>(json.encodeToString(valid))
        assertNull(validator.validatePayload(decoded))
        assertEquals("Avanza", decoded.data.vehicles.first().name)
    }
}
