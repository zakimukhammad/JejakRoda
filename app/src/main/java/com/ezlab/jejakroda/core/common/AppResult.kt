package com.ezlab.jejakroda.core.common

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data class Validation(val field: String, val message: String) : AppError
    data class NotFound(val entity: String, val id: String) : AppError
    data class Storage(val message: String) : AppError
    data class BackupInvalid(val reason: BackupErrorReason, val detail: String? = null) : AppError
    data class Unexpected(val throwable: Throwable) : AppError
}

enum class BackupErrorReason {
    CORRUPT_FILE,
    UNSUPPORTED_SCHEMA_VERSION,
    CHECKSUM_MISMATCH,
    UNSAFE_ZIP_PATH,
    INTEGRITY_VIOLATION,
    UNKNOWN
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onError(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Error) action(error)
    return this
}

fun AppError.userMessage(): String = when (this) {
    is AppError.Validation -> message
    is AppError.NotFound -> "Data $entity tidak ditemukan."
    is AppError.Storage -> message
    is AppError.BackupInvalid -> detail ?: "File backup tidak valid."
    is AppError.Unexpected -> throwable.message ?: "Terjadi kesalahan yang tidak terduga."
}
