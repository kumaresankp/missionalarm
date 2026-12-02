package com.kumaresan.missionalarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumaresan.missionalarm.alarm.PermissionHealthState
import com.kumaresan.missionalarm.alarm.PermissionHelper
import com.kumaresan.missionalarm.domain.model.Alarm
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.components.AlarmDutyLogo
import com.kumaresan.missionalarm.ui.components.HardwareToggleSwitch
import com.kumaresan.missionalarm.ui.components.HeroCountdownBanner
import com.kumaresan.missionalarm.ui.components.MissionBadge
import com.kumaresan.missionalarm.ui.components.PermissionHealthBanner
import com.kumaresan.missionalarm.ui.components.PermissionHealthSheet
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onOpenDrawer: () -> Unit = {},
    externalPermissionSheetTrigger: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var localAutostartAcknowledged by remember(uiState.autostartAcknowledged) {
        mutableStateOf(uiState.autostartAcknowledged)
    }
    var permissionHealth by remember(uiState.autostartAcknowledged) { 
        mutableStateOf(PermissionHelper.checkHealth(context, localAutostartAcknowledged)) 
    }
    var showPermissionSheet by remember { mutableStateOf(false) }

    LaunchedEffect(externalPermissionSheetTrigger, uiState.autostartAcknowledged) {
        if (externalPermissionSheetTrigger > 0) {
            permissionHealth = PermissionHelper.checkHealth(context, localAutostartAcknowledged)
            showPermissionSheet = true
        }
    }

    LaunchedEffect(uiState.permissionOnboardingSeen, permissionHealth.allHealthy) {
        if (!uiState.permissionOnboardingSeen && !permissionHealth.allHealthy) {
            showPermissionSheet = true
            viewModel.markPermissionOnboardingSeen()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionHealth = PermissionHelper.checkHealth(context, localAutostartAcknowledged)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MissionColors.CanvasObsidian,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateAlarm,
                containerColor = MissionColors.ElectricLime,
                contentColor = MissionColors.CanvasObsidian,
                shape = RoundedCornerShape(18.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier.size(62.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create Alarm",
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                DashboardHeader(
                    streakCount = uiState.streakCount,
                    use24Hour = uiState.use24Hour,
                    permissionHealth = permissionHealth,
                    onOpenDrawer = onOpenDrawer,
                    onToggle24Hour = { viewModel.toggle24HourFormat() },
                    onOpenPermissions = { showPermissionSheet = true }
                )
            }

            if (!permissionHealth.allHealthy) {
                item(key = "perm_banner") {
                    PermissionHealthBanner(
                        state = permissionHealth,
                        onOpenSheet = { showPermissionSheet = true }
                    )
                }
            }

            item(key = "hero_banner") {
                HeroCountdownBanner(
                    nextAlarm = uiState.nextAlarm,
                    nowMillis = uiState.nowMillis,
                    use24Hour = uiState.use24Hour
                )
            }

            item(key = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MISSION ALARMS",
                        style = MissionTypography.SectionLabel,
                        color = MissionColors.TextSecondary
                    )
                    Text(
                        text = "${uiState.alarms.count { it.isEnabled }} ACTIVE / ${uiState.alarms.size} TOTAL",
                        style = MissionTypography.HardwareBadge,
                        color = MissionColors.TextMuted
                    )
                }
            }

            if (uiState.alarms.isEmpty()) {
                item(key = "empty_state") {
                    TactileCard(
                        isActive = false,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NO ALARMS CONFIGURED",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Create your first wake-up mission with math, memory grid, retype, or Stroop challenges.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionColors.TextMuted
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.alarms,
                    key = { it.id }
                ) { alarm ->
                    SwipeableAlarmCard(
                        alarm = alarm,
                        use24Hour = uiState.use24Hour,
                        onToggle = { enabled -> viewModel.toggleAlarm(alarm, enabled) },
                        onClick = { onEditAlarm(alarm.id) },
                        onDelete = { viewModel.deleteAlarm(alarm) }
                    )
                }
            }
        }
    }

    if (showPermissionSheet) {
        PermissionHealthSheet(
            state = permissionHealth,
            onRefresh = { permissionHealth = PermissionHelper.checkHealth(context, localAutostartAcknowledged) },
            onAcknowledgeAutostart = { 
                localAutostartAcknowledged = true
                viewModel.markAutostartAcknowledged()
                permissionHealth = PermissionHelper.checkHealth(context, true)
            },
            onDismiss = {
                showPermissionSheet = false
                viewModel.markPermissionOnboardingSeen()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardHeader(
    streakCount: Int,
    use24Hour: Boolean,
    permissionHealth: PermissionHealthState,
    onOpenDrawer: () -> Unit,
    onToggle24Hour: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val density = LocalDensity.current
    val fontScale = density.fontScale

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        val availableWidthDp = maxWidth.value
        val useTwoRow = shouldUseTwoRowHeader(
            availableWidthDp = availableWidthDp,
            fontScale = fontScale,
            streakCount = streakCount
        )
        val isCompactSingleRow = !useTwoRow && maxWidth < 380.dp
        val controlSpacing = if (isCompactSingleRow) 6.dp else 8.dp
        val logoSize = if (isCompactSingleRow) 28.dp else 30.dp
        val logoGap = if (isCompactSingleRow) 8.dp else 10.dp
        val titleFontSize = when {
            useTwoRow -> 18.sp
            maxWidth < 380.dp -> 16.sp
            else -> 18.sp
        }
        val subtitleFontSize = if (isCompactSingleRow) 8.5.sp else 9.sp
        val pillHeight = with(density) {
            (20.dp + 14.sp.toDp()).coerceAtLeast(34.dp)
        }

        if (useTwoRow) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerMenuButton(pillHeight = pillHeight, onClick = onOpenDrawer)
                    Spacer(modifier = Modifier.width(10.dp))
                    DashboardBranding(
                        logoSize = logoSize,
                        logoGap = logoGap,
                        titleFontSize = titleFontSize,
                        subtitleFontSize = subtitleFontSize,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HeaderControls(
                        streakCount = streakCount,
                        use24Hour = use24Hour,
                        permissionHealth = permissionHealth,
                        pillHeight = pillHeight,
                        onToggle24Hour = onToggle24Hour,
                        onOpenPermissions = onOpenPermissions
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawerMenuButton(pillHeight = pillHeight, onClick = onOpenDrawer)
                Spacer(modifier = Modifier.width(8.dp))
                DashboardBranding(
                    logoSize = logoSize,
                    logoGap = logoGap,
                    titleFontSize = titleFontSize,
                    subtitleFontSize = subtitleFontSize,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(controlSpacing)
                ) {
                    HeaderControls(
                        streakCount = streakCount,
                        use24Hour = use24Hour,
                        permissionHealth = permissionHealth,
                        pillHeight = pillHeight,
                        onToggle24Hour = onToggle24Hour,
                        onOpenPermissions = onOpenPermissions
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuButton(
    pillHeight: Dp,
    onClick: () -> Unit
) {
    HeaderControlPill(
        pillHeight = pillHeight,
        minPillWidth = 42.dp,
        borderColor = MissionColors.BorderHairline,
        contentDescription = "Open navigation menu",
        onClick = onClick
    ) {
        Icon(
            imageVector = Icons.Outlined.Menu,
            contentDescription = null,
            tint = MissionColors.TextPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun DashboardBranding(
    logoSize: Dp,
    logoGap: Dp,
    titleFontSize: TextUnit,
    subtitleFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlarmDutyLogo(modifier = Modifier.size(logoSize))
        Spacer(modifier = Modifier.width(logoGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = MissionColors.TextPrimary)) {
                        append("ALARM")
                    }
                    withStyle(SpanStyle(color = MissionColors.ElectricLime)) {
                        append("DUTY")
                    }
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "SOLVE. WAKE. CONQUER.",
                style = MissionTypography.SectionLabel.copy(
                    fontSize = subtitleFontSize,
                    letterSpacing = 0.9.sp
                ),
                color = MissionColors.TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeaderControls(
    streakCount: Int,
    use24Hour: Boolean,
    permissionHealth: PermissionHealthState,
    pillHeight: Dp,
    onToggle24Hour: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val safeStreak = streakCount.coerceAtLeast(0)
    val streakDescription = formatStreakAccessibilityLabel(safeStreak)
    val timeFormatDescription = if (use24Hour) {
        "24-hour time format, tap to switch to 12-hour"
    } else {
        "12-hour time format, tap to switch to 24-hour"
    }

    // 12H / 24H pill
    HeaderControlPill(
        pillHeight = pillHeight,
        minPillWidth = 44.dp,
        borderColor = MissionColors.BorderHairline,
        contentDescription = timeFormatDescription,
        onClick = onToggle24Hour
    ) {
        Text(
            text = if (use24Hour) "24H" else "12H",
            style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
            color = MissionColors.TextSecondary,
            maxLines = 1,
            softWrap = false
        )
    }

    // Permission indicator pill
    HeaderControlPill(
        pillHeight = pillHeight,
        minPillWidth = 42.dp,
        borderColor = if (permissionHealth.allHealthy) {
            MissionColors.BorderHairline
        } else {
            MissionColors.AmberWarning
        },
        contentDescription = if (permissionHealth.allHealthy) {
            "Permission Health: all permissions granted"
        } else {
            "Permission Health: ${permissionHealth.missingCount} setup steps remaining"
        },
        onClick = onOpenPermissions
    ) {
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = if (permissionHealth.allHealthy) {
                MissionColors.ElectricLime
            } else {
                MissionColors.AmberWarning
            },
            modifier = Modifier.size(16.dp)
        )
    }

    // Wake-up streak badge
    HeaderControlPill(
        pillHeight = pillHeight,
        minPillWidth = 44.dp,
        borderColor = if (safeStreak > 0) {
            MissionColors.ElectricLime.copy(alpha = 0.45f)
        } else {
            MissionColors.BorderHairline
        },
        contentDescription = streakDescription,
        onClick = null
    ) {
        Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = if (safeStreak > 0) MissionColors.ElectricLime else MissionColors.TextMuted,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = safeStreak.toString(),
            style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
            color = if (safeStreak > 0) MissionColors.TextPrimary else MissionColors.TextSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun HeaderControlPill(
    pillHeight: Dp,
    minPillWidth: Dp,
    borderColor: Color,
    contentDescription: String,
    onClick: (() -> Unit)?,
    content: @Composable RowScope.() -> Unit
) {
    val pillShape = RoundedCornerShape(11.dp)
    val interactionSource = remember { MutableInteractionSource() }

    val containerModifier = if (onClick != null) {
        Modifier
            .defaultMinSize(minWidth = minPillWidth, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
            .defaultMinSize(minWidth = minPillWidth, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(pillHeight)
                .widthIn(min = minPillWidth)
                .clip(pillShape)
                .background(MissionColors.SurfaceElevated)
                .then(
                    if (onClick != null) {
                        Modifier.indication(interactionSource, ripple())
                    } else {
                        Modifier
                    }
                )
                .border(1.dp, borderColor, pillShape)
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

internal fun shouldUseTwoRowHeader(
    availableWidthDp: Float,
    fontScale: Float,
    streakCount: Int
): Boolean {
    if (fontScale > 1.15f || availableWidthDp < 366f) return true
    val isCompactSingleRow = availableWidthDp < 380f
    val controlSpacing = if (isCompactSingleRow) 6f else 8f
    val menuWidthWithGap = 50f
    val brandingWidth = if (isCompactSingleRow) 166f else 174f
    val streakDigits = streakCount.coerceAtLeast(0).toString().length
    val controlsWidth = 44f + 42f + (36f + streakDigits * 8f) + (controlSpacing * 2f)
    return (menuWidthWithGap + brandingWidth + 10f + controlsWidth) > availableWidthDp
}

internal fun formatStreakAccessibilityLabel(streakCount: Int): String {
    val safeCount = streakCount.coerceAtLeast(0)
    return if (safeCount == 1) "1-day wake streak" else "$safeCount-day wake streak"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableAlarmCard(
    alarm: Alarm,
    use24Hour: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
            }
        },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MissionColors.SignalRedGlow)
                    .border(1.dp, MissionColors.SignalRed.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete Alarm",
                    tint = MissionColors.SignalRed,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) {
        AlarmCardItem(
            alarm = alarm,
            use24Hour = use24Hour,
            onToggle = onToggle,
            onClick = onClick
        )
    }
}

@Composable
private fun AlarmCardItem(
    alarm: Alarm,
    use24Hour: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val (timeText, period) = AlarmTimeCalculator.formatTimeParts(alarm.hour, alarm.minute, use24Hour)

    TactileCard(
        isActive = alarm.isEnabled,
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            style = MissionTypography.ClockCard,
                            color = if (alarm.isEnabled) MissionColors.TextPrimary else MissionColors.TextMuted
                        )
                        if (period.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = period,
                                style = MissionTypography.HardwareBadge.copy(fontSize = 13.sp),
                                color = if (alarm.isEnabled) MissionColors.ElectricLime else MissionColors.TextMuted,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${alarm.label.ifBlank { "Morning Mission" }} • ${AlarmTimeCalculator.formatRepeatSummary(alarm.repeatDaysBitmask)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (alarm.isEnabled) MissionColors.TextSecondary else MissionColors.TextMuted
                    )
                }

                HardwareToggleSwitch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Weekday pills + Mission badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AlarmTimeCalculator.dayInitials.forEachIndexed { idx, initial ->
                        val activeDay = AlarmTimeCalculator.isDaySelected(alarm.repeatDaysBitmask, idx)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        activeDay && alarm.isEnabled -> MissionColors.ElectricLime
                                        activeDay -> MissionColors.SurfaceElevatedHigh
                                        else -> MissionColors.CanvasObsidian
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (activeDay && alarm.isEnabled) MissionColors.ElectricLime else MissionColors.BorderHairline,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MissionTypography.HardwareBadge.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = when {
                                    activeDay && alarm.isEnabled -> MissionColors.CanvasObsidian
                                    activeDay -> MissionColors.TextSecondary
                                    else -> MissionColors.TextMuted
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                alarm.missions.forEach { mission ->
                    MissionBadge(
                        mission = mission,
                        isAlarmEnabled = alarm.isEnabled
                    )
                }
            }
        }
    }
}
