package com.example.mymeteo.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymeteo.ui.components.SectionHeader
import com.example.mymeteo.ui.components.sensorGroup
import com.example.mymeteo.viewmodel.ChartsViewModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent

@Composable
fun ChartsScreen(vm: ChartsViewModel = viewModel()) {

    val sensorData by vm.history.collectAsState(initial = emptyList())

    val highThreshold by vm.highThreshold.collectAsStateWithLifecycle()
    val lowThreshold by vm.lowThreshold.collectAsStateWithLifecycle()

    val stBounds by vm.streetBounds.collectAsState()
    val ghBounds by vm.greenhouseBounds.collectAsState()
    val isOffLine by vm.isOffline.collectAsState()

    var isOutdoorExpanded by rememberSaveable { mutableStateOf(false) }
    var isGreenHouseExpanded by rememberSaveable { mutableStateOf(false) }

    // Общий форматер времени для всех графиков
    val timeFormatter = CartesianValueFormatter { _, value, _ ->
        vm.chartTimestamps.getOrNull(value.toInt())?.let { timeFmt(it) } ?: ""
    }

// Создаем компоненты линий заранее (это Composable вызовы)
    val highLineComponent = rememberLineComponent(fill = Fill(color = Color.Red), thickness = 2.dp)
    val lowLineComponent = rememberLineComponent(fill = Fill(color = Color.Blue), thickness = 2.dp)

    val highLabelComponent = rememberTextComponent(
        style = TextStyle(color = Color.Red, fontSize = 11.sp),
        margins = Insets(start = 8.dp)
    )
    val lowLabelComponent = rememberTextComponent(
        style = TextStyle(color = Color.Blue, fontSize = 11.sp),
        margins = Insets(start = 8.dp)
    )

    // Вычисляем, какие пороги показывать
    val (showHigh, showLow) = remember(sensorData, highThreshold, lowThreshold) {
        val maxTemp = sensorData.maxOfOrNull { it.temp2 } ?: 0.0
        val minTemp = sensorData.minOfOrNull { it.temp2 } ?: 0.0
        // Показываем верхний, если близко к нему (в пределах 4 градусов)
        val high = highThreshold <= (maxTemp + 4.0)
        // Показываем нижний, если близко к нему (в пределах 4 градусов)
        val low = lowThreshold >= (minTemp - 4.0)
        high to low
    }

    val thresholdLines = remember(showHigh, showLow, highThreshold, lowThreshold) {
        val lines = mutableListOf<HorizontalLine>()

        if (showHigh) {
            lines.add(HorizontalLine(
                y = { highThreshold },
                line = highLineComponent, // Используем созданный выше компонент
                label = { "Макс: $highThreshold °C" },
                labelComponent = highLabelComponent
            ))
        }

        if (showLow) {
            lines.add(HorizontalLine(
                y = { lowThreshold },
                line = lowLineComponent, // Используем созданный выше компонент
                label = { "Мин: $lowThreshold °C" },
                labelComponent = lowLabelComponent
            ))
        }
        lines
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // --- ГРУППА 1: УЛИЦА ---
        item { SectionHeader("Внешние условия", 0) }
        sensorGroup(
            title = "Улица",
            producer = vm.modelProducer,
            data = sensorData,
            valueSelector = { it.temp1 },
            isExpanded = isOutdoorExpanded,
            onExpandClick = { isOutdoorExpanded = !isOutdoorExpanded },
            formatter = timeFormatter,
            lineColor = Color.DarkGray,
            dataMinY = stBounds.min,
            dataMaxY = stBounds.max,
            stepY = stBounds.step,
            isOffline = isOffLine
        )
        // --- ГРУППА 2: ТЕПЛИЦА ---
        item { SectionHeader("Теплица") }
        sensorGroup(
            title = "Теплица",
            producer = vm.extModelProducer,
            data = sensorData,
            valueSelector = { it.temp2 },
            isExpanded = isGreenHouseExpanded,
            onExpandClick = { isGreenHouseExpanded = !isGreenHouseExpanded },
            formatter = timeFormatter,
            lineColor = Color.Blue, // Зеленый
            thresholds = thresholdLines,
            lowThresholdValue = if (showLow) lowThreshold else null,
            highThresholdValue = if (showHigh) highThreshold else null,
            dataMinY = ghBounds.min,
            dataMaxY = ghBounds.max,
            stepY = ghBounds.step,
            isOffline = isOffLine
        )
    }
}
