package com.mikuassistant.net

import com.mikuassistant.data.PrefsManager
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Talks to any OpenAI/OpenRouter-compatible /chat/completions endpoint.
 * The model, endpoint and key all come from PrefsManager, so switching
 * "Provider" in settings just changes what gets put in this request -
 * nothing here is hard-coded to one vendor.
 */
class ApiClient(private val prefs: PrefsManager) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    interface ReplyCallback {
        /** [spokenText] is what Miku should say/type. [action] is non-null only in agent mode. */
        fun onReply(spokenText: String, action: JSONObject?)
        fun onError(message: String)
    }

    /**
     * @param history list of {"role":"user"|"assistant","content":"..."} from previous turns
     * @param screenContext in agent mode, a short dump of what's currently on screen
     *        (built by MikuAccessibilityService) so the model knows what it can act on
     */
    fun sendMessage(
        userMessage: String,
        history: JSONArray,
        screenContext: String?,
        callback: ReplyCallback
    ) {
        val systemPrompt = buildSystemPrompt(screenContext)

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        for (i in 0 until history.length()) messages.put(history.getJSONObject(i))
        messages.put(JSONObject().put("role", "user").put("content", userMessage))

        val body = JSONObject().apply {
            put("model", prefs.model)
            put("messages", messages)
            put("temperature", 0.8)
        }

        val request = Request.Builder()
            .url(prefs.endpoint)
            .addHeader("Authorization", "Bearer ${prefs.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        http.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback.onError("Сеть недоступна: ${e.message}")
            }

            override fun onResponse(call: Call, response: okhttp3.Response) {
                response.use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        callback.onError("API вернул ошибку ${resp.code}: $raw")
                        return
                    }
                    try {
                        val content = JSONObject(raw)
                            .getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                        parseModelOutput(content, callback)
                    } catch (e: Exception) {
                        callback.onError("Не удалось разобрать ответ: ${e.message}")
                    }
                }
            }
        })
    }

    /**
     * In agent mode we ask the model to reply with a strict JSON envelope so the
     * accessibility service can safely execute a single, explicit action rather
     * than free-form text. In chat-only mode, content is just shown as-is.
     */
    private fun parseModelOutput(content: String, callback: ReplyCallback) {
        if (prefs.mode != PrefsManager.Mode.AGENT_FULL_CONTROL) {
            callback.onReply(content, null)
            return
        }
        try {
            val cleaned = content.trim().removePrefix("```json").removePrefix("```").removeSuffix("```")
            val json = JSONObject(cleaned)
            val say = json.optString("say", "")
            val action = json.optJSONObject("action")
            callback.onReply(say, action)
        } catch (e: Exception) {
            // Model didn't follow the JSON contract - still show the raw reply, no action.
            callback.onReply(content, null)
        }
    }

    private fun buildSystemPrompt(screenContext: String?): String {
        val base = "${prefs.persona}\n\nЗаметка о пользователе: ${prefs.memoryNote}"
        if (prefs.mode != PrefsManager.Mode.AGENT_FULL_CONTROL) return base

        return """
            $base

            Ты работаешь в режиме АГЕНТА: пользователь явно разрешил тебе выполнять
            ОДНО действие на экране за раз через Специальные возможности Android.
            ${if (screenContext != null) "Вот что сейчас на экране:\n$screenContext" else "Экран сейчас недоступен."}

            Отвечай СТРОГО в формате JSON, без текста до или после:
            {"say": "что сказать пользователю", "action": {"type": "click|type|scroll|back|home|none", "target": "видимый текст элемента или null", "text": "текст для ввода, если type"} }
            Если безопасный режим включён и действие необратимо (отправка, оплата, удаление) - 
            верни action.type = "none" и спроси подтверждения в поле say.
        """.trimIndent()
    }
}
