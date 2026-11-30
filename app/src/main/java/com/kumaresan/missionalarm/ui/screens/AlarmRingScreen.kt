package com.kumaresan.missionalarm.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.missions.MissionChainHost
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.delay
import java.time.LocalTime

@Composable
fun AlarmRingScreen(
    label: String,
    missions: List<MissionConfig>,
    smartDuckingEnabled: Boolean,
    isDucked: Boolean,
    volumePercent: Int,
    use24Hour: Boolean,
    isCompleted: Boolean,
    completionGreeting: String? = null,
    onInteraction: () -> Unit,
    onAllMissionsCompleted: () -> Unit,
    onFinishActivity: () -> Unit
) {
    // Block system back navigation until all missions are solved
    BackHandler(enabled = !isCompleted) {}

    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    var missionIndex by remember { mutableIntStateOf(0) }
    var missionTotal by remember { mutableIntStateOf(missions.size.coerceAtLeast(1)) }
    var stepDone by remember { mutableIntStateOf(0) }
    var stepTotal by remember { mutableIntStateOf(1) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1_000L)
        }
    }

    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            delay(2_200L)
            onFinishActivity()
        }
    }

    val (clockText, period) = AlarmTimeCalculator.formatTimeParts(
        currentTime.hour,
        currentTime.minute,
        use24Hour
    )
    val secondsText = String.format(":%02d", currentTime.second)

    val pulseTransition = rememberInfiniteTransition(label = "duckPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MissionColors.CanvasObsidian)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        if (!isCompleted) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Ringing Status Header
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = label.uppercase(),
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.SignalRed
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = clockText,
                                    style = MissionTypography.ClockCard.copy(fontSize = 38.sp),
                                    color = MissionColors.TextPrimary
                                )
                                Text(
                                    text = secondsText,
                                    style = MissionTypography.TabularMetric.copy(fontSize = 22.sp),
                                    color = MissionColors.TextSecondary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                if (period.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = period,
                                        style = MissionTypography.HardwareBadge,
                                        color = MissionColors.TextSecondary,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                            }
                        }

                        // Smart Audio Ducking Pulsing Indicator Badge
                        val badgeColor = when {
                            smartDuckingEnabled && isDucked -> MissionColors.ElectricLime
                            else -> MissionColors.SignalRed
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeColor.copy(alpha = 0.14f))
                                .border(
                                    1.dp,
                                    badgeColor.copy(alpha = pulseAlpha),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = if (isDucked) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = badgeColor.copy(alpha = pulseAlpha),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDucked) "DUCKED 25%" else "VOL $volumePercent%",
                                style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                    }

                    // Mission Progress Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MissionColors.SurfaceElevated)
                            .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mission ${missionIndex + 1} of $missionTotal • $stepDone/$stepTotal Solved",
                            style = MissionTypography.HardwareBadge.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MissionColors.TextPrimary
                        )
                        if (smartDuckingEnabled) {
                            Text(
                                text = if (isDucked) "AUDIO DUCKED" else "4S IDLE = 100%",
                                style = MissionTypography.SectionLabel,
                                color = if (isDucked) MissionColors.ElectricLime else MissionColors.TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Centered Interactive Mission Canvas
                MissionChainHost(
                    missions = missions,
                    onInteraction = onInteraction,
                    onProgressChanged = { mIdx, mTotal, done, total ->
                        missionIndex = mIdx
                        missionTotal = mTotal
                        stepDone = done
                        stepTotal = total
                    },
                    onAllMissionsCompleted = onAllMissionsCompleted,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            // Dynamic time-aware completion celebration state
            val fallbackGreeting = rememberSaveable(isCompleted) {
                AlarmTimeCalculator.completionGreeting(LocalTime.now())
            }
            val resolvedGreeting = completionGreeting ?: fallbackGreeting

            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                TactileCard(
                    isActive = true,
                    accentGlowColor = MissionColors.ElectricLime,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(MissionColors.ElectricLimeGlow)
                                .border(2.dp, MissionColors.ElectricLime, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Mission Completed",
                                tint = MissionColors.ElectricLime,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = resolvedGreeting,
                            style = MissionTypography.ClockCard.copy(
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            ),
                            color = MissionColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Alarm disarmed • Streak updated",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MissionColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(26.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MissionColors.ElectricLime)
                                .clickable { onFinishActivity() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "DISMISS",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = MissionColors.CanvasObsidian
                            )
                        }
                    }
                }
            }
        }
    }
}
