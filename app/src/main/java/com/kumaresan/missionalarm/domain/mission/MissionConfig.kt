package com.kumaresan.missionalarm.domain.mission

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MathDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

@Serializable
enum class TypingMode(val label: String) {
    ALPHANUMERIC("8-Char Code"),
    MOTIVATIONAL("Wake Phrase")
}

/**
 * Modular mission specification persisted in Room as JSON.
 * New v2 sensor/camera missions (e.g., Barcode Scan, Step Counter) can be added
 * as new subclasses without changing alarm scheduling or ringing core logic.
 */
@Serializable
sealed interface MissionConfig {
    val missionKey: String

    @Serializable
    @SerialName("math")
    data class MathMission(
        val problemCount: Int = 3,
        val difficulty: MathDifficulty = MathDifficulty.MEDIUM
    ) : MissionConfig {
        override val missionKey: String get() = KEY
        companion object {
            const val KEY = "math"
        }
    }

    @Serializable
    @SerialName("memory_grid")
    data class MemoryGridMission(
        val gridSize: Int = 3,
        val roundCount: Int = 2
    ) : MissionConfig {
        override val missionKey: String get() = KEY
        companion object {
            const val KEY = "memory_grid"
        }
    }

    @Serializable
    @SerialName("typing")
    data class TypingMission(
        val mode: TypingMode = TypingMode.ALPHANUMERIC
    ) : MissionConfig {
        override val missionKey: String get() = KEY
        companion object {
            const val KEY = "typing"
        }
    }

    @Serializable
    @SerialName("stroop")
    data class StroopMission(
        val roundCount: Int = 6
    ) : MissionConfig {
        override val missionKey: String get() = KEY
        companion object {
            const val KEY = "stroop"
        }
    }
}
