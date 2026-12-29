package com.tomafier.data.local.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun `empty store returns defaults without requesting decryption`() = runTest {
        val cipher = FakeCipher()
        val dataStore =
            PreferenceDataStoreFactory.create(scope = backgroundScope) { settingsFile() }
        val store = SettingsStore(dataStore, cipher, UnconfinedTestDispatcher(testScheduler))

        val settings = store.settings.first()

        assertEquals("openai/gpt-6-luna", settings.modelId)
        assertEquals("", settings.openRouterKey)
        assertEquals("", settings.tmdbToken)
        assertEquals("", settings.mdbListKey)
        assertTrue(cipher.fields.isEmpty())
    }

    @Test
    fun `save delegates every field to cipher and a new store reads persisted settings`() =
        runTest {
            val cipher = FakeCipher()
            val dataStore =
                PreferenceDataStoreFactory.create(scope = backgroundScope) { settingsFile() }
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = SettingsStore(dataStore, cipher, dispatcher)

            store.save(AppSettings(" router ", " custom/model ", " token ", " mdb "))
            val loaded = SettingsStore(dataStore, cipher, dispatcher).settings.first()

            assertEquals("router", loaded.openRouterKey)
            assertEquals("custom/model", loaded.modelId)
            assertEquals("token", loaded.tmdbToken)
            assertEquals("mdb", loaded.mdbListKey)
            assertEquals(
                setOf("openrouter_key", "model_id", "tmdb_token", "mdblist_key"),
                cipher.fields,
            )
            val raw = dataStore.data.first()
            assertEquals(4, raw.asMap().size)
            assertFalse(
                raw[byteArrayPreferencesKey("openrouter_key")]!!.contentEquals(
                    "router".toByteArray()
                )
            )
        }

    @Test
    fun `blank model uses default and empty credentials clear previous values`() = runTest {
        val dataStore =
            PreferenceDataStoreFactory.create(scope = backgroundScope) { settingsFile() }
        val store = SettingsStore(dataStore, FakeCipher(), UnconfinedTestDispatcher(testScheduler))
        store.save(AppSettings("old", "old/model", "old", "old"))
        store.save(AppSettings(modelId = "  "))

        val loaded = store.settings.first()
        assertEquals(AppSettings.DEFAULT_MODEL, loaded.modelId)
        assertEquals("", loaded.openRouterKey)
        assertEquals("", loaded.tmdbToken)
        assertEquals("", loaded.mdbListKey)
    }

    @Test
    fun `encryption failure preserves all previously saved values`() = runTest {
        val cipher = FakeCipher()
        val dataStore =
            PreferenceDataStoreFactory.create(scope = backgroundScope) { settingsFile() }
        val store = SettingsStore(dataStore, cipher, UnconfinedTestDispatcher(testScheduler))
        store.save(AppSettings("original", "original/model", "original", "original"))
        cipher.failEncryption = true

        try {
            store.save(AppSettings("replacement"))
            error("Expected secure storage failure")
        } catch (_: GeneralSecurityException) {
            assertEquals("original", store.settings.first().openRouterKey)
            assertEquals("original/model", store.settings.first().modelId)
        }
    }

    @Test
    fun `read failures propagate without silently resetting credentials`() = runTest {
        val cipher = FakeCipher()
        val dataStore =
            PreferenceDataStoreFactory.create(scope = backgroundScope) { settingsFile() }
        val store = SettingsStore(dataStore, cipher, UnconfinedTestDispatcher(testScheduler))
        store.save(AppSettings("original"))
        cipher.failDecryption = true

        try {
            store.settings.first()
            error("Expected read failure")
        } catch (_: IOException) {
            cipher.failDecryption = false
            assertEquals("original", store.settings.first().openRouterKey)
        }
    }

    private fun settingsFile() = temporaryFolder.root.resolve("settings.preferences_pb")

    // Opaque deterministic tokens test the storage boundary, not Tink's encryption implementation.
    private class FakeCipher : SettingsCipher {
        val fields = mutableSetOf<String>()
        var failEncryption = false
        var failDecryption = false
        private val values = mutableMapOf<String, Pair<String, String>>()

        override fun encrypt(value: String, field: String): ByteArray {
            if (failEncryption && field == "tmdb_token")
                throw GeneralSecurityException("Test failure")
            fields += field
            val token = "opaque-${values.size}"
            values[token] = field to value
            return token.toByteArray()
        }

        override fun decrypt(value: ByteArray, field: String): String {
            if (failDecryption) throw IOException("Test failure")
            val (storedField, plaintext) = checkNotNull(values[value.toString(Charsets.UTF_8)])
            check(storedField == field)
            return plaintext
        }
    }
}
