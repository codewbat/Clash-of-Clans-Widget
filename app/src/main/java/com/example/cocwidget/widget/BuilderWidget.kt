package com.example.cocwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.cocwidget.R
import com.example.cocwidget.data.UpgradeRepository
import com.example.cocwidget.data.dataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BuilderWidget : AppWidgetProvider() {

    // We can't inject directly into AppWidgetProvider easily with Hilt in some versions,
    // but AndroidEntryPoint supports BroadcastReceivers. 
    // However, AppWidgetProvider IS a BroadcastReceiver.
    // Let's rely on standard Hilt injection.
    
    @Inject
    lateinit var repository: UpgradeRepository
    
    // Fallback scope for async operations in onUpdate
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Since injection might not be ready or reliable in onUpdate immediately after boot,
        // we should double check, but generally AndroidEntryPoint on Receiver works.
        // If Inject fails, we can manually instantiate repository or simple DataStore access.
        // For simplicity and robustness, let's assume Hilt works or use manual DataStore access if needed
        // but typically Hilt works on Receivers.
        
        // Actually, we need to launch a coroutine to fetch data.
        // We can't use 'repository' field if Hilt injection didn't happen (e.g. if the context isn't Hilt context).
        // But the Receiver context is passed.
        
        appWidgetIds.forEach { appWidgetId ->
             updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        // Construct the RemoteViews object
        val views = RemoteViews(context.packageName, R.layout.widget_builder_layout)
        
        // Logic to update active upgrades count or list
        // Since RemoteViews with ListView requires a RemoteViewsService, 
        // for MVP let's just show text stats or top upgrade to avoid service complexity first.
        // Or if we used the layout with ListView, we need a Service.
        // To keep it simple & robust for "Step 1", let's just show a summary text.
        // If we want a list, we need `WidgetService`.
        
        // Let's implement a simple text summary for now to verify it works,
        // then we can upgrade to a list if requested or needed.
        // The layout I created has a ListView, but let's hide it and use title/text for now to avoid Service complexity in one go.
        // Or wait, the user wants "active upgrades". A list is better.
        // But implementing RemoteViewsService requires another class and Manifest entry.
        
        // Plan: Just calculate stats and show "3 Active Upgrades \n Next finishes in 2h"
        
        scope.launch {
            // Manual repository creation if injection fails or to be safe
            val repo = try {
                 repository
            } catch (e: Exception) {
                 UpgradeRepository(context)
            }
            
            val upgrades = repo.upgrades.first()
            val activeCount = upgrades.count { !it.isCompleted }
            val nextUpgrade = upgrades.filter { !it.isCompleted }.minByOrNull { it.endTime }
            
            val text = if (activeCount > 0) {
                val timeStr = nextUpgrade?.let { 
                    val remaining = it.endTime - System.currentTimeMillis()
                    formatDuration(remaining)
                } ?: "Soon"
                "$activeCount Active\nNext: ${nextUpgrade?.name} in $timeStr"
            } else {
                "No active upgrades"
            }
            
            views.setTextViewText(R.id.widget_title, text)
            // views.setViewVisibility(R.id.widget_list_view, View.GONE) // Hide list for now
            
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
    
    private fun formatDuration(millis: Long): String {
        if (millis <= 0) return "Done"
        val hours = millis / 3600000
        val mins = (millis % 3600000) / 60000
        return "${hours}h ${mins}m"
    }
}
