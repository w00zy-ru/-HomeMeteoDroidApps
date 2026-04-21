package com.example.mymeteo

import android.annotation.SuppressLint
import android.app.Application
import android.content.SharedPreferences
import com.example.mymeteo.data.AppDatabase
import com.example.mymeteo.data.SettingsManager
import android.provider.Settings
import androidx.work.WorkManager

// класс Application
//Это точка входа в приложение. Она живет всё время, пока процесс запущен.
class MyMeteoApp : Application() {

    companion object {
        // Сохраняем само приложение как контекст
        // теперь есть доступ через MyMeteoApp.instance
        // Или для ресурсов:
        // val appName = MyMeteoApp.instance.getString(R.string.app_name)
        lateinit var instance: MyMeteoApp
            private set
        // Доступ будет через MyMeteoApp.settingsManager
        lateinit var settingsManager: SettingsManager
            private set
        // Добавляем общие префы
        lateinit var sharedPrefs: SharedPreferences
            private set

        lateinit var dataBase: AppDatabase
            private set

        lateinit var uniqueDeviceId: String
            private set

        lateinit var  workManager: WorkManager
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Инициализируем один раз на всё время работы приложения
        settingsManager = SettingsManager(this)
        // Инициализируем SharedPreferences (имя "cache")
        // Теперь можно обращаться к ним напрямую, как к обычным полям:
        sharedPrefs = getSharedPreferences("cache", MODE_PRIVATE)
        // База: val dao = MyMeteoApp.database.sensorDao() (вызывать внутри корутины!)
        dataBase = AppDatabase.getDatabase()

        uniqueDeviceId = fetchAndroidId()

        workManager = WorkManager.getInstance(this)

    }
    @SuppressLint("HardwareIds")
    private fun fetchAndroidId(): String {
        return Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown"
    }
}
