package com.example.cocwidget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.configDataStore: DataStore<Preferences> by preferencesDataStore(name = "widget_configs")

@Singleton
class WidgetConfigRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    @dagger.hilt.EntryPoint
    @dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
    interface EntryPoint {
        fun widgetConfigRepository(): WidgetConfigRepository
    }

    fun getPlayerTagForWidget(appWidgetId: Int): Flow<String?> {
        val key = stringPreferencesKey("widget_$appWidgetId")
        return context.configDataStore.data.map { preferences ->
            preferences[key]
        }
    }

    suspend fun savePlayerTagForWidget(appWidgetId: Int, playerTag: String) {
        val key = stringPreferencesKey("widget_$appWidgetId")
        context.configDataStore.edit { preferences ->
            preferences[key] = playerTag
        }
    }

    suspend fun removeWidgetConfig(appWidgetId: Int) {
        val key = stringPreferencesKey("widget_$appWidgetId")
        context.configDataStore.edit { preferences ->
            preferences.remove(key)
        }
    }
}
