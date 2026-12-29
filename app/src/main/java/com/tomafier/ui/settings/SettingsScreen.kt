package com.tomafier.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tomafier.R
import com.tomafier.data.local.prefs.AppSettings

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onEdit: (AppSettings) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    maintenance: @Composable () -> Unit = {},
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.settings_privacy))
        if (state.error) {
            Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
        }
        if (state.loading) {
            if (state.error) {
                Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            } else {
                CircularProgressIndicator()
            }
        } else {
            SettingsFields(state.settings, onEdit, enabled = !state.saving)
            Button(onClick = onSave, enabled = !state.saving) {
                Text(stringResource(R.string.save))
            }
            if (state.saved) Text(stringResource(R.string.saved))
        }
        maintenance()
    }
}

@Composable
private fun SettingsFields(
    settings: AppSettings,
    onEdit: (AppSettings) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SecretField(
            value = settings.openRouterKey,
            label = stringResource(R.string.openrouter_key),
            enabled = enabled,
            onChange = {
                onEdit(AppSettings(it, settings.modelId, settings.tmdbToken, settings.mdbListKey))
            },
        )
        OutlinedTextField(
            value = settings.modelId,
            onValueChange = {
                onEdit(
                    AppSettings(settings.openRouterKey, it, settings.tmdbToken, settings.mdbListKey)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.openrouter_model)) },
            enabled = enabled,
            singleLine = true,
        )
        SecretField(
            value = settings.tmdbToken,
            label = stringResource(R.string.tmdb_token),
            enabled = enabled,
            onChange = {
                onEdit(
                    AppSettings(settings.openRouterKey, settings.modelId, it, settings.mdbListKey)
                )
            },
        )
        SecretField(
            value = settings.mdbListKey,
            label = stringResource(R.string.mdblist_key),
            enabled = enabled,
            onChange = {
                onEdit(
                    AppSettings(settings.openRouterKey, settings.modelId, settings.tmdbToken, it)
                )
            },
        )
    }
}

@Composable
private fun SecretField(
    value: String,
    label: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation =
            if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) {
                Text(stringResource(if (visible) R.string.hide else R.string.show))
            }
        },
    )
}
