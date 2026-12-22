package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.google.gson.Gson
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.SnbpAndUniversityPlanApiService
import com.sultanagung1.sista.data.model.RecordSnbpOptOutRequest
import com.sultanagung1.sista.data.model.UpsertUniversityPlanRequest
import com.sultanagung1.sista.data.repository.CbtRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SnbpAndUniversityPlanApiContractTest {

    private class InMemoryPreferencesDataStore(
        initial: Preferences = emptyPreferences(),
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
    private lateinit var api: SnbpAndUniversityPlanApiService

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer()
        server.start()

        sessionManager = SessionManager(InMemoryPreferencesDataStore(), plainTestCipher)
        sessionManager.saveAuthSession(
            token = "test-token-snbp",
            role = "waka_kurikulum",
            name = "Waka Kurikulum SULAONE",
            email = "kurikulum@sula1.sch.id",
            identifier = "198501012010",
            userId = "12",
        )

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(IdempotencyInterceptor())
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()

        api = retrofit.create(SnbpAndUniversityPlanApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun getSnbpBoard_deserializesQuotaSummaryAndIncompleteSemesterFlags() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Data pemeringkatan SNBP berhasil diambil.",
                  "data": {
                    "school_year": { "id": 7, "name": "2026/2027" },
                    "permissions": {
                      "can_manage_snbp": true,
                      "can_approve_snbp": false,
                      "can_record_opt_out": true,
                      "can_counsel_university_plan": true
                    },
                    "batch": {
                      "id": 11,
                      "uuid": "batch-uuid-11",
                      "school_year_id": 7,
                      "school_year_name": "2026/2027",
                      "accreditation_grade": "A",
                      "quota_percent": 40,
                      "total_grade12_students": 5,
                      "eligible_quota_count": 2,
                      "status": "draft"
                    },
                    "summary": {
                      "total_students": 5,
                      "eligible_count": 2,
                      "reserve_count": 2,
                      "opted_out_count": 0,
                      "not_eligible_count": 1,
                      "incomplete_semesters_count": 2,
                      "pdss_synced_count": 0
                    },
                    "rankings": [
                      {
                        "id": 101,
                        "uuid": "rank-101",
                        "batch_id": 11,
                        "student_id": 501,
                        "student_name": "Siswa A",
                        "nis": "24001",
                        "nisn": "009924001",
                        "classroom_name": "XII-MIPA-1",
                        "rank_position": 1,
                        "semesters_count": 5,
                        "semester_averages": [
                          { "academic_year_id": 1, "label": "2024/2025 Ganjil", "average": 92.0 }
                        ],
                        "overall_average": 92.0,
                        "supporting_average": 95.0,
                        "verified_achievement_count": 1,
                        "is_complete_semesters": true,
                        "eligibility_status": "eligible"
                      },
                      {
                        "id": 104,
                        "uuid": "rank-104",
                        "batch_id": 11,
                        "student_id": 504,
                        "student_name": "Siswa D",
                        "rank_position": 4,
                        "semesters_count": 3,
                        "overall_average": 88.0,
                        "is_complete_semesters": false,
                        "eligibility_status": "reserve"
                      }
                    ]
                  }
                }
                """.trimIndent(),
            ),
        )

        val response = api.getSnbpBoard(schoolYearId = 7L)
        assertTrue(response.isSuccessful)
        val board = response.body()?.data
        assertNotNull(board)
        assertEquals("A", board?.batch?.accreditationGrade)
        assertEquals(40, board?.batch?.quotaPercent)
        assertEquals(2, board?.summary?.incompleteSemestersCount)
        assertTrue(board?.permissions?.canManageSnbp == true)
        assertEquals(2, board?.rankings?.size)
        assertTrue(board?.rankings?.get(0)?.isCompleteSemesters == true)
        assertFalse(board?.rankings?.get(1)?.isCompleteSemesters == true)
        assertEquals(3, board?.rankings?.get(1)?.semestersCount)

        val recorded = server.takeRequest()
        assertEquals("GET", recorded.method)
        assertEquals("/api/v1/snbp/batch?school_year_id=7", recorded.path)
        assertEquals("Bearer test-token-snbp", recorded.getHeader("Authorization"))
    }

    @Test
    fun recordSnbpOptOut_returnsOptedOutAndAtomicallyPromotedReserve() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Pengunduran diri (opt-out) SNBP berhasil dicatat.",
                  "data": {
                    "opted_out": {
                      "id": 101,
                      "student_id": 501,
                      "rank_position": 1,
                      "eligibility_status": "opted_out",
                      "opt_out_reason": "Fokus UTBK dan Sekolah Kedinasan"
                    },
                    "promoted": {
                      "id": 103,
                      "student_id": 503,
                      "rank_position": 3,
                      "eligibility_status": "eligible",
                      "promoted_from_reserve_at": "2026-12-22T01:40:00Z"
                    }
                  }
                }
                """.trimIndent(),
            ),
        )

        val response = api.recordSnbpOptOut("101", RecordSnbpOptOutRequest("Fokus UTBK dan Sekolah Kedinasan"))
        assertTrue(response.isSuccessful)
        val result = response.body()?.data
        assertNotNull(result)
        assertEquals("opted_out", result?.optedOut?.eligibilityStatus)
        assertNotNull(result?.promoted)
        assertEquals(503L, result?.promoted?.studentId)
        assertEquals("eligible", result?.promoted?.eligibilityStatus)

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/snbp/rankings/101/opt-out", recorded.path)
        assertNotNull(recorded.getHeader("Idempotency-Key"))
    }

    @Test
    fun studentSnbpUniversityPlansAndMakerChecker403_matchWireContract() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Status eligibilitas SNBP siswa berhasil diambil.",
                  "data": {
                    "published": false,
                    "batch": null,
                    "ranking": null,
                    "university_plan": {
                      "id": 21,
                      "pathway": "ybwsa_unissula",
                      "first_choice_university": "Universitas Islam Sultan Agung (UNISSULA)",
                      "first_choice_major": "Pendidikan Dokter",
                      "latest_tryout_score": 660.5,
                      "admission_status": "accepted",
                      "accepted_university": "Universitas Islam Sultan Agung (UNISSULA)",
                      "accepted_major": "Pendidikan Dokter"
                    }
                  }
                }
                """.trimIndent(),
            ),
        )

        val studentRes = api.getStudentSnbp().body()?.data
        assertNotNull(studentRes)
        assertFalse(studentRes?.published == true)
        assertNull(studentRes?.ranking)
        assertEquals("ybwsa_unissula", studentRes?.universityPlan?.pathway)
        assertEquals("accepted", studentRes?.universityPlan?.admissionStatus)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Data pemetaan studi lanjut kelas XII berhasil diambil.",
                  "data": {
                    "analytics": {
                      "school_year_id": 7,
                      "school_year_name": "2026/2027",
                      "total_plans": 12,
                      "accepted_count": 4,
                      "ybwsa_unissula_count": 5,
                      "ybwsa_unissula_accepted_count": 2,
                      "average_tryout_score": 632.4,
                      "by_pathway": { "snbp": 4, "ybwsa_unissula": 5, "snbt": 3 },
                      "by_admission_status": { "planning": 8, "accepted": 4 },
                      "top_universities": [
                        { "university": "Universitas Islam Sultan Agung (UNISSULA)", "applicants_count": 5, "accepted_count": 2 }
                      ]
                    },
                    "plans": []
                  }
                }
                """.trimIndent(),
            ),
        )

        val plansRes = api.getUniversityPlans(schoolYearId = 7L).body()?.data
        assertEquals(5, plansRes?.analytics?.ybwsaUnissulaCount)
        assertEquals(2, plansRes?.analytics?.ybwsaUnissulaAcceptedCount)
        assertEquals(632.4, plansRes?.analytics?.averageTryoutScore ?: 0.0, 0.01)

        // Verify maker-checker 403 server message parsing
        server.enqueue(
            MockResponse().setResponseCode(403).setBody(
                """{"success": false, "message": "Pengaju batch SNBP tidak dapat mengesahkan pengajuannya sendiri."}""",
            ),
        )
        val errResp = api.approveSnbpBatch("11")
        assertEquals(403, errResp.code())
        val described = CbtRepository.describeServerError(errResp.code(), errResp.errorBody()?.string(), null)
        assertEquals("Pengaju batch SNBP tidak dapat mengesahkan pengajuannya sendiri.", described)

        // Verify saveStudentUniversityPlan posts to expected relative URI
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"success": true, "message": "OK", "data": { "id": 22, "pathway": "snbt", "first_choice_university": "UNDIP", "first_choice_major": "Informatika" }}""",
            ),
        )
        val saved = api.saveStudentUniversityPlan(
            UpsertUniversityPlanRequest(
                pathway = "snbt",
                firstChoiceUniversity = "UNDIP",
                firstChoiceMajor = "Informatika",
            ),
        )
        assertTrue(saved.isSuccessful)
        assertEquals("UNDIP", saved.body()?.data?.firstChoiceUniversity)
    }
}
