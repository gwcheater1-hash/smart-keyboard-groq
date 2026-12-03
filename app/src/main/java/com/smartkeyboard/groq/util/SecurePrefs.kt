package com.smartkeyboard.groq.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePrefs(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (t: Throwable) {
        // Keystore / Tink can fail on some ROMs. A plain prefs fallback keeps
        // the keyboard usable instead of killing the process.
        context.getSharedPreferences(FALLBACK_FILE, Context.MODE_PRIVATE)
    }

    var apiKey: String
        get() = safeGetString(KEY_API_KEY, "")
        set(value) = safePutString(KEY_API_KEY, value)

    var model: String
        get() = safeGetString(KEY_MODEL, DEFAULT_MODEL)
        set(value) = safePutString(KEY_MODEL, value)

    private fun safeGetString(key: String, fallback: String): String =
        runCatching { prefs.getString(key, fallback) }.getOrNull().orEmpty()

    private fun safePutString(key: String, value: String) {
        runCatching { prefs.edit().putString(key, value).apply() }
    }

    companion object {
        private const val FILE_NAME = "groq_secure_prefs"
        private const val FALLBACK_FILE = "groq_secure_prefs_fallback"
        private const val KEY_API_KEY = "groq_api_key"
        private const val KEY_MODEL = "groq_model"
        const val DEFAULT_MODEL = "llama-3.3-70b-versatile"
    }
}

class AppPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    var aiEnabled: Boolean
        get() = runCatching { prefs.getBoolean(KEY_AI_ENABLED, true) }.getOrDefault(true)
        set(value) {
            runCatching { prefs.edit().putBoolean(KEY_AI_ENABLED, value).apply() }
        }

    var clipboardHistoryEnabled: Boolean
        get() = runCatching { prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true) }.getOrDefault(true)
        set(value) {
            runCatching { prefs.edit().putBoolean(KEY_CLIPBOARD_ENABLED, value).apply() }
        }

    var clipboardJson: String
        get() = runCatching { prefs.getString(KEY_CLIPBOARD_JSON, "[]") }.getOrNull().orEmpty()
        set(value) {
            runCatching { prefs.edit().putString(KEY_CLIPBOARD_JSON, value).apply() }
        }

    companion object {
        private const val KEY_AI_ENABLED = "ai_enabled"
        private const val KEY_CLIPBOARD_ENABLED = "clipboard_enabled"
        private const val KEY_CLIPBOARD_JSON = "clipboard_json"
    }
}
