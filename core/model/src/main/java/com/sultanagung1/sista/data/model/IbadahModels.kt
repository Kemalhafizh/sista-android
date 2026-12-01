package com.sultanagung1.sista.data.model

import com.google.gson.TypeAdapter
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter

/**
 * Deserializes backend integer flags (0 = tidak, 1 = munfarid, 2 = berjamaah),
 * standard booleans, and numeric/boolean strings into Kotlin Boolean without
 * crashing Gson when MutabaahLogResource returns integer worship statuses.
 */
class FlexibleBooleanAdapter : TypeAdapter<Boolean>() {
    override fun write(out: JsonWriter, value: Boolean?) {
        if (value == null) {
            out.value(false)
        } else {
            out.value(value)
        }
    }

    override fun read(reader: JsonReader): Boolean {
        return when (reader.peek()) {
            JsonToken.BOOLEAN -> reader.nextBoolean()
            JsonToken.NUMBER -> reader.nextDouble() != 0.0
            JsonToken.STRING -> {
                val raw = reader.nextString().trim().lowercase()
                when {
                    raw == "true" -> true
                    raw == "false" || raw.isEmpty() -> false
                    else -> raw.toDoubleOrNull()?.let { it != 0.0 } ?: false
                }
            }
            JsonToken.NULL -> {
                reader.nextNull()
                false
            }
            else -> {
                reader.skipValue()
                false
            }
        }
    }
}

/**
 * Matches MutabaahLogResource.php: one row per recorded date.
 * Prayer fields accept both integer (0/1/2) and boolean JSON values.
 */
data class MutabaahLogItem(
    @SerializedName("id") val id: Long,
    @SerializedName("item_name") val itemName: String,
    @SerializedName("category") val category: String,
    @SerializedName("is_completed") val isCompleted: Boolean,
    @SerializedName("date") val date: String,
    @SerializedName("score") val score: Double? = null,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_subuh") val sholatSubuh: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_dzuhur") val sholatDzuhur: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_ashar") val sholatAshar: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_maghrib") val sholatMaghrib: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_isya") val sholatIsya: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_dhuha") val sholatDhuha: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sholat_tahajud") val sholatTahajud: Boolean = false,
    @SerializedName("tadarus_pages") val tadarusPages: Int = 0,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("puasa_sunnah") val puasaSunnah: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("sedekah") val sedekah: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("dzikir_pagi") val dzikirPagi: Boolean = false,
    @JsonAdapter(FlexibleBooleanAdapter::class) @SerializedName("dzikir_sore") val dzikirSore: Boolean = false,
    @SerializedName("catatan_harian") val catatanHarian: String? = null
)

/**
 * Request body for POST /api/v1/student/mutabaah.
 * Prayer fields accept 0 (tidak), 1 (munfarid), or 2 (berjamaah).
 */
data class StoreMutabaahRequest(
    @SerializedName("date") val date: String? = null,
    @SerializedName("sholat_subuh") val sholatSubuh: Int = 0,
    @SerializedName("sholat_dzuhur") val sholatDzuhur: Int = 0,
    @SerializedName("sholat_ashar") val sholatAshar: Int = 0,
    @SerializedName("sholat_maghrib") val sholatMaghrib: Int = 0,
    @SerializedName("sholat_isya") val sholatIsya: Int = 0,
    @SerializedName("sholat_dhuha") val sholatDhuha: Int = 0,
    @SerializedName("sholat_tahajud") val sholatTahajud: Int = 0,
    @SerializedName("tadarus_pages") val tadarusPages: Int = 0,
    @SerializedName("puasa_sunnah") val puasaSunnah: Boolean = false,
    @SerializedName("sedekah") val sedekah: Boolean = false,
    @SerializedName("dzikir_pagi") val dzikirPagi: Boolean = false,
    @SerializedName("dzikir_sore") val dzikirSore: Boolean = false,
    @SerializedName("catatan_harian") val catatanHarian: String? = null
) {
    companion object {
        fun fromLogItem(item: MutabaahLogItem): StoreMutabaahRequest = StoreMutabaahRequest(
            date = item.date.takeIf { it.isNotBlank() },
            sholatSubuh = if (item.sholatSubuh) 1 else 0,
            sholatDzuhur = if (item.sholatDzuhur) 1 else 0,
            sholatAshar = if (item.sholatAshar) 1 else 0,
            sholatMaghrib = if (item.sholatMaghrib) 1 else 0,
            sholatIsya = if (item.sholatIsya) 1 else 0,
            sholatDhuha = if (item.sholatDhuha) 1 else 0,
            sholatTahajud = if (item.sholatTahajud) 1 else 0,
            tadarusPages = item.tadarusPages,
            puasaSunnah = item.puasaSunnah,
            sedekah = item.sedekah,
            dzikirPagi = item.dzikirPagi,
            dzikirSore = item.dzikirSore,
            catatanHarian = item.catatanHarian
        )
    }
}

/**
 * Matches TahfidzLogResource.php - real Qur'an memorization (setoran) log,
 * distinct from the audio-recording+grading workflow TahsinRecorderScreen
 * implies; there is no backend support for that workflow yet.
 */
data class TahfidzLogItem(
    @SerializedName("id") val id: Long,
    @SerializedName("surah_name") val surahName: String,
    @SerializedName("surah_number") val surahNumber: Int? = null,
    @SerializedName("from_ayat") val fromAyat: Int? = null,
    @SerializedName("to_ayat") val toAyat: Int? = null,
    @SerializedName("type") val type: String, // ziyadah | murajaah
    @SerializedName("grade") val grade: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("date") val date: String,
    @SerializedName("teacher") val teacher: String
)

data class PrayerSchedule(
    val fajr: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val currentPrayer: String,
    val nextPrayerName: String,
    val nextPrayerCountdown: String
)

data class PrayerTimesResponse(
    @SerializedName("date") val date: String,
    @SerializedName("timezone") val timezone: String = "Asia/Jakarta",
    @SerializedName("location") val location: String? = null,
    @SerializedName("times") val times: PrayerScheduleTimes
)

data class PrayerScheduleTimes(
    @SerializedName("subuh") val subuh: String,
    @SerializedName("dzuhur") val dzuhur: String,
    @SerializedName("ashar") val ashar: String,
    @SerializedName("maghrib") val maghrib: String,
    @SerializedName("isya") val isya: String
)
