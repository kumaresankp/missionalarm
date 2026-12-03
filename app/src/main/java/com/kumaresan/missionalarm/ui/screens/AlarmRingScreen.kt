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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.missions.MissionChainController
import com.kumaresan.missionalarm.ui.missions.MissionChainHost
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.Locale

@Composable
fun AlarmRingScreen(
    uiState: AlarmRingUiState,
    missionController: MissionChainController,
    use24Hour: Boolean,
    onRetryMission: () -> Unit,
    onSwitchToFallbackMission: () -> Unit,
    onEmergencyDismiss: () -> Unit,
    onFinishActivity: () -> Unit
) {
    val isCompleted = uiState.isCompleted
    var showEmergencyConfirm by rememberSaveable { mutableStateOf(false) }

    // Block system back navigation until all missions are solved or dismissed
    BackHandler(enabled = !isCompleted) {}

    var currentTime by remember { mutableStateOf(LocalTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1_000L)
        }
    }

    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            showEmergencyConfirm = false
            delay(2_200L)
            onFinishActivity()
        }
    }

    val (clockText, period) = AlarmTimeCalculator.formatTimeParts(
        currentTime.hour,
        currentTime.minute,
        use24Hour
    )
    val secondsText = String.format(Locale.US, ":%02d", currentTime.second)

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
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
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
                                text = uiState.label.uppercase(),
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

                        val badgeColor = when {
                            uiState.smartDuckingEnabled && uiState.isDucked -> MissionColors.ElectricLime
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
                                imageVector = if (uiState.isDucked) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = badgeColor.copy(alpha = pulseAlpha),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isDucked) "Quiet 25%" else "Vol ${uiState.volumePercent}%",
                                style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                    }

                    // Mission Progress Card
                    val chain = uiState.missionChain
                    val stepFraction = if (chain.currentStepTotal > 0) {
                        (chain.currentStepDone.toFloat() / chain.currentStepTotal.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MissionColors.SurfaceElevated)
                            .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mission ${chain.currentMissionIndex + 1} of ${chain.totalMissions}",
                                style = MissionTypography.HardwareBadge.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MissionColors.TextPrimary
                            )
                            Text(
                                text = "${chain.currentStepDone} of ${chain.currentStepTotal} solved",
                                style = MissionTypography.HardwareBadge,
                                color = MissionColors.TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MissionColors.CanvasObsidian)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(stepFraction)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MissionColors.ElectricLime)
                            )
                        }
                    }

                    val warning = uiState.missionChain.initializationError ?: uiState.sessionWarning
                    if (warning != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MissionColors.AmberWarning.copy(alpha = 0.12f))
                                .border(1.dp, MissionColors.AmberWarning.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MissionColors.AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = warning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MissionColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (uiState.missionChain.initializationError != null) {
                                Text(
                                    text = "RETRY",
                                    style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                    color = MissionColors.TextPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onRetryMission)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Text(
                                    text = "FALLBACK",
                                    style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                    color = MissionColors.ElectricLime,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onSwitchToFallbackMission)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Centered Interactive Mission Canvas
                if (uiState.missionChain.slots.isEmpty()) {
                    TactileCard(
                        isActive = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "INITIALIZING MISSION...",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.ElectricLime
                            )
                            Text(
                                text = "Loading your configured wake-up challenge",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    MissionChainHost(
                        chainState = uiState.missionChain,
                        controller = missionController,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Accessible Emergency Dismissal Mechanism
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MissionColors.SurfaceElevated)
                        .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(14.dp))
                        .clickable { showEmergencyConfirm = true }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "EMERGENCY DISMISS",
                        style = MissionTypography.HardwareBadge.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MissionColors.TextSecondary
                    )
                }
            }
        } else {
            val fallbackGreeting = rememberSaveable(isCompleted) {
                AlarmTimeCalculator.completionGreeting(LocalTime.now())
            }
            val resolvedGreeting = uiState.completionGreeting ?: fallbackGreeting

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

    if (showEmergencyConfirm && !isCompleted) {
        AlertDialog(
            onDismissRequest = { showEmergencyConfirm = false },
            containerColor = MissionColors.SurfaceElevated,
            titleContentColor = MissionColors.TextPrimary,
            textContentColor = MissionColors.TextSecondary,
            title = {
                Text(
                    text = "Emergency Dismiss Alarm?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "This stops the alarm immediately without completing your wake-up mission or counting toward your streak.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmergencyConfirm = false
                        onEmergencyDismiss()
                    }
                ) {
                    Text(
                        text = "STOP ALARM",
                        color = MissionColors.SignalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyConfirm = false }) {
                    Text(
                        text = "CONTINUE MISSION",
                        color = MissionColors.ElectricLime,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}
