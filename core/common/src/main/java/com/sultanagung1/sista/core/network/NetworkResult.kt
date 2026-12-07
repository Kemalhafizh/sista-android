package com.sultanagung1.sista.core.network

sealed class NetworkResult<out T> {
    data class Success<out T>(val data: T) : NetworkResult<T>()
    data class Error(
        val message: String,
        val code: Int? = null,
        val errorCode: String? = null,
    ) : NetworkResult<Nothing>()
    object Loading : NetworkResult<Nothing>()
}
