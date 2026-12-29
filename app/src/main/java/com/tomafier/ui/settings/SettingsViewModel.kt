package com.tomafier.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomafier.data.local.prefs.AppSettings
import com.tomafier.data.local.prefs.SettingsStore
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: Boolean = false,
)

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsUiState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.value = SettingsUiState()
        viewModelScope.launch {
            try {
                mutableState.value =
                    SettingsUiState(settings = store.settings.first(), loading = false)
            } catch (_: IOException) {
                mutableState.value = SettingsUiState(error = true)
            } catch (_: GeneralSecurityException) {
                mutableState.value = SettingsUiState(error = true)
            }
        }
    }

    fun edit(settings: AppSettings) {
        mutableState.update { SettingsUiState(settings = settings, loading = false) }
    }

    fun save() {
        val current = mutableState.value
        if (current.loading || current.saving) return
        mutableState.value = SettingsUiState(current.settings, loading = false, saving = true)
        viewModelScope.launch {
            try {
                store.save(current.settings)
                mutableState.value =
                    SettingsUiState(current.settings, loading = false, saved = true)
            } catch (_: IOException) {
                mutableState.value =
                    SettingsUiState(current.settings, loading = false, error = true)
            } catch (_: GeneralSecurityException) {
                mutableState.value =
                    SettingsUiState(current.settings, loading = false, error = true)
            }
        }
    }
}
