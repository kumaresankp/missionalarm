package com.kumaresan.missionalarm.data.repository

import com.kumaresan.missionalarm.alarm.AlarmScheduler
import com.kumaresan.missionalarm.data.local.AlarmDao
import com.kumaresan.missionalarm.data.local.AlarmEntity
import com.kumaresan.missionalarm.data.local.WakeStreakDao
import com.kumaresan.missionalarm.data.local.WakeStreakEntity
import com.kumaresan.missionalarm.domain.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class AlarmRepository(
    private val alarmDao: AlarmDao,
    private val wakeStreakDao: WakeStreakDao,
    private val alarmScheduler: AlarmScheduler
) {

    val alarmsFlow: Flow<List<Alarm>> = alarmDao.observeAllAlarms().map { list ->
        list.map { it.toDomain() }
    }

    val currentStreakFlow: Flow<Int> = wakeStreakDao.observeAllStreaks().map { entries ->
        calculateConsecutiveStreak(entries.map { it.dateEpochDay }.toSet())
    }

    val wakeStreaksFlow: Flow<List<WakeStreakEntity>> = wakeStreakDao.observeAllStreaks()

    suspend fun getAlarmById(id: Long): Alarm? =
        alarmDao.getAlarmById(id)?.toDomain()

    suspend fun getEnabledAlarms(): List<Alarm> =
        alarmDao.getEnabledAlarms().map { it.toDomain() }

    suspend fun saveAlarm(alarm: Alarm): Alarm {
        val entity = AlarmEntity.fromDomain(alarm)
        val savedId = if (alarm.id == 0L) {
            alarmDao.upsertAlarm(entity)
        } else {
            alarmDao.upsertAlarm(entity)
            alarm.id
        }
        val saved = alarm.copy(id = savedId)
        if (saved.isEnabled) {
            alarmScheduler.schedule(saved)
        } else {
            alarmScheduler.cancel(saved.id)
        }
        return saved
    }

    suspend fun setAlarmEnabled(alarm: Alarm, enabled: Boolean) {
        alarmDao.setAlarmEnabled(alarm.id, enabled)
        val updated = alarm.copy(isEnabled = enabled)
        if (enabled) {
            alarmScheduler.schedule(updated)
        } else {
            alarmScheduler.cancel(updated.id)
        }
    }

    suspend fun deleteAlarm(alarm: Alarm) {
        alarmScheduler.cancel(alarm.id)
        alarmDao.deleteAlarmById(alarm.id)
    }

    suspend fun handleAlarmFired(alarmId: Long) {
        val alarm = getAlarmById(alarmId) ?: return
        if (alarm.isRecurring) {
            // Schedule the next recurring occurrence
            alarmScheduler.schedule(alarm)
        } else {
            // One-time alarm turns off once triggered
            alarmDao.setAlarmEnabled(alarm.id, false)
            alarmScheduler.cancel(alarm.id)
        }
    }

    suspend fun rescheduleAllEnabled() {
        getEnabledAlarms().forEach { alarm ->
            alarmScheduler.schedule(alarm)
        }
    }

    suspend fun recordWakeCompletion(alarmLabel: String, missionsCompletedCount: Int) {
        val today = LocalDate.now().toEpochDay()
        wakeStreakDao.insertStreak(
            WakeStreakEntity(
                dateEpochDay = today,
                completedAtMillis = System.currentTimeMillis(),
                alarmLabel = alarmLabel,
                missionsCompletedCount = missionsCompletedCount
            )
        )
    }

    internal fun calculateConsecutiveStreak(
        completedEpochDays: Set<Long>,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): Int {
        if (completedEpochDays.isEmpty()) return 0
        var cursor = when {
            completedEpochDays.contains(todayEpochDay) -> todayEpochDay
            completedEpochDays.contains(todayEpochDay - 1) -> todayEpochDay - 1
            else -> return 0
        }
        var streak = 0
        while (completedEpochDays.contains(cursor)) {
            streak++
            cursor--
        }
        return streak
    }
}
