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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlin.math.roundToInt

private fun StroopColorOption.toColor(): Color = when (this) {
    StroopColorOption.RED -> MissionColors.StroopRed
    StroopColorOption.BLUE -> MissionColors.StroopBlue
    StroopColorOption.GREEN -> MissionColors.StroopGreen
    StroopColorOption.YELLOW -> MissionColors.StroopYellow
}

@Composable
fun StroopMissionScreen(
    state: MissionSlotState.StroopState,
    onOptionSelected: (StroopColorOption) -> Boolean,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.shakeNonce) {
        if (state.shakeNonce > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shakeOffset.snapTo(0f)
            listOf(-18f, 18f, -12f, 12f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(38))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TactileCard(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            isActive = true,
            accentGlowColor = if (state.wrongFeedback) MissionColors.SignalRed else MissionColors.ElectricLime,
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Tap the ink color, not the word",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (state.wrongFeedback) MissionColors.SignalRed else MissionColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (state.wrongFeedback) {
                        "-1 penalty · ${state.score} of ${state.targetRounds} solved"
                    } else {
                        "${state.score} of ${state.targetRounds} solved"
                    },
                    style = MissionTypography.HardwareBadge,
                    color = if (state.wrongFeedback) MissionColors.SignalRed else MissionColors.ElectricLime
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = state.writtenWord.label,
                    style = MissionTypography.ClockHero.copy(
                        fontSize = 46.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = state.inkColor.toColor()
                )
            }
        }

        val rows = StroopColorOption.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { option ->
                        val optionColor = option.toColor()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MissionColors.SurfaceElevated)
                                .border(1.5.dp, optionColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                .clickable {
                                    val hit = onOptionSelected(option)
                                    if (hit) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(optionColor)
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = MissionColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = "Trouble distinguishing colors? Use Emergency Dismiss below.",
            style = MaterialTheme.typography.bodySmall,
            color = MissionColors.TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
