package com.example.mymeteo.worker

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import android.widget.Toast
import androidx.core.content.edit
import com.example.meteo.MeteoData
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.R
import com.example.mymeteo.crypto.verifyPhpSignature
import com.example.mymeteo.model.SensorEntity
import com.example.mymeteo.utils.PrefKeys
import com.example.mymeteo.utils.debugOnly
import com.example.mymeteo.utils.logDebug
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Date
import java.util.concurrent.TimeUnit

fun isAppInForeground(context: Context): Boolean {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val appProcesses = activityManager.runningAppProcesses ?: return false
    val packageName = context.packageName
    for (appProcess in appProcesses) {
        if (appProcess.importance == RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
            appProcess.processName == packageName
        ) {
            return true
        }
    }
    return false
}

fun isNetworkAvailable(connectivityManager: ConnectivityManager, context: Context): Boolean {
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

object NetworkClient {
    // Один клиент на всё приложение (экономит сокеты и память)
    // Настраиваем клиент с тайм-аутами
    val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    val connectivityManager =
        MyMeteoApp.instance.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    val dao = MyMeteoApp.dataBase.sensorDao()

}

class MeteoRepository(private val context: Context) {
    private val intervalMs = 10 * 60 * 1000L

    suspend fun updateMeteoData(): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val lastSync = MyMeteoApp.sharedPrefs.getLong(PrefKeys.LAST_SYNC_TIME, 0L)

        //  Проверка интервала
        if ((now - lastSync) < intervalMs) {
            logDebug("DIY_ALARM", "Обновление было сделано недавно")
            return@withContext true // Считаем успехом, чтобы не перезапускать
        }

        // Проверка сети
        if (!isNetworkAvailable(NetworkClient.connectivityManager, MyMeteoApp.instance)) {
            showStatusNotification(MyMeteoApp.instance.getString(R.string.fail_network))
            return@withContext false // Сигнал для Retry
        }

        try {
            // Получаем URL
            val baseUrl = MyMeteoApp.settingsManager.serverUrl.first()

            val req = Request.Builder()
                .url(baseUrl)
                .addHeader("x-device-id", MyMeteoApp.uniqueDeviceId.toByteArray().toHexString())
                .addHeader("x-session-id", PrefKeys.HEADER_HTTP_SESSION_ID)
                .build()

            // Выполняем запрос
            NetworkClient.okHttpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Server error: ${response.code}")

                val bodyBytes = response.body?.bytes() ?: throw IOException("Empty body")
                if (bodyBytes.isEmpty()) throw IOException("Body is 0 bytes")

                val meteo = MeteoData.parseFrom(bodyBytes)
                logDebug(
                    "SyncWorker",
                    "Data accepted:\n Data: ${Date(meteo.unixTime * 1000)},\n Unix: ${meteo.unixTime}\n Улица: ${meteo.tOutdoor}\n Давление: ${meteo.pressure} \n Теплица: ${meteo.tExt} \n Влажность ${meteo.humExt}"
                )
                //  Проверка подписи
                val checkSign = MyMeteoApp.settingsManager.xCheckSign.first()
                if (checkSign) {
                    val sigHex = response.header("X-Signature-Bin-Hex") ?: ""
                    if (!verifyPhpSignature( bodyBytes, meteo.signTime, sigHex)) {
                        Log.e("SyncWorker", "Invalid Signature!")
                        return@withContext false
                    }
                    logDebug("SyncWorker", "Signature: OK!")
                }

                // Работа с БД (Room функции должны быть suspend)
                val resRow = NetworkClient.dao.cleanAndInsert(
                    SensorEntity(
                        timestamp = meteo.unixTime * 1000,
                        temp1 = meteo.tOutdoor.toDouble(),
                        temp2 = meteo.tExt.toDouble(),
                        humidity = meteo.humExt.toDouble(),
                        pressure = meteo.pressure,
                        battery = meteo.batExt.toDouble()
                    ),
                    now - 24 * 60 * 60 * 1000
                )

                debugOnly {
                    if (resRow.deletedCount != 0) {
                        logDebug("SyncWorker", "Удалены записи: ${resRow.deletedCount}")
                    }
                }

                if (resRow.insertedRowId != -1L) {
                    MyMeteoApp.sharedPrefs.edit(commit = true) {
                        putLong(PrefKeys.LAST_SYNC_TIME, now)
                    }
                    logDebug("SyncWorker", "Вставлена запись: ${resRow.insertedRowId}")
                } else {
                    Log.i("SyncWorker", "Запись проигнорирована (уже существует)")
                }

                debugOnly {
                    // Получаем ВСЮ историю из базы (разово через first())
                    val allRecords = NetworkClient.dao.getAllHistory().first()
                    // Форматируем список в красивую строку
                    val logOutput = allRecords.joinToString(separator = "\n") { sensor ->
                        "Time: ${Date(sensor.timestamp)} | T: ${sensor.temp1} | T2: ${sensor.temp2}"
                    }
                    // Выводим в лог
                    Log.d("SyncWorker", "Содержимое базы после вставки:\n$logOutput")
                }

                // 7. Проверка алертов
                if (MyMeteoApp.settingsManager.alertEnable.first()) {
                    val high = MyMeteoApp.settingsManager.highThreshold.first()
                    val low = MyMeteoApp.settingsManager.lowThreshold.first()
                    AlertManager().checkThresholds(meteo.tExt, low, high)
                }

                true // УСПЕХ
            }
        } catch (e: Exception) {
            e.printStackTrace()
            showStatusNotification(MyMeteoApp.instance.getString(R.string.fail_http_connect))
            false // ОШИБКА -> приведет к Retry
        }
    }

    // Вспомогательная функция для уведомления (Toast или Notification)
    private fun showStatusNotification(message: String) {
        // 1. Если приложение НЕ на переднем плане — ничего не делаем
        if (!isAppInForeground(MyMeteoApp.instance)) {
            Log.i("SyncWorker", "Приложение в фоне, отмена запроса")
            return
        }
        // Переключаемся на Главный поток (UI) через корутины
        CoroutineScope(Dispatchers.Main).launch {
            Toast.makeText(MyMeteoApp.instance, message, Toast.LENGTH_LONG).show()
        }
    }

}

