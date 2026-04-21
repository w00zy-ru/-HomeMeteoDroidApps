package com.example.mymeteo.utils

import com.example.mymeteo.BuildConfig

object PrefKeys {
    const val LAST_SYNC_TIME = "last_sync_time"
    const val WORKER_ERROR_COUNT = "sync_work_err"
    const val  IS_ALARM_RUNNING = "is_alarm_running"
    const val  REFRESH_TAG = "refresh_tag"
    const val HEADER_HTTP_SESSION_ID = BuildConfig.HTTP_SESSION_ID
    const val DEFAULT_URL = BuildConfig.HTTP_URL

}
