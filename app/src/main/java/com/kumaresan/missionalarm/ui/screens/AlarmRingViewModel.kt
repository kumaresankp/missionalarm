package com.kumaresan.missionalarm.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.kumaresan.missionalarm.alarm.ActiveAlarmSession
import com.kumaresan.missionalarm.alarm.AlarmDutyLog
import com.kumaresan.missionalarm.alarm.AlarmRingService
import com.kumaresan.missionalarm.data.local.MissionJson
import com.kumaresan.missionalarm.data.repository.AlarmRepository
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.missions.MissionChainController
import com.kumaresan.missionalarm.ui.missions.MissionChainUiState
import com.kumaresan.missionalarm.ui.missions.StroopColorOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

data class AlarmRingUiState(
    val sessionId: String = "",
    val alarmId: Long = -1L,
    val label: String = "Morning Mission",
    val smartDuckingEnabled: Boolean = true,
    val isDucked: Boolean = false,
    val volumePercent: Int = 100,
    val isSessionLoading: Boolean = true,
    val sessionWarning: String? = null,
    val isCompleted: Boolean = false,
    val completionGreeting: String? = null,
    val missionChain: MissionChainUiState = MissionChainUiState()
)

class AlarmRingViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val alarmRepository: AlarmRepository
) : ViewModel() {

    private var interactionCallback: (() -> Unit)? = null
    private var completionCallback: ((reason: String) -> Unit)? = null
    private var fallbackLoadJob: Job? = null

    val missionController = MissionChainController(
        scope = viewModelScope,
        onInteraction = { interactionCallback?.invoke() },
        onAllCompleted = { markCompleted(reason = "missions_completed") },
        onStatePersisted = { chainState ->
            runCatching {
                savedStateHandle[KEY_MISSION_SNAPSHOT] = MissionJson.json.encodeToString(chainState)
            }.onFailure { error ->
                AlarmDutyLog.e("Failed to persist mission snapshot into SavedStateHandle", error)
            }
        }
    )

    private val _uiState = MutableStateFlow(
        AlarmRingUiState(
            sessionId = savedStateHandle[KEY_SESSION_ID] ?: "",
            alarmId = savedStateHandle[KEY_ALARM_ID] ?: -1L,
            label = savedStateHandle[KEY_LABEL] ?: "Morning Mission",
            isCompleted = savedStateHandle[KEY_COMPLETED] ?: false,
            completionGreeting = savedStateHandle[KEY_GREETING]
        )
    )
    val uiState: StateFlow<AlarmRingUiState> = _uiState.asStateFlow()

    init {
        AlarmDutyLog.i(
            "ViewModel initialized: alarmId=${_uiState.value.alarmId}, sessionId='${_uiState.value.sessionId}', isCompleted=${_uiState.value.isCompleted}"
        )
        viewModelScope.launch {
            missionController.state.collect { chain ->
                _uiState.update { it.copy(missionChain = chain) }
            }
        }
    }

    fun attachCallbacks(
        onInteraction: () -> Unit,
        onCompleteAlarm: (reason: String) -> Unit
    ) {
        interactionCallback = onInteraction
        completionCallback = onCompleteAlarm
    }

    fun bindAlarmId(
        intentAlarmId: Long,
        fromNewIntent: Boolean = false,
        activeSession: ActiveAlarmSession? = AlarmRingService.activeSession.value,
        isServiceInitializing: Boolean = AlarmRingService.isInitializingSession.value
    ) {
        val currentId = _uiState.value.alarmId
        val resolvedId = if (intentAlarmId > 0L) intentAlarmId else currentId
        if (resolvedId <= 0L) return

        val incomingServiceSessionChanged = activeSession != null &&
            activeSession.sessionId != _uiState.value.sessionId
        val alarmIdChanged = currentId > 0L && resolvedId != currentId
        val shouldResetForNewTrigger = fromNewIntent &&
            (_uiState.value.isCompleted || alarmIdChanged || incomingServiceSessionChanged)

        if (shouldResetForNewTrigger || alarmIdChanged) {
            fallbackLoadJob?.cancel()
            savedStateHandle[KEY_ALARM_ID] = resolvedId
            savedStateHandle[KEY_COMPLETED] = false
            savedStateHandle.remove<String>(KEY_SESSION_ID)
            savedStateHandle.remove<String>(KEY_GREETING)
            savedStateHandle.remove<String>(KEY_MISSION_SNAPSHOT)
            missionController.reset()
            _uiState.update {
                it.copy(
                    sessionId = "",
                    alarmId = resolvedId,
                    isCompleted = false,
                    completionGreeting = null,
                    isSessionLoading = true,
                    sessionWarning = null
                )
            }
        } else if (resolvedId != currentId) {
            savedStateHandle[KEY_ALARM_ID] = resolvedId
            _uiState.update { it.copy(alarmId = resolvedId) }
        }

        if (activeSession != null) {
            onServiceSessionUpdated(activeSession)
            return
        }

        if (missionController.state.value.slots.isEmpty() && !_uiState.value.isCompleted) {
            scheduleFallbackRepositoryLoad(resolvedId, waitForService = isServiceInitializing)
        }
    }

    fun onServiceSessionUpdated(session: ActiveAlarmSession?) {
        if (session == null) return

        val currentUi = _uiState.value
        val isBrandNewSession = session.sessionId != currentUi.sessionId
        if (currentUi.isCompleted && !isBrandNewSession) {
            return
        }

        fallbackLoadJob?.cancel()

        val savedSessionId = savedStateHandle.get<String>(KEY_SESSION_ID)
        if (isBrandNewSession && currentUi.isCompleted) {
            savedStateHandle[KEY_COMPLETED] = false
            savedStateHandle.remove<String>(KEY_GREETING)
            missionController.reset()
        }

        if (session.sessionId != savedSessionId) {
            // New alarm occurrence: clear any previous alarm's snapshot before initializing
            savedStateHandle.remove<String>(KEY_MISSION_SNAPSHOT)
            savedStateHandle[KEY_SESSION_ID] = session.sessionId
            savedStateHandle[KEY_ALARM_ID] = session.alarmId
            savedStateHandle[KEY_LABEL] = session.label
            missionController.initializeIfNeeded(
                sessionId = session.sessionId,
                missions = session.missions,
                restored = null
            )
        } else if (!missionController.isInitializedForSession(session.sessionId)) {
            savedStateHandle[KEY_ALARM_ID] = session.alarmId
            savedStateHandle[KEY_LABEL] = session.label
            val restored = readSavedMissionSnapshot()
            missionController.initializeIfNeeded(
                sessionId = session.sessionId,
                missions = session.missions,
                restored = restored
            )
        }

        _uiState.update {
            it.copy(
                sessionId = session.sessionId,
                alarmId = session.alarmId,
                label = session.label,
                smartDuckingEnabled = session.smartDuckingEnabled,
                isDucked = session.isDucked,
                volumePercent = session.currentVolumePercent,
                isSessionLoading = false,
                isCompleted = if (isBrandNewSession) false else it.isCompleted,
                completionGreeting = if (isBrandNewSession) null else it.completionGreeting,
                sessionWarning = session.initializationWarning
            )
        }
    }

    private fun scheduleFallbackRepositoryLoad(alarmId: Long, waitForService: Boolean) {
        fallbackLoadJob?.cancel()
        fallbackLoadJob = viewModelScope.launch {
            if (waitForService) {
                var waitedMs = 0L
                while (waitedMs < 1_500L) {
                    val liveSession = AlarmRingService.activeSession.value
                    if (liveSession != null) {
                        onServiceSessionUpdated(liveSession)
                        return@launch
                    }
                    if (!AlarmRingService.isInitializingSession.value) break
                    delay(80L)
                    waitedMs += 80L
                }
            }

            if (AlarmRingService.activeSession.value != null) {
                onServiceSessionUpdated(AlarmRingService.activeSession.value)
                return@launch
            }
            if (missionController.state.value.slots.isNotEmpty() || _uiState.value.isCompleted) {
                return@launch
            }

            val alarm = runCatching {
                withContext(Dispatchers.IO) { alarmRepository.getAlarmById(alarmId) }
            }.onFailure { error ->
                AlarmDutyLog.e("AlarmRingViewModel failed fallback DB lookup for alarmId=$alarmId", error)
            }.getOrNull()

            if (AlarmRingService.activeSession.value != null) {
                onServiceSessionUpdated(AlarmRingService.activeSession.value)
                return@launch
            }
            if (missionController.state.value.slots.isNotEmpty() || _uiState.value.isCompleted) {
                return@launch
            }

            val missions = MissionEngine.sanitizeChain(
                alarm?.missions ?: listOf(MissionConfig.MathMission())
            )
            val label = alarm?.label?.ifBlank { "Morning Mission" } ?: "Morning Mission"
            val warning = if (alarm == null) {
                "Loaded fallback Math mission because alarm record was unavailable."
            } else {
                null
            }

            val fallbackSessionId = savedStateHandle.get<String>(KEY_SESSION_ID)
                ?.takeIf { it.isNotBlank() }
                ?: "fallback-$alarmId-${System.currentTimeMillis()}"

            savedStateHandle[KEY_SESSION_ID] = fallbackSessionId
            savedStateHandle[KEY_LABEL] = label
            val restored = readSavedMissionSnapshot()
            missionController.initializeIfNeeded(
                sessionId = fallbackSessionId,
                missions = missions,
                restored = restored
            )

            _uiState.update {
                it.copy(
                    sessionId = fallbackSessionId,
                    alarmId = alarmId,
                    label = label,
                    smartDuckingEnabled = alarm?.smartDuckingEnabled ?: true,
                    isSessionLoading = false,
                    sessionWarning = warning
                )
            }
        }
    }

    private fun readSavedMissionSnapshot(): MissionChainUiState? {
        val raw = savedStateHandle.get<String>(KEY_MISSION_SNAPSHOT) ?: return null
        return runCatching {
            MissionJson.json.decodeFromString<MissionChainUiState>(raw)
        }.onFailure { error ->
            AlarmDutyLog.w("Could not restore saved mission snapshot; initializing fresh", error)
        }.getOrNull()
    }

    fun retryMission() {
        missionController.retryCurrentConfiguration()
    }

    fun switchToFallbackMission() {
        missionController.recoverWithFallbackMission()
        _uiState.update { it.copy(sessionWarning = null) }
    }

    fun triggerEmergencyDismiss() {
        AlarmDutyLog.w("Emergency dismissal triggered for alarmId=${_uiState.value.alarmId}, sessionId=${_uiState.value.sessionId}")
        markCompleted(reason = "emergency_dismiss")
    }

    private fun markCompleted(reason: String) {
        if (_uiState.value.isCompleted) return
        val greeting = if (reason == "emergency_dismiss") {
            "Alarm Dismissed"
        } else {
            AlarmTimeCalculator.completionGreeting(LocalTime.now())
        }
        savedStateHandle[KEY_COMPLETED] = true
        savedStateHandle[KEY_GREETING] = greeting
        savedStateHandle.remove<String>(KEY_MISSION_SNAPSHOT)

        _uiState.update {
            it.copy(
                isCompleted = true,
                completionGreeting = greeting
            )
        }
        completionCallback?.invoke(reason)
    }

    override fun onCleared() {
        fallbackLoadJob?.cancel()
        missionController.cancelTransientJobs()
        super.onCleared()
    }

    class Factory(
        private val alarmRepository: AlarmRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val savedStateHandle = extras.createSavedStateHandle()
            return AlarmRingViewModel(savedStateHandle, alarmRepository) as T
        }
    }

    private companion object {
        const val KEY_SESSION_ID = "key_session_id"
        const val KEY_ALARM_ID = "key_alarm_id"
        const val KEY_LABEL = "key_label"
        const val KEY_COMPLETED = "key_completed"
        const val KEY_GREETING = "key_greeting"
        const val KEY_MISSION_SNAPSHOT = "key_mission_snapshot"
    }
}
