package com.example.cocwidget.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import com.example.cocwidget.service.WidgetSyncService
import kotlinx.coroutines.launch

class BuilderWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BuilderWidget()
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main + kotlinx.coroutines.SupervisorJob())

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSyncService.start(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetSyncService.start(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        try {
            WidgetSyncService.stop(context)
        } catch (e: Exception) {
            android.util.Log.e("BuilderWidgetReceiver", "Failed to stop sync service", e)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val repo = dagger.hilt.android.EntryPointAccessors.fromApplication(
            context.applicationContext,
            com.example.cocwidget.data.WidgetConfigRepository.EntryPoint::class.java
        ).widgetConfigRepository()

        scope.launch {
            appWidgetIds.forEach { id ->
                repo.removeWidgetConfig(id)
            }
            BuilderWidget.invalidateCache(context)
        }
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        WidgetSyncService.start(context)
        
        // Force update on theme/config change to fix "countdown stop"
        if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            scope.launch {
                // Wait for the system to settle the new theme before recalculating Chronometer
                kotlinx.coroutines.delay(500)
                try {
                    // Refresh UI instantly on theme change
                    val widgetManagerEntryPoint = dagger.hilt.android.EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        com.example.cocwidget.service.WidgetManager.WidgetManagerEntryPoint::class.java
                    )
                    widgetManagerEntryPoint.widgetManager().updateWidget(immediate = true)
                } catch (e: Exception) {
                    android.util.Log.e("BuilderWidgetReceiver", "Theme update failed", e)
                }
            }
        }
    }
}
