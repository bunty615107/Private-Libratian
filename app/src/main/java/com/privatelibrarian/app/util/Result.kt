package com.privatelibrarian.app.util

/**
 * Lightweight success/failure wrapper for domain operations.
 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(
        val message: String,
        val cause: Throwable? = null
    ) : Result<Nothing>()

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error

    fun getOrNull(): T? = (this as? Success)?.data

    fun exceptionOrNull(): Throwable? = (this as? Error)?.cause

    inline fun <R> map(transform: (T) -> R): Result<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> this
    }

    inline fun onSuccess(block: (T) -> Unit): Result<T> {
        if (this is Success) block(data)
        return this
    }

    inline fun onError(block: (Error) -> Unit): Result<T> {
        if (this is Error) block(this)
        return this
    }

    companion object {
        fun <T> success(data: T): Result<T> = Success(data)
        fun error(message: String, cause: Throwable? = null): Result<Nothing> =
            Error(message, cause)
    }
}
