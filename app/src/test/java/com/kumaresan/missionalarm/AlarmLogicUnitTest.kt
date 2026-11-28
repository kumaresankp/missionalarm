package com.kumaresan.missionalarm

import com.kumaresan.missionalarm.data.local.MissionJson
import com.kumaresan.missionalarm.domain.mission.MathDifficulty
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.TypingMode
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmLogicUnitTest {

    @Test
    fun oneTimeAlarmSchedulesNextDayIfTimePassed() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 11, 28, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val alarm = Alarm(id = 1L, hour = 7, minute = 30, repeatDaysBitmask = 0)
        val trigger = AlarmTimeCalculator.nextTriggerMillis(alarm, now, zone)
        val expected = ZonedDateTime.of(2026, 11, 29, 7, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun recurringAlarmSchedulesNextSelectedWeekday() {
        val zone = ZoneId.of("UTC")
        // 2026-11-28 is a Saturday (index 5)
        val now = ZonedDateTime.of(2026, 11, 28, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        // Weekdays only: Mon..Fri (bits 0..4 = 0b0011111) -> next is Monday 2026-11-30
        val alarm = Alarm(id = 2L, hour = 6, minute = 45, repeatDaysBitmask = 0b0011111)
        val trigger = AlarmTimeCalculator.nextTriggerMillis(alarm, now, zone)
        val expected = ZonedDateTime.of(2026, 11, 30, 6, 45, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun missionChainRoundTripsThroughJson() {
        val chain = listOf(
            MissionConfig.MathMission(problemCount = 4, difficulty = MathDifficulty.HARD),
            MissionConfig.TypingMission(mode = TypingMode.MOTIVATIONAL)
        )
        val encoded = MissionJson.encode(chain)
        val decoded = MissionJson.decode(encoded)
        assertEquals(chain, decoded)
    }

    @Test
    fun countdownFormattingProducesReadableOutput() {
        val now = 1_000_000L
        val sixHours42Mins = (6 * 60 + 42) * 60_000L
        val formatted = AlarmTimeCalculator.formatCountdown(now + sixHours42Mins, now)
        assertTrue(formatted == "6h 42m")
    }
}
