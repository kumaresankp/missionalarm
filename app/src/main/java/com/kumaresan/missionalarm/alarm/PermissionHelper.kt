package com.kumaresan.missionalarm.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class PermissionHealthState(
    val postNotificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean = true,
    val batteryOptimizationIgnored: Boolean,
    val alarmChannelHighImportance: Boolean = true,
    val alarmChannelImportance: Int = NotificationManager.IMPORTANCE_HIGH,
    val alarmChannelImportanceLabel: String = "High (IMPORTANCE_HIGH)",
    val requiresAutostart: Boolean = false,
    val autostartAcknowledged: Boolean = false,
    val manufacturerName: String = ""
) {
    val allHealthy: Boolean
        get() = postNotificationsGranted &&
            alarmChannelHighImportance &&
            exactAlarmGranted &&
            fullScreenIntentGranted &&
            batteryOptimizationIgnored &&
            (!requiresAutostart || autostartAcknowledged)

    val missingCount: Int
        get() = listOf(
            postNotificationsGranted,
            alarmChannelHighImportance,
            exactAlarmGranted,
            fullScreenIntentGranted,
            batteryOptimizationIgnored,
            !requiresAutostart || autostartAcknowledged
        ).count { !it }
}

object PermissionHelper {

    fun isAlarmChannelHighImportance(context: Context): Boolean {
        return AlarmNotificationHelper.getChannelImportance(context) >= NotificationManager.IMPORTANCE_HIGH
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun checkHealth(context: Context, autostartAcknowledged: Boolean = false): PermissionHealthState {
        val runtimeNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val notificationsOk = runtimeNotificationsGranted &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactAlarmOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        val channelImportance = AlarmNotificationHelper.getChannelImportance(context)
        val channelHighImportance = channelImportance >= NotificationManager.IMPORTANCE_HIGH
        val channelImportanceLabel = AlarmNotificationHelper.importanceLabel(channelImportance)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryIgnored = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        val fullScreenGranted = canUseFullScreenIntent(context)
        
        val manufacturer = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()
        val requiresAutostart = manufacturer in listOf(
            "xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "oneplus", "huawei", "honor", "samsung"
        ) || brand in listOf("xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "oneplus", "huawei", "honor", "samsung")
        val manufacturerName = Build.MANUFACTURER.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

        return PermissionHealthState(
            postNotificationsGranted = notificationsOk,
            exactAlarmGranted = exactAlarmOk,
            fullScreenIntentGranted = fullScreenGranted,
            batteryOptimizationIgnored = batteryIgnored,
            alarmChannelHighImportance = channelHighImportance,
            alarmChannelImportance = channelImportance,
            alarmChannelImportanceLabel = channelImportanceLabel,
            requiresAutostart = requiresAutostart,
            autostartAcknowledged = autostartAcknowledged,
            manufacturerName = manufacturerName
        )
    }

    fun exactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            resolveOrFallback(context, intent) { appDetailsIntent(context) }
        } else {
            appDetailsIntent(context)
        }
    }

    fun channelSettingsIntent(
        context: Context,
        channelId: String = AlarmNotificationHelper.CHANNEL_ID
    ): Intent {
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
        }
        return resolveOrFallback(context, intent) { appNotificationSettingsIntent(context) }
    }

    fun appNotificationSettingsIntent(context: Context): Intent {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        return resolveOrFallback(context, intent) { appDetailsIntent(context) }
    }

    fun fullScreenIntentSettingsIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            return resolveOrFallback(context, intent) { appDetailsIntent(context) }
        }
        return appDetailsIntent(context)
    }

    fun batteryOptimizationIntent(context: Context): Intent {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        return resolveOrFallback(context, intent) { appDetailsIntent(context) }
    }

    fun autostartIntent(context: Context): Intent {
        val intent = Intent()
        val manufacturer = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()
        val deviceBrand = if (manufacturer in listOf("xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "oneplus", "huawei", "honor", "samsung")) {
            manufacturer
        } else {
            brand
        }
        when (deviceBrand) {
            "xiaomi", "redmi", "poco" -> {
                intent.component = android.content.ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            }
            "oppo", "realme", "oneplus" -> {
                intent.component = android.content.ComponentName(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                )
            }
            "vivo" -> {
                intent.component = android.content.ComponentName(
                    "com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                )
            }
            "huawei", "honor" -> {
                intent.component = android.content.ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                )
            }
            "samsung" -> {
                intent.component = android.content.ComponentName(
                    "com.samsung.android.lool",
                    "com.samsung.android.sm.ui.battery.BatteryActivity"
                )
            }
        }
        return resolveOrFallback(context, intent) { appDetailsIntent(context) }
    }

    fun appDetailsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    private inline fun resolveOrFallback(
        context: Context,
        intent: Intent,
        fallback: () -> Intent
    ): Intent {
        return if (intent.resolveActivity(context.packageManager) != null) {
            intent
        } else {
            fallback()
        }
    }
}
