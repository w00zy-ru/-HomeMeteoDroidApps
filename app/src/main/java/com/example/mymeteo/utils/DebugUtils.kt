package com.example.mymeteo.utils

import android.util.Log
import com.example.mymeteo.BuildConfig // Обязательно импорт ВАШЕГО BuildConfig
/**
 * Глобальная функция для выполнения кода только в Debug-версии
 */
inline fun debugOnly(block: () -> Unit) {
    if (BuildConfig.DEBUG) {
        block()
    }
}

fun logDebug(tag: String, message: String) {
    if (BuildConfig.DEBUG) {
        Log.d(tag, message)
    }
}
