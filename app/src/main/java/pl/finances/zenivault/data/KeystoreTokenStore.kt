package pl.finances.zenivault.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Tokeny zaszyfrowane AES-GCM kluczem, który nie opuszcza Android Keystore. */
class KeystoreTokenStore(context: Context) : TokenStore {
    private val preferences = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    override fun load(): Tokens? {
        val stored = preferences.getString(KEY_TOKENS, null) ?: return null
        return try {
            val bytes = Base64.decode(stored, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV_BYTES))
            Json.decodeFromString<Tokens>(String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES)))
        } catch (e: Exception) {
            // Klucz mógł zniknąć po przywróceniu systemu. Wystarczy zalogować się ponownie.
            save(null)
            null
        }
    }

    override fun save(tokens: Tokens?) {
        if (tokens == null) {
            preferences.edit().remove(KEY_TOKENS).apply()
            return
        }
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val encrypted = cipher.doFinal(Json.encodeToString(Tokens.serializer(), tokens).toByteArray())
            preferences.edit()
                .putString(KEY_TOKENS, Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP))
                .apply()
        } catch (e: Exception) {
            // Bez zapisu sesja działa do zamknięcia aplikacji; tokenów nie zapisujemy jawnie.
            preferences.edit().remove(KEY_TOKENS).apply()
        }
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_ALIAS = "zenivault_session"
        const val KEY_TOKENS = "tokens"
        const val IV_BYTES = 12
    }
}
