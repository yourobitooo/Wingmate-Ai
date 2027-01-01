package com.wingmate.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wingmate.ai.ui.WingMateApp

private val WingMateDarkColors = darkColorScheme(
    primary = Color(0xFFFF4D6D),
    secondary = Color(0xFF8B5CF6),
    background = Color(0xFF0A0A12),
    surface = Color(0xFF131320),
    surfaceVariant = Color(0xFF1B1B2D),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = WingMateDarkColors) {
                val vm: WingMateViewModel = viewModel()
                WingMateApp(vm = vm)
            }
        }
    }
}
