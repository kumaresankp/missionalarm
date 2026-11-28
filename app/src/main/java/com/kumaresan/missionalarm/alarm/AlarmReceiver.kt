package com.kumaresan.missionalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE_ALARM && intent.action != null) return
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return

        // Acquire a brief wake lock until AlarmRingService initializes its own WakeLock.
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val handoffWakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MissionAlarm::ReceiverHandoff"
        ).apply {
            acquire(15_000L)
        }

        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        if (handoffWakeLock.isHeld) {
            handoffWakeLock.release()
        }
    }

    companion object {
        const val ACTION_FIRE_ALARM = "com.kumaresan.missionalarm.ACTION_FIRE_ALARM"
    }
}
