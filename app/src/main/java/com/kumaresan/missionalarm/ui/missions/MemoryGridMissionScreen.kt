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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class GridPhase {
    SHOWING_SEQUENCE,
    AWAITING_INPUT,
    ERROR_REPLAY
}

private fun generateTileSequence(totalTiles: Int, length: Int): List<Int> {
    val result = mutableListOf<Int>()
    while (result.size < length) {
        val next = Random.nextInt(totalTiles)
        if (result.lastOrNull() != next) {
            result.add(next)
        }
    }
    return result
}

@Composable
fun MemoryGridMissionScreen(
    config: MissionConfig.MemoryGridMission,
    onInteraction: () -> Unit,
    onProgressChanged: (completedRounds: Int, totalRounds: Int) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridSize = config.gridSize.coerceIn(3, 4)
    val totalTiles = gridSize * gridSize
    val totalRounds = config.roundCount.coerceIn(2, 3)

    var currentRound by remember(config) { mutableIntStateOf(0) }
    var sequence by remember(config) {
        mutableStateOf(generateTileSequence(totalTiles, length = 4))
    }
    var phase by remember(config) { mutableStateOf(GridPhase.SHOWING_SEQUENCE) }
    var highlightedTile by remember { mutableStateOf<Int?>(null) }
    var errorTile by remember { mutableStateOf<Int?>(null) }
    var userStepIndex by remember { mutableIntStateOf(0) }
    var replayTrigger by remember { mutableIntStateOf(0) }

    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(currentRound, totalRounds) {
        onProgressChanged(currentRound, totalRounds)
    }

    // Play sequence animation when entering SHOWING_SEQUENCE
    LaunchedEffect(currentRound, replayTrigger) {
        phase = GridPhase.SHOWING_SEQUENCE
        userStepIndex = 0
        errorTile = null
        highlightedTile = null
        delay(450L)
        for (tile in sequence) {
            highlightedTile = tile
            delay(430L)
            highlightedTile = null
            delay(180L)
        }
        phase = GridPhase.AWAITING_INPUT
    }

    fun handleTileTap(tileIndex: Int) {
        if (phase != GridPhase.AWAITING_INPUT) return
        onInteraction()
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        val expected = sequence.getOrNull(userStepIndex)
        if (tileIndex == expected) {
            scope.launch {
                highlightedTile = tileIndex
                delay(180L)
                if (highlightedTile == tileIndex) highlightedTile = null
            }
            val nextStep = userStepIndex + 1
            if (nextStep >= sequence.size) {
                val nextRound = currentRound + 1
                if (nextRound >= totalRounds) {
                    onProgressChanged(totalRounds, totalRounds)
                    onCompleted()
                } else {
                    currentRound = nextRound
                    sequence = generateTileSequence(totalTiles, length = 4 + nextRound)
                }
            } else {
                userStepIndex = nextStep
            }
        } else {
            // Wrong tile -> Signal Red shake and replay current round
            phase = GridPhase.ERROR_REPLAY
            errorTile = tileIndex
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                shakeOffset.snapTo(0f)
                listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, tween(38))
                }
                delay(380L)
                errorTile = null
                replayTrigger++
            }
        }
    }

    TactileCard(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        isActive = true,
        accentGlowColor = if (phase == GridPhase.ERROR_REPLAY) MissionColors.SignalRed else MissionColors.ElectricLime,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ROUND ${currentRound + 1} OF $totalRounds • ${gridSize}×${gridSize} MATRIX",
                style = MissionTypography.SectionLabel,
                color = when (phase) {
                    GridPhase.ERROR_REPLAY -> MissionColors.SignalRed
                    GridPhase.SHOWING_SEQUENCE -> MissionColors.ElectricLime
                    GridPhase.AWAITING_INPUT -> MissionColors.TextSecondary
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (phase) {
                    GridPhase.SHOWING_SEQUENCE -> "OBSERVE SEQUENCE (${sequence.size} TILES)"
                    GridPhase.AWAITING_INPUT -> "TAP IN ORDER (${userStepIndex}/${sequence.size})"
                    GridPhase.ERROR_REPLAY -> "WRONG TILE — REPLAYING ROUND"
                },
                style = MissionTypography.HardwareBadge,
                color = when (phase) {
                    GridPhase.ERROR_REPLAY -> MissionColors.SignalRed
                    GridPhase.SHOWING_SEQUENCE -> MissionColors.TextPrimary
                    GridPhase.AWAITING_INPUT -> MissionColors.ElectricLime
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (row in 0 until gridSize) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (col in 0 until gridSize) {
                            val idx = row * gridSize + col
                            val isLit = highlightedTile == idx
                            val isWrong = errorTile == idx
                            val tileColor by animateColorAsState(
                                targetValue = when {
                                    isWrong -> MissionColors.SignalRed
                                    isLit -> MissionColors.ElectricLime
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
                                            else -> MissionColors.BorderActive
                                        },
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(enabled = phase == GridPhase.AWAITING_INPUT) {
                                        handleTileTap(idx)
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
