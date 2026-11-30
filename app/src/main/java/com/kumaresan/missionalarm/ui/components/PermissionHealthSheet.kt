package com.kumaresan.missionalarm.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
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
                    text = "${state.missingCount} SETUP STEP${if (state.missingCount > 1) "S" else ""} REMAINING",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.AmberWarning
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Allow overnight wake-up access so alarms never miss",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MissionColors.AmberWarning)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "SETUP",
                    style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                    color = MissionColors.CanvasObsidian
                )
            }
        }
    }
}

private data class PermissionCardModel(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val benefitTag: String,
    val granted: Boolean,
    val onGrant: () -> Unit
)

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

    val items = listOf(
        PermissionCardModel(
            icon = Icons.Rounded.NotificationsActive,
            title = "Alarm Alerts & Sound",
            description = "Lets AlarmDuty display the active alarm banner and ring reliably.",
            benefitTag = "Required to notify & ring",
            granted = state.postNotificationsGranted,
            onGrant = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    settingsLauncher.launch(PermissionHelper.appDetailsIntent(context))
                }
            }
        ),
        PermissionCardModel(
            icon = Icons.Rounded.AlarmOn,
            title = "Ring at the Exact Minute",
            description = "Wakes your phone on the exact second even when your device is in overnight deep sleep.",
            benefitTag = "Prevents delayed alarms",
            granted = state.exactAlarmGranted,
            onGrant = {
                settingsLauncher.launch(PermissionHelper.exactAlarmSettingsIntent(context))
            }
        ),
        PermissionCardModel(
            icon = Icons.Rounded.Fullscreen,
            title = "Show Puzzle on Lock Screen",
            description = "Opens your wake-up mission directly over the lock screen so you don't have to unlock first.",
            benefitTag = "Instant wake-up challenge",
            granted = state.fullScreenIntentGranted,
            onGrant = {
                settingsLauncher.launch(PermissionHelper.fullScreenIntentSettingsIntent(context))
            }
        ),
        PermissionCardModel(
            icon = Icons.Rounded.BatteryChargingFull,
            title = "Stay Active Overnight",
            description = "Stops your phone's battery saver from shutting down the alarm while you sleep.",
            benefitTag = "Prevents silent mornings",
            granted = state.batteryOptimizationIgnored,
            onGrant = {
                runCatching {
                    settingsLauncher.launch(PermissionHelper.batteryOptimizationIntent(context))
                }.onFailure {
                    settingsLauncher.launch(PermissionHelper.appDetailsIntent(context))
                }
            }
        )
    )

    val grantedCount = items.count { it.granted }
    val nextPending = items.firstOrNull { !it.granted }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MissionColors.SurfaceElevated,
        contentColor = MissionColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MissionColors.BorderActive)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tactile Readiness Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (state.allHealthy) Color(0xFF172216) else Color(0xFF1D1B14),
                                MissionColors.CanvasObsidian
                            )
                        )
                    )
                    .border(
                        1.dp,
                        if (state.allHealthy) {
                            MissionColors.ElectricLime.copy(alpha = 0.45f)
                        } else {
                            MissionColors.AmberWarning.copy(alpha = 0.4f)
                        },
                        RoundedCornerShape(22.dp)
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (state.allHealthy) {
                                            MissionColors.ElectricLimeGlow
                                        } else {
                                            MissionColors.AmberWarning.copy(alpha = 0.16f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.allHealthy) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (state.allHealthy) MissionColors.ElectricLime else MissionColors.AmberWarning,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "WAKE-UP READINESS",
                                style = MissionTypography.SectionLabel,
                                color = if (state.allHealthy) MissionColors.ElectricLime else MissionColors.AmberWarning
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MissionColors.SurfaceElevatedHigh)
                                .border(1.dp, MissionColors.BorderActive, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "$grantedCount OF ${items.size} READY",
                                style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                color = if (state.allHealthy) MissionColors.ElectricLime else MissionColors.TextPrimary
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (state.allHealthy) {
                                "Your alarm is armed & unkillable"
                            } else {
                                "Why AlarmDuty needs these 4 permissions"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = MissionColors.TextPrimary
                        )
                        Text(
                            text = if (state.allHealthy) {
                                "All system checks passed. Alarms will ring on time even if your phone is locked or in battery saver."
                            } else {
                                "Android automatically pauses apps overnight to save power. Allow these so your wake-up alarm always rings on time."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionColors.TextSecondary
                        )
                    }

                    // 4-Segment LED Readiness Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items.forEach { item ->
                            val barColor by animateColorAsState(
                                targetValue = if (item.granted) {
                                    MissionColors.ElectricLime
                                } else {
                                    MissionColors.SurfaceElevatedHigh
                                },
                                animationSpec = tween(250),
                                label = "ledBar"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }

                    // Offline privacy reassurance chip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MissionColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "100% OFFLINE • NO INTERNET ACCESS OR TRACKING",
                            style = MissionTypography.SectionLabel.copy(fontSize = 10.sp),
                            color = MissionColors.TextSecondary
                        )
                    }
                }
            }

            // Plain-English Permission Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEachIndexed { index, item ->
                    PermissionCardItem(
                        stepNumber = index + 1,
                        model = item
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Primary Bottom Action CTA
            if (nextPending != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = MissionColors.ElectricLime,
                            spotColor = MissionColors.ElectricLime
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(MissionColors.ElectricLime)
                        .clickable { nextPending.onGrant() }
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ENABLE: ${nextPending.title.uppercase()}",
                        style = MissionTypography.HardwareBadge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MissionColors.CanvasObsidian
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "I'll finish this later",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MissionColors.TextSecondary
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MissionColors.ElectricLime)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ALL SET — READY TO WAKE UP",
                        style = MissionTypography.HardwareBadge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MissionColors.CanvasObsidian
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCardItem(
    stepNumber: Int,
    model: PermissionCardModel
) {
    val borderColor = if (model.granted) {
        MissionColors.ElectricLime.copy(alpha = 0.28f)
    } else {
        MissionColors.AmberWarning.copy(alpha = 0.45f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MissionColors.CanvasObsidian)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(enabled = !model.granted, onClick = model.onGrant)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (model.granted) MissionColors.ElectricLimeGlow else MissionColors.SurfaceElevatedHigh
                )
                .border(
                    1.dp,
                    if (model.granted) MissionColors.ElectricLime.copy(alpha = 0.4f) else MissionColors.BorderActive,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = model.icon,
                contentDescription = null,
                tint = if (model.granted) MissionColors.ElectricLime else MissionColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$stepNumber. ${model.title}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MissionColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                if (model.granted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MissionColors.ElectricLimeGlow)
                            .border(
                                1.dp,
                                MissionColors.ElectricLime.copy(alpha = 0.45f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = MissionColors.ElectricLime,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ACTIVE",
                            style = MissionTypography.HardwareBadge.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MissionColors.ElectricLime
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MissionColors.ElectricLime)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "ALLOW",
                            style = MissionTypography.HardwareBadge.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MissionColors.CanvasObsidian
                        )
                    }
                }
            }

            Text(
                text = model.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MissionColors.SurfaceElevated)
                    .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = model.benefitTag,
                    style = MissionTypography.HardwareBadge.copy(fontSize = 10.sp),
                    color = if (model.granted) MissionColors.TextSecondary else MissionColors.AmberWarning
                )
            }
        }
    }
}
