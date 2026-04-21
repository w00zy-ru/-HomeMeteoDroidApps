package com.example.mymeteo.worker

import android.content.Context
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.utils.PrefKeys

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val repository = MeteoRepository(MyMeteoApp.instance)

        val isSuccess = repository.updateMeteoData()

        return if (isSuccess) {
            Result.success()
        } else {
            // логика с ограничением попыток
            val errorCount = MyMeteoApp.sharedPrefs.getInt(PrefKeys.WORKER_ERROR_COUNT, 0)
            if (errorCount >= 10) {
                MyMeteoApp.sharedPrefs.edit { putInt(PrefKeys.WORKER_ERROR_COUNT, 0) }
                Result.success() // Прекращаем попытки
            } else {
                MyMeteoApp.sharedPrefs.edit { putInt(PrefKeys.WORKER_ERROR_COUNT, errorCount + 1) }
                Result.retry()
            }
        }
    }
}
