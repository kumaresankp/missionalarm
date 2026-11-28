package com.kumaresan.missionalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kumaresan.missionalarm.MainActivity
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun schedule(alarm: Alarm): Long? {
        if (!alarm.isEnabled || alarm.id <= 0L) {
            cancel(alarm.id)
            return null
        }

        val triggerAtMillis = AlarmTimeCalculator.nextTriggerMillis(alarm)
        val alarmIntent = createAlarmPendingIntent(alarm.id)
        val showIntent = createShowPendingIntent(alarm.id)

        val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        try {
            alarmManager.setAlarmClock(clockInfo, alarmIntent)
        } catch (_: SecurityException) {
            // Exact alarm permission not yet granted by user; guarded via PermissionHealthSheet
            return null
        }
        return triggerAtMillis
    }

    fun cancel(alarmId: Long) {
        if (alarmId <= 0L) return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
        }
        val existing = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun createAlarmPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createShowPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            (alarmId.toInt() + 100_000),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
    }
}
