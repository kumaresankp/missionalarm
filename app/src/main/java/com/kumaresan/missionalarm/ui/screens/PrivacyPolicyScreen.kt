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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.config.DeveloperConfig
import com.kumaresan.missionalarm.ui.components.IndustrialSubScreenScaffold
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import com.kumaresan.missionalarm.util.ExternalIntentHelper

private data class PolicySection(
    val code: String,
    val title: String,
    val points: List<String>
)

@Composable
fun PrivacyPolicyScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    val sections = remember {
        listOf(
            PolicySection(
                code = "01",
                title = "No Accounts & No Network Access",
                points = listOf(
                    "AlarmDuty does not require user registration, login, or an account.",
                    "The application does not declare the Android INTERNET permission and operates locally on your device.",
                    "AlarmDuty does not contain advertising SDKs, analytics SDKs, or telemetry trackers."
                )
            ),
            PolicySection(
                code = "02",
                title = "Local Data Storage",
                points = listOf(
                    "Alarm schedules, labels, ringtone URIs, mission configurations, and wake-up streak completion records are stored locally in an on-device Room database.",
                    "Display preferences (such as 12-hour/24-hour clock format and setup banner state) are stored locally using Jetpack DataStore Preferences.",
                    "AlarmDuty does not automatically collect or transmit personal information off your device."
                )
            ),
            PolicySection(
                code = "03",
                title = "Permissions Used for Alarm Functionality",
                points = listOf(
                    "Exact Alarms & Boot Receiver: Schedules alarms to trigger on time and restores active alarms after device restarts.",
                    "Notifications & Full-Screen Intent: Displays active alarm alerts and opens the mission screen over the lock screen when an alarm fires.",
                    "Foreground Media Playback, Wake Lock & Vibration: Keeps alarm audio and haptic alerts running reliably until missions are solved.",
                    "Battery Optimization Exemption: Helps prevent the system from delaying scheduled wake-up alarms."
                )
            ),
            PolicySection(
                code = "04",
                title = "External Links & Support Actions",
                points = listOf(
                    "Social links, Share App, and email support actions (${DeveloperConfig.SUPPORT_EMAIL}) open external apps or your browser using native Android intents outside AlarmDuty.",
                    "Bug report templates are only prepared for your review inside your chosen email app; nothing is transmitted automatically without your action.",
                    "Any external service or website you choose to open is governed by its own terms and privacy practices."
                )
            ),
            PolicySection(
                code = "05",
                title = "Managing & Removing Your Data",
                points = listOf(
                    "You can delete individual alarms inside the app at any time.",
                    "You can remove all locally stored AlarmDuty data at any time through Android System Settings (App info -> Storage -> Clear data) or by uninstalling the application."
                )
            )
        )
    }

    IndustrialSubScreenScaffold(
        title = "Privacy Policy",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "privacy_header") {
                TactileCard(
                    isActive = true,
                    accentGlowColor = MissionColors.ElectricLime,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MissionColors.ElectricLimeGlow)
                                .border(
                                    1.dp,
                                    MissionColors.ElectricLime.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MissionColors.ElectricLime,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OFFLINE PRIVACY ARCHITECTURE",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.ElectricLime
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Available locally offline. Your alarms and streak history stay on your device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionColors.TextPrimary
                            )
                        }
                    }
                }
            }

            items(
                items = sections,
                key = { it.code }
            ) { section ->
                TactileCard(
                    isActive = false,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MissionColors.CanvasObsidian)
                                    .border(1.dp, MissionColors.BorderActive, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = section.code,
                                    style = MissionTypography.HardwareBadge.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MissionColors.ElectricLime
                                )
                            }
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MissionColors.TextPrimary
                            )
                        }

                        section.points.forEach { point ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionColors.ElectricLime,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = point,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            DeveloperConfig.PRIVACY_POLICY_URL?.takeIf { it.isNotBlank() }?.let { publicUrl ->
                item(key = "public_policy_link") {
                    val shape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MissionColors.SurfaceElevated)
                            .border(1.dp, MissionColors.BorderHairline, shape)
                            .clickable(role = Role.Button) {
                                ExternalIntentHelper.openExternalUrl(context, publicUrl)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "View Online Privacy Policy",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MissionColors.TextPrimary
                            )
                            Text(
                                text = publicUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionColors.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open Online Privacy Policy",
                            tint = MissionColors.ElectricLime,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
