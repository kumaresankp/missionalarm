package com.kumaresan.missionalarm.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kumaresan.missionalarm.data.local.UserPreferencesRepository
import com.kumaresan.missionalarm.data.repository.AlarmRepository
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlarmEditorUiState(
    val alarmId: Long = 0L,
    val hour: Int = 7,
    val minute: Int = 0,
    val repeatDaysBitmask: Int = 0,
    val label: String = "Morning Mission",
    val ringtoneUri: String = "",
    val volume: Float = 0.85f,
    val fadeInSeconds: Int = 15,
    val smartDuckingEnabled: Boolean = true,
    val missions: List<MissionConfig> = listOf(MissionConfig.MathMission()),
    val use24Hour: Boolean = false,
    val isLoading: Boolean = true,
    val isPreviewingMission: Boolean = false
)

class AlarmEditorViewModel(
    private val alarmIdArg: Long,
    private val alarmRepository: AlarmRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmEditorUiState())
    val uiState: StateFlow<AlarmEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val existing = if (alarmIdArg > 0L) alarmRepository.getAlarmById(alarmIdArg) else null
            if (existing != null) {
                _uiState.value = AlarmEditorUiState(
                    alarmId = existing.id,
                    hour = existing.hour,
                    minute = existing.minute,
                    repeatDaysBitmask = existing.repeatDaysBitmask,
                    label = existing.label,
                    ringtoneUri = existing.ringtoneUri,
                    volume = existing.volume,
                    fadeInSeconds = existing.fadeInSeconds,
                    smartDuckingEnabled = existing.smartDuckingEnabled,
                    missions = existing.missions.ifEmpty { listOf(MissionConfig.MathMission()) },
                    use24Hour = prefs.use24HourFormat,
                    isLoading = false
                )
            } else {
                _uiState.update {
                    it.copy(
                        use24Hour = prefs.use24HourFormat,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun updateHour24(hour24: Int) {
        _uiState.update { it.copy(hour = hour24.coerceIn(0, 23)) }
    }

    fun updateMinute(minute: Int) {
        _uiState.update { it.copy(minute = minute.coerceIn(0, 59)) }
    }

    fun updatePeriod(isPm: Boolean) {
        _uiState.update { it.copy(hour = AlarmTimeCalculator.togglePeriod(it.hour, isPm)) }
    }

    fun toggleRepeatDay(dayIndex: Int) {
        _uiState.update {
            it.copy(repeatDaysBitmask = AlarmTimeCalculator.toggleDay(it.repeatDaysBitmask, dayIndex))
        }
    }

    fun setRepeatBitmask(bitmask: Int) {
        _uiState.update { it.copy(repeatDaysBitmask = bitmask) }
    }

    fun updateLabel(label: String) {
        _uiState.update { it.copy(label = label.take(36)) }
    }

    fun updateRingtoneUri(uri: String) {
        _uiState.update { it.copy(ringtoneUri = uri) }
    }

    fun updateVolume(volume: Float) {
        _uiState.update { it.copy(volume = volume.coerceIn(0.15f, 1.0f)) }
    }

    fun updateFadeInSeconds(seconds: Int) {
        _uiState.update { it.copy(fadeInSeconds = seconds) }
    }

    fun updateSmartDucking(enabled: Boolean) {
        _uiState.update { it.copy(smartDuckingEnabled = enabled) }
    }

    fun selectMissionType(slotIndex: Int, missionKey: String) {
        _uiState.update { state ->
            val updated = state.missions.toMutableList()
            val newConfig = MissionEngine.createDefaultByKey(missionKey)
            if (slotIndex in updated.indices) {
                updated[slotIndex] = newConfig
            } else if (slotIndex == 1 && updated.size == 1) {
                updated.add(newConfig)
            }
            state.copy(missions = updated)
        }
    }

    fun updateMissionConfig(slotIndex: Int, config: MissionConfig) {
        _uiState.update { state ->
            val updated = state.missions.toMutableList()
            if (slotIndex in updated.indices) {
                updated[slotIndex] = config
            }
            state.copy(missions = updated)
        }
    }

    fun toggleSecondMission(enableSecond: Boolean) {
        _uiState.update { state ->
            val updated = if (enableSecond) {
                if (state.missions.size < 2) {
                    val second = if (state.missions.firstOrNull() is MissionConfig.StroopMission) {
                        MissionConfig.MathMission()
                    } else {
                        MissionConfig.StroopMission()
                    }
                    state.missions + second
                } else {
                    state.missions
                }
            } else {
                listOf(state.missions.firstOrNull() ?: MissionConfig.MathMission())
            }
            state.copy(missions = updated)
        }
    }

    fun setPreviewVisible(visible: Boolean) {
        _uiState.update { it.copy(isPreviewingMission = visible) }
    }

    fun saveAlarm(onSaved: () -> Unit) {
        viewModelScope.launch {
            val s = _uiState.value
            val alarm = Alarm(
                id = s.alarmId,
                hour = s.hour,
                minute = s.minute,
                repeatDaysBitmask = s.repeatDaysBitmask,
                label = s.label.trim().ifBlank { "Morning Mission" },
                ringtoneUri = s.ringtoneUri,
                volume = s.volume,
                fadeInSeconds = s.fadeInSeconds,
                smartDuckingEnabled = s.smartDuckingEnabled,
                missions = s.missions.ifEmpty { listOf(MissionConfig.MathMission()) },
                isEnabled = true
            )
            alarmRepository.saveAlarm(alarm)
            onSaved()
        }
    }

    fun deleteAlarm(onDeleted: () -> Unit) {
        val id = _uiState.value.alarmId
        if (id <= 0L) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            val existing = alarmRepository.getAlarmById(id)
            if (existing != null) {
                alarmRepository.deleteAlarm(existing)
            }
            onDeleted()
        }
    }

    class Factory(
        private val alarmId: Long,
        private val alarmRepository: AlarmRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlarmEditorViewModel(alarmId, alarmRepository, preferencesRepository) as T
        }
    }
}
