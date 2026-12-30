package com.rafay.rafayai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafay.rafayai.data.SettingsRepository
import com.rafay.rafayai.data.model.ApiSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    private val _settings = MutableStateFlow(ApiSettings())
    val settings: StateFlow<ApiSettings> = _settings.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        viewModelScope.launch {
            _settings.value = repository.settings.first()
        }
    }

    fun update(settings: ApiSettings) {
        _settings.value = settings
        _saved.value = false
    }

    fun save() {
        viewModelScope.launch {
            repository.save(_settings.value)
            _saved.value = true
        }
    }

    fun resetSaved() { _saved.value = false }
}
