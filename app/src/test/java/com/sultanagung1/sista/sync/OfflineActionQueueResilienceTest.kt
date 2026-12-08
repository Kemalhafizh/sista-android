package com.sultanagung1.sista.sync

import com.sultanagung1.sista.core.sync.OfflineActionReplayPolicy
import com.sultanagung1.sista.core.sync.OfflineReplayOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineActionQueueResilienceTest {

    private fun resolveRepoRoot(): File =
        listOf(File(".."), File(".")).first { File(it, "settings.gradle").exists() }.canonicalFile

    @Test
    fun `transient auth, lockout, timeout, and rate-limit 4xx codes retry and halt queue instead of discarding work`() {
        val recoverableCodes = listOf(401, 403, 408, 423, 429)
        for (code in recoverableCodes) {
            val outcome = OfflineActionReplayPolicy.evaluate(
                isSuccess = false,
                statusCode = code,
                retryCount = 0,
            )
            assertEquals(
                "HTTP $code must preserve queued action and halt FIFO replay",
                OfflineReplayOutcome.RETRY_AND_HALT,
                outcome,
            )
        }
    }

    @Test
    fun `server 5xx and recoverable 4xx drop only after exceeding max retry threshold to avoid infinite poison loops`() {
        val codes = listOf(401, 403, 408, 423, 429, 500, 502, 503)
        for (code in codes) {
            assertEquals(
                OfflineReplayOutcome.RETRY_AND_HALT,
                OfflineActionReplayPolicy.evaluate(
                    isSuccess = false,
                    statusCode = code,
                    retryCount = OfflineActionReplayPolicy.DEFAULT_MAX_RETRY_THRESHOLD - 1,
                ),
            )
            assertEquals(
                OfflineReplayOutcome.MAX_RETRIES_DROP_AND_HALT,
                OfflineActionReplayPolicy.evaluate(
                    isSuccess = false,
                    statusCode = code,
                    retryCount = OfflineActionReplayPolicy.DEFAULT_MAX_RETRY_THRESHOLD,
                ),
            )
        }
    }

    @Test
    fun `permanent validation 4xx rejections remove invalid action without halting subsequent items`() {
        val permanentCodes = listOf(400, 404, 405, 409, 410, 413, 422)
        for (code in permanentCodes) {
            val outcome = OfflineActionReplayPolicy.evaluate(
                isSuccess = false,
                statusCode = code,
                retryCount = 0,
            )
            assertEquals(
                "HTTP $code must be treated as permanent validation rejection",
                OfflineReplayOutcome.PERMANENT_CLIENT_ERROR_REMOVE,
                outcome,
            )
        }
    }

    @Test
    fun `successful responses remove queued item and continue replay even regardless of status code flag`() {
        assertEquals(
            OfflineReplayOutcome.SUCCEEDED_REMOVE,
            OfflineActionReplayPolicy.evaluate(isSuccess = true, statusCode = 200, retryCount = 0),
        )
        assertEquals(
            OfflineReplayOutcome.SUCCEEDED_REMOVE,
            OfflineActionReplayPolicy.evaluate(isSuccess = true, statusCode = 201, retryCount = 3),
        )
    }

    @Test
    fun `OfflineActionQueue delegates failure handling to OfflineActionReplayPolicy`() {
        val queueFile = File(
            resolveRepoRoot(),
            "core/network/src/main/java/com/sultanagung1/sista/core/sync/OfflineActionQueue.kt",
        )
        val source = queueFile.readText()
        assertTrue(
            "OfflineActionQueue must delegate HTTP status evaluation to OfflineActionReplayPolicy",
            source.contains("OfflineActionReplayPolicy.evaluate("),
        )
    }
}
