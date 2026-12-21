package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.BusiAndMentorApiService
import com.sultanagung1.sista.data.model.BusiExceptionInput
import com.sultanagung1.sista.data.model.RecordBusiDailyRequest
import com.sultanagung1.sista.data.model.RecordMentoringLogRequest
import com.sultanagung1.sista.data.model.SubmitMorningCharityRequest
import com.sultanagung1.sista.data.model.VerifyMorningCharityRequest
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

class BusiAndMentorApiContractTest {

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
    private lateinit var busiApi: BusiAndMentorApiService

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer()
        server.start()

        sessionManager = SessionManager(InMemoryPreferencesDataStore(), plainTestCipher)
        sessionManager.saveAuthSession(
            token = "sanctum-token-busi-6b",
            role = "guru",
            name = "Ustadz Hasan",
            email = "hasan@sula1.sch.id",
            identifier = "198702022011",
            userId = "51",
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

        busiApi = retrofit.create(BusiAndMentorApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun busiDailyBoardAndRecordPreserveUzurSyariExemptCounts() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Catatan aktivitas BUSI harian berhasil disimpan.",
                      "data": {
                        "id": 14,
                        "uuid": "busi-uuid-14",
                        "classroom_id": 5,
                        "classroom_name": "XII-MIPA-1",
                        "record_date": "2026-10-08",
                        "activity_type": "sholat_dzuhur",
                        "activity_label": "Sholat Dzuhur Berjamaah",
                        "total_students": 32,
                        "present_count": 28,
                        "exempt_count": 3,
                        "absent_count": 1,
                        "exceptions": [
                          {
                            "id": 101,
                            "student_id": 21,
                            "student_name": "Aisyah Putri",
                            "status": "uzur_syari",
                            "notes": "Berhalangan"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )

        val res = busiApi.recordBusiDaily(
            RecordBusiDailyRequest(
                classroomId = 5L,
                recordDate = "2026-10-08",
                activityType = "sholat_dzuhur",
                exceptions = listOf(BusiExceptionInput(studentId = 21L, status = "uzur_syari", notes = "Berhalangan")),
            )
        )
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/api/v1/busi/daily", req.path)
        assertNotNull(req.getHeader("Idempotency-Key"))
        assertEquals("Bearer sanctum-token-busi-6b", req.getHeader("Authorization"))

        val data = res.body()!!.data!!
        assertEquals(28, data.presentCount)
        assertEquals(3, data.exemptCount)
        assertEquals(1, data.absentCount)
        assertEquals("uzur_syari", data.exceptions.single().status)
    }

    @Test
    fun morningCharityAndPublicSyahadahVerificationMatchContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Setoran Sedekah Pagi kolektif berhasil dicatat.",
                      "data": {
                        "id": 31,
                        "uuid": "spg-uuid-31",
                        "classroom_id": 5,
                        "classroom_name": "XII-MIPA-1",
                        "collection_date": "2026-10-08",
                        "amount": 75000.0,
                        "charity_campaign_id": 3,
                        "status": "submitted",
                        "receipt_number": "SPG-20261008-ABC123"
                      }
                    }
                    """.trimIndent()
                )
        )

        val subRes = busiApi.submitMorningCharity(
            SubmitMorningCharityRequest(
                classroomId = 5L,
                collectionDate = "2026-10-08",
                amount = 75000.0,
                charityCampaignId = 3L,
            )
        )
        assertEquals("/api/v1/busi/morning-charity", server.takeRequest().path)
        assertEquals("SPG-20261008-ABC123", subRes.body()!!.data!!.receiptNumber)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Setoran Sedekah Pagi berhasil diverifikasi.",
                      "data": {
                        "id": 31,
                        "uuid": "spg-uuid-31",
                        "classroom_id": 5,
                        "collection_date": "2026-10-08",
                        "amount": 75000.0,
                        "charity_campaign_id": 3,
                        "charity_donation_id": 88,
                        "status": "deposited",
                        "receipt_number": "SPG-20261008-ABC123"
                      }
                    }
                    """.trimIndent()
                )
        )

        val verRes = busiApi.verifyMorningCharity("31", VerifyMorningCharityRequest(charityCampaignId = 3L))
        assertEquals("/api/v1/busi/morning-charity/31/verify", server.takeRequest().path)
        assertEquals("deposited", verRes.body()!!.data!!.status)
        assertEquals(88L, verRes.body()!!.data!!.charityDonationId)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Status verifikasi Syahadah Keislaman berhasil diambil.",
                      "data": {
                        "valid": true,
                        "status": "passed",
                        "certificate_number": "SYH-SULA1-2026-0001",
                        "school_year_name": "2026/2027",
                        "student_masked_name": "Ai**** Pu***",
                        "classroom_name": "XII-MIPA-1",
                        "tahfidz_juz_achieved": 2.0,
                        "btaq_predicate": "mumtaz",
                        "ibadah_practice_predicate": "jayyid_jiddan",
                        "principal_name": "Dr. H. Ahmad Munir, M.Pd."
                      }
                    }
                    """.trimIndent()
                )
        )

        val syahadah = busiApi.verifySyahadahPublic("SYH-TOKEN-1")
        assertEquals("/api/v1/syahadah/verify/SYH-TOKEN-1", server.takeRequest().path)
        assertTrue(syahadah.body()!!.data!!.valid)
        assertEquals("SYH-SULA1-2026-0001", syahadah.body()!!.data!!.certificateNumber)
    }

    @Test
    fun mentorSummaryAndSevenKasiatLogWithBkEscalationMatchContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Catatan bimbingan Guru Wali berhasil disimpan.",
                      "data": {
                        "id": 91,
                        "uuid": "log-uuid-91",
                        "assignment_id": 12,
                        "student_id": 21,
                        "teacher_id": 51,
                        "session_date": "2026-10-08",
                        "domain": "kesehatan_mental",
                        "habit_scores": {
                          "bangun_pagi": 4,
                          "beribadah": 4,
                          "berolahraga": 3,
                          "makan_sehat": 3,
                          "gemar_belajar": 4,
                          "bermasyarakat": 3,
                          "tidur_cepat": 2
                        },
                        "summary": "Membutuhkan dukungan konselor BK menjelang ujian.",
                        "escalated_to_bk": true,
                        "counseling_session_id": 405,
                        "counseling_session_status": "requested",
                        "visible_to_parent": false
                      }
                    }
                    """.trimIndent()
                )
        )

        val logRes = busiApi.recordMentoringLog(
            RecordMentoringLogRequest(
                studentId = 21L,
                sessionDate = "2026-10-08",
                domain = "kesehatan_mental",
                habitScores = mapOf(
                    "bangun_pagi" to 4,
                    "beribadah" to 4,
                    "berolahraga" to 3,
                    "makan_sehat" to 3,
                    "gemar_belajar" to 4,
                    "bermasyarakat" to 3,
                    "tidur_cepat" to 2,
                ),
                summary = "Membutuhkan dukungan konselor BK menjelang ujian.",
                escalateToBk = true,
            )
        )
        assertEquals("/api/v1/mentor/logs", server.takeRequest().path)
        val log = logRes.body()!!.data!!
        assertTrue(log.escalatedToBk)
        assertFalse(log.visibleToParent)
        assertEquals(405L, log.counselingSessionId)
        assertEquals(4, log.habitScores?.get("bangun_pagi"))

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Ringkasan 360 derajat siswa bimbingan berhasil diambil.",
                      "data": {
                        "student": {
                          "id": 21,
                          "uuid": "stu-uuid-21",
                          "name": "Nadia Salma",
                          "nis": "261021",
                          "classroom_id": 5,
                          "classroom_name": "X-3"
                        },
                        "attendance_last_30_days": {
                          "hadir": 40,
                          "telat": 1,
                          "sakit": 0,
                          "izin": 1,
                          "alpha": 0
                        },
                        "discipline": {
                          "penalty_points": 0,
                          "reward_points": 15
                        },
                        "busi": {
                          "uzur_syari_count": 2,
                          "izin_count": 0,
                          "tidak_hadir_count": 0,
                          "tahfidz_logs_count": 6,
                          "certification_status": "in_progress",
                          "tahfidz_juz_achieved": 1.5
                        },
                        "habit_7_kasiat_averages": {
                          "bangun_pagi": 4.0,
                          "beribadah": 4.0
                        },
                        "mentoring_logs_count": 1,
                        "recent_logs": []
                      }
                    }
                    """.trimIndent()
                )
        )

        val summaryRes = busiApi.getMenteeSummary("21")
        assertEquals("/api/v1/mentor/mentees/21/summary", server.takeRequest().path)
        val summary = summaryRes.body()!!.data!!
        assertEquals(2, summary.busi.uzurSyariCount)
        assertEquals(0, summary.busi.tidakHadirCount)
        assertEquals(4.0, summary.habit7KasiatAverages["bangun_pagi"])
    }
}
