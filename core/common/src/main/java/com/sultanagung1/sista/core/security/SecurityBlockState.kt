package com.sultanagung1.sista.core.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SecurityBlockNotice(
    val code: String,
    val message: String?,
    val observedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Runtime state holder for global API security blocks reported by AuthInterceptor
 * (such as 503 SYSTEM_LOCKDOWN or 403 IP_BLOCKED). Cleared automatically on the
 * next successful response from the trusted API origin.
 */
object SecurityBlockState {
    private val _activeBlock = MutableStateFlow<SecurityBlockNotice?>(null)
    val activeBlock: StateFlow<SecurityBlockNotice?> = _activeBlock.asStateFlow()

    fun report(code: String, message: String? = null) {
        _activeBlock.value = SecurityBlockNotice(
            code = code,
            message = message?.takeIf { it.isNotBlank() },
        )
    }

    fun clear() {
        if (_activeBlock.value != null) {
            _activeBlock.value = null
        }
    }
}
