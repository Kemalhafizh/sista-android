package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

/**
 * Metadata returned when scanning a school asset QR sticker via GET /api/v1/assets/scan/{asset}.
 */
data class ScannedAssetInfo(
    val uuid: String = "",
    @SerializedName("asset_code") val assetCode: String = "",
    val name: String = "",
    val category: String? = null,
    val room: String? = null,
    val location: String? = null,
    val condition: String? = null,
    val status: String = "available",
) {
    val isAvailable: Boolean
        get() = status == "available"
}

/**
 * Asset damage/maintenance ticket returned by POST /api/v1/assets/scan/{asset}/report
 * and GET /api/v1/assets/damage-reports/my.
 */
data class AssetDamageTicketItem(
    val uuid: String = "",
    @SerializedName("asset_uuid") val assetUuid: String? = null,
    @SerializedName("asset_code") val assetCode: String? = null,
    @SerializedName("asset_name") val assetName: String? = null,
    val room: String? = null,
    @SerializedName("issue_description") val issueDescription: String = "",
    val priority: String = "medium",
    val status: String = "pending",
    @SerializedName("has_photo") val hasPhoto: Boolean = false,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("resolution_notes") val resolutionNotes: String? = null,
    @SerializedName("resolved_at") val resolvedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)
