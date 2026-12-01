package com.kumaresan.missionalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE_ALARM && intent.action != null) {
            AlarmDutyLog.w("Ignored broadcast with unexpected action=${intent.action}")
            return
        }
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) {
            AlarmDutyLog.e("Alarm broadcast received without valid alarmId (extra=$alarmId)")
            return
        }

        val nowMillis = System.currentTimeMillis()
        val actualTriggerTime = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
        AlarmDutyLog.i(
            "Alarm broadcast received: alarmId=$alarmId, actualTime=$actualTriggerTime ($nowMillis), action=${intent.action}"
        )

        // Hold handoff WakeLock across asynchronous foreground service launch;
        // AlarmRingService releases it once its own WakeLock is acquired.
        AlarmWakeLock.acquireHandoff(context)

        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (t: Throwable) {
            AlarmDutyLog.e("Failed to start AlarmRingService from AlarmReceiver for alarmId=$alarmId", t)
            AlarmWakeLock.releaseHandoff()
        }
    }

    companion object {
        const val ACTION_FIRE_ALARM = "com.kumaresan.missionalarm.ACTION_FIRE_ALARM"
    }
}
