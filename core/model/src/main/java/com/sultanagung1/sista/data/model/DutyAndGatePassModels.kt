package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Wire models for daily school duty operations, substitute teachers (inval),
 * daily duty logs, student QR gate passes, and morning tardy tracking.
 */

data class DutyBoardPermissionsDto(
    @SerializedName("is_on_duty") val isOnDuty: Boolean = false,
    @SerializedName("can_manage_duty") val canManageDuty: Boolean = false,
    @SerializedName("can_manage_schedules") val canManageSchedules: Boolean = false,
    @SerializedName("can_review_log") val canReviewLog: Boolean = false,
    @SerializedName("can_verify_gate") val canVerifyGate: Boolean = false,
)

data class DutyBoardSummaryDto(
    @SerializedName("duty_teacher_count") val dutyTeacherCount: Int = 0,
    @SerializedName("teachers_on_leave_count") val teachersOnLeaveCount: Int = 0,
    @SerializedName("unassigned_slots_count") val unassignedSlotsCount: Int = 0,
    @SerializedName("substitutions_count") val substitutionsCount: Int = 0,
    @SerializedName("empty_class_count") val emptyClassCount: Int = 0,
    @SerializedName("active_gate_passes_count") val activeGatePassesCount: Int = 0,
    @SerializedName("checked_out_count") val checkedOutCount: Int = 0,
    @SerializedName("tardy_count") val tardyCount: Int = 0,
)

data class DutyTeacherScheduleDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("day_of_week") val dayOfWeek: Int = 1,
    @SerializedName("day_name") val dayName: String? = null,
    @SerializedName("user_id") val userId: Long = 0L,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("teacher_email") val teacherEmail: String? = null,
    @SerializedName("role_type") val roleType: String = "anggota",
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("notes") val notes: String? = null,
)

data class TeacherOnLeaveDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("employee_id") val employeeId: Long? = null,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("type_label") val typeLabel: String? = null,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null,
    @SerializedName("reason") val reason: String? = null,
)

data class UnassignedScheduleSlotDto(
    @SerializedName("schedule_id") val scheduleId: Long = 0L,
    @SerializedName("day") val day: String? = null,
    @SerializedName("session_start") val sessionStart: Int = 1,
    @SerializedName("session_end") val sessionEnd: Int = 1,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("subject_id") val subjectId: Long? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher_id") val teacherId: Long? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("leave_request_id") val leaveRequestId: Long? = null,
    @SerializedName("leave_type") val leaveType: String? = null,
    @SerializedName("leave_reason") val leaveReason: String? = null,
)

data class OverdueSessionAlertDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String? = null,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("subject_id") val subjectId: Long? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher_id") val teacherId: Long? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("substitute_teacher_id") val substituteTeacherId: Long? = null,
    @SerializedName("substitute_teacher_name") val substituteTeacherName: String? = null,
    @SerializedName("jam_ke") val jamKe: Int? = null,
    @SerializedName("scheduled_start") val scheduledStart: String? = null,
    @SerializedName("scheduled_end") val scheduledEnd: String? = null,
    @SerializedName("status") val status: String? = null,
)

data class TeacherSubstitutionDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("duty_date") val dutyDate: String = "",
    @SerializedName("schedule_id") val scheduleId: Long = 0L,
    @SerializedName("class_session_id") val classSessionId: Long? = null,
    @SerializedName("class_session_status") val classSessionStatus: String? = null,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("subject_id") val subjectId: Long? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("session_start") val sessionStart: Int? = null,
    @SerializedName("session_end") val sessionEnd: Int? = null,
    @SerializedName("original_teacher_id") val originalTeacherId: Long? = null,
    @SerializedName("original_teacher_name") val originalTeacherName: String? = null,
    @SerializedName("substitute_teacher_id") val substituteTeacherId: Long? = null,
    @SerializedName("substitute_teacher_name") val substituteTeacherName: String? = null,
    @SerializedName("leave_request_id") val leaveRequestId: Long? = null,
    @SerializedName("mode") val mode: String = "inval_teacher",
    @SerializedName("task_instruction") val taskInstruction: String? = null,
    @SerializedName("status") val status: String = "assigned",
    @SerializedName("honor_eligible") val honorEligible: Boolean = true,
    @SerializedName("assigned_by") val assignedBy: Long? = null,
    @SerializedName("assigned_by_name") val assignedByName: String? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class DailyDutyLogDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
    @SerializedName("duty_date") val dutyDate: String = "",
    @SerializedName("coordinator_id") val coordinatorId: Long? = null,
    @SerializedName("coordinator_name") val coordinatorName: String? = null,
    @SerializedName("summary_notes") val summaryNotes: String? = null,
    @SerializedName("incidents_notes") val incidentsNotes: String? = null,
    @SerializedName("guest_count") val guestCount: Int = 0,
    @SerializedName("empty_class_count") val emptyClassCount: Int = 0,
    @SerializedName("status") val status: String = "draft",
    @SerializedName("submitted_at") val submittedAt: String? = null,
    @SerializedName("reviewed_by") val reviewedBy: Long? = null,
    @SerializedName("reviewed_by_name") val reviewedByName: String? = null,
    @SerializedName("reviewed_at") val reviewedAt: String? = null,
    @SerializedName("review_notes") val reviewNotes: String? = null,
)

data class StudentGatePassDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("uuid") val uuid: String = "",
    @SerializedName("student_id") val studentId: Long = 0L,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("classroom_id") val classroomId: Long? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("pass_date") val passDate: String = "",
    @SerializedName("pass_type") val passType: String = "izin_keluar",
    @SerializedName("pass_type_label") val passTypeLabel: String? = null,
    @SerializedName("reason") val reason: String = "",
    @SerializedName("destination") val destination: String? = null,
    @SerializedName("pickup_person_name") val pickupPersonName: String? = null,
    @SerializedName("pickup_person_relation") val pickupPersonRelation: String? = null,
    @SerializedName("uks_visit_id") val uksVisitId: Long? = null,
    @SerializedName("valid_from") val validFrom: String? = null,
    @SerializedName("expected_return_at") val expectedReturnAt: String? = null,
    @SerializedName("actual_out_at") val actualOutAt: String? = null,
    @SerializedName("actual_return_at") val actualReturnAt: String? = null,
    @SerializedName("late_minutes") val lateMinutes: Int? = null,
    @SerializedName("qr_token") val qrToken: String = "",
    @SerializedName("verify_url") val verifyUrl: String? = null,
    @SerializedName("status") val status: String = "requested",
    @SerializedName("requested_by") val requestedBy: Long? = null,
    @SerializedName("requested_by_name") val requestedByName: String? = null,
    @SerializedName("approved_by") val approvedBy: Long? = null,
    @SerializedName("approved_by_name") val approvedByName: String? = null,
    @SerializedName("approved_at") val approvedAt: String? = null,
    @SerializedName("gate_verified_out_by") val gateVerifiedOutBy: Long? = null,
    @SerializedName("gate_verified_out_by_name") val gateVerifiedOutByName: String? = null,
    @SerializedName("gate_verified_in_by") val gateVerifiedInBy: Long? = null,
    @SerializedName("gate_verified_in_by_name") val gateVerifiedInByName: String? = null,
    @SerializedName("discipline_log_id") val disciplineLogId: Long? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class DutyBoardDataDto(
    @SerializedName("date") val date: String = "",
    @SerializedName("day_name") val dayName: String? = null,
    @SerializedName("day_of_week") val dayOfWeek: Int = 1,
    @SerializedName("permissions") val permissions: DutyBoardPermissionsDto = DutyBoardPermissionsDto(),
    @SerializedName("summary") val summary: DutyBoardSummaryDto = DutyBoardSummaryDto(),
    @SerializedName("duty_teachers") val dutyTeachers: List<DutyTeacherScheduleDto> = emptyList(),
    @SerializedName("teachers_on_leave") val teachersOnLeave: List<TeacherOnLeaveDto> = emptyList(),
    @SerializedName("unassigned_slots") val unassignedSlots: List<UnassignedScheduleSlotDto> = emptyList(),
    @SerializedName("overdue_sessions") val overdueSessions: List<OverdueSessionAlertDto> = emptyList(),
    @SerializedName("substitutions") val substitutions: List<TeacherSubstitutionDto> = emptyList(),
    @SerializedName("gate_passes") val gatePasses: List<StudentGatePassDto> = emptyList(),
    @SerializedName("morning_tardies") val morningTardies: List<StudentGatePassDto> = emptyList(),
    @SerializedName("daily_log") val dailyLog: DailyDutyLogDto? = null,
)

data class InvalTeacherRecapItemDto(
    @SerializedName("teacher_id") val teacherId: Long = 0L,
    @SerializedName("teacher_name") val teacherName: String = "",
    @SerializedName("completed_sessions") val completedSessions: Int = 0,
    @SerializedName("assigned_sessions") val assignedSessions: Int = 0,
    @SerializedName("total_sessions") val totalSessions: Int = 0,
    @SerializedName("total_jp") val totalJp: Int = 0,
)

data class MonthlyInvalRecapDto(
    @SerializedName("period") val period: String = "",
    @SerializedName("year") val year: Int = 0,
    @SerializedName("month") val month: Int = 0,
    @SerializedName("total_substitutions") val totalSubstitutions: Int = 0,
    @SerializedName("teachers") val teachers: List<InvalTeacherRecapItemDto> = emptyList(),
)

data class TardyRecordResultDto(
    @SerializedName("gate_pass") val gatePass: StudentGatePassDto = StudentGatePassDto(),
    @SerializedName("monthly_tardy_count") val monthlyTardyCount: Int = 0,
    @SerializedName("monthly_threshold") val monthlyThreshold: Int = 3,
    @SerializedName("threshold_reached") val thresholdReached: Boolean = false,
    @SerializedName("discipline_log_created") val disciplineLogCreated: Boolean = false,
)

data class PublicGatePassVerificationDto(
    @SerializedName("valid") val valid: Boolean = false,
    @SerializedName("status") val status: String = "",
    @SerializedName("pass_type") val passType: String = "",
    @SerializedName("pass_type_label") val passTypeLabel: String? = null,
    @SerializedName("pass_date") val passDate: String = "",
    @SerializedName("student_masked_name") val studentMaskedName: String? = null,
    @SerializedName("classroom_name") val classroomName: String? = null,
    @SerializedName("valid_from") val validFrom: String? = null,
    @SerializedName("expected_return_at") val expectedReturnAt: String? = null,
    @SerializedName("actual_out_at") val actualOutAt: String? = null,
    @SerializedName("actual_return_at") val actualReturnAt: String? = null,
    @SerializedName("approved_by_name") val approvedByName: String? = null,
)

// Request payloads

data class UpsertDutyScheduleRequest(
    @SerializedName("day_of_week") val dayOfWeek: Int,
    @SerializedName("user_id") val userId: Long,
    @SerializedName("role_type") val roleType: String = "anggota",
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("school_year_id") val schoolYearId: Long? = null,
)

data class AssignSubstitutionRequest(
    @SerializedName("duty_date") val dutyDate: String,
    @SerializedName("schedule_id") val scheduleId: Long,
    @SerializedName("mode") val mode: String,
    @SerializedName("substitute_teacher_id") val substituteTeacherId: Long? = null,
    @SerializedName("leave_request_id") val leaveRequestId: Long? = null,
    @SerializedName("task_instruction") val taskInstruction: String? = null,
    @SerializedName("honor_eligible") val honorEligible: Boolean? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class CancelSubstitutionRequest(
    @SerializedName("reason") val reason: String? = null,
)

data class SaveDailyDutyLogRequest(
    @SerializedName("duty_date") val dutyDate: String,
    @SerializedName("summary_notes") val summaryNotes: String? = null,
    @SerializedName("incidents_notes") val incidentsNotes: String? = null,
    @SerializedName("guest_count") val guestCount: Int? = null,
    @SerializedName("empty_class_count") val emptyClassCount: Int? = null,
)

data class ReviewDailyDutyLogRequest(
    @SerializedName("review_notes") val reviewNotes: String? = null,
)

data class CreateGatePassRequest(
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("pass_date") val passDate: String? = null,
    @SerializedName("pass_type") val passType: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("destination") val destination: String? = null,
    @SerializedName("pickup_person_name") val pickupPersonName: String? = null,
    @SerializedName("pickup_person_relation") val pickupPersonRelation: String? = null,
    @SerializedName("uks_visit_id") val uksVisitId: Long? = null,
    @SerializedName("valid_from") val validFrom: String? = null,
    @SerializedName("expected_return_at") val expectedReturnAt: String? = null,
    @SerializedName("auto_approve") val autoApprove: Boolean? = null,
    @SerializedName("notes") val notes: String? = null,
)

data class GatePassApproveRequest(
    @SerializedName("notes") val notes: String? = null,
)

data class GatePassRejectRequest(
    @SerializedName("reason") val reason: String,
)

data class GatePassQrScanRequest(
    @SerializedName("qr_token") val qrToken: String,
    @SerializedName("notes") val notes: String? = null,
)

data class RecordMorningTardyRequest(
    @SerializedName("student_id") val studentId: Long? = null,
    @SerializedName("student_uuid") val studentUuid: String? = null,
    @SerializedName("pass_date") val passDate: String? = null,
    @SerializedName("arrived_at") val arrivedAt: String? = null,
    @SerializedName("late_minutes") val lateMinutes: Int,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("notes") val notes: String? = null,
)
