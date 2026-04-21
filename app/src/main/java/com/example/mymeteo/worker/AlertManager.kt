package com.example.mymeteo.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.utils.logDebug
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class AlertManager {
    private val prefs = MyMeteoApp.sharedPrefs
    private val RESET_DELAY_MS = 15 * 60 * 1000L // 15 минут
    fun checkThresholds(currentValue: Float, lowThreshold: Double, highThreshold: Double) {
        val now = System.currentTimeMillis()

        val isAlertSent = prefs.getBoolean("is_alert_sent", false)
        val insideTimestamp = prefs.getLong("inside_corridor_timestamp", 0L)

        // Проверяем, вышли ли мы за пределы (коридора)
        val isOutside = currentValue > highThreshold || currentValue < lowThreshold

        logDebug(
            "AlertManager",
            "Current: $currentValue, Range: [$lowThreshold - $highThreshold], Outside: $isOutside"
        )

        if (isOutside) {
            // Если мы СНАРУЖИ — сбрасываем таймер "возврата в норму"
            prefs.edit { putLong("inside_corridor_timestamp", 0L) }

            if (!isAlertSent) {
                val title =
                    if (currentValue > highThreshold) "Превышение порога" else "Температура слишком низкая"
                val message =
                    "Температура: $currentValue°C (Коридор: $lowThreshold - $highThreshold)"

                sendNotificationCollector(title, message)
                prefs.edit { putBoolean("is_alert_sent", true) }
                logDebug("AlertManager", "ALARM SENT")
            }
        } else {
            // Мы ВНУТРИ коридора (норма)
            if (isAlertSent) {
                if (insideTimestamp == 0L) {
                    // Только что вернулись в норму — начинаем отсчет 15 минут
                    prefs.edit { putLong("inside_corridor_timestamp", now) }
                    logDebug("AlertManager", "Back in corridor. Starting 15-min reset timer...")
                } else {
                    val timeInside = now - insideTimestamp
                    if (timeInside >= RESET_DELAY_MS) {
                        // Температура стабильна 15 минут — разрешаем новое уведомление
                        prefs.edit {
                            putBoolean("is_alert_sent", false)
                            putLong("inside_corridor_timestamp", 0L)
                        }
                        logDebug("AlertManager", "System reset. Ready for new alerts.")
                    }
                }
            }
        }
    }

    private fun sendNotificationCollector(
        title: String,
        message: String,
    ) {
        val withSound = runBlocking {
            MyMeteoApp.settingsManager.enableAlertSong.first()
        }

        sendNotification(title, message, withSound, withSound)
    }

    private fun sendNotification(
        title: String,
        message: String,
        withSound: Boolean,
        withVibration: Boolean
    ) {
        val channelId = "temp_alerts"
        val context = MyMeteoApp.instance
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Создаем канал (начиная с Android 8.0 настройки звука/вибры в канале приоритетны при создании)
        val channel = NotificationChannel(
            channelId,
            "Weather Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            if (!withVibration) {
                enableVibration(false)
                vibrationPattern = longArrayOf(0)
            }
        }
        notificationManager.createNotificationChannel(channel)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        // Управляем звуком
        if (withSound) {
            builder.setDefaults(NotificationCompat.DEFAULT_SOUND)
        } else {
            builder.setSilent(true)
        }

        // Управляем вибрацией (для уведомления)
        if (withVibration) {
            builder.setVibrate(longArrayOf(0, 500, 200, 500)) // Пауза, Вибрация, Пауза, Вибрация
        } else {
            builder.setVibrate(longArrayOf(0))
        }

        notificationManager.notify(1001, builder.build())
    }


}
