package com.sultanagung1.sista.data.model

import com.google.gson.annotations.SerializedName

data class WhatsappOtpRequestRequest(
    @SerializedName("identifier") val identifier: String
)

data class WhatsappOtpChallengeData(
    @SerializedName("phone_masked") val phoneMasked: String? = null,
    @SerializedName("expires_in_minutes") val expiresInMinutes: Int = 5
)

data class WhatsappOtpResetRequest(
    @SerializedName("identifier") val identifier: String,
    @SerializedName("otp") val otp: String,
    @SerializedName("password") val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String
)

data class ChangePasswordRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("password") val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String
)

data class ChangePasswordData(
    @SerializedName("must_change_password") val mustChangePassword: Boolean = false
)

data class UpdateContactRequest(
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("email") val email: String? = null
)

data class UpdateContactData(
    @SerializedName("uuid") val uuid: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null
)
