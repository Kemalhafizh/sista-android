package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Wire models for Grade XII SNBP eligibility ranking (40% quota for Accreditation A),
 * PDSS readiness tracking, opt-out reserve promotion, and university pathway planning.
 */

data class SnbpSchoolYearRefDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String = "",
)

data class SnbpPermissionsDto(
    @SerializedName("can_manage_snbp") val canManageSnbp: Boolean = false,
    @SerializedName("can_approve_snbp") val canApproveSnbp: Boolean = false,
    @SerializedName("can_record_opt_out") val canRecordOptOut: Boolean = false,
    @SerializedName("can_counsel_university_plan") val canCounselUniversityPlan: Boolean = false,
)

data class SnbpSemesterAverageDto(
    @SerializedName("academic_year_id") val academicYearId: Long = 0L,
    @SerializedName("label") val label: String = "",
    @SerializedName("average") val average: Double = 0.0,
)

data class SnbpBatchDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long = 0L,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("accreditation_grade") val accreditationGrade: String = "A",
    @SerializedName("quota_percent") val quotaPercent: Int = 40,
    @SerializedName("total_grade12_students") val totalGrade12Students: Int = 0,
    @SerializedName("eligible_quota_count") val eligibleQuotaCount: Int = 0,
    @SerializedName("status") val status: String = "draft",
    @SerializedName("workflow_request_id") val workflowRequestId: Long? = null,
    @SerializedName("created_by") val createdBy: Long? = null,
    @SerializedName("created_by_name") val createdByName: String? = null,
    @SerializedName("submitted_by") val submittedBy: Long? = null,
    @SerializedName("submitted_by_name") val submittedByName: String? = null,
    @SerializedName("submitted_at") val submittedAt: String? = null,
    @SerializedName("approved_by") val approvedBy: Long? = null,
    @SerializedName("approved_by_name") val approvedByName: String? = null,
    @SerializedName("approved_at") val approvedAt: String? = null,
    @SerializedName("published_by") val publishedBy: Long? = null,
    @SerializedName("published_by_name") val publishedByName: String? = null,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class SnbpBatchSummaryDto(
    @SerializedName("total_students") val totalStudents: Int = 0,
    @SerializedName("eligible_count") val eligibleCount: Int = 0,
    @SerializedName("reserve_count") val reserveCount: Int = 0,
    @SerializedName("opted_out_count") val optedOutCount: Int = 0,
    @SerializedName("not_eligible_count") val notEligibleCount: Int = 0,
    @SerializedName("incomplete_semesters_count") val incompleteSemestersCount: Int = 0,
    @SerializedName("pdss_synced_count") val pdssSyncedCount: Int = 0,
)

data class SnbpRankingDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("batch_id") val batchId: Long = 0L,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("nis") val nis: String? = null,
    @SerializedName("nisn") val nisn: String? = null,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("rank_position") val rankPosition: Int = 0,
    @SerializedName("semesters_count") val semestersCount: Int = 0,
    @SerializedName("semester_averages") val semesterAverages: List<SnbpSemesterAverageDto> = emptyList(),
    @SerializedName("overall_average") val overallAverage: Double? = null,
    @SerializedName("supporting_average") val supportingAverage: Double? = null,
    @SerializedName("verified_achievement_count") val verifiedAchievementCount: Int = 0,
    @SerializedName("is_complete_semesters") val isCompleteSemesters: Boolean = false,
    @SerializedName("eligibility_status") val eligibilityStatus: String = "reserve",
    @SerializedName("eligibility_status_label") val eligibilityStatusLabel: String? = null,
    @SerializedName("opt_out_reason") val optOutReason: String? = null,
    @SerializedName("opt_out_recorded_by") val optOutRecordedBy: Long? = null,
    @SerializedName("opt_out_recorded_by_name") val optOutRecordedByName: String? = null,
    @SerializedName("opt_out_at") val optOutAt: String? = null,
    @SerializedName("promoted_from_reserve_at") val promotedFromReserveAt: String? = null,
    @SerializedName("pdss_synced_at") val pdssSyncedAt: String? = null,
)

data class SnbpBoardDto(
    @SerializedName("school_year") val schoolYear: SnbpSchoolYearRefDto? = null,
    @SerializedName("permissions") val permissions: SnbpPermissionsDto = SnbpPermissionsDto(),
    @SerializedName("batch") val batch: SnbpBatchDto? = null,
    @SerializedName("summary") val summary: SnbpBatchSummaryDto? = null,
    @SerializedName("rankings") val rankings: List<SnbpRankingDto> = emptyList(),
)

data class SnbpGenerateResultDto(
    @SerializedName("batch") val batch: SnbpBatchDto = SnbpBatchDto(),
    @SerializedName("rankings") val rankings: List<SnbpRankingDto> = emptyList(),
)

data class SnbpSubmitResultDto(
    @SerializedName("batch") val batch: SnbpBatchDto = SnbpBatchDto(),
    @SerializedName("workflow_request_id") val workflowRequestId: Long = 0L,
)

data class SnbpOptOutResultDto(
    @SerializedName("opted_out") val optedOut: SnbpRankingDto = SnbpRankingDto(),
    @SerializedName("promoted") val promoted: SnbpRankingDto? = null,
)

data class StudentUniversityPlanDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long = 0L,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("pathway") val pathway: String = "snbp",
    @SerializedName("pathway_label") val pathwayLabel: String? = null,
    @SerializedName("first_choice_university") val firstChoiceUniversity: String = "",
    @SerializedName("first_choice_major") val firstChoiceMajor: String = "",
    @SerializedName("second_choice_university") val secondChoiceUniversity: String? = null,
    @SerializedName("second_choice_major") val secondChoiceMajor: String? = null,
    @SerializedName("latest_tryout_score") val latestTryoutScore: Double? = null,
    @SerializedName("admission_status") val admissionStatus: String = "planning",
    @SerializedName("admission_status_label") val admissionStatusLabel: String? = null,
    @SerializedName("accepted_university") val acceptedUniversity: String? = null,
    @SerializedName("accepted_major") val acceptedMajor: String? = null,
    @SerializedName("counselor_notes") val counselorNotes: String? = null,
    @SerializedName("updated_by") val updatedBy: Long? = null,
    @SerializedName("updated_by_name") val updatedByName: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)

data class UniversityTopTargetDto(
    @SerializedName("university") val university: String = "",
    @SerializedName("applicants_count") val applicantsCount: Int = 0,
    @SerializedName("accepted_count") val acceptedCount: Int = 0,
)

data class UniversityPlanAnalyticsDto(
    @SerializedName("school_year_id") val schoolYearId: Long = 0L,
    @SerializedName("school_year_name") val schoolYearName: String = "",
    @SerializedName("total_plans") val totalPlans: Int = 0,
    @SerializedName("accepted_count") val acceptedCount: Int = 0,
    @SerializedName("ybwsa_unissula_count") val ybwsaUnissulaCount: Int = 0,
    @SerializedName("ybwsa_unissula_accepted_count") val ybwsaUnissulaAcceptedCount: Int = 0,
    @SerializedName("average_tryout_score") val averageTryoutScore: Double? = null,
    @SerializedName("by_pathway") val byPathway: Map<String, Int> = emptyMap(),
    @SerializedName("by_admission_status") val byAdmissionStatus: Map<String, Int> = emptyMap(),
    @SerializedName("top_universities") val topUniversities: List<UniversityTopTargetDto> = emptyList(),
)

data class UniversityPlansBoardDto(
    @SerializedName("analytics") val analytics: UniversityPlanAnalyticsDto? = null,
    @SerializedName("plans") val plans: List<StudentUniversityPlanDto> = emptyList(),
)

data class PublishedSnbpBatchBriefDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("accreditation_grade") val accreditationGrade: String = "A",
    @SerializedName("quota_percent") val quotaPercent: Int = 40,
    @SerializedName("total_grade12_students") val totalGrade12Students: Int = 0,
    @SerializedName("eligible_quota_count") val eligibleQuotaCount: Int = 0,
    @SerializedName("published_at") val publishedAt: String? = null,
)

data class StudentPrivateSnbpDto(
    @SerializedName("published") val published: Boolean = false,
    @SerializedName("batch") val batch: PublishedSnbpBatchBriefDto? = null,
    @SerializedName("ranking") val ranking: SnbpRankingDto? = null,
    @SerializedName("university_plan") val universityPlan: StudentUniversityPlanDto? = null,
)

data class ParentChildSnbpItemDto(
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("published") val published: Boolean = false,
    @SerializedName("batch") val batch: PublishedSnbpBatchBriefDto? = null,
    @SerializedName("ranking") val ranking: SnbpRankingDto? = null,
    @SerializedName("university_plan") val universityPlan: StudentUniversityPlanDto? = null,
)

// Request payloads

data class GenerateSnbpBatchRequest(
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("accreditation_grade") val accreditationGrade: String? = null,
    @SerializedName("quota_percent") val quotaPercent: Int? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class SubmitSnbpBatchRequest(
    @SerializedName("notes") val notes: String? = null,
)

data class ApproveSnbpBatchRequest(
    @SerializedName("remarks") val remarks: String? = null,
)

data class RecordSnbpOptOutRequest(
    @SerializedName("reason") val reason: String,
)

data class UpsertUniversityPlanRequest(
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("pathway") val pathway: String,
    @SerializedName("first_choice_university") val firstChoiceUniversity: String,
    @SerializedName("first_choice_major") val firstChoiceMajor: String,
    @SerializedName("second_choice_university") val secondChoiceUniversity: String? = null,
    @SerializedName("second_choice_major") val secondChoiceMajor: String? = null,
    @SerializedName("latest_tryout_score") val latestTryoutScore: Double? = null,
    @SerializedName("admission_status") val admissionStatus: String? = null,
    @SerializedName("accepted_university") val acceptedUniversity: String? = null,
    @SerializedName("accepted_major") val acceptedMajor: String? = null,
    @SerializedName("counselor_notes") val counselorNotes: String? = null,
)
