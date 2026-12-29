package com.tomafier.data.local.prefs

interface SettingsCipher {
    fun encrypt(value: String, field: String): ByteArray

    fun decrypt(value: ByteArray, field: String): String
}
