package com.ezlab.jejakroda.data.mapper

import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import com.ezlab.jejakroda.data.local.entity.VehicleDocumentEntity
import com.ezlab.jejakroda.domain.model.Expense
import com.ezlab.jejakroda.domain.model.ExpenseCategory
import com.ezlab.jejakroda.domain.model.VehicleDocument

fun ExpenseCategoryEntity.toDomain(): ExpenseCategory = ExpenseCategory(
    id = id,
    code = code,
    name = name,
    iconName = iconName,
    colorHex = colorHex,
    isSystemDefault = isSystemDefault,
    isArchived = isArchived,
    sortOrder = sortOrder
)

fun ExpenseCategory.toEntity(): ExpenseCategoryEntity = ExpenseCategoryEntity(
    id = id,
    code = code,
    name = name,
    iconName = iconName,
    colorHex = colorHex,
    isSystemDefault = isSystemDefault,
    isArchived = isArchived,
    sortOrder = sortOrder
)

fun ExpenseEntity.toDomain(): Expense = Expense(
    id = id,
    vehicleId = vehicleId,
    categoryId = categoryId,
    sourceType = sourceType,
    serviceRecordId = serviceRecordId,
    documentId = documentId,
    fuelLogId = fuelLogId,
    title = title,
    amount = amount,
    expenseDate = expenseDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(
    id = id,
    vehicleId = vehicleId,
    categoryId = categoryId,
    sourceType = sourceType,
    serviceRecordId = serviceRecordId,
    documentId = documentId,
    fuelLogId = fuelLogId,
    title = title,
    amount = amount,
    expenseDate = expenseDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun VehicleDocumentEntity.toDomain(): VehicleDocument = VehicleDocument(
    id = id,
    vehicleId = vehicleId,
    documentType = documentType,
    title = title,
    documentNumber = documentNumber,
    issueDate = issueDate,
    expiryDate = expiryDate,
    reminderDaysBefore = reminderDaysBefore,
    isReminderEnabled = isReminderEnabled,
    estimatedCost = estimatedCost,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun VehicleDocument.toEntity(): VehicleDocumentEntity = VehicleDocumentEntity(
    id = id,
    vehicleId = vehicleId,
    documentType = documentType,
    title = title,
    documentNumber = documentNumber,
    issueDate = issueDate,
    expiryDate = expiryDate,
    reminderDaysBefore = reminderDaysBefore,
    isReminderEnabled = isReminderEnabled,
    estimatedCost = estimatedCost,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)
