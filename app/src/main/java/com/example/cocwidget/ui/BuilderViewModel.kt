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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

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
            updateWidget()
        }
    }

    fun removeUpgrade(id: String) {
        viewModelScope.launch {
            repository.removeUpgrade(id)
            updateWidget()
        }
    }

    fun importJson(json: String) {
        viewModelScope.launch {
            repository.importJson(json)
            updateWidget()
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
        val intent = android.content.Intent(context, com.example.cocwidget.widget.BuilderWidget::class.java)
        intent.action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
        val ids = android.appwidget.AppWidgetManager.getInstance(context)
            .getAppWidgetIds(android.content.ComponentName(context, com.example.cocwidget.widget.BuilderWidget::class.java))
        intent.putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(intent)
    }
}
