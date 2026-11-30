package com.kumaresan.missionalarm.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.ui.components.AlarmDutyLogo
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Central timing controls (in milliseconds) for both the initial system splash handoff
 * and the Compose splash animation sequence.
 */
object AlarmDutySplashTiming {
    /** Extra minimum hold time for the initial system splash image before handing off (0L = immediate). */
    const val SYSTEM_ICON_HOLD_MS: Long = 0L

    /** Fade-out duration for the initial system splash icon when handing off to Compose. */
    const val SYSTEM_EXIT_FADE_MS: Long = 90L

    /** Safety fallback wait if an OEM launcher delays onSplashScreenExit. */
    const val SYSTEM_EXIT_FALLBACK_MS: Long = 120L

    const val LOGO_FADE_IN_MS: Int = 180
    const val LOGO_SCALE_IN_MS: Int = 240
    const val RING_START_DELAY_MS: Int = 80
    const val RING_DRAW_MS: Int = 420
    const val HANDS_START_DELAY_MS: Int = 120
    const val HANDS_ROTATE_MS: Int = 360
    const val BELL_PULSE_DELAY_MS: Int = 480
    const val BELL_SHAKE_STEP_MS: Int = 45
    const val WORDMARK_DELAY_MS: Int = 680
    const val WORDMARK_REVEAL_MS: Int = 220
    const val TAGLINE_DELAY_MS: Int = 840
    const val TAGLINE_FADE_MS: Int = 200
    const val END_SETTLE_MS: Int = 220
}

/**
 * Normalizes the system animator scale for the splash sequence so disabled animations
 * skip cleanly and total splash duration stays brief.
 */
internal fun resolveSplashDurationScale(animatorDurationScale: Float): Float {
    if (animatorDurationScale <= 0f) return 0f
    return animatorDurationScale.coerceIn(0.35f, 1.0f)
}

internal fun shouldPlayColdSplash(
    isFreshLaunch: Boolean,
    hasShownColdStartSplash: Boolean,
    isAlarmCurrentlyRinging: Boolean,
    animatorDurationScale: Float
): Boolean {
    return isFreshLaunch &&
        !hasShownColdStartSplash &&
        !isAlarmCurrentlyRinging &&
        resolveSplashDurationScale(animatorDurationScale) > 0f
}

@Composable
fun AlarmDutySplashScreen(
    systemSplashExited: Boolean,
    animatorDurationScale: Float,
    onSplashComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val durationScale = resolveSplashDurationScale(animatorDurationScale)
    fun scaledMs(baseMs: Int): Int = (baseMs * durationScale).roundToInt().coerceAtLeast(1)

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.88f) }
    val ringProgress = remember { Animatable(0f) }
    val ringPulseAlpha = remember { Animatable(1f) }
    val handRotation = remember { Animatable(0f) }
    val bellShake = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkTranslateY = remember { Animatable(10f) }
    val taglineAlpha = remember { Animatable(0f) }

    LaunchedEffect(durationScale) {
        if (durationScale <= 0f) {
            onSplashComplete()
        }
    }

    LaunchedEffect(systemSplashExited, durationScale) {
        if (durationScale <= 0f) return@LaunchedEffect

        if (!systemSplashExited) {
            delay(AlarmDutySplashTiming.SYSTEM_EXIT_FALLBACK_MS)
        }

        coroutineScope {
            // 1. Logo fades and scales in smoothly
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(scaledMs(AlarmDutySplashTiming.LOGO_FADE_IN_MS), easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(scaledMs(AlarmDutySplashTiming.LOGO_SCALE_IN_MS), easing = FastOutSlowInEasing)
                )
            }

            // 2. Segmented lime ring animates clockwise + hands sweep into 10:00
            launch {
                delay(scaledMs(AlarmDutySplashTiming.RING_START_DELAY_MS).toLong())
                ringProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(scaledMs(AlarmDutySplashTiming.RING_DRAW_MS), easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(scaledMs(AlarmDutySplashTiming.HANDS_START_DELAY_MS).toLong())
                handRotation.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(scaledMs(AlarmDutySplashTiming.HANDS_ROTATE_MS), easing = FastOutSlowInEasing)
                )
            }

            // 3. Subtle alarm-bell motion & ring pulse
            launch {
                delay(scaledMs(AlarmDutySplashTiming.BELL_PULSE_DELAY_MS).toLong())
                val step = scaledMs(AlarmDutySplashTiming.BELL_SHAKE_STEP_MS)
                for (angle in listOf(-5.5f, 5.5f, -3.0f, 0f)) {
                    bellShake.animateTo(angle, tween(step, easing = FastOutSlowInEasing))
                }
            }
            launch {
                delay(scaledMs(AlarmDutySplashTiming.BELL_PULSE_DELAY_MS).toLong())
                ringPulseAlpha.animateTo(0.68f, tween(scaledMs(120)))
                ringPulseAlpha.animateTo(1f, tween(scaledMs(160)))
            }

            // 4. ALARMDUTY wordmark appears
            launch {
                delay(scaledMs(AlarmDutySplashTiming.WORDMARK_DELAY_MS).toLong())
                launch {
                    wordmarkAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(scaledMs(AlarmDutySplashTiming.WORDMARK_REVEAL_MS), easing = FastOutSlowInEasing)
                    )
                }
                wordmarkTranslateY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(scaledMs(AlarmDutySplashTiming.WORDMARK_REVEAL_MS), easing = FastOutSlowInEasing)
                )
            }

            // 5. Tagline fades in briefly
            launch {
                delay(scaledMs(AlarmDutySplashTiming.TAGLINE_DELAY_MS).toLong())
                taglineAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(scaledMs(AlarmDutySplashTiming.TAGLINE_FADE_MS), easing = LinearOutSlowInEasing)
                )
            }
        }

        // 6. Brief settle beat before smooth crossfade into HomeScreen
        delay(scaledMs(AlarmDutySplashTiming.END_SETTLE_MS).toLong())
        onSplashComplete()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MissionColors.CanvasObsidian)
    ) {
        val compactLayout = maxHeight < 520.dp || maxWidth < 340.dp
        val logoSize = if (compactLayout) 114.dp else 138.dp
        val wordmarkFontSize = if (compactLayout) 26.sp else 32.sp
        val taglineFontSize = if (compactLayout) 10.sp else 11.sp

        // Subtle dotted matrix background & minimal tactical corner accents
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val spacing = 22.dp.toPx()
            val dotRadius = 0.9.dp.toPx()
            val dotColor = MissionColors.BorderHairline.copy(alpha = 0.55f)
            var x = spacing * 0.75f
            while (x < size.width) {
                var y = spacing * 0.75f
                while (y < size.height) {
                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                    y += spacing
                }
                x += spacing
            }

            val pad = 18.dp.toPx()
            val bracketLen = 12.dp.toPx()
            val bracketStroke = 1.15.dp.toPx()
            val bracketColor = MissionColors.BorderActive.copy(alpha = 0.75f)
            val corners = listOf(
                Triple(Offset(pad, pad), Offset(pad + bracketLen, pad), Offset(pad, pad + bracketLen)),
                Triple(
                    Offset(size.width - pad, pad),
                    Offset(size.width - pad - bracketLen, pad),
                    Offset(size.width - pad, pad + bracketLen)
                ),
                Triple(
                    Offset(pad, size.height - pad),
                    Offset(pad + bracketLen, size.height - pad),
                    Offset(pad, size.height - pad - bracketLen)
                ),
                Triple(
                    Offset(size.width - pad, size.height - pad),
                    Offset(size.width - pad - bracketLen, size.height - pad),
                    Offset(size.width - pad, size.height - pad - bracketLen)
                )
            )
            corners.forEach { (corner, horiz, vert) ->
                drawLine(bracketColor, corner, horiz, strokeWidth = bracketStroke, cap = StrokeCap.Round)
                drawLine(bracketColor, corner, vert, strokeWidth = bracketStroke, cap = StrokeCap.Round)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AlarmDutyLogo(
                modifier = Modifier
                    .size(logoSize)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
                outlineAlpha = logoAlpha.value,
                ringProgress = ringProgress.value,
                ringPulseAlpha = ringPulseAlpha.value,
                bellShakeDegrees = bellShake.value,
                handsAlpha = logoAlpha.value,
                handRotationProgress = handRotation.value
            )

            Spacer(modifier = Modifier.height(if (compactLayout) 20.dp else 26.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = MissionColors.TextPrimary)) {
                        append("ALARM")
                    }
                    withStyle(SpanStyle(color = MissionColors.ElectricLime)) {
                        append("DUTY")
                    }
                },
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = wordmarkFontSize,
                letterSpacing = 2.4.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkTranslateY.value.dp.toPx()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "SOLVE. WAKE. CONQUER.",
                style = MissionTypography.SectionLabel.copy(
                    fontSize = taglineFontSize,
                    letterSpacing = 2.2.sp
                ),
                color = MissionColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineAlpha.value
                }
            )
        }
    }
}
