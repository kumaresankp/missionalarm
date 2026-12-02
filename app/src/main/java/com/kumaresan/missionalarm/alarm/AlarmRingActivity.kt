package com.kumaresan.missionalarm.alarm

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumaresan.missionalarm.MissionAlarmApp
import com.kumaresan.missionalarm.data.local.UserPreferences
import com.kumaresan.missionalarm.ui.screens.AlarmRingScreen
import com.kumaresan.missionalarm.ui.screens.AlarmRingViewModel
import com.kumaresan.missionalarm.ui.theme.MissionAlarmTheme

class AlarmRingActivity : ComponentActivity() {

    private var ringService: AlarmRingService? = null
    private var hasBoundService = false

    private val viewModel: AlarmRingViewModel by viewModels {
        val app = applicationContext as MissionAlarmApp
        AlarmRingViewModel.Factory(app.container.alarmRepository)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? AlarmRingService.LocalBinder
            ringService = binder?.getService()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            ringService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenFlags()
        enableEdgeToEdge()

        val resolvedAlarmId = resolveAlarmId(intent)
        val liveSession = AlarmRingService.activeSession.value
        val serviceInitializing = AlarmRingService.isInitializingSession.value
        AlarmDutyLog.i(
            "AlarmRingActivity created: alarmId=$resolvedAlarmId, activeSessionId=${liveSession?.sessionId}, isRecreated=${savedInstanceState != null}, serviceInitializing=$serviceInitializing, serviceRinging=${AlarmRingService.isCurrentlyRinging()}"
        )

        val app = applicationContext as MissionAlarmApp
        viewModel.attachCallbacks(
            onInteraction = {
                ringService?.notifyUserInteraction()
            },
            onCompleteAlarm = { reason ->
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val boundService = ringService
                unbindRingServiceSafely()
                if (boundService != null) {
                    boundService.completeAlarm(reason = reason)
                } else {
                    val stopIntent = Intent(this, AlarmRingService::class.java).apply {
                        action = AlarmRingService.ACTION_COMPLETE_ALARM
                        putExtra(AlarmRingService.EXTRA_DISMISS_REASON, reason)
                    }
                    runCatching { startService(stopIntent) }
                        .onFailure { AlarmDutyLog.e("Failed to deliver ACTION_COMPLETE_ALARM to service", it) }
                }
            }
        )
        // Ensure service is running & bound if user re-opened after process death while alarm is still active
        if (!viewModel.uiState.value.isCompleted &&
            resolvedAlarmId > 0L &&
            !AlarmRingService.isCurrentlyRinging()
        ) {
            runCatching {
                val startIntent = Intent(this, AlarmRingService::class.java).apply {
                    action = AlarmRingService.ACTION_START_RINGING
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, resolvedAlarmId)
                }
                ContextCompat.startForegroundService(this, startIntent)
            }.onFailure { error ->
                AlarmDutyLog.e("Failed to ensure AlarmRingService from AlarmRingActivity", error)
            }
        }

        viewModel.bindAlarmId(
            intentAlarmId = resolvedAlarmId,
            fromNewIntent = false,
            activeSession = AlarmRingService.activeSession.value,
            isServiceInitializing = AlarmRingService.isInitializingSession.value
        )

        val bindIntent = Intent(this, AlarmRingService::class.java)
        if (!viewModel.uiState.value.isCompleted) {
            hasBoundService = runCatching {
                bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE)
            }.onFailure { error ->
                AlarmDutyLog.w("Failed to bind AlarmRingService", error)
            }.getOrDefault(false)
        }

        setContent {
            MissionAlarmTheme {
                val activeSession by AlarmRingService.activeSession.collectAsStateWithLifecycle()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val prefs by app.container.userPreferencesRepository.preferencesFlow
                    .collectAsStateWithLifecycle(initialValue = UserPreferences())

                LaunchedEffect(activeSession) {
                    viewModel.onServiceSessionUpdated(activeSession)
                }

                AlarmRingScreen(
                    uiState = uiState,
                    missionController = viewModel.missionController,
                    use24Hour = prefs.use24HourFormat,
                    onRetryMission = viewModel::retryMission,
                    onSwitchToFallbackMission = viewModel::switchToFallbackMission,
                    onEmergencyDismiss = viewModel::triggerEmergencyDismiss,
                    onFinishActivity = {
                        if (!isFinishing && !isDestroyed) {
                            finishAndRemoveTask()
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockScreenFlags()
        val resolvedAlarmId = resolveAlarmId(intent)
        val liveSession = AlarmRingService.activeSession.value
        val serviceInitializing = AlarmRingService.isInitializingSession.value
        AlarmDutyLog.i(
            "AlarmRingActivity onNewIntent: alarmId=$resolvedAlarmId, activeSessionId=${liveSession?.sessionId}, serviceInitializing=$serviceInitializing"
        )
        viewModel.bindAlarmId(
            intentAlarmId = resolvedAlarmId,
            fromNewIntent = true,
            activeSession = liveSession,
            isServiceInitializing = serviceInitializing
        )
    }

    private fun resolveAlarmId(incomingIntent: Intent?): Long {
        val extraId = incomingIntent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        return if (extraId > 0L) extraId else AlarmSessionStore.getActiveAlarmId(this)
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        }
    }

    private fun unbindRingServiceSafely() {
        if (hasBoundService) {
            runCatching { unbindService(serviceConnection) }
            hasBoundService = false
        }
        ringService = null
    }

    override fun onDestroy() {
        unbindRingServiceSafely()
        super.onDestroy()
    }
}
