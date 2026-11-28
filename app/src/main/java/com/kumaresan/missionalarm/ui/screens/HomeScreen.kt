package com.kumaresan.missionalarm.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
    onEditAlarm: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permissionHealth by remember { mutableStateOf(PermissionHelper.checkHealth(context)) }
    var showPermissionSheet by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionHealth = PermissionHelper.checkHealth(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MissionColors.CanvasObsidian,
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
            onRefresh = { permissionHealth = PermissionHelper.checkHealth(context) },
            onDismiss = { showPermissionSheet = false }
        )
    }
}

@Composable
private fun DashboardHeader(
    streakCount: Int,
    use24Hour: Boolean,
    permissionHealth: PermissionHealthState,
    onToggle24Hour: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Subtle geometric industrial brand mark
            Canvas(modifier = Modifier.size(30.dp)) {
                val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(
                    color = MissionColors.BorderActive,
                    radius = size.minDimension * 0.45f,
                    style = stroke
                )
                drawArc(
                    color = MissionColors.ElectricLime,
                    startAngle = -90f,
                    sweepAngle = 210f,
                    useCenter = false,
                    style = stroke
                )
                drawLine(
                    color = MissionColors.TextPrimary,
                    start = center,
                    end = Offset(center.x + size.minDimension * 0.22f, center.y - size.minDimension * 0.18f),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = MissionColors.ElectricLime,
                    radius = 2.4.dp.toPx(),
                    center = center
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "MISSION ALARM",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MissionColors.TextPrimary
                )
                Text(
                    text = "OFFLINE WAKE SYSTEM",
                    style = MissionTypography.SectionLabel.copy(fontSize = 9.sp),
                    color = MissionColors.TextMuted
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 12H / 24H pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MissionColors.SurfaceElevated)
                    .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggle24Hour)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (use24Hour) "24H" else "12H",
                    style = MissionTypography.HardwareBadge,
                    color = MissionColors.TextSecondary
                )
            }

            // Permission indicator pill
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MissionColors.SurfaceElevated)
                    .border(
                        1.dp,
                        if (permissionHealth.allHealthy) MissionColors.BorderHairline else MissionColors.AmberWarning,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(onClick = onOpenPermissions),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Permission Health",
                    tint = if (permissionHealth.allHealthy) MissionColors.ElectricLime else MissionColors.AmberWarning,
                    modifier = Modifier.size(17.dp)
                )
            }

            // Wake-up streak pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MissionColors.SurfaceElevated)
                    .border(
                        1.dp,
                        if (streakCount > 0) MissionColors.ElectricLime.copy(alpha = 0.4f) else MissionColors.BorderHairline,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Wake Streak",
                    tint = if (streakCount > 0) MissionColors.ElectricLime else MissionColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$streakCount-day",
                    style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                    color = if (streakCount > 0) MissionColors.TextPrimary else MissionColors.TextSecondary
                )
            }
        }
    }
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
