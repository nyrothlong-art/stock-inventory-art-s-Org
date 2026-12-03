package com.example.data

import com.example.model.TelegramGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object TelegramService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendHtmlAlert(
        botToken: String,
        groups: List<TelegramGroup>,
        htmlMessage: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val activeGroups = groups.filter { it.enabled && it.chatId.isNotBlank() }
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Telegram Bot Token is empty."))
        }
        if (activeGroups.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No active Telegram Group Chat IDs configured."))
        }

        var sentCount = 0
        var lastError: Throwable? = null

        for (group in activeGroups) {
            try {
                val payload = JSONObject().apply {
                    put("chat_id", group.chatId.trim())
                    put("text", htmlMessage)
                    put("parse_mode", "HTML")
                    put("disable_web_page_preview", true)
                }.toString()

                val request = Request.Builder()
                    .url("https://api.telegram.org/bot$cleanToken/sendMessage")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        sentCount++
                    } else {
                        lastError = IllegalStateException("Telegram HTTP ${response.code}: $bodyStr")
                    }
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        if (sentCount > 0) {
            Result.success(sentCount)
        } else {
            Result.failure(lastError ?: IllegalStateException("Failed to send Telegram alert."))
        }
    }

    fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
