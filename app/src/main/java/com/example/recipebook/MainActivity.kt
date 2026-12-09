// Интерфейс: Jetpack Compose, Material Design 3. Тема и «матовое стекло» читаются из DataStore до первого кадра.

package com.example.recipebook

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recipebook.ui.RecipeApp
import com.example.recipebook.ui.theme.RecipeBookTheme
import com.example.recipebook.ui.theme.isDark
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as RecipeApplication).container
        val saved = runBlocking { container.settings.settings.first() }
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(saved)
            val dark = isDark(settings.themeMode)
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }
            RecipeBookTheme(darkTheme = dark, matte = settings.matteGlass) {
                RecipeApp()
            }
        }
    }
}
