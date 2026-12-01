package com.kumaresan.missionalarm.config

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.kumaresan.missionalarm.R

data class SocialPlatformLink(
    val id: String,
    val platformName: String,
    val displayName: String,
    val subtitle: String,
    val url: String,
    @DrawableRes val iconRes: Int,
    val brandColor: Color
)

/**
 * Centralized branding, developer profile, social links, and support configuration.
 * Optional release fields remain null until configured before publishing.
 */
object DeveloperConfig {
    const val APP_NAME = "AlarmDuty"
    const val APP_TAGLINE = "SOLVE. WAKE. CONQUER."

    const val DEVELOPER_NAME = "Kumaresan K P"
    const val DEVELOPER_INITIAL = "K"
    const val DEVELOPER_DESIGNATION = "Software Developer & Tech Content Creator"
    const val DEVELOPER_BIO =
        "Passionate about software development, technology and building innovative applications that solve everyday problems."
    const val DEVELOPER_LOCATION = "India"

    const val YOUTUBE_URL = "https://youtube.com/@kumaresankp"
    const val INSTAGRAM_URL = "https://instagram.com/codewithkumaresan"
    const val WHATSAPP_CHANNEL_URL = "https://whatsapp.com/channel/0029VakxaiMKbYMNkmAmGW0S"
    const val GITHUB_URL = "https://github.com/kumaresankp"
    const val LINKEDIN_URL = "https://linkedin.com/in/kumaresankp21"
    const val X_URL = "https://x.com/kumaresankp21"

    // Release configuration (leave null until officially configured)
    val SUPPORT_EMAIL: String? = null
    val PLAY_STORE_URL: String? = null
    val PRIVACY_POLICY_URL: String? = null

    val isSupportEmailConfigured: Boolean
        get() = !SUPPORT_EMAIL.isNullOrBlank()

    val isPlayStoreConfigured: Boolean
        get() = !PLAY_STORE_URL.isNullOrBlank()

    val isPublicPrivacyPolicyConfigured: Boolean
        get() = !PRIVACY_POLICY_URL.isNullOrBlank()

    val socialLinks: List<SocialPlatformLink> = listOf(
        SocialPlatformLink(
            id = "youtube",
            platformName = "YouTube",
            displayName = "Programming with Kumaresan · @kumaresankp",
            subtitle = "Programming tutorials, technology and software development.",
            url = YOUTUBE_URL,
            iconRes = R.drawable.ic_brand_youtube,
            brandColor = Color(0xFFFF0000)
        ),
        SocialPlatformLink(
            id = "instagram",
            platformName = "Instagram",
            displayName = "@codewithkumaresan",
            subtitle = "Tech content, coding tips and updates.",
            url = INSTAGRAM_URL,
            iconRes = R.drawable.ic_brand_instagram,
            brandColor = Color(0xFFE1306C)
        ),
        SocialPlatformLink(
            id = "whatsapp",
            platformName = "WhatsApp Channel",
            displayName = "WhatsApp Channel",
            subtitle = "Join my community and get the latest updates.",
            url = WHATSAPP_CHANNEL_URL,
            iconRes = R.drawable.ic_brand_whatsapp,
            brandColor = Color(0xFF25D366)
        ),
        SocialPlatformLink(
            id = "github",
            platformName = "GitHub",
            displayName = "@kumaresankp",
            subtitle = "Explore my projects and open-source contributions.",
            url = GITHUB_URL,
            iconRes = R.drawable.ic_brand_github,
            brandColor = Color(0xFFF4F7F5)
        ),
        SocialPlatformLink(
            id = "linkedin",
            platformName = "LinkedIn",
            displayName = "Kumaresan KP",
            subtitle = "Connect with me professionally.",
            url = LINKEDIN_URL,
            iconRes = R.drawable.ic_brand_linkedin,
            brandColor = Color(0xFF0A66C2)
        ),
        SocialPlatformLink(
            id = "x",
            platformName = "X (Twitter)",
            displayName = "@kumaresankp21",
            subtitle = "Technology, development and personal updates.",
            url = X_URL,
            iconRes = R.drawable.ic_brand_x,
            brandColor = Color(0xFFF4F7F5)
        )
    )
}
