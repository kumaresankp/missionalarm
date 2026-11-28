package com.kumaresan.missionalarm.domain.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object AlarmTimeCalculator {

    /** Bit order: index 0 = Monday .. index 6 = Sunday */
    val orderedDays: List<DayOfWeek> = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY
    )

    val dayInitials: List<String> = listOf("M", "T", "W", "T", "F", "S", "S")

    fun isDaySelected(bitmask: Int, dayIndex: Int): Boolean =
        (bitmask and (1 shl dayIndex)) != 0

    fun toggleDay(bitmask: Int, dayIndex: Int): Int =
        bitmask xor (1 shl dayIndex)

    fun dayIndexOf(dayOfWeek: DayOfWeek): Int = dayOfWeek.value - 1

    /**
     * Computes the exact epoch milliseconds of the next occurrence of [alarm]
     * strictly after [nowMillis].
     */
    fun nextTriggerMillis(
        alarm: Alarm,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val targetTime = LocalTime.of(alarm.hour.coerceIn(0, 23), alarm.minute.coerceIn(0, 59))

        if (alarm.repeatDaysBitmask == 0) {
            var candidate = ZonedDateTime.of(now.toLocalDate(), targetTime, zoneId)
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }
            return candidate.toInstant().toEpochMilli()
        }

        for (offset in 0..7) {
            val date: LocalDate = now.toLocalDate().plusDays(offset.toLong())
            val dayIdx = dayIndexOf(date.dayOfWeek)
            if (isDaySelected(alarm.repeatDaysBitmask, dayIdx)) {
                val candidate = ZonedDateTime.of(date, targetTime, zoneId)
                if (candidate.isAfter(now)) {
                    return candidate.toInstant().toEpochMilli()
                }
            }
        }
        return now.plusDays(1).with(targetTime).toInstant().toEpochMilli()
    }

    fun findSoonestTrigger(
        alarms: List<Alarm>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Alarm, Long>? =
        alarms.asSequence()
            .filter { it.isEnabled }
            .map { it to nextTriggerMillis(it, nowMillis) }
            .minByOrNull { it.second }

    fun formatCountdown(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMillis = (triggerMillis - nowMillis).coerceAtLeast(0L)
        val duration = Duration.ofMillis(diffMillis)
        val totalMinutes = duration.toMinutes()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        return when {
            totalMinutes < 1 -> "less than 1m"
            days > 0 -> "${days}d ${hours}h ${minutes}m"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    fun formatTimeParts(hour24: Int, minute: Int, use24Hour: Boolean): Pair<String, String> {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        return if (use24Hour) {
            String.format("%02d:%02d", safeHour, safeMinute) to ""
        } else {
            val period = if (safeHour < 12) "AM" else "PM"
            val hour12 = when {
                safeHour == 0 -> 12
                safeHour > 12 -> safeHour - 12
                else -> safeHour
            }
            String.format("%02d:%02d", hour12, safeMinute) to period
        }
    }

    fun formatRepeatSummary(bitmask: Int): String {
        if (bitmask == 0) return "One-time"
        val weekdaysMask = 0b0011111
        val weekendMask = 0b1100000
        val everyDayMask = 0b1111111
        return when (bitmask) {
            everyDayMask -> "Every day"
            weekdaysMask -> "Weekdays"
            weekendMask -> "Weekends"
            else -> {
                val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                names.filterIndexed { index, _ -> isDaySelected(bitmask, index) }.joinToString(", ")
            }
        }
    }
}
