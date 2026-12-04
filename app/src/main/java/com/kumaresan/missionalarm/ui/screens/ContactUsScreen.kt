package com.kumaresan.missionalarm.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kumaresan.missionalarm.config.DeveloperConfig
import com.kumaresan.missionalarm.ui.components.IndustrialSubScreenScaffold
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import com.kumaresan.missionalarm.util.ExternalIntentHelper
import kotlinx.coroutines.delay

private enum class SupportOptionType {
    BUG_REPORT,
    FEATURE_REQUEST,
    GENERAL_FEEDBACK
}

private data class SupportOptionModel(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val emailSubject: String,
    val type: SupportOptionType
)

@Composable
fun ContactUsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val appVersion = remember { ExternalIntentHelper.getAppVersionName(context) }
    val supportEmail = DeveloperConfig.SUPPORT_EMAIL
    var copiedJustNow by remember { mutableStateOf(false) }

    LaunchedEffect(copiedJustNow) {
        if (copiedJustNow) {
            delay(2_000L)
            copiedJustNow = false
        }
    }

    val supportOptions = remember {
        listOf(
            SupportOptionModel(
                icon = Icons.Outlined.BugReport,
                title = "Report a Bug",
                description = "Experiencing an issue with alarms or missions? Let me know.",
                emailSubject = "AlarmDuty — Bug Report",
                type = SupportOptionType.BUG_REPORT
            ),
            SupportOptionModel(
                icon = Icons.Outlined.Lightbulb,
                title = "Suggest a Feature",
                description = "Have an idea to make AlarmDuty better?",
                emailSubject = "AlarmDuty — Feature Request",
                type = SupportOptionType.FEATURE_REQUEST
            ),
            SupportOptionModel(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "General Feedback",
                description = "Share your experience or ask a question.",
                emailSubject = "AlarmDuty — General Feedback",
                type = SupportOptionType.GENERAL_FEEDBACK
            )
        )
    }

    IndustrialSubScreenScaffold(
        title = "Contact Us",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "contact_intro") {
                Text(
                    text = "Have a question, suggestion, or issue? I'd love to hear from you.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "developer_support_email_card") {
                DeveloperSupportEmailCard(
                    email = supportEmail,
                    copiedJustNow = copiedJustNow,
                    onOpenEmail = {
                        ExternalIntentHelper.openSupportEmail(
                            context = context,
                            email = supportEmail,
                            subject = "AlarmDuty — Support",
                            body = ""
                        )
                    },
                    onCopyEmail = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Developer Support Email", supportEmail))
                        copiedJustNow = true
                        Toast.makeText(context, "Email copied to clipboard", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            item(key = "email_section_label") {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Email Support",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(
                items = supportOptions,
                key = { it.title }
            ) { option ->
                SupportOptionCard(
                    option = option,
                    onClick = {
                        val body = when (option.type) {
                            SupportOptionType.BUG_REPORT -> buildBugReportTemplate(appVersion)
                            SupportOptionType.FEATURE_REQUEST -> buildFeatureRequestTemplate()
                            SupportOptionType.GENERAL_FEEDBACK -> ""
                        }
                        ExternalIntentHelper.openSupportEmail(
                            context = context,
                            email = supportEmail,
                            subject = option.emailSubject,
                            body = body
                        )
                    }
                )
            }

            item(key = "social_alt_label") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Connect with Me",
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
private fun DeveloperSupportEmailCard(
    email: String,
    copiedJustNow: Boolean,
    onOpenEmail: () -> Unit,
    onCopyEmail: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, shape)
            .clickable(role = Role.Button, onClick = onOpenEmail)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MissionColors.ElectricLimeGlow)
                .border(1.dp, MissionColors.ElectricLime.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MailOutline,
                contentDescription = null,
                tint = MissionColors.ElectricLime,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Developer Support",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MissionColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = email,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.ElectricLime,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MissionColors.CanvasObsidian)
                .border(
                    1.dp,
                    if (copiedJustNow) MissionColors.ElectricLime.copy(alpha = 0.55f) else MissionColors.BorderHairline,
                    RoundedCornerShape(10.dp)
                )
                .clickable(role = Role.Button, onClick = onCopyEmail)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (copiedJustNow) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = if (copiedJustNow) "Copied" else "Copy email",
                tint = if (copiedJustNow) MissionColors.ElectricLime else MissionColors.TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (copiedJustNow) "Copied" else "Copy",
                style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.SemiBold),
                color = if (copiedJustNow) MissionColors.ElectricLime else MissionColors.TextPrimary
            )
        }
    }
}

@Composable
private fun SupportOptionCard(
    option: SupportOptionModel,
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
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MissionColors.ElectricLimeGlow)
                .border(
                    1.dp,
                    MissionColors.ElectricLime.copy(alpha = 0.35f),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = MissionColors.ElectricLime,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MissionColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = option.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Compose email",
            tint = MissionColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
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
        appendLine("Issue description:")
        appendLine("- ")
        appendLine()
        appendLine("Steps to reproduce:")
        appendLine("1. ")
    }
}

private fun buildFeatureRequestTemplate(): String {
    return buildString {
        appendLine("Feature idea:")
        appendLine("- ")
        appendLine()
        appendLine("How it would help:")
        appendLine("- ")
    }
}
