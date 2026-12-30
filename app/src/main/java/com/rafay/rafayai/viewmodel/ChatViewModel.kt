package com.rafay.rafayai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafay.rafayai.data.SettingsRepository
import com.rafay.rafayai.data.model.ApiSettings
import com.rafay.rafayai.data.model.ChatMessage
import com.rafay.rafayai.network.OpenAIClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class UiMessage(
    val id: Long = System.nanoTime(),
    val role: String,
    val content: String
)

class ChatViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    private val _messages = MutableStateFlow<List<UiMessage>>(emptyList())
    val messages: StateFlow<List<UiMessage>> = _messages.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun clearError() { _error.value = null }

    fun clearChat() { _messages.value = emptyList() }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSending.value) return

        viewModelScope.launch {
            _isSending.value = true
            _error.value = null

            val userMsg = UiMessage(role = "user", content = trimmed)
            val assistantMsg = UiMessage(role = "assistant", content = "")
            _messages.value = _messages.value + userMsg + assistantMsg

            try {
                val settings: ApiSettings = settingsRepository.settings.first()
                if (settings.apiKey.isBlank()) {
                    _error.value = "Set your API key in Settings first."
                    // remove placeholder
                    _messages.value = _messages.value.filterNot { it.id == assistantMsg.id }
                    return@launch
                }
                val client = OpenAIClient(settings)

                val history = mutableListOf<ChatMessage>()
                history.add(ChatMessage("system", settings.systemPrompt))
                for (m in _messages.value) {
                    if (m.role == "user" || m.role == "assistant") {
                        // skip the empty placeholder
                        if (m.id == assistantMsg.id) continue
                        history.add(ChatMessage(m.role, m.content))
                    }
                }
                // include current user already added; history has user. Need include the new user message (yes added above).
                // Actually _messages includes userMsg and assistantMsg; we skipped assistant placeholder, included userMsg. Good.
                // But history currently built from _messages after adding both; includes userMsg. Good.

                val sb = StringBuilder()
                client.streamChat(history).collect { chunk ->
                    sb.append(chunk)
                    updateAssistant(assistantMsg.id, sb.toString())
                }
                if (sb.isEmpty()) {
                    // fallback non-stream
                    val resp = client.chat(history)
                    updateAssistant(assistantMsg.id, resp)
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                updateAssistant(assistantMsg.id, "Error: ${e.message}")
            } finally {
                _isSending.value = false
            }
        }
    }

    private fun updateAssistant(id: Long, content: String) {
        _messages.value = _messages.value.map { m ->
            if (m.id == id) m.copy(content = content) else m
        }
    }
}
