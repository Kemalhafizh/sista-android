package com.sultanagung1.sista.core.sync

import android.content.Context
import android.util.Log
import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.local.SulaoneLocalStore
import com.sultanagung1.sista.data.model.CatchUpEventItem
import com.sultanagung1.sista.data.model.TombstoneItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hardened Sync Engine.
 *
 * Coordinates offline action replay (FIFO with Idempotency), delta updates,
 * tombstone purge (anti-ghost data), persistent sync cursors, and WebSocket
 * catch-up upon app resume.
 */
class SyncManager(
    private val context: Context,
    private val apiClient: ApiClient,
    private val localStore: SulaoneLocalStore,
    private val actionQueue: OfflineActionQueue,
    private val connectivityObserver: NetworkConnectivityObserver,
    private val sessionManager: SessionManager? = null
) {

    private val TAG = "SyncManager"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isOnline = MutableStateFlow(connectivityObserver.checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _lastSyncedTime = MutableStateFlow("Baru saja")
    val lastSyncedTime: StateFlow<String> = _lastSyncedTime.asStateFlow()

    private val _pendingActionsCount = MutableStateFlow(localStore.getPendingActionsCount())
    val pendingActionsCount: StateFlow<Int> = _pendingActionsCount.asStateFlow()

    var lastSyncTimestampMs: Long = localStore.getLastSyncTimestampMs()
        ?: (System.currentTimeMillis() - (86400 * 1000L)) // Default 24h ago
        private set

    var lastEventId: String = localStore.getLastEventId()?.takeIf { it.isNotBlank() } ?: "0"
        private set

    init {
        // Observe network state changes
        scope.launch {
            connectivityObserver.isOnline.collect { online ->
                val wasOffline = !_isOnline.value
                _isOnline.value = online
                if (online && wasOffline) {
                    Log.d(TAG, "Network restored. Triggering automatic queue sync & delta catch-up...")
                    performFullSync()
                }
            }
        }
    }

    /**
     * Purges records locally based on Tombstone items received from server.
     * Guarantees zero ghost data when records are soft-deleted elsewhere.
     */
    fun processTombstones(tombstones: List<TombstoneItem>) {
        if (tombstones.isEmpty()) return
        Log.d(TAG, "Processing ${tombstones.size} tombstones from sync...")

        val grouped = tombstones.groupBy { it.type.lowercase() }
        for ((type, items) in grouped) {
            val ids = items.map { it.id }
            localStore.purgeTombstones(type, ids)
            Log.d(TAG, "Purged ${ids.size} tombstone records of type '$type'")
        }
    }

    private suspend fun hasActiveSession(): Boolean {
        val manager = sessionManager ?: return true
        val token = runCatching { manager.authTokenFlow.first() }.getOrNull()
        return !token.isNullOrBlank()
    }

    private suspend fun shouldFetchStudentAcademicData(): Boolean {
        val manager = sessionManager ?: return true
        val role = runCatching { manager.userRoleFlow.first() }.getOrNull()?.trim()?.lowercase().orEmpty()
        return role == "student" || role == "siswa"
    }

    /**
     * Executes full sync: processes pending FIFO offline queue, pulls delta changes,
     * purges tombstones, and refreshes academic data for the active role.
     */
    fun performFullSync() {
        if (_isSyncing.value) return
        scope.launch {
            if (!hasActiveSession()) {
                Log.d(TAG, "Skipping full sync: no active authenticated session.")
                return@launch
            }
            _isSyncing.value = true
            try {
                // 1. Process pending offline action mutations first (strict FIFO with Idempotency)
                actionQueue.processPendingQueue()
                _pendingActionsCount.value = localStore.getPendingActionsCount()

                // 2. Fetch delta changes and tombstones if online
                if (_isOnline.value) {
                    try {
                        val deltaResp = apiClient.syncApi.getDelta(lastSyncTimestampMs)
                        val deltaBody = deltaResp.body()?.data
                        if (deltaResp.isSuccessful && deltaBody != null) {
                            processTombstones(deltaBody.tombstones)
                            if (deltaBody.syncTimestamp > 0) {
                                lastSyncTimestampMs = deltaBody.syncTimestamp
                                localStore.saveLastSyncTimestampMs(lastSyncTimestampMs)
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Delta sync request bypassed: ${e.message}")
                    }

                    // 3. Fetch student schedule & grades only for student sessions (avoids 403 storms for staff/parents)
                    if (shouldFetchStudentAcademicData()) {
                        val scheduleResp = apiClient.studentApi.getSchedule()
                        if (scheduleResp.isSuccessful && scheduleResp.body() != null) {
                            localStore.saveSchedule(scheduleResp.body()!!.data ?: emptyList())
                        }

                        val gradesResp = apiClient.studentApi.getGrades()
                        val gradesData = gradesResp.body()?.data
                        if (gradesResp.isSuccessful && gradesData != null) {
                            localStore.saveGrades(gradesData)
                        }
                    }

                    val annResp = apiClient.notificationApi.getAnnouncements()
                    val annData = annResp.body()?.data
                    if (annResp.isSuccessful && annData != null) {
                        localStore.saveAnnouncements(annData)
                    }
                }

                val timeFormat = SimpleDateFormat("HH:mm WIB", Locale.getDefault())
                _lastSyncedTime.value = timeFormat.format(Date())
            } catch (e: Exception) {
                Log.e(TAG, "Sync error: ${e.message}")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    /**
     * WebSocket Catch-Up Request.
     * Invoked when the application resumes from background or recovers connection.
     * Fetches missed stream events since [lastEventId] and persists the new cursor.
     */
    suspend fun performCatchUpSync(overrideEventId: String? = null): List<CatchUpEventItem> {
        if (!hasActiveSession()) {
            return emptyList()
        }
        val targetEventId = overrideEventId ?: lastEventId
        Log.d(TAG, "Performing WebSocket Catch-Up since event ID '$targetEventId'...")

        return try {
            val response = apiClient.syncApi.getCatchUp(targetEventId)
            val body = response.body()?.data
            if (response.isSuccessful && body != null) {
                if (!body.lastEventId.isNullOrBlank()) {
                    lastEventId = body.lastEventId
                    localStore.saveLastEventId(lastEventId)
                }
                Log.d(TAG, "Catch-Up successful. Retrieved ${body.events.size} missed events. New event ID: $lastEventId")
                body.events
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Catch-Up failed: ${e.message}")
            emptyList()
        }
    }

    fun updatePendingCount() {
        _pendingActionsCount.value = localStore.getPendingActionsCount()
    }
}
