package com.dreamedge.usewhatyouhave.presentation

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.domain.usecase.ObserveThemeModeUseCase
import com.dreamedge.usewhatyouhave.presentation.navigation.UwyhNavHost
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.android.ext.android.inject

/**
 * The single activity. Edge to edge throughout — several screens (splash, scan, Surprise
 * Me) paint behind the status bar, so the system bars are transparent and their icon
 * tint follows the resolved theme.
 */
class MainActivity : AppCompatActivity() {

    private val observeThemeMode: ObserveThemeModeUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by observeThemeMode().collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(themeMode) {
                AppCompatDelegate.setDefaultNightMode(themeMode.nightMode)
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose { }
            }

            UwyhTheme(themeMode = themeMode) {
                UwyhNavHost(navController = rememberNavController())
            }
        }
    }
}
