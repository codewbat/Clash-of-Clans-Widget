package com.example.cocwidget.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.UpgradeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import androidx.glance.appwidget.updateAll
import com.example.cocwidget.widget.BuilderWidget
import com.example.cocwidget.service.WidgetSyncService
import com.example.cocwidget.receiver.WidgetUpdateReceiver
import android.content.Intent

@HiltViewModel
class BuilderViewModel @Inject constructor(
    private val repository: UpgradeRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    val upgrades: StateFlow<List<UpgradeItem>> = repository.upgrades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeBuilderCount: StateFlow<Int> = repository.homeBuilderCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val builderBaseBuilderCount: StateFlow<Int> = repository.builderBaseBuilderCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    val villageJson: StateFlow<String> = repository.villageJson
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _currentTime = MutableStateFlow(System.currentTimeMillis())
    val currentTime: StateFlow<Long> = _currentTime

    init {
        startTimer()
        observeDataChanges()
        WidgetSyncService.start(context)
    }

    private fun observeDataChanges() {
        viewModelScope.launch {
            repository.upgrades.collect {
                updateWidget()
            }
        }
    }

    private fun startTimer() {
        viewModelScope.launch {
            while (isActive) {
                _currentTime.value = System.currentTimeMillis()
                delay(1000)
            }
        }
    }

    fun addUpgrade(upgrade: UpgradeItem) {
        viewModelScope.launch {
            repository.addUpgrade(upgrade)
        }
    }

    fun removeUpgrade(id: String) {
        viewModelScope.launch {
            repository.removeUpgrade(id)
        }
    }

    fun importJson(json: String) {
        viewModelScope.launch {
            repository.importJson(json)
            val intent = Intent(context, WidgetUpdateReceiver::class.java).apply {
                action = WidgetUpdateReceiver.ACTION_SYNC_COMPLETE
            }
            context.sendBroadcast(intent)
        }
    }

    fun updateHomeBuilderCount(count: Int) {
        viewModelScope.launch {
            repository.updateHomeBuilderCount(count)
        }
    }

    fun updateBuilderBaseBuilderCount(count: Int) {
        viewModelScope.launch {
            repository.updateBuilderBaseBuilderCount(count)
        }
    }

    fun saveVillageJson(json: String) {
        viewModelScope.launch {
            repository.saveVillageJson(json)
        }
    }

    private fun updateWidget() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    android.util.Log.d("BuilderViewModel", "Starting widget update...")
                    
                    // Ensure DataStore writes are complete
                    delay(100)
                    
                    // Update widget on main thread
                    withContext(Dispatchers.Main) {
                        BuilderWidget().updateAll(context)
                    }
                    
                    android.util.Log.d("BuilderViewModel", "Widget update completed successfully.")
                } catch (e: Exception) {
                    android.util.Log.e("BuilderViewModel", "Widget update failed", e)
                    e.printStackTrace()
                    
                    // Retry once after a short delay
                    delay(500)
                    try {
                        withContext(Dispatchers.Main) {
                            BuilderWidget().updateAll(context)
                        }
                        android.util.Log.d("BuilderViewModel", "Widget update succeeded on retry.")
                    } catch (retryE: Exception) {
                        android.util.Log.e("BuilderViewModel", "Widget update retry also failed", retryE)
                    }
                }
            }
        }
    }
}
