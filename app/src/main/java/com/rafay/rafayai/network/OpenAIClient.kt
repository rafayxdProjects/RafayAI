package com.rafay.rafayai.network

import com.rafay.rafayai.data.model.ApiSettings
import com.rafay.rafayai.data.model.ChatMessage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class OpenAIClient(private val settings: ApiSettings) {

    private val client = OkHttpClient.Builder().build()

    fun streamChat(messages: List<ChatMessage>): Flow<String> = callbackFlow {
        val url = settings.baseUrl.trimEnd('/') + "/chat/completions"

        val msgs = JSONArray()
        for (m in messages) {
            val o = JSONObject()
            o.put("role", m.role)
            o.put("content", m.content)
            msgs.put(o)
        }
        val body = JSONObject()
        body.put("model", settings.model)
        body.put("messages", msgs)
        body.put("stream", true)

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${settings.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (data.trim() == "[DONE]") {
                    close()
                    return
                }
                try {
                    val json = JSONObject(data)
                    val choices = json.optJSONArray("choices")
                    if (choices != null && choices.length() > 0) {
                        val delta = choices.getJSONObject(0).optJSONObject("delta")
                        val content = delta?.optString("content", "") ?: ""
                        if (content.isNotEmpty()) {
                            trySend(content)
                        }
                    }
                } catch (_: Exception) {
                    // ignore parse errors
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                val msg = t?.message ?: response?.message ?: "Request failed"
                close(IOException(msg))
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        }

        val factory = EventSources.createFactory(client)
        val eventSource = factory.newEventSource(request, listener)

        awaitClose { eventSource.cancel() }
    }

    suspend fun chat(messages: List<ChatMessage>): String {
        // non-streaming fallback
        val url = settings.baseUrl.trimEnd('/') + "/chat/completions"

        val msgs = JSONArray()
        for (m in messages) {
            val o = JSONObject()
            o.put("role", m.role)
            o.put("content", m.content)
            msgs.put(o)
        }
        val body = JSONObject()
        body.put("model", settings.model)
        body.put("messages", msgs)
        body.put("stream", false)

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${settings.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    cont.resumeWith(Result.failure(e))
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (!it.isSuccessful) {
                            cont.resumeWith(Result.failure(IOException("HTTP ${it.code}: ${it.message}")))
                            return
                        }
                        val text = it.body?.string() ?: ""
                        try {
                            val json = JSONObject(text)
                            val content = json.getJSONArray("choices")
                                .getJSONObject(0)
                                .getJSONObject("message")
                                .getString("content")
                            cont.resumeWith(Result.success(content))
                        } catch (e: Exception) {
                            cont.resumeWith(Result.failure(e))
                        }
                    }
                }
            })
        }
    }
}
