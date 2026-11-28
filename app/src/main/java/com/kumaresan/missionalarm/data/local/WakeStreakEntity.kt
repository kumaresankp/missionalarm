package com.kumaresan.missionalarm.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wake_streaks")
data class WakeStreakEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val completedAtMillis: Long,
    val alarmLabel: String,
    val missionsCompletedCount: Int
)
