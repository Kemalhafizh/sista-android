package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.ClassSessionApiService
import com.sultanagung1.sista.data.api.DutyAndGatePassApiService
import com.sultanagung1.sista.data.model.AssignSubstitutionRequest
import com.sultanagung1.sista.data.model.CreateGatePassRequest
import com.sultanagung1.sista.data.model.GatePassQrScanRequest
import com.sultanagung1.sista.data.model.RecordMorningTardyRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class DutyAndGatePassApiContractTest {

    private class InMemoryPreferencesDataStore(
        initial: Preferences = emptyPreferences()
    ) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private val plainTestCipher = object : TokenCipher {
        override fun encrypt(plainToken: String): String = "enc:$plainToken"
        override fun decrypt(encryptedToken: String): String? =
            encryptedToken.removePrefix("enc:").takeIf { encryptedToken.startsWith("enc:") }
    }

    private lateinit var server: MockWebServer
    private lateinit var sessionManager: SessionManager
    private lateinit var dutyApi: DutyAndGatePassApiService
    private lateinit var classSessionApi: ClassSessionApiService

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer()
        server.start()

        sessionManager = SessionManager(InMemoryPreferencesDataStore(), plainTestCipher)
        sessionManager.saveAuthSession(
            token = "sanctum-token-piket-6a",
            role = "guru",
            name = "Bu Siti Piket",
            email = "siti@sula1.sch.id",
            identifier = "198501012010",
            userId = "42",
        )

        val client = OkHttpClient.Builder()
            .addInterceptor(IdempotencyInterceptor())
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        dutyApi = retrofit.create(DutyAndGatePassApiService::class.java)
        classSessionApi = retrofit.create(ClassSessionApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun dutyBoardDeserializesSummaryPermissionsAndSlots() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Papan operasional piket harian berhasil diambil.",
                      "data": {
                        "date": "2026-10-05",
                        "day_name": "Senin",
                        "day_of_week": 1,
                        "permissions": {
                          "is_on_duty": true,
                          "can_manage_duty": true,
                          "can_manage_schedules": false,
                          "can_review_log": false,
                          "can_verify_gate": true
                        },
                        "summary": {
                          "duty_teacher_count": 2,
                          "teachers_on_leave_count": 1,
                          "unassigned_slots_count": 1,
                          "substitutions_count": 0,
                          "empty_class_count": 1,
                          "active_gate_passes_count": 2,
                          "checked_out_count": 1,
                          "tardy_count": 3
                        },
                        "duty_teachers": [
                          {
                            "id": 10,
                            "school_year_id": 2,
                            "day_of_week": 1,
                            "day_name": "Senin",
                            "user_id": 42,
                            "teacher_name": "Bu Siti Piket",
                            "teacher_email": "siti@sula1.sch.id",
                            "role_type": "koordinator",
                            "is_active": true,
                            "notes": "Piket gerbang pagi"
                          }
                        ],
                        "teachers_on_leave": [],
                        "unassigned_slots": [
                          {
                            "schedule_id": 55,
                            "day": "Senin",
                            "session_start": 1,
                            "session_end": 2,
                            "classroom_id": 8,
                            "classroom_name": "XI-MIPA-1",
                            "subject_id": 12,
                            "subject_name": "Fisika",
                            "teacher_id": 9,
                            "teacher_name": "Pak Ahmad",
                            "leave_request_id": 4,
                            "leave_type": "dinas_luar",
                            "leave_reason": "MGMP Semarang"
                          }
                        ],
                        "overdue_sessions": [],
                        "substitutions": [],
                        "gate_passes": [],
                        "morning_tardies": [],
                        "daily_log": null
                      }
                    }
                    """.trimIndent()
                )
        )

        val response = dutyApi.getDutyBoard(date = "2026-10-05")
        val recorded = server.takeRequest()

        assertEquals("GET", recorded.method)
        assertEquals("/api/v1/piket/board?date=2026-10-05", recorded.path)
        assertEquals("Bearer sanctum-token-piket-6a", recorded.getHeader("Authorization"))
        assertTrue(response.isSuccessful)

        val data = response.body()!!.data!!
        assertEquals("2026-10-05", data.date)
        assertEquals("Senin", data.dayName)
        assertTrue(data.permissions.isOnDuty)
        assertTrue(data.permissions.canManageDuty)
        assertFalse(data.permissions.canReviewLog)
        assertEquals(1, data.summary.unassignedSlotsCount)
        assertEquals(3, data.summary.tardyCount)
        assertEquals(1, data.dutyTeachers.size)
        assertEquals("koordinator", data.dutyTeachers.first().roleType)
        assertEquals(55L, data.unassignedSlots.first().scheduleId)
    }

    @Test
    fun assignSubstitutionAndClassSessionSubstituteFieldsMatchContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Penugasan guru pengganti berhasil ditetapkan.",
                      "data": {
                        "id": 99,
                        "uuid": "sub-uuid-99",
                        "duty_date": "2026-10-05",
                        "schedule_id": 55,
                        "class_session_id": 301,
                        "class_session_status": "scheduled",
                        "classroom_id": 8,
                        "classroom_name": "XI-MIPA-1",
                        "subject_id": 12,
                        "subject_name": "Fisika",
                        "session_start": 1,
                        "session_end": 2,
                        "original_teacher_id": 9,
                        "original_teacher_name": "Pak Ahmad",
                        "substitute_teacher_id": 44,
                        "substitute_teacher_name": "Pak Budi Inval",
                        "mode": "inval_teacher",
                        "status": "assigned",
                        "honor_eligible": true
                      }
                    }
                    """.trimIndent()
                )
        )

        val assignResp = dutyApi.assignSubstitution(
            AssignSubstitutionRequest(
                dutyDate = "2026-10-05",
                scheduleId = 55L,
                mode = "inval_teacher",
                substituteTeacherId = 44L,
                notes = "Latihan soal Bab 3",
            )
        )
        val req1 = server.takeRequest()
        assertEquals("POST", req1.method)
        assertEquals("/api/v1/piket/substitutions", req1.path)
        assertNotNull(req1.getHeader("Idempotency-Key"))
        assertTrue(assignResp.isSuccessful)
        assertEquals(44L, assignResp.body()!!.data!!.substituteTeacherId)
        assertEquals(301L, assignResp.body()!!.data!!.classSessionId)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "OK",
                      "data": [
                        {
                          "id": 301,
                          "uuid": "session-uuid-301",
                          "schedule_id": 55,
                          "subject_name": "Fisika",
                          "classroom_name": "XI-MIPA-1",
                          "teacher_id": 9,
                          "teacher_name": "Pak Ahmad",
                          "substitute_teacher_id": 44,
                          "substitute_teacher_name": "Pak Budi Inval",
                          "substitution_mode": "inval_teacher",
                          "status": "scheduled"
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val sessionsResp = classSessionApi.getTodaySessions()
        val req2 = server.takeRequest()
        assertEquals("/api/v1/teacher/class-sessions/today", req2.path)
        val session = sessionsResp.body()!!.data!!.single()
        assertEquals(44L, session.substituteTeacherId)
        assertEquals("Pak Budi Inval", session.substituteTeacherName)
        assertEquals("inval_teacher", session.substitutionMode)
    }

    @Test
    fun gatePassIssueVerifyExitTardyAndPublicVerifyMatchContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Gate pass siswa berhasil diterbitkan dan disetujui.",
                      "data": {
                        "id": 77,
                        "uuid": "gp-uuid-77",
                        "student_id": 15,
                        "student_name": "Ahmad Fauzan",
                        "classroom_name": "X-1",
                        "pass_date": "2026-10-05",
                        "pass_type": "dispensasi_lomba",
                        "pass_type_label": "Dispensasi Kegiatan / Lomba",
                        "reason": "OSN Biologi",
                        "qr_token": "GP-ABC123-001122334455",
                        "verify_url": "https://sula1.sch.id/verifikasi/gate-pass/GP-ABC123-001122334455",
                        "status": "approved"
                      }
                    }
                    """.trimIndent()
                )
        )

        val created = dutyApi.createGatePass(
            CreateGatePassRequest(
                studentId = 15L,
                passDate = "2026-10-05",
                passType = "dispensasi_lomba",
                reason = "OSN Biologi",
                destination = "Dinas Pendidikan",
            )
        )
        val createReq = server.takeRequest()
        assertEquals("POST", createReq.method)
        assertEquals("/api/v1/piket/gate-passes", createReq.path)
        assertEquals("GP-ABC123-001122334455", created.body()!!.data!!.qrToken)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Siswa terverifikasi keluar gerbang sekolah.",
                      "data": {
                        "id": 77,
                        "uuid": "gp-uuid-77",
                        "student_id": 15,
                        "pass_date": "2026-10-05",
                        "pass_type": "dispensasi_lomba",
                        "reason": "OSN Biologi",
                        "qr_token": "GP-ABC123-001122334455",
                        "status": "checked_out",
                        "actual_out_at": "2026-10-05T07:30:00+07:00"
                      }
                    }
                    """.trimIndent()
                )
        )

        val verifiedOut = dutyApi.verifyGateExit(GatePassQrScanRequest(qrToken = "GP-ABC123-001122334455"))
        val exitReq = server.takeRequest()
        assertEquals("/api/v1/piket/gate-passes/verify-exit", exitReq.path)
        assertEquals("checked_out", verifiedOut.body()!!.data!!.status)

        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Keterlambatan gerbang pagi berhasil dicatat.",
                      "data": {
                        "gate_pass": {
                          "id": 88,
                          "uuid": "gp-uuid-88",
                          "student_id": 15,
                          "pass_date": "2026-10-19",
                          "pass_type": "keterlambatan_masuk",
                          "reason": "Bangun kesiangan",
                          "late_minutes": 20,
                          "qr_token": "GP-TARDY-88",
                          "status": "closed",
                          "discipline_log_id": 501
                        },
                        "monthly_tardy_count": 3,
                        "monthly_threshold": 3,
                        "threshold_reached": true,
                        "discipline_log_created": true
                      }
                    }
                    """.trimIndent()
                )
        )

        val tardyResp = dutyApi.recordMorningTardy(
            RecordMorningTardyRequest(
                studentId = 15L,
                passDate = "2026-10-19",
                lateMinutes = 20,
                reason = "Bangun kesiangan",
            )
        )
        val tardyReq = server.takeRequest()
        assertEquals("/api/v1/piket/tardy", tardyReq.path)
        val tardyData = tardyResp.body()!!.data!!
        assertEquals(3, tardyData.monthlyTardyCount)
        assertTrue(tardyData.thresholdReached)
        assertTrue(tardyData.disciplineLogCreated)
        assertEquals(501L, tardyData.gatePass.disciplineLogId)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Status verifikasi gate pass berhasil diambil.",
                      "data": {
                        "valid": true,
                        "status": "checked_out",
                        "pass_type": "dispensasi_lomba",
                        "pass_type_label": "Dispensasi Kegiatan / Lomba",
                        "pass_date": "2026-10-05",
                        "student_masked_name": "Ah*** Fa****",
                        "classroom_name": "X-1",
                        "approved_by_name": "Bu Siti Piket"
                      }
                    }
                    """.trimIndent()
                )
        )

        val publicResp = dutyApi.verifyGatePassPublic("GP-ABC123-001122334455")
        val pubReq = server.takeRequest()
        assertEquals("/api/v1/gate-pass/verify/GP-ABC123-001122334455", pubReq.path)
        assertTrue(publicResp.body()!!.data!!.valid)
        assertEquals("Ah*** Fa****", publicResp.body()!!.data!!.studentMaskedName)
    }
}
