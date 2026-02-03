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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "upgrades")

@Singleton
class UpgradeRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val upgradesKey = stringPreferencesKey("upgrade_list")
    private val homeBuilderCountKey = androidx.datastore.preferences.core.intPreferencesKey("home_builder_count")
    private val builderBaseBuilderCountKey = androidx.datastore.preferences.core.intPreferencesKey("builder_base_builder_count")
    private val villageJsonKey = stringPreferencesKey("village_json_raw")

    val upgrades: Flow<List<UpgradeItem>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[upgradesKey] ?: "[]"
        try {
            Json.decodeFromString<List<UpgradeItem>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    val homeBuilderCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[homeBuilderCountKey] ?: 5
    }

    val builderBaseBuilderCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[builderBaseBuilderCountKey] ?: 1
    }

    val villageJson: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[villageJsonKey] ?: ""
    }

    suspend fun addUpgrade(upgrade: UpgradeItem) {
        context.dataStore.edit { preferences ->
            val currentList = try {
                val jsonString = preferences[upgradesKey] ?: "[]"
                Json.decodeFromString<List<UpgradeItem>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
            val newList = currentList + upgrade
            preferences[upgradesKey] = Json.encodeToString(newList)
        }
    }

    suspend fun removeUpgrade(id: String) {
        context.dataStore.edit { preferences ->
            val currentList = try {
                val jsonString = preferences[upgradesKey] ?: "[]"
                Json.decodeFromString<List<UpgradeItem>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
            val newList = currentList.filter { it.id != id }
            preferences[upgradesKey] = Json.encodeToString(newList)
        }
    }

    suspend fun updateHomeBuilderCount(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[homeBuilderCountKey] = count
        }
    }

    suspend fun updateBuilderBaseBuilderCount(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[builderBaseBuilderCountKey] = count
        }
    }

    suspend fun saveVillageJson(json: String) {
        context.dataStore.edit { preferences ->
            preferences[villageJsonKey] = json
        }
    }

    suspend fun importJson(json: String) {
        android.util.Log.d("UpgradeRepository", "Importing JSON: $json")
        val jsonParser = Json { ignoreUnknownKeys = true }
        val response = try {
            jsonParser.decodeFromString<CocResponse>(json)
        } catch (e: Exception) {
            android.util.Log.e("UpgradeRepository", "Error parsing JSON", e)
            e.printStackTrace()
            return
        }
        android.util.Log.d("UpgradeRepository", "Parsed Response: $response")

        val mapper = GameDataMapper(context)
        val newUpgrades = mutableListOf<UpgradeItem>()

        fun processItems(items: List<CocItem>?, type: UpgradeType, village: VillageType) {
            items?.forEach { item ->
                if (item.timer != null && item.timer > 0) {
                    val durationMinutes = item.timer / 60
                    newUpgrades.add(
                        UpgradeItem(
                            id = item.data.toString() + "_" + java.util.UUID.randomUUID().toString(),
                            dataId = item.data,
                            name = mapper.getNameById(item.data, village), 
                            type = type,
                            currentLevel = item.lvl ?: 0,
                            targetLevel = (item.lvl ?: 0) + 1,
                            startTime = System.currentTimeMillis(),
                            durationMinutes = durationMinutes,
                            village = village
                        )
                    )
                }
            }
        }

        // Home Village
        processItems(response.buildings, UpgradeType.BUILDING, VillageType.HOME)
        processItems(response.heroes, UpgradeType.HERO, VillageType.HOME)
        processItems(response.spells, UpgradeType.SPELL, VillageType.HOME)
        processItems(response.pets, UpgradeType.PET, VillageType.HOME)
        processItems(response.siege_machines, UpgradeType.SIEGE, VillageType.HOME)
        processItems(response.equipment, UpgradeType.EQUIPMENT, VillageType.HOME)
        processItems(response.units, UpgradeType.TROOP, VillageType.HOME)
        processItems(response.traps, UpgradeType.TRAP, VillageType.HOME)

        // Builder Base
        processItems(response.buildings2, UpgradeType.BUILDING, VillageType.BUILDER_BASE)
        processItems(response.heroes2, UpgradeType.HERO, VillageType.BUILDER_BASE)
        processItems(response.units2, UpgradeType.TROOP, VillageType.BUILDER_BASE)
        processItems(response.traps2, UpgradeType.TRAP, VillageType.BUILDER_BASE)

        if (newUpgrades.isNotEmpty()) {
            context.dataStore.edit { preferences ->
                val currentList = try {
                    val jsonString = preferences[upgradesKey] ?: "[]"
                    Json.decodeFromString<List<UpgradeItem>>(jsonString)
                } catch (e: Exception) {
                    emptyList()
                }
                // Append new upgrades to the existing list
                // Optionally check for duplicates or clear existing? 
                // For now, let's append.
                val newList = currentList + newUpgrades
                preferences[upgradesKey] = Json.encodeToString(newList)
            }
        }
    }
}
