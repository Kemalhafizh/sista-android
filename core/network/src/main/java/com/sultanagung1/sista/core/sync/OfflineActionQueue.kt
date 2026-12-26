package com.sultanagung1.sista.core.sync

import android.util.Log
import com.google.gson.Gson
import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.data.local.SulaoneLocalStore
import com.sultanagung1.sista.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Offline Action Queue with Strict Ordering & Sequential Lock.
 *
 * Enforces FIFO sequential replay of offline actions. Each action carries a stable
 * Idempotency-Key (action.id). If any action fails due to server error (5xx) or
 * network disconnect, subsequent actions are strictly blocked (sequential lock)
 * to prevent out-of-order state mutations.
 */
class OfflineActionQueue(
    private val localStore: SulaoneLocalStore,
    private val apiClient: ApiClient
) {

    private val TAG = "OfflineActionQueue"
    private val gson = Gson()
    private val queueMutex = Mutex()

    fun queueMutabaah(activities: List<MutabaahLogItem>): String {
        return localStore.enqueueAction("MUTABAAH_LOG", activities)
    }

    fun queueMutabaahSubmission(request: StoreMutabaahRequest): String {
        return localStore.enqueueAction("MUTABAAH_SUBMIT", request)
    }

    fun queueJournal(request: StoreJournalRequest): String {
        return localStore.enqueueAction("TEACHING_JOURNAL", request)
    }

    /** queues a CBT submission that failed purely due to connectivity, so pressing "Submit" during a dropout still guarantees delivery once back online. */
    fun queueCbtSubmit(request: CbtSubmitRequest): String {
        return localStore.enqueueAction("CBT_SUBMIT", request)
    }

    suspend fun processPendingQueue(): Int = withContext(Dispatchers.IO) {
        // Enforce single-worker execution with Mutex
        queueMutex.withLock {
            val pendingActions = localStore.getPendingActions().sortedBy { it.createdAt }
            var successCount = 0

            for (action in pendingActions) {
                try {
                    var isSuccess = false
                    var statusCode = 200

                    when (action.actionType) {
                        "MUTABAAH_LOG" -> {
                            val activities = gson.fromJson(action.payloadJson, Array<MutabaahLogItem>::class.java).toList()
                            if (activities.isEmpty()) {
                                isSuccess = true
                                statusCode = 200
                            } else {
                                var allOk = true
                                var lastCode = 200
                                val savedItems = mutableListOf<MutabaahLogItem>()
                                for ((index, item) in activities.withIndex()) {
                                    val req = StoreMutabaahRequest.fromLogItem(item)
                                    val response = apiClient.studentApi.submitMutabaah(
                                        request = req,
                                        idempotencyKey = "${action.id}:$index"
                                    )
                                    lastCode = response.code()
                                    if (!response.isSuccessful) {
                                        allOk = false
                                        break
                                    }
                                    response.body()?.data?.let { savedItems.add(it) }
                                }
                                if (allOk) {
                                    localStore.saveMutabaah(if (savedItems.isNotEmpty()) savedItems else activities)
                                }
                                isSuccess = allOk
                                statusCode = lastCode
                            }
                        }
                        "MUTABAAH_SUBMIT" -> {
                            val req = gson.fromJson(action.payloadJson, StoreMutabaahRequest::class.java)
                            val response = apiClient.studentApi.submitMutabaah(
                                request = req,
                                idempotencyKey = action.id
                            )
                            statusCode = response.code()
                            isSuccess = response.isSuccessful
                            val saved = response.body()?.data
                            if (isSuccess && saved != null) {
                                val cached = localStore.getCachedMutabaah().orEmpty().filterNot { it.date == saved.date }
                                localStore.saveMutabaah(listOf(saved) + cached)
                            }
                        }
                        "TEACHING_JOURNAL" -> {
                            val req = gson.fromJson(action.payloadJson, StoreJournalRequest::class.java)
                            val response = apiClient.teachingJournalApi.storeJournal(
                                request = req,
                                idempotencyKey = action.id
                            )
                            statusCode = response.code()
                            isSuccess = response.isSuccessful
                        }
                        "CBT_SUBMIT" -> {
                            val req = gson.fromJson(action.payloadJson, CbtSubmitRequest::class.java)
                            val response = apiClient.cbtApi.submitExam(
                                examId = req.examId,
                                request = req,
                                idempotencyKey = action.id
                            )
                            statusCode = response.code()
                            isSuccess = response.isSuccessful
                        }
                        else -> {
                            isSuccess = true
                            statusCode = 200
                        }
                    }

                    when (OfflineActionReplayPolicy.evaluate(isSuccess, statusCode, action.retryCount)) {
                        OfflineReplayOutcome.SUCCEEDED_REMOVE -> {
                            localStore.removeAction(action.id)
                            successCount++
                            Log.d(TAG, "Replayed action ${action.id} (${action.actionType}) successfully.")
                        }
                        OfflineReplayOutcome.PERMANENT_CLIENT_ERROR_REMOVE -> {
                            // Permanent client/validation rejection: discard to unblock queue
                            Log.w(TAG, "Action ${action.id} permanently rejected by server with HTTP $statusCode. Discarding.")
                            localStore.removeAction(action.id)
                        }
                        OfflineReplayOutcome.RETRY_AND_HALT -> {
                            Log.w(TAG, "Recoverable HTTP $statusCode processing action ${action.id}. Halting queue processing (Sequential Lock).")
                            localStore.incrementRetry(action.id)
                            break
                        }
                        OfflineReplayOutcome.MAX_RETRIES_DROP_AND_HALT -> {
                            Log.w(TAG, "Action ${action.id} exceeded max retry threshold on HTTP $statusCode. Dropping.")
                            localStore.removeAction(action.id)
                            break
                        }
                    }
                } catch (e: Exception) {
                    // Network disconnect / socket timeout: Sequential lock halts queue
                    Log.e(TAG, "Network exception replaying action ${action.id}: ${e.message}. Halting queue processing.")
                    localStore.incrementRetry(action.id)
                    break
                }
            }
            successCount
        }
    }
}

