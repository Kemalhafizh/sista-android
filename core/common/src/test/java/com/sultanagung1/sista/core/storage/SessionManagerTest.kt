package com.sultanagung1.sista.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class SessionManagerTest {

    private class InMemoryPreferencesDataStore(
        initial: Preferences = emptyPreferences()
    ) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    @Test
    fun `saveAuthSession stores token encrypted under auth_token_encrypted and never plain auth_token`() = runBlocking {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = AndroidKeyStoreTokenCipher()
        val sessionManager = SessionManager(dataStore, cipher)

        sessionManager.saveAuthSession(
            token = "sanctum-secret-token-2026",
            role = "student",
            name = "Ahmad",
            email = "ahmad@sultanagung1.sch.id",
            identifier = "0012345678",
            userId = "42",
            classroom = "XII MIPA 1"
        )

        val rawPrefs = dataStore.data.first()
        assertNull("Plain auth_token must never be written", rawPrefs[SessionManager.KEY_AUTH_TOKEN])
        val storedEncrypted = rawPrefs[SessionManager.KEY_AUTH_TOKEN_ENCRYPTED]
        assertNotNull("Encrypted token must be stored under auth_token_encrypted", storedEncrypted)
        assertNotEquals("Stored value must not be plaintext", "sanctum-secret-token-2026", storedEncrypted)
        assertTrue(sessionManager.isLoggedInFlow.first())

        assertEquals("sanctum-secret-token-2026", sessionManager.getAuthToken())
    }

    @Test
    fun `legacy plain auth_token is automatically migrated to auth_token_encrypted and deleted`() = runBlocking {
        val dataStore = InMemoryPreferencesDataStore()
        dataStore.edit { prefs ->
            prefs[SessionManager.KEY_AUTH_TOKEN] = "legacy-plain-token-789"
            prefs[SessionManager.KEY_IS_LOGGED_IN] = true
        }

        val cipher = AndroidKeyStoreTokenCipher()
        val sessionManager = SessionManager(dataStore, cipher)

        val migratedToken = sessionManager.authTokenFlow.first()
        assertEquals("legacy-plain-token-789", migratedToken)

        val rawAfterMigration = dataStore.data.first()
        assertNull("Plain auth_token must be removed after migration", rawAfterMigration[SessionManager.KEY_AUTH_TOKEN])
        val encrypted = rawAfterMigration[SessionManager.KEY_AUTH_TOKEN_ENCRYPTED]
        assertNotNull("Encrypted token must be populated after migration", encrypted)
        assertNotEquals("legacy-plain-token-789", encrypted)

        assertEquals("legacy-plain-token-789", sessionManager.authTokenFlow.first())
    }

    @Test
    fun `decryption failure cleans up session keys and returns null without crashing`() = runBlocking {
        val dataStore = InMemoryPreferencesDataStore()
        dataStore.edit { prefs ->
            prefs[SessionManager.KEY_AUTH_TOKEN_ENCRYPTED] = "corrupted-ciphertext-after-restore"
            prefs[SessionManager.KEY_IS_LOGGED_IN] = true
        }

        val throwingCipher = object : TokenCipher {
            override fun encrypt(plainToken: String): String = "enc:$plainToken"
            override fun decrypt(encryptedToken: String): String? {
                throw AEADBadTagException("Keystore key invalidated after device restore")
            }
        }

        val sessionManager = SessionManager(dataStore, throwingCipher)
        val token = sessionManager.authTokenFlow.first()
        assertNull("Corrupted or undecryptable token must return null", token)

        val rawAfterFailure = dataStore.data.first()
        assertNull(rawAfterFailure[SessionManager.KEY_AUTH_TOKEN_ENCRYPTED])
        assertNull(rawAfterFailure[SessionManager.KEY_AUTH_TOKEN])
        assertFalse(sessionManager.isLoggedInFlow.first())
    }

    @Test
    fun `androidKeyStoreTokenCipher roundTripsAndRejectsTamperedData`() {
        val cipher = AndroidKeyStoreTokenCipher()
        val encrypted = cipher.encrypt("token-abc-123")
        assertNotNull(encrypted)
        assertNotEquals("token-abc-123", encrypted)
        assertEquals("token-abc-123", cipher.decrypt(encrypted!!))
        assertNull(cipher.decrypt("invalid-base64-payload!!"))
    }
}
