package com.kumaresan.missionalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.kumaresan.missionalarm.MainActivity
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import java.time.Instant
import java.time.ZoneId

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

        if (!canScheduleExactAlarms()) {
            AlarmDutyLog.w(
                "Exact alarm access denied while scheduling alarmId=${alarm.id}; setAlarmClock may throw SecurityException"
            )
        }

        val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        try {
            alarmManager.setAlarmClock(clockInfo, alarmIntent)
            val triggerTime = Instant.ofEpochMilli(triggerAtMillis).atZone(ZoneId.systemDefault())
            val missionSummary = alarm.missions.joinToString(" -> ") {
                "${MissionEngine.shortNameOf(it)}(${MissionEngine.summaryOf(it)})"
            }
            AlarmDutyLog.i(
                "Alarm scheduled: alarmId=${alarm.id}, triggerAt=$triggerTime ($triggerAtMillis), missions=[$missionSummary], recurring=${alarm.isRecurring}"
            )
        } catch (se: SecurityException) {
            AlarmDutyLog.e("Failed to schedule exact alarmId=${alarm.id}: missing exact alarm permission", se)
            return null
        } catch (t: Throwable) {
            AlarmDutyLog.e("Unexpected failure scheduling alarmId=${alarm.id}", t)
            return null
        }
        return triggerAtMillis
    }

    fun cancel(alarmId: Long) {
        if (alarmId <= 0L) return
        val intent = buildAlarmReceiverIntent(alarmId)
        val existing = PendingIntent.getBroadcast(
            context,
            alarmRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
            AlarmDutyLog.i("Alarm cancelled: alarmId=$alarmId")
        }
    }

    private fun buildAlarmReceiverIntent(alarmId: Long): Intent =
        Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
            data = Uri.parse("alarmduty://alarm/$alarmId")
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

    private fun alarmRequestCode(alarmId: Long): Int =
        (alarmId.toInt() and 0x0FFFFFFF).coerceAtLeast(1)

    private fun createAlarmPendingIntent(alarmId: Long): PendingIntent {
        val intent = buildAlarmReceiverIntent(alarmId)
        return PendingIntent.getBroadcast(
            context,
            alarmRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createShowPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            data = Uri.parse("alarmduty://show/$alarmId")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            alarmRequestCode(alarmId) + 100_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
    }
}
