package com.kumaresan.missionalarm.ui.missions

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalTextToolbar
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
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.TypingMode
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val MOTIVATIONAL_PHRASES = listOf(
    "I am awake and ready to win today",
    "Focus starts the second I get up",
    "Discipline beats comfort every morning",
    "Rise early and own the entire day",
    "Clear mind strong start zero snooze"
)

private const val ALPHANUMERIC_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"

private fun generateTargetText(mode: TypingMode): String = when (mode) {
    TypingMode.ALPHANUMERIC -> buildString {
        repeat(8) {
            append(ALPHANUMERIC_CHARS[Random.nextInt(ALPHANUMERIC_CHARS.length)])
        }
    }
    TypingMode.MOTIVATIONAL -> MOTIVATIONAL_PHRASES[Random.nextInt(MOTIVATIONAL_PHRASES.size)]
}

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
    config: MissionConfig.TypingMission,
    onInteraction: () -> Unit,
    onProgressChanged: (typedChars: Int, totalChars: Int) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetText = remember(config) { generateTargetText(config.mode) }
    var textValue by remember(config) { mutableStateOf(TextFieldValue("")) }
    var pasteBlockedWarning by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(textValue.text, targetText) {
        val matchingPrefix = textValue.text.commonPrefixWith(targetText).length
        onProgressChanged(matchingPrefix, targetText.length)
        if (textValue.text == targetText) {
            onCompleted()
        }
    }

    fun rejectPaste() {
        pasteBlockedWarning = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            shakeOffset.snapTo(0f)
            listOf(-14f, 14f, -10f, 10f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(36))
            }
        }
    }

    val highlightedTarget = buildAnnotatedString {
        val current = textValue.text
        targetText.forEachIndexed { index, ch ->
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
        accentGlowColor = if (pasteBlockedWarning) MissionColors.SignalRed else MissionColors.ElectricLime,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "EXACT RETYPE • ${config.mode.label.uppercase()}",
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
                    style = if (config.mode == TypingMode.ALPHANUMERIC) {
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
                    value = textValue,
                    onValueChange = { incoming ->
                        onInteraction()
                        val delta = incoming.text.length - textValue.text.length
                        // Block multi-character paste injections
                        if (delta > 1) {
                            rejectPaste()
                            return@BasicTextField
                        }
                        pasteBlockedWarning = false
                        // Collapse selection to end to prevent text selection handles
                        textValue = incoming.copy(
                            selection = TextRange(incoming.text.length)
                        )
                    },
                    singleLine = config.mode == TypingMode.ALPHANUMERIC,
                    cursorBrush = SolidColor(MissionColors.ElectricLime),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = MissionColors.TextPrimary,
                        fontFamily = if (config.mode == TypingMode.ALPHANUMERIC) {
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
                        onDone = {
                            if (textValue.text == targetText) onCompleted()
                        }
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
                                    if (pasteBlockedWarning) MissionColors.SignalRed else MissionColors.ElectricLime.copy(alpha = 0.6f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (textValue.text.isEmpty()) {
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

            if (pasteBlockedWarning) {
                Text(
                    text = "COPY / PASTE IS LOCKED DURING MISSION",
                    style = MissionTypography.HardwareBadge,
                    color = MissionColors.SignalRed
                )
            } else {
                val matched = textValue.text.commonPrefixWith(targetText).length
                Text(
                    text = "$matched / ${targetText.length} MATCHED",
                    style = MissionTypography.HardwareBadge,
                    color = MissionColors.TextSecondary
                )
            }
        }
    }
}
