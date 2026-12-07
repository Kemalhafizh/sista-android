# ==============================================================================
# Sulaone Enterprise SuperApp - R8 & ProGuard Optimization Rules
# SMA Islam Sultan Agung 1 Semarang
# ==============================================================================

# 1. General Code Optimization & Shrinking
-optimizationpasses 5
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-verbose

# 2. Keep Data Models & Serialized Objects (Gson & Kotlin Metadata)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keep class kotlin.Metadata { *; }
-keepclassmembers enum * { *; }

-keep class com.sultanagung1.sista.data.model.** { *; }
-keepclassmembers class com.sultanagung1.sista.data.model.** { <fields>; <methods>; }
-keep class com.sultanagung1.sista.core.network.ApiEnvelope { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep class * implements java.io.Serializable { *; }

# 3. Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn kotlinx.coroutines.**
-keep class retrofit2.** { *; }
-keep interface com.sultanagung1.sista.data.api.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# 4. Room Database Entities, DAOs & Local Storage
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.sultanagung1.sista.data.local.** { *; }

# 5. Jetpack Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# 6. Biometrics & Play Services
-keep class androidx.biometric.** { *; }
-keep class com.google.android.gms.** { *; }

# 7. Strip sensitive debug logs in Release build
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# 8. Home-screen widget snapshot & local JSON payloads (Gson → SharedPreferences/DataStore)
-keep class com.sultanagung1.sista.core.widget.** { *; }
-keep class com.sultanagung1.sista.core.telemetry.** { *; }
-keep class com.sultanagung1.sista.core.storage.** { *; }
-keep class com.sultanagung1.sista.core.websocket.** { *; }
-keep class com.sultanagung1.sista.ui.counseling.CounselingDraftPayload { *; }
-keep class com.sultanagung1.sista.ui.teacher.JournalDraftPayload { *; }

# 9. Keep WebView @JavascriptInterface callbacks (CbtLatexMathView height sync)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

