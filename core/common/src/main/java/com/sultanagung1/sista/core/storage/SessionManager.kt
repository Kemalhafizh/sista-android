package com.sultanagung1.sista.core.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.security.KeyStore
import java.util.Base64
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sulaone_session_prefs")

interface TokenCipher {
    fun encrypt(plainToken: String): String?
    fun decrypt(encryptedToken: String): String?
}

class AndroidKeyStoreTokenCipher : TokenCipher {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "sista_auth_token_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128
    }

    private val isHostJvmTestRuntime: Boolean by lazy {
        val vmName = System.getProperty("java.vm.name").orEmpty()
        val vendor = System.getProperty("java.specification.vendor").orEmpty()
        !vmName.contains("Dalvik", ignoreCase = true) && !vendor.contains("Android", ignoreCase = true)
    }

    private val jvmFallbackKey: SecretKey by lazy {
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                existing
            } else {
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }
        } catch (e: Exception) {
            if (isHostJvmTestRuntime) jvmFallbackKey else throw e
        }
    }

    override fun encrypt(plainToken: String): String? {
        if (plainToken.isEmpty()) return null
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(plainToken.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encryptedBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encryptedBytes, 0, combined, iv.size, encryptedBytes.size)
            Base64.getEncoder().encodeToString(combined)
        } catch (_: Exception) {
            null
        }
    }

    override fun decrypt(encryptedToken: String): String? {
        if (encryptedToken.isBlank()) return null
        return try {
            val combined = Base64.getDecoder().decode(encryptedToken)
            if (combined.size <= GCM_IV_LENGTH) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val cipherBytes = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            val decrypted = cipher.doFinal(cipherBytes)
            String(decrypted, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}

class SessionManager(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher = AndroidKeyStoreTokenCipher()
) {

    constructor(
        context: Context,
        tokenCipher: TokenCipher = AndroidKeyStoreTokenCipher()
    ) : this(context.dataStore, tokenCipher)

    companion object {
        val KEY_AUTH_TOKEN = stringPreferencesKey("auth_token")
        val KEY_AUTH_TOKEN_ENCRYPTED = stringPreferencesKey("auth_token_encrypted")
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_ROLE = stringPreferencesKey("user_role")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_USER_IDENTIFIER = stringPreferencesKey("user_identifier") // NISN or NIP
        val KEY_USER_CLASSROOM = stringPreferencesKey("user_classroom")
        val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val KEY_SENSITIVE_PROTECTION_ENABLED = booleanPreferencesKey("sensitive_protection_enabled")
        val KEY_REMEMBERED_IDENTIFIER = stringPreferencesKey("remembered_identifier")
        val KEY_REMEMBERED_USER_ID = stringPreferencesKey("remembered_user_id")
        val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_APP_THEME = stringPreferencesKey("app_theme")
        val KEY_FONT_SCALE = floatPreferencesKey("font_scale")
        val KEY_DYSLEXIC_MODE = booleanPreferencesKey("dyslexic_mode")
        val KEY_HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val KEY_REFRESH_RATE_MODE = stringPreferencesKey("refresh_rate_mode")
        val KEY_FAVORITE_MODULE_IDS = stringSetPreferencesKey("favorite_module_ids")
        // Last capability list the server sent (JSON), for offline starts.
        val KEY_CAPABILITIES = stringPreferencesKey("capabilities_json")
        val KEY_MUST_CHANGE_PASSWORD = booleanPreferencesKey("must_change_password")
    }

    val authTokenFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val encrypted = preferences[KEY_AUTH_TOKEN_ENCRYPTED]
            if (!encrypted.isNullOrBlank()) {
                val decrypted = try {
                    tokenCipher.decrypt(encrypted)
                } catch (_: Exception) {
                    null
                }
                if (!decrypted.isNullOrBlank()) {
                    decrypted
                } else {
                    runCatching {
                        dataStore.edit { mutable ->
                            mutable.remove(KEY_AUTH_TOKEN_ENCRYPTED)
                            mutable.remove(KEY_AUTH_TOKEN)
                            mutable[KEY_IS_LOGGED_IN] = false
                        }
                    }
                    null
                }
            } else {
                val plain = preferences[KEY_AUTH_TOKEN]
                if (!plain.isNullOrBlank()) {
                    val newlyEncrypted = try {
                        tokenCipher.encrypt(plain)
                    } catch (_: Exception) {
                        null
                    }
                    runCatching {
                        dataStore.edit { mutable ->
                            mutable.remove(KEY_AUTH_TOKEN)
                            if (!newlyEncrypted.isNullOrBlank()) {
                                mutable[KEY_AUTH_TOKEN_ENCRYPTED] = newlyEncrypted
                            } else {
                                mutable.remove(KEY_AUTH_TOKEN_ENCRYPTED)
                                mutable[KEY_IS_LOGGED_IN] = false
                            }
                        }
                    }
                    if (!newlyEncrypted.isNullOrBlank()) plain else null
                } else {
                    null
                }
            }
        }

    suspend fun getAuthToken(): String? = authTokenFlow.first()

    val userIdFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_USER_ID] }

    val userRoleFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        // backend aliases (orang_tua, kepala_sekolah, siswa) folded
        // into the app's role vocabulary for the screens that still read it.
        // What an account may open comes from the server (CapabilitiesRepository).
        .map { preferences -> com.sultanagung1.sista.ui.navigation.UserRoles.normalize(preferences[KEY_USER_ROLE]) }

    val userNameFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_USER_NAME] }

    val userIdentifierFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_USER_IDENTIFIER] }

    val userClassroomFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_USER_CLASSROOM] }

    val isLoggedInFlow: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_IS_LOGGED_IN] ?: false }

    val isBiometricEnabledFlow: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_BIOMETRIC_ENABLED] ?: false }

    val isSensitiveProtectionEnabledFlow: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_SENSITIVE_PROTECTION_ENABLED] ?: true }

    val rememberedIdentifierFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_REMEMBERED_IDENTIFIER] }

    /** Survives logout (unlike [userIdFlow]) so biometric quick-login keeps working after sign-out. */
    val rememberedUserIdFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_REMEMBERED_USER_ID] }

    val appLanguageFlow: Flow<String> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_APP_LANGUAGE] ?: "id" }

    val appThemeFlow: Flow<String> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_APP_THEME] ?: "SYSTEM" }

    val fontScaleFlow: Flow<Float> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_FONT_SCALE] ?: 1.0f }

    val isDyslexicModeFlow: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_DYSLEXIC_MODE] ?: false }

    val isHighContrastFlow: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_HIGH_CONTRAST] ?: false }

    suspend fun saveAuthSession(
        token: String,
        role: String,
        name: String,
        email: String,
        identifier: String,
        userId: String? = null,
        classroom: String? = null
    ) {
        val encrypted = try {
            tokenCipher.encrypt(token)
        } catch (_: Exception) {
            null
        }
        dataStore.edit { preferences ->
            preferences.remove(KEY_AUTH_TOKEN)
            if (!encrypted.isNullOrBlank()) {
                preferences[KEY_AUTH_TOKEN_ENCRYPTED] = encrypted
                preferences[KEY_IS_LOGGED_IN] = true
            } else {
                preferences.remove(KEY_AUTH_TOKEN_ENCRYPTED)
                preferences[KEY_IS_LOGGED_IN] = false
            }
            preferences[KEY_USER_ROLE] = role
            preferences[KEY_USER_NAME] = name
            preferences[KEY_USER_EMAIL] = email
            preferences[KEY_USER_IDENTIFIER] = identifier
            preferences[KEY_REMEMBERED_IDENTIFIER] = identifier
            if (!userId.isNullOrBlank()) {
                preferences[KEY_USER_ID] = userId
                preferences[KEY_REMEMBERED_USER_ID] = userId
            }
            if (!classroom.isNullOrBlank()) {
                preferences[KEY_USER_CLASSROOM] = classroom
            }
        }
    }

    /**
     * Stable per-install identifier used for biometric device registration
     * (backend correlates it with a registered public key). Generated once
     * and persisted - not derived from ANDROID_ID to avoid cross-app tracking.
     */
    suspend fun getOrCreateDeviceId(): String {
        val existing = dataStore.data.first()[KEY_DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        dataStore.edit { preferences ->
            preferences[KEY_DEVICE_ID] = generated
        }
        return generated
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setSensitiveProtectionEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SENSITIVE_PROTECTION_ENABLED] = enabled
        }
    }

    suspend fun saveRememberedIdentifier(identifier: String) {
        dataStore.edit { preferences ->
            preferences[KEY_REMEMBERED_IDENTIFIER] = identifier
        }
    }

    suspend fun saveLanguagePreference(languageCode: String) {
        dataStore.edit { preferences ->
            preferences[KEY_APP_LANGUAGE] = languageCode
        }
    }

    suspend fun saveThemePreference(themeMode: String) {
        dataStore.edit { preferences ->
            preferences[KEY_APP_THEME] = themeMode
        }
    }

    suspend fun saveFontScalePreference(scale: Float) {
        dataStore.edit { preferences ->
            preferences[KEY_FONT_SCALE] = scale
        }
    }

    suspend fun saveDyslexicModePreference(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_DYSLEXIC_MODE] = enabled
        }
    }

    suspend fun saveHighContrastPreference(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_HIGH_CONTRAST] = enabled
        }
    }

    val refreshRateModeFlow: Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_REFRESH_RATE_MODE] }

    suspend fun saveRefreshRateMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[KEY_REFRESH_RATE_MODE] = mode
        }
    }

    val favoriteModuleIdsFlow: Flow<Set<String>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_FAVORITE_MODULE_IDS] ?: emptySet() }

    suspend fun toggleFavoriteModule(moduleId: String) {
        dataStore.edit { preferences ->
            val current = preferences[KEY_FAVORITE_MODULE_IDS] ?: emptySet()
            preferences[KEY_FAVORITE_MODULE_IDS] = if (moduleId in current) current - moduleId else current + moduleId
        }
    }

    /** The saved capability list, or null (never saved / signed out). */
    suspend fun readCapabilitiesJson(): String? = dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .first()[KEY_CAPABILITIES]

    /**
     * Save what the server said this account may use, and the role it
     * reported with it: the server's role replaces whatever was stored at
     * login, so the app never runs on a stale or guessed role.
     */
    suspend fun saveCapabilities(json: String, role: String) {
        dataStore.edit { preferences ->
            preferences[KEY_CAPABILITIES] = json
            if (role.isNotBlank()) preferences[KEY_USER_ROLE] = role
        }
    }

    val mustChangePasswordFlow: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> preferences[KEY_MUST_CHANGE_PASSWORD] ?: false }

    suspend fun setMustChangePassword(required: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_MUST_CHANGE_PASSWORD] = required
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            val keepBiometricQuickLogin = preferences[KEY_BIOMETRIC_ENABLED] == true
            preferences.remove(KEY_CAPABILITIES)
            preferences.remove(KEY_MUST_CHANGE_PASSWORD)
            preferences.remove(KEY_AUTH_TOKEN)
            preferences.remove(KEY_AUTH_TOKEN_ENCRYPTED)
            preferences.remove(KEY_USER_ID)
            preferences.remove(KEY_USER_ROLE)
            preferences.remove(KEY_USER_NAME)
            preferences.remove(KEY_USER_EMAIL)
            preferences.remove(KEY_USER_IDENTIFIER)
            preferences.remove(KEY_USER_CLASSROOM)
            preferences.remove(KEY_FAVORITE_MODULE_IDS)
            if (!keepBiometricQuickLogin) {
                preferences.remove(KEY_REMEMBERED_IDENTIFIER)
                preferences.remove(KEY_REMEMBERED_USER_ID)
            }
            preferences[KEY_IS_LOGGED_IN] = false
        }
    }
}
