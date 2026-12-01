package com.kumaresan.missionalarm.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kumaresan.missionalarm.data.local.UserPreferencesRepository
import com.kumaresan.missionalarm.data.repository.AlarmRepository
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val alarms: List<Alarm> = emptyList(),
    val streakCount: Int = 0,
    val use24Hour: Boolean = false,
    val permissionOnboardingSeen: Boolean = true,
    val autostartAcknowledged: Boolean = false,
    val nowMillis: Long = System.currentTimeMillis(),
    val nextAlarm: Pair<Alarm, Long>? = null
)

class HomeViewModel(
    private val alarmRepository: AlarmRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val tickerMillis = MutableStateFlow(System.currentTimeMillis())

    init {
        viewModelScope.launch {
            while (true) {
                tickerMillis.value = System.currentTimeMillis()
                delay(15_000L)
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        alarmRepository.alarmsFlow,
        alarmRepository.currentStreakFlow,
        preferencesRepository.preferencesFlow,
        tickerMillis
    ) { alarms, streak, prefs, now ->
        HomeUiState(
            alarms = alarms,
            streakCount = streak,
            use24Hour = prefs.use24HourFormat,
            permissionOnboardingSeen = prefs.permissionBannerDismissed,
            autostartAcknowledged = prefs.autostartAcknowledged,
            nowMillis = now,
            nextAlarm = AlarmTimeCalculator.findSoonestTrigger(alarms, now)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun toggleAlarm(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch {
            alarmRepository.setAlarmEnabled(alarm, enabled)
            tickerMillis.value = System.currentTimeMillis()
        }
    }

    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            alarmRepository.deleteAlarm(alarm)
            tickerMillis.value = System.currentTimeMillis()
        }
    }

    fun toggle24HourFormat() {
        viewModelScope.launch {
            preferencesRepository.setUse24HourFormat(!uiState.value.use24Hour)
        }
    }

    fun markPermissionOnboardingSeen() {
        viewModelScope.launch {
            preferencesRepository.setPermissionBannerDismissed(true)
        }
    }

    fun markAutostartAcknowledged() {
        viewModelScope.launch {
            preferencesRepository.setAutostartAcknowledged(true)
        }
    }

    class Factory(
        private val alarmRepository: AlarmRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(alarmRepository, preferencesRepository) as T
        }
    }
}
