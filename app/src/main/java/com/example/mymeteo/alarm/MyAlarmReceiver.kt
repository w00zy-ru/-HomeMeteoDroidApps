package com.example.mymeteo.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.utils.PrefKeys
import com.example.mymeteo.utils.logDebug
import com.example.mymeteo.worker.SyncWorker


class MyAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        logDebug("DIY_ALARM", "Будильник сработал!")
        // Сразу планируем следующий цикл (рекурсия)
        AlarmHelper.resetRunning()
        AlarmHelper.scheduleNextAlarm(context)
        // Запускаем ОДНОРАЗОВУЮ задачу для опроса сервера
        val workRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        MyMeteoApp.workManager.enqueueUniqueWork(
            PrefKeys.REFRESH_TAG,
            ExistingWorkPolicy.REPLACE, // Заменяем, если предыдущая еще висит
            workRequest
        )

    }

}
