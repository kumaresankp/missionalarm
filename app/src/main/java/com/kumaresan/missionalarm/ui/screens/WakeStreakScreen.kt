package com.kumaresan.missionalarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumaresan.missionalarm.data.local.UserPreferences
import com.kumaresan.missionalarm.data.local.UserPreferencesRepository
import com.kumaresan.missionalarm.data.local.WakeStreakEntity
import com.kumaresan.missionalarm.data.repository.AlarmRepository
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.components.IndustrialSubScreenScaffold
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WakeStreakScreen(
    alarmRepository: AlarmRepository,
    preferencesRepository: UserPreferencesRepository,
    onNavigateBack: () -> Unit
) {
    val currentStreak by alarmRepository.currentStreakFlow.collectAsStateWithLifecycle(initialValue = 0)
    val streakEntries by alarmRepository.wakeStreaksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val prefs by preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferences()
    )

    val bestStreak = remember(streakEntries) {
        calculateLongestStreak(streakEntries.map { it.dateEpochDay }.toSet())
    }
    val totalMissions = remember(streakEntries) {
        streakEntries.sumOf { it.missionsCompletedCount }
    }

    IndustrialSubScreenScaffold(
        title = "Wake-up Streak",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "streak_hero") {
                TactileCard(
                    isActive = currentStreak > 0,
                    accentGlowColor = MissionColors.ElectricLime,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (currentStreak > 0) {
                                        MissionColors.ElectricLimeGlow
                                    } else {
                                        MissionColors.CanvasObsidian
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (currentStreak > 0) {
                                        MissionColors.ElectricLime.copy(alpha = 0.45f)
                                    } else {
                                        MissionColors.BorderHairline
                                    },
                                    RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (currentStreak > 0) MissionColors.ElectricLime else MissionColors.TextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "$currentStreak",
                            style = MissionTypography.ClockHero.copy(fontSize = 52.sp),
                            color = if (currentStreak > 0) MissionColors.ElectricLime else MissionColors.TextPrimary
                        )
                        Text(
                            text = if (currentStreak == 1) "CONSECUTIVE DAY" else "CONSECUTIVE DAYS",
                            style = MissionTypography.SectionLabel,
                            color = MissionColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (currentStreak > 0) {
                                "Complete your wake-up missions daily to keep your streak alive."
                            } else {
                                "Complete an alarm mission to start your wake-up streak."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item(key = "streak_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StreakMetricCard(
                        label = "BEST STREAK",
                        value = "$bestStreak d",
                        modifier = Modifier.weight(1f)
                    )
                    StreakMetricCard(
                        label = "WAKE DAYS",
                        value = "${streakEntries.size}",
                        modifier = Modifier.weight(1f)
                    )
                    StreakMetricCard(
                        label = "MISSIONS",
                        value = "$totalMissions",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "history_heading") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "RECENT COMPLETIONS",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (streakEntries.isEmpty()) {
                item(key = "empty_history") {
                    TactileCard(
                        isActive = false,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NO COMPLETIONS LOGGED YET",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Your locally recorded alarm mission completions will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionColors.TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = streakEntries.take(30),
                    key = { it.dateEpochDay }
                ) { entry ->
                    WakeStreakHistoryRow(entry = entry, use24Hour = prefs.use24HourFormat)
                }
            }
        }
    }
}

@Composable
private fun StreakMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, shape)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            style = MissionTypography.TabularMetric.copy(fontWeight = FontWeight.Bold),
            color = MissionColors.TextPrimary
        )
        Text(
            text = label,
            style = MissionTypography.SectionLabel.copy(fontSize = 9.sp),
            color = MissionColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WakeStreakHistoryRow(
    entry: WakeStreakEntity,
    use24Hour: Boolean
) {
    val shape = RoundedCornerShape(16.dp)
    val dateLabel = remember(entry.dateEpochDay) {
        LocalDate.ofEpochDay(entry.dateEpochDay)
            .format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
    }
    val completedTimeLabel = remember(entry.completedAtMillis, use24Hour) {
        val zdt = Instant.ofEpochMilli(entry.completedAtMillis).atZone(ZoneId.systemDefault())
        val (timeStr, period) = AlarmTimeCalculator.formatTimeParts(zdt.hour, zdt.minute, use24Hour)
        if (period.isEmpty()) timeStr else "$timeStr $period"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.alarmLabel.ifBlank { "Alarm Mission" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MissionColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$dateLabel · $completedTimeLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MissionColors.ElectricLimeGlow)
                .border(
                    1.dp,
                    MissionColors.ElectricLime.copy(alpha = 0.35f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${entry.missionsCompletedCount} MISSION${if (entry.missionsCompletedCount > 1) "S" else ""}",
                style = MissionTypography.HardwareBadge.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MissionColors.ElectricLime
            )
        }
    }
}

private fun calculateLongestStreak(days: Set<Long>): Int {
    if (days.isEmpty()) return 0
    val sorted = days.sorted()
    var best = 1
    var run = 1
    for (i in 1 until sorted.size) {
        if (sorted[i] == sorted[i - 1] + 1L) {
            run++
            if (run > best) best = run
        } else {
            run = 1
        }
    }
    return best
}
