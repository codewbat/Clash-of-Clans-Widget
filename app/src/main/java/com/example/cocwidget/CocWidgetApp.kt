package com.example.cocwidget

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CocWidgetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // DISABLED: Starting foreground service from Application.onCreate() causes crash on Android 12+
        // The service will be started when needed instead
        // com.example.cocwidget.service.WidgetSyncService.start(this)
    }
}
