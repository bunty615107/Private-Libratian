package com.privatelibrarian.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.privatelibrarian.app.data.preferences.UserPreferences
import com.privatelibrarian.app.ui.navigation.PrivateLibrarianAppRoot
import com.privatelibrarian.app.ui.theme.PrivateLibrarianTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val preferences = (application as PrivateLibrarianApp).container.userPreferences

        setContent {
            val themeModeName by preferences.darkThemeMode.collectAsState(
                initial = UserPreferences.ThemeMode.SYSTEM.name
            )
            val darkTheme = when (themeModeName) {
                UserPreferences.ThemeMode.DARK.name -> true
                UserPreferences.ThemeMode.LIGHT.name -> false
                else -> isSystemInDarkTheme()
            }

            PrivateLibrarianTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PrivateLibrarianAppRoot()
                }
            }
        }
    }
}
