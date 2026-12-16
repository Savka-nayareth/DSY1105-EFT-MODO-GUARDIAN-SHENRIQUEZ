package com.example.modoguardian.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object ServerConfigStore {

    data class Config(
        val url: String,
        val key: String
    )

    private const val ALIAS = "guardian_server_config"
    private const val PREFS = "guardian_server_preferences"

    private fun keystore(): KeyStore =
        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }

    private fun clave(): SecretKey {

        val existente = keystore()
            .getKey(ALIAS, null) as? SecretKey

        if (existente != null) return existente

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .build()
        )

        return generator.generateKey()
    }

    fun guardar(
        context: Context,
        url: String,
        key: String
    ) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(Cipher.ENCRYPT_MODE, clave())
        cipher.updateAAD(url.toByteArray(Charsets.UTF_8))

        val cifrado = cipher.doFinal(
            key.toByteArray(Charsets.UTF_8)
        )

        val guardado = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).edit()
            .putString("url", url)
            .putString(
                "key",
                Base64.encodeToString(cifrado, Base64.NO_WRAP)
            )
            .putString(
                "iv",
                Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            )
            .commit()

        check(guardado)
    }

    fun cargar(context: Context): Config? = runCatching {

        val prefs = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        )

        val url = requireNotNull(prefs.getString("url", null))
        val key = requireNotNull(prefs.getString("key", null))
        val iv = requireNotNull(prefs.getString("iv", null))

        val secret = keystore().getKey(
            ALIAS, null
        ) as SecretKey

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            secret,
            GCMParameterSpec(
                128,
                Base64.decode(iv, Base64.NO_WRAP)
            )
        )

        cipher.updateAAD(url.toByteArray(Charsets.UTF_8))

        val original = cipher.doFinal(
            Base64.decode(key, Base64.NO_WRAP)
        )

        Config(url, String(original, Charsets.UTF_8))

    }.getOrNull()
}
