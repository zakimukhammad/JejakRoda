package com.ezlab.jejakroda.data.backup

/**
 * Meng-upgrade payload Backup JSON dari schemaVersion = 1 (MVP V1.0)
 * ke schemaVersion = 2 (V1.1) secara backward-compatible tanpa kehilangan data.
 */
class BackupSchemaUpcasterV1ToV2 {

    fun upcastIfNeeded(payload: BackupPayloadDto): BackupPayloadDto {
        if (payload.schemaVersion >= CURRENT_BACKUP_SCHEMA_VERSION) return payload

        if (payload.schemaVersion == 1) {
            return payload.copy(
                schemaVersion = 2,
                data = payload.data.copy(
                    expenses = payload.data.expenses.map { exp ->
                        exp.copy(
                            documentId = exp.documentId,
                            fuelLogId = exp.fuelLogId
                        )
                    },
                    vehicleDocuments = payload.data.vehicleDocuments,
                    vehicleChecklists = payload.data.vehicleChecklists,
                    checklistItems = payload.data.checklistItems,
                    fuelLogs = payload.data.fuelLogs
                )
            )
        }
        return payload
    }
}
