package com.sultanagung1.sista.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.AssetDamageReportApiService
import com.sultanagung1.sista.data.api.ERaporApiService
import com.sultanagung1.sista.data.api.P5ReportApiService
import com.sultanagung1.sista.data.repository.AssetDamageReportRepository
import com.sultanagung1.sista.data.repository.RaporRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class HanyakraP5AndSarprasApiContractTest {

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
    private lateinit var p5ReportApi: P5ReportApiService
    private lateinit var assetDamageApi: AssetDamageReportApiService
    private lateinit var raporApi: ERaporApiService

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer()
        server.start()

        sessionManager = SessionManager(InMemoryPreferencesDataStore(), plainTestCipher)
        sessionManager.saveAuthSession(
            token = "sanctum-token-p5-sarpras",
            role = "orang_tua",
            name = "Budi Santoso",
            email = "budi@wali.sch.id",
            identifier = "081298765432",
            userId = "77",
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

        p5ReportApi = retrofit.create(P5ReportApiService::class.java)
        assetDamageApi = retrofit.create(AssetDamageReportApiService::class.java)
        raporApi = retrofit.create(ERaporApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun p5ReportContractPreservesHonestNullForUnassessedDimensions() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Rapor Projek P5 berhasil diambil.",
                      "data": {
                        "student": {
                          "uuid": "student-uuid-101",
                          "name": "Aisyah Zahra",
                          "nis": "261011",
                          "nisn": "0099110011",
                          "classroom": "X-1",
                          "grade_level": "X"
                        },
                        "school_year": {
                          "id": 4,
                          "name": "2026/2027"
                        },
                        "phase": "E",
                        "predicates_legend": {
                          "MB": "Mulai Berkembang",
                          "SB": "Sedang Berkembang",
                          "BSH": "Berkembang Sesuai Harapan",
                          "SAB": "Sangat Berkembang"
                        },
                        "projects": [
                          {
                            "uuid": "project-uuid-1",
                            "title": "Jejak Budaya Pesisir Semarang",
                            "theme_code": "kearifan_lokal",
                            "theme_label": "Kearifan Lokal",
                            "description": "Eksplorasi tradisi pesisir Semarang.",
                            "grade_level": "X",
                            "phase": "E",
                            "status": "active",
                            "coordinator_name": "Ibu Dewi, M.Pd.",
                            "process_notes": "Aisyah memimpin wawancara tokoh budaya dengan santun.",
                            "note_assessor_name": "Pak Arif, S.Pd.",
                            "dimensions": [
                              {
                                "project_dimension_id": 11,
                                "dimension_id": 3,
                                "dimension_name": "Bergotong Royong",
                                "element": "Kolaborasi",
                                "sub_element": "Kerja sama",
                                "target_achievement": "Membangun tim secara kolaboratif.",
                                "predicate": "SAB",
                                "predicate_label": "Sangat Berkembang",
                                "assessor_name": "Pak Arif, S.Pd.",
                                "assessed_at": "2026-11-26T09:15:00+07:00"
                              },
                              {
                                "project_dimension_id": 12,
                                "dimension_id": 5,
                                "dimension_name": "Bernalar Kritis",
                                "element": "Memperoleh dan memproses informasi",
                                "sub_element": null,
                                "target_achievement": "Menganalisis informasi kompleks.",
                                "predicate": null,
                                "predicate_label": "Belum dinilai",
                                "assessor_name": null,
                                "assessed_at": null
                              }
                            ]
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )

        val response = p5ReportApi.getStudentP5Report(studentUuid = "student-uuid-101", schoolYearId = 4L)
        val recorded = server.takeRequest()

        assertEquals("GET", recorded.method)
        assertEquals("/api/v1/p5/report?student_uuid=student-uuid-101&school_year_id=4", recorded.path)
        assertEquals("Bearer sanctum-token-p5-sarpras", recorded.getHeader("Authorization"))
        assertTrue(response.isSuccessful)

        val payload = response.body()!!.data!!
        assertEquals("E", payload.phase)
        assertEquals("Aisyah Zahra", payload.student.name)
        assertEquals("2026/2027", payload.schoolYear?.name)
        assertEquals(4, payload.predicatesLegend.size)
        assertEquals(1, payload.projects.size)

        val project = payload.projects.single()
        assertEquals("Jejak Budaya Pesisir Semarang", project.title)
        assertEquals("Kearifan Lokal", project.themeLabel)
        assertEquals(2, project.dimensions.size)

        val assessed = project.dimensions[0]
        assertTrue(assessed.isAssessed)
        assertEquals("SAB", assessed.predicate)

        val unassessed = project.dimensions[1]
        assertFalse(unassessed.isAssessed)
        assertNull(unassessed.predicate)
    }

    @Test
    fun assetQrExtractorParsesPrintedStickerUrlsAndBareUuids() {
        val uuid = "3f8b21a0-5d4c-491e-9a11-77a9e0123456"
        assertEquals(uuid, AssetDamageReportRepository.extractAssetUuid(uuid))
        assertEquals(
            uuid,
            AssetDamageReportRepository.extractAssetUuid("https://sulaone.sch.id/assets/scan/$uuid")
        )
        assertEquals(
            uuid,
            AssetDamageReportRepository.extractAssetUuid("https://sulaone.sch.id/assets/$uuid?source=sticker")
        )
        assertNull(AssetDamageReportRepository.extractAssetUuid("   "))
        assertNull(AssetDamageReportRepository.extractAssetUuid("https://sulaone.sch.id/login"))
    }

    @Test
    fun sarprasScanSubmitMultipartAndMyDamageReportsMatchBackendContracts() = runBlocking {
        val assetUuid = "3f8b21a0-5d4c-491e-9a11-77a9e0123456"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Data aset berhasil dipindai.",
                      "data": {
                        "uuid": "$assetUuid",
                        "asset_code": "AST-PRJ-104",
                        "name": "Proyektor Epson EB-X51",
                        "category": "Elektronik Kelas",
                        "room": "Ruang X-1",
                        "location": "Gedung Utama Lantai 2",
                        "condition": "good",
                        "status": "available"
                      }
                    }
                    """.trimIndent()
                )
        )

        val scanResp = assetDamageApi.scanAsset(assetUuid)
        val scanReq = server.takeRequest()
        assertEquals("GET", scanReq.method)
        assertEquals("/api/v1/assets/scan/$assetUuid", scanReq.path)
        assertTrue(scanResp.isSuccessful)
        assertTrue(scanResp.body()!!.data!!.isAvailable)
        assertEquals("Proyektor Epson EB-X51", scanResp.body()!!.data!!.name)

        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Laporan kerusakan aset berhasil dikirim.",
                      "data": {
                        "uuid": "ticket-uuid-55",
                        "asset_uuid": "$assetUuid",
                        "asset_code": "AST-PRJ-104",
                        "asset_name": "Proyektor Epson EB-X51",
                        "room": "Ruang X-1",
                        "issue_description": "Lampu proyektor berkedip merah dan mati setelah 5 menit.",
                        "priority": "high",
                        "status": "pending",
                        "resolution_notes": null,
                        "resolved_at": null,
                        "created_at": "2026-11-27T08:30:00+07:00"
                      }
                    }
                    """.trimIndent()
                )
        )

        val textMedia = "text/plain".toMediaTypeOrNull()
        val fields = mapOf(
            "issue_description" to "Lampu proyektor berkedip merah dan mati setelah 5 menit.".toRequestBody(textMedia),
            "priority" to "high".toRequestBody(textMedia),
        )
        val photoPart = MultipartBody.Part.createFormData(
            "photo",
            "proyektor-rusak.jpg",
            byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()).toRequestBody("image/jpeg".toMediaTypeOrNull()),
        )

        val reportResp = assetDamageApi.submitDamageReport(assetUuid, fields, photoPart)
        val reportReq = server.takeRequest()
        assertEquals("POST", reportReq.method)
        assertEquals("/api/v1/assets/scan/$assetUuid/report", reportReq.path)
        assertNotNull(reportReq.getHeader("Idempotency-Key"))
        val rawBody = reportReq.body.readUtf8()
        assertTrue(rawBody.contains("name=\"issue_description\""))
        assertTrue(rawBody.contains("name=\"priority\""))
        assertTrue(rawBody.contains("filename=\"proyektor-rusak.jpg\""))
        assertEquals(201, reportResp.code())
        assertEquals("ticket-uuid-55", reportResp.body()!!.data!!.uuid)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Daftar laporan kerusakan Anda berhasil diambil.",
                      "data": [
                        {
                          "uuid": "ticket-uuid-55",
                          "asset_uuid": "$assetUuid",
                          "asset_code": "AST-PRJ-104",
                          "asset_name": "Proyektor Epson EB-X51",
                          "room": "Ruang X-1",
                          "issue_description": "Lampu proyektor berkedip merah dan mati setelah 5 menit.",
                          "priority": "high",
                          "status": "repairing",
                          "has_photo": true,
                          "photo_url": "https://sulaone.sch.id/api/v1/assets/damage-reports/ticket-uuid-55/attachment",
                          "resolution_notes": "Sedang diganti ballast lampu oleh teknisi.",
                          "resolved_at": null,
                          "created_at": "2026-11-27T08:30:00+07:00"
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val myResp = assetDamageApi.getMyDamageReports()
        val myReq = server.takeRequest()
        assertEquals("GET", myReq.method)
        assertEquals("/api/v1/assets/damage-reports/my", myReq.path)
        assertEquals(1, myResp.body()!!.data!!.size)
        val item = myResp.body()!!.data!!.single()
        assertEquals("repairing", item.status)
        assertTrue(item.hasPhoto)
        assertEquals("https://sulaone.sch.id/api/v1/assets/damage-reports/ticket-uuid-55/attachment", item.photoUrl)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "image/jpeg")
                .setBody(Buffer().write(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())))
        )
        val photoResp = assetDamageApi.downloadDamagePhoto("ticket-uuid-55")
        val photoReq = server.takeRequest()
        assertEquals("GET", photoReq.method)
        assertEquals("/api/v1/assets/damage-reports/ticket-uuid-55/attachment", photoReq.path)
        assertEquals("Bearer sanctum-token-p5-sarpras", photoReq.getHeader("Authorization"))
        assertTrue(photoResp.isSuccessful)
        assertEquals(3, photoResp.body()!!.bytes().size)
    }

    @Test
    fun raporRepositoryVerifiesDigitalCertificateAndDownloadsOfficialSignedPdf() = runBlocking {
        val repository = RaporRepository(raporApi)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Sertifikat rapor digital resmi SULAONE terverifikasi.",
                      "data": {
                        "student_name": "Nadia Putri",
                        "nisn": "0091234567",
                        "semester": "Ganjil",
                        "phase": "F",
                        "sha256_hash": "abc123def456",
                        "generated_at": "2026-11-26T14:00:00+07:00"
                      }
                    }
                    """.trimIndent()
                )
        )

        val verifyStates = repository.verifyPdfHash("abc123def456").toList()
        val verified = (verifyStates.last() as NetworkResult.Success).data
        assertEquals("Nadia Putri", verified.studentName)
        assertEquals("F", verified.phase)
        assertEquals("/api/v1/rapor/verify/abc123def456", server.takeRequest().path)

        val pdfBytes = "%PDF-1.7-official-erapor".encodeToByteArray()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/pdf")
                .addHeader("Content-Disposition", "inline; filename=\"rapor_resmi_0091234567.pdf\"")
                .setBody(Buffer().write(pdfBytes))
        )

        val signedUrl = server.url("/api/v1/rapor/files/19?expires=1800000000&signature=valid-hmac").toString()
        val downloadStates = repository.downloadOfficialPdf(signedUrl).toList()
        val downloaded = (downloadStates.last() as NetworkResult.Success).data
        assertEquals("rapor_resmi_0091234567.pdf", downloaded.fileName)
        assertEquals("application/pdf", downloaded.mimeType)
        assertEquals(pdfBytes.decodeToString(), downloaded.bytes.decodeToString())
        assertEquals(
            "/api/v1/rapor/files/19?expires=1800000000&signature=valid-hmac",
            server.takeRequest().path
        )
    }
}
