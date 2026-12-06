package com.mikuassistant.net

import com.mikuassistant.data.PrefsManager
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiClient(private val prefs: PrefsManager) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    interface ResultCallback {
        fun done(reply: String)
        fun failed(error: String)
    }

    fun send(prompt: String, callback: ResultCallback) {
        val key = prefs.apiKey.trim()
        val endpoint = prefs.endpoint.trim()
        val model = prefs.model.trim()

        if (key.isEmpty()) {
            callback.failed("Сначала добавь API-ключ в настройках.")
            return
        }

        if (endpoint.isEmpty() || model.isEmpty()) {
            callback.failed("Проверь endpoint и название модели.")
            return
        }

        val messages = JSONArray()
            .put(
                JSONObject()
                    .put("role", "system")
                    .put("content", prefs.persona)
            )
            .put(
                JSONObject()
                    .put("role", "user")
                    .put("content", prompt)
            )

        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.7)

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = body.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $key")
            .header("Content-Type", "application/json")
            .post(requestBody)
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {

            override fun onFailure(call: Call, e: IOException) {
                callback.failed(
                    "Сетевая ошибка: ${e.message ?: "нет соединения"}"
                )
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()

                    if (!it.isSuccessful) {
                        val errorMessage = try {
                            JSONObject(raw)
                                .optJSONObject("error")
                                ?.optString("message")
                                ?: raw.take(250)
                        } catch (_: Exception) {
                            raw.take(250)
                        }

                        callback.failed("API ${it.code}: $errorMessage")
                        return
                    }

                    try {
                        val answer = JSONObject(raw)
                            .getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .optString("content")

                        callback.done(
                            answer.ifBlank {
                                "Модель вернула пустой ответ."
                            }
                        )

                    } catch (e: Exception) {
                        callback.failed(
                            "Не удалось прочитать ответ: ${e.message}"
                        )
                    }
                }
            }
        })
    }
}