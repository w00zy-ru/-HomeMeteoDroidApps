package com.example.mymeteo.ui.screens

// Вспомогательная функция (вынесена из UI для чистоты)
fun timeFmt(timestamp: Long): String {
    return java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(timestamp)
}

fun calculateBatteryPercentage(voltage: Double): Int {
    val minVoltage = 2.4
    val maxVoltage = 3.15
    val percentage = ((voltage - minVoltage) / (maxVoltage - minVoltage) * 100).toInt()
    // Ограничиваем диапазон от 0 до 100
    return percentage.coerceIn(0, 100)
}
