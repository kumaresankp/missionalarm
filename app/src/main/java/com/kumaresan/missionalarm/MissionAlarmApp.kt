package com.kumaresan.missionalarm

import android.app.Application
import android.content.Context
import com.kumaresan.missionalarm.alarm.AlarmNotificationHelper
import com.kumaresan.missionalarm.alarm.AlarmScheduler
import com.kumaresan.missionalarm.data.local.MissionAlarmDatabase
import com.kumaresan.missionalarm.data.local.UserPreferencesRepository
import com.kumaresan.missionalarm.data.repository.AlarmRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MissionAlarmDatabase by lazy {
        MissionAlarmDatabase.getInstance(appContext)
    }

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(appContext)
    }

    val alarmRepository: AlarmRepository by lazy {
        AlarmRepository(
            alarmDao = database.alarmDao(),
            wakeStreakDao = database.wakeStreakDao(),
            alarmScheduler = alarmScheduler
        )
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }
}

class MissionAlarmApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlarmNotificationHelper.ensureChannel(this)
    }
}
