package com.kumaresan.missionalarm.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.config.DeveloperConfig
import com.kumaresan.missionalarm.config.SocialPlatformLink
import com.kumaresan.missionalarm.ui.components.IndustrialSubScreenScaffold
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography
import com.kumaresan.missionalarm.util.ExternalIntentHelper

@Composable
fun AboutDeveloperScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    IndustrialSubScreenScaffold(
        title = "About the Developer",
        onNavigateBack = onNavigateBack
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "profile_header") {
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
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(MissionColors.CanvasObsidian)
                                .border(2.dp, MissionColors.ElectricLime, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = DeveloperConfig.DEVELOPER_INITIAL,
                                style = MissionTypography.ClockCard.copy(
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = MissionColors.ElectricLime
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = DeveloperConfig.DEVELOPER_NAME,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MissionColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = DeveloperConfig.DEVELOPER_DESIGNATION,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MissionColors.ElectricLime,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = DeveloperConfig.DEVELOPER_BIO,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MissionColors.CanvasObsidian)
                                .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MissionColors.ElectricLime,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = DeveloperConfig.DEVELOPER_LOCATION.uppercase(),
                                style = MissionTypography.HardwareBadge.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MissionColors.TextPrimary
                            )
                        }
                    }
                }
            }

            item(key = "connect_heading") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Connect with Me",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "developer_email_card") {
                val shape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MissionColors.SurfaceElevated)
                        .border(1.dp, MissionColors.BorderHairline, shape)
                        .clickable(role = Role.Button) {
                            ExternalIntentHelper.openSupportEmail(
                                context = context,
                                email = DeveloperConfig.SUPPORT_EMAIL,
                                subject = "AlarmDuty — Support",
                                body = ""
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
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
                        Text(
                            text = DeveloperConfig.SUPPORT_EMAIL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionColors.ElectricLime,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Send email",
                        tint = MissionColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            items(
                items = DeveloperConfig.socialLinks,
                key = { it.id }
            ) { platform ->
                SocialPlatformCard(
                    platform = platform,
                    onClick = { ExternalIntentHelper.openExternalUrl(context, platform.url) }
                )
            }

            item(key = "developer_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(thickness = 1.dp, color = MissionColors.BorderHairline)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "DESIGNED & DEVELOPED IN INDIA \uD83C\uDDEE\uD83C\uDDF3",
                        style = MissionTypography.SectionLabel.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp
                        ),
                        color = MissionColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Building technology with purpose.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MissionColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun SocialPlatformCard(
    platform: SocialPlatformLink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "socialCardScale"
    )
    val cardShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(if (isPressed) MissionColors.SurfaceElevatedHigh else MissionColors.SurfaceElevated)
            .border(1.dp, MissionColors.BorderHairline, cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(platform.brandColor.copy(alpha = 0.14f))
                .border(
                    1.dp,
                    platform.brandColor.copy(alpha = 0.35f),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = platform.iconRes),
                contentDescription = platform.platformName,
                tint = platform.brandColor,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = platform.platformName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MissionColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = platform.displayName,
                style = MissionTypography.HardwareBadge.copy(fontSize = 11.sp),
                color = MissionColors.ElectricLime,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = platform.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open ${platform.platformName}",
            tint = MissionColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
