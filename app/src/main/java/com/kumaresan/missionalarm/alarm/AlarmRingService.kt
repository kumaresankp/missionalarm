package com.kumaresan.missionalarm.alarm

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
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
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.sin

data class ActiveAlarmSession(
    val sessionId: String,
    val alarmId: Long,
    val label: String,
    val missions: List<MissionConfig>,
    val smartDuckingEnabled: Boolean,
    val isDucked: Boolean,
    val currentVolumePercent: Int,
    val initializationWarning: String? = null
)

class AlarmRingService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): AlarmRingService = this@AlarmRingService
    }

    private val binder = LocalBinder()
    private val serviceExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        AlarmDutyLog.e("Unhandled coroutine error in AlarmRingService", throwable)
    }
    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + serviceExceptionHandler
    )

    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackToneJob: Job? = null
    private var fallbackAudioTrack: AudioTrack? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var vibrator: Vibrator? = null

    private var sessionSetupJob: Job? = null
    private var volumeControlJob: Job? = null
    private var targetVolume: Float = 0.85f
    private var fadeFactor: Float = 1f
    private var duckFactor: Float = 1f
    private var smartDuckingEnabled: Boolean = true
    private var lastInteractionElapsedMs: Long = 0L
    private var activeAlarmId: Long = -1L
    private var activeNotificationId: Int = AlarmNotificationHelper.NOTIFICATION_ID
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
            val reason = intent.getStringExtra(EXTRA_DISMISS_REASON) ?: "notification_or_activity"
            completeAlarm(reason = reason)
            return START_NOT_STICKY
        }

        val intentAlarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        val alarmId = if (intentAlarmId > 0L) {
            intentAlarmId
        } else {
            AlarmSessionStore.getActiveAlarmId(this)
        }

        if (alarmId <= 0L) {
            AlarmDutyLog.e("AlarmRingService started with invalid alarmId=$alarmId; stopping service")
            stopSelf()
            return START_NOT_STICKY
        }

        // Hold service CPU WakeLock before releasing the AlarmReceiver handoff WakeLock
        acquireWakeLock()
        AlarmWakeLock.releaseHandoff()

        val alreadyHandlingSameAlarm = activeAlarmId == alarmId && (
            sessionSetupJob?.isActive == true ||
                (_activeSession.value != null && (mediaPlayer != null || fallbackToneJob?.isActive == true))
            )

        val currentSession = _activeSession.value
        val previousNotificationId = activeNotificationId
        val targetNotificationId = if (alreadyHandlingSameAlarm) {
            previousNotificationId
        } else if (activeAlarmId > 0L) {
            // Alternate notification ID when superseding a previous active alarm so Android
            // treats it as a new notification and triggers fullScreenIntent to wake the display.
            if (previousNotificationId == AlarmNotificationHelper.NOTIFICATION_ID) {
                AlarmNotificationHelper.SECONDARY_NOTIFICATION_ID
            } else {
                AlarmNotificationHelper.NOTIFICATION_ID
            }
        } else {
            AlarmNotificationHelper.NOTIFICATION_ID
        }
        activeNotificationId = targetNotificationId

        val initialNotification = AlarmNotificationHelper.buildRingingNotification(
            context = this,
            alarmId = alarmId,
            missionSummary = currentSession?.missions?.joinToString(" → ") {
                MissionEngine.shortNameOf(it)
            } ?: "Wake-Up Challenge",
            onlyAlertOnce = alreadyHandlingSameAlarm
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                targetNotificationId,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(targetNotificationId, initialNotification)
        }
        if (targetNotificationId != previousNotificationId) {
            runCatching {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(previousNotificationId)
            }
        }

        if (alreadyHandlingSameAlarm) {
            AlarmDutyLog.d("AlarmRingService re-entered for already-ringing alarmId=$alarmId; keeping active sessionId=${currentSession?.sessionId}")
            return START_STICKY
        }

        val sessionId = "${alarmId}-${System.currentTimeMillis()}-${sessionSequence.incrementAndGet()}"
        AlarmSessionStore.setActiveAlarmId(this, alarmId, sessionId)
        AlarmDutyLog.i(
            "Service initialization started: alarmId=$alarmId, sessionId=$sessionId, startId=$startId, fromIntent=${intent != null}"
        )
        AlarmDutyLog.i(
            "Full-screen notification posted (initial): alarmId=$alarmId, sessionId=$sessionId, canUseFSI=${PermissionHelper.canUseFullScreenIntent(this)}, channelImportance=${AlarmNotificationHelper.getChannelImportance(this)}"
        )

        activeAlarmId = alarmId
        _isInitializingSession.value = true
        sessionSetupJob?.cancel()
        sessionSetupJob = serviceScope.launch(Dispatchers.IO) {
            try {
                val app = applicationContext as MissionAlarmApp
                val repo = app.container.alarmRepository

                var initWarning: String? = null
                val loadedAlarm = runCatching {
                    repo.getAlarmById(alarmId)
                }.onSuccess { record ->
                    if (record != null) {
                        AlarmDutyLog.i(
                            "Database record successfully loaded: alarmId=$alarmId, sessionId=$sessionId, label='${record.label}', rawMissionCount=${record.missions.size}"
                        )
                    }
                }.onFailure { error ->
                    AlarmDutyLog.e("Failed to load alarmId=$alarmId from Room; using safe fallback", error)
                    initWarning = "Alarm record unavailable; fallback Math mission active."
                }.getOrNull()

                val alarm = if (loadedAlarm != null) {
                    loadedAlarm
                } else {
                    if (initWarning == null) {
                        AlarmDutyLog.w("Alarm record not found for alarmId=$alarmId; using default fallback mission")
                        initWarning = "Saved mission config unavailable; fallback Math mission active."
                    }
                    Alarm(id = alarmId)
                }

                val rawTypes = alarm.missions.joinToString(" -> ") {
                    "${it.missionKey}(${MissionEngine.summaryOf(it)})"
                }
                AlarmDutyLog.i("Mission type before sanitization: alarmId=$alarmId, sessionId=$sessionId, raw=[$rawTypes]")

                val sanitizedMissions = MissionEngine.sanitizeChain(alarm.missions)
                val safeAlarm = alarm.copy(missions = sanitizedMissions)
                val sanitizedTypes = sanitizedMissions.joinToString(" -> ") {
                    "${MissionEngine.shortNameOf(it)}(${MissionEngine.summaryOf(it)})"
                }
                AlarmDutyLog.i(
                    "Mission type after sanitization: alarmId=$alarmId, sessionId=$sessionId, sanitized=[$sanitizedTypes]"
                )

                // Start ringing audio, vibration, and publish ActiveSession BEFORE rescheduling next occurrence
                startRingingSession(safeAlarm, sessionId, initWarning)

                runCatching {
                    repo.handleAlarmFired(alarmId)
                }.onFailure { error ->
                    AlarmDutyLog.e("Non-fatal error in handleAlarmFired for alarmId=$alarmId", error)
                }
            } finally {
                _isInitializingSession.value = false
            }
        }

        return START_STICKY
    }

    private fun startRingingSession(alarm: Alarm, sessionId: String, initializationWarning: String?) {
        activeAlarmLabel = alarm.label.ifBlank { "Morning Mission" }
        val missions = MissionEngine.sanitizeChain(alarm.missions)
        activeMissionCount = missions.size
        targetVolume = alarm.volume.coerceIn(0.15f, 1.0f)
        smartDuckingEnabled = alarm.smartDuckingEnabled
        fadeFactor = if (alarm.fadeInSeconds > 0) 0.08f else 1.0f
        duckFactor = 1.0f
        lastInteractionElapsedMs = 0L

        // Start audio playback & vibration independently before publishing UI session
        startAlarmAudio(alarm.ringtoneUri)
        startAlarmVibration()
        startVolumeLoop(alarm.fadeInSeconds)
        AlarmDutyLog.i(
            "Audio playback started: alarmId=${alarm.id}, sessionId=$sessionId, targetVolume=$targetVolume, fadeInSeconds=${alarm.fadeInSeconds}"
        )

        val published = ActiveAlarmSession(
            sessionId = sessionId,
            alarmId = alarm.id,
            label = activeAlarmLabel,
            missions = missions,
            smartDuckingEnabled = smartDuckingEnabled,
            isDucked = false,
            currentVolumePercent = (targetVolume * fadeFactor * duckFactor * 100).toInt(),
            initializationWarning = initializationWarning
        )
        _activeSession.value = published
        AlarmDutyLog.i(
            "ActiveSession published: sessionId=$sessionId, alarmId=${alarm.id}, missions=[${missions.joinToString(" -> ") { it.missionKey }}]"
        )

        val missionSummary = missions.joinToString(" → ") { MissionEngine.shortNameOf(it) }
        val updatedNotification = AlarmNotificationHelper.buildRingingNotification(
            context = this,
            alarmId = alarm.id,
            missionSummary = missionSummary,
            onlyAlertOnce = true
        )
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(activeNotificationId, updatedNotification)
            AlarmDutyLog.i("Mission notification posted (session): sessionId=$sessionId, alarmId=${alarm.id}, notifId=$activeNotificationId, summary='$missionSummary'")
        }.onFailure { error ->
            AlarmDutyLog.w("Failed to refresh ringing notification for alarmId=${alarm.id}", error)
        }
    }

    private fun requestAlarmAudioFocus() {
        runCatching {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .build()
            audioManager.requestAudioFocus(request)
            audioFocusRequest = request
        }.onFailure { error ->
            AlarmDutyLog.w("Could not request alarm audio focus (non-fatal)", error)
        }
    }

    private fun abandonAlarmAudioFocus() {
        runCatching {
            val request = audioFocusRequest ?: return
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.abandonAudioFocusRequest(request)
        }
        audioFocusRequest = null
    }

    private fun startAlarmAudio(rawUri: String) {
        stopAudio()
        requestAlarmAudioFocus()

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

        var startedSource: String? = null
        for (uri in candidates) {
            if (uri == null) continue
            val started = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(audioAttributes)
                    setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    setOnErrorListener { _, what, extra ->
                        AlarmDutyLog.e(
                            "MediaPlayer playback error (what=$what, extra=$extra); switching to synthesized fallback tone"
                        )
                        startSynthesizedFallbackTone()
                        true
                    }
                    prepare()
                    val vol = (targetVolume * fadeFactor * duckFactor).coerceIn(0f, 1f)
                    setVolume(vol, vol)
                    start()
                }
                mediaPlayer = player
                startedSource = uri.toString()
                true
            }.onFailure { error ->
                AlarmDutyLog.w("Ringtone URI candidate failed ($uri)", error)
            }.getOrDefault(false)
            if (started) break
        }

        if (startedSource != null) {
            AlarmDutyLog.i("Alarm audio started via MediaPlayer: uri=$startedSource")
        } else {
            AlarmDutyLog.w("All MediaPlayer ringtone URIs failed; starting synthesized alarm fallback")
            startSynthesizedFallbackTone()
        }
    }

    private fun startSynthesizedFallbackTone() {
        if (fallbackToneJob?.isActive == true) return
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null

        fallbackToneJob = serviceScope.launch(Dispatchers.IO) {
            val sampleRate = 22_050
            val beepSamples = (sampleRate * 0.35).toInt()
            val gapSamples = (sampleRate * 0.25).toInt()
            val pcm = ShortArray(beepSamples) { i ->
                val t = i.toDouble() / sampleRate
                val s = (sin(2.0 * PI * 880.0 * t) * 0.55) + (sin(2.0 * PI * 1320.0 * t) * 0.35)
                (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val silence = ShortArray(gapSamples)

            val track = runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(pcm.size * 2)

                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.onFailure { error ->
                AlarmDutyLog.e("Failed to initialize synthesized fallback AudioTrack", error)
            }.getOrNull() ?: return@launch

            fallbackAudioTrack = track
            runCatching {
                track.play()
                AlarmDutyLog.i("Alarm audio started via synthesized AudioTrack fallback")
                while (isActive) {
                    val vol = (targetVolume * fadeFactor * duckFactor).coerceIn(0f, 1f)
                    track.setVolume(vol)
                    track.write(pcm, 0, pcm.size)
                    track.write(silence, 0, silence.size)
                }
            }.onFailure { error ->
                AlarmDutyLog.e("Synthesized fallback AudioTrack loop terminated", error)
            }
        }
    }

    private fun startAlarmVibration() {
        runCatching {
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
        }.onFailure { error ->
            AlarmDutyLog.w("Alarm vibration failed (non-fatal)", error)
        }
    }

    private fun startVolumeLoop(fadeInSeconds: Int) {
        volumeControlJob?.cancel()
        val startMs = SystemClock.elapsedRealtime()
        val fadeDurationMs = (fadeInSeconds * 1000L).coerceAtLeast(0L)

        volumeControlJob = serviceScope.launch(Dispatchers.Default) {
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
                    (duckFactor - 0.15f).coerceAtLeast(targetDuck)
                } else {
                    1.0f
                }

                val effective = (targetVolume * fadeFactor * duckFactor).coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(effective, effective) }
                runCatching { fallbackAudioTrack?.setVolume(effective) }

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
     * Called from the active Mission UI on every tap, keystroke, or Show Pattern / Show Again press.
     * Drops alarm volume to 25% while active and resets the 4-second idle timer.
     */
    fun notifyUserInteraction() {
        if (!smartDuckingEnabled) return
        lastInteractionElapsedMs = SystemClock.elapsedRealtime()
    }

    fun completeAlarm(reason: String = "missions_completed") {
        AlarmDutyLog.i("Mission completed ($reason): stopping alarmId=$activeAlarmId")
        sessionSetupJob?.cancel()
        volumeControlJob?.cancel()
        stopAudio()
        runCatching { vibrator?.cancel() }
        releaseWakeLock()
        AlarmSessionStore.clearActiveAlarmId(this)
        activeAlarmId = -1L
        _isInitializingSession.value = false
        _activeSession.value = null

        if (reason != "emergency_dismiss") {
            val app = applicationContext as MissionAlarmApp
            val labelToRecord = activeAlarmLabel
            val countToRecord = activeMissionCount
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching {
                    app.container.alarmRepository.recordWakeCompletion(
                        alarmLabel = labelToRecord,
                        missionsCompletedCount = countToRecord
                    )
                }.onFailure { error ->
                    AlarmDutyLog.e("Failed to record wake completion", error)
                }
            }
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopAudio() {
        fallbackToneJob?.cancel()
        fallbackToneJob = null
        runCatching {
            fallbackAudioTrack?.apply {
                pause()
                flush()
                stop()
                release()
            }
        }
        fallbackAudioTrack = null

        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        }
        mediaPlayer = null
        abandonAlarmAudioFocus()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "MissionAlarm::AlarmRingService"
            ).apply {
                setReferenceCounted(false)
                acquire(30 * 60 * 1000L)
            }
        }.onFailure { error ->
            AlarmDutyLog.e("Failed to acquire AlarmRingService WakeLock", error)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
        AlarmWakeLock.releaseHandoff()
    }

    override fun onDestroy() {
        AlarmDutyLog.i("Alarm service stopped (onDestroy)")
        sessionSetupJob?.cancel()
        volumeControlJob?.cancel()
        stopAudio()
        runCatching { vibrator?.cancel() }
        releaseWakeLock()
        _isInitializingSession.value = false
        _activeSession.value = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_RINGING = "com.kumaresan.missionalarm.ACTION_START_RINGING"
        const val ACTION_COMPLETE_ALARM = "com.kumaresan.missionalarm.ACTION_COMPLETE_ALARM"
        const val EXTRA_DISMISS_REASON = "extra_dismiss_reason"

        private const val DUCK_LEVEL = 0.25f
        private const val DUCK_TIMEOUT_MS = 4_000L

        private val sessionSequence = AtomicLong(0L)
        private val _isInitializingSession = MutableStateFlow(false)
        val isInitializingSession: StateFlow<Boolean> = _isInitializingSession.asStateFlow()
        private val _activeSession = MutableStateFlow<ActiveAlarmSession?>(null)
        val activeSession: StateFlow<ActiveAlarmSession?> = _activeSession.asStateFlow()

        fun isCurrentlyRinging(): Boolean =
            _activeSession.value != null || _isInitializingSession.value
    }
}
