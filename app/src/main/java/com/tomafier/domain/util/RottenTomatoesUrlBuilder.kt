package com.tomafier.domain.util

import java.net.URI
import java.net.URISyntaxException
import java.net.URLEncoder

object RottenTomatoesUrlBuilder {
    private const val HOST = "www.rottentomatoes.com"
    private const val ORIGIN = "https://$HOST"

    fun build(rawUrl: String?, title: String): String {
        val candidate = rawUrl?.trim().orEmpty()
        val uri = parse(candidate)
        return when {
            uri?.scheme == "https" && HOST.equals(uri.rawAuthority, ignoreCase = true) -> candidate
            uri != null &&
                !uri.isAbsolute &&
                uri.rawAuthority == null &&
                (candidate.startsWith("/m/") || candidate.startsWith("/tv/")) -> ORIGIN + candidate
            else -> "$ORIGIN/search?search=${URLEncoder.encode(title, "UTF-8").replace("+", "%20")}"
        }
    }

    private fun parse(candidate: String): URI? =
        try {
            URI(candidate)
        } catch (_: URISyntaxException) {
            null
        }
}
