package com.kumaresan.missionalarm.alarm

import android.util.Log

/**
 * Local-only Logcat logger using a consistent [TAG] for diagnosing device-specific
 * alarm scheduling, sleep wake-up, foreground service, and mission execution behavior.
 */
object AlarmDutyLog {
    const val TAG = "AlarmDuty"

    fun d(message: String) {
        runCatching { Log.d(TAG, message) }
    }

    fun i(message: String) {
        runCatching { Log.i(TAG, message) }
    }

    fun w(message: String, throwable: Throwable? = null) {
        runCatching {
            if (throwable != null) {
                Log.w(TAG, message, throwable)
            } else {
                Log.w(TAG, message)
            }
        }
    }

    fun e(message: String, throwable: Throwable? = null) {
        runCatching {
            if (throwable != null) {
                Log.e(TAG, message, throwable)
            } else {
                Log.e(TAG, message)
            }
        }
    }
}
