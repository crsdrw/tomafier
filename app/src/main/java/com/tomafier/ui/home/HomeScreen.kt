package com.tomafier.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tomafier.R
import com.tomafier.ui.HomeState
import com.tomafier.ui.MediaSelector
import com.tomafier.ui.articleLabel
import com.tomafier.ui.mediaLabel
import kotlinx.coroutines.launch

@Composable
internal fun HomeScreen(
    state: HomeState,
    onEdit: (HomeState) -> Unit,
    onAnalyze: () -> Unit,
    onArticle: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ArticleForm(state, onEdit, onAnalyze) }
        item {
            Text(
                stringResource(R.string.recent_articles),
                style = MaterialTheme.typography.titleLarge,
            )
            state.historyError?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error)
            }
            if (state.history.isEmpty() && state.historyError == null)
                Text(stringResource(R.string.no_history))
        }
        items(state.history, key = { it.id }) { article ->
            ListItem(
                headlineContent = { Text(articleLabel(article), maxLines = 2) },
                supportingContent = { Text(mediaLabel(article.mediaType)) },
                modifier = Modifier.clickable { onArticle(article.id) },
            )
        }
    }
}

@Composable
private fun ArticleForm(
    state: HomeState,
    onEdit: (HomeState) -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.home_intro))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.asText,
                onClick = { onEdit(state.copy(asText = !state.asText)) },
                label = { Text(stringResource(R.string.use_article_text)) },
            )
            TextButton(
                onClick = {
                    scope.launch {
                        val clip = clipboard.getClipEntry()?.clipData
                        if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0).text?.toString()?.let {
                                onEdit(state.copy(input = it))
                            }
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.paste))
            }
        }
        OutlinedTextField(
            value = state.input,
            onValueChange = { onEdit(state.copy(input = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text(
                    stringResource(
                        if (state.asText) R.string.article_text else R.string.article_url
                    )
                )
            },
            minLines = if (state.asText) 3 else 1,
            maxLines = if (state.asText) 6 else 2,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = if (state.asText) KeyboardType.Text else KeyboardType.Uri
                ),
        )
        MediaSelector(state.type, { onEdit(state.copy(type = it)) })
        Text(stringResource(R.string.analysis_privacy), style = MaterialTheme.typography.bodySmall)
        Button(
            enabled = state.input.isNotBlank(),
            onClick = {
                focus.clearFocus()
                onAnalyze()
            },
        ) {
            Text(stringResource(R.string.analyze))
        }
    }
}
