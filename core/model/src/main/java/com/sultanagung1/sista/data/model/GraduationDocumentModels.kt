package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

data class GraduationDocumentsBoardDto(
    @SerializedName("school_year") val schoolYear: SnbpSchoolYearRefDto? = null,
    @SerializedName("permissions") val permissions: GraduationDocumentPermissionsDto = GraduationDocumentPermissionsDto(),
    @SerializedName("missing_official_fields") val missingOfficialFields: List<String> = emptyList(),
    @SerializedName("available_batches") val availableBatches: List<GraduationBatchOptionDto> = emptyList(),
    @SerializedName("summary") val summary: GraduationDocumentsSummaryDto = GraduationDocumentsSummaryDto(),
    @SerializedName("documents") val documents: List<GraduationDocumentDto> = emptyList(),
)

data class GraduationDocumentPermissionsDto(
    @SerializedName("can_manage_documents") val canManageDocuments: Boolean = false,
    @SerializedName("can_override_clearance") val canOverrideClearance: Boolean = false,
)

data class GraduationBatchOptionDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long = 0L,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("graduation_year") val graduationYear: Int = 0,
    @SerializedName("sk_number") val skNumber: String? = null,
    @SerializedName("graduation_date") val graduationDate: String? = null,
    @SerializedName("status") val status: String = "",
)

data class GraduationDocumentsSummaryDto(
    @SerializedName("total_documents") val totalDocuments: Int = 0,
    @SerializedName("skl_issued_count") val sklIssuedCount: Int = 0,
    @SerializedName("ijazah_registered_count") val ijazahRegisteredCount: Int = 0,
    @SerializedName("thumbprint_completed_count") val thumbprintCompletedCount: Int = 0,
    @SerializedName("handover_stored_count") val handoverStoredCount: Int = 0,
    @SerializedName("handover_ready_count") val handoverReadyCount: Int = 0,
    @SerializedName("handover_completed_count") val handoverCompletedCount: Int = 0,
    @SerializedName("outstanding_clearance_count") val outstandingClearanceCount: Int = 0,
    @SerializedName("open_legalizations_count") val openLegalizationsCount: Int = 0,
)

data class GraduationDocumentSyncResultDto(
    @SerializedName("graduation_batch_id") val graduationBatchId: Long = 0L,
    @SerializedName("synced_count") val syncedCount: Int = 0,
    @SerializedName("documents") val documents: List<GraduationDocumentDto> = emptyList(),
)

data class GraduationDocumentDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("graduation_decision_id") val graduationDecisionId: Long = 0L,
    @SerializedName("school_year_id") val schoolYearId: Long = 0L,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("graduation_year") val graduationYear: Int? = null,
    @SerializedName("sk_number") val skNumber: String? = null,
    @SerializedName("graduation_date") val graduationDate: String? = null,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("nis") val nis: String? = null,
    @SerializedName("nisn") val nisn: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("skl_number") val sklNumber: String? = null,
    @SerializedName("skl_issued") val sklIssued: Boolean = false,
    @SerializedName("skl_issued_at") val sklIssuedAt: String? = null,
    @SerializedName("skl_issued_by_name") val sklIssuedByName: String? = null,
    @SerializedName("skl_verify_url") val sklVerifyUrl: String? = null,
    @SerializedName("skl_pdf_url") val sklPdfUrl: String? = null,
    @SerializedName("final_exam_average") val finalExamAverage: Double? = null,
    @SerializedName("ijazah_serial_number") val ijazahSerialNumber: String? = null,
    @SerializedName("ijazah_received_at") val ijazahReceivedAt: String? = null,
    @SerializedName("thumbprint_status") val thumbprintStatus: String = "pending",
    @SerializedName("thumbprint_status_label") val thumbprintStatusLabel: String = "",
    @SerializedName("thumbprint_at") val thumbprintAt: String? = null,
    @SerializedName("thumbprint_recorded_by_name") val thumbprintRecordedByName: String? = null,
    @SerializedName("clearance") val clearance: ClearanceSnapshotDto = ClearanceSnapshotDto(),
    @SerializedName("handover_status") val handoverStatus: String = "stored",
    @SerializedName("handover_status_label") val handoverStatusLabel: String = "",
    @SerializedName("handed_over_at") val handedOverAt: String? = null,
    @SerializedName("handed_over_to") val handedOverTo: String? = null,
    @SerializedName("handed_over_relation") val handedOverRelation: String? = null,
    @SerializedName("handed_over_relation_label") val handedOverRelationLabel: String? = null,
    @SerializedName("handed_over_by_name") val handedOverByName: String? = null,
    @SerializedName("handover_override_by_name") val handoverOverrideByName: String? = null,
    @SerializedName("handover_override_reason") val handoverOverrideReason: String? = null,
    @SerializedName("handover_notes") val handoverNotes: String? = null,
    @SerializedName("open_legalizations_count") val openLegalizationsCount: Int = 0,
    @SerializedName("transcript_subjects") val transcriptSubjects: List<TranscriptSubjectDto> = emptyList(),
    @SerializedName("legalizations") val legalizations: List<DocumentLegalizationDto> = emptyList(),
)

data class ClearanceSnapshotDto(
    @SerializedName("checked_at") val checkedAt: String? = null,
    @SerializedName("active_library_loans") val activeLibraryLoans: Int = 0,
    @SerializedName("overdue_library_loans") val overdueLibraryLoans: Int = 0,
    @SerializedName("active_asset_loans") val activeAssetLoans: Int = 0,
    @SerializedName("unpaid_billings_count") val unpaidBillingsCount: Int = 0,
    @SerializedName("unpaid_billings_amount") val unpaidBillingsAmount: Double = 0.0,
    @SerializedName("has_outstanding_items") val hasOutstandingItems: Boolean = false,
    @SerializedName("requires_leadership_override") val requiresLeadershipOverride: Boolean = false,
    @SerializedName("billing_blocks_handover") val billingBlocksHandover: Boolean = false,
    @SerializedName("library_items") val libraryItems: List<ClearanceLoanItemDto> = emptyList(),
    @SerializedName("asset_items") val assetItems: List<ClearanceLoanItemDto> = emptyList(),
)

data class ClearanceLoanItemDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("title") val title: String = "",
    @SerializedName("asset_code") val assetCode: String? = null,
    @SerializedName("status") val status: String = "",
    @SerializedName("due_at") val dueAt: String? = null,
)

data class TranscriptSubjectDto(
    @SerializedName("subject_id") val subjectId: Long = 0L,
    @SerializedName("subject_code") val subjectCode: String? = null,
    @SerializedName("subject_name") val subjectName: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("final_score") val finalScore: Double = 0.0,
)

data class DocumentLegalizationsBoardDto(
    @SerializedName("can_manage_documents") val canManageDocuments: Boolean = false,
    @SerializedName("legalizations") val legalizations: List<DocumentLegalizationDto> = emptyList(),
)

data class DocumentLegalizationDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("graduation_document_id") val graduationDocumentId: Long = 0L,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("nis") val nis: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("skl_number") val sklNumber: String? = null,
    @SerializedName("ijazah_serial_number") val ijazahSerialNumber: String? = null,
    @SerializedName("document_type") val documentType: String = "",
    @SerializedName("document_type_label") val documentTypeLabel: String = "",
    @SerializedName("copies_count") val copiesCount: Int = 1,
    @SerializedName("purpose") val purpose: String = "",
    @SerializedName("status") val status: String = "submitted",
    @SerializedName("status_label") val statusLabel: String = "",
    @SerializedName("requested_by_name") val requestedByName: String? = null,
    @SerializedName("handled_by_name") val handledByName: String? = null,
    @SerializedName("verified_at") val verifiedAt: String? = null,
    @SerializedName("ready_at") val readyAt: String? = null,
    @SerializedName("completed_at") val completedAt: String? = null,
    @SerializedName("rejected_reason") val rejectedReason: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)

data class StudentGraduationDocumentDto(
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("document") val document: GraduationDocumentDto? = null,
    @SerializedName("legalizations") val legalizations: List<DocumentLegalizationDto> = emptyList(),
)

data class ParentChildGraduationDocumentItemDto(
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String = "",
    @SerializedName("nis") val nis: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("document") val document: GraduationDocumentDto? = null,
    @SerializedName("legalizations") val legalizations: List<DocumentLegalizationDto> = emptyList(),
)

data class PublicSklVerificationDto(
    @SerializedName("valid") val valid: Boolean = false,
    @SerializedName("document_type") val documentType: String = "skl",
    @SerializedName("skl_number") val sklNumber: String? = null,
    @SerializedName("skl_issued_at") val sklIssuedAt: String? = null,
    @SerializedName("decision") val decision: String? = null,
    @SerializedName("graduation_year") val graduationYear: Int? = null,
    @SerializedName("sk_number") val skNumber: String? = null,
    @SerializedName("graduation_date") val graduationDate: String? = null,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("student_masked_name") val studentMaskedName: String = "",
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("school_name") val schoolName: String? = null,
    @SerializedName("school_npsn") val schoolNpsn: String? = null,
    @SerializedName("principal_name") val principalName: String? = null,
)

// Request payloads

data class SyncGraduationDocumentsRequest(
    @SerializedName("graduation_batch_id") val graduationBatchId: Long? = null,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
)

data class IssueSklRequest(
    @SerializedName("skl_number") val sklNumber: String? = null,
    @SerializedName("final_exam_average") val finalExamAverage: Double? = null,
)

data class RecordIjazahRequest(
    @SerializedName("ijazah_serial_number") val ijazahSerialNumber: String,
    @SerializedName("ijazah_received_at") val ijazahReceivedAt: String? = null,
    @SerializedName("final_exam_average") val finalExamAverage: Double? = null,
    @SerializedName("handover_status") val handoverStatus: String? = null,
    @SerializedName("handover_notes") val handoverNotes: String? = null,
)

data class RecordThumbprintRequest(
    @SerializedName("thumbprint_status") val thumbprintStatus: String = "completed",
    @SerializedName("notes") val notes: String? = null,
)

data class RecordHandoverRequest(
    @SerializedName("handed_over_to") val handedOverTo: String,
    @SerializedName("handed_over_relation") val handedOverRelation: String = "siswa_sendiri",
    @SerializedName("handover_override_reason") val handoverOverrideReason: String? = null,
    @SerializedName("handover_notes") val handoverNotes: String? = null,
)

data class SubmitLegalizationRequest(
    @SerializedName("document_type") val documentType: String,
    @SerializedName("copies_count") val copiesCount: Int = 1,
    @SerializedName("purpose") val purpose: String,
    @SerializedName("notes") val notes: String? = null,
)

data class UpdateLegalizationStatusRequest(
    @SerializedName("status") val status: String,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("rejected_reason") val rejectedReason: String? = null,
)
