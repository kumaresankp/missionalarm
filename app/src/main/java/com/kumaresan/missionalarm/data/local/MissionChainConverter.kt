package com.kumaresan.missionalarm.data.local

import androidx.room.TypeConverter
import com.kumaresan.missionalarm.alarm.AlarmDutyLog
import com.kumaresan.missionalarm.domain.mission.MathDifficulty
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.mission.TypingMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object MissionJson {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(missions: List<MissionConfig>): String =
        json.encodeToString(MissionEngine.sanitizeChain(missions))

    fun decode(raw: String): List<MissionConfig> {
        if (raw.isBlank()) {
            AlarmDutyLog.w("MissionJson.decode received blank JSON; defaulting to MathMission")
            return listOf(MissionConfig.MathMission())
        }

        val primary = runCatching {
            json.decodeFromString<List<MissionConfig>>(raw)
        }.onSuccess { decoded ->
            AlarmDutyLog.d(
                "Mission configuration decoded: count=${decoded.size}, types=[${decoded.joinToString(" -> ") { it.missionKey }}]"
            )
        }.onFailure { error ->
            AlarmDutyLog.e(
                "Primary MissionJson.decode failed for raw='$raw'; attempting manual discriminator recovery",
                error
            )
        }.getOrNull()

        if (!primary.isNullOrEmpty()) {
            return MissionEngine.sanitizeChain(primary)
        }

        val recovered = recoverFromJsonElements(raw)
        if (recovered.isNotEmpty()) {
            AlarmDutyLog.w(
                "Recovered mission config manually: [${recovered.joinToString(" -> ") { it.missionKey }}]"
            )
            return MissionEngine.sanitizeChain(recovered)
        }

        AlarmDutyLog.e("All MissionJson decode attempts failed for raw='$raw'; falling back to MathMission")
        return listOf(MissionConfig.MathMission())
    }

    private fun recoverFromJsonElements(raw: String): List<MissionConfig> {
        return runCatching {
            val array = json.parseToJsonElement(raw).jsonArray
            array.mapNotNull { element ->
                val obj = element.jsonObject
                when (obj["type"]?.jsonPrimitive?.content) {
                    MissionConfig.MathMission.KEY -> {
                        val count = obj["problemCount"]?.jsonPrimitive?.intOrNull ?: 3
                        val diffName = obj["difficulty"]?.jsonPrimitive?.content
                        val difficulty = MathDifficulty.entries.firstOrNull { it.name == diffName }
                            ?: MathDifficulty.MEDIUM
                        MissionConfig.MathMission(problemCount = count, difficulty = difficulty)
                    }
                    MissionConfig.MemoryGridMission.KEY -> {
                        val gridSize = obj["gridSize"]?.jsonPrimitive?.intOrNull ?: 3
                        val roundCount = obj["roundCount"]?.jsonPrimitive?.intOrNull ?: 2
                        MissionConfig.MemoryGridMission(gridSize = gridSize, roundCount = roundCount)
                    }
                    MissionConfig.TypingMission.KEY -> {
                        val modeName = obj["mode"]?.jsonPrimitive?.content
                        val mode = TypingMode.entries.firstOrNull { it.name == modeName }
                            ?: TypingMode.ALPHANUMERIC
                        MissionConfig.TypingMission(mode = mode)
                    }
                    MissionConfig.StroopMission.KEY -> {
                        val roundCount = obj["roundCount"]?.jsonPrimitive?.intOrNull ?: 6
                        MissionConfig.StroopMission(roundCount = roundCount)
                    }
                    else -> null
                }
            }
        }.onFailure { error ->
            AlarmDutyLog.e("Manual MissionJson recovery failed for raw='$raw'", error)
        }.getOrDefault(emptyList())
    }
}

class MissionChainConverter {
    @TypeConverter
    fun fromMissionList(missions: List<MissionConfig>): String =
        MissionJson.encode(missions)

    @TypeConverter
    fun toMissionList(raw: String): List<MissionConfig> =
        MissionJson.decode(raw)
}
