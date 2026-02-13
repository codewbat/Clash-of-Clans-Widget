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
import kotlinx.coroutines.Job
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
    @dagger.hilt.EntryPoint
    @dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
    interface WidgetManagerEntryPoint {
        fun widgetManager(): WidgetManager
    }
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var lastUpdateJob: Job? = null
    private var isUpdating = false
    
    init {
        startListeningForDataChanges()
    }
    
    private fun startListeningForDataChanges() {
        scope.launch {
            repository.upgrades.collect { data ->
                android.util.Log.d("WidgetManager", "Repository data changed, updating SharedDataManager. Items: ${data.size}")
                sharedDataManager.updateWidgetData(data)
            }
        }

        scope.launch {
            sharedDataManager.widgetDataFlow.collect { data ->
                android.util.Log.d("WidgetManager", "Data changed via SharedDataManager, triggering update. Items: ${data.size}")
                updateWidget(immediate = true)
            }
        }
    }
    
    fun updateWidget(immediate: Boolean = false) {
        // Debounce: Cancel any pending update to prevent rapid-fire layout resets
        lastUpdateJob?.cancel()
        
        lastUpdateJob = scope.launch {
            if (!immediate) {
                delay(300) // Debounce delay
            }
            
            if (isUpdating) return@launch // Basic mutex
            isUpdating = true
            
            try {
                android.util.Log.d("WidgetManager", "updateWidget triggered (immediate=$immediate)")
                val manager = androidx.glance.appwidget.GlanceAppWidgetManager(context)
                val widget = BuilderWidget()
                val glanceIds = manager.getGlanceIds(widget.javaClass)
                
                glanceIds.forEach { glanceId ->
                    // Force state update to trigger recomposition
                    androidx.glance.appwidget.state.updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[androidx.datastore.preferences.core.longPreferencesKey("force_update_ts")] = System.currentTimeMillis()
                    }
                    widget.update(context, glanceId)
                }
                
                repository.updateLastWidgetUpdateTime(System.currentTimeMillis())
                android.util.Log.d("WidgetManager", "Widget update lifecycle completed for ${glanceIds.size} instances.")
                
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
