package com.kumaresan.missionalarm.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.kumaresan.missionalarm.config.DeveloperConfig

object ExternalIntentHelper {

    fun getAppVersionName(context: Context): String {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    fun openExternalUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(
                context,
                "No app or browser available to open this link.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openSupportEmail(
        context: Context,
        email: String,
        subject: String,
        body: String
    ) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(email)}")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Send via Email").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            Toast.makeText(
                context,
                "No email application installed on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun shareApp(context: Context) {
        val baseMessage = buildString {
            append("Wake up with AlarmDuty — a mission-based alarm clock with math, memory and interactive challenges. No ads. No accounts. Fully offline.")
            append("\n\nSolve. Wake. Conquer.")
            DeveloperConfig.PLAY_STORE_URL?.takeIf { it.isNotBlank() }?.let { storeUrl ->
                append("\n\n")
                append(storeUrl)
            }
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, DeveloperConfig.APP_NAME)
            putExtra(Intent.EXTRA_TEXT, baseMessage)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(sendIntent, "Share ${DeveloperConfig.APP_NAME}").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            Toast.makeText(
                context,
                "No sharing app available on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openPlayStoreListing(context: Context) {
        val storeUrl = DeveloperConfig.PLAY_STORE_URL?.takeIf { it.isNotBlank() } ?: return
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(marketIntent)
        }.onFailure {
            openExternalUrl(context, storeUrl)
        }
    }
}
