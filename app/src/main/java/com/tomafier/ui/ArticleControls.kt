package com.tomafier.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tomafier.R
import com.tomafier.domain.model.ArticleSummary
import com.tomafier.domain.model.MediaType

@Composable
internal fun MediaSelector(
    type: MediaType,
    onSelect: (MediaType) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        MediaType.entries.forEachIndexed { index, candidate ->
            SegmentedButton(
                selected = candidate == type,
                onClick = { onSelect(candidate) },
                shape = SegmentedButtonDefaults.itemShape(index, MediaType.entries.size),
                label = { Text(mediaLabel(candidate)) },
            )
        }
    }
}

@Composable
internal fun ProblemNotice(
    problem: UiProblem,
    onSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val service = problem.service?.let { stringResource(it) }
    Column(modifier) {
        Text(
            if (service == null) stringResource(problem.message)
            else stringResource(problem.message, service),
            color = MaterialTheme.colorScheme.error,
        )
        if (problem.needsSettings && onSettings != null) {
            TextButton(onClick = onSettings) { Text(stringResource(R.string.settings)) }
        }
    }
}

@Composable
internal fun mediaLabel(type: MediaType): String =
    stringResource(if (type == MediaType.MOVIE) R.string.movies else R.string.tv_shows)

@Composable
internal fun articleLabel(article: ArticleSummary): String =
    article.title ?: article.url ?: stringResource(R.string.pasted_article)
