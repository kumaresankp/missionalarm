package com.kumaresan.missionalarm.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumaresan.missionalarm.alarm.PermissionHelper
import com.kumaresan.missionalarm.data.local.UserPreferences
import com.kumaresan.missionalarm.data.local.UserPreferencesRepository
import com.kumaresan.missionalarm.ui.components.HardwareToggleSwitch
import com.kumaresan.missionalarm.ui.components.IndustrialSubScreenScaffold
import com.kumaresan.missionalarm.ui.components.PermissionHealthSheet
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import com.kumaresan.missionalarm.util.ExternalIntentHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferencesRepository: UserPreferencesRepository,
    onNavigateBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAboutAlarmDuty: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val prefs by preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferences()
    )
    var localAutostartAcknowledged by remember(prefs.autostartAcknowledged) {
        mutableStateOf(prefs.autostartAcknowledged)
    }
    var permissionHealth by remember(prefs.autostartAcknowledged) { 
        mutableStateOf(PermissionHelper.checkHealth(context, localAutostartAcknowledged)) 
    }
    var showPermissionSheet by remember { mutableStateOf(false) }
    val appVersion = remember { ExternalIntentHelper.getAppVersionName(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionHealth = PermissionHelper.checkHealth(context, localAutostartAcknowledged)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    IndustrialSubScreenScaffold(
        title = "Settings",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "time_section_label") {
                Text(
                    text = "DISPLAY & CLOCK",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "24h_toggle_card") {
                TactileCard(
                    isActive = prefs.use24HourFormat,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MissionColors.CanvasObsidian)
                                .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MissionColors.ElectricLime,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "24-Hour Time Format",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MissionColors.TextPrimary
                            )
                            Text(
                                text = if (prefs.use24HourFormat) {
                                    "Showing 00:00 – 23:59 across alarms and ringing screens"
                                } else {
                                    "Showing 12-hour AM/PM clock format"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        HardwareToggleSwitch(
                            checked = prefs.use24HourFormat,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    preferencesRepository.setUse24HourFormat(enabled)
                                }
                            }
                        )
                    }
                }
            }

            item(key = "reliability_section_label") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "SYSTEM & RELIABILITY",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "alarm_reliability_card") {
                TactileCard(
                    isActive = !permissionHealth.allHealthy,
                    accentGlowColor = if (permissionHealth.allHealthy) MissionColors.ElectricLime else MissionColors.AmberWarning,
                    shape = RoundedCornerShape(18.dp),
                    onClick = { showPermissionSheet = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (permissionHealth.allHealthy) {
                                        MissionColors.ElectricLimeGlow
                                    } else {
                                        MissionColors.AmberWarning.copy(alpha = 0.16f)
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (permissionHealth.allHealthy) {
                                        MissionColors.ElectricLime.copy(alpha = 0.35f)
                                    } else {
                                        MissionColors.AmberWarning.copy(alpha = 0.45f)
                                    },
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = if (permissionHealth.allHealthy) {
                                    MissionColors.ElectricLime
                                } else {
                                    MissionColors.AmberWarning
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alarm Reliability",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MissionColors.TextPrimary
                            )
                            Text(
                                text = if (permissionHealth.allHealthy) {
                                    "All 5 reliability checks passed"
                                } else {
                                    "${permissionHealth.missingCount} reliability issue${if (permissionHealth.missingCount > 1) "s" else ""} detected"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (permissionHealth.allHealthy) {
                                    MissionColors.TextSecondary
                                } else {
                                    MissionColors.AmberWarning
                                }
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Open Alarm Reliability",
                            tint = MissionColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item(key = "info_section_label") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "APPLICATION",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "privacy_link") {
                SettingsLinkRow(
                    icon = Icons.Outlined.Policy,
                    title = "Privacy Policy",
                    subtitle = "Offline data & permissions summary",
                    onClick = onOpenPrivacyPolicy
                )
            }

            item(key = "about_link") {
                SettingsLinkRow(
                    icon = Icons.Outlined.Info,
                    title = "About AlarmDuty",
                    subtitle = "Version $appVersion · Offline wake-up architecture",
                    onClick = onOpenAboutAlarmDuty
                )
            }
        }
    }

    if (showPermissionSheet) {
        PermissionHealthSheet(
            state = permissionHealth,
            onRefresh = { permissionHealth = PermissionHelper.checkHealth(context, localAutostartAcknowledged) },
            onAcknowledgeAutostart = {
                localAutostartAcknowledged = true
                scope.launch {
                    preferencesRepository.setAutostartAcknowledged(true)
                }
                permissionHealth = PermissionHelper.checkHealth(context, true)
            },
            onDismiss = { showPermissionSheet = false }
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MissionColors.ElectricLime,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MissionColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MissionColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
