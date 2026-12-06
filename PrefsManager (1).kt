package com.mikuassistant.data

import android.content.Context

class PrefsManager(context: Context) {
    private val p = context.getSharedPreferences("miku_prefs", Context.MODE_PRIVATE)

    var apiKey: String
        get() = p.getString("api_key", "") ?: ""
        set(value) { p.edit().putString("api_key", value).apply() }

    var endpoint: String
        get() = p.getString("endpoint", "https://api.groq.com/openai/v1/chat/completions") ?: ""
        set(value) { p.edit().putString("endpoint", value).apply() }

    var model: String
        get() = p.getString("model", "openai/gpt-oss-20b") ?: ""
        set(value) { p.edit().putString("model", value).apply() }

    var persona: String
        get() = p.getString("persona", "Ты Мику, дружелюбный помощник. Отвечай по-русски, кратко и понятно.") ?: ""
        set(value) { p.edit().putString("persona", value).apply() }

    var agentMode: Boolean
        get() = p.getBoolean("agent_mode", true)
        set(value) { p.edit().putBoolean("agent_mode", value).apply() }
}
