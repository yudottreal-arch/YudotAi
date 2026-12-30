package com.yudot.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val Night = Color(0xFF080D18)
val Cyan = Color(0xFF00D9FF)
val Electric = Color(0xFF2F6BFF)

class MainActivity : ComponentActivity() {
    private val vm: DashboardViewModel by viewModels()
    override fun onStop() { super.onStop(); if (vm.state == AiState.Listening) vm.stop() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.black)
        setContent {
            MaterialTheme(darkColorScheme(primary = Cyan, secondary = Electric, background = Night, surface = Color(0xFF111A2E))) {
                Dashboard(vm)
            }
        }
    }
}
