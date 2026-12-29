package com.tomafier.data.local.prefs

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplate
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.security.GeneralSecurityException

class TinkSettingsCipher(context: Context) : SettingsCipher {
    // Initialized on the store's IO dispatcher, never while composing a screen.
    private val aead: Aead by lazy {
        AeadConfig.register()
        val manager =
            AndroidKeysetManager.Builder()
                .withSharedPref(context.applicationContext, "settings_keyset", "tomafier_keyset")
                .withKeyTemplate(KeyTemplate.createFrom(PredefinedAeadParameters.AES256_GCM))
                .withMasterKeyUri("android-keystore://tomafier_settings_master")
                .build()
        // Do not accept Tink's unencrypted-keyset fallback if Android Keystore is unavailable.
        if (!manager.isUsingKeystore) throw GeneralSecurityException("Android Keystore unavailable")
        manager.keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    override fun encrypt(value: String, field: String): ByteArray =
        aead.encrypt(value.toByteArray(Charsets.UTF_8), associatedData(field))

    override fun decrypt(value: ByteArray, field: String): String =
        aead.decrypt(value, associatedData(field)).toString(Charsets.UTF_8)

    private fun associatedData(field: String) =
        "tomafier:settings:v1:$field".toByteArray(Charsets.UTF_8)
}
