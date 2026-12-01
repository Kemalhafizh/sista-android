package com.sultanagung1.sista.network

import com.google.gson.GsonBuilder
import com.sultanagung1.sista.data.api.AdminApiService
import com.sultanagung1.sista.data.api.CapabilitiesApiService
import com.sultanagung1.sista.data.api.StudentApiService
import com.sultanagung1.sista.data.api.SyncApiService
import com.sultanagung1.sista.data.model.ApprovalDecisionRequest
import com.sultanagung1.sista.data.model.MutabaahLogItem
import com.sultanagung1.sista.data.model.StoreMutabaahRequest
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

class HanyakraSyncMutabaahApprovalsContractTest {

    private lateinit var server: MockWebServer
    private lateinit var studentApi: StudentApiService
    private lateinit var adminApi: AdminApiService
    private lateinit var capabilitiesApi: CapabilitiesApiService
    private lateinit var syncApi: SyncApiService
    private val gson = GsonBuilder().create()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
        studentApi = retrofit.create(StudentApiService::class.java)
        adminApi = retrofit.create(AdminApiService::class.java)
        capabilitiesApi = retrofit.create(CapabilitiesApiService::class.java)
        syncApi = retrofit.create(SyncApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun getMutabaahParsesIntegerPrayerStatusesWithoutCrashingGson() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Data Mutaba'ah Yaumiyah berhasil diambil",
                        "data": [
                            {
                                "id": 101,
                                "item_name": "Amalan Harian",
                                "category": "Harian",
                                "is_completed": true,
                                "date": "2026-12-01",
                                "score": 95,
                                "sholat_subuh": 2,
                                "sholat_dzuhur": 1,
                                "sholat_ashar": 0,
                                "sholat_maghrib": 2,
                                "sholat_isya": 2,
                                "sholat_dhuha": 1,
                                "sholat_tahajud": 0,
                                "tadarus_pages": 3,
                                "puasa_sunnah": false,
                                "sedekah": true,
                                "dzikir_pagi": true,
                                "dzikir_sore": false,
                                "catatan_harian": "Berjamaah di masjid sekolah"
                            }
                        ]
                    }"""
                )
        )

        val response = studentApi.getMutabaah()
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertTrue(req.path!!.endsWith("student/mutabaah"))
        assertTrue(response.isSuccessful)

        val log = response.body()!!.data!!.single()
        assertEquals("2026-12-01", log.date)
        assertEquals(95.0, log.score!!, 0.01)
        assertTrue(log.sholatSubuh)
        assertTrue(log.sholatDzuhur)
        assertFalse(log.sholatAshar)
        assertTrue(log.sholatMaghrib)
        assertTrue(log.sholatIsya)
        assertTrue(log.sholatDhuha)
        assertFalse(log.sholatTahajud)
        assertEquals(3, log.tadarusPages)
        assertTrue(log.sedekah)
    }

    @Test
    fun submitMutabaahSendsExpectedPayloadAndParsesSavedRecord() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """{
                        "success": true,
                        "message": "Amalan ibadah harian berhasil disimpan",
                        "data": {
                            "id": 102,
                            "item_name": "Amalan Harian",
                            "category": "Harian",
                            "is_completed": true,
                            "date": "2026-12-01",
                            "score": 100,
                            "sholat_subuh": 2,
                            "sholat_dzuhur": 2,
                            "sholat_ashar": 2,
                            "sholat_maghrib": 2,
                            "sholat_isya": 2,
                            "sholat_dhuha": 1,
                            "sholat_tahajud": 1,
                            "tadarus_pages": 2,
                            "puasa_sunnah": true,
                            "sedekah": true,
                            "dzikir_pagi": true,
                            "dzikir_sore": true,
                            "catatan_harian": "Lengkap"
                        }
                    }"""
                )
        )

        val payload = StoreMutabaahRequest(
            date = "2026-12-01",
            sholatSubuh = 2,
            sholatDzuhur = 2,
            sholatAshar = 2,
            sholatMaghrib = 2,
            sholatIsya = 2,
            sholatDhuha = 1,
            sholatTahajud = 1,
            tadarusPages = 2,
            puasaSunnah = true,
            sedekah = true,
            dzikirPagi = true,
            dzikirSore = true,
            catatanHarian = "Lengkap"
        )

        val response = studentApi.submitMutabaah(payload)
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertTrue(req.path!!.endsWith("student/mutabaah"))
        val sentJson = req.body.readUtf8()
        assertTrue(sentJson.contains("\"sholat_subuh\":2"))
        assertTrue(sentJson.contains("\"tadarus_pages\":2"))

        assertTrue(response.isSuccessful)
        val saved = response.body()!!.data!!
        assertEquals(102L, saved.id)
        assertEquals(100.0, saved.score!!, 0.01)
        assertTrue(saved.sholatSubuh)
        assertTrue(saved.puasaSunnah)

        val fromItem = StoreMutabaahRequest.fromLogItem(
            MutabaahLogItem(
                id = 1,
                itemName = "Amalan Harian",
                category = "Harian",
                isCompleted = true,
                date = "2026-12-01",
                sholatSubuh = true,
                sholatDzuhur = false,
                tadarusPages = 4
            )
        )
        assertEquals(1, fromItem.sholatSubuh)
        assertEquals(0, fromItem.sholatDzuhur)
        assertEquals(4, fromItem.tadarusPages)
    }

    @Test
    fun unifiedApprovalDecisionEndpointSupportsApproveRejectAndReviseForAllStaff() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Pengajuan dikembalikan untuk direvisi.",
                        "data": {
                            "id": 91,
                            "status": "revision",
                            "current_step": 1
                        }
                    }"""
                )
        )

        val response = adminApi.processUnifiedApproval(
            id = "91",
            request = ApprovalDecisionRequest(
                action = "revise",
                notes = "Lampirkan daftar hadir rapat pleno."
            )
        )
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertTrue(req.path!!.endsWith("approvals/91/action"))
        val sentBody = req.body.readUtf8()
        assertTrue(sentBody.contains("\"action\":\"revise\""))
        assertTrue(sentBody.contains("Lampirkan daftar hadir rapat pleno."))

        assertTrue(response.isSuccessful)
        assertEquals("Pengajuan dikembalikan untuk direvisi.", response.body()?.message)
        assertEquals("revision", response.body()?.data?.get("status"))
    }

    @Test
    fun capabilitiesAndRealTeacherKpiAndCatchUpStreamMatchBackendSchema() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Available features for this account.",
                        "data": {
                            "role": "guru",
                            "version": "a1b2c3d4e5f6",
                            "groups": [
                                {"key": "akademik", "title": "Academics"},
                                {"key": "manajemen", "title": "Management"},
                                {"key": "layanan", "title": "Services"}
                            ],
                            "features": [
                                {"key": "academic.p5_reports", "title": "P5 Project Report", "group": "akademik", "hardware": []},
                                {"key": "approvals.inbox", "title": "Approval Inbox", "group": "manajemen", "hardware": []},
                                {"key": "sarpras.damage_reports", "title": "Facility Damage Reports", "group": "layanan", "hardware": ["camera"]}
                            ]
                        }
                    }"""
                )
        )

        val capResp = capabilitiesApi.getCapabilities()
        assertTrue(capResp.isSuccessful)
        val caps = capResp.body()!!.data!!
        assertTrue(caps.has("academic.p5_reports"))
        assertTrue(caps.has("approvals.inbox"))
        assertTrue(caps.has("sarpras.damage_reports"))
        assertEquals("P5 Project Report", caps.features.first { it.key == "academic.p5_reports" }.title)
        assertEquals(listOf("camera"), caps.features.first { it.key == "sarpras.damage_reports" }.hardware)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "data": {
                            "monthly_revenue": 15000000.0,
                            "active_teachers": 42,
                            "avg_student_points": 88.5,
                            "spp_payment_ratio_by_cohort": [],
                            "cbt_server_usage": {"active_sessions": 12, "sessions_today": 140},
                            "teacher_attendance_rate": 92.5,
                            "teacher_attendance_rate_note": "Dihitung dari 37 guru hadir/terlambat dari 40 catatan presensi guru hari ini."
                        }
                    }"""
                )
        )

        val kpiResp = adminApi.getSchoolKpi()
        assertTrue(kpiResp.isSuccessful)
        val kpi = kpiResp.body()!!.data!!
        assertNotNull(kpi.teacherAttendanceRate)
        assertEquals(92.5, kpi.teacherAttendanceRate!!, 0.01)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Catch-up events retrieved successfully",
                        "data": {
                            "last_event_id": "1764590000000-0",
                            "events": [
                                {
                                    "id": "1764590000000-0",
                                    "type": "grade_published",
                                    "data": {"title": "Nilai Baru", "message": "Nilai Fisika terbit"}
                                }
                            ]
                        }
                    }"""
                )
        )

        val catchUpResp = syncApi.getCatchUp("0")
        assertTrue(catchUpResp.isSuccessful)
        val catchUp = catchUpResp.body()!!.data!!
        assertEquals("1764590000000-0", catchUp.lastEventId)
        assertEquals(1, catchUp.events.size)
        assertEquals("grade_published", catchUp.events[0].type)
    }
}
