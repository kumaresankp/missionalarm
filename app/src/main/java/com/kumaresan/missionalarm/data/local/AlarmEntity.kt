package com.kumaresan.missionalarm.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kumaresan.missionalarm.domain.model.Alarm

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val repeatDaysBitmask: Int,
    val label: String,
    val ringtoneUri: String,
    val volume: Float,
    val fadeInSeconds: Int,
    val smartDuckingEnabled: Boolean,
    val missionChainJson: String,
    val isEnabled: Boolean,
    val createdAt: Long
) {
    fun toDomain(): Alarm = Alarm(
        id = id,
        hour = hour,
        minute = minute,
        repeatDaysBitmask = repeatDaysBitmask,
        label = label,
        ringtoneUri = ringtoneUri,
        volume = volume,
        fadeInSeconds = fadeInSeconds,
        smartDuckingEnabled = smartDuckingEnabled,
        missions = MissionJson.decode(missionChainJson),
        isEnabled = isEnabled,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(alarm: Alarm): AlarmEntity = AlarmEntity(
            id = alarm.id,
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysBitmask = alarm.repeatDaysBitmask,
            label = alarm.label,
            ringtoneUri = alarm.ringtoneUri,
            volume = alarm.volume,
            fadeInSeconds = alarm.fadeInSeconds,
            smartDuckingEnabled = alarm.smartDuckingEnabled,
            missionChainJson = MissionJson.encode(alarm.missions),
            isEnabled = alarm.isEnabled,
            createdAt = alarm.createdAt
        )
    }
}
