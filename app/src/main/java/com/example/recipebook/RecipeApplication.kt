package com.example.recipebook

import android.app.Application
import com.example.recipebook.data.AppContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class RecipeApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch {
            val now = container.settings.settings.first()
            container.scheduler.schedulePeriodic(now.refreshMinutes, now.wifiOnly, replace = false)
        }
    }
}
