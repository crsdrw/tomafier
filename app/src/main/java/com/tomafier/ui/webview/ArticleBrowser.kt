package com.tomafier.ui.webview

import android.content.Context
import android.view.View
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.tomafier.data.html.MAX_HTML_CHARS
import com.tomafier.data.html.PageSnapshot
import com.tomafier.data.html.decodeSnapshot
import com.tomafier.domain.util.articleUri
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine

private const val CAPTURE_SCRIPT =
    """
    (function () {
        var root = document.documentElement;
        return [location.href, document.title.slice(0, 200),
            root ? root.outerHTML.slice(0, $MAX_HTML_CHARS) : ''];
    })()
"""

internal enum class PageStatus {
    LOADING,
    READY,
    FAILED,
    CRASHED,
}

internal data class BrowserStatus(val status: PageStatus, val host: String? = null)

internal class ArticleBrowser(context: Context) : WebView(context) {
    private val current = MutableStateFlow(BrowserStatus(PageStatus.LOADING))
    val pageStatus = current.asStateFlow()
    private var rendererGone = false
    private var released = false

    init {
        if (!isInEditMode) configure()
        webViewClient = ArticleClient()
    }

    // This view has no JavaScript interfaces, file/content access, or native intent forwarding.
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private fun configure() {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(false)
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(this@ArticleBrowser, false)
        }
    }

    fun open(articleUrl: String, visible: Boolean) {
        if (!visible) {
            visibility = View.INVISIBLE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        val safe = articleUri(articleUrl)
        if (safe == null) fail() else loadUrl("https:${safe.rawSchemeSpecificPart}")
    }

    suspend fun snapshot(): PageSnapshot? = suspendCancellableCoroutine { continuation ->
        val expected = if (released || rendererGone) null else url
        if (current.value.status != PageStatus.READY || expected == null) {
            continuation.resume(null)
        } else {
            evaluateJavascript(CAPTURE_SCRIPT) { json ->
                if (continuation.isActive) {
                    val page =
                        decodeSnapshot(json)?.takeIf {
                            !released &&
                                !rendererGone &&
                                url == expected &&
                                it.url == expected &&
                                current.value.status == PageStatus.READY
                        }
                    continuation.resume(page)
                }
            }
        }
    }

    fun release() {
        released = true
        if (!rendererGone) stopLoading()
        destroy()
        CookieManager.getInstance().flush()
    }

    private fun fail() {
        current.value = current.value.copy(status = PageStatus.FAILED)
    }

    private inner class ArticleClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
            !isHttps(request.url.toString())

        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
            if (isHttps(url)) {
                current.value = BrowserStatus(PageStatus.LOADING, articleUri(url)?.host)
            } else {
                view.stopLoading()
                fail()
            }
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (isHttps(url) && url == view.url && current.value.status != PageStatus.FAILED) {
                current.value = BrowserStatus(PageStatus.READY, articleUri(url)?.host)
                CookieManager.getInstance().flush()
            }
        }

        override fun onReceivedError(
            view: WebView,
            request: WebResourceRequest,
            error: WebResourceError,
        ) {
            if (request.isForMainFrame) fail()
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            rendererGone = true
            current.value = current.value.copy(status = PageStatus.CRASHED)
            visibility = View.INVISIBLE
            return true
        }
    }
}

private fun isHttps(url: String): Boolean =
    articleUri(url)?.scheme.equals("https", ignoreCase = true)

internal fun clearArticleCookies(onDone: () -> Unit) {
    CookieManager.getInstance().apply {
        removeAllCookies {
            flush()
            onDone()
        }
    }
}
