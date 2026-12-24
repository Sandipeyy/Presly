package com.sandip.presly.preference

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.tencent.mmkv.MMKV

/**
 * Keeps the Discord session token in Android Keystore-backed encrypted preferences.
 *
 * The legacy MMKV value is removed only after the encrypted copy has been committed.
 */
internal object SecureTokenStorage {
    private const val PREFERENCES_FILE = "presly_secure_tokens"
    private const val TOKEN_KEY = "discord_session_token"

    @Volatile
    private var preferences: SharedPreferences? = null

    @Volatile
    private var legacyPreferences: MMKV? = null

    @Synchronized
    fun initialize(context: Context, legacyPreferencesArg: MMKV) {
        if (preferences != null) return
        legacyPreferences = legacyPreferences ?: legacyPreferencesArg

        try {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val encrypted = EncryptedSharedPreferences.create(
                context.applicationContext,
                PREFERENCES_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            val legacyToken = legacyPreferencesArg.decodeString(Prefs.TOKEN, null)
            val encryptedToken = encrypted.getString(TOKEN_KEY, null)

            if (encryptedToken.isNullOrEmpty() && !legacyToken.isNullOrEmpty()) {
                val saved = encrypted.edit().putString(TOKEN_KEY, legacyToken).commit()
                if (!saved) return
            }

            // Remove the plaintext copy only after encrypted storage is confirmed.
            if (!legacyToken.isNullOrEmpty()) {
                legacyPreferencesArg.removeValueForKey(Prefs.TOKEN)
            }
            preferences = encrypted
        } catch (_: Exception) {
            // Keep the legacy value untouched if setup or migration fails.
            preferences = null
        }
    }

    fun getToken(): String = try {
        preferences?.getString(TOKEN_KEY, null).orEmpty()
    } catch (_: Exception) {
        ""
    }

    fun setToken(token: String) {
        val store = checkNotNull(preferences) {
            "Secure token storage is not available"
        }
        check(store.edit().putString(TOKEN_KEY, token).commit()) {
            "Could not persist the Discord token securely"
        }
    }

    fun removeToken() {
        try {
            preferences?.edit()?.remove(TOKEN_KEY)?.commit()
        } finally {
            // Logout must also clear an unmigrated plaintext token if encrypted storage failed to initialize.
            legacyPreferences?.removeValueForKey(Prefs.TOKEN)
        }
    }
}
