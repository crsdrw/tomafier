package com.tomafier.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tomafier.R
import com.tomafier.data.repository.TomafierRepository
import com.tomafier.ui.CatalogOutcome
import com.tomafier.ui.ProblemNotice
import com.tomafier.ui.catalogOperation
import com.tomafier.ui.webview.clearArticleCookies
import kotlinx.coroutines.launch

private enum class LocalData(@StringRes val label: Int, @StringRes val confirmation: Int) {
    RATINGS(R.string.clear_ratings, R.string.clear_ratings_confirmation),
    COOKIES(R.string.clear_cookies, R.string.clear_cookies_confirmation),
}

@Composable
internal fun CacheControls(
    repository: TomafierRepository,
    onClearRatingsComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pending by remember { mutableStateOf<LocalData?>(null) }
    var outcome by remember { mutableStateOf<CatalogOutcome<Unit>?>(null) }
    var clearing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(modifier) {
        LocalData.entries.forEach { data ->
            OutlinedButton(onClick = { pending = data }, enabled = !clearing) {
                Text(stringResource(data.label))
            }
        }
        when (val current = outcome) {
            is CatalogOutcome.Error -> ProblemNotice(current.problem, null)
            is CatalogOutcome.Success -> Text(stringResource(R.string.local_data_cleared))
            null -> Unit
        }
    }
    pending?.let { data ->
        ClearDialog(
            data,
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                outcome = null
                clearing = true
                if (data == LocalData.COOKIES) {
                    clearArticleCookies {
                        outcome = CatalogOutcome.Success(Unit)
                        clearing = false
                    }
                } else {
                    scope.launch {
                        val result = catalogOperation { repository.clearRatingCache() }
                        if (result is CatalogOutcome.Success) onClearRatingsComplete()
                        outcome = result
                        clearing = false
                    }
                }
            },
        )
    }
}

@Composable
private fun ClearDialog(
    data: LocalData,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(data.label)) },
        text = { Text(stringResource(data.confirmation)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.clear)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
