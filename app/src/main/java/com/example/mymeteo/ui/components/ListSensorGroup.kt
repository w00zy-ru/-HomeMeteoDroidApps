package com.example.mymeteo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.mymeteo.model.SensorEntity
import com.example.mymeteo.ui.screens.timeFmt
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill

/**
 * Универсальный блок: График + Кнопка + История
 */
fun LazyListScope.sensorGroup(
    title: String,
    producer: CartesianChartModelProducer,
    data: List<SensorEntity>,
    formatter: CartesianValueFormatter,
    lineColor: Color,
    thresholds: List<HorizontalLine> = emptyList(),
    valueSelector: (SensorEntity) -> Double,
    isExpanded: Boolean,           // Передаем состояние снаружи
    onExpandClick: () -> Unit,      // Колбэк для клика
    lowThresholdValue: Double? = null,  // Чистое значение для расчетов
    highThresholdValue: Double? = null, // Чистое значение для расчетов
    dataMinY: Double? = null,
    dataMaxY: Double? = null,
    stepY: Double? = 5.0,
    isOffline: Boolean = true
) {

    // График
    item(key = "chart_$title") {

        val markerValueFormatter = remember {
            DefaultCartesianMarker.ValueFormatter.default(suffix = " °C")
        }

        val customRangeProvider = remember(title, dataMinY, dataMaxY) {
            if (dataMinY != null && dataMaxY != null) {
                CartesianLayerRangeProvider.fixed(minY = dataMinY, maxY = dataMaxY)
            } else {
                CartesianLayerRangeProvider.auto()
            }
        }

        val chartAlpha by animateFloatAsState(if (isOffline) 0.4f else 1f)

        val zoomState = rememberVicoZoomState(
            zoomEnabled = true,
            // В Vico 3.x Zoom.fixed(x = ...) задает масштаб по горизонтали.
            // Чтобы получить фиксированное расстояние в 40dp:
            initialZoom = remember {
                Zoom.fixed(1f) // Экспериментально подберите число (например, 2f или 3f)
            },
            minZoom = Zoom.Content,
            maxZoom = Zoom.max(Zoom.fixed( 10f), Zoom.Content)
        )

        // Создаем состояние прокрутки с установкой в конец по умолчанию
        val scrollState = rememberVicoScrollState(
            initialScroll = Scroll.Absolute.End
        )

        key(title) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(chartAlpha)
            ) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(
                            lineProvider = LineCartesianLayer.LineProvider.series(
                                LineCartesianLayer.rememberLine(
                                    // ИСПОЛЬЗУЕМ LineFill.single вместо обычного Fill
                                    fill = LineCartesianLayer.LineFill.single(Fill(color = lineColor)),
                                    stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
                                    pointProvider = rememberCustomPointProvider(
                                        lineColor,
                                        lowThresholdValue,
                                        highThresholdValue
                                    )
                                )
                            ),
                            rangeProvider = customRangeProvider,
                            pointSpacing = 50.dp,
                        ),
                        startAxis = VerticalAxis.rememberStart(
                            itemPlacer = VerticalAxis.ItemPlacer.step(step = { stepY }),
                            valueFormatter = CartesianValueFormatter.decimal(suffix = " °C")
                        ),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            labelRotationDegrees = 90f,
                            valueFormatter = formatter
                        ),
                        decorations = thresholds,
                        marker = rememberMarker(valueFormatter = markerValueFormatter),
                    ),
                    scrollState = scrollState,
                    zoomState = zoomState,
                    modelProducer = producer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )

                // Маленькая плашка "Вне сети" поверх тусклого графика
                if (isOffline) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "НЕТ СВЯЗИ С ДАТЧИКОМ",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

        }
    }

//  Управление сворачиванием
    item {

        val rotation by animateFloatAsState(if (isExpanded) 180f else 0f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandClick() }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("История: $title", style = MaterialTheme.typography.titleMedium)
            Icon(
                Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.rotate(rotation)
            )
        }

    }

    // Список элементов (появляется только если isExpanded == true)
    if (isExpanded) {
        items(
            items = data,
            key = { it.timestamp } //  уникальный  timestamp
        ) { item ->
            val currentValue = valueSelector(item)
            ListItem(
                headlineContent = { Text("Температура: ${"%.1f".format(currentValue)}°C") },
                supportingContent = { Text("Время: ${timeFmt(item.timestamp)}") }
            )
            HorizontalDivider()
        }
    }

}
