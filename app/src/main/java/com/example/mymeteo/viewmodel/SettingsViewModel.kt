package com.example.mymeteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.data.SettingsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.example.mymeteo.R
import com.example.mymeteo.utils.PrefKeys

class SettingsViewModel (application: Application) : AndroidViewModel(application) {
    private val settingsManager = MyMeteoApp.settingsManager
    private val _error = MutableStateFlow<String?>(null)
    val textToast: StateFlow<String?> = _error

    // Подписки на данные
    val checkSign = settingsManager.xCheckSign.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsManager.DEFAULT_CHECK_RESP_SIGNATURE
    )
    // stateIn кэширует последнее значение.
    // Пока пользователь переключает вкладки, ViewModel живет и хранит актуальные данные.
    val highThreshold = settingsManager.highThreshold.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsManager.DEFAULT_HIGH_THRESHOLD // Только для самого первого холодного старта
    )

    val lowThreshold = settingsManager.lowThreshold.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsManager.DEFAULT_LOW_THRESHOLD
    )

    val alertEnable = settingsManager.alertEnable.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsManager.DEFAULT_ENABLE_ALERT_THRESHOLD
    )

    // Методы изменения
    fun toggleCheckSign(newValue: Boolean) {
        viewModelScope.launch {
            settingsManager.saveCheckSign(newValue)
        }
    }

    fun toggleAlertEnable(newValue: Boolean) {
        viewModelScope.launch {
            settingsManager.saveAlertEnable(newValue)
        }
    }

    // Превращаем Flow в StateFlow
    val serverUrl = settingsManager.serverUrl
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrefKeys.DEFAULT_URL
        )

    val xDeviceId = settingsManager.xHttpSessionId
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrefKeys.HEADER_HTTP_SESSION_ID
        )

    // Функции для сохранения (через suspend)
    fun updateUrl(newUrl: String) {
        _error.value = MyMeteoApp.instance.getString(R.string.settings_saved)
        viewModelScope.launch {
            settingsManager.saveUrl(newUrl)
            delay(2000)
            _error.value = null
        }
    }

    fun updateThreshold(newT: Double) {
        viewModelScope.launch {
            settingsManager.saveHighThreshold(newT)
        }
    }

}
