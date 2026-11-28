package com.kumaresan.missionalarm.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.kumaresan.missionalarm.MissionAlarmApp
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.model.Alarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveAlarmSession(
    val alarmId: Long,
    val label: String,
    val missions: List<MissionConfig>,
    val smartDuckingEnabled: Boolean,
    val isDucked: Boolean,
    val currentVolumePercent: Int
)

class AlarmRingService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): AlarmRingService = this@AlarmRingService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private var volumeControlJob: Job? = null
    private var targetVolume: Float = 0.85f
    private var fadeFactor: Float = 1f
    private var duckFactor: Float = 1f
    private var smartDuckingEnabled: Boolean = true
    private var lastInteractionElapsedMs: Long = 0L
    private var activeAlarmLabel: String = "Morning Mission"
    private var activeMissionCount: Int = 1

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_COMPLETE_ALARM) {
            completeAlarm()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        if (alarmId <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()

        val initialNotification = AlarmNotificationHelper.buildRingingNotification(
            context = this,
            alarmId = alarmId,
            label = "MissionAlarm Active",
            missionSummary = "Wake-Up Challenge"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                AlarmNotificationHelper.NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(AlarmNotificationHelper.NOTIFICATION_ID, initialNotification)
        }

        serviceScope.launch {
            val app = applicationContext as MissionAlarmApp
            val repo = app.container.alarmRepository
            val alarm = repo.getAlarmById(alarmId) ?: Alarm(id = alarmId)
            repo.handleAlarmFired(alarmId)
            startRingingSession(alarm)
        }

        return START_STICKY
    }

    private fun startRingingSession(alarm: Alarm) {
        activeAlarmLabel = alarm.label.ifBlank { "Morning Mission" }
        val missions = alarm.missions.ifEmpty { listOf(MissionConfig.MathMission()) }
        activeMissionCount = missions.size
        targetVolume = alarm.volume.coerceIn(0.15f, 1.0f)
        smartDuckingEnabled = alarm.smartDuckingEnabled
        fadeFactor = if (alarm.fadeInSeconds > 0) 0.08f else 1.0f
        duckFactor = 1.0f

        val missionSummary = missions.joinToString(" → ") { MissionEngine.shortNameOf(it) }
        val updatedNotification = AlarmNotificationHelper.buildRingingNotification(
            context = this,
            alarmId = alarm.id,
            label = activeAlarmLabel,
            missionSummary = missionSummary
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(AlarmNotificationHelper.NOTIFICATION_ID, updatedNotification)

        _activeSession.value = ActiveAlarmSession(
            alarmId = alarm.id,
            label = activeAlarmLabel,
            missions = missions,
            smartDuckingEnabled = smartDuckingEnabled,
            isDucked = false,
            currentVolumePercent = (targetVolume * fadeFactor * duckFactor * 100).toInt()
        )

        startAlarmAudio(alarm.ringtoneUri)
        startAlarmVibration()
        startVolumeLoop(alarm.fadeInSeconds)
        launchLockScreenActivity(alarm.id)
    }

    private fun launchLockScreenActivity(alarmId: Long) {
        val activityIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        runCatching { startActivity(activityIntent) }
    }

    private fun startAlarmAudio(rawUri: String) {
        stopAudio()
        val candidates = buildList<Uri?> {
            if (rawUri.isNotBlank()) add(Uri.parse(rawUri))
            add(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            add(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
            add(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        for (uri in candidates) {
            if (uri == null) continue
            val started = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(audioAttributes)
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    val vol = (targetVolume * fadeFactor * duckFactor).coerceIn(0f, 1f)
                    setVolume(vol, vol)
                    start()
                }
                mediaPlayer = player
                true
            }.getOrDefault(false)
            if (started) break
        }
    }

    private fun startAlarmVibration() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val pattern = longArrayOf(0L, 650L, 350L, 450L, 550L)
        val effect = VibrationEffect.createWaveform(pattern, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vib.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vib.vibrate(effect, attrs)
        }
    }

    private fun startVolumeLoop(fadeInSeconds: Int) {
        volumeControlJob?.cancel()
        val startMs = SystemClock.elapsedRealtime()
        val fadeDurationMs = (fadeInSeconds * 1000L).coerceAtLeast(0L)

        volumeControlJob = serviceScope.launch {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                fadeFactor = if (fadeDurationMs <= 0L) {
                    1.0f
                } else {
                    val progress = ((now - startMs).toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                    0.08f + (0.92f * progress)
                }

                val isDuckedNow = if (smartDuckingEnabled && lastInteractionElapsedMs > 0L) {
                    (now - lastInteractionElapsedMs) < DUCK_TIMEOUT_MS
                } else {
                    false
                }

                val targetDuck = if (isDuckedNow) DUCK_LEVEL else 1.0f
                duckFactor = if (isDuckedNow) {
                    // Smoothly ramp down to 25% when user starts interacting
                    (duckFactor - 0.15f).coerceAtLeast(targetDuck)
                } else {
                    // Snap immediately back to 100% after 4 seconds without input
                    1.0f
                }

                val effective = (targetVolume * fadeFactor * duckFactor).coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(effective, effective) }

                val currentSession = _activeSession.value
                if (currentSession != null) {
                    val pct = (fadeFactor * duckFactor * 100).toInt().coerceIn(0, 100)
                    if (currentSession.isDucked != isDuckedNow || currentSession.currentVolumePercent != pct) {
                        _activeSession.value = currentSession.copy(
                            isDucked = isDuckedNow,
                            currentVolumePercent = pct
                        )
                    }
                }

                delay(120L)
            }
        }
    }

    /**
     * Called from the active Mission UI on every tap or keystroke.
     * Drops alarm volume to 25% while active and resets the 4-second idle timer.
     */
    fun notifyUserInteraction() {
        if (!smartDuckingEnabled) return
        lastInteractionElapsedMs = SystemClock.elapsedRealtime()
    }

    fun completeAlarm() {
        volumeControlJob?.cancel()
        stopAudio()
        vibrator?.cancel()
        releaseWakeLock()
        _activeSession.value = null

        val app = applicationContext as MissionAlarmApp
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            app.container.alarmRepository.recordWakeCompletion(
                alarmLabel = activeAlarmLabel,
                missionsCompletedCount = activeMissionCount
            )
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopAudio() {
        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        }
        mediaPlayer = null
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MissionAlarm::AlarmRingService"
        ).apply {
            acquire(30 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        volumeControlJob?.cancel()
        stopAudio()
        vibrator?.cancel()
        releaseWakeLock()
        _activeSession.value = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_RINGING = "com.kumaresan.missionalarm.ACTION_START_RINGING"
        const val ACTION_COMPLETE_ALARM = "com.kumaresan.missionalarm.ACTION_COMPLETE_ALARM"

        private const val DUCK_LEVEL = 0.25f
        private const val DUCK_TIMEOUT_MS = 4_000L

        private val _activeSession = MutableStateFlow<ActiveAlarmSession?>(null)
        val activeSession: StateFlow<ActiveAlarmSession?> = _activeSession.asStateFlow()

        fun isCurrentlyRinging(): Boolean = _activeSession.value != null
    }
}
