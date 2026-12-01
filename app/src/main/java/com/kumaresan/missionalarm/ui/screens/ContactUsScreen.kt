package com.kumaresan.missionalarm.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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

private data class SupportOptionModel(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val emailSubject: String,
    val isBugReport: Boolean = false
)

@Composable
fun ContactUsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val appVersion = remember { ExternalIntentHelper.getAppVersionName(context) }
    val emailConfigured = DeveloperConfig.isSupportEmailConfigured
    val supportEmail = DeveloperConfig.SUPPORT_EMAIL

    val supportOptions = remember {
        listOf(
            SupportOptionModel(
                icon = Icons.Outlined.BugReport,
                title = "Report a Bug",
                description = "Experiencing an issue with alarms or missions? Let me know.",
                emailSubject = "AlarmDuty — Bug Report",
                isBugReport = true
            ),
            SupportOptionModel(
                icon = Icons.Outlined.Lightbulb,
                title = "Suggest a Feature",
                description = "Have an idea to make AlarmDuty better?",
                emailSubject = "AlarmDuty — Feature Request"
            ),
            SupportOptionModel(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "General Feedback",
                description = "Share your experience or ask a question.",
                emailSubject = "AlarmDuty — General Feedback"
            )
        )
    }

    IndustrialSubScreenScaffold(
        title = "Contact Us",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "contact_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Contact Us",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MissionColors.TextPrimary
                    )
                    Text(
                        text = "Have a question, suggestion or issue? I'd love to hear from you.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MissionColors.TextSecondary
                    )
                }
            }

            if (!emailConfigured) {
                item(key = "email_unconfigured_notice") {
                    TactileCard(
                        isActive = false,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MissionColors.AmberWarning,
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "SUPPORT EMAIL NOT CONFIGURED YET",
                                    style = MissionTypography.SectionLabel,
                                    color = MissionColors.AmberWarning
                                )
                                Text(
                                    text = "Direct email actions are disabled until a support address is configured. You can reach out directly via any of the social channels below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            item(key = "email_section_label") {
                Text(
                    text = "EMAIL SUPPORT",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            items(
                items = supportOptions,
                key = { it.title }
            ) { option ->
                SupportOptionCard(
                    option = option,
                    enabled = emailConfigured,
                    onClick = {
                        val targetEmail = supportEmail?.takeIf { it.isNotBlank() } ?: return@SupportOptionCard
                        val body = if (option.isBugReport) {
                            buildBugReportTemplate(appVersion)
                        } else {
                            "Hi Kumaresan,\n\n"
                        }
                        ExternalIntentHelper.openSupportEmail(
                            context = context,
                            email = targetEmail,
                            subject = option.emailSubject,
                            body = body
                        )
                    }
                )
            }

            item(key = "social_alt_label") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "REACH OUT VIA SOCIAL CHANNELS",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(
                items = DeveloperConfig.socialLinks,
                key = { "contact_${it.id}" }
            ) { platform ->
                SocialPlatformCard(
                    platform = platform,
                    onClick = { ExternalIntentHelper.openExternalUrl(context, platform.url) }
                )
            }
        }
    }
}

@Composable
private fun SupportOptionCard(
    option: SupportOptionModel,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.58f)
            .clip(shape)
            .background(MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (enabled) MissionColors.ElectricLimeGlow else MissionColors.SurfaceElevatedHigh
                )
                .border(
                    1.dp,
                    if (enabled) MissionColors.ElectricLime.copy(alpha = 0.35f) else MissionColors.BorderHairline,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = if (enabled) MissionColors.ElectricLime else MissionColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MissionColors.TextPrimary
                )
                if (!enabled) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MissionColors.CanvasObsidian)
                            .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PENDING",
                            style = MissionTypography.HardwareBadge.copy(fontSize = 9.sp),
                            color = MissionColors.TextMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = option.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary
            )
        }

        if (enabled) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Compose email",
                tint = MissionColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun buildBugReportTemplate(appVersion: String): String {
    return buildString {
        appendLine("Please review and edit the details below before sending:")
        appendLine()
        appendLine("App Version: $appVersion")
        appendLine("Android Version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Device Manufacturer: ${Build.MANUFACTURER}")
        appendLine("Device Model: ${Build.MODEL}")
        appendLine()
        appendLine("Description of the issue:")
        appendLine("- ")
        appendLine()
        appendLine("Steps to reproduce the issue:")
        appendLine("1. ")
    }
}
