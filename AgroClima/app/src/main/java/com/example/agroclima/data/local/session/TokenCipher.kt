package com.example.agroclima.data.local.session

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TokenCipher {
    fun encrypt(token: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getKey(createIfMissing = true))
        val encryptedToken = cipher.doFinal(token.toByteArray(StandardCharsets.UTF_8))
        val encryptedWithIv = cipher.iv + encryptedToken
        return Base64.encodeToString(encryptedWithIv, Base64.NO_WRAP)
    }

    fun decrypt(encryptedToken: String): String {
        val encryptedWithIv = Base64.decode(encryptedToken, Base64.NO_WRAP)
        if (encryptedWithIv.size <= IV_LENGTH_BYTES) {
            throw GeneralSecurityException("Encrypted session token is incomplete.")
        }

        val iv = encryptedWithIv.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertext = encryptedWithIv.copyOfRange(IV_LENGTH_BYTES, encryptedWithIv.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(createIfMissing = false),
            GCMParameterSpec(TAG_LENGTH_BITS, iv)
        )
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun getKey(createIfMissing: Boolean): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply {
            load(null)
        }
        val existingKey = keyStore.getKey(KEY_ALIAS, null)
        if (existingKey != null) {
            return existingKey as? SecretKey
                ?: throw GeneralSecurityException("Stored session key has an invalid type.")
        }
        if (!createIfMissing) {
            throw GeneralSecurityException("Stored session key is unavailable.")
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        )
        return keyGenerator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "agroclima_session_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH_BYTES = 12
        const val KEY_SIZE_BITS = 256
        const val TAG_LENGTH_BITS = 128
    }
}
