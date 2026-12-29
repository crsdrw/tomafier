package com.tomafier

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.tomafier.data.local.db.RoomArticleCache
import com.tomafier.data.local.db.TomafierDatabase
import com.tomafier.data.local.prefs.SettingsStore
import com.tomafier.data.local.prefs.TinkSettingsCipher
import com.tomafier.data.remote.CatalogClients
import com.tomafier.data.repository.TomafierRepository
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class TomafierApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {
    val settingsStore = SettingsStore(context.settingsDataStore, TinkSettingsCipher(context))

    val repository: TomafierRepository by lazy {
        val db =
            Room.databaseBuilder(
                    context.applicationContext,
                    TomafierDatabase::class.java,
                    "tomafier.db",
                )
                .build()
        TomafierRepository(
            RoomArticleCache(db),
            CatalogClients.create(),
            { settingsStore.settings.first() },
        )
    }
}
