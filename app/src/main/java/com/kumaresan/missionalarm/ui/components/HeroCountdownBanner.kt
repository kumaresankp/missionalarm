package com.kumaresan.missionalarm.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

@Composable
fun HeroCountdownBanner(
    nextAlarm: Pair<Alarm, Long>?,
    nowMillis: Long,
    use24Hour: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val isArmed = nextAlarm != null

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        isActive = isArmed,
        showGlow = isArmed,
        accentGlowColor = MissionColors.ElectricLime,
        shape = RoundedCornerShape(22.dp)
    ) {
        // Subtle canvas-drawn dotted matrix pattern
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val spacing = 14.dp.toPx()
            val dotRadius = 1.15.dp.toPx()
            val dotColor = if (isArmed) {
                Color(0xFF233025)
            } else {
                Color(0xFF1A201D)
            }
            var x = spacing * 0.6f
            while (x < size.width) {
                var y = spacing * 0.6f
                while (y < size.height) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    y += spacing
                }
                x += spacing
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isArmed) {
                            Box(
                                modifier = Modifier
                                    .size((8f * pulseScale).dp)
                                    .clip(CircleShape)
                                    .background(MissionColors.ElectricLime.copy(alpha = 0.25f * pulseAlpha))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isArmed) {
                                        MissionColors.ElectricLime.copy(alpha = pulseAlpha)
                                    } else {
                                        MissionColors.TextMuted
                                    }
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArmed) "Next Alarm" else "Standby",
                        style = MissionTypography.SectionLabel,
                        color = if (isArmed) MissionColors.ElectricLime else MissionColors.TextSecondary
                    )
                }

                if (nextAlarm != null) {
                    val (alarm, _) = nextAlarm
                    val (timeStr, period) = AlarmTimeCalculator.formatTimeParts(
                        alarm.hour,
                        alarm.minute,
                        use24Hour
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MissionColors.CanvasObsidian.copy(alpha = 0.75f))
                            .border(1.dp, MissionColors.BorderActive, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (period.isEmpty()) timeStr else "$timeStr $period",
                            style = MissionTypography.HardwareBadge,
                            color = MissionColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (nextAlarm != null) {
                val (alarm, triggerMillis) = nextAlarm
                val countdown = AlarmTimeCalculator.formatCountdown(triggerMillis, nowMillis)
                Text(
                    text = "Next alarm in $countdown",
                    style = MissionTypography.TabularMetric.copy(
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MissionColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                val missionNames = alarm.missions.joinToString(" + ") { MissionEngine.titleOf(it) }
                Text(
                    text = "${alarm.label.ifBlank { "Wake-Up" }} • $missionNames",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionColors.TextSecondary
                )
            } else {
                Text(
                    text = "No active alarms",
                    style = MissionTypography.TabularMetric.copy(
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MissionColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap + below to arm a wake-up mission.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionColors.TextMuted
                )
            }
        }
    }
}

private val Int.sp
    get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
