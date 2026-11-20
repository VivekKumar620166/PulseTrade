package com.vivek.pulsetrade.core.common

sealed interface AppError {
    data class Network(val detail: String) : AppError
    data object InsufficientBalance : AppError
    data object InsufficientHoldings : AppError
    data object InvalidOrderQuantity : AppError
    data class SecurityBlocked(val reason: String) : AppError
    data class Storage(val detail: String) : AppError
    data class Unknown(val detail: String) : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}
