package com.tomafier.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SettingsStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SettingsCipher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val settings: Flow<AppSettings> =
        dataStore.data
            .map { prefs ->
                AppSettings(
                    openRouterKey = read(prefs, OPEN_ROUTER_KEY),
                    modelId = read(prefs, MODEL_ID).ifBlank { AppSettings.DEFAULT_MODEL },
                    tmdbToken = read(prefs, TMDB_TOKEN),
                    mdbListKey = read(prefs, MDB_LIST_KEY),
                )
            }
            .flowOn(dispatcher)

    suspend fun save(settings: AppSettings) =
        withContext(dispatcher) {
            // Encrypt before committing so failures never leave a partially updated settings file.
            val encrypted =
                mapOf(
                    OPEN_ROUTER_KEY to
                        cipher.encrypt(settings.openRouterKey.trim(), OPEN_ROUTER_KEY),
                    MODEL_ID to
                        cipher.encrypt(
                            settings.modelId.trim().ifBlank { AppSettings.DEFAULT_MODEL },
                            MODEL_ID,
                        ),
                    TMDB_TOKEN to cipher.encrypt(settings.tmdbToken.trim(), TMDB_TOKEN),
                    MDB_LIST_KEY to cipher.encrypt(settings.mdbListKey.trim(), MDB_LIST_KEY),
                )
            dataStore.edit { prefs ->
                encrypted.forEach { (field, value) ->
                    prefs[byteArrayPreferencesKey(field)] = value
                }
            }
            Unit
        }

    private fun read(prefs: Preferences, field: String): String =
        prefs[byteArrayPreferencesKey(field)]?.let { cipher.decrypt(it, field) }.orEmpty()

    private companion object {
        const val OPEN_ROUTER_KEY = "openrouter_key"
        const val MODEL_ID = "model_id"
        const val TMDB_TOKEN = "tmdb_token"
        const val MDB_LIST_KEY = "mdblist_key"
    }
}
