package com.sultanagung1.sista.data.repository

import com.google.gson.JsonParser

/**
 * The `message` of a Laravel JSON error body ("Anda tidak berwenang memberikan
 * persetujuan pada langkah ini."), so the screen can say why instead of a
 * status code. Null when the body has none.
 */
internal fun serverMessageOf(errorBody: String?): String? = errorBody
    ?.takeIf { it.isNotBlank() }
    ?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() }
    ?.get("message")
    ?.takeIf { it.isJsonPrimitive }
    ?.asString
    ?.takeIf { it.isNotBlank() }

/**
 * Extracts the machine-readable `code` from a Laravel JSON error body
 * (e.g. TWO_FACTOR_REQUIRED, INVALID_TWO_FACTOR_CODE, PASSWORD_CHANGE_REQUIRED,
 * SYSTEM_LOCKDOWN, IP_BLOCKED) so callers can branch without matching localized strings.
 */
fun serverErrorCodeOf(errorBody: String?): String? = errorBody
    ?.takeIf { it.isNotBlank() }
    ?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() }
    ?.get("code")
    ?.takeIf { it.isJsonPrimitive }
    ?.asString
    ?.takeIf { it.isNotBlank() }
