package com.gshanka.healthvault.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.Key
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

class VaultKeyManager(
    private val context: Context
) {
    private val secureRandom = SecureRandom()
    private val preferences: SharedPreferences by lazy { createPreferences() }

    fun getOrCreatePassphrase(): ByteArray {
        val wrappedPassphrase = preferences.getString(KEY_WRAPPED_PASSPHRASE, null)
        val encodedIv = preferences.getString(KEY_GCM_IV, null)
        val wrapperKey = getOrCreateWrapperKey()

        if (wrappedPassphrase == null && encodedIv == null) {
            return createAndStorePassphrase(wrapperKey)
        }

        val iv = Base64.decode(
            checkNotNull(encodedIv) { "Vault passphrase IV is missing" },
            Base64.NO_WRAP
        )
        val ciphertext = Base64.decode(
            checkNotNull(wrappedPassphrase) { "Wrapped vault passphrase is missing" },
            Base64.NO_WRAP
        )
        return decryptPassphrase(iv, ciphertext, wrapperKey)
    }

    private fun createAndStorePassphrase(wrapperKey: Key): ByteArray {
        val passphrase = ByteArray(PASSPHRASE_SIZE_BYTES)
        secureRandom.nextBytes(passphrase)
        return try {
            val cipher = newCipher()
            cipher.init(Cipher.ENCRYPT_MODE, wrapperKey)
            val ciphertext = cipher.doFinal(passphrase)
            val stored = preferences.edit()
                .putString(KEY_GCM_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .commit()
            if (!stored) {
                throw IllegalStateException("Unable to store the vault passphrase")
            }
            passphrase
        } catch (error: GeneralSecurityException) {
            passphrase.fill(0)
            throw IllegalStateException("Unable to encrypt the vault passphrase", error)
        } catch (error: IllegalStateException) {
            passphrase.fill(0)
            throw error
        }
    }

    private fun decryptPassphrase(iv: ByteArray, ciphertext: ByteArray, wrapperKey: Key): ByteArray {
        return try {
            val cipher = newCipher()
            cipher.init(Cipher.DECRYPT_MODE, wrapperKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (error: GeneralSecurityException) {
            throw IllegalStateException("Unable to decrypt the vault passphrase", error)
        }
    }

    private fun getOrCreateWrapperKey(): Key {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER)
            keyStore.load(null)
            keyStore.getKey(WRAPPER_KEY_ALIAS, null)?.let { return it }
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                WRAPPER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(false)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (error: GeneralSecurityException) {
            throw IllegalStateException("Android Keystore is unavailable", error)
        } catch (error: IOException) {
            throw IllegalStateException("Android Keystore is unavailable", error)
        }
    }

    private fun createPreferences(): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFERENCES_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (error: GeneralSecurityException) {
            throw IllegalStateException("Encrypted preferences are unavailable", error)
        } catch (error: IOException) {
            throw IllegalStateException("Encrypted preferences are unavailable", error)
        }
    }

    private fun newCipher(): Cipher = Cipher.getInstance(TRANSFORMATION)

    private companion object {
        const val PASSPHRASE_SIZE_BYTES = 32
        const val GCM_TAG_LENGTH_BITS = 128
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val WRAPPER_KEY_ALIAS = "healthvault_vault_wrapper"
        const val PREFERENCES_NAME = "healthvault_vault_keys"
        const val KEY_WRAPPED_PASSPHRASE = "wrapped_passphrase"
        const val KEY_GCM_IV = "gcm_iv"
    }
}
