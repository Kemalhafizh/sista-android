package com.sultanagung1.sista.core.feature

enum class FeatureFlagKey(val keyName: String, val defaultEnabled: Boolean, val description: String) {
    CBT_EXAM_ENABLED("cbt_exam_enabled", true, "Akses ujian CBT anti-cheat"),
    SMART_GATE_BIOMETRICS_ENABLED("smart_gate_biometrics_enabled", true, "Proteksi biometrik & Keystore Vault"),
    TAHSIN_RECORDER_ENABLED("tahsin_recorder_enabled", true, "Setoran audio tahsin & tahfidz Qur'an"),
    ONLINE_PAYMENT_VA_ENABLED("online_payment_va_enabled", false, "Pembayaran SPP online"),
    IN_APP_PDF_VIEWER_ENABLED("in_app_pdf_viewer_enabled", true, "Penampil dokumen & Rapor KKTP resmi")
}

data class FeatureFlagState(
    val flags: Map<String, Boolean> = FeatureFlagKey.entries.associate { it.keyName to it.defaultEnabled }
)
