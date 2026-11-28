package com.kumaresan.missionalarm.ui.missions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kumaresan.missionalarm.domain.mission.MissionConfig

/**
 * Orchestrates 1 or 2 chained missions sequentially, forwarding live progress
 * and interaction heartbeats for Smart Audio Ducking.
 */
@Composable
fun MissionChainHost(
    missions: List<MissionConfig>,
    onInteraction: () -> Unit,
    onProgressChanged: (missionIndex: Int, totalMissions: Int, stepDone: Int, stepTotal: Int) -> Unit,
    onAllMissionsCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chain = remember(missions) { missions.ifEmpty { listOf(MissionConfig.MathMission()) } }
    var currentIndex by remember(chain) { mutableIntStateOf(0) }

    val advanceMission = {
        if (currentIndex + 1 >= chain.size) {
            onAllMissionsCompleted()
        } else {
            currentIndex += 1
        }
    }

    AnimatedContent(
        targetState = currentIndex,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
        label = "missionChainTransition"
    ) { idx ->
        val config = chain[idx]
        when (config) {
            is MissionConfig.MathMission -> MathMissionScreen(
                config = config,
                onInteraction = onInteraction,
                onProgressChanged = { done, total ->
                    onProgressChanged(idx, chain.size, done, total)
                },
                onCompleted = advanceMission
            )
            is MissionConfig.MemoryGridMission -> MemoryGridMissionScreen(
                config = config,
                onInteraction = onInteraction,
                onProgressChanged = { done, total ->
                    onProgressChanged(idx, chain.size, done, total)
                },
                onCompleted = advanceMission
            )
            is MissionConfig.TypingMission -> TypingMissionScreen(
                config = config,
                onInteraction = onInteraction,
                onProgressChanged = { done, total ->
                    onProgressChanged(idx, chain.size, done, total)
                },
                onCompleted = advanceMission
            )
            is MissionConfig.StroopMission -> StroopMissionScreen(
                config = config,
                onInteraction = onInteraction,
                onProgressChanged = { done, total ->
                    onProgressChanged(idx, chain.size, done, total)
                },
                onCompleted = advanceMission
            )
        }
    }
}
