package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Wire models for SULAONE Islamic school culture (BUSI/BudAI), collective morning charity,
 * Islamic graduation certification (Syahadah), Mentor Teacher (Guru Wali), and 7 KASIAT habits.
 */

data class BusiPermissionsDto(
    @SerializedName("can_record_busi") val canRecordBusi: Boolean = false,
    @SerializedName("can_verify_morning_charity") val canVerifyMorningCharity: Boolean = false,
    @SerializedName("can_manage_certifications") val canManageCertifications: Boolean = false,
)

data class BusiActivitySummaryDto(
    @SerializedName("activity_type") val activityType: String = "",
    @SerializedName("classrooms_reported") val classroomsReported: Int = 0,
    @SerializedName("present_count") val presentCount: Int = 0,
    @SerializedName("exempt_count") val exemptCount: Int = 0,
    @SerializedName("absent_count") val absentCount: Int = 0,
)

data class BusiDailySummaryDto(
    @SerializedName("date") val date: String = "",
    @SerializedName("records_count") val recordsCount: Int = 0,
    @SerializedName("total_students_tracked") val totalStudentsTracked: Int = 0,
    @SerializedName("total_present") val totalPresent: Int = 0,
    @SerializedName("total_exempt") val totalExempt: Int = 0,
    @SerializedName("total_uzur_syari") val totalUzurSyari: Int = 0,
    @SerializedName("total_absent") val totalAbsent: Int = 0,
    @SerializedName("by_activity") val byActivity: List<BusiActivitySummaryDto> = emptyList(),
)

data class BusiStudentExceptionDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("status") val status: String = "uzur_syari",
    @SerializedName("notes") val notes: String? = null,
)

data class BusiDailyRecordDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("classroom_id") val classroomId: Long = 0L,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("record_date") val recordDate: String = "",
    @SerializedName("activity_type") val activityType: String = "",
    @SerializedName("activity_label") val activityLabel: String? = null,
    @SerializedName("surah_name") val surahName: String? = null,
    @SerializedName("ayah_range") val ayahRange: String? = null,
    @SerializedName("total_students") val totalStudents: Int = 0,
    @SerializedName("present_count") val presentCount: Int = 0,
    @SerializedName("exempt_count") val exemptCount: Int = 0,
    @SerializedName("absent_count") val absentCount: Int = 0,
    @SerializedName("recorded_by") val recordedBy: Long? = null,
    @SerializedName("recorded_by_name") val recordedByName: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("exceptions") val exceptions: List<BusiStudentExceptionDto> = emptyList(),
)

data class BusiDailyBoardDto(
    @SerializedName("date") val date: String = "",
    @SerializedName("permissions") val permissions: BusiPermissionsDto = BusiPermissionsDto(),
    @SerializedName("summary") val summary: BusiDailySummaryDto = BusiDailySummaryDto(),
    @SerializedName("records") val records: List<BusiDailyRecordDto> = emptyList(),
)

data class MorningCharityCollectionDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("classroom_id") val classroomId: Long = 0L,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("collection_date") val collectionDate: String = "",
    @SerializedName("amount") val amount: Double = 0.0,
    @SerializedName("collected_by") val collectedBy: Long? = null,
    @SerializedName("collected_by_name") val collectedByName: String? = null,
    @SerializedName("charity_campaign_id") val charityCampaignId: Long? = null,
    @SerializedName("charity_campaign_title") val charityCampaignTitle: String? = null,
    @SerializedName("charity_donation_id") val charityDonationId: Long? = null,
    @SerializedName("status") val status: String = "submitted",
    @SerializedName("verified_by") val verifiedBy: Long? = null,
    @SerializedName("verified_by_name") val verifiedByName: String? = null,
    @SerializedName("verified_at") val verifiedAt: String? = null,
    @SerializedName("receipt_number") val receiptNumber: String = "",
    @SerializedName("notes") val notes: String? = null,
)

data class MorningCharityClassroomRecapDto(
    @SerializedName("classroom_id") val classroomId: Long = 0L,
    @SerializedName("classroom_name") val classroomName: String = "",
    @SerializedName("collections_count") val collectionsCount: Int = 0,
    @SerializedName("total_amount") val totalAmount: Double = 0.0,
    @SerializedName("deposited_amount") val depositedAmount: Double = 0.0,
)

data class MorningCharityRecapDto(
    @SerializedName("period") val period: String = "",
    @SerializedName("year") val year: Int = 0,
    @SerializedName("month") val month: Int = 0,
    @SerializedName("total_collections") val totalCollections: Int = 0,
    @SerializedName("grand_total_amount") val grandTotalAmount: Double = 0.0,
    @SerializedName("classrooms") val classrooms: List<MorningCharityClassroomRecapDto> = emptyList(),
)

data class IslamicCertificationDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("tahfidz_juz_achieved") val tahfidzJuzAchieved: Double = 0.0,
    @SerializedName("btaq_predicate") val btaqPredicate: String? = null,
    @SerializedName("btaq_predicate_label") val btaqPredicateLabel: String? = null,
    @SerializedName("ibadah_practice_predicate") val ibadahPracticePredicate: String? = null,
    @SerializedName("ibadah_practice_predicate_label") val ibadahPracticePredicateLabel: String? = null,
    @SerializedName("status") val status: String = "in_progress",
    @SerializedName("certificate_number") val certificateNumber: String? = null,
    @SerializedName("verification_token") val verificationToken: String? = null,
    @SerializedName("verify_url") val verifyUrl: String? = null,
    @SerializedName("examiner_id") val examinerId: Long? = null,
    @SerializedName("examiner_name") val examinerName: String? = null,
    @SerializedName("verified_by") val verifiedBy: Long? = null,
    @SerializedName("verified_by_name") val verifiedByName: String? = null,
    @SerializedName("verified_at") val verifiedAt: String? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class PublicSyahadahVerificationDto(
    @SerializedName("valid") val valid: Boolean = false,
    @SerializedName("status") val status: String = "",
    @SerializedName("certificate_number") val certificateNumber: String? = null,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("student_masked_name") val studentMaskedName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("tahfidz_juz_achieved") val tahfidzJuzAchieved: Double = 0.0,
    @SerializedName("btaq_predicate") val btaqPredicate: String? = null,
    @SerializedName("btaq_predicate_label") val btaqPredicateLabel: String? = null,
    @SerializedName("ibadah_practice_predicate") val ibadahPracticePredicate: String? = null,
    @SerializedName("ibadah_practice_predicate_label") val ibadahPracticePredicateLabel: String? = null,
    @SerializedName("verified_by_name") val verifiedByName: String? = null,
    @SerializedName("verified_at") val verifiedAt: String? = null,
    @SerializedName("principal_name") val principalName: String? = null,
)

data class MentorPermissionsDto(
    @SerializedName("can_manage_assignments") val canManageAssignments: Boolean = false,
)

data class MentorAssignmentDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("school_year_name") val schoolYearName: String? = null,
    @SerializedName("teacher_id") val teacherId: Long = 0L,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("teacher_email") val teacherEmail: String? = null,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("status") val status: String = "active",
    @SerializedName("logs_count") val logsCount: Int? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class MentorMenteesBoardDto(
    @SerializedName("permissions") val permissions: MentorPermissionsDto = MentorPermissionsDto(),
    @SerializedName("mentees") val mentees: List<MentorAssignmentDto> = emptyList(),
)

data class MentorMentoringLogDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("assignment_id") val assignmentId: Long = 0L,
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("teacher_id") val teacherId: Long = 0L,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("session_date") val sessionDate: String = "",
    @SerializedName("domain") val domain: String = "karakter_7_kasiat",
    @SerializedName("habit_scores") val habitScores: Map<String, Int>? = null,
    @SerializedName("summary") val summary: String = "",
    @SerializedName("follow_up_action") val followUpAction: String? = null,
    @SerializedName("escalated_to_bk") val escalatedToBk: Boolean = false,
    @SerializedName("counseling_session_id") val counselingSessionId: Long? = null,
    @SerializedName("counseling_session_status") val counselingSessionStatus: String? = null,
    @SerializedName("visible_to_parent") val visibleToParent: Boolean = true,
)

data class MenteeStudentHeaderDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("name") val name: String? = null,
    @SerializedName("nis") val nis: String? = null,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
)

data class MenteeAttendanceStatsDto(
    @SerializedName("hadir") val hadir: Int = 0,
    @SerializedName("telat") val telat: Int = 0,
    @SerializedName("sakit") val sakit: Int = 0,
    @SerializedName("izin") val izin: Int = 0,
    @SerializedName("alpha") val alpha: Int = 0,
)

data class MenteeDisciplineStatsDto(
    @SerializedName("penalty_points") val penaltyPoints: Int = 0,
    @SerializedName("reward_points") val rewardPoints: Int = 0,
)

data class MenteeBusiStatsDto(
    @SerializedName("uzur_syari_count") val uzurSyariCount: Int = 0,
    @SerializedName("izin_count") val izinCount: Int = 0,
    @SerializedName("tidak_hadir_count") val tidakHadirCount: Int = 0,
    @SerializedName("tahfidz_logs_count") val tahfidzLogsCount: Int = 0,
    @SerializedName("certification_status") val certificationStatus: String? = null,
    @SerializedName("tahfidz_juz_achieved") val tahfidzJuzAchieved: Double? = null,
)

data class MenteeSummary360Dto(
    @SerializedName("student") val student: MenteeStudentHeaderDto = MenteeStudentHeaderDto(),
    @SerializedName("assignment") val assignment: MentorAssignmentDto? = null,
    @SerializedName("attendance_last_30_days") val attendanceLast30Days: MenteeAttendanceStatsDto = MenteeAttendanceStatsDto(),
    @SerializedName("discipline") val discipline: MenteeDisciplineStatsDto = MenteeDisciplineStatsDto(),
    @SerializedName("busi") val busi: MenteeBusiStatsDto = MenteeBusiStatsDto(),
    @SerializedName("habit_7_kasiat_averages") val habit7KasiatAverages: Map<String, Double?> = emptyMap(),
    @SerializedName("mentoring_logs_count") val mentoringLogsCount: Int = 0,
    @SerializedName("recent_logs") val recentLogs: List<MentorMentoringLogDto> = emptyList(),
)

data class CarryOverAssignmentsResultDto(
    @SerializedName("copied_count") val copiedCount: Int = 0,
    @SerializedName("skipped_count") val skippedCount: Int = 0,
)

data class StudentMentoringPortalDto(
    @SerializedName("assignment") val assignment: MentorAssignmentDto? = null,
    @SerializedName("logs") val logs: List<MentorMentoringLogDto> = emptyList(),
)

// Request payloads

data class BusiExceptionInput(
    @SerializedName("student_id") val studentId: Long,
    @SerializedName("status") val status: String,
    @SerializedName("notes") val notes: String? = null,
)

data class RecordBusiDailyRequest(
    @SerializedName("classroom_id") val classroomId: Long,
    @SerializedName("record_date") val recordDate: String? = null,
    @SerializedName("activity_type") val activityType: String,
    @SerializedName("surah_name") val surahName: String? = null,
    @SerializedName("ayah_range") val ayahRange: String? = null,
    @SerializedName("total_students") val totalStudents: Int? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("exceptions") val exceptions: List<BusiExceptionInput> = emptyList(),
)

data class SubmitMorningCharityRequest(
    @SerializedName("classroom_id") val classroomId: Long,
    @SerializedName("collection_date") val collectionDate: String? = null,
    @SerializedName("amount") val amount: Double,
    @SerializedName("charity_campaign_id") val charityCampaignId: Long? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class VerifyMorningCharityRequest(
    @SerializedName("charity_campaign_id") val charityCampaignId: Long? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class RejectMorningCharityRequest(
    @SerializedName("reason") val reason: String,
)

data class UpsertIslamicCertificationRequest(
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("tahfidz_juz_achieved") val tahfidzJuzAchieved: Double? = null,
    @SerializedName("btaq_predicate") val btaqPredicate: String? = null,
    @SerializedName("ibadah_practice_predicate") val ibadahPracticePredicate: String? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class VerifyIslamicCertificationRequest(
    @SerializedName("certificate_number") val certificateNumber: String? = null,
)

data class AssignMentorTeacherRequest(
    @SerializedName("teacher_id") val teacherId: Long,
    @SerializedName("student_id") val studentId: Long,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class CarryOverMentorAssignmentsRequest(
    @SerializedName("from_school_year_id") val fromSchoolYearId: Long,
    @SerializedName("to_school_year_id") val toSchoolYearId: Long,
)

data class RecordMentoringLogRequest(
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("session_date") val sessionDate: String? = null,
    @SerializedName("domain") val domain: String,
    @SerializedName("habit_scores") val habitScores: Map<String, Int>? = null,
    @SerializedName("summary") val summary: String,
    @SerializedName("follow_up_action") val followUpAction: String? = null,
    @SerializedName("escalate_to_bk") val escalateToBk: Boolean? = null,
    @SerializedName("visible_to_parent") val visibleToParent: Boolean? = null,
)
