package com.tomafier.ui.results

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.tomafier.R
import com.tomafier.data.html.PageSnapshot
import com.tomafier.data.repository.TomafierRepository
import com.tomafier.domain.model.ArticleResult
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.util.RottenTomatoesUrlBuilder
import com.tomafier.ui.PageRequest
import com.tomafier.ui.ProblemNotice
import com.tomafier.ui.ResultEdit
import com.tomafier.ui.ResultState
import com.tomafier.ui.articleLabel
import com.tomafier.ui.toUiProblem
import com.tomafier.ui.webview.ArticleWebScreen

@Composable
internal fun ResultsScreen(
    state: ResultState,
    repository: TomafierRepository,
    onUnblock: () -> Unit,
    onSettings: () -> Unit,
    onRetry: () -> Unit,
    onSnapshot: (PageRequest, PageSnapshot?) -> Unit,
    onEditResult: (ResultEdit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        val page = state.page
        if (page != null && !state.needsPageHelp) {
            ArticleWebScreen(
                page,
                visible = false,
                onSnapshot = { onSnapshot(page, it) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (state.result == null) {
            ResultsStatus(state, onUnblock, onRetry, onSettings)
        } else {
            ArticleResults(state, state.result, repository, onSettings, onEditResult)
        }
    }
}

@Composable
private fun ResultsStatus(
    state: ResultState,
    onUnblock: () -> Unit,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StageStatus(state.stage)
        state.error?.let { ProblemNotice(it, onSettings) }
        if (state.needsPageHelp) {
            Text(stringResource(R.string.page_help))
            Button(onClick = onUnblock) { Text(stringResource(R.string.unblock_page)) }
            Button(onClick = onRetry) { Text(stringResource(R.string.retry_extraction)) }
        }
        if (state.stage == null && state.error == null && !state.needsPageHelp) {
            Text(stringResource(R.string.article_unavailable))
        }
    }
}

@Composable
private fun ArticleResults(
    state: ResultState,
    result: ArticleResult,
    repository: TomafierRepository,
    onSettings: () -> Unit,
    onEditResult: (ResultEdit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var order by rememberSaveable(result.article.id) { mutableStateOf(ResultOrder.ARTICLE) }
    var hideUnrated by rememberSaveable(result.article.id) { mutableStateOf(false) }
    var rematchPosition by rememberSaveable(result.article.id) { mutableStateOf<Int?>(null) }
    var browserUnavailable by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val visible =
        remember(result.items, order, hideUnrated) {
            result.items.visibleResults(order, hideUnrated)
        }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            ResultHeader(state, result, { onEditResult(ResultEdit.Refresh) }, onSettings)
            if (browserUnavailable) Text(stringResource(R.string.no_browser))
            SortControls(order, hideUnrated, { order = it }, { hideUnrated = !hideUnrated })
            if (visible.isEmpty())
                Text(
                    stringResource(
                        if (result.items.isEmpty()) R.string.no_recommendations
                        else R.string.no_visible_results
                    )
                )
        }
        items(visible, key = { it.position }) { item ->
            MediaCard(
                item,
                state.stage == null,
                { rematchPosition = item.position },
                { url ->
                    val title = item.match?.title ?: item.extractedTitle
                    browserUnavailable = !openRottenTomatoes(context, url, title)
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    val selected = result.items.firstOrNull { it.position == rematchPosition }
    if (selected != null) {
        RematchSheet(
            selected,
            selected.match?.mediaType ?: result.article.mediaType,
            repository,
            onDismiss = { rematchPosition = null },
            onSettings = {
                rematchPosition = null
                onSettings()
            },
            onCandidate = {
                rematchPosition = null
                onEditResult(ResultEdit.Rematch(selected.position, it))
            },
        )
    }
}

private fun openRottenTomatoes(context: Context, url: String, title: String): Boolean =
    try {
        val destination = RottenTomatoesUrlBuilder.build(url, title)
        CustomTabsIntent.Builder().build().launchUrl(context, destination.toUri())
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

@Composable
private fun ResultHeader(
    state: ResultState,
    result: ArticleResult,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(articleLabel(result.article), style = MaterialTheme.typography.titleLarge)
        Button(onClick = onRefresh, enabled = state.stage == null) {
            Text(stringResource(R.string.refresh_ratings))
        }
        StageStatus(state.stage)
        state.error?.let { ProblemNotice(it, onSettings) }
        result.ratingsWarning?.let {
            Text(stringResource(R.string.partial_ratings))
            ProblemNotice(it.toUiProblem(CatalogService.MDB_LIST), onSettings)
        }
    }
}

@Composable
private fun StageStatus(stage: Int?, modifier: Modifier = Modifier) {
    if (stage != null) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(stage))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SortControls(
    order: ResultOrder,
    hideUnrated: Boolean,
    onOrder: (ResultOrder) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResultOrder.entries.forEach { option ->
            val label =
                when (option) {
                    ResultOrder.ARTICLE -> R.string.article_order
                    ResultOrder.CRITICS -> R.string.critics_order
                    ResultOrder.AUDIENCE -> R.string.audience_order
                }
            FilterChip(
                selected = order == option,
                onClick = { onOrder(option) },
                label = { Text(stringResource(label)) },
            )
        }
        FilterChip(
            selected = hideUnrated,
            onClick = onHide,
            label = { Text(stringResource(R.string.hide_unrated)) },
        )
    }
}
