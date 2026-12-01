package com.kumaresan.missionalarm.ui.missions

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.domain.mission.TypingMode
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * No-op TextToolbar that disables copy, cut, paste, and select-all floating menus.
 */
private object DisabledTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit

    override fun hide() = Unit
}

@Composable
fun TypingMissionScreen(
    state: MissionSlotState.TypingState,
    onInputChanged: (String) -> Boolean,
    onDonePressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val shakeOffset = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val windowInfo = LocalWindowInfo.current

    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            delay(150L)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    LaunchedEffect(state.shakeNonce) {
        if (state.shakeNonce > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shakeOffset.snapTo(0f)
            listOf(-14f, 14f, -10f, 10f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(36))
            }
        }
    }

    val textFieldValue = TextFieldValue(
        text = state.typedText,
        selection = TextRange(state.typedText.length)
    )

    val highlightedTarget = buildAnnotatedString {
        val current = state.typedText
        state.targetText.forEachIndexed { index, ch ->
            val color = when {
                index >= current.length -> MissionColors.TextPrimary
                current[index] == ch -> MissionColors.ElectricLime
                else -> MissionColors.SignalRed
            }
            withStyle(SpanStyle(color = color)) {
                append(ch)
            }
        }
    }

    TactileCard(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        isActive = true,
        accentGlowColor = if (state.pasteBlockedWarning) MissionColors.SignalRed else MissionColors.ElectricLime,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "EXACT RETYPE • ${state.mode.label.uppercase()}",
                style = MissionTypography.SectionLabel,
                color = MissionColors.TextSecondary
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MissionColors.CanvasObsidian)
                    .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = highlightedTarget,
                    style = if (state.mode == TypingMode.ALPHANUMERIC) {
                        MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 26.sp
                        )
                    }
                )
            }

            CompositionLocalProvider(LocalTextToolbar provides DisabledTextToolbar) {
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { incoming ->
                        onInputChanged(incoming.text)
                    },
                    singleLine = state.mode == TypingMode.ALPHANUMERIC,
                    cursorBrush = SolidColor(MissionColors.ElectricLime),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = MissionColors.TextPrimary,
                        fontFamily = if (state.mode == TypingMode.ALPHANUMERIC) {
                            FontFamily.Monospace
                        } else {
                            FontFamily.SansSerif
                        }
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onDonePressed() }
                    ),
                    visualTransformation = VisualTransformation.None,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MissionColors.SurfaceElevatedHigh)
                                .border(
                                    1.5.dp,
                                    if (state.pasteBlockedWarning) {
                                        MissionColors.SignalRed
                                    } else {
                                        MissionColors.ElectricLime.copy(alpha = 0.6f)
                                    },
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    runCatching {
                                        focusRequester.requestFocus()
                                        keyboardController?.show()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (state.typedText.isEmpty()) {
                                Text(
                                    text = "Type exact characters above (paste disabled)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionColors.TextMuted
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            if (state.pasteBlockedWarning) {
                Text(
                    text = "COPY / PASTE IS LOCKED DURING MISSION",
                    style = MissionTypography.HardwareBadge,
                    color = MissionColors.SignalRed
                )
            } else {
                val matched = state.typedText.commonPrefixWith(state.targetText).length
                Text(
                    text = "$matched / ${state.targetText.length} MATCHED",
                    style = MissionTypography.HardwareBadge,
                    color = MissionColors.TextSecondary
                )
            }
        }
    }
}
