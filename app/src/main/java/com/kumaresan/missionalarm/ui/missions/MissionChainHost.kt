package com.kumaresan.missionalarm.ui.missions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.alarm.AlarmDutyLog
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

/**
 * Renders the active mission slot from [MissionChainController] for both
 * live ringing alarms and the editor sandbox preview.
 */
@Composable
fun MissionChainHost(
    chainState: MissionChainUiState,
    controller: MissionChainController,
    modifier: Modifier = Modifier
) {
    val activeSlot = chainState.slots.getOrNull(chainState.currentMissionIndex)
    LaunchedEffect(chainState.sessionId, chainState.currentMissionIndex, activeSlot?.javaClass?.simpleName) {
        AlarmDutyLog.i(
            "MissionChainHost rendering: sessionId=${chainState.sessionId}, missionIndex=${chainState.currentMissionIndex}/${chainState.totalMissions}, slot=${activeSlot?.javaClass?.simpleName ?: "null"}"
        )
    }

    AnimatedContent(
        targetState = chainState.currentMissionIndex,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
        label = "missionChainTransition"
    ) { idx ->
        when (val slot = chainState.slots.getOrNull(idx)) {
            is MissionSlotState.MathState -> MathMissionScreen(
                state = slot,
                onKeyPress = controller::onMathKeyPress,
                onSubmit = controller::onMathSubmit
            )
            is MissionSlotState.MemoryGridState -> MemoryGridMissionScreen(
                state = slot,
                onShowPattern = controller::onMemoryGridShowPattern,
                onShowAgain = controller::onMemoryGridShowAgain,
                onTileTap = controller::onMemoryGridTileTap
            )
            is MissionSlotState.TypingState -> TypingMissionScreen(
                state = slot,
                onInputChanged = controller::onTypingInputChanged,
                onDonePressed = controller::onTypingDonePressed
            )
            is MissionSlotState.StroopState -> StroopMissionScreen(
                state = slot,
                onOptionSelected = controller::onStroopOptionSelected
            )
            null -> MissionRecoveryCard(
                message = chainState.initializationError ?: "Mission state unavailable.",
                onRetry = controller::retryCurrentConfiguration,
                onFallback = controller::recoverWithFallbackMission
            )
        }
    }
}

@Composable
private fun MissionRecoveryCard(
    message: String,
    onRetry: () -> Unit,
    onFallback: () -> Unit
) {
    TactileCard(
        isActive = true,
        accentGlowColor = MissionColors.SignalRed,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "MISSION INITIALIZATION ERROR",
                style = MissionTypography.SectionLabel,
                color = MissionColors.SignalRed
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MissionColors.SurfaceElevatedHigh)
                        .border(1.dp, MissionColors.BorderActive, RoundedCornerShape(14.dp))
                        .clickable(onClick = onRetry)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RETRY",
                        style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                        color = MissionColors.TextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MissionColors.ElectricLime)
                        .clickable(onClick = onFallback)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "FALLBACK MATH",
                        style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                        color = MissionColors.CanvasObsidian
                    )
                }
            }
        }
    }
}
