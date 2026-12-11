package com.example.finalprojectgroup4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.finalprojectgroup4.navigation.AppNavigation
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme

/**
 * The app's only Activity: applies the theme and shows AppNavigation.
 *
 * Kind: class extending ComponentActivity. Owner: Track A (Sébastien).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // system splash while the app starts (must run before super.onCreate)
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinalProjectGroup4Theme {
                AppNavigation()
            }
        }
    }
}
