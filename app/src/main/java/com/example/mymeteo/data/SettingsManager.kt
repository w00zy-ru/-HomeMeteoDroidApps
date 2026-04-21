package com.example.mymeteo.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.example.mymeteo.utils.PrefKeys
import com.example.mymeteo.utils.logDebug

// 1. Оставляем здесь, на верхнем уровне файла
private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsManager(context: Context) {
    private val dataStore = context.dataStore
    companion object {
        val SERVER_URL = stringPreferencesKey("server_url")

        val HTTP_X_SESSION_ID = stringPreferencesKey("http_x_id")
        //
        val HIGH_THRESHOLD = doublePreferencesKey("high_threshold")
        const val DEFAULT_HIGH_THRESHOLD: Double = 28.0

        val LOW_THRESHOLD = doublePreferencesKey("low_threshold")
        const val DEFAULT_LOW_THRESHOLD: Double = 10.0

        val CHECK_RESP_SIGNATURE = booleanPreferencesKey("resp_signature")
        const val DEFAULT_CHECK_RESP_SIGNATURE: Boolean = false

        val ENABLE_ALERT_THRESHOLD = booleanPreferencesKey("alert_th")
        const val DEFAULT_ENABLE_ALERT_THRESHOLD: Boolean = true

        val ENABLE_ALERT_SONG = booleanPreferencesKey("alert_song")
        const val DEFAULT_ENABLE_ALERT_SONG: Boolean = true
    }

    // Чтение данных
    val enableAlertSong: Flow<Boolean> = dataStore.data.map { it[ENABLE_ALERT_SONG] ?: DEFAULT_ENABLE_ALERT_SONG }
    val lowThreshold: Flow<Double> = dataStore.data.map { it[LOW_THRESHOLD] ?: DEFAULT_LOW_THRESHOLD }
    val highThreshold: Flow<Double> = dataStore.data.map { it[HIGH_THRESHOLD] ?: DEFAULT_HIGH_THRESHOLD }
    val serverUrl: Flow<String> = dataStore.data.map { it[SERVER_URL] ?: PrefKeys.DEFAULT_URL }
    val xHttpSessionId: Flow<String> = dataStore.data.map { it[HTTP_X_SESSION_ID] ?: PrefKeys.HEADER_HTTP_SESSION_ID }
    val xCheckSign: Flow<Boolean> = dataStore.data.map { it[CHECK_RESP_SIGNATURE] ?: DEFAULT_CHECK_RESP_SIGNATURE }
    val alertEnable: Flow<Boolean> = dataStore.data.map { it[ENABLE_ALERT_THRESHOLD] ?: DEFAULT_ENABLE_ALERT_THRESHOLD }

    // Сохранение (suspend - обязательно запускать из корутины)
    suspend fun saveCheckSign(value: Boolean) {
        dataStore.edit { it[CHECK_RESP_SIGNATURE] = value }
    }

    suspend fun saveAlertEnable(value: Boolean) {
        dataStore.edit { it[ENABLE_ALERT_THRESHOLD] = value }
    }

    suspend fun saveHighThreshold(value: Double) {
        dataStore.edit { it[HIGH_THRESHOLD] = value }
        logDebug("SettingsManager", "Saved MAX threshold: $value")
    }

    suspend fun saveLowThreshold(value: Double) {
        dataStore.edit { it[LOW_THRESHOLD] = value }
        logDebug("SettingsManager", "Saved MIN threshold: $value")
    }

    suspend fun saveUrl(url: String) {
        dataStore.edit { it[SERVER_URL] = url }
    }

    suspend fun resetUrl() {
        dataStore.edit { it.remove(SERVER_URL) }
    }
}
