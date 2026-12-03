package com.kumaresan.missionalarm.ui.missions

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlin.math.roundToInt

@Composable
fun MathMissionScreen(
    state: MissionSlotState.MathState,
    onKeyPress: (String) -> Unit,
    onSubmit: () -> Boolean,
    modifier: Modifier = Modifier
) {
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TactileCard(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            isActive = true,
            accentGlowColor = if (state.isError) MissionColors.SignalRed else MissionColors.ElectricLime,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Equation ${(state.solvedCount + 1).coerceAtMost(state.problemCount)} of ${state.problemCount} · ${state.difficulty.label}",
                    style = MissionTypography.SectionLabel,
                    color = if (state.isError) MissionColors.SignalRed else MissionColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${state.expression} =",
                    style = MissionTypography.ClockCard.copy(
                        fontSize = 30.sp,
                        lineHeight = 36.sp
                    ),
                    maxLines = 2,
                    color = MissionColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MissionColors.CanvasObsidian)
                        .border(
                            1.5.dp,
                            when {
                                state.isError -> MissionColors.SignalRed
                                state.input.isNotEmpty() -> MissionColors.ElectricLime
                                else -> MissionColors.BorderHairline
                            },
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.input.ifEmpty { "Type your answer" },
                        style = if (state.input.isEmpty()) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MissionTypography.ClockCard.copy(fontSize = 30.sp)
                        },
                        color = if (state.input.isEmpty()) MissionColors.TextSecondary else MissionColors.ElectricLime
                    )
                }
            }
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CLR", "0", "⌫")
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        KeypadButton(
                            label = key,
                            isUtility = key == "CLR" || key == "⌫",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyPress(key)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (state.input.isNotEmpty()) MissionColors.ElectricLime else MissionColors.SurfaceElevatedHigh
                    )
                    .border(
                        1.dp,
                        if (state.input.isNotEmpty()) MissionColors.ElectricLime else MissionColors.BorderHairline,
                        RoundedCornerShape(18.dp)
                    )
                    .clickable(enabled = state.input.isNotEmpty()) {
                        val correct = onSubmit()
                        if (correct) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Submit Answer",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (state.input.isNotEmpty()) MissionColors.CanvasObsidian else MissionColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    isUtility: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isUtility) MissionColors.CanvasObsidian else MissionColors.SurfaceElevated
            )
            .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (isUtility) {
                MissionTypography.HardwareBadge.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)
            } else {
                MissionTypography.TabularMetric.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold)
            },
            color = if (isUtility) MissionColors.TextSecondary else MissionColors.TextPrimary
        )
    }
}
