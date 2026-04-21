package com.example.mymeteo.viewmodel

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.model.SensorEntity
import com.example.mymeteo.utils.PrefKeys
import com.example.mymeteo.worker.SyncWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = MyMeteoApp.sharedPrefs
    private val dao = MyMeteoApp.dataBase.sensorDao()
    // последняя запись
    val data: StateFlow<SensorEntity?> = dao.getLastSensorData()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null // Пока данных нет, будет null
        )
    // Состояние загрузки
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
    }

    fun refreshData() {
        val lastSync = prefs.getLong(PrefKeys.LAST_SYNC_TIME, 0L)
        val currentTime = System.currentTimeMillis()
        val secondsPassed = (currentTime - lastSync) / 1000

        if (secondsPassed < 60) {
            val remaining = 60 - secondsPassed
            _error.value = "Подождите еще $remaining сек."
            // Сбрасываем ошибку через 2 секунды, чтобы она исчезла с экрана
            viewModelScope.launch {
                delay(2000)
                _error.value = null
            }
            return // Выходим, не запуская воркер
        }

        prefs.edit(commit = true) {
            putLong(PrefKeys.LAST_SYNC_TIME, 1000)
        }

        // Создаем запрос с уникальным тегом
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .addTag(PrefKeys.REFRESH_TAG)
            .build()
        MyMeteoApp.workManager.enqueue(request)
        // Подписываемся на статус задачи
        viewModelScope.launch {
            MyMeteoApp.workManager.getWorkInfosByTagFlow(PrefKeys.REFRESH_TAG).collect { infoList ->
                val info = infoList.firstOrNull()
                // Если задача в очереди или работает — ставим true
                _isRefreshing.value = info?.state == WorkInfo.State.RUNNING ||
                        info?.state == WorkInfo.State.ENQUEUED
            }
        }
    }

}
