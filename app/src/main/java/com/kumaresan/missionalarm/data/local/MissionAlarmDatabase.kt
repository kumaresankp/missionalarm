package com.kumaresan.missionalarm.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AlarmEntity::class, WakeStreakEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(MissionChainConverter::class)
abstract class MissionAlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun wakeStreakDao(): WakeStreakDao

    companion object {
        @Volatile
        private var INSTANCE: MissionAlarmDatabase? = null

        fun getInstance(context: Context): MissionAlarmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MissionAlarmDatabase::class.java,
                    "mission_alarm.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
