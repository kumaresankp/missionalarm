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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.kumaresan.missionalarm.domain.mission.MathDifficulty
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private data class MathProblem(
    val expression: String,
    val answer: Int
)

private fun generateMathProblem(difficulty: MathDifficulty): MathProblem {
    return when (difficulty) {
        MathDifficulty.EASY -> {
            val isAdd = Random.nextBoolean()
            if (isAdd) {
                val a = Random.nextInt(14, 79)
                val b = Random.nextInt(12, 68)
                MathProblem("$a + $b", a + b)
            } else {
                val a = Random.nextInt(42, 99)
                val b = Random.nextInt(11, a - 9)
                MathProblem("$a - $b", a - b)
            }
        }
        MathDifficulty.MEDIUM -> {
            val a = Random.nextInt(6, 18)
            val b = Random.nextInt(3, 9)
            val c = Random.nextInt(11, 39)
            if (Random.nextBoolean()) {
                MathProblem("($a × $b) + $c", (a * b) + c)
            } else {
                val prod = a * b
                val sub = Random.nextInt(5, (prod - 4).coerceAtLeast(6))
                MathProblem("($a × $b) - $sub", prod - sub)
            }
        }
        MathDifficulty.HARD -> {
            val a = Random.nextInt(13, 29)
            val b = Random.nextInt(4, 9)
            val prod = a * b
            val c = Random.nextInt(15, (prod / 2).coerceAtLeast(16))
            val d = Random.nextInt(11, 45)
            if (Random.nextBoolean()) {
                MathProblem("($a × $b) - $c", prod - c)
            } else {
                MathProblem("($a × $b) - $c + $d", prod - c + d)
            }
        }
    }
}

@Composable
fun MathMissionScreen(
    config: MissionConfig.MathMission,
    onInteraction: () -> Unit,
    onProgressChanged: (solved: Int, total: Int) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = config.problemCount.coerceIn(3, 5)
    var solvedCount by remember(config) { mutableIntStateOf(0) }
    var problem by remember(config) { mutableStateOf(generateMathProblem(config.difficulty)) }
    var input by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(solvedCount, total) {
        onProgressChanged(solvedCount, total)
    }

    fun triggerError() {
        isError = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            shakeOffset.snapTo(0f)
            listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(38))
            }
            isError = false
        }
        input = ""
    }

    fun submitAnswer() {
        onInteraction()
        val parsed = input.toIntOrNull()
        if (parsed == null) {
            triggerError()
            return
        }
        if (parsed == problem.answer) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val nextSolved = solvedCount + 1
            if (nextSolved >= total) {
                solvedCount = total
                onProgressChanged(total, total)
                onCompleted()
            } else {
                solvedCount = nextSolved
                input = ""
                isError = false
                problem = generateMathProblem(config.difficulty)
            }
        } else {
            triggerError()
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
            accentGlowColor = if (isError) MissionColors.SignalRed else MissionColors.ElectricLime,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "EQUATION ${solvedCount + 1} OF $total • ${config.difficulty.label.uppercase()}",
                    style = MissionTypography.SectionLabel,
                    color = if (isError) MissionColors.SignalRed else MissionColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "${problem.expression} =",
                    style = MissionTypography.ClockCard.copy(fontSize = 32.sp),
                    color = MissionColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MissionColors.CanvasObsidian)
                        .border(
                            1.5.dp,
                            when {
                                isError -> MissionColors.SignalRed
                                input.isNotEmpty() -> MissionColors.ElectricLime
                                else -> MissionColors.BorderHairline
                            },
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = input.ifEmpty { "ENTER RESULT" },
                        style = if (input.isEmpty()) {
                            MissionTypography.SectionLabel
                        } else {
                            MissionTypography.ClockCard.copy(fontSize = 32.sp)
                        },
                        color = if (input.isEmpty()) MissionColors.TextMuted else MissionColors.ElectricLime
                    )
                }
            }
        }

        // Custom large-button tactile numeric keypad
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
                                onInteraction()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isError = false
                                when (key) {
                                    "CLR" -> input = ""
                                    "⌫" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                    else -> if (input.length < 5) input += key
                                }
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
                        if (input.isNotEmpty()) MissionColors.ElectricLime else MissionColors.SurfaceElevatedHigh
                    )
                    .border(
                        1.dp,
                        if (input.isNotEmpty()) MissionColors.ElectricLime else MissionColors.BorderHairline,
                        RoundedCornerShape(18.dp)
                    )
                    .clickable(enabled = input.isNotEmpty()) { submitAnswer() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SUBMIT ANSWER",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = if (input.isNotEmpty()) MissionColors.CanvasObsidian else MissionColors.TextMuted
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
