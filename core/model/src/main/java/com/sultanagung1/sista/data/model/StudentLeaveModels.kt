package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Pure Kotlin payload for multipart file uploads from UI/ViewModel into :core:data
 * without leaking OkHttp types into the presentation layer.
 */
data class UploadFilePayload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UploadFilePayload) return false
        return fileName == other.fileName &&
            mimeType == other.mimeType &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

/**
 * Authenticated private document bytes (image or PDF) fetched with Bearer token.
 */
data class DownloadedDocument(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
) {
    val isPdf: Boolean
        get() = mimeType.contains("pdf", ignoreCase = true) ||
            fileName.endsWith(".pdf", ignoreCase = true) ||
            (bytes.size >= 4 &&
                bytes[0] == '%'.code.toByte() &&
                bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'D'.code.toByte() &&
                bytes[3] == 'F'.code.toByte())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DownloadedDocument) return false
        return fileName == other.fileName &&
            mimeType == other.mimeType &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

/**
 * Student sick/permit leave request item returned by StudentLeaveApiController.
 */
data class StudentLeaveItem(
    val id: Long = 0L,
    val uuid: String = "",
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("student_nis") val studentNis: String? = null,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    val type: String = "izin",
    @SerializedName("start_date") val startDate: String = "",
    @SerializedName("end_date") val endDate: String? = null,
    @SerializedName("days_count") val daysCount: Int = 1,
    val reason: String? = null,
    @SerializedName("has_attachment") val hasAttachment: Boolean = false,
    @SerializedName("attachment_url") val attachmentUrl: String? = null,
    val status: String = "pending",
    @SerializedName("auto_approved") val autoApproved: Boolean = false,
    @SerializedName("decided_by") val decidedBy: Long? = null,
    @SerializedName("decided_by_name") val decidedByName: String? = null,
    @SerializedName("decided_at") val decidedAt: String? = null,
    @SerializedName("decision_notes") val decisionNotes: String? = null,
    @SerializedName("escalated_at") val escalatedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)

/**
 * Request body for teacher/homeroom/kesiswaan approve, reject, or revoke decisions.
 */
data class LeaveDecisionRequest(
    @SerializedName("decision_notes") val decisionNotes: String? = null,
)
