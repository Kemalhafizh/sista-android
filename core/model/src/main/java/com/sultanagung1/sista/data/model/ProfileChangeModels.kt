package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Response payload of GET /api/v1/profile-change-requests.
 */
data class ProfileChangeIndexData(
    val targets: List<ProfileChangeTarget> = emptyList(),
    val requests: List<ProfileChangeRequestItem> = emptyList(),
)

/**
 * Metadata of an editable verified identity field.
 */
data class ProfileChangeFieldMeta(
    val label: String = "",
    @SerializedName("dapodik_column") val dapodikColumn: String? = null,
)

/**
 * Selectable identity owner target (student, employee, or user account) and its current values.
 */
data class ProfileChangeTarget(
    @SerializedName("target_type") val targetType: String = "user",
    @SerializedName("target_id") val targetId: Long = 0L,
    val label: String = "",
    @SerializedName("current_values") val currentValues: Map<String, String?> = emptyMap(),
    val fields: Map<String, ProfileChangeFieldMeta> = emptyMap(),
)

/**
 * Single identity profile change request item returned by ProfileChangeRequestApiController.
 */
data class ProfileChangeRequestItem(
    val id: Long = 0L,
    val uuid: String = "",
    @SerializedName("target_type") val targetType: String = "user",
    @SerializedName("target_id") val targetId: Long = 0L,
    @SerializedName("target_name") val targetName: String? = null,
    @SerializedName("field_name") val fieldName: String = "",
    @SerializedName("field_label") val fieldLabel: String? = null,
    @SerializedName("old_value") val oldValue: String? = null,
    @SerializedName("new_value") val newValue: String = "",
    val reason: String? = null,
    @SerializedName("has_evidence") val hasEvidence: Boolean = false,
    @SerializedName("evidence_url") val evidenceUrl: String? = null,
    val status: String = "pending",
    @SerializedName("reviewed_by_name") val reviewedByName: String? = null,
    @SerializedName("reviewed_at") val reviewedAt: String? = null,
    @SerializedName("review_notes") val reviewNotes: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)
