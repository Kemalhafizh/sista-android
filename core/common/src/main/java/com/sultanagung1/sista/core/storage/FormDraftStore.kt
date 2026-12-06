package com.sultanagung1.sista.core.storage

import com.sultanagung1.sista.data.local.SulaoneLocalStore
import com.sultanagung1.sista.data.local.entity.FormDraftRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * local draft persistence engine (`form_drafts` SQLite table via
 * [SulaoneLocalStore]). Complements the SavedStateHandle snapshots added in
 * SavedStateHandle only survives as long as the app's task/Activity
 * record does (an OS process-death-and-restore cycle), while a draft written
 * here survives a full app close, a manual swipe from Recents, or the user
 * returning days later, until the form is submitted or the draft is discarded.
 *
 * [autoSave] debounces at 500ms per [formId] so every keystroke in a
 * `SulaoneTextField` doesn't hit SQLite directly.
 */
@Singleton
class FormDraftStore @Inject constructor(
    private val localStore: SulaoneLocalStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingSaves = mutableMapOf<String, Job>()

    /** Schedules [payloadJson] to be written for [formId] after 500ms of inactivity, cancelling any prior pending write for the same form & user. */
    fun autoSave(formId: String, userId: String?, payloadJson: String) {
        val key = "${userId?.trim().orEmpty()}::$formId"
        pendingSaves[key]?.cancel()
        pendingSaves[key] = scope.launch {
            delay(500)
            localStore.saveDraft(formId, userId, payloadJson)
        }
    }

    /** Reads the persisted draft for [formId] belonging to [userId], if any. Suspends onto IO. */
    suspend fun getDraft(formId: String, userId: String? = null): FormDraftRow? = withContext(Dispatchers.IO) {
        localStore.getDraft(formId, userId)
    }

    /** Cancels any pending debounced write and permanently deletes the draft - call after a successful submit or an explicit "Buang" (discard). */
    fun clearDraft(formId: String, userId: String? = null) {
        if (userId != null) {
            val key = "${userId.trim()}::$formId"
            pendingSaves[key]?.cancel()
            pendingSaves.remove(key)
        } else {
            val matching = pendingSaves.keys.filter { it.endsWith("::$formId") }
            matching.forEach { k ->
                pendingSaves[k]?.cancel()
                pendingSaves.remove(k)
            }
        }
        scope.launch { localStore.deleteDraft(formId, userId) }
    }
}
