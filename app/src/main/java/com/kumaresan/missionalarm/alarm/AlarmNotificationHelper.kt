package com.kumaresan.missionalarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.kumaresan.missionalarm.R

object AlarmNotificationHelper {

    private const val LEGACY_CHANNEL_ID = "mission_alarm_ringing_v1"
    const val CHANNEL_ID = "mission_alarm_ringing_v2"
    const val NOTIFICATION_ID = 7001
    const val SECONDARY_NOTIFICATION_ID = 7002

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
            manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        }

        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) {
            return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Active Mission Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen wake-up alarm alerts requiring mission completion"
            setSound(null, null)
            enableVibration(false)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
        AlarmDutyLog.i("Created alarm notification channel=$CHANNEL_ID with IMPORTANCE_HIGH")
    }

    fun getChannelImportance(context: Context): Int {
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.getNotificationChannel(CHANNEL_ID)?.importance
            ?: NotificationManager.IMPORTANCE_NONE
    }

    fun importanceLabel(importance: Int): String = when (importance) {
        NotificationManager.IMPORTANCE_MAX -> "Max (IMPORTANCE_MAX)"
        NotificationManager.IMPORTANCE_HIGH -> "High (IMPORTANCE_HIGH)"
        NotificationManager.IMPORTANCE_DEFAULT -> "Default (Full-screen blocked)"
        NotificationManager.IMPORTANCE_LOW -> "Low (Silent / no heads-up)"
        NotificationManager.IMPORTANCE_MIN -> "Min (Hidden)"
        NotificationManager.IMPORTANCE_NONE -> "Blocked (IMPORTANCE_NONE)"
        else -> "Importance ($importance)"
    }

    fun buildRingingNotification(
        context: Context,
        alarmId: Long,
        missionSummary: String,
        onlyAlertOnce: Boolean = false
    ): Notification {
        ensureChannel(context)

        val requestCode = (alarmId.toInt() and 0x0FFFFFFF).coerceAtLeast(1)
        val ringActivityIntent = Intent(context, AlarmRingActivity::class.java).apply {
            data = Uri.parse("alarmduty://ring/$alarmId")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            requestCode + 200_000,
            ringActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle("Time to Wake Up!")
            .setContentText("Complete your $missionSummary mission to stop the alarm.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setContentIntent(contentPendingIntent)
            .setFullScreenIntent(contentPendingIntent, true)
            .addAction(
                R.drawable.ic_alarm_notification,
                "START MISSION",
                contentPendingIntent
            )
            .build()
    }
}
