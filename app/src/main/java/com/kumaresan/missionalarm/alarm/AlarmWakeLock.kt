package com.kumaresan.missionalarm.alarm

import android.content.Context
import android.os.PowerManager

/**
 * Coordinates the CPU partial wake lock handoff from [AlarmReceiver] to [AlarmRingService]
 * so the device cannot return to Doze/deep sleep during asynchronous foreground service startup.
 */
object AlarmWakeLock {
    private const val HANDOFF_TAG = "MissionAlarm::ReceiverHandoff"
    private const val HANDOFF_TIMEOUT_MS = 30_000L

    private val lock = Any()
    private var handoffWakeLock: PowerManager.WakeLock? = null

    fun acquireHandoff(context: Context) {
        synchronized(lock) {
            runCatching {
                val existing = handoffWakeLock
                if (existing == null) {
                    val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
                    handoffWakeLock = pm.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK,
                        HANDOFF_TAG
                    ).apply {
                        setReferenceCounted(false)
                        acquire(HANDOFF_TIMEOUT_MS)
                    }
                } else {
                    existing.acquire(HANDOFF_TIMEOUT_MS)
                }
            }.onFailure { error ->
                AlarmDutyLog.e("Failed to acquire receiver handoff WakeLock", error)
            }
        }
    }

    fun releaseHandoff() {
        synchronized(lock) {
            runCatching {
                if (handoffWakeLock?.isHeld == true) {
                    handoffWakeLock?.release()
                }
            }.onFailure { error ->
                AlarmDutyLog.w("Failed to release receiver handoff WakeLock", error)
            }
        }
    }
}

/**
 * Lightweight persistence of the currently ringing alarm ID so sticky service restarts
 * or activity recreation can recover the exact alarm without falling back to a default mission.
 */
object AlarmSessionStore {
    private const val PREFS_NAME = "alarm_duty_active_session"
    private const val KEY_ACTIVE_ALARM_ID = "active_alarm_id"
    private const val KEY_ACTIVE_SESSION_ID = "active_session_id"

    fun setActiveAlarmId(context: Context, alarmId: Long, sessionId: String? = null) {
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_ACTIVE_ALARM_ID, alarmId)
        if (sessionId != null) {
            editor.putString(KEY_ACTIVE_SESSION_ID, sessionId)
        }
        editor.apply()
    }

    fun getActiveAlarmId(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_ACTIVE_ALARM_ID, -1L)
    }

    fun getActiveSessionId(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_SESSION_ID, null)
    }

    fun clearActiveAlarmId(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ACTIVE_ALARM_ID)
            .remove(KEY_ACTIVE_SESSION_ID)
            .apply()
    }
}
