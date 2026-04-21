package com.example.mymeteo


import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.mymeteo.navigation.AppNavigation
import com.example.mymeteo.ui.screens.BatteryOptimizationDialog
import com.example.mymeteo.worker.SyncWorker
import java.util.concurrent.TimeUnit
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.mymeteo.utils.logDebug
import com.example.mymeteo.alarm.AlarmHelper
import android.app.AlarmManager
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import com.example.mymeteo.worker.MeteoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    // Состояния для управления UI
    private var isUiStarted by mutableStateOf(false)
    private var showBatteryDialog by mutableStateOf(false)
    private var isPermissionDenied by mutableStateOf(false)

    // Список разрешений в зависимости от версии Android
    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
    // Лаунчер для запроса разрешений
    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.entries.all { it.value }) {
            isPermissionDenied = false
            checkBatteryAndRun()
        } else {
            isPermissionDenied = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Запускаем проверку при старте
        checkPermissionsAndRun()
        // Подписываемся на события жизненного цикла всего приложения
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                // Это событие срабатывает, когда НИ ОДНА Activity приложения не видна
                logDebug("DIY_ALARM", "Приложение свернуто. Запускаем первый цикл.")
                // Чтобы не плодить дубликаты при каждом сворачивании,
                // можно добавить проверку (например, через SharedPreferences)
                AlarmHelper.scheduleNextAlarm(MyMeteoApp.instance)
            }
            override fun onStart(owner: LifecycleOwner) {
                logDebug("DIY_ALARM", "Приложение вернулось на передний план")
                // Здесь можно при желании отменить будильник, если в фоновом опросе нет нужды,
                // пока приложение открыто.
            }
        })

        setContent {
            MaterialTheme {
                if (isPermissionDenied) {
                    PermissionDeniedScreen()
                } else if (isUiStarted) {
                    AppNavigation()
                    if (showBatteryDialog) {
                        BatteryOptimizationDialog(
                            onConfirm = {
                                showBatteryDialog = false
                                openBatterySettings()
                            },
                            onDismiss = { showBatteryDialog = false }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Если пользователь вернулся из настроек, проверяем всё заново
        val missing = requiredPermissions.any {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (!missing) {
            isPermissionDenied = false
            checkBatteryAndRun()
        }
    }
    private fun checkBatteryAndRun() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager

        // 1. Проверка будильника (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                // Отправляем пользователя разрешить точные будильники
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
                return // Ждем, пока пользователь вернется
            }
        }

        // 2. Проверка оптимизации батареи
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            showBatteryDialog = true
        }

        startAppLogic()
    }

    private fun checkPermissionsAndRun() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isEmpty()) {
            checkBatteryAndRun()
        } else {
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startAppLogic() {
        if (!isUiStarted) {
            startWorker()
            isUiStarted = true
        }
    }

    private fun startWorker() {

        // Прямой запуск обновления сразу (через корутины)
        // Запускаем прямо сейчас, не дожидаясь Воркера
        lifecycleScope.launch(Dispatchers.IO) {
            val repository = MeteoRepository(MyMeteoApp.instance)
            repository.updateMeteoData()
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .build()

        MyMeteoApp.workManager.enqueueUniquePeriodicWork(
            "weather_poll",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    private fun openBatterySettings() {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        startActivity(intent)
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    @Composable
    fun PermissionDeniedScreen() {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    getString(R.string.permission_text),
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { openAppSettings() }) {
                    Text(getString(R.string.open_settings))
                }
            }
        }
    }
}