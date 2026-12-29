package com.tomafier.ui.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tomafier.R
import com.tomafier.domain.model.MediaResult
import com.tomafier.domain.util.RottenTomatoesUrlBuilder
import com.tomafier.ui.mediaLabel
import com.tomafier.ui.theme.OnPopcornYellow
import com.tomafier.ui.theme.OnTomatoRed
import com.tomafier.ui.theme.PopcornYellow
import com.tomafier.ui.theme.TomatoRed

private const val FRESH_THRESHOLD = 60

@Composable
internal fun MediaCard(
    item: MediaResult,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = item.match?.title ?: item.extractedTitle
    Card(onClick = { onLink(item.rottenTomatoesUrl) }, modifier = modifier) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Poster(item.match?.posterPath)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                val match = item.match
                if (match == null) {
                    item.extractedYear?.let { Text(it.toString()) }
                    Text(stringResource(R.string.unmatched))
                } else {
                    Text(listOfNotNull(mediaLabel(match.mediaType), match.year).joinToString(" · "))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ScoreBadge(
                        stringResource(R.string.tomatometer),
                        item.scores.tomatometer,
                        audience = false,
                    )
                    ScoreBadge(
                        stringResource(R.string.popcornmeter),
                        item.scores.popcornmeter,
                        audience = true,
                    )
                }
            }
            MediaMenu(title, canRematch, onRematch, onLink)
        }
    }
}

@Composable
private fun Poster(path: String?, modifier: Modifier = Modifier) {
    Surface(
        modifier.width(60.dp).height(90.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val url = posterUrl(path)
            if (url == null)
                Text(
                    stringResource(R.string.no_poster),
                    style = MaterialTheme.typography.labelSmall,
                )
            else
                AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun MediaMenu(
    title: String,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.title_actions, title)
    Box(modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = label },
        ) {
            Text(
                "⋮",
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.titleLarge,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.rematch)) },
                enabled = canRematch,
                onClick = {
                    expanded = false
                    onRematch()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.open_rt_search)) },
                onClick = {
                    expanded = false
                    onLink(RottenTomatoesUrlBuilder.build(null, title))
                },
            )
        }
    }
}

@Composable
private fun ScoreBadge(
    label: String,
    score: Int?,
    audience: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) =
        when {
            score == null -> colors.surfaceVariant to colors.onSurfaceVariant
            score >= FRESH_THRESHOLD && audience -> PopcornYellow to OnPopcornYellow
            score >= FRESH_THRESHOLD -> TomatoRed to OnTomatoRed
            else -> colors.surfaceContainerHighest to colors.onSurfaceVariant
        }
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        color = background,
        contentColor = foreground,
    ) {
        Text(
            if (score == null) stringResource(R.string.unrated_score, label)
            else stringResource(R.string.rated_score, label, score),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
