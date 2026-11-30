package com.kumaresan.missionalarm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.ui.theme.MissionColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable geometric AlarmDuty brand mark using normalized 108x108 coordinates
 * matching the launcher icon, splash screen, and home dashboard header.
 */
@Composable
fun AlarmDutyLogo(
    modifier: Modifier = Modifier,
    outlineAlpha: Float = 1f,
    ringProgress: Float = 1f,
    ringPulseAlpha: Float = 1f,
    bellShakeDegrees: Float = 0f,
    handsAlpha: Float = 1f,
    handRotationProgress: Float = 1f
) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 108f
        val strokeBoost = if (size.minDimension < 48.dp.toPx()) 1.15f else 1f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val center = Offset(cx, cy)

        fun pt(vx: Float, vy: Float): Offset =
            Offset(cx + (vx - 54f) * u, cy + (vy - 54f) * u)

        // Two solid white rounded D-cap alarm bells at -45 deg and +45 deg
        if (outlineAlpha > 0f) {
            val bellColor = MissionColors.TextPrimary.copy(alpha = outlineAlpha)
            val bellPath = Path().apply {
                val baseY = pt(54f, 28.6f).y
                val leftInner = pt(47.2f, 28.6f)
                val rightInner = pt(60.8f, 28.6f)
                val rightCornerCtrl = pt(62.2f, 28.6f)
                val rightDomeStart = pt(62.2f, 27.2f)
                val leftDomeEnd = pt(45.8f, 27.2f)
                val leftCornerCtrl = pt(45.8f, 28.6f)

                moveTo(leftInner.x, baseY)
                lineTo(rightInner.x, baseY)
                quadraticTo(rightCornerCtrl.x, rightCornerCtrl.y, rightDomeStart.x, rightDomeStart.y)
                arcTo(
                    rect = Rect(
                        left = leftDomeEnd.x,
                        top = rightDomeStart.y - 5.6f * u,
                        right = rightDomeStart.x,
                        bottom = rightDomeStart.y + 5.6f * u
                    ),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                quadraticTo(leftCornerCtrl.x, leftCornerCtrl.y, leftInner.x, baseY)
                close()
            }

            rotate(degrees = -45f + bellShakeDegrees, pivot = center) {
                drawPath(path = bellPath, color = bellColor)
            }
            rotate(degrees = 45f - bellShakeDegrees, pivot = center) {
                drawPath(path = bellPath, color = bellColor)
            }
        }

        // Segmented electric-lime outer ring (4 rounded arcs: 60, 80, 60, 80 deg)
        val clampedRing = ringProgress.coerceIn(0f, 1f)
        if (clampedRing > 0f) {
            val ringRadius = 22.2f * u
            val ringTopLeft = Offset(cx - ringRadius, cy - ringRadius)
            val ringArcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val ringStroke = Stroke(width = 4.4f * u * strokeBoost, cap = StrokeCap.Round)
            val ringColor = MissionColors.ElectricLime.copy(alpha = ringPulseAlpha.coerceIn(0f, 1f))

            val segments = listOf(
                -120f to 60f,
                -40f to 80f,
                60f to 60f,
                140f to 80f
            )
            val totalProgress = clampedRing * segments.size

            segments.forEachIndexed { index, (startAngle, sweep) ->
                val segFraction = (totalProgress - index).coerceIn(0f, 1f)
                val localSweep = sweep * segFraction
                if (localSweep > 0.5f) {
                    drawArc(
                        color = ringColor,
                        startAngle = startAngle,
                        sweepAngle = localSweep,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringArcSize,
                        style = ringStroke
                    )
                }
            }
        }

        // Bold white minimalist circular alarm clock outline
        if (outlineAlpha > 0f) {
            drawCircle(
                color = MissionColors.TextPrimary.copy(alpha = outlineAlpha),
                radius = 15.6f * u,
                center = center,
                style = Stroke(width = 3.8f * u * strokeBoost)
            )
        }

        // White clock hands (10:00 resting pose) + electric-lime center hub dot
        val clampedHandsAlpha = handsAlpha.coerceIn(0f, 1f)
        if (clampedHandsAlpha > 0f) {
            val rot = handRotationProgress.coerceIn(0f, 1f)
            val hourAngleDeg = -90f - 60f * rot // sweeps from 12 o'clock (-90) to 10 o'clock (-150)
            val minuteAngleDeg = -90f - 360f * (1f - rot) // crisp clockwise sweep to 12 o'clock (-90)

            val hourAngleRad = (hourAngleDeg * PI / 180.0).toFloat()
            val minuteAngleRad = (minuteAngleDeg * PI / 180.0).toFloat()

            val hourTip = Offset(
                cx + cos(hourAngleRad) * (7.8f * u),
                cy + sin(hourAngleRad) * (7.8f * u)
            )
            val minuteTip = Offset(
                cx + cos(minuteAngleRad) * (10.2f * u),
                cy + sin(minuteAngleRad) * (10.2f * u)
            )

            val handsPath = Path().apply {
                moveTo(hourTip.x, hourTip.y)
                lineTo(center.x, center.y)
                lineTo(minuteTip.x, minuteTip.y)
            }
            drawPath(
                path = handsPath,
                color = MissionColors.TextPrimary.copy(alpha = clampedHandsAlpha),
                style = Stroke(
                    width = 3.3f * u * strokeBoost,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            drawCircle(
                color = MissionColors.ElectricLime.copy(alpha = clampedHandsAlpha),
                radius = 2.6f * u * strokeBoost,
                center = center
            )
        }
    }
}
