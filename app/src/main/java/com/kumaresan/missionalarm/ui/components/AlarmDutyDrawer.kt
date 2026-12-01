package com.kumaresan.missionalarm.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumaresan.missionalarm.config.DeveloperConfig
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

enum class DrawerDestination {
    MY_ALARMS,
    SETTINGS,
    ALARM_RELIABILITY,
    WAKE_STREAK,
    CONTACT_US,
    ABOUT_DEVELOPER,
    PRIVACY_POLICY,
    SHARE_APP,
    RATE_APP,
    ABOUT_ALARMDUTY
}

private data class DrawerNavItemModel(
    val destination: DrawerDestination,
    val label: String,
    val icon: ImageVector,
    val badgeText: String? = null
)

@Composable
fun AlarmDutyDrawerSheet(
    selectedDestination: DrawerDestination,
    appVersionName: String,
    streakCount: Int,
    allPermissionsHealthy: Boolean,
    onSelectDestination: (DrawerDestination) -> Unit
) {
    val generalItems = remember(streakCount, allPermissionsHealthy) {
        listOf(
            DrawerNavItemModel(
                destination = DrawerDestination.MY_ALARMS,
                label = "My Alarms",
                icon = Icons.Outlined.Alarm
            ),
            DrawerNavItemModel(
                destination = DrawerDestination.SETTINGS,
                label = "Settings",
                icon = Icons.Outlined.Settings
            ),
            DrawerNavItemModel(
                destination = DrawerDestination.ALARM_RELIABILITY,
                label = "Alarm Reliability",
                icon = Icons.Outlined.VerifiedUser,
                badgeText = if (allPermissionsHealthy) "OK" else "CHECK"
            ),
            DrawerNavItemModel(
                destination = DrawerDestination.WAKE_STREAK,
                label = "Wake-up Streak",
                icon = Icons.Outlined.LocalFireDepartment,
                badgeText = streakCount.coerceAtLeast(0).toString()
            )
        )
    }

    val supportItems = remember {
        buildList {
            add(
                DrawerNavItemModel(
                    destination = DrawerDestination.CONTACT_US,
                    label = "Contact Us",
                    icon = Icons.Outlined.MailOutline
                )
            )
            add(
                DrawerNavItemModel(
                    destination = DrawerDestination.ABOUT_DEVELOPER,
                    label = "About the Developer",
                    icon = Icons.Outlined.PersonOutline
                )
            )
            add(
                DrawerNavItemModel(
                    destination = DrawerDestination.PRIVACY_POLICY,
                    label = "Privacy Policy",
                    icon = Icons.Outlined.Policy
                )
            )
            add(
                DrawerNavItemModel(
                    destination = DrawerDestination.SHARE_APP,
                    label = "Share App",
                    icon = Icons.Outlined.Share
                )
            )
            if (DeveloperConfig.isPlayStoreConfigured) {
                add(
                    DrawerNavItemModel(
                        destination = DrawerDestination.RATE_APP,
                        label = "Rate App",
                        icon = Icons.Outlined.StarOutline
                    )
                )
            }
            add(
                DrawerNavItemModel(
                    destination = DrawerDestination.ABOUT_ALARMDUTY,
                    label = "About AlarmDuty",
                    icon = Icons.Outlined.Info
                )
            )
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = MissionColors.CanvasObsidian,
        drawerContentColor = MissionColors.TextPrimary,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .widthIn(min = 270.dp, max = 324.dp)
            .border(width = 1.dp, color = MissionColors.BorderHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Drawer Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlarmDutyLogo(modifier = Modifier.size(42.dp))
                    Spacer(modifier = Modifier.width(12.dp))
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
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DeveloperConfig.APP_TAGLINE,
                            style = MissionTypography.SectionLabel.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.1.sp
                            ),
                            color = MissionColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.dp, color = MissionColors.BorderHairline)
                Spacer(modifier = Modifier.height(14.dp))

                // General Section
                DrawerSectionLabel("GENERAL")
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    generalItems.forEach { item ->
                        DrawerNavItem(
                            item = item,
                            selected = item.destination == selectedDestination,
                            badgeAlert = item.destination == DrawerDestination.ALARM_RELIABILITY && !allPermissionsHealthy,
                            onClick = { onSelectDestination(item.destination) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 1.dp, color = MissionColors.BorderHairline)
                Spacer(modifier = Modifier.height(14.dp))

                // Support & Information Section
                DrawerSectionLabel("SUPPORT & INFORMATION")
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    supportItems.forEach { item ->
                        DrawerNavItem(
                            item = item,
                            selected = item.destination == selectedDestination,
                            badgeAlert = false,
                            onClick = { onSelectDestination(item.destination) }
                        )
                    }
                }
            }

            // Drawer Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                HorizontalDivider(thickness = 1.dp, color = MissionColors.BorderHairline)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MissionColors.SurfaceElevated)
                        .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MissionColors.ElectricLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "100% OFFLINE · ZERO ADS",
                        style = MissionTypography.SectionLabel.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.9.sp
                        ),
                        color = MissionColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Version $appVersionName",
                        style = MissionTypography.HardwareBadge.copy(fontSize = 11.sp),
                        color = MissionColors.TextSecondary
                    )
                    Text(
                        text = "Made in India \uD83C\uDDEE\uD83C\uDDF3",
                        style = MissionTypography.HardwareBadge.copy(fontSize = 11.sp),
                        color = MissionColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MissionTypography.SectionLabel.copy(fontSize = 10.sp),
        color = MissionColors.TextMuted,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun DrawerNavItem(
    item: DrawerNavItemModel,
    selected: Boolean,
    badgeAlert: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "drawerItemScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MissionColors.ElectricLime.copy(alpha = 0.12f)
            isPressed -> MissionColors.SurfaceElevatedHigh
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "drawerItemBg"
    )

    val itemShape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(itemShape)
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier.border(
                        1.dp,
                        MissionColors.ElectricLime.copy(alpha = 0.35f),
                        itemShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Small lime selection indicator
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(if (selected) MissionColors.ElectricLime else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (selected) MissionColors.ElectricLime else MissionColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) MissionColors.TextPrimary else MissionColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (item.badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            val badgeTint = when {
                badgeAlert -> MissionColors.AmberWarning
                selected -> MissionColors.ElectricLime
                else -> MissionColors.TextSecondary
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MissionColors.SurfaceElevated)
                    .border(
                        1.dp,
                        if (badgeAlert) MissionColors.AmberWarning.copy(alpha = 0.45f) else MissionColors.BorderHairline,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = item.badgeText,
                    style = MissionTypography.HardwareBadge.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = badgeTint
                )
            }
        }
    }
}
