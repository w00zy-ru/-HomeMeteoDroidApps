package com.example.mymeteo.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("DIY_ALARM", "Система загружена, запускаем цикл")
            AlarmHelper.scheduleNextAlarm(context)
        }
    }
}
