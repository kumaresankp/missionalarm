package com.kumaresan.missionalarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kumaresan.missionalarm.ui.navigation.MissionAlarmNavHost
import com.kumaresan.missionalarm.ui.theme.MissionAlarmTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (applicationContext as MissionAlarmApp).container
        setContent {
            MissionAlarmTheme {
                MissionAlarmNavHost(container = container)
            }
        }
    }
}
