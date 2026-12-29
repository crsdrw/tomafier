package com.tomafier.domain.util

private val whitespace = Regex("\\s+")

internal fun cleanTitle(value: String): String = value.trim().replace(whitespace, " ")

internal fun normalizeTitle(value: String): String = cleanTitle(value).lowercase()
