package com.kumaresan.missionalarm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Tactile industrial drum-roll time picker built with snapping LazyColumn wheels,
 * center magnifier highlight band, smooth scale/alpha falloff, and haptic ticks.
 */
@Composable
fun DrumRollTimePicker(
    hour24: Int,
    minute: Int,
    use24Hour: Boolean,
    onHour24Changed: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit,
    onPeriodChanged: (isPm: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeight = 56.dp
    val visibleCount = 5
    val wheelHeight = itemHeight * visibleCount

    val isPm = AlarmTimeCalculator.isPm(hour24)
    val displayedHourValue = if (use24Hour) {
        hour24.coerceIn(0, 23)
    } else {
        AlarmTimeCalculator.toHour12(hour24)
    }

    val hourOptions = remember(use24Hour) {
        if (use24Hour) (0..23).toList() else (1..12).toList()
    }
    val minuteOptions = remember { (0..59).toList() }

    val currentIsPm by rememberUpdatedState(isPm)
    val currentUse24Hour by rememberUpdatedState(use24Hour)
    val currentOnHour24Changed by rememberUpdatedState(onHour24Changed)
    val currentOnMinuteChanged by rememberUpdatedState(onMinuteChanged)
    val currentOnPeriodChanged by rememberUpdatedState(onPeriodChanged)

    val (formattedTime, formattedPeriod) = AlarmTimeCalculator.formatTimeParts(
        hour24 = hour24,
        minute = minute,
        use24Hour = use24Hour
    )

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        isActive = true,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TARGET WAKE TIME",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary
                )
                Text(
                    text = if (formattedPeriod.isEmpty()) formattedTime else "$formattedTime $formattedPeriod",
                    style = MissionTypography.HardwareBadge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MissionColors.ElectricLime
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(wheelHeight),
                contentAlignment = Alignment.Center
            ) {
                // Center magnifier highlight band
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(itemHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MissionColors.SurfaceElevatedHigh)
                        .border(1.dp, MissionColors.ElectricLime.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    key(use24Hour) {
                        NumberDrumWheel(
                            items = hourOptions,
                            selectedValue = displayedHourValue,
                            itemHeight = itemHeight,
                            visibleCount = visibleCount,
                            onValueSelected = { pickedHour ->
                                val newHour24 = if (currentUse24Hour) {
                                    pickedHour.coerceIn(0, 23)
                                } else {
                                    AlarmTimeCalculator.toHour24(pickedHour, currentIsPm)
                                }
                                currentOnHour24Changed(newHour24)
                            },
                            modifier = Modifier.width(104.dp)
                        )
                    }

                    Text(
                        text = ":",
                        style = MissionTypography.DrumWheelSelected,
                        color = MissionColors.ElectricLime,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    NumberDrumWheel(
                        items = minuteOptions,
                        selectedValue = minute.coerceIn(0, 59),
                        itemHeight = itemHeight,
                        visibleCount = visibleCount,
                        onValueSelected = { pickedMinute ->
                            currentOnMinuteChanged(pickedMinute.coerceIn(0, 59))
                        },
                        modifier = Modifier.width(104.dp)
                    )

                    if (!use24Hour) {
                        Spacer(modifier = Modifier.width(12.dp))
                        AmPmSelectorColumn(
                            isPm = isPm,
                            onSelectPm = { wantPm ->
                                if (wantPm != currentIsPm) {
                                    currentOnPeriodChanged(wantPm)
                                }
                            }
                        )
                    }
                }

                // Top & bottom OLED fade masks
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight * 1.4f)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MissionColors.SurfaceElevated,
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight * 1.4f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MissionColors.SurfaceElevated
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun NumberDrumWheel(
    items: List<Int>,
    selectedValue: Int,
    itemHeight: Dp,
    visibleCount: Int,
    onValueSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val loopMultiplier = 80
    val totalCount = items.size * loopMultiplier
    val middleBase = (loopMultiplier / 2) * items.size
    val initialOffset = items.indexOf(selectedValue).coerceAtLeast(0)
    val startIndex = middleBase + initialOffset

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val currentOnValueSelected by rememberUpdatedState(onValueSelected)
    val currentSelectedValue by rememberUpdatedState(selectedValue)
    val currentItems by rememberUpdatedState(items)

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.visibleItemsInfo.isEmpty()) {
                listState.firstVisibleItemIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                layoutInfo.visibleItemsInfo.minByOrNull { item ->
                    val itemCenter = item.offset + item.size / 2
                    abs(itemCenter - viewportCenter)
                }?.index ?: listState.firstVisibleItemIndex
            }
        }
    }

    // Sync external value changes only when idle and centered value differs
    LaunchedEffect(selectedValue, items) {
        val currentCenteredValue = items[centeredIndex % items.size]
        if (currentCenteredValue != selectedValue && !listState.isScrollInProgress) {
            val targetIdx = middleBase + items.indexOf(selectedValue).coerceAtLeast(0)
            listState.scrollToItem(targetIdx)
        }
    }

    // Emit scroll-step haptics and selection updates without stale lambda captures
    LaunchedEffect(listState) {
        snapshotFlow { centeredIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                val list = currentItems
                val value = list[idx % list.size]
                if (value != currentSelectedValue) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnValueSelected(value)
                }
            }
    }

    val verticalPadding = itemHeight * ((visibleCount - 1) / 2)

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * visibleCount)
    ) {
        items(
            count = totalCount,
            key = { it }
        ) { index ->
            val value = items[index % items.size]
            val distanceFromCenter by remember {
                derivedStateOf {
                    val layoutInfo = listState.layoutInfo
                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                    if (info == null) {
                        2f
                    } else {
                        val itemCenter = info.offset + info.size / 2f
                        (abs(itemCenter - viewportCenter) / info.size.toFloat()).coerceIn(0f, 2.5f)
                    }
                }
            }

            val scale = (1.0f - (distanceFromCenter * 0.16f)).coerceIn(0.68f, 1.0f)
            val alpha = (1.0f - (distanceFromCenter * 0.42f)).coerceIn(0.18f, 1.0f)
            val isCenter = distanceFromCenter < 0.45f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable {
                        scope.launch {
                            listState.animateScrollToItem(index)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = String.format("%02d", value),
                    style = MissionTypography.DrumWheelSelected.copy(
                        fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isCenter) MissionColors.TextPrimary else MissionColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                )
            }
        }
    }
}

@Composable
private fun AmPmSelectorColumn(
    isPm: Boolean,
    onSelectPm: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AmPmPill(
            text = "AM",
            selected = !isPm,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectPm(false)
            }
        )
        AmPmPill(
            text = "PM",
            selected = isPm,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectPm(true)
            }
        )
    }
}

@Composable
private fun AmPmPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MissionColors.ElectricLime else MissionColors.CanvasObsidian)
            .border(
                1.dp,
                if (selected) MissionColors.ElectricLime else MissionColors.BorderHairline,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MissionTypography.HardwareBadge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (selected) MissionColors.CanvasObsidian else MissionColors.TextSecondary
        )
    }
}
