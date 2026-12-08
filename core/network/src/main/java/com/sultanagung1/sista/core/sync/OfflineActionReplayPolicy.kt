package com.sultanagung1.sista.core.sync

/**
 * Outcome of replaying a queued offline action against the backend API.
 */
enum class OfflineReplayOutcome {
    SUCCEEDED_REMOVE,
    PERMANENT_CLIENT_ERROR_REMOVE,
    RETRY_AND_HALT,
    MAX_RETRIES_DROP_AND_HALT,
}

/**
 * Classifies HTTP failure statuses for [OfflineActionQueue] replay so auth gates
 * and transient client throttling never silently destroy queued offline work.
 */
object OfflineActionReplayPolicy {
    const val DEFAULT_MAX_RETRY_THRESHOLD = 5

    // Auth/lockout/timeout/rate-limit codes can recover once the user re-authenticates,
    // completes security remediation, or waits for backoff, so they must not purge work.
    val RETRYABLE_CLIENT_STATUS_CODES: Set<Int> = setOf(401, 403, 408, 423, 429)

    fun evaluate(
        isSuccess: Boolean,
        statusCode: Int,
        retryCount: Int,
        maxRetryThreshold: Int = DEFAULT_MAX_RETRY_THRESHOLD,
    ): OfflineReplayOutcome {
        if (isSuccess) {
            return OfflineReplayOutcome.SUCCEEDED_REMOVE
        }

        val isPermanentClientRejection =
            statusCode in 400..499 && statusCode !in RETRYABLE_CLIENT_STATUS_CODES

        if (isPermanentClientRejection) {
            return OfflineReplayOutcome.PERMANENT_CLIENT_ERROR_REMOVE
        }

        return if (retryCount >= maxRetryThreshold) {
            OfflineReplayOutcome.MAX_RETRIES_DROP_AND_HALT
        } else {
            OfflineReplayOutcome.RETRY_AND_HALT
        }
    }
}
