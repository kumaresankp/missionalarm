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
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.config.DeveloperConfig
import com.kumaresan.missionalarm.ui.components.AlarmDutyLogo
import com.kumaresan.missionalarm.ui.components.IndustrialSubScreenScaffold
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import com.kumaresan.missionalarm.util.ExternalIntentHelper

private data class HighlightItem(
    val icon: ImageVector,
    val title: String,
    val detail: String
)

private data class AboutNavLink(
    val icon: ImageVector,
    val title: String,
    val onClick: () -> Unit
)

@Composable
fun AboutAlarmDutyScreen(
    onNavigateBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenContactUs: () -> Unit,
    onOpenAboutDeveloper: () -> Unit
) {
    val context = LocalContext.current
    val appVersion = remember { ExternalIntentHelper.getAppVersionName(context) }

    val highlights = remember {
        listOf(
            HighlightItem(
                icon = Icons.Outlined.CloudOff,
                title = "100% Offline",
                detail = "Works completely without network access."
            ),
            HighlightItem(
                icon = Icons.Outlined.Block,
                title = "Zero Advertisements",
                detail = "No ad banners, popups, or interruptions."
            ),
            HighlightItem(
                icon = Icons.Outlined.NoAccounts,
                title = "No Account Required",
                detail = "Start immediately with zero sign-up."
            ),
            HighlightItem(
                icon = Icons.Outlined.VisibilityOff,
                title = "No Tracking or Analytics",
                detail = "No telemetry or third-party trackers."
            ),
            HighlightItem(
                icon = Icons.Outlined.Bolt,
                title = "Native Android Performance",
                detail = "Built natively in Kotlin & Jetpack Compose."
            ),
            HighlightItem(
                icon = Icons.Outlined.Storage,
                title = "Local Data Storage",
                detail = "Alarms and streaks stay on your device."
            )
        )
    }

    val navLinks = remember(onOpenPrivacyPolicy, onOpenContactUs, onOpenAboutDeveloper) {
        listOf(
            AboutNavLink(Icons.Outlined.Policy, "Privacy Policy", onOpenPrivacyPolicy),
            AboutNavLink(Icons.Outlined.MailOutline, "Contact Us", onOpenContactUs),
            AboutNavLink(Icons.Outlined.PersonOutline, "About the Developer", onOpenAboutDeveloper)
        )
    }

    IndustrialSubScreenScaffold(
        title = "About AlarmDuty",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "about_hero") {
                TactileCard(
                    isActive = true,
                    accentGlowColor = MissionColors.ElectricLime,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AlarmDutyLogo(modifier = Modifier.size(84.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = MissionColors.TextPrimary)) {
                                    append("ALARM")
                                }
                                withStyle(SpanStyle(color = MissionColors.ElectricLime)) {
                                    append("DUTY")
                                }
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DeveloperConfig.APP_TAGLINE,
                            style = MissionTypography.SectionLabel.copy(
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp
                            ),
                            color = MissionColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MissionColors.CanvasObsidian)
                                .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "VERSION $appVersion",
                                style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                color = MissionColors.ElectricLime
                            )
                        }
                    }
                }
            }

            item(key = "about_description") {
                TactileCard(
                    isActive = false,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "OVERVIEW",
                            style = MissionTypography.SectionLabel,
                            color = MissionColors.TextSecondary
                        )
                        Text(
                            text = "AlarmDuty is a mission-based alarm clock designed to help you wake up through interactive brain-activation challenges instead of simply dismissing your alarm.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MissionColors.TextPrimary
                        )
                        Text(
                            text = "Built with privacy, simplicity and reliability in mind, AlarmDuty operates entirely offline without advertisements, tracking or mandatory user accounts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionColors.TextSecondary
                        )
                    }
                }
            }

            item(key = "highlights_label") {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "PRIVACY & PRODUCT HIGHLIGHTS",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(
                items = highlights.chunked(2),
                key = { row -> row.joinToString("_") { it.title } }
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { item ->
                        HighlightCard(
                            item = item,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item(key = "links_label") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MORE INFORMATION",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(
                items = navLinks,
                key = { it.title }
            ) { link ->
                val shape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MissionColors.SurfaceElevated)
                        .border(1.dp, MissionColors.BorderHairline, shape)
                        .clickable(role = Role.Button, onClick = link.onClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = link.icon,
                        contentDescription = null,
                        tint = MissionColors.ElectricLime,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = link.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MissionColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MissionColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightCard(
    item: HighlightItem,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MissionColors.ElectricLimeGlow)
                .border(1.dp, MissionColors.ElectricLime.copy(alpha = 0.3f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MissionColors.ElectricLime,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MissionColors.TextPrimary
        )
        Text(
            text = item.detail,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = MissionColors.TextSecondary
        )
    }
}
