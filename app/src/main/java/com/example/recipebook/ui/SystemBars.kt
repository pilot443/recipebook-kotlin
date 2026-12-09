// Интерфейс: цвет значков статус-бара на экранах с фото под ним (светлые значки на тёмном фоне).

package com.example.recipebook.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.recipebook.ui.theme.LocalDark

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun StatusBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    val dark = LocalDark.current
    if (view.isInEditMode) return
    DisposableEffect(lightIcons, dark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !lightIcons
        onDispose { controller?.isAppearanceLightStatusBars = !dark }
    }
}
