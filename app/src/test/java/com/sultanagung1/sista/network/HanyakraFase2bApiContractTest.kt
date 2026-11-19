package com.sultanagung1.sista.network

import com.google.gson.GsonBuilder
import com.sultanagung1.sista.data.api.AuthApiService
import com.sultanagung1.sista.data.api.ERaporApiService
import com.sultanagung1.sista.data.model.ChangePasswordRequest
import com.sultanagung1.sista.data.model.LoginRequest
import com.sultanagung1.sista.data.model.MeProfile
import com.sultanagung1.sista.data.model.SchoolDocumentItem
import com.sultanagung1.sista.data.model.UpdateContactRequest
import com.sultanagung1.sista.data.model.WhatsappOtpRequestRequest
import com.sultanagung1.sista.data.model.WhatsappOtpResetRequest
import com.sultanagung1.sista.data.model.CapabilityState
import com.sultanagung1.sista.data.model.GateDecision
import com.sultanagung1.sista.ui.navigation.FeatureCatalog
import com.sultanagung1.sista.ui.navigation.Screen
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

class HanyakraFase2bApiContractTest {

    private lateinit var server: MockWebServer
    private lateinit var authApi: AuthApiService
    private lateinit var raporApi: ERaporApiService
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
        authApi = retrofit.create(AuthApiService::class.java)
        raporApi = retrofit.create(ERaporApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun loginParsesMustChangePasswordFlagAndAcceptsPhoneIdentifier() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Login berhasil.",
                        "data": {
                            "token": "sanctum-token-123",
                            "user": {
                                "id": 12,
                                "uuid": "u-12",
                                "name": "Budi Siswa",
                                "email": "budi@sultanagung1.sch.id",
                                "role": "siswa",
                                "must_change_password": true
                            }
                        }
                    }"""
                )
        )

        val response = authApi.login(LoginRequest(email = "081234567890", password = "default-password"))
        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertTrue(recorded.body.readUtf8().contains("081234567890"))
        assertTrue(response.isSuccessful)
        assertTrue(response.body()!!.data!!.user!!.mustChangePassword)
    }

    @Test
    fun whatsappOtpRequestAndResetMatchLaravelEnvelopeContracts() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Kode OTP telah dikirim ke nomor WhatsApp terdaftar.",
                        "data": {
                            "phone_masked": "****7890",
                            "expires_in_minutes": 10
                        }
                    }"""
                )
        )

        val challengeResp = authApi.requestWhatsappOtp(WhatsappOtpRequestRequest("0091234567"))
        val req1 = server.takeRequest()
        assertEquals("POST", req1.method)
        assertTrue(req1.path!!.endsWith("auth/whatsapp-otp/request"))
        assertTrue(challengeResp.isSuccessful)
        assertEquals("****7890", challengeResp.body()!!.data!!.phoneMasked)
        assertEquals(10, challengeResp.body()!!.data!!.expiresInMinutes)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Kata sandi berhasil direset melalui OTP WhatsApp. Silakan login kembali."
                    }"""
                )
        )

        val resetResp = authApi.resetPasswordWithWhatsappOtp(
            WhatsappOtpResetRequest("0091234567", "123456", "PasswordBaru123!", "PasswordBaru123!")
        )
        val req2 = server.takeRequest()
        assertEquals("POST", req2.method)
        assertTrue(req2.path!!.endsWith("auth/whatsapp-otp/reset"))
        assertTrue(resetResp.isSuccessful)
        assertTrue(resetResp.body()!!.success)
        assertNotNull(resetResp.body()!!.message)
    }

    @Test
    fun updatePasswordAndPatchContactMatchServerContracts() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Kata sandi berhasil diperbarui.",
                        "data": { "must_change_password": false }
                    }"""
                )
        )

        val pwResp = authApi.updatePassword(
            ChangePasswordRequest("lama1234", "baru12345", "baru12345")
        )
        val pwReq = server.takeRequest()
        assertEquals("PUT", pwReq.method)
        assertTrue(pwReq.path!!.endsWith("me/password"))
        assertTrue(pwResp.isSuccessful)
        assertFalse(pwResp.body()!!.data!!.mustChangePassword)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "message": "Kontak berhasil diperbarui.",
                        "data": {
                            "uuid": "user-uuid-1",
                            "email": "ortu.baru@example.com",
                            "phone_number": "081299887766"
                        }
                    }"""
                )
        )

        val contactResp = authApi.updateContact(
            UpdateContactRequest(phoneNumber = "081299887766", email = "ortu.baru@example.com")
        )
        val contactReq = server.takeRequest()
        assertEquals("PATCH", contactReq.method)
        assertTrue(contactReq.path!!.endsWith("me/contact"))
        assertTrue(contactResp.isSuccessful)
        assertEquals("081299887766", contactResp.body()!!.data!!.phoneNumber)
        assertEquals("ortu.baru@example.com", contactResp.body()!!.data!!.email)
    }

    @Test
    fun raporIsOfficialSubjectNameAndDocumentModelsParseCleanly() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "success": true,
                        "data": {
                            "student": { "id": 1, "name": "Nadia", "nisn": "0091234567" },
                            "academic_summary": { "average_score": 88.5, "total_subjects": 1, "is_complete": true },
                            "entries": [
                                { "id": 5, "subject_name": "Matematika Wajib", "final_score": 90.0, "grade_letter": "A" }
                            ],
                            "characters": [],
                            "pdf_status": {
                                "is_ready": true,
                                "is_official": true,
                                "file_path": "/storage/rapor/1.pdf"
                            }
                        }
                    }"""
                )
        )

        val raporResp = raporApi.getCurrentRapor()
        assertTrue(raporResp.isSuccessful)
        val data = raporResp.body()!!.data
        assertTrue(data.pdfStatus.isOfficial)
        assertEquals("Matematika Wajib", data.entries.single().subjectName)

        val doc = gson.fromJson(
            """{"id": 10, "title": "Rapor Ganjil", "type": "report", "is_official": true}""",
            SchoolDocumentItem::class.java
        )
        assertTrue(doc.isOfficial)

        val me = gson.fromJson(
            """{"name": "Siti", "must_change_password": true}""",
            MeProfile::class.java
        )
        assertTrue(me.mustChangePassword)
    }

    @Test
    fun forgotPasswordAndChangePasswordRoutesAreOpenInFeatureCatalog() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(CapabilityState.SignedOut, Screen.ForgotPasswordWhatsapp.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(CapabilityState.SignedOut, Screen.ChangePassword.route))
    }
}
