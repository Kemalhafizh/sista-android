package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.google.gson.GsonBuilder
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.AdminApiService
import com.sultanagung1.sista.data.api.DisciplineApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class HanyakraFase4bApiContractTest {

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

    private lateinit var server: MockWebServer
    private lateinit var disciplineApi: DisciplineApiService
    private lateinit var adminApi: AdminApiService
    private val gson = GsonBuilder().create()

    private val plainTestCipher = object : TokenCipher {
        override fun encrypt(plainToken: String): String = "enc:$plainToken"
        override fun decrypt(encryptedToken: String): String? =
            encryptedToken.removePrefix("enc:").takeIf { encryptedToken.startsWith("enc:") }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
        disciplineApi = retrofit.create(DisciplineApiService::class.java)
        adminApi = retrofit.create(AdminApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun disciplineSummaryAndWarningLettersParseDynamicSchoolThresholdsAndCounselingLink() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "data": {
                            "total_points": 35,
                            "status": "SP1 (Pembinaan Tahap 1)",
                            "total_violation_points": 50,
                            "total_reward_points": 15,
                            "total_cases": 3,
                            "thresholds": {
                                "SP1": 30,
                                "SP2": 60,
                                "SP3": 90
                            },
                            "next_warning_level": "SP2",
                            "next_warning_threshold": 60,
                            "last_updated": "2026-11-26 10:15:00",
                            "rules": [],
                            "student": {
                                "uuid": "stu-uuid-1",
                                "name": "Aisyah Putri",
                                "classroom": "XII MIPA 1"
                            }
                        }
                    }"""
                )
        )

        val summaryResp = disciplineApi.getDisciplineSummary("stu-uuid-1")
        val req1 = server.takeRequest()
        assertTrue(req1.path!!.contains("discipline/summary?student_uuid=stu-uuid-1"))
        assertTrue(summaryResp.isSuccessful)

        val summary = summaryResp.body()!!.data!!
        assertEquals(35, summary.totalPoints)
        assertEquals("SP1 (Pembinaan Tahap 1)", summary.status)
        assertEquals(mapOf("SP1" to 30, "SP2" to 60, "SP3" to 90), summary.thresholds)
        assertEquals("SP2", summary.nextWarningLevel)
        assertEquals(60, summary.nextWarningThreshold)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "data": [
                            {
                                "id": 19,
                                "level": "SP1",
                                "point_threshold": 30,
                                "issued_at": "2026-11-26",
                                "issued_by": 7,
                                "counseling_session_id": 44,
                                "parent_notified_at": "2026-11-26T08:00:00Z",
                                "is_signed": false,
                                "signed_at": null,
                                "notes": "Konseling wajib BK dijadwalkan.",
                                "can_sign": true
                            }
                        ]
                    }"""
                )
        )

        val lettersResp = disciplineApi.getWarningLetters("stu-uuid-1")
        assertTrue(lettersResp.isSuccessful)
        val letter = lettersResp.body()!!.data!!.single()
        assertEquals("SP1", letter.level)
        assertEquals(30, letter.pointThreshold)
        assertEquals(7L, letter.issuedBy)
        assertEquals(44L, letter.counselingSessionId)
        assertEquals("2026-11-26T08:00:00Z", letter.parentNotifiedAt)
        assertTrue(letter.canSign)
    }

    @Test
    fun unifiedPendingApprovalsParsesGraduationAndMutationItemsForPrincipal() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "data": {
                            "summary": {
                                "all": 2,
                                "workflow": 2
                            },
                            "items": [
                                {
                                    "module": "workflow",
                                    "module_group": "workflow",
                                    "module_label": "Pengesahan SK Kelulusan Kelas XII",
                                    "title": "Pengesahan SK Kelulusan Kelas XII",
                                    "subtitle": "TA 2026/2027 • 120 lulus, 2 belum lulus • SK: 421.3/SK-LULUS/088/2027",
                                    "requester_name": "Waka Kurikulum",
                                    "submitted_at": "2026-11-26T09:00:00Z",
                                    "due_at": "2026-11-28T09:00:00Z",
                                    "is_overdue": false,
                                    "urgency": "high",
                                    "url": "https://sulaone.sch.id/workflows/91",
                                    "model_type": "WorkflowRequest",
                                    "model_id": 91,
                                    "can_decide_inline": true
                                },
                                {
                                    "module": "workflow",
                                    "module_group": "workflow",
                                    "module_label": "Persetujuan Mutasi Siswa",
                                    "title": "Persetujuan Mutasi Siswa",
                                    "subtitle": "Mutasi Keluar — Fajar Nugroho (XI-2) • SMA Negeri 5 Surabaya",
                                    "requester_name": "Staf TU",
                                    "submitted_at": "2026-11-26T08:30:00Z",
                                    "due_at": null,
                                    "is_overdue": false,
                                    "urgency": "normal",
                                    "url": "https://sulaone.sch.id/workflows/92",
                                    "model_type": "WorkflowRequest",
                                    "model_id": 92,
                                    "can_decide_inline": true
                                }
                            ]
                        }
                    }"""
                )
        )

        val resp = adminApi.getUnifiedPendingApprovals("workflow")
        val req = server.takeRequest()
        assertTrue(req.path!!.endsWith("approvals/pending?module=workflow"))
        assertTrue(resp.isSuccessful)

        val inbox = resp.body()!!.data!!
        assertEquals(2, inbox.summary["all"])
        assertEquals(2, inbox.items.size)

        val graduation = inbox.items[0]
        assertEquals("high", graduation.urgency)
        assertTrue(graduation.subtitle!!.contains("120 lulus, 2 belum lulus"))
        assertEquals("WorkflowRequest", graduation.modelType)
        assertEquals(91L, graduation.modelId)
        assertTrue(graduation.canDecideInline)

        val mutation = inbox.items[1]
        assertTrue(mutation.subtitle!!.contains("Mutasi Keluar — Fajar Nugroho"))
        assertEquals(92L, mutation.modelId)
        assertTrue(mutation.canDecideInline)
    }

    @Test
    fun authInterceptorClearsSessionOnlyOnHttp403AccountInactiveAndPreservesErrorBody() = runBlocking {
        val dataStore = InMemoryPreferencesDataStore()
        val sessionManager = SessionManager(dataStore, plainTestCipher)
        sessionManager.saveAuthSession(
            token = "mutated-student-token",
            role = "siswa",
            name = "Fajar Nugroho",
            email = "fajar@sulaone.sch.id",
            identifier = "260111",
            userId = "55"
        )
        assertTrue(sessionManager.isLoggedInFlow.first())
        assertEquals("mutated-student-token", sessionManager.authTokenFlow.first())

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()

        // 1) Normal role-guard 403 must NOT sign the user out
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"success":false,"code":"FORBIDDEN","message":"Akses ditolak."}""")
        )
        client.newCall(Request.Builder().url(server.url("/api/v1/admin/only")).build()).execute().use { resp ->
            assertEquals(403, resp.code)
        }
        assertTrue(sessionManager.isLoggedInFlow.first())
        assertNotNull(sessionManager.authTokenFlow.first())

        // 2) Fase 4B A6 deactivated account 403 ACCOUNT_INACTIVE clears session while keeping body readable
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"success":false,"code":"ACCOUNT_INACTIVE","message":"Akun siswa telah dinonaktifkan karena mutasi keluar."}""")
        )
        client.newCall(Request.Builder().url(server.url("/api/v1/me/profile")).build()).execute().use { resp ->
            assertEquals(403, resp.code)
            val rawBody = resp.body?.string().orEmpty()
            assertTrue(rawBody.contains("ACCOUNT_INACTIVE"))
        }

        assertFalse(sessionManager.isLoggedInFlow.first())
        assertNull(sessionManager.authTokenFlow.first())
    }
}
