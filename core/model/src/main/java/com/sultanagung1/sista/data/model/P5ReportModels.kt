package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Student identity header inside GET /api/v1/p5/report.
 */
data class P5ReportStudentInfo(
    val uuid: String = "",
    val name: String? = null,
    val nis: String? = null,
    val nisn: String? = null,
    val classroom: String? = null,
    @SerializedName("grade_level") val gradeLevel: String? = null,
)

/**
 * Canonical school year reference inside GET /api/v1/p5/report.
 */
data class P5ReportSchoolYearInfo(
    val id: Long = 0L,
    val name: String = "",
)

/**
 * Single dimension achievement row on a P5 project report.
 * Unassessed dimensions keep [predicate] as null instead of fabricating a grade.
 */
data class P5DimensionAssessmentItem(
    @SerializedName("project_dimension_id") val projectDimensionId: Long = 0L,
    @SerializedName("dimension_id") val dimensionId: Long = 0L,
    @SerializedName("dimension_name") val dimensionName: String = "",
    val element: String? = null,
    @SerializedName("sub_element") val subElement: String? = null,
    @SerializedName("target_achievement") val targetAchievement: String? = null,
    val predicate: String? = null,
    @SerializedName("predicate_label") val predicateLabel: String? = null,
    @SerializedName("assessor_name") val assessorName: String? = null,
    @SerializedName("assessed_at") val assessedAt: String? = null,
) {
    val isAssessed: Boolean
        get() = !predicate.isNullOrBlank()
}

/**
 * Single Kurikulum Merdeka P5 project report card entry for a student.
 */
data class P5ProjectReportItem(
    val uuid: String = "",
    val title: String = "",
    @SerializedName("theme_code") val themeCode: String? = null,
    @SerializedName("theme_label") val themeLabel: String? = null,
    val description: String? = null,
    @SerializedName("grade_level") val gradeLevel: String? = null,
    val phase: String? = null,
    val status: String? = null,
    @SerializedName("coordinator_name") val coordinatorName: String? = null,
    val dimensions: List<P5DimensionAssessmentItem> = emptyList(),
    @SerializedName("process_notes") val processNotes: String? = null,
    @SerializedName("note_assessor_name") val noteAssessorName: String? = null,
)

/**
 * Top-level payload of GET /api/v1/p5/report.
 */
data class P5StudentReportData(
    val student: P5ReportStudentInfo = P5ReportStudentInfo(),
    @SerializedName("school_year") val schoolYear: P5ReportSchoolYearInfo? = null,
    val phase: String? = null,
    @SerializedName("predicates_legend") val predicatesLegend: Map<String, String> = emptyMap(),
    val projects: List<P5ProjectReportItem> = emptyList(),
)
