package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.google.gson.Gson
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.GraduationDocumentApiService
import com.sultanagung1.sista.data.model.IssueSklRequest
import com.sultanagung1.sista.data.model.RecordHandoverRequest
import com.sultanagung1.sista.data.model.RecordIjazahRequest
import com.sultanagung1.sista.data.model.SubmitLegalizationRequest
import com.sultanagung1.sista.data.model.UpdateLegalizationStatusRequest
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

class GraduationDocumentApiContractTest {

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
    private lateinit var api: GraduationDocumentApiService

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer()
        server.start()

        sessionManager = SessionManager(InMemoryPreferencesDataStore(), plainTestCipher)
        sessionManager.saveAuthSession(
            token = "test-token-grad-docs",
            role = "staf_tu",
            name = "Petugas TU SULAONE",
            email = "tu@sula1.sch.id",
            identifier = "199001012015",
            userId = "21",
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

        api = retrofit.create(GraduationDocumentApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun getGraduationDocumentsBoard_deserializesSummaryClearanceAndPermissions() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Register dokumen kelulusan, SKL & Ijazah berhasil diambil.",
                  "data": {
                    "school_year": { "id": 8, "name": "2025/2026" },
                    "permissions": {
                      "can_manage_documents": true,
                      "can_override_clearance": false
                    },
                    "missing_official_fields": ["NIP Kepala Sekolah"],
                    "available_batches": [
                      {
                        "id": 3,
                        "uuid": "batch-grad-3",
                        "school_year_id": 8,
                        "school_year_name": "2025/2026",
                        "graduation_year": 2026,
                        "sk_number": "421.3/SK-LULUS/SULA1/V/2026",
                        "graduation_date": "2026-05-05",
                        "status": "approved"
                      }
                    ],
                    "summary": {
                      "total_documents": 2,
                      "skl_issued_count": 1,
                      "ijazah_registered_count": 1,
                      "thumbprint_completed_count": 1,
                      "handover_stored_count": 1,
                      "handover_ready_count": 1,
                      "handover_completed_count": 0,
                      "outstanding_clearance_count": 1,
                      "open_legalizations_count": 2
                    },
                    "documents": [
                      {
                        "id": 10,
                        "uuid": "doc-uuid-10",
                        "graduation_decision_id": 100,
                        "school_year_id": 8,
                        "school_year_name": "2025/2026",
                        "graduation_year": 2026,
                        "sk_number": "421.3/SK-LULUS/SULA1/V/2026",
                        "student_id": 44,
                        "student_name": "Ahmad Fauzan Rahman",
                        "nis": "2023001",
                        "nisn": "0081234561",
                        "classroom_name": "XII-1",
                        "skl_number": "SKL-SULA1-2026-0001",
                        "skl_issued": true,
                        "skl_verify_url": "https://sista.sula1.sch.id/verifikasi/skl/tok123",
                        "skl_pdf_url": "https://sista.sula1.sch.id/api/v1/graduation-documents/doc-uuid-10/skl-pdf",
                        "final_exam_average": 94.0,
                        "ijazah_serial_number": "M-SMA/KM/2026/000101",
                        "thumbprint_status": "completed",
                        "thumbprint_status_label": "Sudah Cap 3 Jari",
                        "handover_status": "ready",
                        "handover_status_label": "Siap Diambil",
                        "open_legalizations_count": 1,
                        "clearance": {
                          "active_library_loans": 0,
                          "overdue_library_loans": 0,
                          "active_asset_loans": 0,
                          "unpaid_billings_count": 1,
                          "unpaid_billings_amount": 450000.0,
                          "has_outstanding_items": false,
                          "requires_leadership_override": false,
                          "billing_blocks_handover": false,
                          "library_items": [],
                          "asset_items": []
                        }
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )

        val response = api.getGraduationDocumentsBoard(
            schoolYearId = 8L,
            handoverStatus = "ready",
            sklIssued = 1,
        )

        assertTrue(response.isSuccessful)
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertEquals("/api/v1/graduation-documents?school_year_id=8&handover_status=ready&skl_issued=1", req.path)
        assertEquals("Bearer test-token-grad-docs", req.getHeader("Authorization"))

        val data = response.body()?.data
        assertNotNull(data)
        assertTrue(data!!.permissions.canManageDocuments)
        assertFalse(data.permissions.canOverrideClearance)
        assertEquals(listOf("NIP Kepala Sekolah"), data.missingOfficialFields)
        assertEquals(2, data.summary.totalDocuments)
        assertEquals("SKL-SULA1-2026-0001", data.documents.first().sklNumber)
        assertFalse(data.documents.first().clearance.billingBlocksHandover)
        assertEquals(1, data.documents.first().clearance.unpaidBillingsCount)
    }

    @Test
    fun issueSkl_recordIjazah_and_handoverWithOverride_attachIdempotencyKey() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """
                {
                  "success": true,
                  "message": "Surat Keterangan Lulus (SKL) berhasil diterbitkan.",
                  "data": {
                    "id": 10,
                    "uuid": "doc-uuid-10",
                    "skl_number": "SKL-SULA1-2026-0001",
                    "skl_issued": true,
                    "final_exam_average": 93.5,
                    "transcript_subjects": [
                      { "subject_id": 1, "subject_code": "MTK", "subject_name": "Matematika", "category": "Nasional", "final_score": 93.5 }
                    ]
                  }
                }
                """.trimIndent()
            )
        )

        val sklRes = api.issueSkl("doc-uuid-10", IssueSklRequest(finalExamAverage = 93.5))
        assertTrue(sklRes.isSuccessful)
        val sklReq = server.takeRequest()
        assertEquals("POST", sklReq.method)
        assertEquals("/api/v1/graduation-documents/doc-uuid-10/issue-skl", sklReq.path)
        assertNotNull(sklReq.getHeader("Idempotency-Key"))
        assertEquals(1, sklRes.body()?.data?.transcriptSubjects?.size)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Nomor seri blanko Ijazah berhasil dicatat.",
                  "data": {
                    "id": 10,
                    "uuid": "doc-uuid-10",
                    "ijazah_serial_number": "M-SMA/KM/2026/000101",
                    "handover_status": "ready"
                  }
                }
                """.trimIndent()
            )
        )

        val ijazahRes = api.recordIjazah(
            "doc-uuid-10",
            RecordIjazahRequest(
                ijazahSerialNumber = "M-SMA/KM/2026/000101",
                handoverStatus = "ready",
            ),
        )
        assertTrue(ijazahRes.isSuccessful)
        assertEquals("M-SMA/KM/2026/000101", ijazahRes.body()?.data?.ijazahSerialNumber)
        assertEquals("/api/v1/graduation-documents/doc-uuid-10/ijazah", server.takeRequest().path)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Berita acara serah terima Ijazah berhasil dicatat.",
                  "data": {
                    "id": 10,
                    "uuid": "doc-uuid-10",
                    "handover_status": "handed_over",
                    "handed_over_to": "Budi Santoso",
                    "handed_over_relation": "siswa_sendiri",
                    "handover_override_by_name": "Kepala Sekolah",
                    "handover_override_reason": "Disetujui pimpinan dengan pernyataan pengembalian 7 hari."
                  }
                }
                """.trimIndent()
            )
        )

        val handoverRes = api.recordHandover(
            "doc-uuid-10",
            RecordHandoverRequest(
                handedOverTo = "Budi Santoso",
                handedOverRelation = "siswa_sendiri",
                handoverOverrideReason = "Disetujui pimpinan dengan pernyataan pengembalian 7 hari.",
            ),
        )
        assertTrue(handoverRes.isSuccessful)
        val handoverReq = server.takeRequest()
        assertEquals("/api/v1/graduation-documents/doc-uuid-10/handover", handoverReq.path)
        assertEquals("handed_over", handoverRes.body()?.data?.handoverStatus)
        assertEquals("Kepala Sekolah", handoverRes.body()?.data?.handoverOverrideByName)
    }

    @Test
    fun studentAlumniSelfService_parentPortal_and_publicVerify_contractsMatchBackend() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Status verifikasi SKL berhasil diambil.",
                  "data": {
                    "valid": true,
                    "document_type": "skl",
                    "skl_number": "SKL-SULA1-2026-0001",
                    "decision": "lulus",
                    "graduation_year": 2026,
                    "student_masked_name": "A**** F**** R****",
                    "classroom_name": "XII-1",
                    "school_name": "SMA Islam Sultan Agung 1 Semarang",
                    "school_npsn": "20328918",
                    "principal_name": null
                  }
                }
                """.trimIndent()
            )
        )

        val verifyRes = api.verifySklPublic("tok123")
        assertTrue(verifyRes.isSuccessful)
        assertEquals("/api/v1/skl/verify/tok123", server.takeRequest().path)
        assertTrue(verifyRes.body()!!.data!!.valid)
        assertEquals("A**** F**** R****", verifyRes.body()!!.data!!.studentMaskedName)
        assertNull(verifyRes.body()!!.data!!.principalName)

        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """
                {
                  "success": true,
                  "message": "Permohonan legalisir berhasil diajukan ke Tata Usaha.",
                  "data": {
                    "id": 5,
                    "uuid": "leg-uuid-5",
                    "graduation_document_id": 10,
                    "student_id": 44,
                    "document_type": "ijazah",
                    "document_type_label": "Ijazah",
                    "copies_count": 5,
                    "purpose": "Daftar Ulang UNISSULA",
                    "status": "submitted",
                    "status_label": "Diajukan"
                  }
                }
                """.trimIndent()
            )
        )

        val legRes = api.submitMyLegalization(
            SubmitLegalizationRequest(
                documentType = "ijazah",
                copiesCount = 5,
                purpose = "Daftar Ulang UNISSULA",
            )
        )
        assertTrue(legRes.isSuccessful)
        assertEquals("/api/v1/graduation-documents/my/legalizations", server.takeRequest().path)
        assertEquals("submitted", legRes.body()?.data?.status)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Status permohonan legalisir alumni berhasil diperbarui.",
                  "data": {
                    "id": 5,
                    "uuid": "leg-uuid-5",
                    "document_type": "ijazah",
                    "status": "ready_for_pickup",
                    "status_label": "Siap Diambil"
                  }
                }
                """.trimIndent()
            )
        )

        val updateRes = api.updateLegalizationStatus(
            "leg-uuid-5",
            UpdateLegalizationStatusRequest(status = "ready_for_pickup"),
        )
        assertTrue(updateRes.isSuccessful)
        assertEquals("/api/v1/graduation-documents/legalizations/leg-uuid-5/status", server.takeRequest().path)
        assertEquals("ready_for_pickup", updateRes.body()?.data?.status)

        server.enqueue(
            MockResponse().setResponseCode(403).setBody(
                """{"success":false,"message":"Anda tidak berhak melihat dokumen kelulusan siswa ini."}"""
            )
        )

        val forbidden = api.getParentChildGraduationDocument("999")
        assertFalse(forbidden.isSuccessful)
        assertEquals(403, forbidden.code())
        assertEquals("/api/v1/parent/child/999/graduation-documents", server.takeRequest().path)
        assertEquals(
            "Anda tidak berhak melihat dokumen kelulusan siswa ini.",
            CbtRepository.describeServerError(forbidden.code(), forbidden.errorBody()?.string(), null),
        )
    }
}
