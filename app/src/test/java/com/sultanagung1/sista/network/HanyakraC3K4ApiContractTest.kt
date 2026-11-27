package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.ProfileChangeApiService
import com.sultanagung1.sista.data.api.StudentLeaveApiService
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.LeaveDecisionRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class HanyakraC3K4ApiContractTest {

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
    private lateinit var leaveApi: StudentLeaveApiService
    private lateinit var profileChangeApi: ProfileChangeApiService

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer()
        server.start()

        sessionManager = SessionManager(InMemoryPreferencesDataStore(), plainTestCipher)
        sessionManager.saveAuthSession(
            token = "sanctum-test-token-c3k4",
            role = "orang_tua",
            name = "Hendra Wijaya",
            email = "hendra@wali.sch.id",
            identifier = "081234567890",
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

        leaveApi = retrofit.create(StudentLeaveApiService::class.java)
        profileChangeApi = retrofit.create(ProfileChangeApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun parentLeaveSubmitMultipartAndAutoApprovedSickNoteContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Izin sakit 1 hari otomatis disetujui.",
                      "data": {
                        "id": 91,
                        "uuid": "leave-uuid-91",
                        "student_id": 15,
                        "student_uuid": "student-uuid-15",
                        "student_name": "Nadia Putri",
                        "student_nis": "22114",
                        "classroom_id": 7,
                        "classroom_name": "XI MIPA 2",
                        "type": "sakit",
                        "start_date": "2026-11-27",
                        "end_date": "2026-11-27",
                        "days_count": 1,
                        "reason": "Demam tinggi dan istirahat di rumah",
                        "has_attachment": true,
                        "attachment_url": "https://sulaone.sch.id/api/v1/student-leave-requests/leave-uuid-91/attachment",
                        "status": "auto_approved",
                        "auto_approved": true
                      }
                    }
                    """.trimIndent()
                )
        )

        val textMedia = "text/plain".toMediaTypeOrNull()
        val fields = mapOf(
            "student_uuid" to "student-uuid-15".toRequestBody(textMedia),
            "type" to "sakit".toRequestBody(textMedia),
            "start_date" to "2026-11-27".toRequestBody(textMedia),
            "reason" to "Demam tinggi dan istirahat di rumah".toRequestBody(textMedia),
        )
        val pdfBytes = "%PDF-1.4 surat dokter".toByteArray()
        val attachmentPart = MultipartBody.Part.createFormData(
            "attachment",
            "surat_dokter.pdf",
            pdfBytes.toRequestBody("application/pdf".toMediaTypeOrNull()),
        )

        val response = leaveApi.submitParentLeaveRequest(fields, attachmentPart)
        assertTrue(response.isSuccessful)
        val item = response.body()?.data
        assertNotNull(item)
        assertEquals("leave-uuid-91", item!!.uuid)
        assertEquals("auto_approved", item.status)
        assertTrue(item.autoApproved)
        assertTrue(item.hasAttachment)

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/parent/leave-requests", recorded.path)
        assertEquals("Bearer sanctum-test-token-c3k4", recorded.getHeader("Authorization"))
        assertNotNull(recorded.getHeader(IdempotencyInterceptor.HEADER_IDEMPOTENCY_KEY))
        assertTrue(recorded.getHeader("Content-Type").orEmpty().startsWith("multipart/form-data"))
    }

    @Test
    fun teacherLeaveDecisionAndAuthenticatedPrivateAttachmentDownloadContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Daftar pengajuan izin kelas berhasil diambil.",
                      "data": [
                        {
                          "id": 102,
                          "uuid": "leave-uuid-102",
                          "student_name": "Raka Aditya",
                          "classroom_name": "X-3",
                          "type": "izin",
                          "start_date": "2026-11-28",
                          "end_date": "2026-11-29",
                          "days_count": 2,
                          "reason": "Acara keluarga luar kota",
                          "has_attachment": true,
                          "status": "pending",
                          "escalated_at": "2026-11-28T09:00:00Z"
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Pengajuan izin ditolak.",
                      "data": {
                        "id": 102,
                        "uuid": "leave-uuid-102",
                        "status": "rejected",
                        "decided_by_name": "Siti Rahmawati, S.Pd.",
                        "decision_notes": "Bertepatan dengan jadwal ujian praktik."
                      }
                    }
                    """.trimIndent()
                )
        )
        val rawPdf = "%PDF-1.7 lampiran izin".toByteArray()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/pdf")
                .addHeader("Content-Disposition", "inline; filename=\"izin_raka.pdf\"")
                .setBody(Buffer().write(rawPdf))
        )

        val listResp = leaveApi.getTeacherLeaveRequests("pending")
        assertTrue(listResp.isSuccessful)
        assertEquals(1, listResp.body()?.data?.size)
        assertEquals("2026-11-28T09:00:00Z", listResp.body()?.data?.first()?.escalatedAt)

        val rejectResp = leaveApi.rejectLeaveRequest(
            "leave-uuid-102",
            LeaveDecisionRequest("Bertepatan dengan jadwal ujian praktik."),
        )
        assertTrue(rejectResp.isSuccessful)
        assertEquals("rejected", rejectResp.body()?.data?.status)

        val downloadResp = leaveApi.downloadLeaveAttachment("leave-uuid-102")
        assertTrue(downloadResp.isSuccessful)
        val downloaded = DownloadedDocument(
            fileName = "izin_raka.pdf",
            mimeType = downloadResp.headers()["Content-Type"].orEmpty(),
            bytes = downloadResp.body()!!.bytes(),
        )
        assertTrue(downloaded.isPdf)

        val reqList = server.takeRequest()
        assertEquals("/api/v1/teacher/leave-requests?status=pending", reqList.path)
        val reqReject = server.takeRequest()
        assertEquals("/api/v1/teacher/leave-requests/leave-uuid-102/reject", reqReject.path)
        val reqDownload = server.takeRequest()
        assertEquals("/api/v1/student-leave-requests/leave-uuid-102/attachment", reqDownload.path)
        assertEquals("Bearer sanctum-test-token-c3k4", reqDownload.getHeader("Authorization"))
    }

    @Test
    fun profileChangeTargetsMapDeserializationSubmitCancelAndEvidenceStreamContract() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Daftar pengajuan perubahan data berhasil diambil.",
                      "data": {
                        "targets": [
                          {
                            "target_type": "student",
                            "target_id": 15,
                            "label": "Anak - Nadia Putri (22114)",
                            "current_values": {
                              "name": "Nadia Putri",
                              "nik": "3374010000000001",
                              "nisn": null
                            },
                            "fields": {
                              "name": { "label": "Nama Lengkap Siswa", "dapodik_column": "Nama Lengkap" },
                              "nik": { "label": "NIK Siswa", "dapodik_column": "NIK" },
                              "nisn": { "label": "NISN", "dapodik_column": "NISN" }
                            }
                          }
                        ],
                        "requests": [
                          {
                            "id": 55,
                            "uuid": "pcr-uuid-55",
                            "target_type": "student",
                            "target_id": 15,
                            "target_name": "Nadia Putri",
                            "field_name": "nisn",
                            "field_label": "NISN",
                            "old_value": null,
                            "new_value": "0091234567",
                            "reason": "Sesuai ijazah SMP",
                            "has_evidence": true,
                            "status": "pending"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Pengajuan perubahan data berhasil dikirim.",
                      "data": {
                        "id": 56,
                        "uuid": "pcr-uuid-56",
                        "target_type": "student",
                        "target_id": 15,
                        "field_name": "nik",
                        "field_label": "NIK Siswa",
                        "old_value": "3374010000000001",
                        "new_value": "3374010000000099",
                        "has_evidence": true,
                        "status": "pending"
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Pengajuan dibatalkan.",
                      "data": {
                        "id": 56,
                        "uuid": "pcr-uuid-56",
                        "status": "cancelled"
                      }
                    }
                    """.trimIndent()
                )
        )
        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "image/png")
                .setBody(Buffer().write(fakePng))
        )

        val indexResp = profileChangeApi.getProfileChangeRequests()
        assertTrue(indexResp.isSuccessful)
        val indexData = indexResp.body()?.data
        assertNotNull(indexData)
        assertEquals(1, indexData!!.targets.size)
        val studentTarget = indexData.targets.first()
        assertEquals("student", studentTarget.targetType)
        assertEquals("Nama Lengkap Siswa", studentTarget.fields["name"]?.label)
        assertEquals("Nama Lengkap", studentTarget.fields["name"]?.dapodikColumn)
        assertEquals("3374010000000001", studentTarget.currentValues["nik"])

        val textMedia = "text/plain".toMediaTypeOrNull()
        val submitResp = profileChangeApi.submitProfileChangeRequest(
            fields = mapOf(
                "target_type" to "student".toRequestBody(textMedia),
                "target_id" to "15".toRequestBody(textMedia),
                "field_name" to "nik".toRequestBody(textMedia),
                "new_value" to "3374010000000099".toRequestBody(textMedia),
            ),
            evidence = MultipartBody.Part.createFormData(
                "evidence",
                "kk_nadia.png",
                fakePng.toRequestBody("image/png".toMediaTypeOrNull()),
            ),
        )
        assertTrue(submitResp.isSuccessful)
        assertEquals("pcr-uuid-56", submitResp.body()?.data?.uuid)

        val cancelResp = profileChangeApi.cancelProfileChangeRequest("pcr-uuid-56")
        assertTrue(cancelResp.isSuccessful)
        assertEquals("cancelled", cancelResp.body()?.data?.status)

        val evidenceResp = profileChangeApi.downloadEvidence("pcr-uuid-55")
        assertTrue(evidenceResp.isSuccessful)
        val doc = DownloadedDocument(
            fileName = "kk_nadia.png",
            mimeType = evidenceResp.headers()["Content-Type"].orEmpty(),
            bytes = evidenceResp.body()!!.bytes(),
        )
        assertFalse(doc.isPdf)

        server.takeRequest()
        val reqSubmit = server.takeRequest()
        assertEquals("/api/v1/profile-change-requests", reqSubmit.path)
        val reqCancel = server.takeRequest()
        assertEquals("/api/v1/profile-change-requests/pcr-uuid-56/cancel", reqCancel.path)
        val reqEvidence = server.takeRequest()
        assertEquals("/api/v1/profile-change-requests/pcr-uuid-55/evidence", reqEvidence.path)
        assertEquals("Bearer sanctum-test-token-c3k4", reqEvidence.getHeader("Authorization"))
    }
}
