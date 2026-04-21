package com.example.mymeteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.data.SettingsManager
import com.example.mymeteo.model.SensorEntity
import com.example.mymeteo.utils.logDebug
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.lineSeries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChartBounds(
    val min: Double = 0.0,
    val max: Double = 30.0,
    val step: Double = 5.0
)

class ChartsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsManager = MyMeteoApp.settingsManager
    private val dao = MyMeteoApp.dataBase.sensorDao()
    // Продюсеры для двух разных графиков
    val modelProducer = CartesianChartModelProducer()
    val extModelProducer = CartesianChartModelProducer()
    val history: Flow<List<SensorEntity>> = dao.getAllHistory()
    var chartTimestamps: List<Long> = emptyList()

    val highThreshold = settingsManager.highThreshold
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsManager.DEFAULT_HIGH_THRESHOLD
        )

    val lowThreshold = settingsManager.lowThreshold.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsManager.DEFAULT_LOW_THRESHOLD
    )

    // Чтобы сетка и границы идеально совпадали, ваши minY и maxY
    // теперь должны округляться не до 5, а до того же самого динамического шага.
    // Пример логики для одного из графиков во ViewModel:
    val greenhouseBounds: StateFlow<ChartBounds> =
        combine(history, highThreshold) { data, threshold ->
            // 1. Собираем сырые данные
            val maxData = data.maxOfOrNull { it.temp2 } ?: 25.0
            val minData = data.minOfOrNull { it.temp2 } ?: 15.0

            val rawMax = maxOf(maxData, threshold) + 1.5
            val rawMin = minOf(minData, threshold) - 1.5
            val diff = rawMax - rawMin

            // 2. Выбираем шаг сетки
            val step = when {
                diff <= 6.0 -> 0.5
                diff <= 12.0 -> 1.0
                diff <= 20.0 -> 2.0
                else -> 5.0
            }

            // 3. Округляем границы кратно выбранному шагу
            val finalMax = kotlin.math.ceil(rawMax / step) * step
            val finalMin = kotlin.math.floor(rawMin / step) * step

            ChartBounds(min = finalMin, max = finalMax, step = step)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChartBounds())

    // Для графика улицы логика будет почти такой же, но мы уберем сравнение с
    // threshold и сделаем выбор шага более агрессивным,
    // так как на улице температура может прыгнуть с -20 до +5.

    val streetBounds: StateFlow<ChartBounds> = history.map { data ->
        val maxData = data.maxOfOrNull { it.temp1 } ?: 20.0
        val minData = data.minOfOrNull { it.temp1 } ?: 0.0

        val rawMax = maxData + 2.0
        val rawMin = minData - 2.0
        val diff = rawMax - rawMin

        // Для улицы расширяем сетку, так как диапазон температур больше
        val step = when {
            diff <= 5.0 -> 1.0  // Очень стабильная погода
            diff <= 15.0 -> 2.0  // Обычный день
            diff <= 40.0 -> 5.0  // Весна/Осень с заморозками
            else -> 10.0 // Резкие перепады или зима
        }

        ChartBounds(
            max = kotlin.math.ceil(rawMax / step) * step,
            min = kotlin.math.floor(rawMin / step) * step,
            step = step
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChartBounds())

    // Обычно оффлайн определяется по
    // времени последнего измерения.
    // Если данных нет дольше 10–15 минут — контроллер не в сети.
    val isOffline: StateFlow<Boolean> = history.map { data ->
        val lastTimestamp = data.lastOrNull()?.timestamp ?: 0L
        val currentTime = System.currentTimeMillis() / 1000 // в секундах
        (currentTime - lastTimestamp) > 600 // 10 минут
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            history.collect { list ->
                val reversedList = list.reversed()
                logDebug("ChartDebug", "Получено записей из БД: ${list.size}")

                chartTimestamps = reversedList.map { it.timestamp }

                if (reversedList.isNotEmpty()) {
                    // Генерируем индексы один раз для обоих графиков
                    val xIndices = reversedList.indices.map { it.toFloat() }
                    // График 1
                    modelProducer.runTransaction {
                        lineSeries {
                            series(x = xIndices, y = reversedList.map { it.temp1 })
                        }
                    }
                    // График 2 (внешняя/теплица)
                    extModelProducer.runTransaction {
                        lineSeries {
                            series(x = xIndices, y = reversedList.map { it.temp2 })
                        }
                    }
                }
            }
        }
    }
}
