package com.kumaresan.missionalarm.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.ui.theme.MissionColors

@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    showGlow: Boolean = false,
    accentGlowColor: Color = MissionColors.ElectricLime,
    shape: Shape = RoundedCornerShape(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val borderColor = if (isActive) {
        if (accentGlowColor == MissionColors.ElectricLime) {
            MissionColors.BorderActive
        } else {
            accentGlowColor.copy(alpha = 0.45f)
        }
    } else {
        MissionColors.BorderHairline
    }

    val glowModifier = if (isActive && showGlow) {
        Modifier.drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentGlowColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.maxDimension * 0.85f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.maxDimension * 0.85f
            )
        }
    } else {
        Modifier
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = MissionColors.SurfaceElevated,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(
                modifier = Modifier
                    .background(MissionColors.SurfaceElevated)
                    .then(glowModifier),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MissionColors.SurfaceElevated,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(
                modifier = Modifier
                    .background(MissionColors.SurfaceElevated)
                    .then(glowModifier),
                content = content
            )
        }
    }
}
