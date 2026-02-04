package com.example.cocwidget

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CocWidgetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.example.cocwidget.service.WidgetSyncService.start(this)
    }
}
