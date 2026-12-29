package com.tomafier.ui.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomafier.R
import com.tomafier.data.remote.TITLE_CHAR_LIMIT
import com.tomafier.data.repository.TomafierRepository
import com.tomafier.domain.model.MediaResult
import com.tomafier.domain.model.MediaType
import com.tomafier.domain.model.TitleCandidate
import com.tomafier.ui.CatalogOutcome
import com.tomafier.ui.MediaSelector
import com.tomafier.ui.ProblemNotice
import com.tomafier.ui.catalogOperation
import com.tomafier.ui.mediaLabel

private data class Search(val title: String, val type: MediaType, val attempt: Int = 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RematchSheet(
    item: MediaResult,
    initialType: MediaType,
    repository: TomafierRepository,
    onDismiss: () -> Unit,
    onSettings: () -> Unit,
    onCandidate: (TitleCandidate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember(item) { mutableStateOf(item.extractedTitle) }
    var search by
        remember(item, initialType) { mutableStateOf(Search(item.extractedTitle, initialType)) }
    var outcome by remember(search) { mutableStateOf<CatalogOutcome<List<TitleCandidate>>?>(null) }
    LaunchedEffect(search, repository) {
        outcome = catalogOperation { repository.searchCandidates(search.title, search.type) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                RematchForm(
                    title,
                    search.type,
                    { title = it },
                    { type -> search = search.copy(title = title, type = type) },
                    { search = search.copy(title = title, attempt = search.attempt + 1) },
                )
            }
            when (val current = outcome) {
                null -> item { CircularProgressIndicator() }
                is CatalogOutcome.Error -> item { ProblemNotice(current.problem, onSettings) }
                is CatalogOutcome.Success -> {
                    if (current.value.isEmpty())
                        item { Text(stringResource(R.string.no_candidates)) }
                    items(current.value, key = { it.tmdbId }) { candidate ->
                        ListItem(
                            headlineContent = { Text(candidate.title) },
                            supportingContent = {
                                Text(
                                    listOfNotNull(mediaLabel(candidate.mediaType), candidate.year)
                                        .joinToString(" · ")
                                )
                            },
                            modifier = Modifier.clickable { onCandidate(candidate) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RematchForm(
    title: String,
    type: MediaType,
    onTitle: (String) -> Unit,
    onType: (MediaType) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.rematch), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            title,
            { onTitle(it.take(TITLE_CHAR_LIMIT)) },
            label = { Text(stringResource(R.string.search_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        MediaSelector(type, onType)
        Button(
            enabled = title.isNotBlank(),
            onClick = {
                focus.clearFocus()
                onSearch()
            },
        ) {
            Text(stringResource(R.string.search))
        }
    }
}
