package com.example.mymeteo.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.utils.PrefKeys
import com.example.mymeteo.utils.logDebug


object AlarmHelper {
    private const val INTERVAL_MS = 15 * 60 * 1000L // 15 минут
    private const val REQUEST_CODE = 1001
    val prefs = MyMeteoApp.sharedPrefs
    fun scheduleNextAlarm(context: Context, force: Boolean = false) {

        val isRunning = prefs.getBoolean(PrefKeys.IS_ALARM_RUNNING, false)
        // Если уже запущено и мы не заставляем принудительно (force) — выходим
        if (isRunning && !force) {
            logDebug("DIY_ALARM", "Будильник уже работает, выход.")
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Проверка прав для Android 12+ (S)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.e("DIY_ALARM", "Нет прав ACTION_REQUEST_SCHEDULE_EXACT_ALARM")
                return
            }
        }

        val intent = Intent(context, MyAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = System.currentTimeMillis() + INTERVAL_MS
        // Ключевой метод: срабатывает даже в режиме ожидания (Doze Mode)
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime, pendingIntent
        )

        // Сохраняем состояние, что цикл запущен
        prefs.edit { putBoolean(PrefKeys.IS_ALARM_RUNNING, true) }

    }

    // Метод для сброса флага (например, если хотим остановить опрос)
    fun resetRunning() {
        prefs.edit { putBoolean(PrefKeys.IS_ALARM_RUNNING, false) }
        // Тут можно и cancel сделать у AlarmManager
    }
}
