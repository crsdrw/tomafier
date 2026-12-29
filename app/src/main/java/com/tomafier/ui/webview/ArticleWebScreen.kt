package com.tomafier.ui.webview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tomafier.R
import com.tomafier.data.html.PageSnapshot
import com.tomafier.domain.util.articleUri
import com.tomafier.ui.PageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val SETTLE_MS = 900L
private const val LOAD_TIMEOUT_MS = 20_000L
private const val SNAPSHOT_TIMEOUT_MS = 5_000L

@Composable
internal fun ArticleWebScreen(
    request: PageRequest,
    visible: Boolean,
    onSnapshot: (PageSnapshot?) -> Unit,
    modifier: Modifier = Modifier,
) {
    key(request) {
        Column(modifier) {
            var browser by remember { mutableStateOf<ArticleBrowser?>(null) }
            var capture by remember { mutableStateOf(false) }
            val active = browser
            val onComplete by rememberUpdatedState(onSnapshot)
            val status = active?.pageStatus?.collectAsStateWithLifecycle()?.value
            if (status?.status != PageStatus.CRASHED) {
                AndroidView(
                    factory = { context ->
                        ArticleBrowser(context).also {
                            browser = it
                            it.open(request.url, visible)
                        }
                    },
                    modifier = Modifier.fillMaxSize().weight(1f),
                    onReset = null,
                    onRelease = ArticleBrowser::release,
                )
            }
            if (visible) {
                BrowserControls(
                    status =
                        status ?: BrowserStatus(PageStatus.LOADING, articleUri(request.url)?.host),
                    capturing = capture,
                    onClick = { capture = true },
                )
            }
            LaunchedEffect(active, visible, capture) {
                if (active == null) return@LaunchedEffect
                if (!visible) onComplete(active.awaitSnapshot())
                else if (capture)
                    onComplete(withTimeoutOrNull(SNAPSHOT_TIMEOUT_MS) { active.snapshot() })
            }
        }
    }
}

@Composable
private fun BrowserControls(
    status: BrowserStatus,
    capturing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        status.host?.let { Text(it) }
        Text(
            stringResource(
                if (status.status == PageStatus.FAILED || status.status == PageStatus.CRASHED)
                    R.string.page_load_failed
                else R.string.webview_notice
            )
        )
        Button(onClick = onClick, enabled = status.status == PageStatus.READY && !capturing) {
            Text(stringResource(R.string.extract_this_page))
        }
    }
}

private suspend fun ArticleBrowser.awaitSnapshot(): PageSnapshot? =
    withTimeoutOrNull(LOAD_TIMEOUT_MS) {
        val ready = pageStatus.first { it.status != PageStatus.LOADING }
        if (ready.status != PageStatus.READY) return@withTimeoutOrNull null
        delay(SETTLE_MS)
        snapshot()
    }
