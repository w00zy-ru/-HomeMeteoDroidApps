package com.example.mymeteo.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Gite
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymeteo.ui.components.EmptySensorCard
import com.example.mymeteo.ui.components.SectionHeader
import com.example.mymeteo.ui.components.SensorCard
import com.example.mymeteo.ui.components.TopToast
import com.example.mymeteo.viewmodel.MainViewModel

@Composable
fun DashboardScreen(vm: MainViewModel = viewModel()) {
    val data by vm.data.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState() // Слушаем загрузку
    val errorMsg by vm.error.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        if (data == null) {
            // Что видит пользователь при первом запуске (пустая база)
            EmptySensorCard()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 90.dp) // Чуть больше отступ для красоты
            ) {
                // Проверяем наличие данных
                data?.let { sensor ->
                    item { SectionHeader("Внешние условия") }
                    // Каждый вызов SensorCard оборачиваем в item { ... }
                    item {
                        SensorCard(
                            label = "Температура",
                            value = sensor.temp1, // Используем sensor (результат let)
                            icon = Icons.Default.WbSunny
                        )
                    }

                    item {
                        SensorCard(
                            label = "Атм. Давление",
                            value = sensor.pressure,
                            unit = "hPa"
                        )
                    }

                    item { SectionHeader("Теплица") }
                    item {
                        SensorCard(
                            label = "Температура",
                            value = sensor.temp2, // Используем sensor (результат let)
                            icon = Icons.Default.Gite
                        )
                    }

                    item {
                        SensorCard(
                            label = "Влажность",
                            value = sensor.humidity.toInt(),
                            unit = "%",
                            icon = Icons.Default.WaterDrop
                        )
                    }

                    item {
                        val batteryPct = calculateBatteryPercentage(sensor.battery)
                        SensorCard(
                            label = "Батарея",
                            value = batteryPct,
                            unit = "%",
                            icon = when {
                                batteryPct > 80 -> Icons.Default.BatteryFull
                                batteryPct > 20 -> Icons.Default.BatteryChargingFull
                                else -> Icons.Default.BatteryAlert
                            }
                        )
                    }
                }
            }
        }
        // Кнопка с индикатором
        Button(
            onClick = { vm.refreshData() },
            enabled = !isRefreshing, // Блокируем кнопку во время загрузки
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp)
                .fillMaxWidth()
                .height(56.dp), // Фиксированная высота, чтобы не "прыгала" при смене контента
            shape = RoundedCornerShape(16.dp)
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(12.dp))
                Text("Загрузка...")
            } else {
                Text("Обновить данные")
            }
        }

        // кастомный Toast вверху
        TopToast(
            message = errorMsg,
            modifier = Modifier.align(Alignment.TopCenter)
        )


    }
}
