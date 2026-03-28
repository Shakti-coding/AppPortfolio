package com.apkportfolio.app.utils

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val KEY_GITHUB_TOKEN = "github_token"
    }

    fun setGithubToken(token: String?) {
        if (token.isNullOrBlank()) {
            prefs.edit().remove(KEY_GITHUB_TOKEN).apply()
        } else {
            prefs.edit().putString(KEY_GITHUB_TOKEN, token).apply()
        }
    }

    fun getGithubToken(): String? = prefs.getString(KEY_GITHUB_TOKEN, null)

    fun hasGithubToken(): Boolean = !getGithubToken().isNullOrBlank()
}
