package com.tomafier.data.local.prefs

// Deliberately not a data class: generated toString() must not expose credentials in logs.
class AppSettings(
    val openRouterKey: String = "",
    val modelId: String = DEFAULT_MODEL,
    val tmdbToken: String = "",
    val mdbListKey: String = "",
) {
    companion object {
        const val DEFAULT_MODEL = "openai/gpt-6-luna"
    }
}
