package com.example.mymeteo.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun BatteryOptimizationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Работа в фоновом режиме") },
        text = {
            Text("Чтобы вовремя получать уведомления о погоде, приложению нужно разрешить работу без ограничений заряда батареи.\n\nВ открывшемся списке найдите наше приложение и выберите 'Не экономить'.")
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                Text("В настройки")
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Позже")
            }
        }
    )
}
