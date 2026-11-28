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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class StroopColor(val label: String, val color: Color) {
    RED("RED", MissionColors.StroopRed),
    BLUE("BLUE", MissionColors.StroopBlue),
    GREEN("GREEN", MissionColors.StroopGreen),
    YELLOW("YELLOW", MissionColors.StroopYellow)
}

private data class StroopPrompt(
    val writtenWord: StroopColor,
    val inkColor: StroopColor
)

private fun nextStroopPrompt(): StroopPrompt {
    val all = StroopColor.entries
    val word = all[Random.nextInt(all.size)]
    val conflictingInks = all.filter { it != word }
    val ink = conflictingInks[Random.nextInt(conflictingInks.size)]
    return StroopPrompt(writtenWord = word, inkColor = ink)
}

@Composable
fun StroopMissionScreen(
    config: MissionConfig.StroopMission,
    onInteraction: () -> Unit,
    onProgressChanged: (score: Int, total: Int) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetRounds = config.roundCount.coerceIn(5, 8)
    var score by remember(config) { mutableIntStateOf(0) }
    var prompt by remember(config) { mutableStateOf(nextStroopPrompt()) }
    var wrongFeedback by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(score, targetRounds) {
        onProgressChanged(score, targetRounds)
    }

    fun onAnswer(selected: StroopColor) {
        onInteraction()
        if (selected == prompt.inkColor) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            wrongFeedback = false
            val nextScore = score + 1
            if (nextScore >= targetRounds) {
                score = targetRounds
                onProgressChanged(targetRounds, targetRounds)
                onCompleted()
            } else {
                score = nextScore
                prompt = nextStroopPrompt()
            }
        } else {
            wrongFeedback = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            score = (score - 1).coerceAtLeast(0)
            prompt = nextStroopPrompt()
            scope.launch {
                shakeOffset.snapTo(0f)
                listOf(-18f, 18f, -12f, 12f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, tween(38))
                }
                wrongFeedback = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TactileCard(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            isActive = true,
            accentGlowColor = if (wrongFeedback) MissionColors.SignalRed else MissionColors.ElectricLime,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TAP THE INK COLOR (IGNORE THE WORD)",
                    style = MissionTypography.SectionLabel,
                    color = if (wrongFeedback) MissionColors.SignalRed else MissionColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (wrongFeedback) "-1 PENALTY • $score / $targetRounds" else "PROGRESS: $score / $targetRounds",
                    style = MissionTypography.HardwareBadge,
                    color = if (wrongFeedback) MissionColors.SignalRed else MissionColors.ElectricLime
                )
                Spacer(modifier = Modifier.height(26.dp))
                Text(
                    text = prompt.writtenWord.label,
                    style = MissionTypography.ClockHero.copy(
                        fontSize = 48.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = prompt.inkColor.color
                )
            }
        }

        val rows = StroopColor.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { option ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MissionColors.SurfaceElevated)
                                .border(1.5.dp, option.color.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                .clickable { onAnswer(option) }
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
                                        .background(option.color)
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
    }
}
