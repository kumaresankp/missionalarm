package com.kumaresan.missionalarm.alarm

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumaresan.missionalarm.MissionAlarmApp
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.screens.AlarmRingScreen
import com.kumaresan.missionalarm.ui.theme.MissionAlarmTheme
import java.time.LocalTime

class AlarmRingActivity : ComponentActivity() {

    private var ringService: AlarmRingService? = null
    private var isBound = false
    private var isMissionCompleted by mutableStateOf(false)
    private var completionGreeting by mutableStateOf<String?>(null)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? AlarmRingService.LocalBinder
            ringService = binder?.getService()
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            ringService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            isMissionCompleted = savedInstanceState.getBoolean(KEY_MISSION_COMPLETED, false)
            completionGreeting = savedInstanceState.getString(KEY_COMPLETION_GREETING)
        }
        configureLockScreenFlags()
        enableEdgeToEdge()

        val app = applicationContext as MissionAlarmApp
        val bindIntent = Intent(this, AlarmRingService::class.java)
        bindService(bindIntent, serviceConnection, 0)

        setContent {
            MissionAlarmTheme {
                val activeSession by AlarmRingService.activeSession.collectAsStateWithLifecycle()
                val prefs by app.container.userPreferencesRepository.preferencesFlow
                    .collectAsStateWithLifecycle(
                        initialValue = com.kumaresan.missionalarm.data.local.UserPreferences()
                    )

                AlarmRingScreen(
                    label = activeSession?.label ?: "Morning Mission",
                    missions = activeSession?.missions ?: listOf(MissionConfig.MathMission()),
                    smartDuckingEnabled = activeSession?.smartDuckingEnabled ?: true,
                    isDucked = activeSession?.isDucked ?: false,
                    volumePercent = activeSession?.currentVolumePercent ?: 100,
                    use24Hour = prefs.use24HourFormat,
                    isCompleted = isMissionCompleted,
                    completionGreeting = completionGreeting,
                    onInteraction = {
                        ringService?.notifyUserInteraction()
                    },
                    onAllMissionsCompleted = {
                        if (!isMissionCompleted) {
                            completionGreeting = AlarmTimeCalculator.completionGreeting(LocalTime.now())
                            isMissionCompleted = true
                        }
                        if (ringService != null) {
                            ringService?.completeAlarm()
                        } else {
                            val stopIntent = Intent(this, AlarmRingService::class.java).apply {
                                action = AlarmRingService.ACTION_COMPLETE_ALARM
                            }
                            startService(stopIntent)
                        }
                    },
                    onFinishActivity = {
                        finishAndRemoveTask()
                    }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_MISSION_COMPLETED, isMissionCompleted)
        completionGreeting?.let { outState.putString(KEY_COMPLETION_GREETING, it) }
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        keyguardManager.requestDismissKeyguard(this, null)
    }

    override fun onStop() {
        super.onStop()
        // Anti-cheat lock-in: if user presses Home or Overview before finishing mission, snap back!
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!isMissionCompleted &&
            !isFinishing &&
            AlarmRingService.isCurrentlyRinging() &&
            powerManager.isInteractive
        ) {
            val relaunch = Intent(this, AlarmRingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(relaunch)
        }
    }

    override fun onDestroy() {
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        super.onDestroy()
    }

    private companion object {
        const val KEY_MISSION_COMPLETED = "key_mission_completed"
        const val KEY_COMPLETION_GREETING = "key_completion_greeting"
    }
}
