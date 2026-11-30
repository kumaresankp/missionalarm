package com.kumaresan.missionalarm

import com.kumaresan.missionalarm.data.local.MissionJson
import com.kumaresan.missionalarm.domain.mission.MathDifficulty
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.TypingMode
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.screens.formatStreakAccessibilityLabel
import com.kumaresan.missionalarm.ui.screens.resolveSplashDurationScale
import com.kumaresan.missionalarm.ui.screens.shouldPlayColdSplash
import com.kumaresan.missionalarm.ui.screens.shouldUseTwoRowHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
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

    @Test
    fun twelveHourToTwentyFourHourConversionIsExact() {
        assertEquals(0, AlarmTimeCalculator.toHour24(12, isPm = false))
        assertEquals(6, AlarmTimeCalculator.toHour24(6, isPm = false))
        assertEquals(11, AlarmTimeCalculator.toHour24(11, isPm = false))
        assertEquals(12, AlarmTimeCalculator.toHour24(12, isPm = true))
        assertEquals(18, AlarmTimeCalculator.toHour24(6, isPm = true))
        assertEquals(23, AlarmTimeCalculator.toHour24(11, isPm = true))

        assertEquals(6, AlarmTimeCalculator.toHour12(18))
        assertEquals(true, AlarmTimeCalculator.isPm(18))
        assertEquals(12, AlarmTimeCalculator.toHour12(0))
        assertEquals(false, AlarmTimeCalculator.isPm(0))
        assertEquals(12, AlarmTimeCalculator.toHour12(12))
        assertEquals(true, AlarmTimeCalculator.isPm(12))
    }

    @Test
    fun completionGreetingCoversAllTimeRangesAndBoundaries() {
        assertEquals("Mission Complete!", AlarmTimeCalculator.completionGreeting(LocalTime.of(0, 0)))
        assertEquals("Mission Complete!", AlarmTimeCalculator.completionGreeting(LocalTime.of(2, 30)))
        assertEquals("Mission Complete!", AlarmTimeCalculator.completionGreeting(LocalTime.of(4, 59)))

        assertEquals("Good Morning!", AlarmTimeCalculator.completionGreeting(LocalTime.of(5, 0)))
        assertEquals("Good Morning!", AlarmTimeCalculator.completionGreeting(LocalTime.of(8, 15)))
        assertEquals("Good Morning!", AlarmTimeCalculator.completionGreeting(LocalTime.of(11, 59)))

        assertEquals("Good Afternoon!", AlarmTimeCalculator.completionGreeting(LocalTime.of(12, 0)))
        assertEquals("Good Afternoon!", AlarmTimeCalculator.completionGreeting(LocalTime.of(14, 45)))
        assertEquals("Good Afternoon!", AlarmTimeCalculator.completionGreeting(LocalTime.of(16, 59)))

        assertEquals("Good Evening!", AlarmTimeCalculator.completionGreeting(LocalTime.of(17, 0)))
        assertEquals("Good Evening!", AlarmTimeCalculator.completionGreeting(LocalTime.of(19, 14)))
        assertEquals("Good Evening!", AlarmTimeCalculator.completionGreeting(LocalTime.of(20, 59)))

        assertEquals("Mission Complete!", AlarmTimeCalculator.completionGreeting(LocalTime.of(21, 0)))
        assertEquals("Mission Complete!", AlarmTimeCalculator.completionGreeting(LocalTime.of(22, 30)))
        assertEquals("Mission Complete!", AlarmTimeCalculator.completionGreeting(LocalTime.of(23, 59)))
    }

    @Test
    fun headerLayoutAdaptsAcrossWidthsFontScalesAndStreaks() {
        // 320dp screen (36dp horizontal padding -> 284dp available) always uses two-row layout
        listOf(0, 9, 99, 365, 1000).forEach { streak ->
            assertTrue(shouldUseTwoRowHeader(availableWidthDp = 284f, fontScale = 1.0f, streakCount = streak))
        }

        // 360dp screen (324dp available) fits 0..99 in single row, adapts to two-row for 365+ or large font
        assertFalse(shouldUseTwoRowHeader(availableWidthDp = 324f, fontScale = 1.0f, streakCount = 0))
        assertFalse(shouldUseTwoRowHeader(availableWidthDp = 324f, fontScale = 1.0f, streakCount = 9))
        assertFalse(shouldUseTwoRowHeader(availableWidthDp = 324f, fontScale = 1.0f, streakCount = 99))
        assertTrue(shouldUseTwoRowHeader(availableWidthDp = 324f, fontScale = 1.0f, streakCount = 365))
        assertTrue(shouldUseTwoRowHeader(availableWidthDp = 324f, fontScale = 1.0f, streakCount = 1000))
        assertTrue(shouldUseTwoRowHeader(availableWidthDp = 324f, fontScale = 1.3f, streakCount = 0))

        // 393dp (357dp available) and 412dp (376dp available) fit 0..1000+ in single row at 1.0x font scale
        listOf(357f, 376f).forEach { width ->
            listOf(0, 9, 99, 365, 1000).forEach { streak ->
                assertFalse(shouldUseTwoRowHeader(availableWidthDp = width, fontScale = 1.0f, streakCount = streak))
            }
            assertTrue(shouldUseTwoRowHeader(availableWidthDp = width, fontScale = 1.3f, streakCount = 0))
        }
    }

    @Test
    fun streakAccessibilityLabelUsesSingularAndPluralForms() {
        assertEquals("0-day wake streak", formatStreakAccessibilityLabel(0))
        assertEquals("1-day wake streak", formatStreakAccessibilityLabel(1))
        assertEquals("9-day wake streak", formatStreakAccessibilityLabel(9))
        assertEquals("99-day wake streak", formatStreakAccessibilityLabel(99))
        assertEquals("365-day wake streak", formatStreakAccessibilityLabel(365))
        assertEquals("1000-day wake streak", formatStreakAccessibilityLabel(1000))
    }

    @Test
    fun splashPolicyPlaysOnlyOnCleanColdLaunchWithAnimationsEnabled() {
        // Cold launch with normal animation scale -> plays
        assertTrue(
            shouldPlayColdSplash(
                isFreshLaunch = true,
                hasShownColdStartSplash = false,
                isAlarmCurrentlyRinging = false,
                animatorDurationScale = 1.0f
            )
        )

        // Warm launch / already shown in process -> skips
        assertFalse(
            shouldPlayColdSplash(
                isFreshLaunch = true,
                hasShownColdStartSplash = true,
                isAlarmCurrentlyRinging = false,
                animatorDurationScale = 1.0f
            )
        )

        // Rotation or process recreation (savedInstanceState != null) -> skips
        assertFalse(
            shouldPlayColdSplash(
                isFreshLaunch = false,
                hasShownColdStartSplash = false,
                isAlarmCurrentlyRinging = false,
                animatorDurationScale = 1.0f
            )
        )

        // Active alarm ringing -> skips
        assertFalse(
            shouldPlayColdSplash(
                isFreshLaunch = true,
                hasShownColdStartSplash = false,
                isAlarmCurrentlyRinging = true,
                animatorDurationScale = 1.0f
            )
        )

        // Disabled system animations -> skips
        assertFalse(
            shouldPlayColdSplash(
                isFreshLaunch = true,
                hasShownColdStartSplash = false,
                isAlarmCurrentlyRinging = false,
                animatorDurationScale = 0.0f
            )
        )

        // Scale clamping keeps duration bounded
        assertEquals(0.0f, resolveSplashDurationScale(0.0f), 0.001f)
        assertEquals(0.35f, resolveSplashDurationScale(0.1f), 0.001f)
        assertEquals(0.5f, resolveSplashDurationScale(0.5f), 0.001f)
        assertEquals(1.0f, resolveSplashDurationScale(2.0f), 0.001f)
    }
}
