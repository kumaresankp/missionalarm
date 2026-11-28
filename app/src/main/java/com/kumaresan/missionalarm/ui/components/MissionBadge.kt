package com.kumaresan.missionalarm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

fun missionIconFor(config: MissionConfig): ImageVector = when (config) {
    is MissionConfig.MathMission -> Icons.Rounded.Calculate
    is MissionConfig.MemoryGridMission -> Icons.Rounded.GridView
    is MissionConfig.TypingMission -> Icons.Rounded.Keyboard
    is MissionConfig.StroopMission -> Icons.Rounded.Palette
}

@Composable
fun MissionBadge(
    mission: MissionConfig,
    isAlarmEnabled: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tint = if (isAlarmEnabled) MissionColors.ElectricLime else MissionColors.TextMuted
    val bg = if (isAlarmEnabled) MissionColors.SurfaceElevatedHigh else MissionColors.CanvasObsidian
    val border = if (isAlarmEnabled) MissionColors.BorderActive else MissionColors.BorderHairline

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = missionIconFor(mission),
            contentDescription = MissionEngine.titleOf(mission),
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (compact) {
                MissionEngine.shortNameOf(mission)
            } else {
                "${MissionEngine.shortNameOf(mission)} • ${MissionEngine.summaryOf(mission)}"
            },
            style = MissionTypography.HardwareBadge,
            color = if (isAlarmEnabled) MissionColors.TextPrimary else MissionColors.TextMuted
        )
    }
}
