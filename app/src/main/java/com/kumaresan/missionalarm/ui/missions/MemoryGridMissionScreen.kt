package com.kumaresan.missionalarm.ui.missions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MemoryGridMissionScreen(
    state: MissionSlotState.MemoryGridState,
    onShowPattern: () -> Unit,
    onShowAgain: () -> Unit,
    onTileTap: (Int) -> Boolean?,
    modifier: Modifier = Modifier
) {
    val gridSize = state.gridSize.coerceIn(3, 4)
    val shakeOffset = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.shakeNonce) {
        if (state.shakeNonce > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shakeOffset.snapTo(0f)
            listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(38))
            }
        }
    }

    val isMemorizing = state.phase == MemoryGridPhase.MEMORIZING
    val isReady = state.phase == MemoryGridPhase.READY
    val isInputEnabled = state.phase == MemoryGridPhase.RECALL || state.phase == MemoryGridPhase.ERROR
    val hasError = state.phase == MemoryGridPhase.ERROR || state.feedbackMessage != null

    val countdownFraction = if (isMemorizing && state.memorizeTotalMs > 0L) {
        (state.memorizeRemainingMs.toFloat() / state.memorizeTotalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingSecondsText = String.format(
        Locale.US,
        "%.1fs",
        (state.memorizeRemainingMs.coerceAtLeast(0L) / 1000f)
    )

    TactileCard(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        isActive = true,
        accentGlowColor = if (hasError) MissionColors.SignalRed else MissionColors.ElectricLime,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Round ${(state.currentRound + 1).coerceAtMost(state.totalRounds)} of ${state.totalRounds} · ${gridSize}×${gridSize} Grid",
                style = MissionTypography.SectionLabel,
                color = when {
                    hasError -> MissionColors.SignalRed
                    isMemorizing -> MissionColors.ElectricLime
                    else -> MissionColors.TextSecondary
                }
            )
            Spacer(modifier = Modifier.height(6.dp))

            val statusHeadline = when {
                isReady -> "Ready to memorize?"
                isMemorizing -> "Watch the pattern (${state.pattern.size} tiles) · $remainingSecondsText"
                state.feedbackMessage != null -> state.feedbackMessage
                else -> "Tap tiles in order (${state.selectedTiles.size}/${state.pattern.size})"
            }
            Text(
                text = statusHeadline,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = when {
                    hasError -> MissionColors.SignalRed
                    isReady -> MissionColors.TextPrimary
                    isMemorizing -> MissionColors.ElectricLime
                    else -> MissionColors.ElectricLime
                },
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Visible memorization countdown progress indicator
            if (isMemorizing) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MissionColors.CanvasObsidian)
                        .border(1.dp, MissionColors.BorderHairline, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(countdownFraction)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MissionColors.ElectricLime)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Memory Tile Grid
            val gridGap = if (gridSize >= 4) 8.dp else 10.dp
            Column(
                verticalArrangement = Arrangement.spacedBy(gridGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (gridSize >= 4) 300.dp else 320.dp)
            ) {
                for (row in 0 until gridSize) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gridGap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (col in 0 until gridSize) {
                            val idx = row * gridSize + col
                            val isLit = !isReady && state.highlightedTile == idx
                            val isWrong = state.errorTile == idx
                            val isSelected = isInputEnabled && idx in state.selectedTiles
                            val tileColor by animateColorAsState(
                                targetValue = when {
                                    isWrong -> MissionColors.SignalRed
                                    isLit -> MissionColors.ElectricLime
                                    isSelected -> MissionColors.ElectricLimeGlow
                                    else -> MissionColors.CanvasObsidian
                                },
                                animationSpec = tween(durationMillis = 120),
                                label = "tileColor"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .then(
                                        if (isLit) {
                                            Modifier.shadow(
                                                elevation = 14.dp,
                                                shape = RoundedCornerShape(16.dp),
                                                ambientColor = MissionColors.ElectricLime,
                                                spotColor = MissionColors.ElectricLime
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tileColor)
                                    .border(
                                        1.5.dp,
                                        when {
                                            isWrong -> MissionColors.SignalRed
                                            isLit -> MissionColors.ElectricLime
                                            isSelected -> MissionColors.ElectricLime.copy(alpha = 0.65f)
                                            else -> MissionColors.BorderActive
                                        },
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(enabled = isInputEnabled) {
                                        val hit = onTileTap(idx)
                                        if (hit == true) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected && !isLit && !isWrong) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MissionColors.ElectricLime)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (isReady) {
                // Prominent electric-lime Show Pattern button on initial ready state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = MissionColors.ElectricLime,
                            spotColor = MissionColors.ElectricLime
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(MissionColors.ElectricLime)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShowPattern()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MissionColors.CanvasObsidian,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Show Pattern",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = MissionColors.CanvasObsidian
                        )
                    }
                }
            } else {
                // Secondary "Show Again" button below the grid (disabled during active pattern playback)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .alpha(if (isMemorizing) 0.45f else 1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MissionColors.CanvasObsidian)
                        .border(
                            1.dp,
                            if (isMemorizing) MissionColors.BorderHairline else MissionColors.ElectricLime.copy(alpha = 0.55f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = !isMemorizing) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShowAgain()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (isMemorizing) MissionColors.TextMuted else MissionColors.ElectricLime,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMemorizing) "Displaying Pattern..." else "Show Again",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            ),
                            color = if (isMemorizing) MissionColors.TextMuted else MissionColors.ElectricLime
                        )
                    }
                }
            }
        }
    }
}
