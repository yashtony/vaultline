package com.yashtony.vaultline.data.local

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists JWT tokens in an AES-256-GCM encrypted SharedPreferences instance.
 * Tokens never touch plaintext disk.
 */
@Singleton
class TokenStore @Inject constructor(@ApplicationContext private val ctx: Context) {

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            ctx,
            "vaultline_tokens",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    suspend fun save(accessToken: String, refreshToken: String) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putString(KEY_ACCESS,  accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .apply()
    }

    suspend fun accessToken():  String? = withContext(Dispatchers.IO) { prefs.getString(KEY_ACCESS,  null) }
    suspend fun refreshToken(): String? = withContext(Dispatchers.IO) { prefs.getString(KEY_REFRESH, null) }

    suspend fun clear() = withContext(Dispatchers.IO) { prefs.edit().clear().apply() }

    suspend fun isLoggedIn(): Boolean = !accessToken().isNullOrBlank()

    private companion object {
        const val KEY_ACCESS  = "access_token"
        const val KEY_REFRESH = "refresh_token"
    }
}
