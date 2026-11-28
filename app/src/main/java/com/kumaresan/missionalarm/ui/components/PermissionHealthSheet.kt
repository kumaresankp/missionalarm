package com.kumaresan.missionalarm.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.alarm.PermissionHealthState
import com.kumaresan.missionalarm.alarm.PermissionHelper
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

@Composable
fun PermissionHealthBanner(
    state: PermissionHealthState,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.allHealthy) return

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        isActive = true,
        accentGlowColor = MissionColors.AmberWarning,
        shape = RoundedCornerShape(18.dp),
        onClick = onOpenSheet
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MissionColors.AmberWarning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Permissions needed",
                    tint = MissionColors.AmberWarning,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.missingCount} RELIABILITY CHECK${if (state.missingCount > 1) "S" else ""} NEEDED",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.AmberWarning
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tap to arm lock-screen & Doze bypass permissions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionColors.TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MissionColors.AmberWarning)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "FIX",
                    style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                    color = MissionColors.CanvasObsidian
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionHealthSheet(
    state: PermissionHealthState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefresh()
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefresh()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MissionColors.SurfaceElevated,
        contentColor = MissionColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (state.allHealthy) MissionColors.ElectricLime else MissionColors.AmberWarning,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ALARM RELIABILITY DIAGNOSTICS",
                        style = MissionTypography.SectionLabel,
                        color = if (state.allHealthy) MissionColors.ElectricLime else MissionColors.AmberWarning
                    )
                    Text(
                        text = "Required for Doze, Lock-Screen & Reboot survival",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MissionColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            PermissionRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = "Post Notifications",
                subtitle = "Keeps active foreground alarm alert alive on Android 13+",
                granted = state.postNotificationsGranted,
                onFix = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        settingsLauncher.launch(PermissionHelper.appDetailsIntent(context))
                    }
                }
            )

            PermissionRowItem(
                icon = Icons.Rounded.Alarm,
                title = "Exact Alarm Scheduling",
                subtitle = "Triggers alarms to the exact second even in Doze mode",
                granted = state.exactAlarmGranted,
                onFix = {
                    settingsLauncher.launch(PermissionHelper.exactAlarmSettingsIntent(context))
                }
            )

            PermissionRowItem(
                icon = Icons.Rounded.Fullscreen,
                title = "Full-Screen Lock Takeover",
                subtitle = "Displays the wake-up mission directly over your lock screen",
                granted = state.fullScreenIntentGranted,
                onFix = {
                    settingsLauncher.launch(PermissionHelper.fullScreenIntentSettingsIntent(context))
                }
            )

            PermissionRowItem(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Unrestricted Battery Mode",
                subtitle = "Prevents OEM battery killers from halting the alarm service",
                granted = state.batteryOptimizationIgnored,
                onFix = {
                    runCatching {
                        settingsLauncher.launch(PermissionHelper.batteryOptimizationIntent(context))
                    }.onFailure {
                        settingsLauncher.launch(PermissionHelper.appDetailsIntent(context))
                    }
                }
            )
        }
    }
}

@Composable
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MissionColors.CanvasObsidian)
            .border(
                1.dp,
                if (granted) MissionColors.BorderHairline else MissionColors.AmberWarning.copy(alpha = 0.4f),
                RoundedCornerShape(16.dp)
            )
            .clickable(enabled = !granted, onClick = onFix)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (granted) MissionColors.ElectricLimeGlow else MissionColors.SurfaceElevatedHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) MissionColors.ElectricLime else MissionColors.TextPrimary,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MissionColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = MissionColors.ElectricLime,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MissionColors.ElectricLime)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "ALLOW",
                    style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                    color = MissionColors.CanvasObsidian
                )
            }
        }
    }
}
