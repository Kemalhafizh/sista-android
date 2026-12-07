@file:Suppress("unused", "UNUSED_PARAMETER", "UNNECESSARY_NOT_NULL_ASSERTION", "UNUSED_VARIABLE")
package com.sultanagung1.sista.data.repository

import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.util.DateUtils
import com.sultanagung1.sista.core.widget.WidgetSnapshotStore
import com.sultanagung1.sista.core.widget.WidgetSnapshots
import com.sultanagung1.sista.core.widget.withLessonAttendance
import com.sultanagung1.sista.core.widget.withBilling
import com.sultanagung1.sista.data.local.dao.UserDao
import com.sultanagung1.sista.data.local.entity.UserEntity
import com.sultanagung1.sista.data.model.AdminDashboardData
import com.sultanagung1.sista.data.model.AnnouncementItem
import com.sultanagung1.sista.data.model.ApprovalDecisionRequest
import com.sultanagung1.sista.data.model.AttendanceHistoryItem
import com.sultanagung1.sista.data.model.AttendanceRecordedResponse
import com.sultanagung1.sista.data.model.BillingInvoice
import com.sultanagung1.sista.data.model.BiometricChallengeRequest
import com.sultanagung1.sista.data.model.BiometricVerifyRequest
import com.sultanagung1.sista.data.model.BiometricVerifyResponse
import com.sultanagung1.sista.data.model.CbtExamItem
import com.sultanagung1.sista.data.model.CbtForceCloseRequest
import com.sultanagung1.sista.data.model.CbtForceCloseResponse
import com.sultanagung1.sista.data.model.CbtImageAttachment
import com.sultanagung1.sista.data.model.CbtMicroSyncRequest
import com.sultanagung1.sista.data.model.CbtQuestionImageUpload
import com.sultanagung1.sista.data.model.CbtResetStudentData
import com.sultanagung1.sista.data.model.CbtResetStudentRequest
import com.sultanagung1.sista.data.model.CbtSubmitRequest
import com.sultanagung1.sista.data.model.CbtSubmitResponse
import com.sultanagung1.sista.data.model.CbtTokenInfoResponse
import com.sultanagung1.sista.data.model.CbtTokenValidationRequest
import com.sultanagung1.sista.data.model.CbtTokenValidationResponse
import com.sultanagung1.sista.data.model.ChatAttachment
import com.sultanagung1.sista.data.model.ChatMessage
import com.sultanagung1.sista.data.model.ChildActivityEvent
import com.sultanagung1.sista.data.model.ChildAttendanceLog
import com.sultanagung1.sista.data.model.ChildGradeItem
import com.sultanagung1.sista.data.model.ChildSummaryResponse
import com.sultanagung1.sista.data.model.ChildVsClassComparison
import com.sultanagung1.sista.data.model.ContextualHomePayload
import com.sultanagung1.sista.data.model.ConversationItem
import com.sultanagung1.sista.data.model.DeviceTokenRegisterRequest
import com.sultanagung1.sista.data.model.EmergencyBroadcastData
import com.sultanagung1.sista.data.model.EmergencyBroadcastRequest
import com.sultanagung1.sista.data.model.GradeEntry
import com.sultanagung1.sista.data.model.LoginRequest
import com.sultanagung1.sista.data.model.LoginResponse
import com.sultanagung1.sista.data.model.MutabaahLogItem
import com.sultanagung1.sista.data.model.NotificationItem
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.ParentMessageDto
import com.sultanagung1.sista.data.model.PendingApprovalItem
import com.sultanagung1.sista.data.model.RegisterBiometricRequest
import com.sultanagung1.sista.data.model.ScheduleItem
import com.sultanagung1.sista.data.model.SchoolKpiSummary
import com.sultanagung1.sista.data.model.SmartSuggestion
import com.sultanagung1.sista.data.model.StoreMutabaahRequest
import com.sultanagung1.sista.data.model.SubmitClassAttendanceRequest
import com.sultanagung1.sista.data.model.UnifiedApprovalInboxData
import com.sultanagung1.sista.data.model.TahfidzLogItem
import com.sultanagung1.sista.data.model.TeacherCbtExamItem
import com.sultanagung1.sista.data.model.TeacherClassStudent
import com.sultanagung1.sista.data.model.TeacherCreateExamRequest
import com.sultanagung1.sista.data.model.TeacherCreatedExam
import com.sultanagung1.sista.data.model.TeacherClassSummary
import com.sultanagung1.sista.data.model.TeacherDirectoryItem
import com.sultanagung1.sista.data.model.UserProfile
import com.sultanagung1.sista.data.model.WeeklyDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import com.sultanagung1.sista.data.model.LockedExamStudent
import com.sultanagung1.sista.data.model.CbtExamQuestionsResponse
import com.sultanagung1.sista.data.model.CbtExamMeta

class AuthRepository(
    private val apiClient: ApiClient,
    private val sessionManager: SessionManager,
    private val userDao: UserDao? = null,
    private val widgetSnapshots: WidgetSnapshotStore? = null,
    private val localeSync: LocaleSync? = null,
    private val messages: FallbackMessages,
    private val localStore: com.sultanagung1.sista.data.local.SulaoneLocalStore? = null,
    private val onClearExternalStores: (() -> Unit)? = null,
) {
    fun getLocalUser(): Flow<UserProfile?> {
        return userDao?.getLoggedInUser()?.map { it?.toUserProfile() } ?: flow { emit(null) }
    }

    fun login(
        identifier: String,
        pass: String,
        totpCode: String? = null,
    ): Flow<NetworkResult<LoginResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val deviceId = runCatching { sessionManager.getOrCreateDeviceId() }.getOrNull()
            val cleanTotp = totpCode?.trim()?.takeIf { it.isNotEmpty() }
            val response = apiClient.authApi.login(
                LoginRequest(
                    email = identifier,
                    password = pass,
                    deviceId = deviceId,
                    totpCode = cleanTotp,
                )
            )
            if (response.isSuccessful && response.body() != null) {
                val loginResponse = response.body()!!
                val token = loginResponse.data?.token ?: ""
                val user = loginResponse.data?.user
                if (token.isNotEmpty() && user != null) {
                    val uidStr = user.id?.toString() ?: user.uuid?.takeIf { it.isNotBlank() }
                    localStore?.bindActiveUser(uidStr)
                    sessionManager.saveAuthSession(
                        token = token,
                        role = user.role,
                        name = user.name,
                        email = user.email,
                        identifier = user.nisn ?: user.nip ?: user.email,
                        userId = uidStr,
                        classroom = user.classroom
                    )
                    sessionManager.setMustChangePassword(user.mustChangePassword)
                    // Simpan data profil ke Database Room (SQLite)
                    userDao?.deleteAllUsers()
                    userDao?.insertUser(UserEntity.fromUserProfile(user))
                    // Home-screen widgets start empty for the new session.
                    widgetSnapshots?.startNewSession()
                    // A language picked on the login screen is saved on the
                    // account; otherwise the account's language is applied.
                    localeSync?.reconcile(user.preferredLocale)

                    emit(NetworkResult.Success(loginResponse))
                } else {
                    emit(NetworkResult.Error(loginResponse.message ?: messages.get(R.string.login_incomplete_response)))
                }
            } else {
                // Read error body once so both localized message and machine error code are preserved.
                val rawError = response.errorBody()?.string()
                val errorMessage = serverMessageOf(rawError) ?: messages.get(R.string.login_failed, response.code())
                val errorCode = serverErrorCodeOf(rawError)
                emit(NetworkResult.Error(errorMessage, response.code(), errorCode))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun requestBiometricChallenge(deviceId: String): Flow<NetworkResult<String>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.requestBiometricChallenge(BiometricChallengeRequest(deviceId))
            if (response.isSuccessful && response.body() != null && response.body()!!.nonce.isNotBlank()) {
                emit(NetworkResult.Success(response.body()!!.nonce))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.biometric_challenge_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun verifyBiometric(deviceId: String, userId: String, signature: String): Flow<NetworkResult<BiometricVerifyResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.verifyBiometric(BiometricVerifyRequest(deviceId, userId, signature))
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.token.isNotBlank()) {
                body.user?.let { user ->
                    val resolvedUid = user.id?.toString() ?: user.uuid?.takeIf { it.isNotBlank() } ?: userId
                    localStore?.bindActiveUser(resolvedUid)
                    sessionManager.saveAuthSession(
                        token = body.token,
                        role = user.role,
                        name = user.name,
                        email = user.email,
                        identifier = user.nisn ?: user.nip ?: user.email,
                        userId = resolvedUid,
                        classroom = user.classroom
                    )
                    sessionManager.setMustChangePassword(user.mustChangePassword)
                    userDao?.deleteAllUsers()
                    userDao?.insertUser(UserEntity.fromUserProfile(user))
                }
                widgetSnapshots?.startNewSession()
                emit(NetworkResult.Success(body))
            } else {
                val rawError = response.errorBody()?.string()
                val errorMessage = body?.message
                    ?: serverMessageOf(rawError)
                    ?: messages.get(R.string.biometric_verify_failed, response.code())
                val errorCode = body?.code ?: serverErrorCodeOf(rawError)
                emit(NetworkResult.Error(errorMessage, response.code(), errorCode))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun registerBiometric(deviceId: String, publicKeyPem: String, biometricType: String = "fingerprint"): Flow<NetworkResult<Unit>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.registerBiometric(
                RegisterBiometricRequest(deviceId, publicKeyPem, biometricType)
            )
            if (response.isSuccessful && response.body()?.success == true) {
                emit(NetworkResult.Success(Unit))
            } else {
                emit(NetworkResult.Error(response.body()?.message ?: messages.failure(response, R.string.biometric_register_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun logout() {
        try {
            apiClient.authApi.logout()
        } catch (_: Exception) {}
        sessionManager.clearSession()
        localStore?.clearAllUserData()
        userDao?.deleteAllUsers()
        withContext(Dispatchers.IO) {
            try {
                onClearExternalStores?.invoke()
            } catch (_: Exception) {}
        }
        widgetSnapshots?.clear()
    }
}

class StudentRepository(
    private val apiClient: ApiClient,
    private val localStore: com.sultanagung1.sista.data.local.SulaoneLocalStore? = null,
    private val widgetSnapshots: WidgetSnapshotStore? = null,
    private val messages: FallbackMessages,
) {

    fun getSchedule(): Flow<NetworkResult<List<ScheduleItem>>> = flow {
        emit(NetworkResult.Loading)
        // 1. Emit cached schedule instantly if available
        localStore?.getCachedSchedule()?.let { cached ->
            emit(NetworkResult.Success(cached))
        }

        try {
            val response = apiClient.studentApi.getSchedule()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                localStore?.saveSchedule(data)
                widgetSnapshots?.update { it.copy(schedule = WidgetSnapshots.schedule(data, DateUtils.nowMillis())) }
                emit(NetworkResult.Success(data))
            } else if (localStore?.getCachedSchedule() == null) {
                emit(NetworkResult.Error(messages.failure(response, R.string.schedule_load_failed), response.code()))
            }
        } catch (e: Exception) {
            if (localStore?.getCachedSchedule() == null) {
                emit(NetworkResult.Error(messages.connection(e)))
            }
        }
    }.flowOn(Dispatchers.IO)

    fun getGrades(): Flow<NetworkResult<List<GradeEntry>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.getGrades()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.grades_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getBillings(): Flow<NetworkResult<List<BillingInvoice>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.getBillings()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                widgetSnapshots?.update { it.withBilling(WidgetSnapshots.studentBilling(data, DateUtils.nowMillis())) }
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.billing_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getMutabaah(): Flow<NetworkResult<List<MutabaahLogItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.getMutabaah()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                localStore?.saveMutabaah(data)
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.mutabaah_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun submitMutabaah(request: StoreMutabaahRequest): Flow<NetworkResult<MutabaahLogItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.submitMutabaah(request)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                val cached = localStore?.getCachedMutabaah().orEmpty().filterNot { it.date == data.date }
                localStore?.saveMutabaah(listOf(data) + cached)
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.mutabaah_save_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getTahfidzHistory(): Flow<NetworkResult<List<TahfidzLogItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.getTahfidzHistory()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.tahfidz_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getUnreadNotificationCount(): Flow<NetworkResult<Int>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.getNotificationsSummary()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data.count { it.readAt == null }))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.notifications_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getContextualHome(): Flow<NetworkResult<ContextualHomePayload?>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.contextualHomeApi.getContextualHome()
            if (response.isSuccessful) {
                // A successful response with no data field is a real "nothing
                // contextual today" state - Success(null) is honest here.
                // A non-2xx response is a real failure and must not be
                // repainted as an empty success (that's how the Home screen
                // ended up permanently showing a fabricated 14-day streak
                // card on any backend error).
                emit(NetworkResult.Success(response.body()?.data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.home_context_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getPrayerTimes(date: String? = null): Flow<NetworkResult< com.sultanagung1.sista.data.model.PrayerTimesResponse?>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.studentApi.getPrayerTimes(date)
            if (response.isSuccessful) {
                val data = response.body()?.data
                val snapshot = data?.let { WidgetSnapshots.prayerTimes(it, DateUtils.nowMillis()) }
                widgetSnapshots?.update { it.copy(prayerTimes = snapshot) }
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.schedule_load_failed), response.code()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)
}

class AttendanceRepository(
    private val apiClient: ApiClient,
) {

    fun getAttendanceHistory(): Flow<NetworkResult<List<AttendanceHistoryItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.attendanceApi.getAttendanceHistory()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(response.body()?.message ?: "Gagal memuat riwayat presensi", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)
}

class CbtRepository(private val apiClient: ApiClient, private val messages: FallbackMessages) {

    fun getExams(): Flow<NetworkResult<List<CbtExamItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getExams()
            val body = response.body()
            if (response.isSuccessful && body?.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.cbt_exams_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    /** The questions and this student's clock ([CbtExamMeta.remainingSeconds]). */
    fun getExamQuestions(examId: Long): Flow<NetworkResult<CbtExamQuestionsResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getExamQuestions(examId)
            val body = response.body()
            if (response.isSuccessful && body?.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.cbt_questions_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * A failure without an HTTP code means the request never reached the
     * server; CbtViewModel queues those for replay instead of losing the answers.
     */
    fun submitExam(request: CbtSubmitRequest): Flow<NetworkResult<CbtSubmitResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.submitExam(request.examId, request)
            val body = response.body()
            if (response.isSuccessful && body?.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.cbt_submit_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    // === CBT Enterprise Maximization ===

    fun getEncryptedPayload(examId: Long): Flow<NetworkResult<Map<String, Any>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getEncryptedPayload(examId)
            if (response.isSuccessful && response.body() != null) {
                emit(NetworkResult.Success(response.body()!!))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.cbt_payload_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getDecryptionKey(examId: Long): Flow<NetworkResult<Map<String, Any>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getDecryptionKey(examId)
            if (response.isSuccessful && response.body() != null) {
                emit(NetworkResult.Success(response.body()!!))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.cbt_payload_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun microSyncAnswers(examId: Long, answers: Map<String, String>): Flow<NetworkResult<Map<String, Any>>> = flow {
        try {
            val response = apiClient.cbtApi.microSyncAnswers(examId, CbtMicroSyncRequest(answers))
            if (response.isSuccessful && response.body() != null) {
                emit(NetworkResult.Success(response.body()!!))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.cbt_sync_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    // === Token Validation & Force Close ===

    /**
     * A refused token comes back as an error with the server's reason (wrong
     * token, expired, another class, already finished, locked...), never a
     * generic "invalid token". Token gating is a server-side authority check:
     * a client-guessed token is never accepted when the server is unreachable.
     */
    fun validateExamToken(examId: Long, token: String): Flow<NetworkResult<CbtTokenValidationResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.validateExamToken(examId, CbtTokenValidationRequest(token))
            val body = response.body()
            val data = body?.data
            if (response.isSuccessful && data != null && data.valid) {
                emit(NetworkResult.Success(data))
            } else {
                val refused = data?.message?.takeIf { it.isNotBlank() } ?: body?.message
                emit(NetworkResult.Error(refused ?: messages.failure(response, R.string.cbt_token_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getTeacherProctorExams(): Flow<NetworkResult<List<TeacherCbtExamItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getTeacherProctorExams()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.proctor_exams_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getProctorToken(examId: Long): Flow<NetworkResult<CbtTokenInfoResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getProctorToken(examId)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.proctor_token_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun regenerateProctorToken(examId: Long): Flow<NetworkResult<CbtTokenInfoResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.regenerateProctorToken(examId)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.proctor_token_renew_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun resetStudentAttempt(examId: Long, studentId: Long): Flow<NetworkResult<CbtResetStudentData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.resetStudentAttempt(examId, CbtResetStudentRequest(studentId))
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.proctor_reset_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    /** Students the anti-cheat locked out of [examId], for the operator to let back in. */
    fun getLockedStudents(examId: Long): Flow<NetworkResult<List<LockedExamStudent>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.getLockedStudents(examId)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.proctor_locked_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    // === Teacher manual exam authoring (ApiTeacherController) ===

    fun createTeacherExam(request: TeacherCreateExamRequest): Flow<NetworkResult<TeacherCreatedExam>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.cbtApi.createTeacherExam(request)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.exam_publish_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun uploadExamImage(attachment: CbtImageAttachment): Flow<NetworkResult<CbtQuestionImageUpload>> = flow {
        emit(NetworkResult.Loading)
        try {
            val part = MultipartBody.Part.createFormData(
                "image",
                attachment.fileName,
                attachment.bytes.toRequestBody(attachment.mimeType.toMediaTypeOrNull())
            )
            val response = apiClient.cbtApi.uploadExamImage(part)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.exam_image_upload_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    /** The server's own words for a failed [response], else the app's text for its status in the user's language. */
    private fun failureOf(response: retrofit2.Response<*>, envelopeMessage: String?, @androidx.annotation.StringRes fallback: Int): String =
        describeServerError(response.code(), response.errorBody()?.string(), envelopeMessage)
            ?: messages.get(
                when (response.code()) {
                    401 -> R.string.error_session_expired
                    403 -> R.string.error_forbidden
                    413 -> R.string.error_file_too_large
                    else -> fallback
                },
                response.code(),
            )

    companion object {
        /** Laravel's untranslated default for a failed authorization. */
        private const val LARAVEL_UNAUTHORIZED = "This action is unauthorized."

        /**
         * What the server said about a non-2xx response, or null when it said
         * nothing a user can read. A 422 from `$request->validate()` is
         * `{message, errors: {field: [...]}}`, where `message` only carries the
         * FIRST error, so every distinct error line is surfaced, letting a
         * teacher fix a long exam form in one pass. The server writes them in
         * the user's language (Accept-Language).
         */
        fun describeServerError(code: Int, errorBody: String?, envelopeMessage: String?): String? {
            val json = errorBody?.takeIf { it.isNotBlank() }?.let {
                runCatching { com.google.gson.JsonParser.parseString(it).asJsonObject }.getOrNull()
            }
            val fieldErrors = json?.get("errors")
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
                ?.entrySet()
                ?.flatMap { entry ->
                    val value = entry.value
                    if (value.isJsonArray) value.asJsonArray.mapNotNull { e -> e.takeIf { it.isJsonPrimitive }?.asString } else emptyList()
                }
                ?.distinct()
                .orEmpty()
            if (fieldErrors.isNotEmpty()) return fieldErrors.joinToString("\n")

            val serverMessage = envelopeMessage
                ?: json?.get("message")?.takeIf { it.isJsonPrimitive }?.asString
            return when (code) {
                // A session error or a file the web server refused never has a readable body.
                401, 413 -> null
                else -> serverMessage?.takeIf { it.isNotBlank() && it != LARAVEL_UNAUTHORIZED }
            }
        }
    }

    fun forceCloseExam(examId: Long, reason: String, answersSnapshot: Map<String, String>): Flow<NetworkResult<CbtForceCloseResponse>> = flow {
        try {
            val response = apiClient.cbtApi.forceCloseExam(examId, CbtForceCloseRequest(reason, answersSnapshot))
            if (response.isSuccessful && response.body() != null) {
                emit(NetworkResult.Success(CbtForceCloseResponse(
                    status = "force_closed",
                    answersSaved = true,
                    forceCloseReason = reason
                )))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.cbt_report_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * fire-and-forget liveness ping while an exam is active - a
     * dropped heartbeat is not itself a violation (network blip, brief
     * background), so failures are swallowed rather than surfaced as an
     * error the student would need to dismiss.
     */
    suspend fun sendHeartbeat(examId: Long) {
        try {
            apiClient.cbtApi.sendHeartbeat(examId)
        } catch (e: Exception) {
            // Best-effort - next tick retries.
        }
    }

    /**
     * Reports a client-detected anti-cheat violation (screenshot attempt,
     * root/emulator/USB-debug detected, window focus lost) to the backend so
     * it reaches the proctor's live dashboard in real time via
     * StudentCheatedEvent - CbtAntiCheatEngine only tracked these locally
     * before, so a proctor never saw anything short of an app-minimize/
     * split-screen (which already goes through forceCloseExam()).
     */
    fun logViolation(examId: Long, type: String): Flow<NetworkResult<Boolean>> = flow {
        try {
            val response = apiClient.cbtApi.logViolation(examId, type)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!["data"] as? Map<*, *>
                val isBlocked = data?.get("is_blocked") as? Boolean ?: false
                emit(NetworkResult.Success(isBlocked))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.cbt_report_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)
}

/**
 * Real teacher/guru data - no fallback of any kind. "Today's schedule" and
 * "recent journals" are intentionally NOT owned here; they come from
 * [TeachingJournalRepository] (teacher/schedule, teacher/journals), which
 * TeacherViewModel composes alongside these calls instead of duplicating them.
 */
class TeacherRepository(private val apiClient: ApiClient, private val messages: FallbackMessages) {

    fun getClasses(): Flow<NetworkResult<List<TeacherClassSummary>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.teacherApi.getTeacherClasses()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                emit(NetworkResult.Success(body.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.teacher_classes_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getClassStudents(classroomId: Long): Flow<NetworkResult<List<TeacherClassStudent>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.teacherApi.getClassStudents(classroomId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                emit(NetworkResult.Success(body.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.class_students_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun submitClassAttendance(request: SubmitClassAttendanceRequest): Flow<NetworkResult<AttendanceRecordedResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.teacherApi.submitClassAttendance(request)
            val body = response.body()
            val data = body?.data
            if (response.isSuccessful && body?.success == true && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(body?.message ?: messages.failure(response, R.string.class_attendance_save_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)
}

class ParentRepository(
    private val apiClient: ApiClient,
    private val widgetSnapshots: WidgetSnapshotStore? = null
) {

    fun getChildren(): Flow<NetworkResult<List<ParentChildItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentApi.getChildren()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                emit(NetworkResult.Success(body.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(body?.message ?: "Gagal memuat daftar anak", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan jaringan"))
        }
    }.flowOn(Dispatchers.IO)

    fun getChildSummary(uuid: String): Flow<NetworkResult<ChildSummaryResponse>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentApi.getChildSummary(uuid)
            val body = response.body()
            val data = body?.data
            if (response.isSuccessful && body?.success == true && data != null) {
                // The widgets follow the child the parent last opened here.
                widgetSnapshots?.update { it.withBilling(WidgetSnapshots.childBilling(uuid, data, DateUtils.nowMillis())) }
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(body?.message ?: "Gagal memuat rangkuman anak", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan jaringan"))
        }
    }.flowOn(Dispatchers.IO)

    fun getChildAttendanceHistory(uuid: String): Flow<NetworkResult<List<ChildAttendanceLog>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentApi.getChildAttendanceHistory(uuid)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                emit(NetworkResult.Success(body.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(body?.message ?: "Gagal memuat riwayat presensi anak", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan jaringan"))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Today's lessons of the child and the per-lesson QR attendance. Only the
     * attendance widget reads it, so it is stored there and nothing is emitted:
     * a failure leaves the widget's last snapshot (with its "updated at") as is.
     */
    suspend fun refreshChildLessonAttendance(uuid: String) {
        withContext(Dispatchers.IO) {
            try {
                val response = apiClient.parentApi.getChildLessonAttendance(uuid)
                val day = response.body()?.takeIf { response.isSuccessful && it.success }?.data ?: return@withContext
                widgetSnapshots?.update { it.withLessonAttendance(WidgetSnapshots.lessonAttendance(uuid, day, DateUtils.nowMillis())) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline or refused: keep what the widget already shows.
            }
        }
    }

    fun getChildGrades(uuid: String): Flow<NetworkResult<List<ChildGradeItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentApi.getChildGrades(uuid)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                emit(NetworkResult.Success(body.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(body?.message ?: "Gagal memuat nilai anak", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan jaringan"))
        }
    }.flowOn(Dispatchers.IO)

    fun getChildFeed(childUuid: String): Flow<NetworkResult<List<ChildActivityEvent>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentExperienceApi.getChildFeed(childUuid)
            if (response.isSuccessful) {
                emit(NetworkResult.Success(response.body()?.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(response.message().ifBlank { "Gagal memuat aktivitas anak" }, response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan koneksi saat memuat aktivitas anak"))
        }
    }.flowOn(Dispatchers.IO)

    fun getWeeklyDigest(childUuid: String): Flow<NetworkResult<WeeklyDigest?>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentExperienceApi.getWeeklyDigest(childUuid)
            if (response.isSuccessful) {
                emit(NetworkResult.Success(response.body()?.data))
            } else {
                emit(NetworkResult.Error(response.message().ifBlank { "Gagal memuat ringkasan mingguan" }, response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan koneksi saat memuat ringkasan mingguan"))
        }
    }.flowOn(Dispatchers.IO)

    fun getChildComparison(childUuid: String): Flow<NetworkResult<List<ChildVsClassComparison>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.parentExperienceApi.getChildComparison(childUuid)
            if (response.isSuccessful) {
                emit(NetworkResult.Success(response.body()?.data.orEmpty()))
            } else {
                emit(NetworkResult.Error(response.message().ifBlank { "Gagal memuat perbandingan nilai anak" }, response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Terjadi kesalahan koneksi saat memuat perbandingan nilai anak"))
        }
    }.flowOn(Dispatchers.IO)
}

class AdminRepository(
    private val apiClient: ApiClient,
    private val messages: FallbackMessages? = null,
) {

    private fun failMessage(response: Response<*>, resId: Int, fallback: String): String =
        messages?.failure(response, resId)
            ?: serverMessageOf(response.errorBody()?.string())
            ?: fallback

    private fun connMessage(e: Exception): String =
        messages?.connection(e) ?: (e.localizedMessage ?: "Koneksi terputus.")

    fun getDashboard(): Flow<NetworkResult<AdminDashboardData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.adminApi.getAdminDashboard()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(failMessage(response, R.string.admin_dashboard_load_failed, "Gagal memuat dashboard eksekutif"), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    // Real KPI aggregation (SPP ratio per cohort, CBT server usage, teacher attendance rate).
    fun getSchoolKpi(): Flow<NetworkResult<SchoolKpiSummary>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.adminApi.getSchoolKpi()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(failMessage(response, R.string.admin_kpi_load_failed, "Gagal memuat KPI sekolah"), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getUnifiedPendingApprovals(module: String? = null): Flow<NetworkResult<UnifiedApprovalInboxData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.adminApi.getUnifiedPendingApprovals(module)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(failMessage(response, R.string.approvals_load_failed, "Gagal memuat kotak masuk persetujuan"), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    // Unified cross-module pending approvals (`GET /api/v1/approvals/pending`, including
    // graduation_approval and mutation_approval), with fallback to `mobile/admin/approvals`.
    fun getPendingApprovals(): Flow<NetworkResult<List<PendingApprovalItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val unifiedResponse = runCatching { apiClient.adminApi.getUnifiedPendingApprovals() }.getOrNull()
            val unifiedData = unifiedResponse?.body()?.data
            if (unifiedResponse != null && unifiedResponse.isSuccessful && unifiedData != null) {
                val mapped = unifiedData.items.map { item ->
                    PendingApprovalItem(
                        id = item.modelId,
                        typeName = item.title.ifBlank { item.moduleLabel },
                        requesterName = item.requesterName,
                        notes = item.subtitle,
                        dueAt = item.dueAt,
                        isOverdue = item.isOverdue,
                        createdAt = item.submittedAt,
                        urgency = item.urgency,
                        moduleGroup = item.moduleGroup,
                        modelType = item.modelType.ifBlank { "WorkflowRequest" },
                        canDecideInline = item.canDecideInline && item.modelType == "WorkflowRequest",
                    )
                }
                emit(NetworkResult.Success(mapped))
                return@flow
            }

            val response = apiClient.adminApi.getPendingApprovals()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(failMessage(response, R.string.approvals_load_failed, "Gagal memuat daftar persetujuan"), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Decides the current step of a workflow request through POST approvals/{id}/action
     * (available to all authorized staff, vice principals, delegates, and leadership roles).
     * Falls back to legacy mobile/admin/approvals/{id}/action only on HTTP 404.
     */
    fun processApproval(id: String, action: String, notes: String? = null): Flow<NetworkResult<String>> = flow {
        emit(NetworkResult.Loading)
        try {
            val cleanNotes = notes?.takeIf { it.isNotBlank() }
            val unifiedResponse = apiClient.adminApi.processUnifiedApproval(
                id,
                ApprovalDecisionRequest(action = action, notes = cleanNotes),
            )
            if (unifiedResponse.isSuccessful) {
                val serverMsg = unifiedResponse.body()?.message?.takeIf { it.isNotBlank() }
                emit(NetworkResult.Success(serverMsg ?: defaultApprovalDoneMessage(action)))
                return@flow
            }
            if (unifiedResponse.code() != 404) {
                emit(NetworkResult.Error(
                    failMessage(unifiedResponse, R.string.approval_decision_failed, "Gagal memproses persetujuan (Kode: ${unifiedResponse.code()})."),
                    unifiedResponse.code(),
                ))
                return@flow
            }

            val legacyResponse = apiClient.adminApi.processApproval(id, action, cleanNotes)
            if (legacyResponse.isSuccessful) {
                val serverMsg = (legacyResponse.body()?.get("message") as? String)?.takeIf { it.isNotBlank() }
                emit(NetworkResult.Success(serverMsg ?: defaultApprovalDoneMessage(action)))
            } else {
                emit(NetworkResult.Error(
                    failMessage(legacyResponse, R.string.approval_decision_failed, "Gagal memproses persetujuan (Kode: ${legacyResponse.code()})."),
                    legacyResponse.code(),
                ))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    private fun defaultApprovalDoneMessage(action: String): String = when (action.lowercase()) {
        "approve" -> messages?.get(R.string.approval_approved_done) ?: "Pengajuan disetujui."
        "revise" -> messages?.get(R.string.approval_revised_done) ?: "Pengajuan dikembalikan untuk direvisi."
        else -> messages?.get(R.string.approval_rejected_done) ?: "Pengajuan ditolak."
    }

    // "Tombol Siaran Darurat"
    fun broadcastEmergency(title: String, message: String, location: String?): Flow<NetworkResult<EmergencyBroadcastData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.adminApi.broadcastEmergency(EmergencyBroadcastRequest(title, message, location))
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(failMessage(response, R.string.emergency_broadcast_failed, "Gagal mengirim siaran darurat."), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connMessage(e)))
        }
    }.flowOn(Dispatchers.IO)
}

/**
 * NOTE ON BACKEND STATE: the backend has no "conversation" entity - both
 * sides of a parent<->teacher thread read/write the same flat ParentMessage
 * log, exposed via two symmetric endpoint pairs (parent/messages,
 * teacher/messages) so each role only ever sees the recipient set its own
 * role middleware allows. This repository picks the pair based on the
 * logged-in user's role and groups the flat log into conversations
 * client-side either way.
 */
class ChatRepository(
    private val apiClient: ApiClient,
    private val sessionManager: SessionManager
) {

    private suspend fun myUserId(): String = sessionManager.userIdFlow.first().orEmpty()

    private suspend fun isTeacherRole(): Boolean {
        val role = sessionManager.userRoleFlow.first().orEmpty()
        return role.equals("guru", true) || role.equals("teacher", true) || role.equals("bk", true)
    }

    private suspend fun fetchMessages(): Response<com.sultanagung1.sista.core.network.ApiEnvelope<List<ParentMessageDto>>> =
        if (isTeacherRole()) apiClient.chatApi.getTeacherMessages() else apiClient.chatApi.getParentMessages()

    fun getConversations(): Flow<NetworkResult<List<ConversationItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val myId = myUserId()
            val response = fetchMessages()
            val messages = response.body()?.data
            if (response.isSuccessful && messages != null) {
                // Backend orders by latest() - groupBy preserves scan order, so each
                // group's key first appears at its own most recent message, which
                // means the resulting groups are already ordered newest-first.
                val conversations = messages
                    .groupBy { conversationKey(it, myId) }
                    .map { (key, groupMessages) ->
                        val latest = groupMessages.first()
                        val isRecipientMe = latest.recipientId == myId
                        ConversationItem(
                            id = key,
                            recipientId = if (isRecipientMe) latest.senderId else latest.recipientId,
                            recipientName = if (isRecipientMe) latest.senderName else latest.recipientName,
                            recipientRole = if (isRecipientMe) latest.senderRole else latest.recipientRole,
                            studentId = latest.studentId,
                            studentUuid = latest.studentUuid.orEmpty(),
                            lastMessage = latest.message.ifBlank {
                                when (latest.attachmentType) {
                                    "pdf" -> "Dokumen PDF"
                                    "image" -> "Gambar"
                                    else -> ""
                                }
                            },
                            lastMessageTime = latest.createdAtHuman ?: latest.createdAt.orEmpty(),
                            unreadCount = groupMessages.count { it.recipientId == myId && !it.isRead },
                            isOnline = false
                        )
                    }
                emit(NetworkResult.Success(conversations))
            } else {
                emit(NetworkResult.Error(response.body()?.message ?: "Gagal memuat daftar percakapan (Kode: ${response.code()}).", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)

    /** conversationId is the synthetic "{otherPartyId}_{studentId}" key from getConversations(). */
    fun getMessages(conversationId: String): Flow<NetworkResult<List<ChatMessage>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val myId = myUserId()
            val response = fetchMessages()
            val messages = response.body()?.data
            if (response.isSuccessful && messages != null) {
                val thread = messages
                    .filter { conversationKey(it, myId) == conversationId }
                    .sortedBy { it.createdAt }
                    .map { it.toChatMessage(conversationId, myId) }
                emit(NetworkResult.Success(thread))
            } else {
                emit(NetworkResult.Error(response.body()?.message ?: "Gagal memuat pesan (Kode: ${response.code()}).", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * recipientId is only meaningful for the parent side of the API (the
     * backend needs to know which teacher to notify); a teacher/BK reply
     * derives its recipient server-side from the student's registered
     * parent_id, so recipientId is ignored on that path. [attachment], when
     * present, is uploaded as a real multipart file - the server stores it
     * and returns a real attachment_url, not a magic string in the message
     * text.
     */
    fun sendMessage(
        recipientId: String,
        studentUuid: String,
        text: String,
        attachment: ChatAttachment? = null
    ): Flow<NetworkResult<ChatMessage>> = flow {
        emit(NetworkResult.Loading)
        try {
            val myId = myUserId()
            val messagePart = text.toRequestBody("text/plain".toMediaTypeOrNull())
            val studentUuidPart = studentUuid.toRequestBody("text/plain".toMediaTypeOrNull())
            val attachmentPart = attachment?.let {
                MultipartBody.Part.createFormData(
                    "attachment", it.fileName, it.bytes.toRequestBody(it.mimeType.toMediaTypeOrNull())
                )
            }
            val response = if (isTeacherRole()) {
                apiClient.chatApi.sendTeacherMessage(studentUuidPart, messagePart, attachmentPart)
            } else {
                val recipientPart = recipientId.toRequestBody("text/plain".toMediaTypeOrNull())
                apiClient.chatApi.sendParentMessage(recipientPart, studentUuidPart, messagePart, attachmentPart)
            }
            val sent = response.body()?.data
            if (response.isSuccessful && sent != null) {
                emit(NetworkResult.Success(sent.toChatMessage(conversationKey(sent, myId), myId)))
            } else {
                emit(NetworkResult.Error(response.body()?.message ?: "Gagal mengirim pesan (Kode: ${response.code()}).", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)

    /** Real: GET evaluations/teachers, the only endpoint returning actual guru/bk id+name pairs. */
    fun getTeacherDirectory(): Flow<NetworkResult<List<TeacherDirectoryItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.chatApi.getTeacherDirectory()
            if (response.isSuccessful && response.body() != null) {
                emit(NetworkResult.Success(response.body()!!))
            } else {
                emit(NetworkResult.Error("Gagal memuat daftar guru (Kode: ${response.code()}).", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)

    private fun conversationKey(m: ParentMessageDto, myId: String): String {
        val otherPartyId = if (m.senderId == myId) m.recipientId else m.senderId
        return "${otherPartyId}_${m.studentId}"
    }

    private fun ParentMessageDto.toChatMessage(conversationId: String, myId: String) = ChatMessage(
        id = id,
        conversationId = conversationId,
        studentId = studentId,
        senderId = senderId,
        senderName = senderName,
        text = message,
        timestamp = createdAtHuman ?: createdAt.orEmpty(),
        isMe = senderId == myId,
        status = if (isRead) "read" else "sent",
        attachmentUrl = attachmentUrl,
        attachmentType = attachmentType
    )
}

class NotificationRepository(private val apiClient: ApiClient) {

    fun registerDeviceToken(deviceId: String, fcmToken: String): Flow<NetworkResult<Boolean>> = flow {
        emit(NetworkResult.Loading)
        try {
            val req = DeviceTokenRegisterRequest(deviceId = deviceId, fcmToken = fcmToken)
            val response = apiClient.notificationApi.registerDevice(req)
            if (response.isSuccessful) {
                emit(NetworkResult.Success(true))
            } else {
                // A failed registration must surface as a failure - silently
                // claiming success here previously meant a device could go
                // an entire app lifetime never actually reachable by push
                // notifications, with no way to notice or retry.
                emit(NetworkResult.Error("Gagal mendaftarkan perangkat untuk notifikasi push (Kode: ${response.code()}).", response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus saat mendaftarkan perangkat."))
        }
    }.flowOn(Dispatchers.IO)

    /** Announcements meant for this account, pinned first. */
    fun getAnnouncements(category: String? = null): Flow<NetworkResult<List<AnnouncementItem>>> =
        enveloped("pengumuman") { apiClient.notificationApi.getAnnouncements(category) }

    /** Opening one records it as read on the server. */
    fun getAnnouncementDetail(id: String): Flow<NetworkResult<AnnouncementItem>> =
        enveloped("pengumuman") { apiClient.notificationApi.getAnnouncementDetail(id) }

    /** Confirms reading an announcement that asks for it. */
    fun acknowledgeAnnouncement(id: String): Flow<NetworkResult<AnnouncementItem>> =
        enveloped("konfirmasi pengumuman") { apiClient.notificationApi.acknowledgeAnnouncement(id) }

    fun getNotifications(): Flow<NetworkResult<List<NotificationItem>>> =
        enveloped("notifikasi") { apiClient.notificationApi.getNotifications() }

    /** For the bell on every home. */
    fun getUnreadCount(): Flow<NetworkResult<Int>> =
        enveloped("jumlah notifikasi") { apiClient.notificationApi.getUnreadCount() }.mapSuccess { it.count }

    fun markNotificationRead(id: String): Flow<NetworkResult<NotificationItem>> =
        enveloped("notifikasi") { apiClient.notificationApi.markNotificationRead(id) }

    fun markAllNotificationsRead(): Flow<NetworkResult<Int>> =
        enveloped("notifikasi") { apiClient.notificationApi.markAllNotificationsRead() }.mapSuccess { it["updated"] ?: 0 }

    /** Succeeds with Unit: the server sends no body worth keeping. */
    fun deleteNotification(id: String): Flow<NetworkResult<Unit>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.notificationApi.deleteNotification(id)
            if (response.isSuccessful) emit(NetworkResult.Success(Unit)) else emit(errorOf(response, "notifikasi"))
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)

    private fun <T : Any> enveloped(what: String, call: suspend () -> Response<ApiEnvelope<T>>): Flow<NetworkResult<T>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = call()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) emit(NetworkResult.Success(data)) else emit(errorOf(response, what))
        } catch (e: Exception) {
            emit(NetworkResult.Error(e.localizedMessage ?: "Koneksi terputus."))
        }
    }.flowOn(Dispatchers.IO)

    private fun errorOf(response: Response<*>, what: String): NetworkResult.Error {
        val message = serverMessageOf(response.errorBody()?.string())
            ?: if (response.code() == 404) "Data $what tidak ditemukan." else "Data $what belum bisa dimuat (kode ${response.code()})."
        return NetworkResult.Error(message, response.code())
    }

    private fun <T, R> Flow<NetworkResult<T>>.mapSuccess(transform: (T) -> R): Flow<NetworkResult<R>> = map { result ->
        when (result) {
            is NetworkResult.Success -> NetworkResult.Success(transform(result.data))
            is NetworkResult.Error -> result
            is NetworkResult.Loading -> result
        }
    }
}
