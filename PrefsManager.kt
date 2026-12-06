package com.mikuassistant.data

import android.content.Context
import android.content.SharedPreferences

/**
 * All Miku Assistant settings in one place. The API key never leaves the
 * device except inside the HTTPS request body sent directly to the
 * endpoint the user configured.
 */
class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("miku_prefs", Context.MODE_PRIVATE)

    // --- 1. Нейросеть и API ---
    var provider: String
        get() = prefs.getString(KEY_PROVIDER, "Gemini (через OpenRouter)") ?: ""
        set(value) = prefs.edit().putString(KEY_PROVIDER, value).apply()

    var endpoint: String
        get() = prefs.getString(KEY_ENDPOINT, "https://openrouter.ai/api/v1/chat/completions") ?: ""
        set(value) = prefs.edit().putString(KEY_ENDPOINT, value).apply()

    var model: String
        get() = prefs.getString(KEY_MODEL, "gemini-3.5-flash-lite") ?: ""
        set(value) = prefs.edit().putString(KEY_MODEL, value).apply()

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value).apply()

    // --- 2. Характер и память ---
    var persona: String
        get() = prefs.getString(
            KEY_PERSONA,
            "Ты – дружелюбная, живая и остроумная пиксельная Хацунэ Мику, помощник на Android."
        ) ?: ""
        set(value) = prefs.edit().putString(KEY_PERSONA, value).apply()

    var memoryNote: String
        get() = prefs.getString(KEY_MEMORY, "Называть меня создателем") ?: ""
        set(value) = prefs.edit().putString(KEY_MEMORY, value).apply()

    // --- 3. Режимы, звук и печать ---
    /** AGENT = may use the accessibility service to act on screen; CHAT_ONLY = talk only. */
    var mode: Mode
        get() = Mode.valueOf(prefs.getString(KEY_MODE, Mode.CHAT_ONLY.name)!!)
        set(value) = prefs.edit().putString(KEY_MODE, value.name).apply()

    var safeModeConfirmActions: Boolean
        get() = prefs.getBoolean(KEY_SAFE_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_SAFE_MODE, value).apply()

    var blipSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_BLIP, true)
        set(value) = prefs.edit().putBoolean(KEY_BLIP, value).apply()

    var ttsEnabled: Boolean
        get() = prefs.getBoolean(KEY_TTS, false)
        set(value) = prefs.edit().putBoolean(KEY_TTS, value).apply()

    var blipVolumePercent: Int
        get() = prefs.getInt(KEY_BLIP_VOLUME, 60)
        set(value) = prefs.edit().putInt(KEY_BLIP_VOLUME, value).apply()

    var typeDelayMs: Int
        get() = prefs.getInt(KEY_TYPE_DELAY, 28)
        set(value) = prefs.edit().putInt(KEY_TYPE_DELAY, value).apply()

    // --- История ---
    var chatHistoryJson: String
        get() = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        set(value) = prefs.edit().putString(KEY_HISTORY, value).apply()

    fun clearHistory() {
        prefs.edit().putString(KEY_HISTORY, "[]").apply()
    }

    enum class Mode { AGENT_FULL_CONTROL, CHAT_ONLY }

    companion object {
        private const val KEY_PROVIDER = "provider"
        private const val KEY_ENDPOINT = "endpoint"
        private const val KEY_MODEL = "model"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_PERSONA = "persona"
        private const val KEY_MEMORY = "memory"
        private const val KEY_MODE = "mode"
        private const val KEY_SAFE_MODE = "safe_mode"
        private const val KEY_BLIP = "blip_enabled"
        private const val KEY_TTS = "tts_enabled"
        private const val KEY_BLIP_VOLUME = "blip_volume"
        private const val KEY_TYPE_DELAY = "type_delay"
        private const val KEY_HISTORY = "chat_history"
    }
}
