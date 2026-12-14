package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.ui.CoincheckScreen
import com.example.ui.theme.CoincheckTheme
import com.example.ui.theme.White

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = White.toArgb(),
                darkScrim = White.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = White.toArgb(),
                darkScrim = White.toArgb()
            )
        )
        setContent {
            CoincheckTheme {
                CoincheckScreen()
            }
        }
    }
}
