package com.example.mymeteo.ui.components

// ПРАВИЛЬНЫЕ ИМПОРТЫ ДЛЯ 3.0.3
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore

@Composable
fun rememberCustomPointProvider(
    lineColor: Color,
    lowThresholdValue: Double? = null,
    highThresholdValue: Double? = null,
): LineCartesianLayer.PointProvider {

    // 1. Обычная точка (норма)
    val normalPoint = LineCartesianLayer.Point(
        component = rememberShapeComponent(fill = Fill(lineColor), shape = CircleShape),
        size = 6.dp
    )

    // 2. Синяя точка (холод)
    val coldPoint = LineCartesianLayer.Point(
        component = rememberShapeComponent(fill = Fill(Color.Blue), shape = CircleShape),
        size = 8.dp
    )

    // 3. Красная точка (жара)
    val hotPoint = LineCartesianLayer.Point(
        component = rememberShapeComponent(fill = Fill(Color.Red), shape = CircleShape),
        size = 8.dp
    )

    return remember(normalPoint, coldPoint, hotPoint, lowThresholdValue, highThresholdValue) {
        object : LineCartesianLayer.PointProvider {
            override fun getPoint(
                entry: LineCartesianLayerModel.Entry,
                seriesIndex: Int,
                extraStore: ExtraStore
            ): LineCartesianLayer.Point {
                return when {
                    lowThresholdValue != null && entry.y <= lowThresholdValue -> coldPoint
                    highThresholdValue != null && entry.y >= highThresholdValue -> hotPoint
                    else -> normalPoint
                }
            }

            override fun getLargestPoint(extraStore: ExtraStore): LineCartesianLayer.Point {
                // Возвращаем одну из увеличенных точек для корректных отступов
                return hotPoint
            }
        }
    }
}