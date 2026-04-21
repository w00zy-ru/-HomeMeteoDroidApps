package com.example.mymeteo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.data.SettingsManager
import com.example.mymeteo.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ThresholdSettings(viewModel: SettingsViewModel) {
    val settingsManager = MyMeteoApp.settingsManager

    val highThreshold by viewModel.highThreshold.collectAsStateWithLifecycle()
    val lowThreshold by viewModel.lowThreshold.collectAsStateWithLifecycle()
    val isAlertEnabled by viewModel.alertEnable.collectAsStateWithLifecycle()
    // Можно менять прозрачность всего блока, если он выключен
    val alpha = if (isAlertEnabled) 1f else 0.5f
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .graphicsLayer(alpha = alpha)
    ) {
        // Заголовок с отображением диапазона [min - max]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Коридор температуры",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "${lowThreshold.toInt()}°C — ${highThreshold.toInt()}°C",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // RangeSlider управляет сразу двумя значениями
        RangeSlider(
            enabled = isAlertEnabled,
            value = lowThreshold.toFloat()..highThreshold.toFloat(),
            onValueChange = { range ->
                // Округляем новые значения до целых градусов
                val newLow = range.start.roundToInt().toDouble()
                val newHigh = range.endInclusive.roundToInt().toDouble()

                // Сохраняем только если значения реально изменились (чтобы не спамить в DataStore)
                if (newLow != lowThreshold || newHigh != highThreshold) {
                    scope.launch {
                        settingsManager.saveLowThreshold(newLow)
                        settingsManager.saveHighThreshold(newHigh)
                    }
                }
            },
            valueRange = 0f..35f,
            steps = 34, // (35 - 0 - 1) для шага в 1 градус
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primaryContainer
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "0°C", style = MaterialTheme.typography.bodySmall)
            Text(text = "35°C", style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Уведомление придет, если температура выйдет за этот диапазон",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
