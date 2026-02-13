package com.example.cocwidget.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedDataManager @Inject constructor() {
    private val _widgetDataFlow = MutableStateFlow<List<UpgradeItem>>(emptyList())
    val widgetDataFlow: StateFlow<List<UpgradeItem>> = _widgetDataFlow.asStateFlow()

    fun updateWidgetData(data: List<UpgradeItem>) {
        _widgetDataFlow.value = data
    }

    @dagger.hilt.EntryPoint
    @dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
    interface SharedDataManagerEntryPoint {
        fun sharedDataManager(): SharedDataManager
    }
}
