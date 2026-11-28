package com.kumaresan.missionalarm.domain.model

import com.kumaresan.missionalarm.domain.mission.MissionConfig

/**
 * Domain model representing a scheduled wake-up alarm and its mission chain.
 * [repeatDaysBitmask] encodes Monday (bit 0) through Sunday (bit 6); 0 means one-time.
 */
data class Alarm(
    val id: Long = 0L,
    val hour: Int = 7,
    val minute: Int = 0,
    val repeatDaysBitmask: Int = 0,
    val label: String = "Morning Mission",
    val ringtoneUri: String = "",
    val volume: Float = 0.85f,
    val fadeInSeconds: Int = 15,
    val smartDuckingEnabled: Boolean = true,
    val missions: List<MissionConfig> = listOf(MissionConfig.MathMission()),
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isRecurring: Boolean get() = repeatDaysBitmask != 0
}
