package com.kumaresan.missionalarm

import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.kumaresan.missionalarm.alarm.AlarmRingService
import com.kumaresan.missionalarm.ui.navigation.MissionAlarmNavHost
import com.kumaresan.missionalarm.ui.screens.AlarmDutySplashScreen
import com.kumaresan.missionalarm.ui.screens.AlarmDutySplashTiming
import com.kumaresan.missionalarm.ui.screens.shouldPlayColdSplash
import com.kumaresan.missionalarm.ui.theme.MissionAlarmTheme
import com.kumaresan.missionalarm.ui.theme.MissionColors

class MainActivity : ComponentActivity() {

    private var showSplash by mutableStateOf(false)
    private var systemSplashExited by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val animatorScale = runCatching {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)

        val shouldPlay = shouldPlayColdSplash(
            isFreshLaunch = savedInstanceState == null,
            hasShownColdStartSplash = hasShownColdStartSplash,
            isAlarmCurrentlyRinging = AlarmRingService.isCurrentlyRinging(),
            animatorDurationScale = animatorScale
        )

        showSplash = shouldPlay
        if (!shouldPlay) {
            hasShownColdStartSplash = true
            systemSplashExited = true
        } else if (AlarmDutySplashTiming.SYSTEM_ICON_HOLD_MS > 0L) {
            val splashStartUptime = SystemClock.uptimeMillis()
            splashScreen.setKeepOnScreenCondition {
                SystemClock.uptimeMillis() - splashStartUptime < AlarmDutySplashTiming.SYSTEM_ICON_HOLD_MS
            }
        }

        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            val fadeMs = AlarmDutySplashTiming.SYSTEM_EXIT_FADE_MS
            if (!showSplash || fadeMs <= 0L) {
                splashViewProvider.remove()
                systemSplashExited = true
            } else {
                runCatching {
                    splashViewProvider.iconView.animate()
                        .alpha(0f)
                        .scaleX(0.94f)
                        .scaleY(0.94f)
                        .setDuration(fadeMs)
                        .withEndAction {
                            splashViewProvider.remove()
                            systemSplashExited = true
                        }
                        .start()
                }.onFailure {
                    splashViewProvider.remove()
                    systemSplashExited = true
                }
            }
        }

        val container = (applicationContext as MissionAlarmApp).container
        setContent {
            MissionAlarmTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MissionColors.CanvasObsidian)
                ) {
                    AnimatedContent(
                        targetState = showSplash,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(220))
                        },
                        label = "alarmDutySplashTransition"
                    ) { isShowingSplash ->
                        if (isShowingSplash) {
                            AlarmDutySplashScreen(
                                systemSplashExited = systemSplashExited,
                                animatorDurationScale = animatorScale,
                                onSplashComplete = {
                                    hasShownColdStartSplash = true
                                    showSplash = false
                                }
                            )
                        } else {
                            MissionAlarmNavHost(container = container)
                        }
                    }
                }
            }
        }
    }

    private companion object {
        var hasShownColdStartSplash: Boolean = false
    }
}
