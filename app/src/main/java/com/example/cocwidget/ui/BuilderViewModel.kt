package com.example.cocwidget.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cocwidget.data.GameDataManager
import com.example.cocwidget.data.SharedDataManager
import com.example.cocwidget.data.UpgradeItem
import com.example.cocwidget.data.UpgradeRepository
import com.example.cocwidget.service.WidgetManager
import com.example.cocwidget.service.WidgetSyncService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BuilderViewModel @Inject constructor(
    private val repository: UpgradeRepository,
    private val sharedDataManager: SharedDataManager,
    private val widgetManager: WidgetManager,
    private val gameDataManager: GameDataManager,
    @ApplicationContext private val context: android.content.Context
) : ViewModel() {
    
    val allBuildings = gameDataManager.getAllBuildings()
    
    fun getUpgradeTime(name: String, level: Int): Int {
        return gameDataManager.getUpgradeTime(name, level)
    }

    fun getEntityById(id: Int) = gameDataManager.getEntityById(id)
    fun getNameById(id: Int) = gameDataManager.getNameById(id)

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
        WidgetSyncService.start(context)
        observeDataChanges()
    }

    private fun observeDataChanges() {
        viewModelScope.launch {
            // Reactive Data Sync: Updates to Repo -> Flow -> SharedDataManager -> WidgetManager
            upgrades.collect { upgradesList ->
                sharedDataManager.updateWidgetData(upgradesList)
                // Also trigger immediate update for responsiveness
                widgetManager.updateWidget(immediate = true)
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
            // No manual update needed; Flow handles it
        }
    }

    fun removeUpgrade(id: String) {
        viewModelScope.launch {
            repository.removeUpgrade(id)
            // No manual update needed; Flow handles it
        }
    }

    fun importJson(json: String) {
        viewModelScope.launch {
            repository.importJson(json)
            // No manual update needed; Flow handles it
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
}
