package com.tomafier

import android.content.Intent
import android.os.BadParcelableException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tomafier.domain.util.ARTICLE_TEXT_LIMIT
import com.tomafier.ui.TomafierNavigation
import com.tomafier.ui.theme.TomafierTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class MainActivity : ComponentActivity() {
    private val shares = Channel<String>(Channel.CONFLATED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receiveShare(intent)
        val container = (application as TomafierApp).container
        val incoming = shares.receiveAsFlow()
        setContent { TomafierTheme { TomafierNavigation(container, incoming) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveShare(intent)
    }

    private fun receiveShare(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val text =
            try {
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.take(ARTICLE_TEXT_LIMIT)?.toString()
            } catch (_: BadParcelableException) {
                null
            }
        if (!text.isNullOrBlank()) shares.trySend(text)
    }
}
