package com.example.cocwidget.service

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.cocwidget.data.SharedDataManager
import com.example.cocwidget.data.UpgradeRepository
import com.example.cocwidget.widget.BuilderWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sharedDataManager: SharedDataManager,
    private val repository: UpgradeRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isUpdating = false
    
    init {
        startListeningForDataChanges()
    }
    
    private fun startListeningForDataChanges() {
        scope.launch {
            sharedDataManager.widgetDataFlow.collect { data ->
                android.util.Log.d("WidgetManager", "Data changed via SharedDataManager, triggering update. Items: ${data.size}")
                data.forEach { 
                    android.util.Log.d("WidgetManager", " -> [${it.village}] ${it.name} Lvl ${it.targetLevel}")
                }
                updateWidget(immediate = true)
            }
        }
    }
    
    fun updateWidget(immediate: Boolean = false) {
        if (isUpdating) {
             android.util.Log.d("WidgetManager", "Update throttled (isUpdating=true)")
             return
        }
        
        scope.launch {
            isUpdating = true
            try {
                android.util.Log.d("WidgetManager", "updateWidget triggered (immediate=$immediate)")
                
                // Small delay if not immediate
                if (!immediate) {
                    delay(100)
                }
                
                // Robust Update Logic leveraging explicit instance finding and state forcing
                val manager = androidx.glance.appwidget.GlanceAppWidgetManager(context)
                val widget = BuilderWidget()
                val glanceIds = manager.getGlanceIds(widget.javaClass)
                
                android.util.Log.d("WidgetManager", "Found ${glanceIds.size} active widget instances.")
                
                if (glanceIds.isEmpty()) {
                     android.util.Log.w("WidgetManager", "No active widgets found! UI will not update.")
                }

                glanceIds.forEach { glanceId ->
                    android.util.Log.d("WidgetManager", "Updating widget instance: $glanceId")
                    // Force state update to trigger recomposition
                    androidx.glance.appwidget.state.updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[androidx.datastore.preferences.core.longPreferencesKey("force_update_ts")] = System.currentTimeMillis()
                    }
                    widget.update(context, glanceId)
                }
                
                repository.updateLastWidgetUpdateTime(System.currentTimeMillis())
                android.util.Log.d("WidgetManager", "Widget update lifecycle completed.")
                
            } catch (e: Exception) {
                android.util.Log.e("WidgetManager", "Widget update failed", e)
            } finally {
                isUpdating = false
            }
        }
    }
    
    fun forceUpdate() {
        updateWidget(immediate = true)
    }
}
