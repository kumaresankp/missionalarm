package com.kumaresan.missionalarm.data.local

import androidx.room.TypeConverter
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import kotlinx.serialization.json.Json

object MissionJson {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(missions: List<MissionConfig>): String =
        json.encodeToString(missions)

    fun decode(raw: String): List<MissionConfig> =
        runCatching {
            json.decodeFromString<List<MissionConfig>>(raw)
        }.getOrElse {
            listOf(MissionConfig.MathMission())
        }.ifEmpty {
            listOf(MissionConfig.MathMission())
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
